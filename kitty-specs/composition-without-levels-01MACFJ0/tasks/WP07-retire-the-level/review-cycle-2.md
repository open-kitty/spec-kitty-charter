---
affected_files: []
cycle_number: 2
mission_slug: composition-without-levels-01MACFJ0
reproduction_command:
reviewed_at: '2026-12-22T17:02:52Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP07
---

# WP07 review 2 (reviewer-renata): changes requested, one MEDIUM

Lane-g `b8216a517`. Everything from cycle 1 is resolved except the case below.

## Checks
- `compileJava` passes for every module, and so does `:contracts:check`.
- `:packs:wp07Test` passes, 45 tests with 0 failures.
- With the old `ClosureImpactCheck` from `5f7ed5f80`, three new tests fail:
  - both cases of `aWritesOwnBreak…`;
  - `aChainIsRegisteredAgainDependenciesFirst`.
- The 4 extra red test files are exactly the M2 changes. `WriteFactsTest`, `PromptFactsTest` and
  `DomainRepositoryServicePromptFactsTest` use `DeclaredSlot(…, false)`. `WholePackDrift` uses `loaded.warnings()`. None
  of them names a level symbol.

## Edge probes
These ran on the `UpgradeToSchemaTwoTest` rig, all at head.
- **hub/docs/base:**
  - the write that breaks the range is refused `pack_dependency_out_of_range`;
  - `docs` 2.0 is then accepted;
  - a later write that breaks the range is still refused.
- **team chain:** team first is refused `pack_unreadable`, naming base. Then base succeeds with `[team]`, and team
  succeeds with `[]`.
- **parent_pack to a pre-2.0 pack:**
  - a harmless write is accepted, naming `[docs]`;
  - a write that breaks the range is refused;
  - a written pack whose parent is pre-2.0 is refused `pack_unreadable`.
- **Two pre-2.0 packs:**
  - a harmless write gives `[docs, docs2]`;
  - a write that breaks the range is refused;
  - `docs`, then `docs2`, register.
- **The written pack is the only readable one:** it is accepted, naming `[docs, team]`.
- **Removing an artifact a readable dependent references, with a pre-2.0 pack present:** refused
  `artifact_referenced`. The control that keeps the artifact is accepted.

## MEDIUM

**M1. A reference into an absent pre-2.0 pack is not excused.** `ClosureImpactCheck.PreSchemaTwo`.

The §14.4 addendum excuses "the fault caused by that absence". Only the `depends_on` and `parent_pack` edge is dropped,
so a readable pack's reference into the absent pack still refuses.

Reproduced:
- `base` is pre-2.0;
- `docs` is pre-2.0 and its raw `depends_on` is `base`;
- `hub` is 2.0, depends on `docs` and on `base`, and has the edge `directive:D_ONE -> docs::directive:X_ONE`.

Results:
- registering `base` 2.0 is refused `pack_reference_pack_missing`, with the message "the compose holds no pack named
  docs";
- registering `docs` 2.0 is refused `pack_unreadable`, because it builds on the pre-2.0 `base`;
- the result is a deadlock. Removing `hub` is the only exit, or, for a read-only `hub`, re-provisioning it.
- The same thing happens without the deadlock when `docs` has no `depends_on`: a harmless `base` write is refused
  until `docs` is upgraded.

The precondition is a readable pack that builds on a pre-2.0 pack. Registration cannot create one (`requireNoneBuiltOn`),
but a read-only location re-provisioned out of order, or a hand-placed pack, can. That is the precondition of cycle 1's
H1, which was fixed.

Fix (small):
- also excuse reference faults whose target pack is one of the absent pre-2.0 packs, in the before-view and the
  after-view alike;
- add the deadlock above as a test.
