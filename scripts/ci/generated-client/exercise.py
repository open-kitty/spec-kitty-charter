"""Exercise a generated charter client against a locally started charter service, with no Core involved.

Usage: python exercise.py <base-url> <token-file>
Prints one line per probe: name, outcome, detail. Exit 0 when every expected outcome held, the two documented
gaps of the generated Python client included (a 304 is raised; application/yaml is not decoded).
"""
import json
import re
import socket
import sys
import time
import urllib.parse

import charter_client
import urllib3
from charter_client.api.service_api import ServiceApi
from charter_client.api.offering_api import OfferingApi
from charter_client.api.activation_api import ActivationApi
from charter_client.exceptions import ApiException
from charter_client.models.problem import Problem

base, token = sys.argv[1], open(sys.argv[2]).read().strip()
results = []


def probe(name, fn, expect, code=None):
    """Runs fn and holds its outcome to expect; with code, a refusal must also carry that Problem code."""
    answered_code = None
    try:
        value = fn()
        outcome = "ok"
        detail = value
    except ApiException as e:
        outcome = f"http {e.status}"
        try:
            p = Problem.from_json(e.body)
            answered_code = getattr(p, "code", None)
            detail = {"problem": {"status": p.status, "title": p.title, "code": getattr(p, "code", None)},
                      "ctype": e.headers.get("Content-Type")}
        except Exception as parse_error:  # noqa: BLE001 - report, do not hide
            detail = {"unparsed_body": (e.body or "")[:200], "parse_error": repr(parse_error)}
    except Exception as e:  # noqa: BLE001
        outcome = "client-error"
        detail = repr(e).replace("\n", " ")[:300]
    held = outcome == expect and (code is None or answered_code == code)
    results.append(held)
    expected = expect if code is None else f"{expect} {code}"
    print(f"{'PASS' if held else 'FAIL'} | {name} | {outcome} (expected {expected}) | {detail}")


def equal(value, wanted):
    """Returns value when it equals wanted; otherwise raises, so the probe fails."""
    if value != wanted:
        raise AssertionError(f"{value!r} != {wanted!r}")
    return value


def at_least(value, floor):
    """Returns value when it is above floor; otherwise raises, so a probe that only got an empty answer fails."""
    if not value > floor:
        raise AssertionError(f"{value!r} is not above {floor!r}")
    return value


def contains(values, wanted):
    """Returns values when they include every wanted item; otherwise raises."""
    missing = [w for w in wanted if w not in values]
    if missing:
        raise AssertionError(f"{values!r} lacks {missing!r}")
    return values


def client(tok):
    cfg = charter_client.Configuration(host=base + "/api/v1", access_token=tok)
    return charter_client.ApiClient(cfg)


