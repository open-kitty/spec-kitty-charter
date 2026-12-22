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
  `MissionGuardEntry`, `MissionGuardSource`, `MissionGuard`, `MissionStepTransition`, `MissionWorkPackageMove` and
  `MissionCompletesWhen`. Charter evaluates no guard and executes nothing: the reads supply the definition.
- A guard entry names its `source`: the lifecycle's own transition guard (`lifecycle`), the mission type's
  `add_guards` or a step transition's guard (`missionType`), or, on `getEffectiveMissionType` only, the
  `add_lifecycle_guards` of a step enhancement in force (`stepEnhancement`). Every entry of a transition applies, and
  any failing blocking entry blocks it; their order carries no meaning.
- A reference to another pack resolves through the referring pack's `depends_on` closure among the registered packs.
  A definition whose reference no longer resolves when it is read is a 500 `pack_unreadable`, and no partial
  definition is served.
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
  both the new client and those packs. A consumer that records the effective read records the new members only once
  its intake reads them: Core's governed intake keeps a fixed list of fields and drops the rest until it adopts this
  client (Crossroads Undertaking II).
