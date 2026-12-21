# Tasks: the pack level decides no write, registration or read

**Mission**: `built-in-pack-registers-ordinarily-01MACS5A` (Keystone S1). **Planning branch** and **merge target**:
`feat/keystone-s1-retire-level-guard`. The branch then goes to `main` by one pull request, which the Operator merges.
It refers to #818 and closes #773 (DC9).

**Inputs**:
- [spec.md](spec.md);
- [plan.md](plan.md) (IC-01 to IC-03);
- [design.md](design.md), the decided design and the source of truth (§0 rulings, §11 answers);
- [data-model.md](data-model.md), [contracts/](contracts/) and [quickstart.md](quickstart.md);
- Decision Moments in [decisions/](decisions/).

**Wording (the Operator's ruling, design §0 R8.3).** Say "the foundation packs" (ordinary packs, published and
recommended for initial provisioning) or "a pack". Say "a pack that declares `pack_level: built-in`" only where you
describe the code being removed. No "built-in registration", no "bundled location". Add nothing keyed on the level and
no other tier (R8.4).

## The work packages

| WP | Content | Dependencies |
|---|---|---|
| WP01 | The writes: the guard retired, the domain-link fix, `PackRegistration.level` removed | none |
| WP02 | The reads and the journeys | WP01 (the removed member, the shared mapper) |
| WP03 | Records and docs | WP01, WP02, for their final wording |

**Before implementation.** DC1, DC3, DC6 and DC10 are Charter's calls, written here as recommended and awaiting the
dispatcher's approval (design §11). The WPs implement them as recommended; if the dispatcher answers otherwise, amend
the affected WP before it is claimed. DC4's question (design §5.1) is raised for S2 and does not change WP01: the
replace's level clause stays.

The owned files are disjoint. Each WP lands with every test it touches green; no transient red is accepted.

## Subtask Index

| ID | Description | WP | Parallel |
|----|-------------|----|----------|
| T001 | Delete `ReadOnlyLevel` and its three calls (`PackRegistrationService.checkIdentity`, `PackUninstallService.judgeAndRemove`, `PackMutabilityPolicy.writableRootOf`); rewrite the javadocs of `MutabilityCheck`, `PackMutabilityPolicy`, `PackUninstallService` | WP01 | |
| T002 | The domain-link fix: the removal and the create consult `Locations.whyReadOnly` over the real directory (design §3.3); each path keeps its code | WP01 | |
| T003 | Unit tests: the rule's tests changed with the model (`PackMutabilityPolicyTest:388-414`, `PackRegistrationServiceTest:540-546`, `PackUninstallServiceTest`); the storage checks at every declared level; the domain-link case on the create, the replace, the removal and the granular writes | WP01 | |
| T004 | Remove `PackRegistration.level`: the schema (`required` and `properties`), `PackRegistrationMapper`, `RegistrationOutcome.level` if nothing else reads it, the mapper tests, the five examples | WP01 | [P] |
| T005 | Contract prose of the write paths (`409` descriptions), `packs_packId.yaml` (registration, `deletePack`, `getPack`), `CharterRefusalCode.yaml:41-43` | WP01 | [P] |
| T006 | Scenarios: `pack-write-refusals.feature` (positive controls; header), `registration/pack-uninstall.feature:318-361`, `registration/whole-pack-registration.feature:71`, `:947-966`; the switch-gate report; the `### Breaking` fragment | WP01 | |
| T007 | Reads: `PackSummaryQuery.stored` keeps only the configured lookup; `Summary.level` goes; the javadocs of `PackSummaryQuery` and `PackDocumentQuery`; `PackSummaryQueryTest:42-50`, `PackDocumentQueryTest:88-95` | WP02 | |
| T008 | Contract prose of the reads: `packs_packId_doc.yaml:30`, `responses/PackDocumentNotFound.yaml`, `OfferingPack.yaml:88`; the `### Changed` fragment | WP02 | [P] |
| T009 | Scenarios: `pack-document.feature:290-305`, `registration/registration-state.feature:88-121` | WP02 | |
| T010 | New `registration/foundation-packs-register-ordinarily.feature`: the #773 journey, the restore, the integrity pair, the removal, the placed-pack journey (design §6.3) | WP02 | |
| T011 | The downstream-lock test (DC12, design §4) | WP02 | [P] |
| T012 | ADR-0094 (design §8.1) | WP03 | |
| T013 | Notes on ADR-0065 (D3), ADR-0081 (D8), ADR-0093 (decisions 1 and 7); rule G1 | WP03 | [P] |
| T014 | Guides (`run-the-service.md`, `compose-packs.md`), `http-status-codes.md`, the release changelog entry | WP03 | [P] |
| T015 | Keystone §15 lines; the Wayfinder note in the PR description | WP03 | [P] |

## WP01: the writes

**Goal**: no write path refuses by level; the storage check holds on every path; the registration result answers no
level (FR-001 to FR-003, FR-005, FR-006, FR-008, FR-009; NFR-001, NFR-002; SC-001, SC-003, SC-005). **Priority**: P1.
**Prompt**: `tasks/WP01-the-writes.md`. **Concern**: IC-01.

T001 Retire `ReadOnlyLevel` and its calls (WP01)
T002 The domain-link fix (WP01)
T003 Unit tests for the writes and the storage checks (WP01)
T004 Remove `PackRegistration.level` (WP01)
T005 The write paths' contract prose (WP01)
T006 The write scenarios, the switch gate and the Breaking fragment (WP01)

## WP02: the reads and the journeys

**Goal**: no read hides a pack by its level; the #773 journey, the placed-pack journey and the integrity pair are
pinned (FR-004, FR-007, FR-009; SC-001, SC-002, SC-004). **Priority**: P1. **Prompt**:
`tasks/WP02-the-reads-and-the-journeys.md`. **Concern**: IC-02.

T007 The read refusal and `Summary.level` (WP02)
T008 The read prose and the Changed fragment (WP02)
T009 The read scenarios (WP02)
T010 The journeys feature (WP02)
T011 The downstream-lock test (WP02)

## WP03: records and docs

**Goal**: no record says a pack is read-only or unregistrable by its level; the ruled points and the design calls are
kept apart (FR-010, FR-011; SC-005). **Priority**: P2. **Prompt**: `tasks/WP03-records-and-docs.md`. **Concern**:
IC-03.

T012 ADR-0094 (WP03)
T013 The notes and G1 (WP03)
T014 The guides, the status codes, the changelog (WP03)
T015 Keystone §15 and the Wayfinder note (WP03)
