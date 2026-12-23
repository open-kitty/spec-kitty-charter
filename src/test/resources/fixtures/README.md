# Pack registration and distribution fixtures

The files the pack registration and distribution scenarios of #43 name: the operator configuration,
the lockfile and its stale copy, and the packs. They stay here, outside the contract tree, because a
YAML file under `contracts/charter/` is read as part of the contract. Their hashes and digests are
illustrative.

- `operator-config/charter-offering.config.yaml`: allowlist, engine version and trust floor.
- `lockfile/charter.lock.yaml`: the configuration-level two-tier lockfile (two tiers of integrity, DM-11),
  one entry per pack, keyed by its `pack_id`.
- `lockfile/charter.lock.stale.yaml`: the same with a mismatched snapshot digest (integrity failure).
- `packs/<id>/pack.yaml` and `pack-manifest.yaml`: a pack per source kind, each `pack.yaml` the canonical
  descriptor (`schema_version: "2.0"`, a ULID `pack_id`, `name`, `pack_version`; ADR-0095).
- `packs/acme-review-pack/acme-review-pack.source.yaml`: a per-pack source descriptor (where
  `requires_core` and the pin live, outside `pack.yaml`).
- `packs/acme-review-pack-tampered/`: a constituent altered after pinning (integrity failure).

## The scenarios that use them

The scenarios moved from `src/test/resources/features/` (#374) and now live next to the contract, one
folder per cluster, tagged `@WIP` and not `@contract`:

| Scenarios | Cluster | Surface they need |
|---|---|---|
| `contracts/charter/scenarios/registration/register-pack.feature` | Pin and record a pack from each of the four source kinds; fail closed on an id or slug conflict. | `POST /packs` |
| `contracts/charter/scenarios/trust/source-trust.feature` | The operator allowlist admits or refuses every pack's git source; the pin-to-rev floor. | `POST /packs` |
| `contracts/charter/scenarios/integrity/pin-and-verify.feature` | Two-tier integrity checked when a pack is distributed; fail closed on a mismatch. | `POST /packs/{packId}/distributions`, `GET /packs/{packId}/resolution` |
| `contracts/charter/scenarios/distribution/resolve-and-distribute.feature` | One canonical path for every pack; engine gate; offline cache; unreachable source. | `POST /packs/{packId}/distributions`, `GET /packs/{packId}/resolution` |

These scenarios are not executed, by decision (#374). They specify the pack registration and
distribution surface of ADR-0005 and ADR-0019, which is decided but not built
(`docs/api/service-contract.md`, "Decided, not built") and outside the cutover scope (ADR-0055 D1).
`CharterContractSuite` runs only `@contract` and excludes `@WIP`, so their steps are not bound.

What already holds for configured packs is covered by contract scenarios:

- REGISTER-003 by `composition.feature` "Two configured packs declaring one pack_id refuse the compose".
- REGISTER-004 by `composition.feature` "Two siblings defining one artifact, unsettled, refuse the compose":
  two packs that hold one artifact, neither building on the other, contest it, and only a replacement entry by a
  pack that builds on the other, or a settlement by a pack that builds on both, resolves it (ADR-0095).
- DISTRIBUTE-002's read side, the foundation pack with no shortcut, by the ordering scenarios of `offering.feature`
  and `composition.feature` "A single pack with one graph shard still loads".

DISTRIBUTE-006 is deferred (decision `01M5781ER9V60RN0KVBJH0EQRM`). TRUST-003, a high-trust tier exempt from the
allowlist, is retired: no tier takes the pack level's place (ADR-0095 decision 7).

When the surface is scheduled, each cluster is bound where it now lives (open question 16): its refusal
codes take the contract's snake_case names, its requester tiers have no counterpart (a pack has no level), and a
constituent collision is judged by dependency and explicit entries (ADR-0095). ADR-0048 has core fetch the
built-in pack itself, against ADR-0005 decisions 2 and 7; that tension affects DISTRIBUTE-002 and is noted, not
ruled.
