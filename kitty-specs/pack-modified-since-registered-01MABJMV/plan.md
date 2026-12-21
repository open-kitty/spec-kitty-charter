# Implementation Plan: A pack modified since it was registered says so

**Branch**: `feat/pack-modified-since-registered` (planning on `kitty/mission-pack-modified-since-registered-01MABJMV`) | **Date**: 2026-12-21 | **Spec**: [spec.md](spec.md) | **Design**: [design.md](design.md)
**Input**: Mission specification from `kitty-specs/pack-modified-since-registered-01MABJMV/spec.md`

**Planning answers.** The design is the engineering alignment, and two independent reviews have been folded in (design
§14). The Architect's ruling of 2026-12-21 ("Accept, implement now", relayed by the dispatcher) fixes five points, R1
to R5. The Operator approved the design's own calls, DC1 to DC7, on 2026-12-21: "Approve all as recommended", and for the
`DELETE`s "200 with notices, reverse DM" (design §11, relayed by the dispatcher). It releases after rc.7.

## Summary

- **The read.** A stored pack is `modified` when its revision differs from the revision the service first recorded
  for its stored `pack_version`, `registered` when it equals it, and `unrecorded` when there is no record. The state is
  derived on read and nothing is stored.
  - `PackRegistration` (`getPack` and the registration result) and `OfferingPack` (the offering and an activation's
    packs read) gain `registrationState` (required) and `registeredRevision` (absent when unrecorded).
  - The activation packs read's entity tag covers the state.
  - A granular write first records the pack's canonical revision for an unrecorded version, so packs placed as files
    are covered and restorable.
- **The restore.** A registration at the stored version whose content equals the registered revision is a restore
  (`replaced`).
- **Notices.** Granular writes answer the registration's notices, and the two `DELETE`s answer `200` with a body.
- **Records.** ADR-0093 records it, amending ADR-0081 D2 and D9 and ADR-0065 D4 and D9. ADR-0012 d1 and the
  `MutabilityLevel` javadoc get the gap 6 annotation.

## Technical Context

**Language/Version**: Java 25 (the service); OpenAPI 3.1 and YAML (the charter contract); Gherkin (contract scenarios).
**Primary Dependencies**: the existing service modules `packs`, `activations`, `charter-api` (generated); no new
dependency.
**Storage**: the existing version history (`<writable root>/.history/<packId>.json`); nothing new is persisted.
**Testing**:
- unit tests beside `PackVersionHistoryTest`, `PackRegistrationServiceTest`, `ClosureImpactCheckActivationsAffectedTest`
  and `PerArtifactImpactTest`;
- the contract scenarios;
- `./gradlew verifyAll` on Java 25, which includes the whole-pack round trip.

**Target Platform**: the Charter service jar, with the charter contract.
**Project Type**: an existing multi-module service plus its contract.
**Performance Goals**: NFR-002 and NFR-003 (no extra compose; at most one revision per recorded pack on a read).
**Constraints**: spec C-001 to C-006.
**Scale/Scope**:
- about 20 service classes touched;
- 2 schemas amended, 2 further write shapes amended, and 1 schema added;
- 4 contract fragments;
- 2 new feature files;
- about 33 scenario steps updated;
- 1 ADR, plus 3 amendment or annotation notes.

## Charter Check

