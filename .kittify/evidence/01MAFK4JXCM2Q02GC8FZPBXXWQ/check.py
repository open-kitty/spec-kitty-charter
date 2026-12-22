"""Drive a running charter service through registration, offering, per-pack reads and activations.

Usage: python3 -I check.py <base-url> <token-file> <downloads-dir> <out.json> [--register]
"""
import json, sys, time, urllib.request, urllib.error, urllib.parse

base, token_file, dl, out = sys.argv[1:5]
register = "--register" in sys.argv
prefix = next((a.split("=",1)[1] for a in sys.argv if a.startswith("--prefix=")), "a-")
token = open(token_file).read().strip()
opener = urllib.request.build_opener(urllib.request.ProxyHandler({}))
trace = open(out + ".trace", "w")
log = {"calls": 0, "status_counts": {}, "failures": [], "registrations": [], "packs": {}, "activations": {}}


def call(method, path, body=None, ctype=None, headers=None, ok=(200, 201, 202)):
    url = path if path.startswith("http") else base + path
    h = {"Authorization": "Bearer " + token}
    if ctype:
        h["Content-Type"] = ctype
    h.update(headers or {})
    req = urllib.request.Request(url, data=body, method=method, headers=h)
    log["calls"] += 1
    t0 = time.time()
    try:
        with opener.open(req, timeout=180) as r:
            status, hdrs, data = r.status, dict(r.headers), r.read()
    except urllib.error.HTTPError as e:
        status, hdrs, data = e.code, dict(e.headers), e.read()
    except Exception as e:
        status, hdrs, data = 0, {}, str(e).encode()
    dt = time.time() - t0
    trace.write(f"{dt:.2f} {status} {method} {path}\n"); trace.flush()
    log["status_counts"][str(status)] = log["status_counts"].get(str(status), 0) + 1
    if status not in ok:
        log["failures"].append({"method": method, "path": path, "status": status, "body": data[:600].decode("utf-8", "replace")})
    try:
        js = json.loads(data) if data else None
    except ValueError:
        js = None
    return status, hdrs, js, data


def href(h):
    return h.split("{")[0]


index = json.load(open(dl + "/registration-index-v0.3.0.json"))
packs = {p["name"]: p for p in index["packs"]}
order, seen = [], set()


def visit(n):
    if n in seen:
        return
    seen.add(n)
    for d in packs[n]["depends_on"]:
        visit(d["name"])
    order.append(n)


for n in sorted(packs):
    visit(n)
log["order"] = order

if register:
    for n in order:
        data = open(dl + "/" + packs[n]["asset"], "rb").read()
        s, h, js, _ = call("PUT", "/packs/" + n, data, "application/gzip")
        loc = {k.lower(): v for k, v in h.items()}.get("location")
        res = {"pack": n, "level": packs[n]["level"], "put": s}
        if loc:
            for _ in range(240):
                s2, _, st, _ = call("GET", loc if loc.startswith("http") else base.rsplit("/api/v1", 1)[0] + loc)
                if st and st.get("state") in ("succeeded", "refused"):
                    break
                time.sleep(0.5)
            res.update(state=st.get("state"), outcome=(st.get("result") or {}).get("outcome"), problem=st.get("problem"))
        log["registrations"].append(res)

s, _, off, _ = call("GET", "/offering")
log["offering"] = [{"packId": p.get("packId"), "level": p.get("level"), "version": p.get("version")} for p in off["packs"]]
call("GET", "/offering/kinds")
call("GET", "/")

