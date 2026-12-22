---
work_package_id: WP01
title: The shape
dependencies: []
requirement_refs:
- FR-001
- FR-002
- FR-003
- FR-004
- FR-005
- FR-009
- FR-010
- NFR-003
planning_base_branch: main
merge_target_branch: main
branch_strategy: Planning artifacts for this mission were generated on main. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into main unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-lifecycle-provision-01MAE74A
base_commit: 006016fbf227d144f3be7c64a5acdd23bbdf128b
created_at: '2026-12-22T06:45:23.986112+00:00'
subtasks:
- T001
- T002
- T003
- T004
- T005
- T006
history: []
agent_profile: java-jenny
authoritative_surface: contracts/packs/
create_intent: []
execution_mode: code_change
owned_files:
- contracts/packs/schemas/**
- contracts/packs/CHANGELOG.md
- service/missions/src/**
- service/kernel/src/main/java/ai/speckitty/charter/kernel/domain/ArtifactKind.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/MissionType*.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/StepEnhancement*.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/StepEnhancement*.java
- service/packs/src/testFixtures/resources/example-packs/built-in/**
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/**
- contracts/src/test/**
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP01 - The shape

Add the fields of ADR-0089 decisions 1, 4, 5 and 6 and ADR-0050 decisions 8–11 to the packs schemas, the missions domain and storage. Refuse what needs no lifecycle: `end` as a step id, `transitions` on an on-demand step, an unknown `to`, moves or `completes_when` without `work_package_lifecycle`, a repeated move, and an enhancement that adds nothing. Extend the built-in example pack so that every new property has an example and the round trip stays green.

**Rules**:
- Canonical shape only: old or invalid shapes appear only as refusal fixtures.
- Run the touched modules' tests, never heavy suites in-mission.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>` and name no model.

See [plan.md](../plan.md), "Charter's own choices", and [plan-review.md](../plan-review.md).
