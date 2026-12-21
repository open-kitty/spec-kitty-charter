---
work_package_id: WP01
title: 'The writes: the level guard retired, the storage check holds, the registration result answers no level'
dependencies: []
requirement_refs:
- FR-001
- FR-002
- FR-003
- FR-005
- FR-006
- FR-007
- FR-008
- FR-009
- NFR-001
- NFR-002
- NFR-003
- NFR-004
- SC-001
- SC-003
- SC-005
planning_base_branch: feat/keystone-s1-retire-level-guard
merge_target_branch: feat/keystone-s1-retire-level-guard
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s1-retire-level-guard. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s1-retire-level-guard unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-built-in-pack-registers-ordinarily-01MACS5A
base_commit: 5eb2f6f2e65319587efd5b14c92cf996301d4ffa
created_at: '2026-12-21T18:15:35.345842+00:00'
subtasks:
- T001
- T002
- T003
- T004
- T005
- T006
phase: Phase 1 - Writes
agent: claude
history:
- at: '2026-12-21T18:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/
create_intent:
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/LinkedPackDomainWritesTest.java
- contracts/charter/changes/2026-12-21-the-registration-result-answers-no-level.md
execution_mode: code_change
model: ''
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/ReadOnlyLevel.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/MutabilityCheck.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackMutabilityPolicy.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackRegistrationService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackUninstallService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackRemovalStore.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/WholePackWriteStore.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/PackRegistrationMapper.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/CommitStorePackWriteStore.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/PackCommitStore.java
- service/packs/src/test/java/ai/speckitty/charter/packs/domain/PackMutabilityPolicyTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PackRegistrationServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PackUninstallServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/api/PackRegistrationMapper*Test.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/LinkedPackDomainWritesTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/PackCommitStoreTest.java
- contracts/charter/schemas/PackRegistration.yaml
- contracts/charter/schemas/CharterRefusalCode.yaml
- contracts/charter/paths/packs_packId.yaml
- contracts/charter/paths/packs_packId_artifacts_directive.yaml
- contracts/charter/paths/packs_packId_artifacts_directive_artifactId.yaml
- contracts/charter/paths/packs_packId_artifacts_paradigm.yaml
- contracts/charter/paths/packs_packId_artifacts_paradigm_artifactId.yaml
- contracts/charter/paths/packs_packId_artifacts_styleguide.yaml
- contracts/charter/paths/packs_packId_artifacts_styleguide_artifactId.yaml
- contracts/charter/paths/packs_packId_artifacts_toolguide.yaml
- contracts/charter/paths/packs_packId_artifacts_toolguide_artifactId.yaml
- contracts/charter/paths/packs_packId_artifacts_kind_artifactId.yaml
- contracts/charter/paths/packs_packId_relationships.yaml
- contracts/charter/examples/PackRegistration.stored.yaml
- contracts/charter/examples/PackRegistration.modified.yaml
- contracts/charter/examples/PackRegistrationStatus.succeeded.yaml
- contracts/charter/examples/PackRegistrationStatus.dry-run.yaml
- contracts/charter/examples/PackRegistrationStatus.restored.yaml
- contracts/charter/changes/2026-12-21-the-registration-result-answers-no-level.md
- contracts/charter/scenarios/pack-write-refusals.feature
- contracts/charter/scenarios/registration/pack-uninstall.feature
- contracts/charter/scenarios/registration/whole-pack-registration.feature
role: implementer
tags: []
task_type: implement
---

# Work Package Prompt: WP01: The writes

## Do This First: Load Agent Profile

Use the `/spk-charter-profile-load` skill to load the agent profile in the frontmatter, and behave according to its
guidance before parsing the rest of this prompt.

- **Profile**: `java-jenny`; **Role**: `implementer`; **Agent/tool**: `claude`

---

## Objective

No write path refuses a pack by its level; a pack in a location the service does not own is refused on every write
path, a pack domain linked out of the configuration root included; the registration result answers no level.

## Context

- **Spec:** FR-001 to FR-003, FR-005 to FR-009; SC-001, SC-003, SC-005.
- **Design:** §1, §2 (every site), §3 (the storage checks and the fix of §3.3), §4, §6.1 to §6.3, §7.
- **Rulings:** design §0 (R1, R4, R8); §11 (DC2 decided: `PackRegistration.level` is removed; DC4 kept: the replace's
  level clause in `requireSameIdentity` stays, see design §5.1; DC5 kept: each storage path keeps its code).
- **Wording:** "a pack that declares `pack_level: built-in`" only where you describe the removed code; otherwise "a
  pack" or "the foundation packs". Add nothing keyed on the level and no other tier.

## Subtasks

### T001: retire `ReadOnlyLevel`

