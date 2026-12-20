# Implementation Plan: Requirement kinds declared by the Mission definition

**Branch**: `feat/requirement-kinds` | **Date**: 2026-12-20 | **Spec**: [spec.md](spec.md) | **Design**: [design.md](design.md)
**Input**: Mission specification from `kitty-specs/requirement-kinds-01MAAC7F/spec.md`

**Planning answers.** The design is the engineering alignment. The Operator approved it on 2026-12-20 as drafted,
including all eight decisions of its §11 ("Approve design + §11", relayed by the Custodian Lab dispatcher). No planning
question remains open. The Architect accepted ADR-0092 on 2026-12-20 ("Accept ADR-0092", relayed by the dispatcher), which meets spec
C-002; implementation proceeds.

## Summary

A mission type gains an optional top-level `requirement_kinds` field. Each kind is `{prefix, term, coverage}`, with
`coverage` ∈ {`gated`, `reported`, `untracked`}. Absent means none, and an empty list is refused. The ID format
`[<slug>#]<PREFIX>-<digits>[<suffix>]` is stated once, in the packs README.

Charter:
- validates the field: schema, unique prefix, and term resolution as a reference;
- round-trips it;
- serves it on the mission-type reads as `requirementKinds`.

Both contracts change additively. Core is not changed. Open Packs declares after the release, and Core adopts
in its 4.0 release work, after Saving Grace (Operator, 2026-12-20).

## Technical Context

**Language/Version**: Java 25, Spring Boot 4 (the service). Contracts: JSON Schema (packs) and OpenAPI 3.1 (charter).
**Primary Dependencies**: as today; nothing new.
**Storage**: pack files under the configuration root; no new storage.
**Testing**:
- Contract scenarios (Cucumber) under `contracts/charter/scenarios/`.
- JUnit domain and storage tests.
- The whole-pack round trip (PROJECT_002, `:pack-validation:wholePackRoundTrip`).
- Planted refusal fixtures.
- `./gradlew verifyAll` on Java 25 is the gate.
- No mutation numbers are asked for; a targeted run is optional (charter, "How work lands").
**Target Platform**: the Charter service (jar), with the packs and charter contracts published as releases.
**Project Type**: an existing multi-module service plus two contracts.
**Performance Goals**: none new. The field is small, per mission type, read with the definition.
**Constraints**: spec C-001 to C-007. No Core changes, no executable check, no new kind, canonical model only.
**Scale/Scope**:
- one new value type and one field;
- about 6 schema and contract files;
- one ADR;
- example-pack content;
- about 5 refusal fixtures.

## Charter Check

