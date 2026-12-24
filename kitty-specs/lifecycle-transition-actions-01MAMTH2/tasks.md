# Tasks: Lifecycle transition actions

**Mission**: `lifecycle-transition-actions-01MAMTH2` | **Branch**: `kitty/mission-lifecycle-transition-actions-01MAMTH2` |
**Merge target**: `main`, by one pull request that the Operator merges.
**Inputs**: [spec.md](spec.md), [plan.md](plan.md), [plan-review.md](plan-review.md), [research.md](research.md).

Seven work packages, run in series by one runner on the mission branch. `ExamplePackCoverageTest` needs an example
of every schema property, so each WP that adds a property extends `baseline` in the same WP.

## Subtask Index

| ID | Description | WP |
|----|-------------|----|
| T001 | `lifecycle.schema.json`: `on_transition`, `Action` (`executor_action` enum `[land]` + `config`, `run {asset, config?}`), exactly one kind key | WP01 |
| T002 | `:missions` domain: `ExecutorAction` enum, `LifecycleAction` sealed type, `LifecycleTransition.actions` | WP01 |
| T003 | Storage: DSO, YAML read/write, binding; `OPEN_MAPS`; enum failure translated to `executor_action_undeclared` | WP01 |
| T004 | Same-pack closure: `run` asset held and executable | WP01 |
| T005 | `baseline`: `approved -> done` lands, one edge runs `carrier_lint`; manifest hashes; packs CHANGELOG | WP01 |
| T006 | Tests: schema twins, parity test, round trip, `PackCodesCoverageTest` fixture and twin | WP01 |
| T007 | Cross-pack `<pack>::asset:` for `run` and guards through `depends_on` at composition | WP02 |
| T008 | Write path: `REFERENCE_KINDS`, `mayBreakReferences`; deleting a named asset judged | WP02 |
| T009 | Event registry kind end to end: schema, kernel, storage, contracts, kind-enumerating tests | WP03 |
| T010 | Read route `GET /packs/{packId}/artifacts/event-registry/{id}` | WP03 |
| T011 | Namespace overlap at the registration closure and the activation compose (`event_namespace_overlap`) | WP03 |
| T012 | `emit` in the schema (both forms), resolution (`event_unresolved`), writer normalization, docs note | WP04 |
| T013 | `baseline` registry and emit; deleting a named registry judged | WP04 |
| T014 | Contract: `MissionLifecycleAction`, `actions` on `MissionLifecycleTransition` | WP05 |
| T015 | `ResolvedDefinition`, `DefinitionScope`, `MissionBodies`; `_links.asset` | WP05 |
| T016 | Scenarios on a dedicated fixture; ETag change and 304; charter `changes/` fragment; client | WP05 |
| T017 | Qualification through the running jar and the generated client | WP06 |
| T018 | ADR amendments, pack-schema pages, docs changelog, Open Packs draft issue | WP07 |
| T019 | Pre-PR review, `verifyAll`, draft PR | WP07 |

## Work packages

- **WP01** (T001–T006), depends on nothing.
- **WP02** (T007–T008), depends on WP01.
- **WP03** (T009–T011), depends on WP01.
- **WP04** (T012–T013), depends on WP03.
- **WP05** (T014–T016), depends on WP02 and WP04.
- **WP06** (T017), depends on WP05.
- **WP07** (T018–T019), depends on WP06.
