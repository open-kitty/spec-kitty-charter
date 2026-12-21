# Implementation Plan: the pack level decides no write, registration or read

**Branch**: `feat/keystone-s1-retire-level-guard` (planning on `kitty/mission-built-in-pack-registers-ordinarily-01MACS5A`) | **Date**: 2026-12-21 | **Spec**: [spec.md](spec.md) | **Design**: [design.md](design.md)
**Input**: Mission specification from `kitty-specs/built-in-pack-registers-ordinarily-01MACS5A/spec.md`

**Planning answers.** The design is the engineering alignment, revised after two independent reviews (design §14)
and to the rulings of 2026-12-21. The rulings fix R1 and R4 to R8 (design §0): the Architect's ruling C ("then #818's
level guard is retired"), Keystone D3, dispositions Q2 to Q4, and the Operator's direction and rulings in the Forward
Bearings charter session (DC2: remove `PackRegistration.level`; the foundation packs are ordinary packs). R2 and R3 are
Charter's readings. The Architect accepted DC4, DC7 and DC12; the Operator accepted DC5, DC8, DC9 and DC11; DC1, DC3,
DC6 and DC10, Charter's calls as recommended, were accepted by the Operator's "Proceed with S1" (design §11).

## Summary

- **Retire the level guard.** Delete `ReadOnlyLevel` and its three calls (registration, uninstall, mutability check).
  Every pack is registered, replaced, written per artifact and removed by the same rules, the foundation packs included.
- **Lift the read refusal, and remove the level from the registration result.** `getPack` and `getPackDocument`
  answer every configured pack, with ADR-0093's `registrationState`. `PackRegistration.level` is removed.
