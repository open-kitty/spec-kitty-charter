---
work_package_id: WP05
title: Canonical examples and contract scenarios
dependencies:
- WP08
requirement_refs:
- FR-014
- NFR-001
- NFR-002
- NFR-004
- SC-001
- SC-002
- SC-003
- SC-004
- SC-005
planning_base_branch: feat/keystone-s2-levels-out
merge_target_branch: feat/keystone-s2-levels-out
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s2-levels-out. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s2-levels-out unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-composition-without-levels-01MACFJ0
base_commit: 334e1c2fa2ca4e14d46c4d45d9bc0b6c0f33d6b3
created_at: '2026-12-22T19:26:21.808979+00:00'
subtasks:
- T032
- T033
- T034
- T035
phase: Phase 5 - Examples and scenarios
history:
- at: '2026-12-22T00:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: contracts/charter/scenarios/
create_intent:
- service/packs/src/testFixtures/resources/planted/s2-bare-redefinition/pack.yaml
- service/packs/src/testFixtures/resources/planted/s2-replacement-not-built-on/pack.yaml
- service/packs/src/testFixtures/resources/planted/s2-settlement-by-a-holder/pack.yaml
- service/packs/src/testFixtures/resources/planted/s2-unordered-preset-pair/pack.yaml
- service/packs/src/testFixtures/resources/planted/s2-settlement-displaces-extendable/pack.yaml
- service/packs/src/testFixtures/resources/planted/s2-preset-copy-without-entry/pack.yaml
- service/packs/src/testFixtures/resources/planted/s2-settlers-disagree/pack.yaml
- service/packs/src/testFixtures/resources/planted/s2-cycle-beside-contest/pack.yaml
- service/packs/src/testFixtures/resources/planted/s2-pre-2-0-descriptor/pack.yaml
execution_mode: code_change
model: ''
owned_files:
- contracts/charter/scenarios/**
- service/packs/src/testFixtures/resources/example-packs/**
- service/packs/src/testFixtures/resources/planted/s2-*/**
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP05 - Canonical examples and contract scenarios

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

Bring the canonical examples and the contract scenarios to the model, and end the known transient red: every scenario passes, and the round trip over the example packs shows no difference.

## Context

- Design §8 (example packs, scenario churn), §3 (refusals), §6 (presets), §14.4 (the upgrade refusal), §14.7 (named scenarios and fixtures).
- WP01's script already moved every `pack.yaml` to 2.0; this WP makes semantic changes only.
- Depends on: WP08 (serial order WP01 → WP02 → WP03/WP04 → WP07 → WP08 → WP05 → WP06).
- Requirements: FR-014, NFR-001, NFR-002, NFR-004, SC-001, SC-002, SC-003, SC-004, SC-005.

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

### T032

Example packs (design §8): `org-base` replaces `built-in`'s `routing_catalog:default` explicitly; `project` stops holding `reasons-canvas-writing` and keeps a settlement naming `org-base`; the whole-pack round trip compares every new member.

### T033

Contract scenarios: retire the level-refusal scenarios (`errors`, `activation-write-proposed-packs`, `composition`); rewrite the 16 candidate files of design §14.7 whose outcome was level precedence to dependency and explicit entries or to the refused contest, confirming each scenario; retire any built-in-first assertion.

### T034

New scenarios for every row of design §3's refusal table and §8's behaviour changes, each with its passing twin; the 7 same-id preset scenarios (entries where related, refusals where not); agreeing and disagreeing settlers (DC-6); the pre-2.0 refusal and its remedy.

### T035

Planted refusal fixtures under `planted/s2-*` (design §8 list of 9); SC-005's Open Packs re-check by full URN (`op_urns.py` method in research.md) recorded in the hand-off.

## Definition of Done

- `./gradlew verifyAll` fully green: the transient red is closed.
- Round trip: 0 differences (NFR-002).
- Open Packs re-checked by full URN: 0 packs refused by the rules (SC-005).

## Risks

- Scenario rewrites drifting from the design's rows: name the design row in each new scenario.

## Reviewer guidance

- Check each change against the cited design section, not against the incumbent code.
- Check that nothing reads `pack_level` for meaning, and that no test was kept by reproducing old behaviour.
- Check the hand-off note: transient-red scenarios named (WP02 to WP08), out-of-map edits listed with rationale.

## Branch Strategy

- Planning branch and final merge target: `feat/keystone-s2-levels-out` (then one pull request to `main`, which the
  Operator merges). Never commit on `main`.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not pick a base branch by hand.
- Implement with: `spec-kitty agent action implement WP05 --agent claude --mission composition-without-levels-01MACFJ0`
- Every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.
