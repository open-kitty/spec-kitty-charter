# Tasks: Requirement kinds declared by the Mission definition

**Mission**: `requirement-kinds-01MAAC7F` | **Planning branch**: `feat/requirement-kinds` | **Merge target**:
`feat/requirement-kinds` (the branch then goes to `main` by one pull request, which the Operator merges).
**Inputs**: [spec.md](spec.md), [plan.md](plan.md) (IC-01 to IC-06), [design.md](design.md) (the approved design, the
source of truth), [data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md), ADR-0092
(Accepted by the Architect, 2026-12-20).

Five work packages. WP01 (packs contract) lands first; WP02 (domain and storage) builds on it; WP03 (charter
contract and reads) and WP04 (canonical examples, refusal fixtures and the snapshots they move) both build on WP02
and do not touch each other's files. WP05 (records and docs) is docs-only and can run beside the code lane.

**One known transient red.** `ExamplePackCoverageTest.everySchemaPropertyHasAnExample` (`:packs:test`) requires
every property of a bundled pack schema to be set by some example file. From WP01 until WP04 lands it names exactly
the `requirement_kinds` pointers (`/requirement_kinds`, `/requirement_kinds/*/prefix`, `/term`, `/coverage`) and no
other gap. WP01, WP02 and WP03 accept that one red, and only with exactly those pointers; WP04 turns it green. No
other test may be red at any WP's hand-off.

## Subtask Index

| ID | Description | WP | Parallel |
|----|-------------|----|----------|
| T001 | `mission-type.schema.json`: `requirement_kinds` after `requires_substantive_spec`, `$defs/RequirementKind` (design 3) | WP01 | |
| T002 | `MissionTypeSchemaTest`: canonical accepted fixture, refusal rows, term-pattern parity with glossary `see_also` | WP01 | |
| T003 | `contracts/packs/README.md`: the "Requirement IDs" section; `requirement_kinds` where the mission type is described | WP01 | [P] |
| T004 | `contracts/packs/CHANGELOG.md`: `### Added` line under `0.1.0-SNAPSHOT` | WP01 | [P] |
| T005 | `RequirementKind(prefix, term, coverage)` with `Coverage {GATED, REPORTED, UNTRACKED}` in `missions/domain` | WP02 | |
| T006 | `MissionType.requirementKinds()`, builder, unique-prefix guard, `writtenReferences()` with no derived edge | WP02 | |
| T007 | `MissionTypeDso` + `MissionTypeYaml`: read, write after `requires_substantive_spec`, omit empty, `uniqueItems` rule | WP02 | |
| T008 | `MissionTypeBinding`: DSO to entity and back | WP02 | |
| T009 | Storage tests: absent, order, round trip, omit-empty, repeated prefix at `/requirement_kinds/<n>/prefix` | WP02 | |
| T010 | Compose test: term judged as a reference (resolved, unresolved, unqualified, qualified); no `vocabulary` edge | WP02 | |
| T011 | `MissionType.yaml` gains required `requirementKinds`; new `RequirementKind.yaml` (design 4) | WP03 | |
| T012 | `MissionBodies` answers `requirementKinds`; controller tests for `[]` and a declared list | WP03 | |
| T013 | Contract examples `Artifact.mission-type.yaml`, `Artifact.activation-mission-type.yaml` | WP03 | [P] |
| T014 | Scenarios `mission-types.feature`, `effective-mission-types.feature`: declared list whole, absent is `[]`, winner whole | WP03 | |
| T015 | Changelog fragment `contracts/charter/changes/2026-12-20-requirement-kinds.md` (`### Added` + consumer note) | WP03 | [P] |
| T016 | Example pack: software-dev declares FR, NFR, C, SC; glossary terms; generic `requirement-id`; manifest restamp | WP04 | |
| T017 | Round-trip research fixture declares DR, AR, QR, with a glossary that holds their terms | WP04 | |
| T018 | Five plants: four refusals (duplicate prefix, `fr`, `[]`, unqualified cross-pack term) and an accepted unresolved bare term (no holder) | WP04 | |
| T019 | `RequirementKindPlantsTest`: the refusals with their code and pointer, the bare term accepted with no holder, each beside a clean control | WP04 | |
| T020 | Refresh the snapshots the examples and plants move: goldens and `facts/example-packs.json` | WP04 | |
| T021 | ADR-0044 amendment note; ADR-0064 decision 11 table row and dated note | WP05 | [P] |
| T022 | `docs/guides/compose-packs.md`: declaring requirement kinds | WP05 | [P] |
| T023 | Divergence register: `divergence-register.md` and `divergences.yaml`, one entry | WP05 | [P] |
| T024 | `docs/changelog/` entry for the change | WP05 | [P] |

## WP01 - The packs contract: `requirement_kinds` and the one ID format

**Goal**: the packs contract defines the optional `requirement_kinds` field with its closed item shape, and states
the requirement-ID format once (FR-001, FR-002, FR-003, FR-005, FR-009; NFR-001; SC-003). **Priority**: P1.
**Prompt**: `tasks/WP01-packs-contract-requirement-kinds.md`. **Concern**: IC-01.

T001 `mission-type.schema.json`: `requirement_kinds` after `requires_substantive_spec`, `$defs/RequirementKind` (WP01)
T002 `MissionTypeSchemaTest`: canonical accepted fixture, refusal rows, term-pattern parity (WP01)
T003 `contracts/packs/README.md`: the "Requirement IDs" section (WP01)
T004 `contracts/packs/CHANGELOG.md`: `### Added` line (WP01)

