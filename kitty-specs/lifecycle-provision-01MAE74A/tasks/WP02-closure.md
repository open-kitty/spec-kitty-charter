---
work_package_id: WP02
title: 'Same-pack consistency'
dependencies: [WP01]
requirement_refs: [FR-005]
subtasks: [T007, T008]
agent: claude
agent_profile: java-jenny
role: implementer
task_type: implement
execution_mode: code_change
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/domain/rules/
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/rules/**
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/ReferenceFacts.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/ReferenceSubjects.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/PackAssembly.java
- service/packs/src/testFixtures/resources/planted/**
- service/packs/src/test/java/ai/speckitty/charter/packs/domain/**
---

# Work Package Prompt: WP02 - Same-pack consistency

In the ReferenceClosure cascade (asset, guard, lifecycle, mission type), check a mission type against its same-pack lifecycle: the lifecycle resolves; move states and edges exist; `completes_when` states exist; `add_guards` edges exist. Resolve every guard entry of step transitions and added guards, with config checked against `config_schema`. A guard stands once per source and edge. Plant one fixture per refusal.

**Rules**:
- Canonical shape only: old or invalid shapes appear only as refusal fixtures.
- Run the touched modules' tests, never heavy suites in-mission.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>` and name no model.

See [plan.md](../plan.md), "Charter's own choices", and [plan-review.md](../plan-review.md).
