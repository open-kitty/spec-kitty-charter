---
work_package_id: WP01
title: The registration state on read
dependencies: []
requirement_refs:
- FR-001
- FR-002
- FR-003
- FR-004
- FR-009
- NFR-001
- NFR-002
- SC-001
planning_base_branch: feat/pack-modified-since-registered
merge_target_branch: feat/pack-modified-since-registered
branch_strategy: Planning artifacts for this mission were generated on feat/pack-modified-since-registered. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/pack-modified-since-registered unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-pack-modified-since-registered-01MABJMV
base_commit: a03f5ad61cd1687915952af88b3dc00329f74609
created_at: '2026-12-21T06:26:53.404256+00:00'
subtasks:
- T001
- T002
- T003
- T004
- T005
- T006
phase: Phase 1 - Read
agent: claude
history:
- at: '2026-12-21T06:40:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/
create_intent:
- service/packs/src/main/java/ai/speckitty/charter/packs/application/RegistrationState.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackRegistrations.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/HistoryRegistrations.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/RegistrationStateTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/HistoryRegistrationsTest.java
- contracts/charter/examples/PackRegistration.modified.yaml
- contracts/charter/scenarios/registration/registration-state.feature
- contracts/charter/changes/2026-12-21-pack-registration-state.md
execution_mode: code_change
model: ''
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackVersionHistory.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/RegistrationState.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackRegistrations.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/HistoryRegistrations.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackSummaryQuery.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/OfferingReadService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/OfferingController.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/PackRegistrationMapper.java
- service/activations/src/main/java/ai/speckitty/charter/activations/domain/ClosureSnapshot.java
- service/activations/src/main/java/ai/speckitty/charter/activations/infra/packs/PacksAvailability.java
- service/activations/src/main/java/ai/speckitty/charter/activations/infra/api/ActivationMapper.java
- service/activations/src/main/java/ai/speckitty/charter/activations/application/ActivationService.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/RegistrationStateTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PackSummaryQueryTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/OfferingReadServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/HistoryRegistrationsTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/api/OfferingControllerTest.java
- service/activations/src/test/java/ai/speckitty/charter/activations/application/ActivationServiceTest.java
- contracts/charter/schemas/PackRegistration.yaml
- contracts/charter/schemas/OfferingPack.yaml
- contracts/charter/headers/ActivationPackListETag.yaml
- contracts/charter/examples/Offering.three-levels.yaml
- contracts/charter/examples/ActivationPackList.two-packs.yaml
- contracts/charter/examples/PackRegistration.stored.yaml
- contracts/charter/examples/PackRegistration.modified.yaml
- contracts/charter/examples/PackRegistrationStatus.succeeded.yaml
- contracts/charter/examples/PackRegistrationStatus.dry-run.yaml
- contracts/charter/scenarios/registration/registration-state.feature
- contracts/charter/changes/2026-12-21-pack-registration-state.md
role: implementer
tags: []
task_type: implement
---

# Work Package Prompt: WP01: The registration state on read

## ⚡ Do This First: Load Agent Profile

Use the `/spk-charter-profile-load` skill to load the agent profile specified in the frontmatter, and behave
according to its guidance before parsing the rest of this prompt.

- **Profile**: `java-jenny`
- **Role**: `implementer`
- **Agent/tool**: `claude`

If no profile is specified, run `spec-kitty agent profile list` and select the best match for this work package's
`task_type` and `authoritative_surface`.

---

## Objective

Every pack read and pack listing answers the registration state. The members are `registrationState` (`unrecorded`,
`registered` or `modified`, required) and `registeredRevision` (absent when `unrecorded`). Both are derived on read
from the version history and the stored revision, and nothing new is stored. They appear in two shapes:

- `PackRegistration`: `getPack` and the registration result;
- `OfferingPack`: `getOffering` and `listActivationPacks`.

The `ActivationPackList` entity tag also covers the states.

## Context

- **Spec:** FR-001 to FR-004, FR-009; NFR-001, NFR-002; SC-001.
- **Design:** §2.1 to §2.3 (the derivation and the cases), §3 (the shapes, the tag, not on the effective reads), §7
  rows 1 to 5, and §6.2 to §6.4 for WP01's fragment, examples and scenarios.
- **Data model:** `RegistrationState`.
- **The Operator's answers** (design §11): the three-state shape (D8); an unreadable history refuses
  `500 pack_unreadable` (D7).

## Subtasks

### T001: `registeredFor` and `RegistrationState`

- Add `PackVersionHistory.registeredFor(List<Entry>, String packVersion)`. It returns the **oldest** entry whose label
  equals the version by `sameLabel`.
