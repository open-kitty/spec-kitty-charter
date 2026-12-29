### Breaking

- **A lifecycle state may say that its contribution is not to be incorporated** (ADR-0099). A generated client must
  regenerate: the closed schema `MissionLifecycleState` gains the optional `incorporation`, with the one value `excluded`.
  Absent, the lifecycle declares nothing, and an executor that has to know refuses instead of inferring it. The resolved
  read's `ETag` covers it. A registration refuses a lifecycle in which a transition with `executor_action: land` enters or
  leaves such a state. `effective-mission-type-definition.feature` and `lifecycle-transition-actions.feature` pin these.
