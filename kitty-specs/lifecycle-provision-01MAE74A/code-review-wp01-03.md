# Code review of WP01 to WP03 (in-session subagent), 22 December 2026

**Arrangement.** One in-session subagent reviewed commit `bf4019a35` with correctness and contract lenses. The review
was read-only and ran no builds, because a build was running in the worktree. It read the diff against ADR-0089,
ADR-0050 and plan.md, and checked the claims about removal dependents in the source. The fixes are in `965351c9e`; their
tests ran.

**Limitation.** The reviewer did not run the code. The runner's full module runs are the behavioural evidence:

- `:packs` 7912 tests;
- `:pack-validation` 530;
- `:missions` 160;
- `:missions-edge` 67;
- `:contracts` 332;
- `:activations`, `:pack-doctor`, `:profiles` and `:routing`, all green before the fixes.

The full `:packs` and `:pack-validation` suites are rerun after the fixes.

| # | Severity | Finding | Disposition |
|---|---|---|---|
| M1 | MEDIUM | A bare lifecycle or guard id held only by another pack is refused per pack as "which the pack does not hold". It is not refused as `pack_reference_unqualified` at composition, which ADR-0053 decision 7 names | **Decided, not changed.** ADR-0089 decision 10 makes a bare id name the referring artifact's own pack. A lifecycle's bare guard entries are already judged that way, and the per-pack closure refuses a bare id it does not hold before any composition. Deferring it would let a pack with a typo load clean when validated alone. Recorded here for the PR's "Decisions" |
| M2 | MEDIUM | One fault got two codes: a bare enhancement guard was `pack_reference_artifact_missing` at composition, while a mission type's is `artifact_schema_error` | **Fixed.** A bare guard is refused in the per-pack words and code, and as "which does not close" when held |
| L1 | LOW | A target type left out was reported as "has no work_package_lifecycle" | **Fixed.** Every closing type is carried, and an absent type is left to its own fault or to C37 |
| L2 | LOW | A target outside the enhancer's `depends_on` got two faults | **Fixed.** Left to C37 |
| L3 | LOW | Cascades stop at the mission type: a lifecycle that fails only because its guard does not close is worded "which the pack does not hold" | **Not done.** The wording is pre-existing, and existing assertions pin it (`GuardAndLifecycleLoadTest`, `ClosureSymmetryTest`); changing it changes refusal texts outside this Mission. The new mission-type cascades name their cause first |
| L4 | LOW | `WriteFacts` carries stale lifecycle facts, and `mayBreakReferences` says nothing names a lifecycle | **Fixed.** `withoutArtifact` drops the removed artifact's lifecycle facts. A lifecycle removal re-judges references. No per-file mission-type, lifecycle or enhancement write route exists today; the facts note says such a route must rebuild them |
| N1 | NIT | The composition checked added guards before the lifecycle; the per-pack closure does the reverse | **Fixed** (same order) |
| N2 | NIT | `StepEnhancement.GuardEntry` duplicates the missions domain's | **Kept.** The packs domain may not name the missions domain (`SLICES_DO_NOT_CROSS`) |
| N3 | NIT | The convenience `LifecycleView(urn, id, transitions)` constructor is a trap | **Kept.** Existing closure tests use it; its Javadoc says it views guard entries only |
| T | — | Test gaps | **Fixed.** Tests added for: an enhancement on no edge, a bare enhancement guard, an added guard outside `depends_on`, and a self-qualified lifecycle |

The review found sound: the `"*"` expansion, every ADR-0089 decision 7 refusal with none invented, ADR-0050
decisions 8–11, the round trip, the resolution of enhancement targets, and the removal-dependents claim.

## Second pass, 22 Dec: the work after the review above

An in-session subagent read the commits after the review above, read-only (the outcome, the resolver, the method
splits and the docs). No HIGH. Each finding and what was done:

- **MEDIUM: an added-guards entry that addresses no edge was dropped unseen**, and an enhancement on a type without a
  lifecycle was ignored, so a blocking guard could vanish from the definition. Fixed: the resolver refuses both
  (`Unresolved`, which the reads answer `pack_unreadable`), with a test.
- **LOW: the packs CHANGELOG's "nothing an earlier release accepted is refused now" was too broad**: `end` as a step id is
  refused now. Fixed: the sentence names lifecycle and guard files, and `### Breaking` records the `end` refusal.
- **LOW: ADR-0089's front matter did not record its amendment.** Fixed.
- **LOW: the resolver took the lifecycle it was given without checking it is the one referenced.** Fixed: another one is
  refused, with a test.
- **NIT: the outcome rule reports the keyword `const`.** No change: the mission type's cross-field rules report `const`
  too, so a client sees one keyword for them.
