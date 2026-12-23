### Breaking

- The mission-type reads carry the definition a governed executor interprets (ADR-0089 decision 11).
  `getPackMissionType` and `getEffectiveMissionType` answer `MissionType.workPackageLifecycle` when the type references
  a work-package lifecycle: the lifecycle, resolved in the pack that holds it, with its states (each with its optional
  `outcome`, ADR-0089 decision 12) and its transitions expanded to one per source state, each with every guard entry
  that applies to it. They answer `MissionType.guards`, which is required: the definition of every guard the answer
  names, `[]` when it names none. Each item of `steps` answers its effective `transitions` (the authored ones, or the
  one implicit transition to the next step or `end`; absent on an on-demand step), and its `workPackageMoves` and
  `completesWhen` when it states them. `getPackMissionStep` and `getEffectiveMissionStep` answer the same three step
  members. New schemas: `MissionWorkPackageLifecycle`, `MissionLifecycleState`, `MissionLifecycleTransition`,
  `MissionGuardEntry`, `MissionGuardSource`, `MissionGuard`, `MissionGuardLimits`, `MissionStepTransition`,
  `MissionWorkPackageMove` and
  `MissionCompletesWhen`. Charter evaluates no guard and executes nothing: the reads supply the definition.
- A guard entry names its `source`: the lifecycle's own transition guard (`lifecycle`), the mission type's
  `add_guards` or a step transition's guard (`mission_type`), or, on `getEffectiveMissionType` only, the
  `add_lifecycle_guards` of a step enhancement in force (`step_enhancement`). Every entry of a transition applies, and
  any failing blocking entry blocks it; their order carries no meaning.
- A reference to another pack resolves through the referring pack's `depends_on` closure: under an activation among the
  packs of its composed closure, on a pack-scoped read among the registered packs. The mission-type, step and skeleton
  reads answer a 500 `pack_unreadable`, and serve no partial definition, when a reference no longer resolves, when an
  added guard addresses no edge of the lifecycle, or when a step enhancement in force adds lifecycle guards to a type
  that names no lifecycle. Under a layer merge, an enhancement written for one version of a type meets the winning
  version, so the read refuses while the winner's lifecycle lacks the edge. Entries are listed lifecycle first, then
  the mission type's, then each enhancement's in the order of the prompt's fragments: a stable order, which carries no
  meaning.
- A guard's `config` and `configSchema` are compact JSON text, keys in authored order, as a styleguide's
  structural-lint config is: a closed response object admits no open object.
- `getEffectiveMissionType`, `getEffectiveMissionStep` and `getEffectiveMissionSkeleton` answer an `ETag` and honour
  `If-None-Match` with a 304 (#821), as the other effective reads do: the tag changes with the activation's revision
  and with any file of a pack of the activation's closure. Every refusal comes before the tag is compared.
- Packs already registered with lifecycle or guard files: nothing an earlier release accepted is refused now, and no
  re-registration is needed. Those files are now served, but only inside the definition of a mission type that
  references the lifecycle (`work_package_lifecycle`): there is still no kind read of a lifecycle or a guard, so
  `/packs/{packId}/artifacts/lifecycle/{id}` and the guard reads keep their 404 and 422, and a lifecycle that no
  mission type references is served nowhere. One rule is relaxed: a lifecycle's guard written with another pack's name,
  which earlier releases refused at registration, now loads and is judged against the pack's `depends_on` closure when
  the packs compose.
- Consumers: regenerate your client. The closed `MissionType` schema gains the required `guards`, so a client
  generated from the previous contract fails to read it. Serving the lifecycle content also needs packs whose
  descriptors state `schema_version` "2.0" (Keystone S2; the Open Packs release that adopts it), so a consumer adopts
  both the new client and those packs.
