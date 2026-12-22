---
work_package_id: WP07
title: 'Retire the level: storage, identity, placement, diagnostics, the upgrade path and the fingerprint guarantee'
dependencies:
- WP03
- WP04
requirement_refs:
- FR-022
- FR-023
- FR-024
- FR-028
planning_base_branch: feat/keystone-s2-levels-out
merge_target_branch: feat/keystone-s2-levels-out
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s2-levels-out. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s2-levels-out unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-composition-without-levels-01MACFJ0
base_commit: a8240f965a4990183b82e716d1286975a21f2049
created_at: '2026-12-22T14:46:04.246332+00:00'
subtasks:
- T022
- T023
- T024
- T025
- T026
- T027
phase: Phase 4 - Level retirement
history:
- at: '2026-12-22T00:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/
create_intent:
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/ListingDeterminismPropertyTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/UpgradeToSchemaTwoTest.java
execution_mode: code_change
model: ''
owned_files:
- service/kernel/src/main/java/ai/speckitty/charter/kernel/domain/PackLevel.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/ConfiguredPack.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/PackLocation.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/PackRoot.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/StorageRootLocations.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/FileSystemPackSources.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/DomainRoundTrip.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/ConfigRoot.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/DomainRepositoryService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackRegistrationService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/Diagnostic.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/ClosureImpactCheck.java
- service/pack-validation/src/main/java/ai/speckitty/charter/packvalidation/placement/LevelRules.java
- service/pack-validation/src/main/java/ai/speckitty/charter/packvalidation/placement/OrgFragmentRules.java
- service/pack-validation/src/main/java/ai/speckitty/charter/packvalidation/placement/PlacementCodes.java
- service/pack-validation/src/main/java/ai/speckitty/charter/packvalidation/placement/Placement.java
- service/pack-validation/src/main/java/ai/speckitty/charter/packvalidation/PackCheck.java
- service/pack-validation/src/main/java/ai/speckitty/charter/packvalidation/set/PackSetCheck.java
- service/pack-validation/src/main/java/ai/speckitty/charter/packvalidation/set/PackSetVerdict.java
- service/pack-doctor/src/main/java/ai/speckitty/charter/packdoctor/Arguments.java
- service/pack-doctor/src/main/java/ai/speckitty/charter/packdoctor/ConfigRoot.java
- service/pack-doctor/src/main/java/ai/speckitty/charter/packdoctor/ReportWriter.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/StorageRootLocationsTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/ListingDeterminismPropertyTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/UpgradeToSchemaTwoTest.java
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP07 - Retire the level: storage, identity, placement, diagnostics, the upgrade path and the fingerprint guarantee

## ⚡ Do This First: Load Agent Profile

Use the `/spk-charter-profile-load` skill to load the agent profile specified in the frontmatter, and behave
according to its guidance before parsing the rest of this prompt.

- **Profile**: `java-jenny`
- **Role**: `implementer`
- **Agent/tool**: `claude`

If no profile is specified, run `spec-kitty agent profile list` and select the best match for this work package's
`task_type` and `authoritative_surface`.

---

## Objective

Remove the pack level as a concept from storage, registration, placement and diagnostics, keep the label as pass-through only, implement the 2.0 upgrade path exactly as designed (DC-24 and the impact-check rule), and replace #823's built-in-first assertion with a property test of the fingerprint determinism guarantee.

## Context

- Design §10 (what S1 landed and left), §14.3, §14.4 (the upgrade path and the gate table), §14.7, §14.8 (the guarantee and the new test).
- #844 (refusal order on a linked-out pack) is not changed here: the location check stays first.
- After this WP, `PackLevel` no longer compiles anywhere: WP08's script fixes the 191 test files mechanically.
- Depends on: WP03, WP04 (serial order WP01 → WP02 → WP03/WP04 → WP07 → WP08 → WP05 → WP06).
- Requirements: FR-022, FR-023, FR-024, FR-028.

## Rules that bind every work package of this Mission

- **Source of truth**: `design.md` (sections cited below), `spec.md`, `plan.md`, `data-model.md` and
  `contracts/composition-without-levels-contract-fragments.md` in the mission directory. ADR-0095 records the decisions.
- **Canonical model** (`.kittify/charter/charter.md`): no legacy reader, no deprecation window, no compatibility layer;
  tests and examples carry only the canonical shape, except error-handling fixtures.
- **No new tier and no level semantics** (R9, DC-20): nothing may read `pack_level` for meaning; it is a free display
  label passed through as authored.
