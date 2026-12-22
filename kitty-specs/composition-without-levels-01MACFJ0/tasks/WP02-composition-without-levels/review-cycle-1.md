---
affected_files: []
cycle_number: 1
mission_slug: composition-without-levels-01MACFJ0
reproduction_command:
reviewed_at: '2026-12-22T10:51:03Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP02
---

# WP02 review (reviewer-renata), cycle 1: changes requested

No HIGH. The core is sound. Precedence is the maximal holder over `buildsOn`. No level, order or name decides an outcome: the stable order only names packs and orders lists. Cycles are judged first. One `settle` function serves the compose and the merge. C21 is judged per direct replacement over the closure without the replacer, and DC-5 judges each displaced contestant without the member and the deciding settlers. Probes: disabling the bare same-id refusal turns 3 tests red; making the minimal holder win turns 17 red; dropping the DC-5 displacements turns 4 red. All were restored. The unit suites of packs, activations, kernel, web-transport and pack-doctor are green. My own `:deployable:test` run gives the same 152 reds, and each falls in an allowed class.

**MEDIUM-1: the DoD and T010 are not met.**
- `LayerMerge.java:353-370` reads `pack.configured().level()` into `Winner` and `LayerOverride.Side`.
- `LayerOverride.java:4,26-37` and `MergedClosure.java:4,110,125` still carry `PackLevel`.
- These reads decide nothing (verified). But the WP's DoD says "no composition code reads `configured().level()` or `PackLevel`", T010 says "`LayerOverride.Side` without level", and WP04 does not own these files.
- Fix, either way: remove the level now, with the readers in `ClosureViewSession` and `ClosureView` taking the level from the configured entry until WP04. Or get the operator to accept moving this to WP04, and add these files and the subtask to WP04.

**LOW-1:** the new public 4-arg `MergedClosure(...)` constructor (`MergedClosure.java:156`) has no production caller, only tests (anti-pattern 1). Use the canonical constructor in the tests.

**LOW-2:** `CompositionRulesTest` retired `everyContestingPairIsReported` without a rewrite. That test pinned two things: three unordered holders give every pair, and one pack listing a preset id twice counts once. `presetContests` still does both, but no test pins them. Rewrite the test over an acyclic closure (near `CompositionRulesTest.java:1043`).

**LOW-3:** `CompositionGoldenTest.java:275` and the golden key `a-member-beside-the-distribution-pack-is-refused` now compose (DC-13). Rename the case to the guarantee it pins.

**Escalation (outside WP02):** `ClosureView.java:1270-1290` (`versionsWithin`, the #717 pin read) still picks copies "at the most derived level" through an `EnumMap<PackLevel>`. The design's §7 inventory misses this site and no WP owns it. WP07's deletion of `PackLevel` will meet it with no design.

**Hand-off note:** 7 reds fall outside the three named classes:
- composition.feature ×6 are red only because the refusal detail no longer says "at <level>";
- registration-state is red because the listing order is now the id-only stable order.

Both are consequences of retiring the level. Name them that way in the hand-off. The switch-gate executionError lists only operations whose scenarios are all red; it is a consequence.
