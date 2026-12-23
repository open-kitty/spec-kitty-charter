### Breaking

- **A write refuses lifecycle guards for an edge the winning lifecycle lacks: 422 `lifecycle_edge_missing`**
  (ADR-0089 decision 6; the Architect's ruling of 23 December 2026, refused at write). Composition already judged a
  step enhancement's `add_lifecycle_guards` against the version of the mission type its target pack holds. When
  another pack replaces that type, the version in force can reference a lifecycle that lacks the edge, or no lifecycle
  at all. The write that set that up used to be accepted, and only the activation's mission-type reads refused the
  definition, with 500 `pack_unreadable`. The write is now refused first, with the new code, whose detail names the
  enhancement, its pack, the edge and the version in force by its pack and `pack_version`:
  - **an activation write** (`createActivation`, `replaceActivation`, `selectActivationArtifact`,
    `unselectActivationArtifact`, `deactivateActivationArtifact`, `reactivateActivationArtifact`,
    `applyActivationPreset`), before the document is stored;
  - **a registration, and each impact-checked pack write, can now be refused for leaving a stored activation
    mismatched**: the gate judges every stored activation whose closure the write joins, and names it in the detail.

  A stored activation already in that state refuses every registration and impact-checked pack write whose closure it
  shares, unrelated ones included, until it is fixed: unselect or deactivate the enhancement, or change the packs; the
  detail names it.

  A mission type not in force is not judged. The reads are unchanged and never raise the code: a stored activation in
  that state is read as before, and its mission-type reads (`getEffectiveMissionType`, `getEffectiveMissionStep`,
  `getEffectiveMissionSkeleton`) refuse its definition with 500 `pack_unreadable`, as they did. A consumer that
  registers packs or writes activations handles the new 422 code; a pack set that relied on the write being accepted
  drops those guards, or addresses an edge the version in force has.
