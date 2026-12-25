### Breaking

- **A lifecycle edge of the resolved mission-type reads serves its actions** (ADR-0096 decisions 1 to 5;
  ADR-0050 decision 15; ADR-0053 decision 17). `MissionLifecycleTransition` gains the required `actions`, the edge's
  `on_transition` actions in authored order, empty when it declares none; a `"*"` or list `from` carries them onto every
  edge it expands to. Each is a `MissionLifecycleAction`: its `kind` (`executor_action`, `run` or `emit`), exactly the
  operand of that kind (`executorAction` from the closed list, first `land`; `asset` `{pack, id}`; `event`
  `{namespace, type}`), its `config` as compact JSON text, its `source` (a `MissionGuardSource` of kind `lifecycle`) and
  `_links`, which name a `run`'s asset read in the read's scope. The read's `ETag` covers the actions. A generated
  client must regenerate: the closed response schema gains a required member. The `violation` code
  `executor_action_undeclared` refuses a registration whose lifecycle names an executor action outside the list.
  `MissionGuard.implementedBy` may now be `<pack>::asset:<id>`, an asset of a pack in the guard's pack's `depends_on`
  closure (ADR-0054 decision 11), linked only when the asset is in the guard's own pack and, under an activation, that
  pack's copy is the one in force (as a `run`'s is). Another pack's asset that is not executable is refused with the
  violation `artifact_schema_error`: `422 validation_failed` on a registration and on an activation write that proposes
  the packs, `500 pack_unreadable` on a composing read. The same holds, where those writes answered `500` before, for
  a step's `work_package_moves` or `completes_when` and an `add_guards` or `add_lifecycle_guards` entry that does not
  fit the lifecycle (ADR-0089, Amendment 2026-12-25). So does an unresolved substep delegation
  (`substep_delegation_unresolved`) on an activation write that proposes the packs, `500` before and still `500` on a
  composing read and on a write that keeps the packs.
  `lifecycle-transition-actions.feature` pins the reads, the tag and the refusals.
  `executor_action`: it is an authored invocation of an execution capability, not a special meaning attached to 'approved' or 'done'; Core remains responsible for safe incorporation and truthful recording of the operation's outcome; a failed operation must not falsely record successful completion.
- **The event registry kind** (ADR-0051, built). `TaxonomyKind` gains `event_registry`, and `Artifact` gains the
  `oneOf` member `eventRegistry`: a client with a closed enum must regenerate. A new read, `getPackEventRegistry` (tag
  `EventRegistries`), answers one registry at `GET /packs/{packId}/artifacts/event_registry/{artifactId}` in the
  `Artifact` envelope, member `eventRegistry` (`EventRegistry`, `EventRegistryEntry`, parameter `EventRegistryId`),
  with the pack revision as its `ETag`, `404 pack_not_found` and then `404 artifact_not_found`. A registry is
  registered within its whole pack; there is no per-kind write. Two entries of one registry may not join to one
  identifier. A composed closure is refused with the violation `event_namespace_overlap` when two registries claim
  namespaces equal or nested on a dot boundary, and with the violation `event_unresolved` when an `emit` names no single
  entry of a registry in its pack's `depends_on` closure: a registration, and a `createActivation` or
  `replaceActivation` that names packs other than those the activation builds on, answer `422 validation_failed`; a
  composing read, and a write that keeps the packs, answer `500 pack_unreadable`. An `emit` written joined is served as
  the `{namespace, type}` of the entry it resolved to. `MissionGuardSource` now also sources actions. The scenarios
  change: `offering.feature` (the taxonomy), `every-operation.feature`, `unexpected-failure.feature` and
  `read-refusals.feature` (rows for the new read), `switch-gate.yaml` (`getPackEventRegistry`), and the new
  `lifecycle-transition-actions.feature` and `event-registries.feature`.