- Add `RegistrationState(State state, Optional<PackRevision> registered)` in `application`:
  - `State` is `UNRECORDED`, `REGISTERED` or `MODIFIED`;
  - `of(PackRevision current, Optional<Entry>)` derives it;
  - `registeredNow(PackRevision)` gives the created and replaced case.
- Invariant: `registered` is empty exactly when the state is `UNRECORDED`.
- Unit tests in `RegistrationStateTest`:
  - each state;
  - PEP 440 label equality (`1.0` against `1.0.0`);
  - duplicates in a history, where the oldest wins.

### T002: the read port

- Add `PackRegistrations` (application port): `RegistrationState registration(PackIdentifier pack, String
  packVersion)`. Keep `PackRevisions` a `@FunctionalInterface`.
- Add the adapter `infra/storage/HistoryRegistrations`, over `VersionHistoryStore` and the pack revision:
  - read the history first;
  - compute the revision only when an entry exists (NFR-002);
  - answer `UNRECORDED` when the locations have no writable root;
  - let an unreadable history propagate `PACK_UNREADABLE`.
- Wire it as the other adapters are wired.

### T003: `getPack` and the registration result

- `PackSummaryQuery.Summary` carries the state, inside the same verified read.
- `PackRegistrationMapper` maps it to `registrationState` and `registeredRevision`.
- For the registration result, `RegistrationOutcome` is not changed (WP02 owns `PackRegistrationService`):
  - created and replaced (dry run included) map to `registered`, with `registeredRevision = revision`, by
    construction;
  - `unchanged` maps the stored pack's state from the port.

### T004: the offering and the activation's packs

- `OfferingReadService.OfferingEntry` gains `registration`, filled from the port inside the verified read. It is not
  cached with the compose: `entriesOf` is static.
- `OfferingController.pack` maps it.
- In the activations slice:
  - `ClosureSnapshot.PackEntry` gains `registration`, carried through `PacksAvailability`;
  - `ActivationMapper.offeringPack` maps it;
  - `ActivationService` adds a digest of the closure's `(registrationState, registeredRevision)` to `closureTag`
    (`:390`).
- Test that the tag changes when only a state changes.

### T005: the contract

- `PackRegistration.yaml` and `OfferingPack.yaml` gain the two members, with the text in design §3.1.
  `registrationState` joins `required`. Follow each shape's existing convention: `x-derived` in `PackRegistration`,
  `x-source` in `OfferingPack`.
- Amend the `version` description with the restore sentence. This file is yours; WP02 implements the behaviour.
- `ActivationPackListETag.yaml`: the tag also covers the registration states of the closure's packs.
- Examples:
  - `Offering.three-levels.yaml`: built-in `unrecorded`, one org pack `registered`, one `modified`;
  - `ActivationPackList.two-packs.yaml`;
  - `PackRegistration.stored.yaml`;
  - `PackRegistrationStatus.succeeded.yaml` and `.dry-run.yaml`;
  - new: `PackRegistration.modified.yaml`.

### T006: the scenarios and the fragment

- `registration/registration-state.feature`:
  - register `v1`: `getPack` reads `registered`;
  - a per-artifact `PUT` follows: `getPack`, `/offering` and the activation's packs read `modified`, with
    `registeredRevision` unchanged;
  - a built-in pack and a placed pack read `unrecorded` (use `Given the stored pack ... has the file ...`);
  - the activation packs `ETag` changes across the `PUT`.
- The `### Added` fragment, as drafted in `contracts/pack-modified-since-registered-contract-fragments.md` (WP01
  section).

## Branch Strategy

- **Planning branch:** `feat/pack-modified-since-registered`. **Final merge target:**
  `feat/pack-modified-since-registered`. The branch then goes to `main` in one PR, which the Operator merges.
- **Where to work:** the execution worktree is allocated per computed lane from `lanes.json`. Run `spec-kitty agent
  action implement <WP> --agent claude` and work where it puts you.
- **Commits:** every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>` and names no model. Never push
  to `main`.

## Definition of Done

- `./gradlew verifyAll` passes on Java 25 for the modules you touched, or the narrowest set that covers them. Report
  the exact commands.
- No test is weakened or excluded to pass. Tests and examples carry only the canonical shape, except refusal tests.
- Each new behaviour has a test, written first where that gives useful feedback. Report the actual sequence.
- Every finding is handled when the work lands (charter, "How work lands").
- Every example carrying `OfferingPack` or `PackRegistration` has the required member.

## Risks and reviewer guidance

- **NFR-002:** check that the offering read computes a revision only for packs with a recorded version.
- **WP02's scenarios:** do not write the placed-pack-after-a-write scenario. It needs WP02's heal.
- **Glue:** if new step glue is needed in `service/deployable/src/test/.../bdd/`, add it in a new steps class of your
  own, to keep ownership disjoint.
