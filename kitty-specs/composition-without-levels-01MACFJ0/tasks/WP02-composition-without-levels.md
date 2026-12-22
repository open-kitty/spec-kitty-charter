---
work_package_id: WP02
title: 'Composition without levels: winner, contests, replacement, settlement and a5'
dependencies:
- WP01
requirement_refs:
- FR-001
- FR-002
- FR-003
- FR-004
- FR-006
- FR-007
- FR-009
- FR-015
- NFR-003
- C-003
- C-006
- FR-008
planning_base_branch: feat/keystone-s2-levels-out
merge_target_branch: feat/keystone-s2-levels-out
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s2-levels-out. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s2-levels-out unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-composition-without-levels-01MACFJ0
base_commit: c4f28fc2ef1edfe9f87b56f2e2ee7760ef015378
created_at: '2026-12-22T08:46:39.751111+00:00'
subtasks:
- T007
- T008
- T009
- T010
- T011
- T012
phase: Phase 2 - Composition
history:
- at: '2026-12-22T00:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/domain/
create_intent:
- service/packs/src/test/java/ai/speckitty/charter/packs/domain/CompositionWithoutLevelsTest.java
execution_mode: code_change
model: ''
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/PackCompositionResolver.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/LayerMerge.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/LayerOverride.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/MergedClosure.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/PackGraph.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/StepHolding.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/rules/EdgeIndexRules.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/PackCodes.java
- service/kernel/src/main/java/ai/speckitty/charter/kernel/domain/RefusalCode.java
- service/web-transport/src/main/java/ai/speckitty/charter/web/RefusalHandler.java
- service/pack-doctor/src/main/java/ai/speckitty/charter/packdoctor/Problems.java
- service/packs/src/test/java/ai/speckitty/charter/packs/domain/LayerMergeTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/domain/PackCompositionResolverTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/domain/CompositionWithoutLevelsTest.java
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP02 - Composition without levels: winner, contests, replacement, settlement and a5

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

Replace level ordering in composition with dependency precedence and explicit entries, exactly as design §3 specifies: the winner is the holder that builds on every other holder; unordered holders contest; only a common dependent settles; settlers follow a5 as refined by DC-6; bare redefinitions are refused; integrity holds (C21, DC-5).

## Context

- Design §2 (the decision diagram), §3 (the algorithm, the refusal table), §7 (the level sites), §8 (behaviour changes), §11 (Decided: DC-5, DC-6; Charter's: DC-13, DC-15, DC-16, DC-18).
- One settlement function serves the compose and the merge, as `PackCompositionResolver.settle` does today.
- The level is still present in `ConfiguredPack` until WP07: do not read it here; do not delete it here.
- Known transient red begins here (contract scenarios), until WP05.
- Depends on: WP01 (serial order WP01 → WP02 → WP03/WP04 → WP07 → WP08 → WP05 → WP06).
- Requirements: FR-001, FR-002, FR-003, FR-004, FR-006, FR-007, FR-009, FR-015, NFR-003, C-003, C-006.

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

### T007

Cycles first: `compose` judges C6 before any per-id rule; no per-id rule runs over a cyclic closure (design §3 precondition).

### T008

Winner and contests by maximal holders over `buildsOn`; direct-replacement rule (a1) with `pack_sibling_conflict` for a bare redefinition; structural entry validity (DC-16); change contests separate (DC-15).

### T009

Settlement: counting settlers only; non-counting entries ignored and named only when unsettled (DC-13); a5 with agreement (DC-6, DC-18: same contest and member); integrity by C21 per replacement and DC-5 for displaced copies, with the unsettleable remedy text.

### T010

Steps follow their mission type (design §3 Steps); `LayerOverride` records as design §3 Records; `LayerOverride.Side` without level. The preset paths in this WP's files also change here: `LayerMerge.mergedPresets` picks the dependency winner gated by the preset replacement entry (DC-7), its floor is the union over every governing copy with `copiesInForceAtEachLevel` gone (DC-2), and `PackCompositionResolver.presetContests` judges unordered holders by `buildsOn` (design §6). WP03 builds the query and activation side on them.

### T011

Retire `LEVEL_VIOLATION` (`levelViolation`, `rank`, `RefusalCode.PACK_LEVEL_VIOLATION`, `PackCodes`, `RefusalHandler`, pack-doctor `Problems`); `STABLE_ORDER` ties by configured id; `EdgeIndexRules` message without level.

### T012

`CompositionWithoutLevelsTest`: one test per row of design §3's refusal table and per §8 behaviour change, each with its passing twin; a permutation property (packs and roots reversed give identical answers, NFR-003).

## Definition of Done

- No composition code reads `configured().level()` or `PackLevel` (grep in the files this WP owns).
- Every refusal row of design §3 has a test and a passing twin; the permutation property holds.
- `pack_level_violation` is no longer raised.
- Unit tests green; only the declared contract scenarios red.

## Risks

- Two functions drifting between compose and merge: keep one settlement function.
- Order-dependent naming in refusals: names follow the stable order, never decide.

## Reviewer guidance

- Check each change against the cited design section, not against the incumbent code.
- Check that nothing reads `pack_level` for meaning, and that no test was kept by reproducing old behaviour.
- Check the hand-off note: transient-red scenarios named (WP02 to WP08), out-of-map edits listed with rationale.

## Branch Strategy

- Planning branch and final merge target: `feat/keystone-s2-levels-out` (then one pull request to `main`, which the
  Operator merges). Never commit on `main`.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not pick a base branch by hand.
- Implement with: `spec-kitty agent action implement WP02 --agent claude --mission composition-without-levels-01MACFJ0`
- Every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.
