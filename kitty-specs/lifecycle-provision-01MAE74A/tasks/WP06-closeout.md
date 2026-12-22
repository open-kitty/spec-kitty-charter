---
work_package_id: WP06
title: Closeout
dependencies:
- WP05
requirement_refs:
- FR-010
- NFR-001
- NFR-002
- SC-004
planning_base_branch: main
merge_target_branch: main
branch_strategy: Planning artifacts for this mission were generated on main. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into main unless the human explicitly redirects the landing branch.
subtasks:
- T019
- T020
- T021
history: []
agent_profile: java-jenny
authoritative_surface: docs/
create_intent: []
execution_mode: code_change
owned_files:
- docs/**
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP06 - Closeout

Update the docs and diagrams, add a docs changelog entry and the ADR-0089 and ADR-0050 built amendments (recording the field name `add_lifecycle_guards`). Run the pre-PR review squad and `verifyAll`, then open a draft PR.

**Rules**:
- Canonical shape only: old or invalid shapes appear only as refusal fixtures.
- Run the touched modules' tests, never heavy suites in-mission.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>` and name no model.

See [plan.md](../plan.md), "Charter's own choices", and [plan-review.md](../plan-review.md).
