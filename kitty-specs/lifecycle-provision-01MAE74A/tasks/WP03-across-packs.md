---
work_package_id: WP03
title: 'Across packs'
dependencies: [WP02]
requirement_refs: [FR-004, FR-006]
subtasks: [T009, T010, T011, T012]
agent: claude
agent_profile: java-jenny
role: implementer
task_type: implement
execution_mode: code_change
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/domain/PackCompositionResolver.java
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/PackCompositionResolver.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/EnhancementCompose.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/CompositionFactsBuilder.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/**
---

# Work Package Prompt: WP03 - Across packs

Lift the per-pack refusal of `<pack>::guard:` entries and accept `<pack>::lifecycle:` references. Resolve them at composition through the referring pack's `depends_on` closure, with the `pack_reference_*` codes. Run the WP02 consistency checks against a lifecycle in another pack, with the same codes and details. Judge `add_lifecycle_guards` when the enhancement is composed with its target. Extend the dependents check. A guard's `<pack>::asset:` stays refused.

**Rules**:
- Canonical shape only: old or invalid shapes appear only as refusal fixtures.
- Run the touched modules' tests, never heavy suites in-mission.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>` and name no model.

See [plan.md](../plan.md), "Charter's own choices", and [plan-review.md](../plan-review.md).
