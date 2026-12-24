# Implementation Plan: Lifecycle transition actions

**Branch**: `kitty/mission-lifecycle-transition-actions-01MAMTH2` | **Date**: 2026-12-24 | **Spec**: [spec.md](spec.md) |
**Research**: [research.md](research.md)

**Planning answers.** The Operator ruled in this session's question dialog on 24 December 2026: ADR-0096 "Accept"
(`run` and `action/1` included); the executor action list is a closed contract list; this Mission builds ADR-0051's
event registry. Every decision built here is Accepted: ADR-0050 d15–16 (lifecycle `on_transition` only), ADR-0051,
ADR-0053 d17, d25–28, ADR-0054 d11, ADR-0096. After the plan-point review the Operator ruled three more points in the
same dialog: the event registry gets its read route only ("Read route only"); `emit` is stored as `{namespace, type}`,
the joined form documented and the tuple form encouraged in the API docs; guards also resolve cross-pack assets
("Include guards"). The choices this plan makes inside the decisions are listed under "Charter's own choices".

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

## Charter's own choices (revised after the plan-point review, see plan-review.md)

1. **The closed list is in the packs contract.** `lifecycle.schema.json` types `executor_action` with an `enum`
   (`[land]`), as the `builtin:` list sits in `guard.schema.json` (ADR-0096 d4, open question 1(a) as ruled). The load
   translates that one schema failure (an `enum` failure at `on_transition/<n>/executor_action`) to the violation
   `executor_action_undeclared`. One parity test pins the schema enum, a Java `ExecutorAction` enum in `:missions` and the
   served `MissionLifecycleAction.executorAction` enum of the charter contract equal.
2. **Violation codes, not top-level refusal codes**: `executor_action_undeclared`, `event_unresolved` (an `emit` no
   registry of the closure lists, ADR-0051 d9) and `event_namespace_overlap` (two registries of one compose claim
   overlapping namespaces, ADR-0051 d6–7), each carried by `pack_unreadable` / `validation_failed`, listed in
   `CharterRefusalCode.yaml`'s violation list and in `PackCodesCoverageTest`. A `run` asset that is missing or not
   executable answers the guard refusals: `artifact_schema_error` same-pack, `pack_reference_pack_missing` /
   `pack_reference_artifact_missing` across packs.
3. **Action entry shape.** `{executor_action: <id>, config?}`, `{run: {asset, config?}}`, `{emit: <event>}`. `emit`
   takes no config (ADR-0051 d12).
4. **Cross-pack assets, for `run` and for guards** (Operator, 24 December: "Include guards"). `<pack>::asset:<id>`
   resolves through the referring artifact's pack's `depends_on` closure, pinned by the pack (ADR-0054 d11), judged at
   composition in `LifecycleCompose`. One mechanism serves both; today's same-pack-only refusal of a guard's cross-pack
   asset (an unbuilt gap) goes.
5. **Served shape.** `MissionLifecycleTransition.actions: [MissionLifecycleAction]`, required, defined complete in
   WP03 (`event` included). An action is a flat object `{kind: executor_action|run|emit, executorAction?, asset?:
   {pack, id}, event?: {namespace, type}, config?, source}`: `config` is compact JSON text, as `MissionGuardEntry.config`;
   `source` reuses `MissionGuardSource` with kind `lifecycle`; a `run` action carries `_links.asset` to the asset read
   (ADR-0089 d11: "embeds or links").
6. **Event registry routes** (Operator, 24 December: "Read route only"). `GET /packs/{packId}/artifacts/event_registry/{id}`
   (the snake token every literal read of the contract uses; ADR-0053 d23's kebab token was accepted and never built,
   raised with the Operator, not changed here) with its `Artifact` member and not-found answer; registration only within the
   whole pack; the per-kind `PUT` recorded as not built in ADR-0051. A node kind with no edge target, kept out of the
   contract's `NodeKind.yaml` (not a CRG node, ADR-0053 d28).
7. **`emit` storage** (Operator, 24 December): stored as `{namespace, type}` (ADR-0053 d25 stands). The joined form stays
   accepted when authored; the writer splits it by the matching registry entry of the closure. The pack schema, the
   pack-schema page and the API docs say the tuple form is preferred and why (a joined id splits only against the
   registries in force). The stored pair is what the author meant; if a dependency later re-claims a nested namespace,
   the pair no longer resolves and the pack is refused (`event_unresolved`) rather than silently re-split.
8. **Where overlap is judged.** At the registration closure (the pack and its `depends_on`) and at the activation
   compose, both tested.
9. **No relation is derived from `run`** (ADR-0053 d17 left it open): the asset is a reference judged through
   `REFERENCE_KINDS` and `mayBreakReferences`, as a guard's asset is, and no CRG edge is minted.

## Work packages

Sequential on the mission branch (one implementer, this session).

| WP | What | Depends on |
|---|---|---|
| WP01 | **Executor and run actions, same pack**: lifecycle schema `on_transition` (`executor_action` enum, `run`); `ExecutorAction` enum and parity test; domain `LifecycleAction`; DSO/YAML/binding read and write; `executor_action_undeclared` translation; `run` asset resolution and `executable` check; `baseline` lands on `approved -> done`, runs `carrier_lint` on one edge; round trip (`OPEN_MAPS`); packs CHANGELOG | — |
| WP02 | **Cross-pack assets** for `run` and guards through `depends_on` (choice 4); write path (`REFERENCE_KINDS`, `mayBreakReferences`: deleting a named asset is judged); tests incl. a lifecycle in pack B referenced from A with a bare `run` resolving in B | WP01 |
| WP03 | **Event registry kind plumbing** (no emit yet): schema, kernel, storage, contracts, every kind-enumerating test, the read route, `baseline` registry file; namespace overlap at registration closure and activation compose (`event_namespace_overlap`) | WP01 |
| WP04 | **Emit**: schema `emit` (both forms), resolution through the closure (`event_unresolved`), writer normalization, docs note on the preferred form, `baseline` emit; deleting a named registry is judged | WP03 |
| WP05 | **The read**: complete `MissionLifecycleAction` (choice 5), `actions` on every expanded edge, `ResolvedDefinition`, `DefinitionScope`, `MissionBodies`; scenarios on a dedicated fixture (land served, others `[]`, `*` expansion, each refusal by code); ETag changes with an action and 304 when unchanged; charter `changes/` fragment `### Breaking`; client regenerated | WP02, WP04 |
| WP06 | **Qualification** through the running jar and the generated client (as #871) | WP05 |
| WP07 | **Docs and closeout**: ADR-0050/0051/0053/0054/0096 amendments, pack-schema pages (+ `event-registry.md`), docs changelog, Open Packs draft issue, pre-PR review, draft PR | WP06 |

## Not built

`on_enter`, `on_exit`, actions on Mission-level step transitions, enhancement- or mission-type-added actions (#434),
`action.per` (#882), trust (#157), any execution.
