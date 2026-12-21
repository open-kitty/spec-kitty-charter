# Tasks: A pack modified since it was registered says so

**Mission**: `pack-modified-since-registered-01MABJMV`. **Planning branch**: `feat/pack-modified-since-registered`.
**Merge target**: `feat/pack-modified-since-registered`. The branch then goes to `main` by one pull request, which the
Operator merges. It refers to wayfinder#120 (gaps 3 and 6), #818 and #773.

**Inputs**:
- [spec.md](spec.md);
- [plan.md](plan.md) (IC-01 to IC-04);
- [design.md](design.md), the approved design and the source of truth;
- [data-model.md](data-model.md), [contracts/](contracts/) and [quickstart.md](quickstart.md).

The Operator approved the design on 2026-12-21, relayed by the dispatcher (design §11; Decision Moments
`01MABM210RS73KMXRTFBG8JY6W`, `01MABM251HFXPH9D0TXGB7YQA1`). The change releases after rc.7.

## The work packages

| WP | Content | Dependencies |
|---|---|---|
| WP01 | The read: `registrationState`, on every pack read and listing | none |
| WP02 | The history write side: the canonical heal and the restore | WP01 (`RegistrationState`, the read port) |
| WP03 | Notices on the granular writes | none. No file in common with WP01 or WP02 |
| WP04 | Records and docs | WP01, WP02 and WP03, for their final wording |

The owned files are disjoint. Each WP lands with every test it touches green. No transient red is accepted.

## Subtask Index

| ID | Description | WP | Parallel |
|----|-------------|----|----------|
| T001 | `PackVersionHistory.registeredFor` (oldest matching entry) and `RegistrationState` (`UNRECORDED`, `REGISTERED`, `MODIFIED`), with unit tests | WP01 | |
| T002 | Read port `PackRegistrations` and its storage adapter over `VersionHistoryStore`: `unrecorded` with no writable root, revision only when an entry exists | WP01 | |
| T003 | `getPack` and the registration result: `PackSummaryQuery.Summary` carries the state; `PackRegistrationMapper` maps it (created and replaced are `registered` by construction; unchanged comes from the port) | WP01 | |
| T004 | The offering and the activation's packs: `OfferingEntry`, `OfferingController`, `ClosureSnapshot.PackEntry`, `PacksAvailability`, `ActivationMapper`; the `ActivationPackList` tag covers the states (`ActivationService.closureTag`) | WP01 | |
| T005 | Contract: `PackRegistration.yaml` and `OfferingPack.yaml` (two members; the `version` prose), `ActivationPackListETag.yaml`, the read examples | WP01 | [P] |
| T006 | `registration/registration-state.feature` and the `### Added` fragment `2026-12-21-pack-registration-state.md` | WP01 | |
| T007 | A shared canonical-revision function: copy, drop the files the read does not hold, stamp the manifest, digest; the raw revision when the pack cannot be read | WP02 | |
| T008 | The heal in `commitEdited`, immediately before `rename.swap`, skipped with no writable root; the two existing heal sites use the canonical revision | WP02 | |
| T009 | The restore in `applyVersionRule`, skipping `requireNewer` at `:396` and `:539`; the refusal wording | WP02 | |
| T010 | Unit tests: heal placement, refused write, no root, canonical restorability, restore, still-refused cases (`PackVersionHistoryTest:265` included) | WP02 | |
| T011 | `registration/restore-the-registered-release.feature` (with the placed-pack scenarios), the `### Changed` fragment, and the `packs_packId.yaml` prose (`deletePack`, the `getPack` ETag gap) | WP02 | |
| T012 | `ClosureImpactCheck.judge(Write)` names activations; the `ActivationImpact` javadoc; `ClosureImpactCheckActivationsAffectedTest` | WP03 | |
| T013 | `PackWriteStore.commit` returns the revision with the notices (`CommitStorePackWriteStore`); the removal services keep their own `judge` result | WP03 | |
| T014 | The seven services carry the notices and call `ImpactCheck.committed` | WP03 | |
| T015 | The controllers and a new `PackNoticesMapper`: `Artifact.notices`, `RelationshipRegistered.notices`, `200 PackContentRemoved` | WP03 | |
| T016 | Contract: `Artifact.yaml`, `RelationshipRegistered.yaml`, `PackContentRemoved.yaml` (new), `PackRegistrationNotices.yaml`, `_index.yaml`, the two `DELETE` paths, the examples | WP03 | [P] |
| T017 | `pack-write-notices.feature`; the `204` steps of the two `DELETE`s moved to `200`; the `### Added` and `### Breaking` fragments | WP03 | |
| T018 | ADR-0093: Accepted, with R1 to R5 ruled, DC1 to DC7 approved and kept as open review items, and the supersession of `DM-01M6TQ62HXYF362GAFS2BZ3PGF` | WP04 | |
| T019 | Amendment notes in ADR-0081 (D2, D9) and ADR-0065 (D4 with the supersession line, D9) | WP04 | [P] |
| T020 | Gap 6: the ADR-0012 decision 1 annotation, and the `MutabilityLevel` javadoc rewritten to the rule in force | WP04 | [P] |
| T021 | DIV-602 and `divergences.yaml`; `compose-packs.md` and `composition-and-activation-rules.md`; the `docs/changelog/` entry | WP04 | [P] |