with client(token) as c:
    svc, off, act = ServiceApi(c), OfferingApi(c), ActivationApi(c)
    def info():
        i = svc.get_service_info()
        if not (i.source_fingerprint.startswith("sha256:") and i.links["self"].href == "/api/v1/info"):
            raise AssertionError(f"service info is not shaped as the contract says: {i.to_dict()!r}")
        return i.to_dict()
    probe("getServiceInfo", info, "ok")
    probe("getApiRoot links", lambda: contains(sorted(svc.get_api_root().links.keys()),
                                               ["activations", "info", "kinds", "offering"]), "ok")
    def info_headers():
        raw = svc.get_service_info_with_http_info()
        headers = {k: v for k, v in raw.headers.items() if k.lower().startswith("charter-")}
        return contains(sorted(k.lower() for k in headers),
                        ["charter-contract-version", "charter-source-fingerprint"]) and headers
    probe("getServiceInfo charter-* headers", info_headers, "ok")
    probe("getOffering packs", lambda: contains([p.pack_id for p in off.get_offering().packs], ["baseline"]), "ok")
    # A pack's level is its pack.yaml's optional display label, a free string answered as authored (DC-23, ADR-0095):
    # the org-base example pack writes pack_level: Opt-in SPDD practice, and the baseline example pack writes none.
    probe("getOffering answers a pack's label as the string its pack.yaml writes",
          lambda: equal(next(p for p in off.get_offering().packs if p.pack_id == "org-base").level,
                        "Opt-in SPDD practice"), "ok")
    probe("getOffering answers no label for a pack whose pack.yaml writes none",
          lambda: equal(next(p for p in off.get_offering().packs if p.pack_id == "baseline").level, None), "ok")
    probe("getKindTaxonomy kinds", lambda: at_least(len(off.get_kind_taxonomy().kinds), 0), "ok")
    from charter_client.models.activation_config import ActivationConfig
    from charter_client.models.pack_pin import PackPin
    probe("createActivation unknown pack -> 422",
          lambda: act.create_activation(ActivationConfig(schema_version=2, packs=[PackPin(pack_id="no-such-pack")])), "http 422")
    created = {}
    def mk():
        a = act.create_activation(ActivationConfig(schema_version=2, packs=[PackPin(pack_id="baseline")]))
        created["id"] = a.activation_id
        at_least(len(a.activation_id), 0)
        created["revision"] = a.revision
        return {"activationId": a.activation_id, "revision": a.revision}
    probe("createActivation baseline", mk, "ok")
    aid = created.get("id", "missing")
    probe("getActivation", lambda: equal(act.get_activation(aid).revision, created.get("revision")), "ok")
    def ctx():
        r = act.get_effective_action_context_with_http_info(aid, "software-dev", "specify")
        d = r.data.to_dict()
        arts = d.get("artifacts") or []
        at_least(len(arts), 0)
        return {"etag": r.headers.get("ETag"), "artifacts": len(arts),
                "sample": [f"{a.get('kind')}:{a.get('artifactId')}" for a in arts[:4]], "keys": sorted(d.keys())}
    probe("getEffectiveActionContext software-dev/specify", ctx, "ok")
    def ctx304():
        r = act.get_effective_action_context_with_http_info(aid, "software-dev", "specify")
        r2 = act.get_effective_action_context_with_http_info(aid, "software-dev", "specify", if_none_match=r.headers.get("ETag"))
        return r2.status_code
    # Known gap, documented in generate-a-client.md (#710): the generated client raises the 304 as an ApiException.
    probe("getEffectiveActionContext If-None-Match (known gap: 304 raised)", ctx304, "http 304")
    probe("getEffectiveActionContext unknown action -> 404 action_not_found",
          lambda: act.get_effective_action_context(aid, "software-dev", "no-such-action"), "http 404",
          code="action_not_found")
    probe("getEffectiveStepPrompt specify",
          lambda: at_least(len(act.get_effective_step_prompt(aid, "software-dev", "specify").to_dict().get("prompt") or ""), 0), "ok")
    probe("getActivation unknown", lambda: act.get_activation("does-not-exist").to_dict(), "http 404")

    # What a consumer reads to retrieve governance: one artifact with its body, by pack, how it stands under an
    # activation, and the effective list. The reads below that carry a body hold the Artifact envelope, which the Python generator
    # decodes only with the guide's --openapi-normalizer rule; without it they fail with a pydantic ValidationError.
    # Which kinds carry a body is the service's rule, held by the BDD suite (EffectiveReadSteps); these probes hold
    # that a body the service serves decodes into the member its kind names, as the guide tells a consumer to read it.
    def decoded(item):
        """Returns the artifact id when item's body decodes into the member its kind names; otherwise raises."""
        equal(item.body.kind, item.kind.value)
        member = getattr(item.body, item.kind.value, None)
        if member is None:
            raise AssertionError(f"{item.artifact_id}: its body has no {item.kind.value} member")
        return equal(member.id, item.artifact_id)
    from charter_client.api.artifacts_api import ArtifactsApi
    held_directive = {}
    def effective_list():
        page = act.list_effective_artifacts(aid, kind="directive")
        at_least(len(page.items), 0)
        equal(sorted({i.kind.value for i in page.items}), ["directive"])
        equal([i.artifact_id for i in page.items if "level" in i.to_dict()], [])
        held_directive["id"], held_directive["pack"] = page.items[0].artifact_id, page.items[0].pack_id
        return {"items": len(page.items), "first": dict(held_directive), "summary": page.summary.to_dict()}
    probe("listEffectiveArtifacts kind=directive lists directives only, and no item carries a level",
          effective_list, "ok")
    did, pack = held_directive.get("id", "missing"), held_directive.get("pack", "missing")
    probe("getPackArtifact carries the artifact's body",
          lambda: equal(ArtifactsApi(c).get_pack_artifact(pack, "directive", did).directive.id, did), "ok")
    # Following every link of an item, as #796 asks: each relation is answered by one operation, whose method decodes the
    # answer. A generated client that chose the retired generic read for a mission type could not. The method is the one
    # of the most specific path the link's address matches, as the contract declares it.
    from charter_client.api.effective_agent_profiles_api import EffectiveAgentProfilesApi
    from charter_client.api.effective_assets_api import EffectiveAssetsApi
    from charter_client.api.effective_glossaries_api import EffectiveGlossariesApi
    from charter_client.api.effective_mission_types_api import EffectiveMissionTypesApi
    from charter_client.api.effective_references_api import EffectiveReferencesApi
    from charter_client.api.effective_routing_catalogs_api import EffectiveRoutingCatalogsApi
    from charter_client.api.effective_skills_api import EffectiveSkillsApi
    from charter_client.models.effective_artifact_read import EffectiveArtifactRead
    under = r"/api/v1/activations/([^/]+)/artifacts/"
    own_reads = {
        "agent_profile": EffectiveAgentProfilesApi(c).get_effective_agent_profile,
        "asset": EffectiveAssetsApi(c).get_effective_asset,
        "glossary": EffectiveGlossariesApi(c).get_effective_glossary_context,
        "mission_type": EffectiveMissionTypesApi(c).get_effective_mission_type,
        "routing_catalog": EffectiveRoutingCatalogsApi(c).get_effective_routing_catalog,
        "skill": EffectiveSkillsApi(c).get_effective_skill,
    }
    operations = [(under + kind + r"/([^/]+)", method) for kind, method in own_reads.items()] + [
        (under + r"mission_type/([^/]+)/steps/([^/]+)", EffectiveMissionTypesApi(c).get_effective_mission_step),
        (under + r"([^/]+)/([^/]+)/meta", act.get_effective_artifact_meta),
        (under + r"([^/]+)/([^/]+)/references", EffectiveReferencesApi(c).list_effective_artifact_references),
        (r"/api/v1/packs/([^/]+)/artifacts/([^/]+)/([^/]+)", ArtifactsApi(c).get_pack_artifact),
    ]
    def follow(resource, relation):
        """Returns what the operation behind resource's link answers, decoded by the generated client."""
        href = resource.links[relation].href
        for pattern, method in operations:
            match = re.fullmatch(pattern, href)
            if match:
                return method(*(urllib.parse.unquote(part) for part in match.groups()))
        raise AssertionError(f"{relation}: no operation answers {href}")
    def traverse(kind):
        """Follows every link of the first item of kind, and checks what each answers."""
        item = act.list_effective_artifacts(aid, kind=kind).items[0]
        equal("effective-artifact" in item.links, kind in own_reads)
        meta = follow(item, "meta")
        equal((type(meta), meta.artifact_id, meta.state.value, meta.pack_id),
              (EffectiveArtifactRead, item.artifact_id, item.state.value, item.pack_id))
        equal([m for m in ("body", "considerations", "explicitAllowances") if m in meta.to_dict()], [])
        content = follow(meta, "artifact")
        equal((content.kind, content.id), (kind, item.artifact_id))
        at_least(len(getattr(content, kind).to_dict()), 0)
        follow(meta, "references")
        if kind in own_reads:
            own = follow(item, "effective-artifact")
            at_least(len(getattr(own, kind).to_dict()), 0)
            equal(follow(own, "meta").artifact_id, item.artifact_id)
            if kind == "mission_type":
                step = own.mission_type.steps[0]
                equal(follow(step, "self").id, step.id)
        return {"id": item.artifact_id, "state": meta.state.value, "links": sorted(item.links)}
    def listed_kinds():
        kinds, page = set(), act.list_effective_artifacts(aid, page_size=200)
        while True:
            kinds |= {i.kind.value for i in page.items if i.links}
            if "next" not in page.links:
                return kinds
            cursor = urllib.parse.parse_qs(urllib.parse.urlsplit(page.links["next"].href).query)["pageCursor"][0]
            page = act.list_effective_artifacts(aid, page_size=200, page_cursor=cursor)
    held_kinds = sorted(listed_kinds())
    probe("the activation holds a kind without an effective read of its own, a profile and a mission type",
          lambda: contains(held_kinds, ["agent_profile", "directive", "mission_type"]), "ok")
    for kind in held_kinds:
        probe(f"every link of a {kind} item decodes by the operation it leads to", lambda: traverse(kind), "ok")
    def asset_links():
        item = EffectiveAssetsApi(c).list_effective_assets(aid).items[0]
        equal("meta" in item.links, False)
        return equal(follow(item, "effective-artifact").artifact_id, item.id)
    probe("an asset item links its own read and no standing", asset_links, "ok")
    def effective_list_bodies():
        page = act.list_effective_artifacts(aid, kind="directive", include=["body"])
        at_least(len(page.items), 0)
        return {"items": len(page.items), "decoded": len([decoded(i) for i in page.items])}
    probe("listEffectiveArtifacts include=body: every directive's body decodes into its directive member",
          effective_list_bodies, "ok")
    def context_bodies():
        artifacts = act.get_effective_action_context(aid, "software-dev", "specify", include=["body"]).artifacts
        with_body = [a for a in artifacts if a.body is not None]
        at_least(len(with_body), 0)
        return {"artifacts": len(artifacts), "decoded": sorted(f"{a.kind.value}:{decoded(a)}" for a in with_body)}
    probe("getEffectiveActionContext include=body: each body decodes into the member its kind names",
          context_bodies, "ok")
    probe("getEffectiveArtifactMeta of an id no pack holds -> 404 artifact_not_found",
          lambda: act.get_effective_artifact_meta(aid, "directive", "NOT_HELD_BY_ANY_PACK"), "http 404",
          code="artifact_not_found")
    # Known gap, documented in generate-a-client.md (#710): the Python client cannot decode application/yaml, the
    # answer of getOpenApiDocument and getActivationVocabularyContextive; it raises ApiException(status=0).
    probe("getOpenApiDocument (known gap: application/yaml)", lambda: len(svc.get_open_api_document()), "http 0")
    from charter_client.api.vocabulary_api import VocabularyApi
    probe("getActivationVocabularyContextive (known gap: application/yaml)",
          lambda: VocabularyApi(c).get_activation_vocabulary_contextive(aid), "http 0")

