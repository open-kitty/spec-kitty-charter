---
work_package_id: WP05
title: Qualification
dependencies:
- WP04
requirement_refs:
- FR-011
- SC-001
- SC-002
- SC-003
planning_base_branch: main
merge_target_branch: main
branch_strategy: Planning artifacts for this mission were generated on main. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into main unless the human explicitly redirects the landing branch.
subtasks:
- T017
- T018
history: []
agent_profile: java-jenny
authoritative_surface: contracts/charter/scenarios/
create_intent: []
execution_mode: code_change
owned_files:
- contracts/charter/scenarios/**
- service/deployable/src/test/**
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP05 - Qualification

Write the contract scenarios. Then register, activate and read the three Crossroads definitions (control, research, retirement, adapted to the contract) through the running service jar and the generated client, and record the evidence.

**Rules**:
- Canonical shape only: old or invalid shapes appear only as refusal fixtures.
- Run the touched modules' tests, never heavy suites in-mission.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>` and name no model.

See [plan.md](../plan.md), "Charter's own choices", and [plan-review.md](../plan-review.md).