- Delete `domain/ReadOnlyLevel.java` and its calls at `PackRegistrationService.java:457-459`,
  `PackUninstallService.java:137-138` and `PackMutabilityPolicy.java:341`.
- Rewrite the javadocs: `MutabilityCheck` (`:8-17`, `:130`), `PackMutabilityPolicy` (`:48-52`, `:212`, `:329-334`),
  `PackUninstallService` (`:22-27`: "a removable pack", no "org or project").
- `writableRootOf` keeps its `404 pack_not_found`.

### T002: the domain-link fix (design §3.3)

- The removal: `CommitStorePackWriteStore.requireRemovableEntry` (`:456-475`), and `removeWhole` before its rename,
  refuse a pack whose real directory `Locations.whyReadOnly` calls read-only: `409 registration_conflict`, detail "is
  in a read-only location".
- The create: `PackCommitStore.requireWritableLocation` (`:482-501`), or `create` (`:787-`) before its move, refuses
  an entry whose real directory is read-only: `422 validation_failed`, as its other location faults.
- Reuse `DomainRepositoryService.writableRealDirectory`'s judgement; do not add a second rule. Update the javadocs of
  `WholePackWriteStore.requireWritableLocation` and `PackRemovalStore.requireRemovable`.

### T003: unit tests

- `PackMutabilityPolicyTest:388-414`: the rule's test goes; keep its control as "a write into a pack is judged by the
  policies of the packs it builds on, whatever level it declares".
- `PackRegistrationServiceTest:540-546`: a pack that declares `pack_level: built-in` is created as any pack.
- `PackUninstallServiceTest`: such a pack is removed as any pack.
- New `LinkedPackDomainWritesTest`: with the pack domain a link to a directory outside the configuration root, the
  create, the replace, the removal and a granular write are each refused with their path's code and nothing outside
  is written or deleted; at the `built-in` and the `org` declared levels alike. Controls: the same writes in a domain
  that is not linked out succeed.
- The storage checks of design §3.2 at every declared level, with today's codes and details.

### T004: remove `PackRegistration.level`

- `PackRegistration.yaml`: drop `level` from `required` (`:11-19`) and `properties` (`:100-110`).
- `PackRegistrationMapper` (`:113`, `:179`, `:217`): map no level. Remove `RegistrationOutcome.level` if nothing else
  reads it (`PackRegistrationService.java:890-905`); `ImpactCheck.Replacement`'s `ConfiguredPack` keeps its level (S2).
  `PackSummaryQuery.Summary.level` is WP02's.
- The five examples drop `level`. The mapper tests read no `level`.

### T005: the write paths' prose

- The `409` descriptions of the write paths in `owned_files` no longer name a level case.
- `packs_packId.yaml`: `:38-41` (the registration's refused answers), `:170` and `:230` (`deletePack`: "a pack in a
  read-only location or a pack whose entry is a link"), `:282-284` (`getPack`: no level refusal, no
  `PackRegistration.level`).
- `CharterRefusalCode.yaml:41-43`: drop the parenthesis about the read-only level.

### T006: scenarios, switch gate, fragment

- `pack-write-refusals.feature`: the header line `:10` goes; `:208-366` become positive controls (the same writes into
  `core` are done as into `qa`).
- `registration/pack-uninstall.feature:318-361`: such a pack is removed and written; add a pack in a fixed location
  refused by the location check whatever its declared level.
- `registration/whole-pack-registration.feature`: `:71`'s `/result/level` step goes; `:947-966` becomes "a pack that
  declares `pack_level: built-in` is created", and `getPack` has no `level`. `:213-240` is unchanged (DC4).
- Run the contract scenarios and confirm with `service/deployable/build/reports/switch-gate/switch-gate.md` that every
  operation stays `ready` (design §6.3).
- The `### Breaking` fragment: this Mission's `contracts/` text, dated when written.

## Definition of Done

- `grep ReadOnlyLevel` over `service/` finds nothing; no write path reads the level to refuse.
- The domain-link tests and the storage tests pass at both declared levels; the controls pass.
- `PackRegistration` has no `level`; the examples and scenarios conform; the switch gate is green.
- `./gradlew verifyAll` on Java 25 is green, the whole-pack round trip included.
- Each subtask is recorded with `spec-kitty agent tasks mark-status <Txxx> --status done`.

## Risks

- A scenario-only `409` assertion lost on an operation (the switch gate). Fix by asserting it elsewhere honestly, not
  by holding the operation.
- The domain-link fix also refuses an org pack there: that is ADR-0081 D8's rule; the tests name it.

## Branch Strategy

- **Planning branch** and **final merge target:** `feat/keystone-s1-retire-level-guard`.
- The execution worktree is allocated per computed lane from `lanes.json`. Run
  `spec-kitty agent action implement WP01 --agent <name> --mission built-in-pack-registers-ordinarily-01MACS5A`.
