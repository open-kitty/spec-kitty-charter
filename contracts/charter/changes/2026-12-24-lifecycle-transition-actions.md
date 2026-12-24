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
  closure (ADR-0054 decision 11), linked only when the asset is in the guard's own pack.
  `lifecycle-transition-actions.feature` pins the reads, the tag and the refusals.
