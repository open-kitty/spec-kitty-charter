"""Drive the rc.8 service through the Python client generated from the rc.8 contract.

Usage: venv/bin/python client_check.py <host> <token-file> <downloads-dir>
"""
import collections, json, sys, time
import openkitty_charter_client as c
from openkitty_charter_client.api.registration_api import RegistrationApi
from openkitty_charter_client.api.offering_api import OfferingApi
from openkitty_charter_client.api.artifacts_api import ArtifactsApi
from openkitty_charter_client.api.activation_api import ActivationApi
from openkitty_charter_client.api.service_api import ServiceApi
from openkitty_charter_client.api.directives_api import DirectivesApi
from openkitty_charter_client.api.relationships_api import RelationshipsApi
from openkitty_charter_client.api.effective_mission_types_api import EffectiveMissionTypesApi
from openkitty_charter_client.exceptions import ApiException

host, token_file, dl = sys.argv[1:4]
cfg = c.Configuration(host=host, access_token=open(token_file).read().strip())
cfg.proxy = None
api = c.ApiClient(cfg)
reg, off, art, act, svc = RegistrationApi(api), OfferingApi(api), ArtifactsApi(api), ActivationApi(api), ServiceApi(api)
out = collections.OrderedDict()
errors = []


def attempt(label, fn):
    try:
        return fn()
    except ApiException as e:
        errors.append((label, e.status, (e.body or "")[:300]))
    except Exception as e:  # a decode failure is what this check looks for
        errors.append((label, "decode", repr(e)[:300]))
    return None


info = svc.get_service_info()
out["info"] = [info.service_version, info.contract_version, info.packs_contract_version]

index = json.load(open(dl + "/registration-index-v0.3.0.json"))
packs = {p["name"]: p for p in index["packs"]}
order, seen = [], set()


def visit(n):
    if n not in seen:
        seen.add(n)
        for d in packs[n]["depends_on"]:
            visit(d["name"])
        order.append(n)


for n in sorted(packs):
    visit(n)


def register(name, data, **kw):
    r = reg.register_pack_from_archive_with_http_info(pack_id=name, body=data, **kw)
    rid = r.headers["Location"].rstrip("/").rsplit("/", 1)[-1]
    while True:
        st = reg.get_pack_registration(rid)
        if str(st.state.value if hasattr(st.state, "value") else st.state) in ("succeeded", "refused"):
            return st
        time.sleep(0.3)


# 1. Register all 19 through the client, and decode each result (PackRegistration without level).
res = []
for n in order:
    st = attempt("register " + n, lambda: register(n, open(dl + "/" + packs[n]["asset"], "rb").read()))
    res.append((n, st and str(st.state), st and st.result and str(st.result.outcome),
                st and st.result and str(st.result.registration_state)))
out["register"] = res

# 2. The offering and getPack decode, with registrationState.
o = off.get_offering()
out["offering"] = [(p.pack_id, str(p.level), str(p.registration_state)) for p in o.packs]
out["getPack"] = {n: str(attempt("getPack " + n, lambda: reg.get_pack(n)).registration_state) for n in order}

# 3. Every artifact through the generic typed read.
kinds, fails = collections.Counter(), collections.Counter()
for n in order:
    cursor = None
    while True:
        page = attempt("list " + n, lambda: art.list_pack_artifacts(n, page_cursor=cursor))
        if not page:
            break
        for it in page.items:
            k = str(it.kind.value if hasattr(it.kind, "value") else it.kind)
            kinds[k] += 1
            if attempt(f"get {n} {k} {it.id}", lambda: art.get_pack_artifact(n, k, it.id)) is None:
                fails[k] += 1
        nxt = (page.links or {}).get("next")
        if not nxt:
            break
        cursor = nxt.href.split("pageCursor=")[-1].split("&")[0] if "pageCursor=" in nxt.href else None
        if not cursor:
            break
out["artifacts"] = dict(kinds)
out["artifact_read_failures_by_kind"] = dict(fails)
out["lifecycle_served"] = "lifecycle" in kinds

# 4. One composition over every pack: pack_level_violation must not trip.
cfgdoc = c.ActivationConfig.from_dict({"schemaVersion": 2, "packs": [{"packId": n} for n in order]})
r = attempt("replace all", lambda: act.replace_activation_with_http_info("all-packs", cfgdoc, if_none_match="*"))
out["all_packs_activation"] = r and r.status_code
etag = r and r.headers.get("ETag")
for pre in ["minimal", "default"]:
    rr = attempt("preset " + pre, lambda: act.apply_activation_preset_with_http_info(
        "all-packs", pre, c.PresetApplication.from_dict({}), if_match=etag))
    if rr:
        etag = rr.headers.get("ETag")
out["all_packs_context"] = attempt("ctx", lambda: [a.artifact_id for a in act.get_effective_action_context(
    "all-packs", "software-dev", "implement").artifacts])
out["all_packs_tensions"] = attempt("tensions", lambda: bool(act.get_activation_tensions("all-packs")))
out["all_packs_graph"] = attempt("graph", lambda: bool(act.get_effective_graph("all-packs")))
out["all_packs_mission_type"] = attempt("mt", lambda: len(EffectiveMissionTypesApi(api).get_effective_mission_type(
    "all-packs", "software-dev").mission_type.steps))

# 5. Re-send every archive: the replace rule on the declared level must not trip (unchanged).
resend = []
for n in order:
    st = attempt("resend " + n, lambda: register(n, open(dl + "/" + packs[n]["asset"], "rb").read()))
    resend.append(st and (str(st.state), st.result and str(st.result.outcome)))
out["resend"] = dict(collections.Counter(map(str, resend)))

# 6. A granular write and removal in foundation: the client decodes the notices and the 200 removal body.
d = attempt("directive write", lambda: DirectivesApi(api).register_pack_directive("foundation", c.DirectiveRegistration.from_dict({
    "id": "RC8_PROBE", "schemaVersion": "1.0", "title": "rc.8 probe", "intent": "Probe a granular write.",
    "enforcement": "advisory"})))
out["granular_write_notices"] = d is not None and d.notices is not None
out["foundation_after_write"] = str(attempt("getPack f", lambda: reg.get_pack("foundation")).registration_state)
etag = attempt("etag", lambda: reg.get_pack_with_http_info("foundation").headers.get("ETag"))
rm = attempt("delete", lambda: reg.delete_pack_artifact_with_http_info("foundation", "directive", "RC8_PROBE", if_match=etag))
out["delete_artifact"] = rm and (rm.status_code, type(rm.data).__name__, rm.data.notices is not None)
st = attempt("restore", lambda: register("foundation", open(dl + "/foundation-v0.3.0.tar.gz", "rb").read()))
out["restore"] = st and (str(st.result.outcome), str(st.result.previous_registration_state))
out["foundation_after_restore"] = str(attempt("getPack f2", lambda: reg.get_pack("foundation")).registration_state)

out["errors"] = errors
print(json.dumps(out, indent=1, default=str))
