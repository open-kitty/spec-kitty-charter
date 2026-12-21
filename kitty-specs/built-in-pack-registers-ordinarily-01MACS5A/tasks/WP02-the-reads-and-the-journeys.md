---
work_package_id: WP02
title: The reads and the journeys
dependencies:
- WP01
requirement_refs:
- FR-004
- FR-007
- FR-009
- SC-001
- SC-002
- SC-004
planning_base_branch: feat/keystone-s1-retire-level-guard
merge_target_branch: feat/keystone-s1-retire-level-guard
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s1-retire-level-guard. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s1-retire-level-guard unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-built-in-pack-registers-ordinarily-01MACS5A
base_commit: 23d5b21ec763df93ffa057f4528bdf8f1a804774
created_at: '2026-12-21T20:04:24.717998+00:00'
subtasks:
- T007
- T008
- T009
- T010
- T011
phase: Phase 2 - Reads and journeys
agent: claude
history:
- at: '2026-12-21T18:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/application/
create_intent:
- service/packs/src/test/java/ai/speckitty/charter/packs/application/DownstreamLockOverSourceTest.java
- contracts/charter/changes/2026-12-21-the-pack-level-decides-no-write-or-read.md
- contracts/charter/scenarios/registration/foundation-packs-register-ordinarily.feature
execution_mode: code_change
model: ''
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackSummaryQuery.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackDocumentQuery.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PackSummaryQueryTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PackDocumentQueryTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/DownstreamLockOverSourceTest.java
- contracts/charter/paths/packs_packId_doc.yaml
- contracts/charter/responses/PackDocumentNotFound.yaml
- contracts/charter/schemas/OfferingPack.yaml
- contracts/charter/changes/2026-12-21-the-pack-level-decides-no-write-or-read.md
- contracts/charter/scenarios/pack-document.feature
- contracts/charter/scenarios/registration/registration-state.feature
- contracts/charter/scenarios/registration/foundation-packs-register-ordinarily.feature
role: implementer
tags: []
task_type: implement
---

# Work Package Prompt: WP02: The reads and the journeys

## Do This First: Load Agent Profile

Use the `/spk-charter-profile-load` skill to load the agent profile in the frontmatter, and behave according to its
guidance before parsing the rest of this prompt.

- **Profile**: `java-jenny`; **Role**: `implementer`; **Agent/tool**: `claude`

---

## Objective

`getPack` and `getPackDocument` answer every configured pack; the #773 journey, the placed-pack journey, the
integrity pair and the downstream lock are pinned.

## Context

- **Spec:** FR-004, FR-007, FR-009; US1 to US3; SC-001, SC-002, SC-004.
- **Design:** §2.2 (the reads), §4 (integrity, DC12), §6.3, §7.
- **Depends on WP01:** `PackRegistration` has no `level`, and the write paths accept every pack.
- **Wording:** as WP01. The journeys use charter's example pack `built-in` (it declares `pack_level: built-in`) and
  `org-base` (ADR-0070); say in the feature's text that the example stands in for a foundation pack.

## Subtasks

### T007: the read refusal

- `PackSummaryQuery.stored` (`:157-165`) keeps only the configured lookup; `Summary.level` goes if the mapper was its
  only reader; the javadocs of `PackSummaryQuery` (`:102-104`, `:150-155`) and `PackDocumentQuery` (`:16`, `:79`).
- `PackSummaryQueryTest:42-50` and `PackDocumentQueryTest:88-95` become reads of such a pack.

### T008: read prose and fragment

- `packs_packId_doc.yaml:30`, `responses/PackDocumentNotFound.yaml`, `OfferingPack.yaml:88` (the `unrecorded` text no
  longer singles out a level).
- The `### Changed` fragment: this Mission's `contracts/` text, dated when written.

### T009: read scenarios

- `pack-document.feature:290-305`: the document of such a pack is read.
- `registration/registration-state.feature:88-121`: add `getPack` of such a pack: `unrecorded`.

### T010: `registration/foundation-packs-register-ordinarily.feature`

- Into an empty root: the example `built-in` from an archive, `created`; then `org-base`, which depends on it.
- A granular write into `built-in`: done, `modified` on `getPack`, the offering and the activation's packs.
- The restore: the same archive, `replaced`, `previousRegistrationState: modified`, then `registered`.
- The integrity pair: `built-in`'s own lock (`DIRECTIVE_001`) does not bind `built-in`; a pack built on it still
  cannot override it.
- The removal: refused `409 pack_has_dependents` while `org-base` depends on it; done once `org-base` is removed.
- The placed-pack journey: placed as files, `unrecorded`; a granular write, `modified`; the same files uploaded at the
  same version, `registered`.
- If a step to register an example pack from an archive is missing, add it in the BDD steps with a one-line rationale
  (an out-of-map edit).

### T011: the downstream-lock test (DC12)

- An org pack that builds on a source pack and locks one of its artifacts: a write into the source pack is allowed
  (the lock does not judge it), the notices name the affected activations, and the org pack's dependents still cannot
  override the artifact.

## Definition of Done

- `getPack` and `getPackDocument` refuse no pack by its level; the new feature passes; the switch gate is green.
- `./gradlew verifyAll` on Java 25 is green.
- Each subtask is recorded with `spec-kitty agent tasks mark-status <Txxx> --status done`.

## Branch Strategy

- **Planning branch** and **final merge target:** `feat/keystone-s1-retire-level-guard`.
- Run `spec-kitty agent action implement WP02 --agent <name> --mission built-in-pack-registers-ordinarily-01MACS5A`.
