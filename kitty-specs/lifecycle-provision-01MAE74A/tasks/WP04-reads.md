---
work_package_id: WP04
title: 'The reads'
dependencies: [WP03]
requirement_refs: [FR-007, FR-008, NFR-001, NFR-004]
subtasks: [T013, T014, T015, T016]
agent: claude
agent_profile: java-jenny
role: implementer
task_type: implement
execution_mode: code_change
---

# Work Package Prompt: WP04 - The reads

After rebasing onto S2, serve the resolved definition on the pack and activation mission-type and step reads, as plan item 5 describes: expanded lifecycle transitions, guards with a discriminated source, a guards list, and effective step transitions with `implicit`. Add the contract components with x-source, the examples, and a `### Breaking` changelog fragment.

**Rules**:
- Canonical shape only: old or invalid shapes appear only as refusal fixtures.
- Run the touched modules' tests, never heavy suites in-mission.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>` and name no model.

See [plan.md](../plan.md), "Charter's own choices", and [plan-review.md](../plan-review.md).
