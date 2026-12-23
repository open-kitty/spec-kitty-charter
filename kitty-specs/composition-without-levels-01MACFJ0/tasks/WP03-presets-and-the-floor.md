---
work_package_id: WP03
title: 'Presets and the floor: dependency winner with a preset entry, the closure-wide union, the closure tag'
dependencies:
- WP02
requirement_refs:
- FR-011
- FR-012
- FR-019
- FR-026
planning_base_branch: feat/keystone-s2-levels-out
merge_target_branch: feat/keystone-s2-levels-out
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s2-levels-out. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s2-levels-out unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-composition-without-levels-01MACFJ0
base_commit: 28d2046da7e6f3c4833dd4de184c54c783472f51
created_at: '2026-12-22T11:43:18.860049+00:00'
subtasks:
- T013
- T014
- T015
- T016
phase: Phase 2 - Composition
history:
- at: '2026-12-22T00:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/application/
create_intent:
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PresetWithoutLevelsTest.java
execution_mode: code_change
model: ''
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/RequiredFloor.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/ClosureQueries.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/ClosureView.java
- service/activations/src/main/java/ai/speckitty/charter/activations/application/ActivationPresetService.java
- service/activations/src/main/java/ai/speckitty/charter/activations/domain/PresetRules.java
- service/packs/src/test/java/ai/speckitty/charter/packs/domain/RequiredFloorTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PresetWithoutLevelsTest.java
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP03 - Presets and the floor: dependency winner with a preset entry, the closure-wide union, the closure tag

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

Carry out ruling B with its refinements as decided: the copy whose selection applies follows dependency order and needs an explicit preset replacement entry (DC-7), and the floor is the union of every governing preset copy in the closure (DC-2). The closure digest loses its level input.

## Context

- Design §6 (presets, the DC-7 reconciliation with ruling B), §7 (the `ClosureQueries` rows), §14.8 (the closure tag).
- `LayerMerge.mergedPresets`, `floorOf` and `presetContests` are changed in WP02 (its T010). This WP owns the query and activation side: `RequiredFloor`, `ClosureQueries`, `ClosureView`, `ActivationPresetService`, `PresetRules`, and the preset tests.
- Nothing new is stored on activations (DC-2).
- Depends on: WP02 (serial order WP01 → WP02 → WP03/WP04 → WP07 → WP08 → WP05 → WP06).
- Requirements: FR-011, FR-012, FR-019, FR-026.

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

### T013

The preset winner on the query side: `ClosureQueries.winningPresets` follows the dependency winner gated by the preset replacement entry (DC-7, DC-17), as WP02 implements it in `LayerMerge` and `presetContests` (WP02's files; do not edit them here).

### T014

The floor: the union of the must-have items of every governing copy in the closure (DC-2), per closure, no level; `copiesInForceAtEachLevel` goes; `ClosureView.floor` and the floor sites of design §6 lose only the level.

### T015

`closureFingerprint` drops the level input; the tag becomes `charter-closure/v2` in code (DC-25; contract text in WP04).

### T016

`PresetWithoutLevelsTest`: a dependent's copy applies with an entry and is refused without one; a parent's must-have stays required under the child's copy (C31, R4); a governing preset never applied still binds (DC-2); unordered holders refused.

## Definition of Done

- The floor scenarios of spec US3 pass as unit tests.
- `closureFingerprint` reads no level; its tag constant is `charter-closure/v2`.
- Unit tests green.

## Risks

- Floor computed in two places (merge and query): keep one rule.

## Reviewer guidance

- Check each change against the cited design section, not against the incumbent code.
- Check that nothing reads `pack_level` for meaning, and that no test was kept by reproducing old behaviour.
- Check the hand-off note: transient-red scenarios named (WP02 to WP08), out-of-map edits listed with rationale.

## Branch Strategy

- Planning branch and final merge target: `feat/keystone-s2-levels-out` (then one pull request to `main`, which the
  Operator merges). Never commit on `main`.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not pick a base branch by hand.
- Implement with: `spec-kitty agent action implement WP03 --agent claude --mission composition-without-levels-01MACFJ0`
- Every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.


## Runner amendment (22 Dec, after WP02 review cycle 1)

A level site that the design inventory missed: `ClosureView.versionsWithin` (about `ClosureView.java:1270-1290`, the #717 pin read) still picks copies by level. Make it pick by the dependency winner, as the rest of this WP's `ClosureView` changes do. Add or rewrite a test that pins the guarantee: the pinned version read follows the dependency winner and is deterministic.