for p in log["offering"]:
    pid = p["packId"]
    rec = {"artifacts": 0, "artifact_reads": 0, "artifact_read_fail": 0, "kinds": {}}
    s, _, pk, _ = call("GET", f"/packs/{pid}")
    rec["registrationState"] = pk.get("registrationState") if pk else None
    call("GET", f"/packs/{pid}/doc")
    s, _, pr, _ = call("GET", f"/packs/{pid}/presets")
    presets = [i.get("presetId") or i.get("id") for i in (pr or {}).get("items", [])]
    rec["presets"] = presets
    for pre in presets:
        call("GET", f"/packs/{pid}/presets/{pre}")
    url = f"/packs/{pid}/artifacts"
    items = []
    while url:
        s, _, page, _ = call("GET", url)
        if not page:
            break
        items += page.get("items", [])
        nxt = (page.get("_links") or {}).get("next")
        url = nxt["href"] if nxt else None
        if url and url.startswith("/api/v1"):
            url = url[len("/api/v1"):]
    rec["artifacts"] = len(items)
    for it in items:
        k = it.get("kind")
        rec["kinds"][k] = rec["kinds"].get(k, 0) + 1
        links = it.get("_links") or {}
        target = links.get("self") or links.get("artifact") or next(iter(links.values()), None)
        if not target:
            continue
        hr = href(target["href"])
        if hr.startswith("/api/v1"):
            hr = hr[len("/api/v1"):]
        f0 = len(log["failures"])
        call("GET", hr)
        if k not in ("glossary",):
            call("GET", hr.rstrip("/") + "/references", ok=(200, 404))
        rec["artifact_reads"] += 1
        if len(log["failures"]) > f0:
            rec["artifact_read_fail"] += 1
    log["packs"][pid] = rec

    # An activation over this pack alone, with each of its presets applied.
    aid = prefix + pid
    s, h, _, _ = call("PUT", f"/activations/{aid}", json.dumps({"schemaVersion": 2, "packs": [{"packId": pid}]}).encode(),
                      "application/json", {"If-None-Match": "*"})
    arec = {"create": s, "presets": {}}
    etag = {k.lower(): v for k, v in h.items()}.get("etag")
    for pre in presets:
        s, h, js, _ = call("PUT", f"/activations/{aid}/presets/{pre}", b"{}", "application/json", {"If-Match": etag or "*"})
        etag = {k.lower(): v for k, v in h.items()}.get("etag") or etag
        arec["presets"][pre] = {"status": s, "applied": len((js or {}).get("applied", []))}
        if s != 200:
            s, h, _, _ = call("GET", f"/activations/{aid}")
            etag = {k.lower(): v for k, v in h.items()}.get("etag")
    for sub in ("", "/packs", "/artifacts", "/context", "/graph", "/tensions", "/skipped", "/vocabulary/terms",
                "/vocabulary/taboos", "/vocabulary/contextive"):
        call("GET", f"/activations/{aid}{sub}")
    s, _, arts, _ = call("GET", f"/activations/{aid}/artifacts?state=active")
    act_items = (arts or {}).get("items", [])
    arec["active"] = len(act_items)
    for it in act_items:
        t = (it.get("_links") or {}).get("effective-artifact")
        if t:
            hr = href(t["href"])
            call("GET", hr[len("/api/v1"):] if hr.startswith("/api/v1") else hr)
    s, _, mts, _ = call("GET", f"/activations/{aid}/artifacts?kind=mission_type")
    consults = 0
    for it in (mts or {}).get("items", []):
        mt = it.get("artifactId")
        s, _, m, _ = call("GET", f"/activations/{aid}/artifacts/mission_type/{mt}")
        actions = set()
        for st in ((m or {}).get("missionType") or {}).get("steps", []) or []:
            actions.add(st["id"])
            hr = href(st["_links"]["self"]["href"])
            call("GET", hr[len("/api/v1"):])
        for sk in ((m or {}).get("missionType") or {}).get("skeletons", []) or []:
            sl = (sk.get("_links") or {}).get("self") if isinstance(sk, dict) else None
            if sl:
                call("GET", href(sl["href"])[len("/api/v1"):])
        for a in sorted(actions):
            for leaf in ("context", "prompt", "profile-selection"):
                call("GET", f"/activations/{aid}/mission-types/{mt}/actions/{a}/{leaf}", ok=(200, 404))
                consults += 1
    arec["action_reads"] = consults
    log["activations"][aid] = arec

json.dump(log, open(out, "w"), indent=1)
print(json.dumps({"calls": log["calls"], "status_counts": log["status_counts"], "failures": len(log["failures"]),
                  "registrations": [(r["pack"], r["level"], r.get("state"), r.get("outcome")) for r in log["registrations"]],
                  "offering": len(log["offering"])}, indent=None))