| Rule (`.kittify/charter/charter.md`) | How this plan meets it |
|---|---|
| The model is canonical; no legacy reader; Open Packs follows | One shape, no default, no reader of an older shape. Open Packs declares after the release (open-packs#443). |
| Tests and examples use only the canonical shape | The example packs and contract examples carry the field. Only the planted refusal fixtures are non-canonical, as error-handling tests. |
| PROJECT_002: round-trip fidelity, no exclusions | The field is compared like every other member (FR-007, NFR-002). |
| Contract changes follow ADR-0022 | packs: Added. charter read: Added, with a consumer note (design §4). |
| Contract, architecture and domain changes get proportionate adversarial review at the plan point and before merge | Plan point: the design was assessed by a three-lens squad and approved by the Operator. Before merge: an in-session opposed-lens review, plus the landing squad. |
| Purpose before proxy (DIRECTIVE_056) | Every element is traced to a consumer need. B and C were challenged and dropped. No extra substantive-spec field. |
| Mutation testing is targeted (ADR-0062) | Optional targeted run on `RequirementKind` and the `MissionType` uniqueness rule, with survivors triaged. No score asked. |

No violations; Complexity Tracking is not needed.

## Project Structure

### Documentation (this mission)

```
kitty-specs/requirement-kinds-01MAAC7F/
├── spec.md
├── design.md                 # the approved design (the plan's ground truth)
├── plan.md                   # this file
├── research.md               # Phase 0: decisions and their evidence
├── data-model.md             # Phase 1: RequirementKind and the MissionType change
├── contracts/                # Phase 1: the contract fragments as drafted
├── quickstart.md             # Phase 1: how a pack author declares kinds
└── checklists/requirements.md
```

### Source Code (repository root)

```
contracts/packs/schemas/mission-type.schema.json          # requirement_kinds + $defs/RequirementKind
contracts/packs/README.md                                 # "Requirement IDs" section
contracts/packs/CHANGELOG.md                              # ### Added
contracts/charter/schemas/MissionType.yaml                # requirementKinds (required, may be empty)
contracts/charter/schemas/RequirementKind.yaml            # new
contracts/charter/changes/<date>-requirement-kinds.md     # ### Added + consumer note
contracts/charter/examples/Artifact.mission-type.yaml     # + requirementKinds (and the activation example)
contracts/charter/scenarios/**/mission-types*.feature     # read, absent → [], refusals
service/missions/.../missions/domain/RequirementKind.java # new value object + Coverage enum
service/missions/.../missions/domain/MissionType.java     # requirementKinds(), unique-prefix rule, writtenReferences()
service/packs/.../packs/infra/storage/MissionTypeYaml.java, MissionTypeDso.java, MissionTypeBinding.java
service/missions-edge/.../missions/infra/api/MissionBodies.java
service/packs/src/testFixtures/resources/example-packs/built-in/missions/software-dev/…  # declares FR/NFR/C/SC
service/packs/src/testFixtures/resources/example-packs/built-in/glossaries/spec-kitty-core.glossary.yaml  # kind terms
service/packs/src/testFixtures/resources/planted/…        # 5 refusal fixtures
docs/adr/0092-a-mission-type-declares-its-requirement-kinds.md  # Proposed, then Accepted by the Architect
docs/adr/0044-*.md, docs/adr/0064-*.md                    # amendment notes
docs/guides/compose-packs.md                              # declaring kinds
docs/conformance/divergence-register.md                   # Core keys kinds by type id until its flip
docs/conformance/divergences.yaml                         # the register's data twin (DivergenceRegisterTest)
service/packs/src/test/.../MissionTypeSchemaTest.java     # WP01: the schema's pinned fields
service/packs/src/test/resources/schema-fixtures/mission-type/accepted.mission-type.yaml  # WP01
docs/changelog/<date>-a-mission-type-declares-its-requirement-kinds.md
```

## Phase 0: research

`research.md` records the decisions and their evidence. All of them are already settled by the approved design.
- **The carrier.** Option A, against B (executable and as data) and C.
- **The three coverage values.** Derived from Core's finalize, the SC report and the untracked NFR/C.
- **Absent means none**, following the ADR-0089 d2 precedent.
- **The term as a reference**, with no derived edge (the ADR-0064 d11 option).
- **What research uses today.** DR, AR and QR; no SC.
- **The release order.** The service first, because its closed schema refuses an unknown field.
- **Core's adoption list** (design §8), including retiring Core's dead `requirement_kinds.py` seam.

No item needs further research.

## Phase 1: design artefacts

- `data-model.md`: `RequirementKind(prefix, term, coverage)` with `Coverage {GATED, REPORTED, UNTRACKED}`.
  `MissionType.requirementKinds()`: a list, empty when absent. Invariants: prefix pattern, unique prefix, list
  non-empty when present. References: each `term` joins `writtenReferences()`.
- `contracts/`: the JSON Schema and OpenAPI fragments exactly as in design §3–§4, and the README section text.
- `quickstart.md`: a pack author's three steps. Add the field. Make sure the glossary holds the terms, qualified when
  another pack holds them. Register the pack and read the kinds back.

## Implementation Concern Map

### IC-01 — The packs contract

- **Purpose**: define the field, its closed item shape and the one ID format, so Open Packs and any consumer can author
  and recognise kinds.
- **Relevant requirements**: FR-001, FR-002, FR-003, FR-005, FR-009; NFR-001.
- **Affected surfaces**:
  - `contracts/packs/schemas/mission-type.schema.json`;
  - `contracts/packs/README.md`;
  - `contracts/packs/CHANGELOG.md`;
  - packs vocabulary and parity tests, if the schema field list is pinned (e.g. `VocabularyEqualityTest`).
- **Sequencing/depends-on**: none. It lands first.
- **Risks**:
  - The packs `0.1.0-SNAPSHOT` already carries #807's breaking skill change; rc.4 releases both.
  - The closed schema means pinned field lists in tests must move with it.

### IC-02 — The domain and its storage

- **Purpose**: hold the declaration in the canonical model, enforce unique prefixes, and round-trip it faithfully.
- **Relevant requirements**: FR-001, FR-002, FR-004, FR-007; NFR-002.
- **Affected surfaces**:
  - `missions/domain/RequirementKind.java` (new) and `MissionType.java`;
  - `packs/infra/storage/MissionTypeYaml.java`, `MissionTypeDso.java` and `MissionTypeBinding.java`.
- **Sequencing/depends-on**: IC-01.
- **Risks**:
  - The writer must omit the field when the list is empty, so that absent round-trips as absent.
  - Authored order must be kept.
  - The unique-prefix refusal must name `/requirement_kinds/<n>/prefix` (the ADR-0067 precedent).

### IC-03 — Term resolution

- **Purpose**: judge each kind's term as a reference by the existing rule (ADR-0053 d7): refused when unqualified across packs or qualified with a pack that does not hold it, accepted (no holder) when a bare term resolves nowhere.
- **Relevant requirements**: FR-006; NFR-004.
- **Affected surfaces**:
  - `MissionType.writtenReferences()` (overriding `kernel/domain/CharterArtifact.java`);
  - the compose's reference check (`packs/domain/PackCompositionResolver.java`, `CompositionFactsBuilder.java`);
  - the ADR-0064 d11 table row.
- **Sequencing/depends-on**: IC-02.
- **Risks**:
  - It must not derive a `vocabulary` edge (the design's d11 choice). Otherwise the activation cascade changes.
  - Confirm that the existing reference codes (`pack_reference_unqualified`, `pack_reference_artifact_missing`) are
    raised for this kind of reference.

### IC-04 — The charter contract and reads

- **Purpose**: serve the declaration on the pack and effective mission-type reads, and describe what an empty list means.
- **Relevant requirements**: FR-002, FR-008, FR-012.
- **Affected surfaces**:
  - `contracts/charter/schemas/MissionType.yaml` and `RequirementKind.yaml` (new);
  - `missions-edge/.../MissionBodies.java`;
  - the contract examples;
  - the changelog fragment;
  - the contract scenarios (`mission-types.feature`, `effective-mission-types.feature`).
- **Sequencing/depends-on**: IC-02.
- **Risks**:
  - It is a required response member, so every example and scenario answer must carry it (ADR-0022 Added, the rc.5
    precedent).
  - The switch gate's coverage of success answers.

### IC-05 — The canonical examples and refusal fixtures

- **Purpose**: show and test the model as it is.
- **Relevant requirements**: FR-010; NFR-002, NFR-004; SC-002.
- **Affected surfaces**:
  - the example-pack software-dev mission type (FR/NFR/C/SC);
  - the round-trip research fixture (DR/AR/QR);
  - the example glossary: the terms `functional-requirement`, `non-functional-requirement` and `constraint`, plus the
    research terms where the fixture needs them, and a generic `requirement-id`;
  - five plants: four refusals (a duplicate prefix, `fr`, an unqualified cross-pack term, `[]`) and an unresolved bare
    term that registers, accepted with no holder.
- **Sequencing/depends-on**: IC-02, IC-03.
- **Risks**: the whole-pack round trip and the drift guard must stay green; the example pack's digests will move.

### IC-06 — Records and docs

- **Purpose**: record the decision and tell authors and consumers.
- **Relevant requirements**: FR-011, FR-012; SC-003.
- **Affected surfaces**:
  - ADR-0092 (Proposed, then Accepted only on the Architect's ruling);
  - the amendment notes on ADR-0044 and ADR-0064;
  - `docs/guides/compose-packs.md`;
  - `docs/conformance/divergence-register.md`;
  - a `docs/changelog/` entry.
- **Sequencing/depends-on**: ADR-0092 is drafted now (planning). The rest lands with the code.
- **Risks**: ADR-0092 must not be marked Accepted by this Mission; the Architect rules.

## Delivery and Core's adoption

1. **This Mission's release.**
   - packs contract `0.1.0-rc.4`, charter contract `0.2.0-rc.7` and service `0.1.0-rc.7`, cut together.
   - The service ships first, because its closed schema would refuse a pack carrying the field.
   - The tags are the Operator's to cut.
2. **Open Packs** (open-packs#443, not this Mission).
   - It bumps its `charter.lock` pin to the rc.7 service and pins packs contract rc.4, then declares: software-dev FR, NFR, C and SC; research DR, AR and QR; plan nothing.
     documentation, qa and cave-dev are its choice.
   - It adds the six per-kind terms and a generic `requirement-id` to the foundation glossary.
   - Charter then bumps `openPacksRef`.
3. **Core's adoption**, in Core's 4.0 release work, sequenced after Saving Grace and not inside it ("This definetly should go into 4.0, just not block Saving Grace. Note that Saving Grace is not the 4.0 release work in itself. It is a large part of it, but not the entire release.", Operator, 2026-12-20, relayed).
   - Core reads pack YAML directly, so its critical path is step 2, not the charter read. Core's reader ignores
     unknown keys, so step 2 does not disturb Core before it adopts.
   - Core's adoption (design §8):
     - feed the declared prefixes into `requirement_mapping/grammar.py`;
     - key buckets and the gated set on `coverage` (`mission_finalize_validation.py`, `runtime_bridge_guards.py:317`,
       `tasks_map_requirements.py:384`);
     - derive the substantive-spec kind check from the gated kinds (`_substantive.py:954`);
     - treat absent as none;
     - retire the dead `requirement_kinds.py` / `org_requirement_kinds.py` / `manifest_loader` seam.
   - The research document-structure rule stays Core's interim until open-packs#412.
   - Saving Grace keeps its interim `research` keying; Core's adoption follows it within the 4.0 release work.

## Review

- **Plan point.** Already done. The approved design went through a three-lens squad: architect lens on A, implementer
  lens on A+B, and an opposed lens.
- **Before merge.**
  - An in-session opposed-lens review sized to a contract and domain change.
  - Findings are handled by severity.
  - The "Adversarial review (in-session subagents)" comment on the pull request.
  - The landing squad.
