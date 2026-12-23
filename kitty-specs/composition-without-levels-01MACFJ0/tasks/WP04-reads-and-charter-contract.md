---
work_package_id: WP04
title: 'Reads and the charter contract: no PackLevel, the label on OfferingPack, the deciding overrider order'
dependencies:
- WP02
requirement_refs:
- FR-008
- FR-010
- FR-018
- FR-020
planning_base_branch: feat/keystone-s2-levels-out
merge_target_branch: feat/keystone-s2-levels-out
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s2-levels-out. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s2-levels-out unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-composition-without-levels-01MACFJ0
base_commit: b93cf438222a29f9a79721a598771fbf3efb8a80
created_at: '2026-12-22T11:42:52.027624+00:00'
subtasks:
- T017
- T018
- T019
- T020
- T021
phase: Phase 3 - Contract and reads
history:
- at: '2026-12-22T00:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: contracts/charter/schemas/
create_intent:
- contracts/charter/changes/2026-12-22-composition-without-levels.md
execution_mode: code_change
model: ''
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/LayerOverride.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/MergedClosure.java
- contracts/charter/schemas/PackLevel.yaml
- contracts/charter/schemas/_index.yaml
- contracts/charter/schemas/LayerOverride.yaml
- contracts/charter/schemas/LayerOverrideSide.yaml
- contracts/charter/schemas/OfferingPack.yaml
- contracts/charter/schemas/CharterRefusalCode.yaml
- contracts/charter/schemas/DiagnosticCode.yaml
- contracts/charter/schemas/PackRegistrationNotices.yaml
- contracts/charter/schemas/ActivationConfig.yaml
- contracts/charter/schemas/Effective*.yaml
- contracts/charter/schemas/ConsultedAgentProfile.yaml
- contracts/charter/schemas/ModelRecommendationCatalog.yaml
- contracts/charter/schemas/VocabularyTerm.yaml
- contracts/charter/schemas/PackDoctorReport.yaml
- contracts/charter/schemas/ActivationSkippedReport.yaml
- contracts/charter/schemas/ActivationTensions.yaml
- contracts/charter/examples/**
- contracts/charter/changes/2026-12-22-composition-without-levels.md
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/InForceResolution.java
- service/activations/src/main/java/ai/speckitty/charter/activations/application/EffectiveReadService.java
- service/activations/src/main/java/ai/speckitty/charter/activations/domain/EffectiveSet.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/GraphProjection.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/EffectivePromptQuery.java
- service/activations/src/main/java/ai/speckitty/charter/activations/infra/api/EffectiveReadMapper.java
- service/activations/src/main/java/ai/speckitty/charter/activations/domain/MergedSnapshot.java
- service/activations/src/main/java/ai/speckitty/charter/activations/infra/packs/ClosureViewSession.java
- service/activations/src/main/java/ai/speckitty/charter/activations/infra/packs/ActivationImpactAdapter.java
- service/activations/src/main/java/ai/speckitty/charter/activations/application/EffectiveHeldWinner.java
- service/activations/src/main/java/ai/speckitty/charter/activations/domain/EffectiveArtifactRead.java
- service/activations/src/main/java/ai/speckitty/charter/activations/domain/EffectivePrompt.java
- service/artifacts-edge/src/main/java/ai/speckitty/charter/artifacts/application/VocabularyTerm.java
- service/artifacts-edge/src/main/java/ai/speckitty/charter/artifacts/application/ActivationArtifacts.java
- service/profiles-edge/src/main/java/ai/speckitty/charter/profiles/application/EffectiveProfileRead.java
- service/routing-edge/src/main/java/ai/speckitty/charter/routing/application/ModelRecommendationCatalog.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/OfferingReadService.java
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP04 - Reads and the charter contract: no PackLevel, the label on OfferingPack, the deciding overrider order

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

Take the level out of every read and out of the charter contract: `PackLevel` goes, the authored label is answered once on `OfferingPack.level` (DC-23), and the orders that read the level follow dependency (DC-14, decided) or URN (DC-11).

## Context

- Design §5 (the contract shape), §7 (the read sites), §11 (DC-11, DC-14 Decided, DC-23 Decided).
- WP03 runs beside this WP: do not touch `ClosureQueries`, `ClosureView` or `RequiredFloor`.
- `ConfiguredPack.level` still exists until WP07: stop reading it here.
- Depends on: WP02 (serial order WP01 → WP02 → WP03/WP04 → WP07 → WP08 → WP05 → WP06).
- Requirements: FR-008, FR-010, FR-018, FR-020.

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

### T017

Charter contract: remove `PackLevel.yaml` and its `_index` entry; remove `level` from the 16 per-artifact schemas; `OfferingPack.level` an optional string mirroring the label (DC-23); `LayerOverrideSide` without level; `CharterRefusalCode` without `pack_level_violation` and `pack_level_mismatch`; `DiagnosticCode` without `pack_level_missing`; floor and closure-tag texts (`charter-closure/v2` in the 18 places).

### T018

The deciding overrider order: dependency order, then URN (DC-14) in `InForceResolution.inRuledOrder`, `EffectiveReadService.outOfForce` and `conditionallyOverriddenBy`; listings (`satisfiedBy`, `overriddenBy`, `GraphProjection`) by URN; prompt fragments in closure order then enhancement id (DC-11).

### T019

Read carriers and mappers lose the level; `OfferingReadService` maps the authored label to `OfferingPack.level`; `ActivationImpactAdapter.differs` compares no level.

### T020

Contract examples (about 23) lose `level`, except `OfferingPack` in `Offering` and `ActivationPackList`; the charter fragment `### Breaking` with the consumer note and the upgrade consequence (contract fragments file).

### T021

Tests for the order: a mark names the overrider of the pack built on first; unrelated overriders by URN; fragment order follows dependencies.

## Definition of Done

- No read schema except `OfferingPack` names a level; the generated client compiles without `PackLevel`.
- DC-14's order pinned by a test, including the related and unrelated cases.
- Unit tests green; only the declared contract scenarios red.

## Risks

- `exercise.py` and `WireTokenParityTest` read the level: they are WP08's; note the expected break in the hand-off.

## Reviewer guidance

- Check each change against the cited design section, not against the incumbent code.
- Check that nothing reads `pack_level` for meaning, and that no test was kept by reproducing old behaviour.
- Check the hand-off note: transient-red scenarios named (WP02 to WP08), out-of-map edits listed with rationale.

## Branch Strategy

- Planning branch and final merge target: `feat/keystone-s2-levels-out` (then one pull request to `main`, which the
  Operator merges). Never commit on `main`.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not pick a base branch by hand.
- Implement with: `spec-kitty agent action implement WP04 --agent claude --mission composition-without-levels-01MACFJ0`
- Every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.


## Runner amendment (22 Dec, after WP02 review cycle 1)

WP02 left `PackLevel` as a pass-through that decides nothing in `LayerMerge` (the `configured().level()` reads into `Winner` and `LayerOverride.Side`, about `:353-370`), `LayerOverride` (`:26-37`) and `MergedClosure` (`:110`, `:125`), because those carriers feed the read contract's required `level` members, which this WP removes. This WP removes the level from those carriers together with the contract members. `LayerOverride` and `MergedClosure` move to this WP's owned files. In `LayerMerge` (WP02's file), touch only those level reads.