| Rule (`.kittify/charter/charter.md`) | How this plan meets it |
|---|---|
| The model is canonical; no legacy reader; no deprecation window | One read shape. The `DELETE`s move to `200` outright, with no dual status. Nothing reads an older shape |
| Tests and examples use only the canonical shape | Every example carrying `OfferingPack` or `PackRegistration` gains the required member. Refusal tests are the only non-canonical shapes |
| PROJECT_002: round-trip fidelity | No pack file or packs-contract schema changes. The round trip is untouched (NFR-004) |
| Contract changes follow ADR-0022 | Added, Changed and Breaking fragments (design §6) |
| Proportionate adversarial review at the plan point and before merge | Plan point: design §14. Before merge: an in-session review sized to a contract change with one Breaking item |
| Purpose before proxy | Every element traces to Q2 ("must not misrepresent") or Q4 ("availability is not adoption"). The effective reads and a new outcome were challenged and dropped |
| Mutation testing is targeted (ADR-0062) | Optional, on `PackVersionHistory`, `RegistrationState` and `PackRegistrationService`, with survivors triaged. No score asked |
| ADR number chosen against `main` and open PRs | 0093 is free (#831 holds 0092) |

No violations, so Complexity Tracking is not needed.

## Project Structure

### Documentation (this mission)

```
kitty-specs/pack-modified-since-registered-01MABJMV/
├── spec.md
├── design.md          # the design at the plan point, with its review (§14)
├── plan.md            # this file
├── research.md        # Phase 0: decisions and evidence
├── data-model.md      # Phase 1: RegistrationState and the changed records
├── contracts/         # Phase 1: the contract fragments as drafted
├── quickstart.md      # Phase 1: how an operator reads, edits and restores
└── checklists/requirements.md
```

### Source Code (repository root)

```
contracts/charter/schemas/PackRegistration.yaml, OfferingPack.yaml           # + the two members
contracts/charter/schemas/Artifact.yaml, RelationshipRegistered.yaml         # + notices
contracts/charter/schemas/PackContentRemoved.yaml                            # new
contracts/charter/schemas/PackRegistrationNotices.yaml                       # description
contracts/charter/paths/packs_packId.yaml                                    # deletePack prose; version rule
contracts/charter/paths/packs_packId_artifacts_kind_artifactId.yaml          # DELETE 204 -> 200
contracts/charter/paths/packs_packId_relationships.yaml                      # DELETE 204 -> 200
contracts/charter/examples/…                                                 # design §6.3
contracts/charter/changes/<date>-*.md                                        # four fragments
contracts/charter/headers/ActivationPackListETag.yaml                         # the tag covers the states
contracts/charter/scenarios/registration/registration-state.feature           # new (WP01)
contracts/charter/scenarios/registration/restore-the-registered-release.feature  # new (WP02)
contracts/charter/scenarios/pack-write-notices.feature                       # new (WP03)
service/activations/.../application/ActivationService.java                  # closureTag + states
service/packs/.../application/PackVersionHistory.java, RegistrationState.java, PackRegistrations.java
service/packs/.../application/PackRegistrationService.java, PackSummaryQuery.java, OfferingReadService.java
service/packs/.../application/ClosureImpactCheck.java, ActivationImpact.java, PackWriteStore.java
service/packs/.../application/{Directive,Paradigm,Styleguide,Toolguide,Relationship}RegistrationService.java
service/packs/.../application/ArtifactRemovalService.java, RelationshipRemovalService.java
service/packs/.../infra/storage/PackCommitStore.java, CommitStorePackWriteStore.java
service/packs/.../infra/api/PackRegistrationMapper.java, OfferingController.java, the write controllers
service/activations/.../domain/ClosureSnapshot.java, infra/packs/PacksAvailability.java, infra/api/ActivationMapper.java
docs/adr/0093-*.md (new); docs/adr/0081-*.md, 0065-*.md, 0012-*.md (notes)
service/packs/.../domain/MutabilityLevel.java (javadoc only)
docs/conformance/divergence-register.md, divergences.yaml (DIV-602)
docs/guides/compose-packs.md, docs/architecture/composition-and-activation-rules.md
docs/changelog/<date>-a-pack-modified-since-registered-says-so.md
```

## Phase 0: research

`research.md` records each decision, with the evidence for it, and the open questions passed to the Operator. No
item needs further research before tasks.

## Phase 1: design artefacts

- `data-model.md`: `RegistrationState` and the records that carry it or the notices.
- `contracts/`: the schema and changelog fragments as drafted (design §3, §5, §6).
- `quickstart.md`: read the state, edit, see it, restore.

## Implementation Concern Map

### IC-01: The derived state on read (WP01)

- **Purpose:** answer the state wherever packs are listed or read.
- **Relevant requirements:** FR-001 to FR-004, FR-009; NFR-001, NFR-002.
- **Affected surfaces:** the pure rule, the read port, `getPack`, the registration result, the offering, the
  activation's packs read and its entity tag, two schemas and their examples, its `Added` fragment.
- **Sequencing:** first. WP02 uses `RegistrationState`.

### IC-02: The history write side (WP02)

- **Purpose:**
  - every service write heals the history from the pack's canonical form before it changes a pack;
  - the registered release can be restored at its version.
- **Relevant requirements:** FR-005 to FR-007, FR-009.
- **Affected surfaces:** a shared canonical-revision function; the heal in `PackCommitStore.commitEdited` (immediately
  before `rename.swap`, skipped with no writable root) and the two existing heal sites;
  `PackRegistrationService.applyVersionRule` and its second `requireNewer`; the `version` prose; the restore and
  placed-pack scenarios.
- **Sequencing:** after WP01.
- **Risk:** a granular write now fails `pack_unreadable` on an unreadable history file (design §11 D2, D7).

### IC-03: Notices on granular writes (WP03)

- **Purpose:** no change of force is silent, whichever path made it.
- **Relevant requirements:** FR-008, FR-009; NFR-003.
- **Affected surfaces:** `ClosureImpactCheck.judge(Write)`, the write and removal stores and services, the
  controllers, three schemas and one new one, the two `DELETE` paths, its `Added` and `Breaking` fragments and
  examples, about 33 scenario steps.
- **Sequencing:** independent of WP01 and WP02.
- **Risk:** the Breaking `204` to `200`, which reverses `DM-01M6TQ62HXYF362GAFS2BZ3PGF` (design §11 D3).

### IC-04: Records and docs (WP04)

- **Purpose:** the model's change is ruled and traceable, and the gap 6 records agree with the code.
- **Relevant requirements:** FR-010 to FR-012.
- **Affected surfaces:** ADR-0093 (its Status separates R1 to R5 from DC1 to DC7), the ADR-0081, ADR-0065 and
  ADR-0012 notes, the `MutabilityLevel` javadoc rewrite, DIV-602, the guides, the release changelog.
- **Sequencing:** last, for the wording.

## Delivery

- One PR from `feat/pack-modified-since-registered` to `main`, for the Operator to merge. It refers to
  wayfinder#120 (gaps 3 and 6), #818 and #773; no tracking issue is filed.
- The release that carries it is later, and the Operator's to cut. It does not gate rc.7.
- Open Packs: nothing to do.
- Core: nothing until it reads the field through the generated client.

## Review

- **Plan point.** Design §14 records the author's pass and the two independent reviews (code lens; dispositions
  lens), with every finding handled.
- **Before merge:**
  - an in-session adversarial review sized to a contract change with one Breaking item;
  - findings handled by severity;
  - the "Adversarial review (in-session subagents)" PR comment.
