# Plan-point review (in-session subagent)

**Arrangement.** One in-session general-purpose subagent, briefed with the spec, plan, research and the ADRs named
there, with contract-design and domain lenses, read-only, asked to challenge the plan's own choices. It read the ADRs
in the plan's scope, `charter.md`, and the schemas and classes the plan names. It did not read the store and commit
path or the closure-loading order, ran no code, and could not check whether Open Packs validates with `pack-doctor`.
The runner checked F2 and F4 against ADR-0065 D1 and ADR-0054 d11 before acting on them. The same model family
produced and reviewed the plan; the review is a challenge of the plan against the record, not an independent design.

| # | Sev | Finding | Disposition |
|---|---|---|---|
| F1 | HIGH | The closed list must sit in the packs contract (ADR-0096 d4, 1(a)), not only in the charter contract and Java | Fixed: choice 1, schema `enum` translated to the named violation, one parity test over three lists |
| F2 | HIGH | Dropping ADR-0051 d4's routes misread ADR-0065, which keeps per-artifact registrations as helpers | Operator ruled "Read route only"; choice 6; ADR-0051 records the PUT as not built |
| F3 | MEDIUM | Writer normalization of a joined emit needs the closure and can go stale | Operator ruled: store `{namespace, type}`, document the joined form, encourage the tuple form; choice 7 |
| F4 | MEDIUM | Choice 4 misattributed ADR-0054 d11; the guard refusal is an unbuilt gap | Operator ruled "Include guards"; choice 4; WP02 |
| F5 | MEDIUM | New `source` shape beside `MissionGuardSource` | Fixed: reuse `MissionGuardSource`, kind `lifecycle` |
| F6 | MEDIUM | `run` asset neither linked nor embedded (ADR-0089 d11) | Fixed: `_links.asset` |
| F7 | MEDIUM | Codes for an unresolved emit and an overlap unnamed | Fixed: `event_unresolved`, `event_namespace_overlap` (choice 2) |
| F8 | MEDIUM | Which compose judges overlap | Fixed: both, tested (choice 8) |
| F9 | LOW | Served `config` as compact JSON text | Fixed: choice 5 |
| F10 | LOW | Relation derived from `run` unstated | Fixed: none (choice 9) |
| F11 | LOW | Two Breaking edits to the action schema; WP04 too big | Fixed: full schema once (WP05); registry split into WP03 plumbing and WP04 emit |
| F12 | LOW | Test gaps (cross-pack bare run, delete judged, 304 twin) | Fixed: WP02, WP04, WP05 |
| F13 | LOW | US1 AS2 false on `baseline` | Fixed in spec: a dedicated fixture |
| F14 | LOW | US3/US4 refusals name no code | Fixed in spec |
| F15 | NIT | `event_registry` stays out of contract `NodeKind.yaml` | Fixed: choice 6 |
| F16 | NIT | FR-002 names no contract | Fixed in spec |
