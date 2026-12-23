---
work_package_id: WP08
title: Retire the level in tests and assurance machinery (a committed, re-runnable script)
dependencies:
- WP07
requirement_refs:
- FR-027
- NFR-006
planning_base_branch: feat/keystone-s2-levels-out
merge_target_branch: feat/keystone-s2-levels-out
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s2-levels-out. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s2-levels-out unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-composition-without-levels-01MACFJ0
base_commit: 4ba15f1a70a97ee480031061506e66107c363663
created_at: '2026-12-22T17:19:29.866870+00:00'
subtasks:
- T028
- T029
- T030
- T031
phase: Phase 4 - Level retirement
history:
- at: '2026-12-22T00:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: scripts/migrate/
create_intent:
- scripts/migrate/s2_retire_pack_level.py
execution_mode: code_change
model: ''
owned_files:
- scripts/migrate/s2_retire_pack_level.py
- service/deployable/src/test/java/ai/speckitty/charter/deployable/ReservedRefusalCodesTest.java
- service/deployable/src/test/java/ai/speckitty/charter/deployable/HexagonalArchitectureTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/domain/rules/PackCodesCoverageTest.java
- service/pack-validation/src/test/java/ai/speckitty/charter/packvalidation/placement/PlacementCodesCoverageTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/api/WireTokenParityTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/golden/CompositionGoldenTest.java
- service/packs/src/test/resources/golden/composition.json
- service/packs/src/test/resources/golden/registration-before-wp12.json
- service/packs/src/test/resources/golden/surfaces.json
- service/packs/src/testFixtures/resources/planted/core-verdicts.json
- client-java/src/test/java/org/openkitty/charter/client/AdditiveMinorTest.java
- scripts/ci/generated-client/exercise.py
- .github/workflows/service.yml
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP08 - Retire the level in tests and assurance machinery (a committed, re-runnable script)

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

Make the test tree compile and assert only the canonical model after WP07: a committed script does the mechanical part, and each test, gate, fixture and parity check that asserted a level semantic is retired or rewritten to the guarantee it protects (R10, the Operator's qualification).

## Context

- Design §14.7 (the assurance inventory and the named scenarios, fixtures and golden files), §14.8 (#823's guarantee, already replaced by WP07's property test).
- Not to do: no test is kept by reproducing the old implementation.
- Contract scenarios are WP05's files; their pack.yaml blocks were already moved to 2.0 by WP01's script.
- Depends on: WP07 (serial order WP01 → WP02 → WP03/WP04 → WP07 → WP08 → WP05 → WP06).
- Requirements: FR-027, NFR-006.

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

### T028

`scripts/migrate/s2_retire_pack_level.py`: rewrites `ConfiguredPack(id, PackLevel.X)` → `ConfiguredPack(id)`, `PackLocation`/`PackRoot` constructors, and drops `PackLevel` imports across the 191 test files; idempotent; commit the script, then its diff.

### T029

The 146 level-asserting test methods in 76 files (design §14.7): each composition outcome rewritten to the dependency guarantee it protects (coordinate with WP05 for scenarios), each placement or level-read test rewritten to label pass-through or retired, each level-diagnostic test retired; list every retirement in the hand-off note.

### T030

Tables and gates: `ReservedRefusalCodesTest`, `PackCodesCoverageTest`, `PlacementCodesCoverageTest`, the two `HexagonalArchitectureTest` rules (`:2159-2172`), `WireTokenParityTest`, `golden/*.json` level entries, the `core-verdicts.json` parity expectation with its divergence entry, `client-java/AdditiveMinorTest`, `exercise.py`, `service.yml`'s level comments.

### T031

The planted and load fixtures that exist only for level semantics (design §14.7 list): retire `org-fragment-missing`, the two `control-no-pack-level` plants, `descriptor-pack-level-null`, `descriptor-unknown-level`, `scenario-level-mismatch`; restate `c9-…-at-the-org-level` and `descriptor-required-keys-before-level` without level.

## Definition of Done

- Test compilation restored; `PackLevel` named nowhere (NFR-006 grep).
- Every retired test listed with its reason in the hand-off.
- The script re-run is a no-op.
- Unit tests green; only the declared contract scenarios red.

## Risks

- Mechanical rewrite hiding a semantic assertion: review the script's diff for assertions on level, not just constructors.

## Reviewer guidance

- Check each change against the cited design section, not against the incumbent code.
- Check that nothing reads `pack_level` for meaning, and that no test was kept by reproducing old behaviour.
- Check the hand-off note: transient-red scenarios named (WP02 to WP08), out-of-map edits listed with rationale.

## Branch Strategy

- Planning branch and final merge target: `feat/keystone-s2-levels-out` (then one pull request to `main`, which the
  Operator merges). Never commit on `main`.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not pick a base branch by hand.
- Implement with: `spec-kitty agent action implement WP08 --agent claude --mission composition-without-levels-01MACFJ0`
- Every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.