# Offline: what the guide's options and enum template exist for. A later 0.x minor may add an enum value or a member
# to a response; the client must decode both instead of failing (generate-a-client.md, "The options, and why").
from charter_client.models.activatable_kind import ActivatableKind
from charter_client.models.service_info import ServiceInfo
probe("an unknown enum value decodes to UNKNOWN_DEFAULT_OPEN_API (the enum template's _missing_)",
      lambda: equal(ActivatableKind("a-kind-from-a-later-minor").name, "UNKNOWN_DEFAULT_OPEN_API"), "ok")
probe("an unknown member is tolerated (disallowAdditionalPropertiesIfNotPresent=false)",
      lambda: equal(ServiceInfo.from_dict({"contractVersion": "0.2.0", "packsContractVersion": "0.1.0",
                                           "packSchemaVersions": [{"schema": "directive", "schemaVersion": "1.0"}],
                                           "serviceVersion": "0.1.0",
                                           "sourceFingerprint": "sha256:" + "0" * 64,
                                           "_links": {"self": {"href": "/api/v1/info"}},
                                           "aMemberFromALaterMinor": 1}).contract_version, "0.2.0"), "ok")

with client("x" * 40) as c:
    probe("wrong token -> 401 problem", lambda: ServiceApi(c).get_service_info(), "http 401")