**Independent test**: `./gradlew :packs:test --tests '*MissionTypeSchemaTest*' --tests '*PackSchemasTest*'
--tests '*VocabularyEqualityTest*'`. **Dependencies**: none. **Risks**: the closed schema means a pinned field list
must move with it; `ExamplePackCoverageTest` turns red until WP04 (see above).

## WP02 - Domain and storage: the declaration held, guarded and round-tripped

**Goal**: `MissionType` holds its kinds in authored order (empty when absent), refuses a repeated prefix, writes
each term as a reference with no derived edge, and the YAML form reads and writes the field faithfully (FR-001,
FR-002, FR-004, FR-006, FR-007; NFR-002). **Priority**: P1. **Prompt**: `tasks/WP02-domain-and-storage.md`.
**Concerns**: IC-02, IC-03.

T005 `RequirementKind` and `Coverage` (WP02)
T006 `MissionType.requirementKinds()`, unique prefix, `writtenReferences()` (WP02)
T007 `MissionTypeDso` + `MissionTypeYaml` (WP02)
T008 `MissionTypeBinding` (WP02)
T009 Storage tests (WP02)
T010 Compose test: the term as a reference, no edge (WP02)

**Independent test**: `./gradlew :missions:test :packs:test --tests '*RequirementKind*' --tests '*MissionType*'`.
**Dependencies**: WP01. **Risks**: the writer must omit an empty list; the repeat must be reported at
`/requirement_kinds/<n>/prefix`; no `vocabulary` relation may be derived (ADR-0064 decision 11 row).

## WP03 - The charter contract and the mission-type reads

**Goal**: `getPackMissionType` and `getEffectiveMissionType` answer `requirementKinds`, required and possibly empty,
the layer-merge winner's list whole; the contract says what an empty list means and what a consumer must do (FR-002,
FR-008, FR-012; SC-001). **Priority**: P1. **Prompt**: `tasks/WP03-charter-contract-and-reads.md`. **Concern**: IC-04.

T011 `MissionType.yaml` + new `RequirementKind.yaml` (WP03)
T012 `MissionBodies` + controller tests (WP03)
T013 Contract examples (WP03)
T014 Contract scenarios (WP03)
T015 Changelog fragment with the consumer note (WP03)

**Independent test**: `./gradlew :contracts:check :missions-edge:test` and the `CharterContractSuite` for the two
features. **Dependencies**: WP02. **Risks**: a required response member must be in every example and every whole-body
scenario answer; the breaking-change gate's treatment of an added response member.

## WP04 - Canonical examples, refusal fixtures and the snapshots they move

**Goal**: the example packs and fixtures show the model as it is (software-dev FR, NFR, C, SC; research DR, AR, QR),
and five plants prove each invalid declaration is refused with its code and pointer and an unresolved bare term accepted with no holder (FR-003, FR-004,
FR-005, FR-006, FR-010; NFR-002, NFR-004; SC-002). **Priority**: P2. **Prompt**:
`tasks/WP04-canonical-examples-and-refusals.md`. **Concern**: IC-05.

T016 Example pack software-dev, glossary, manifest restamp (WP04)
T017 Round-trip research fixture (WP04)
T018 Five plants: four refusals and an accepted unresolved bare term (WP04)
T019 `RequirementKindPlantsTest` (WP04)
T020 Goldens and facts snapshot (WP04)

**Independent test**: `./gradlew :packs:test :pack-validation:test` (with `ExamplePackCoverageTest` green again).
**Dependencies**: WP02. **Risks**: example-pack digests move; the golden and facts snapshots must be regenerated and
their diffs read, not rubber-stamped.

## WP05 - Records and docs

**Goal**: the decision's amendment notes land on ADR-0044 and ADR-0064, and authors and consumers are told how to
declare kinds and what Core does until it adopts (FR-011, FR-012). **Priority**: P2. **Prompt**:
`tasks/WP05-records-and-docs.md`. **Concern**: IC-06.

T021 ADR-0044 note; ADR-0064 decision 11 row and note (WP05)
T022 `compose-packs.md` (WP05)
T023 Divergence register, page and YAML (WP05)
T024 `docs/changelog/` entry (WP05)

**Independent test**: the docs checks (`DivergenceRegisterTest`, the docs frontmatter and link checks).
**Dependencies**: none (docs-only; it describes the approved design). **Risks**: ADR-0092 is already Accepted and is
not edited here; the register's page and YAML must list the same id.

## Dependencies and lanes

- WP01 -> WP02 -> WP03 and WP04 (WP03 and WP04 own disjoint files and may run in parallel).
- WP05 has no dependency and owns only `docs/` files.
- Requirement coverage: FR-001 (WP01, WP02), FR-002 (WP01, WP02, WP03), FR-003 (WP01, WP04), FR-004 (WP02, WP04),
  FR-005 (WP01, WP04), FR-006 (WP02, WP04), FR-007 (WP02), FR-008 (WP03), FR-009 (WP01), FR-010 (WP04), FR-011
  (WP05), FR-012 (WP03, WP05).
- Met by how the work is arranged rather than by one WP: NFR-003 (one release, no outside dependency), SC-004 (no
  change outside this repository), and C-001 to C-007 (constraints every WP prompt repeats).

## MVP

WP01 plus WP02: the declaration is accepted, guarded and round-tripped. WP03 makes it consumable; WP04 makes the
examples canonical and the refusals proven.
