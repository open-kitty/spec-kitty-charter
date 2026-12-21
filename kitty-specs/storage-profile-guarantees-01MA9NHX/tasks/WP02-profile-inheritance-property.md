---
work_package_id: WP02
title: Profile inheritance property
dependencies: []
requirement_refs:
- FR-005
- NFR-001
- NFR-002
- NFR-004
- C-003
- SC-001
- SC-002
planning_base_branch: main
merge_target_branch: main
branch_strategy: Planning artifacts for this mission were generated on main. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into main unless the human explicitly redirects the landing branch.
subtasks:
- T008
- T009
- T010
- T011
phase: Phase 1
history:
- at: '2026-12-20T12:20:00Z'
  actor: claude
  action: Prompt written from plan.md
authoritative_surface: service/profiles/src/test/java/ai/speckitty/charter/profiles/domain/resolution/**
create_intent: []
execution_mode: code_change
owned_files:
- service/profiles/src/test/java/ai/speckitty/charter/profiles/domain/resolution/**
- service/profiles/src/main/java/ai/speckitty/charter/profiles/domain/resolution/**
tags: []
tracker_refs: []
---

# WP02: Profile inheritance property

Implements IC-02 of `plan.md`: G5 of `spec.md` as one table-driven property over `ProfileField.values()`, with the
profile's accessor named by `javaField` as the oracle.

Subtasks: T008 to T011 of `tasks.md`. Acceptance: FR-005; the property fails when a row's shape or copy is broken by
hand (SC-001); `./gradlew verifyAll` green (NFR-004).

## Ownership drift (recorded 2026-12-21)

The Operator's ruling on F4 came after tasks were finalized; applying it needed the ADR-0078 amendment and the contract's `AgentProfile` text and fragment, which this work package did not list. The files this work package changed outside `owned_files`:

- `contracts/charter/changes/2026-12-20-profile-own-schema-version-and-excluding.md` (renamed to `2026-12-20-profile-own-schema-version.md` by WP03)
- `contracts/charter/schemas/AgentProfile.yaml`
- `docs/adr/0078-agent-profile-selection-performer-and-effective-profile.md`

The list is left as finalized: ownership serves to keep concurrent lanes apart, this single-branch Mission is merged,
and widening it now would overlap other work packages' lists. This section is the record of the actual footprint.
