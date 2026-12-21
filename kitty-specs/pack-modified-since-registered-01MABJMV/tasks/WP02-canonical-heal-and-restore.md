---
work_package_id: WP02
title: The canonical heal and the restore
dependencies:
- WP01
requirement_refs:
- FR-005
- FR-006
- FR-007
- FR-009
- NFR-004
- SC-002
planning_base_branch: feat/pack-modified-since-registered
merge_target_branch: feat/pack-modified-since-registered
branch_strategy: Planning artifacts for this mission were generated on feat/pack-modified-since-registered. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/pack-modified-since-registered unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-pack-modified-since-registered-01MABJMV
base_commit: ac481feaca540a0d91306231422e81bcd0b6990c
created_at: '2026-12-21T08:58:52.755239+00:00'
subtasks:
- T007
- T008
- T009
- T010
- T011
phase: Phase 2 - History write side
agent: claude
history:
- at: '2026-12-21T06:40:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/
create_intent:
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/CanonicalRevision.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/CanonicalHealTest.java
- contracts/charter/scenarios/registration/restore-the-registered-release.feature
- contracts/charter/changes/2026-12-21-restore-the-registered-release.md
execution_mode: code_change
model: ''
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/PackCommitStore.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/CanonicalRevision.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackRegistrationService.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/PackCommitStoreTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/PackRemoveWholeTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/CanonicalHealTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PackVersionHistoryTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PackRegistrationServiceTest.java
- contracts/charter/paths/packs_packId.yaml
- contracts/charter/scenarios/registration/restore-the-registered-release.feature
- contracts/charter/changes/2026-12-21-restore-the-registered-release.md
role: implementer
tags: []
task_type: implement
---

# Work Package Prompt: WP02: The canonical heal and the restore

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

Two things change on the write side:

- **The heal.** Every service write records the pack's **canonical** revision in the version history for an
  unrecorded version, before it changes the pack. A pack placed as files then reads `modified` after its first edit,
  and uploading its files restores it.
- **The restore.** A registration at the stored `pack_version` whose revision equals the registered revision is
  accepted as `replaced`. Every other same-version or older registration is still refused.

## Context

- **Spec:** FR-005 to FR-007, FR-009; SC-002.
- **Design:** §2.1 (the evidence), §2.4 (the heal, its placement, the canonical form, the failure cases), §4 (the
  restore), and §7 rows 6 to 7.
- **The Operator's answers:** record the canonical revision before the first service write, at all three heal sites
  (D2); restore at the stored version only (D5); an unreadable history refuses (D7).
- **What WP01 gives you:** `RegistrationState`, `PackVersionHistory.registeredFor`, the `PackRegistrations` port, and
  the read shapes. Its `PackRegistration.version` prose already describes the restore.

## Subtasks

### T007: the canonical revision

`CanonicalRevision.of(live, packId)` is the revision a registration of the live files would have. It applies the
registration's own steps (`PackRegistrationService.java:316-321`) to a copy:

1. drop the files the read does not hold;
2. stamp the manifest;
3. digest the result (`revisionOf`).

Reuse the code that already performs those steps, through a port if the storage layer must not call the application
read directly; keep the dependency direction. A pack that cannot be read has no canonical form. The heal then falls back to
the raw live revision (`revisionOf(live)`, today's rule), so the label stays taken (IC-16), above all at a pack
`DELETE` of an unreadable pack. Only restorability is lost (analysis I1). Test this fallback at `removeWhole`.

### T008: the heal

- In `PackCommitStore.commitEdited`, heal **immediately before `rename.swap`** (`:379`). That is after
  `requireNoNewViolation` and after the edited copy's revision. A write the revalidation refuses must publish nothing.
- Use `healed` with the canonical pair, and key the history as `replaceWhole` does (`pack.value()`).
- Skip the heal when there is no writable root (`writableRoot()` refuses). Fixtures such as `CommitStores`,
  `SlowSwapCommitStores`, `PresetRoundTripTest` and `ScenarioLocations` have none.
- The two existing heal sites, `HistoryWrite.stage`'s live pair and `removeWhole`'s `healHistory`, use the canonical
  revision too.

### T009: the restore

- In `applyVersionRule`, compute `restore` once. It holds when:
  - a pack is stored;
  - the upload's version has the same label as the stored version;
  - the upload's revision differs from the stored revision;
  - `registeredFor(history, version)` holds the upload's revision.
- Skip `requireNewer` at both sites for a restore: the one inside `applyVersionRule` (`:539`) and the one after the
  preconditions (`:396`). Every other check runs as for any replacement.
- The outcome is `replaced`, and `previousVersion` equals `version`.
- The `requireNewer` detail for the equal case gains: "...or the content it was registered with".

### T010: unit tests

- The heal: written before the swap; nothing written when the revalidation refuses; skipped with no root; the
  canonical revision equals an upload of the same files; failures propagate as `pack_unreadable`.
- The restore: accepted, then `registered`. Still refused:
  - other content at the same version;
  - an older version's registered content;
  - an unrecorded version.
- Extend `PackVersionHistoryTest:265` with the restore without a removal.

### T011: the contract

- `registration/restore-the-registered-release.feature`:
  - restore `v1` after a per-artifact `PUT`;
  - other content at the same version still gets `409`;
  - a placed pack (`Given the stored pack ... has the file ...`) reads `unrecorded`; after one granular write it reads
    `modified`; registering its placed files restores it.
- `paths/packs_packId.yaml`:
  - `deletePack`: replace "for the label-reuse rule only";
  - `getPack`: document that its `ETag` (the revision) does not cover the registration state.
- The `### Changed` fragment (WP02 section of the contract fragments file).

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
- The existing same-version refusal scenarios in `version-order.feature` and `whole-pack-registration.feature` still
  pass, unchanged.

## Risks and reviewer guidance

- **The canonical step is the delicate part.** Prove with a test that the healed revision equals the revision of a
  registration of the same files.
- **Locks.** The heal runs under the locks the write already holds. Check there is no new lock order.
- **A targeted mutation run is optional** (ADR-0062) on `PackRegistrationService` and `CanonicalRevision`, with every
  survivor triaged.