- **Keep the storage check, and close its gap.** The three read-only-location checks keep their codes. The create and
  the removal also consult the read-only rule of a pack domain linked from outside the configuration root (#285),
  which today only the level guard covers, for `deletePack` of a pack that declares `pack_level: built-in` (design §3.3).
- **Integrity.** Unchanged; it never read the level (design §4).
- **Records.** A new ADR, ADR-0094, supersedes ADR-0065 D3's read-only rule and the operator decision
  `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1`, and amends ADR-0081 D8.

## Technical Context

**Language/Version**: Java 25 (the service); OpenAPI 3.1 and YAML (the charter contract); Gherkin (contract scenarios).
**Primary Dependencies**: the existing modules `packs`, `charter-api` (generated); no new dependency.
**Storage**: unchanged; nothing new is persisted.
**Testing**:
- unit tests beside `PackMutabilityPolicyTest`, `PackRegistrationServiceTest`, `PackSummaryQueryTest`,
  `PackDocumentQueryTest`, `StorageRootLocationsTest` and `LinkedPackCommitTest`;
- the contract scenarios;
- `./gradlew verifyAll` on Java 25, which includes the whole-pack round trip.

**Target Platform**: the Charter service jar, with the charter contract.
**Project Type**: an existing multi-module service plus its contract.
**Performance Goals**: NFR-004 (no added compose or listing).
**Constraints**: spec C-001 to C-006.
**Scale/Scope**:
- 1 class deleted, about 10 service classes touched (the guard, the reads, the mapper, the storage fix);
- 1 schema changed (`PackRegistration.level` removed), about 16 path, schema and response descriptions reworded, 5
  examples changed;
- 2 contract fragments, 1 release changelog entry;
- 5 feature files rewritten in part, 1 new feature file;
- 1 ADR, plus notes on 3 ADRs and the rules page.

## Charter Check

| Rule (`.kittify/charter/charter.md`) | How this plan meets it |
|---|---|
| The model is canonical; no legacy reader; no deprecation window | The guard goes outright: no flag, no transition rule, no read of the old behaviour |
| Tests and examples use only the canonical shape | The #818 scenarios are rewritten to the new behaviour; refusal scenarios stay only for refusals that remain (the storage check, the identity check) |
| PROJECT_002: round-trip fidelity | No pack file or packs-contract schema changes (NFR-003) |
| Contract changes follow ADR-0022 | A `### Breaking` fragment (the removed response member) and a `### Changed` fragment (the lifted refusals), design §6 |
| Proportionate adversarial review at the plan point and before merge | Plan point: design §14. Before merge: an in-session review sized to a contract change with one Breaking item and a removed guard |
| Purpose before proxy | Each change traces to a ruling (design §0); nothing is added to stand in for the guard, and no tier replaces the level (R8.4) |
| Mutation testing is targeted (ADR-0062) | Optional, on `PackSummaryQuery`, `PackUninstallService` and `PackMutabilityPolicy`, survivors triaged; no score asked |
| ADR number chosen against `main` and open PRs | S1 lands first and takes ADR-0094; S2's moves to ADR-0095 (design §8.1); confirmed when written |
| Issues | Nothing filed; #773 per design §11 DC9 |

No violations, so Complexity Tracking is not needed.

## Project Structure

### Documentation (this mission)

```
kitty-specs/built-in-pack-registers-ordinarily-01MACS5A/
├── spec.md
├── design.md          # the design at the plan point, with its review (§14)
├── plan.md            # this file
├── research.md        # Phase 0: evidence for each decision
├── data-model.md      # Phase 1: what is removed and what changes
├── contracts/         # Phase 1: the fragments as drafted
├── quickstart.md      # Phase 1: register, edit, see, restore, remove a foundation pack
└── checklists/requirements.md
```

### Source Code (repository root)

```
service/packs/.../domain/ReadOnlyLevel.java                                   # deleted
service/packs/.../domain/MutabilityCheck.java                                 # javadoc
service/packs/.../application/PackMutabilityPolicy.java                       # the call, javadoc
service/packs/.../application/PackRegistrationService.java                    # the call
service/packs/.../application/PackUninstallService.java                       # the call, javadoc
service/packs/.../application/PackSummaryQuery.java, PackDocumentQuery.java   # the read refusal, javadoc
service/packs/.../infra/storage/CommitStorePackWriteStore.java, PackCommitStore.java  # the domain-link fix
contracts/charter/schemas/PackRegistration.yaml                               # level removed
contracts/charter/schemas/CharterRefusalCode.yaml, OfferingPack.yaml          # prose
contracts/charter/paths/packs_packId*.yaml, responses/PackDocumentNotFound.yaml   # prose
contracts/charter/examples/PackRegistration*.yaml, PackRegistrationStatus.*.yaml  # level removed
contracts/charter/changes/<date>-*.md                                         # two fragments
contracts/charter/scenarios/pack-write-refusals.feature, pack-document.feature
contracts/charter/scenarios/registration/{pack-uninstall,whole-pack-registration,registration-state}.feature
contracts/charter/scenarios/registration/foundation-packs-register-ordinarily.feature  # new
docs/adr/0094-*.md (new); docs/adr/0065-*.md, 0081-*.md, 0093-*.md (notes)
docs/architecture/composition-and-activation-rules.md                         # G1
docs/guides/run-the-service.md, compose-packs.md; docs/development/http-status-codes.md
docs/changelog/<date>-the-pack-level-decides-no-write-registration-or-read.md
docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md   # one dated line
```

## Phase 0: research

`research.md` records each decision with its evidence. No item needs further research before tasks.

## Phase 1: design artefacts

- `data-model.md`: nothing persisted; the rule and the response member removed.
- `contracts/`: the fragments as drafted (design §6).
- `quickstart.md`: register the foundation packs, edit, see `modified`, restore, remove.

## Implementation Concern Map

### IC-01: The writes (WP01)

- **Purpose:** no write path refuses by level; the storage check stays and holds for a linked-out domain.
- **Relevant requirements:** FR-001 to FR-003, FR-005 to FR-009.
- **Affected surfaces:** `ReadOnlyLevel` and its three calls; the javadocs; the domain-link fix in
  `CommitStorePackWriteStore.requireRemovableEntry` / `removeWhole` and `PackCommitStore.requireWritableLocation` /
  `create`, with its tests; `PackRegistration.level` removed (schema, mapper, outcome, examples); the write paths' prose; the `### Breaking` fragment; three
  feature files; the storage-check tests at every declared level; the switch-gate report.
- **Sequencing:** first. WP02 needs the enum.

### IC-02: The reads and the journey (WP02)

- **Purpose:** no read hides a pack by its level; the #773 journey, the placed-pack journey and the integrity pair are pinned.
- **Relevant requirements:** FR-004, FR-007, FR-009.
- **Affected surfaces:** `PackSummaryQuery.stored`; the read prose; the `### Changed` fragment; two feature files;
  the new `foundation-packs-register-ordinarily.feature` (the #773 and the placed-pack journeys); the downstream-lock test.
- **Sequencing:** after WP01.

### IC-03: Records and docs (WP03)

- **Purpose:** no record says a pack is read-only or unregistrable by its level; the ruled points and the design calls are kept apart.
- **Relevant requirements:** FR-010, FR-011.
- **Affected surfaces:** ADR-0094 (with the open read-only offering); notes on ADR-0065, ADR-0081, ADR-0093 (the #773
  re-pointing); G1; the guides; the status-code reference; the release changelog entry; Keystone §15 (S1 done, and
  "Still waiting"); a Wayfinder note in the PR description.
- **Sequencing:** last, for the wording.

## Delivery

- One PR from `feat/keystone-s1-retire-level-guard` to `main`, for the Operator to merge. It refers to #773 and #818,
  and closes #773 (DC9).
- The release that carries it is the Operator's to cut, after rc.7, with ADR-0093's changes.
- Open Packs: nothing to do. Core: nothing until it reads the service.

## Review

- **Plan point.** Design §14.
- **Before merge:**
  - an in-session adversarial review sized to a contract change with one Breaking item and a removed guard, with a
    code lens and a dispositions lens;
  - findings handled by severity;
  - the "Adversarial review (in-session subagents)" PR comment.
