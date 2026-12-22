---
work_package_id: WP05
title: 'Qualification'
dependencies: [WP04]
requirement_refs: [FR-011, SC-001, SC-002, SC-003]
subtasks: [T017, T018]
agent: claude
agent_profile: java-jenny
role: implementer
task_type: implement
execution_mode: code_change
authoritative_surface: contracts/charter/scenarios/
owned_files:
- contracts/charter/scenarios/**
- service/deployable/src/test/**
---

# Work Package Prompt: WP05 - Qualification

Write the contract scenarios. Then register, activate and read the three Crossroads definitions (control, research, retirement, adapted to the contract) through the running service jar and the generated client, and record the evidence.

**Rules**:
- Canonical shape only: old or invalid shapes appear only as refusal fixtures.
- Run the touched modules' tests, never heavy suites in-mission.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>` and name no model.

See [plan.md](../plan.md), "Charter's own choices", and [plan-review.md](../plan-review.md).