# A refused connection is not an ApiException: the client raises urllib3's error, so a consumer can tell "no answer"
# from an answer, an empty one included. The port stays bound and never listens while the request runs, so the
# connection is refused and no other process can take the port.
with socket.socket() as bound:
    bound.bind(("127.0.0.1", 0))
    refusing = f"http://127.0.0.1:{bound.getsockname()[1]}"
    with charter_client.ApiClient(charter_client.Configuration(host=refusing + "/api/v1", access_token=token)) as c:
        def refused():
            try:
                ServiceApi(c).get_service_info()
            except urllib3.exceptions.HTTPError as transport_error:
                return equal(type(transport_error).__name__, "MaxRetryError")
            raise AssertionError("the request was answered")
        probe("a refused connection raises urllib3's MaxRetryError, not an ApiException", refused, "ok")

# A service that accepts the connection and never answers: the client sets no timeout, so the guide says to pass
# _request_timeout and to set retries=0, which makes the wait one timeout instead of four (urllib3's default retries).
# The listening socket's backlog accepts the connection; nothing ever reads or answers it.
with socket.socket() as stalled:
    stalled.bind(("127.0.0.1", 0))
    stalled.listen(4)
    stalling = f"http://127.0.0.1:{stalled.getsockname()[1]}/api/v1"
    with charter_client.ApiClient(charter_client.Configuration(host=stalling, access_token=token, retries=0)) as c:
        def stalls():
            start = time.monotonic()
            try:
                ServiceApi(c).get_service_info(_request_timeout=1)
            except urllib3.exceptions.HTTPError as transport_error:
                waited = time.monotonic() - start
                if waited >= 2.5:
                    raise AssertionError(f"waited {waited:.1f} s for a 1 s timeout with retries=0")
                return {"error": equal(type(transport_error).__name__, "MaxRetryError"), "waited s": round(waited, 1)}
            raise AssertionError("the request was answered")
        probe("a stalled service with _request_timeout=1 and retries=0 raises MaxRetryError after one timeout",
              stalls, "ok")

print(json.dumps({"passed": sum(results), "total": len(results)}))
sys.exit(0 if all(results) else 1)