## WP01: the registration state on read

**Goal**: every pack read and listing answers `registrationState` and `registeredRevision`, derived from the version
history (FR-001 to FR-004, FR-009; NFR-001, NFR-002; SC-001). **Priority**: P1.
**Prompt**: `tasks/WP01-registration-state-on-read.md`. **Concern**: IC-01.

T001 `registeredFor` and `RegistrationState`, with unit tests (WP01)
T002 The `PackRegistrations` read port and adapter (WP01)
T003 `getPack` and the registration result (WP01)
T004 The offering, the activation's packs and the tag (WP01)
T005 The contract schemas, header and examples (WP01)
T006 The scenarios and the `### Added` fragment (WP01)

**Independent test**: `./gradlew :packs:test :activations:test` and the contract scenarios in
`registration-state.feature`. **Dependencies**: none.

**Risks**:
- the offering's read cost (NFR-002);
- the snapshot must not cache the state (design §3.2);
- a placed pack's `modified` after a granular write needs WP02's heal, so that scenario belongs to WP02.

## WP02: the history write side, with the canonical heal and the restore

**Goal**: every service write records the pack's canonical revision for an unrecorded version before it changes the
pack (falling back to the raw revision when the pack cannot be read), and the registered content is restorable at
the stored version (FR-005 to FR-007, FR-009; NFR-004; SC-002).
**Priority**: P1. **Prompt**: `tasks/WP02-canonical-heal-and-restore.md`. **Concern**: IC-02.

T007 The canonical-revision function (WP02)
T008 The heal in `commitEdited` and at the two existing sites (WP02)
T009 The restore (WP02)
T010 Unit tests (WP02)
T011 The scenarios, the `### Changed` fragment and the path prose (WP02)

**Independent test**: `./gradlew :packs:test` and `restore-the-registered-release.feature`. **Dependencies**: WP01.

**Risks**:
- the canonical form needs the registration's read of the tree from the storage layer, which needs a port and no
  new dependency direction;
- an unreadable history now refuses granular writes.

## WP03: notices on the granular writes

**Goal**: the per-artifact writes, the relationship write and the two `DELETE`s answer the registration's notices,
`activationsAffected` included (FR-008, FR-009; NFR-003, NFR-004; SC-003). **Priority**: P2.
**Prompt**: `tasks/WP03-granular-write-notices.md`. **Concern**: IC-03.

T012 The impact check names activations for a write (WP03)
T013 The write store returns the notices (WP03)
T014 The services carry the notices (WP03)
T015 The controllers and `PackNoticesMapper` (WP03)
T016 The contract schemas, paths and examples (WP03)
T017 The scenarios and two fragments (WP03)

**Independent test**: `./gradlew :packs:test` and `pack-write-notices.feature`, plus the four feature files whose
`DELETE` steps move. **Dependencies**: none.

**Risks**:
- the Breaking `204` to `200` (about 33 steps; grep for more);
- `PerArtifactImpactTest`'s listing bound must hold.

## WP04: records and docs

**Goal**: ADR-0093 and the amendment notes, the gap 6 records, DIV-602, the guides and the changelog (FR-010 to
FR-012; NFR-005; SC-004). **Priority**: P3. **Prompt**: `tasks/WP04-records-and-docs.md`. **Concern**: IC-04.

T018 ADR-0093 (WP04)
T019 The ADR-0081 and ADR-0065 notes (WP04)
T020 Gap 6 (WP04)
T021 DIV-602, the guides and the changelog (WP04)

**Independent test**: the docs checks (`check_docs.py`, markdownlint-cli2, cspell) and `DivergenceRegisterTest`.
**Dependencies**: WP01, WP02, WP03.

**Risks**: the ADR number is confirmed against `main` and the open PRs when written.
