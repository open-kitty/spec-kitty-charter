# Implementation Plan: Lifecycle transition actions

**Branch**: `kitty/mission-lifecycle-transition-actions-01MAMTH2` | **Date**: 2026-12-24 | **Spec**: [spec.md](spec.md) |
**Research**: [research.md](research.md)

**Planning answers.** The Operator ruled in this session's question dialog on 24 December 2026: ADR-0096 "Accept"
(`run` and `action/1` included); the executor action list is a closed contract list; this Mission builds ADR-0051's
event registry. Every decision built here is Accepted: ADR-0050 d15–16 (lifecycle `on_transition` only), ADR-0051,
ADR-0053 d17, d25–28, ADR-0096. The choices this plan makes inside them are listed under "Charter's own choices" for the
plan-point review.

## Summary

- A lifecycle transition gains `on_transition`: an ordered list of actions, `executor_action`, `run` or `emit`.
- `executor_action` ids are a closed contract list, first `land`; others refused with `executor_action_undeclared`.
- `run` names an executable asset, in the pack or through `depends_on`.
- A new `event_registry` kind; `emit` resolves against it through the pack's closure.
- The resolved mission-type read serves `actions` on every expanded lifecycle edge; the ETag covers them.

The packs contract changes additively (`### Added`). The charter contract's closed `MissionLifecycleTransition` gains
a required member: `### Breaking` (ADR-0022).

## Technical Context

**Language/Version**: Java 25 (service); JSON Schema 2020-12 (packs); OpenAPI 3.1 (charter).
**Dependencies**: none new.
**Testing**: JUnit domain, storage and closure tests; planted refusal fixtures with passing twins
(`PackCodesCoverageTest`); contract scenarios (Cucumber, `@contract`); whole-pack round trip; qualification through the
running jar and the generated client. Per module: `./gradlew :service:<module>:test`; `verifyAll` before the PR.
**Constraints**: spec C-001 to C-003.

## Charter Check

| Rule | How this plan meets it |
|---|---|
| The charter's model is canonical | ADR-0050 d16's unbuilt `{emit: [...]}` shape is not built; only ADR-0096's list (C-002) |
| Canonical shape only in tests | `baseline` example pack carries every new property; invalid shapes are refusal fixtures |
| Contract versioning (ADR-0022) | Packs `### Added` under `0.1.0-SNAPSHOT`; charter `changes/` fragment `### Breaking` |
| Proportionate adversarial review | In-session subagents at this plan point (contract and domain lenses) and before the PR |
| Round trip | New fields modelled in `MeaningComparator`; `baseline` extended; no exclusion added |
| Charter does not execute | No action is run, sent or evaluated (C-001) |

## Charter's own choices (for the plan-point review)

1. **Where the closed list is enforced.** The packs schema types `executor_action` as an id (the `StateId` pattern,
   `YamlWord` refused) and names the list in its description; the list itself is the enum of the served
   `MissionLifecycleAction.executorAction` in the charter contract and a Java `ExecutorAction` enum in `:missions`,
   pinned equal by a parity test (as `BuiltinGuard` is). A domain rule refuses an id outside it with the violation
   `executor_action_undeclared`. Reason: a schema `enum` would refuse first with the generic `artifact_schema_error`,
   and ADR-0096 d4 names the code. Cost: a plain JSON Schema validator accepts `deploy`; `pack-doctor` refuses it.
2. **`executor_action_undeclared` is a violation code** (`PackCodes`), carried by `pack_unreadable` /
   `validation_failed`, not a new top-level `RefusalCode`: ADR-0096 d4 says "violation".
3. **Action entry shape.** `{executor_action: <id>, config?}`, `{run: {asset, config?}}`, `{emit: <event>}`. `config`
   of `executor_action` sits beside the key (ADR-0096 d3); `run`'s inside it (d2). `emit` takes no config (ADR-0051
   d12: no payloads).
4. **Cross-pack `run`.** `<pack>::asset:<id>` resolves through the lifecycle's pack's `depends_on` closure (ADR-0096
   d2), judged at composition in `LifecycleCompose`. A guard's asset stays same-pack (ADR-0054 d11, unchanged).
5. **Served shape.** `MissionLifecycleTransition.actions: [MissionLifecycleAction]`, required. An action is
   `{kind: executor_action|run|emit, executorAction?, asset?: {pack, id}, event?: {namespace, type}, config?, source:
   {pack, lifecycle}}`. The asset is named, not embedded; its executable block is on the pack's asset read.
6. **Event registry routes.** Registered only within the whole pack (ADR-0065), like guard and lifecycle; no per-kind
   `PUT` and no artifact read in this cut. ADR-0051 d4's per-kind route predates ADR-0065. A node kind with no edge
   target (ADR-0051 d4, as `asset`).
7. **`emit` normalization (ADR-0053 d25).** The joined form is split by matching the closure's registries (a joined
   identifier is unique per compose, ADR-0051 d3, d7); the writer stores `{namespace, type}`. If the store path cannot
   see the closure, WP04 escalates rather than storing the joined form.

## Work packages

Sequential on the mission branch (one implementer, this session).

| WP | What | Depends on |
|---|---|---|
| WP01 | **Executor and run actions, same pack**: lifecycle schema `on_transition` (`executor_action`, `run`); `ExecutorAction` enum and parity test; domain `LifecycleAction`; DSO/YAML/binding read and write; `executor_action_undeclared`; `run` asset resolution and `executable` check in `ReferenceClosure`; `baseline` lifecycle `approved -> done` lands and one edge runs `carrier_lint`; round trip (`OPEN_MAPS`); packs CHANGELOG | — |
| WP02 | **Across packs**: `<pack>::asset:` for `run` through `depends_on` in `LifecycleCompose`; refusals `pack_reference_pack_missing` / `pack_reference_artifact_missing` / not executable; write path (`REFERENCE_KINDS`) | WP01 |
| WP03 | **The read**: `MissionLifecycleAction` contract schema(s), `actions` on `MissionLifecycleTransition`, `ResolvedDefinition`, `DefinitionScope` asset lookup, `MissionBodies`; scenarios (land served, `*` expansion, refusal); ETag test; charter `changes/` fragment; client regenerated | WP02 |
| WP04 | **Event registry and emit**: the kind end to end (kernel, storage, contracts, every enumerating test), namespace claim and overlap at compose, `emit` resolution and normalization, served `event`, `baseline` registry and emit, scenarios | WP03 |
| WP05 | **Qualification** through the running jar and the generated client (as #871): land served, ETag changes with an action, `executor_action_undeclared` twin, an emit and a run | WP04 |
| WP06 | **Docs and closeout**: ADR-0050/0051/0053/0096 "built" amendments, pack-schema pages (+ `event-registry.md`), docs changelog, Open Packs draft issue (foundation lifecycle lands), pre-PR review, draft PR | WP05 |

## Not built

`on_enter`, `on_exit`, actions on Mission-level step transitions, enhancement- or mission-type-added actions (#434),
`action.per` (#882), trust (#157), any execution.
