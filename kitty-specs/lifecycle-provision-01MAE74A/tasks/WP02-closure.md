---
work_package_id: WP02
title: Same-pack consistency
dependencies:
- WP01
requirement_refs:
- FR-005
planning_base_branch: main
merge_target_branch: main
branch_strategy: Planning artifacts for this mission were generated on main. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into main unless the human explicitly redirects the landing branch.
subtasks:
- T007
- T008
history: []
agent_profile: java-jenny
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/domain/rules/
create_intent: []
execution_mode: code_change
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/rules/**
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/ReferenceFacts.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/ReferenceSubjects.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/PackAssembly.java
- service/packs/src/testFixtures/resources/planted/**
- service/packs/src/test/java/ai/speckitty/charter/packs/domain/**
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP02 - Same-pack consistency

In the ReferenceClosure cascade (asset, guard, lifecycle, mission type), check a mission type against its same-pack lifecycle: the lifecycle resolves; move states and edges exist; `completes_when` states exist; `add_guards` edges exist. Resolve every guard entry of step transitions and added guards, with config checked against `config_schema`. A guard stands once per source and edge. Plant one fixture per refusal.

**Rules**:
- Canonical shape only: old or invalid shapes appear only as refusal fixtures.
- Run the touched modules' tests, never heavy suites in-mission.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>` and name no model.

See [plan.md](../plan.md), "Charter's own choices", and [plan-review.md](../plan-review.md).