- **Not to do** (the Operator's qualification): superseded tests are not kept by reproducing the old implementation.
  For example, no built-in-first sort is kept only so that a test passes; retire the test and verify the guarantee it
  protected directly.
- **Out-of-map edits**: the committed migration scripts (WP01's descriptor script, WP08's level script) edit files that
  other WPs own. Those edits are mechanical, re-runnable and reviewed as the script plus its diff; any other edit
  outside `owned_files` needs a one-line rationale in the commit message.
- **Known transient red**: from WP02 until WP05 hands off, the contract scenarios (`:deployable` Cucumber suite) whose
  outcome was decided by level, by a bare same-id redefinition or by an unrelated cross-level replacement may fail,
  and only those. Every unit test and every other check must be green at each hand-off; name the failing scenarios
  in the hand-off note.
- Gate before hand-off: `./gradlew verifyAll` on Java 25 (with the transient-red allowance above). Mutation testing is
  optional, targeted and triaged (ADR-0062); no score is asked for.

## Subtasks

### T022

Delete `PackLevel`; `ConfiguredPack(id)`, `PackLocation(name, root)`, `PackRoot(name, locator)`; storage serves a pack by its directory and lists by configured id (the built-in-first sort goes).

### T023

The identity check keeps only `pack_id` (S1's DC4 level clause goes); DC-24: for a stored descriptor that fails the schema, registration and removal read only the raw `pack_id`, `name` and `pack_version`, across every gate of design §14.4's table; the uniqueness skip in `requireFreePackId`/`requireFreeName` is fixed.

### T024

The pre-2.0 refusal: `pack_unreadable` at `/schema_version` (or `/overrides/<n>`) with the remedy text of design §14.4; the impact-check rule that a fault caused only by another pack's pre-2.0 descriptor does not refuse a write (in `ClosureImpactCheck`, which this WP owns).

### T025

Retire `LevelRules`, `OrgFragmentRules`, `PACK_LEVEL_MISSING`, its violation twin, `PACK_LEVEL_MISMATCH`, `ORG_FRAGMENT_MISSING`, `PackSetCheck`'s `NO_LEVEL`; pack-doctor `--pack <dir>` takes no level, `ConfigRoot` and `ReportWriter` carry none.

### T026

`ListingDeterminismPropertyTest` (design §14.8): entries fed in every permutation give the same `all()` and `fingerprint()`; a `built-in` label gets no position; a content, membership or name change moves the fingerprint and a restore restores it; the same for `charter-closure/v2`. Retire `everyDirectoryIsAPackAtTheLevelItDeclares` and `:338`'s positional listing.

### T027

`UpgradeToSchemaTwoTest`: replace over an unversioned, a `"1.0"` and an old-entry stored descriptor; a two-pack chain re-registered dependencies first; a read-only location gives its re-provision remedy; #844's order is unchanged (location check first).

## Definition of Done

- `PackLevel` deleted; no main class names it.
- The upgrade tests pass, including the dependency-first chain and the deadlock case.
- The property test replaces the built-in-first assertion; the sort is by configured id.
- Main code compiles; test compilation is restored by WP08 (declared in the hand-off).

## Risks

- Raw identity read drifting into a legacy reader: read only the three scalars, never the old shape.
- The impact-check rule loosening real faults: it applies only to faults whose sole cause is another pack's pre-2.0 descriptor.

## Reviewer guidance

- Check each change against the cited design section, not against the incumbent code.
- Check that nothing reads `pack_level` for meaning, and that no test was kept by reproducing old behaviour.
- Check the hand-off note: transient-red scenarios named (WP02 to WP08), out-of-map edits listed with rationale.

## Branch Strategy

- Planning branch and final merge target: `feat/keystone-s2-levels-out` (then one pull request to `main`, which the
  Operator merges). Never commit on `main`.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not pick a base branch by hand.
- Implement with: `spec-kitty agent action implement WP07 --agent claude --mission composition-without-levels-01MACFJ0`
- Every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.

## Runner amendment (22 Dec, after WP03 and WP04 hand-offs)

Assigned to this WP, which depends on both and removes `PackLevel` from main code:

1. **The prompt-slot warning for unversioned descriptors.** DC-12 makes it unreachable except for an unreadable descriptor. Retire its code path, its `Diagnostic` and refusal codes, and its charter contract surfaces (WP04 deferred them for size: about 30 files, `Diagnostic.java` among them). The scenarios were retired in WP01. WP06 records the retirement in the ADR-0066 note.
2. **`pack_level_mismatch` and `pack_level_missing`** leave the charter contract together with the `RefusalCode` and `Diagnostic.Code` constants (T025). `WireTokenParityTest` ties them.
3. **The last level carriers:** `MergedClosure.Winner.level`, `OfferingEntry.level` and `ClosureView.Holder.level`, which only `ClosureView` reads.
4. **The closure tag text.** The 18 contract and doc files that describe `charter-closure/v1` as "configured id and level" now describe `charter-closure/v2` (DC-25; the code is WP03's). The floor texts follow DC-2.
5. **The `ClosureImpactCheck:73` Javadoc** ("at each level").
6. **The duplicated preset-winner rule** in `ClosureQueries` and `LayerMerge.mergedPresets`: share one function, or pin the two with a parity test.
