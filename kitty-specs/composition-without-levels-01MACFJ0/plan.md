# Implementation Plan: Composition without levels

**Branch**: `kitty/mission-composition-without-levels-01MACFJ0`, which merges into `feat/keystone-s2-levels-out`.
**Date**: 2026-12-21. **Spec**: [spec.md](spec.md). **Design**: [design.md](design.md).
**Input**: the Mission specification, `kitty-specs/composition-without-levels-01MACFJ0/spec.md`.

**Planning answers.** The design is the engineering alignment, and planning stops here (the plan point). Two things are
needed before tasks:

1. **The dispatcher's answers to the design calls in design §11.** DC-2, DC-4, DC-5, DC-6 and DC-7 are flagged for the
   Architect.
2. **The Architect's acceptance of ADR-0094** (spec C-009).

The work-package outline below assumes every §11 recommendation. Where an answer differs, the affected work package is
named in the table at the end.

## Summary

Charter replaces level ordering with dependency precedence, in one breaking change:

- **The winner.** The holder that builds on every other holder of an id wins.
- **Contests.** Unordered holders are a contest, and only a pack that builds on every contestant settles it. Between
  settlers, the one that builds on the others decides (a5).
- **Replacement.** A whole replacement is an explicit `overrides` entry that names the replaced pack and the version it
  was authored against (a1). A bare same-id redefinition is refused `pack_sibling_conflict`.
- **Presets.** The selection follows dependency order. The floor is the union of every copy of each preset the
  activation applied.
- **Level.** The level decides and orders nothing. `pack_level_violation` and `LayerOverrideSide.level` leave the
  contracts.

Both contracts take a `### Breaking` minor, released with the service.

## Technical Context

**Language/Version**: Java 25, Spring Boot 4 (the service). The contracts are JSON Schema (packs) and OpenAPI 3.1
(charter).

**Primary Dependencies**: as today. Nothing new.

**Storage**:

- Pack files are as today, with the new descriptor shape.
- Under DC-2 (a), an activation document gains `presets`, stored in its canonical form.

**Testing**:

- Contract scenarios (Cucumber), written first.
- JUnit domain tests:
  - permutation tests that reverse the configured packs and the roots, for order independence (NFR-003);
  - level-permutation runs, for SC-001.
- Planted refusal fixtures.
- The whole-pack round trip (PROJECT_002).
- `./gradlew verifyAll` on Java 25 is the gate.
- A targeted mutation run over the changed classes is optional and triaged: `LayerMerge`, `PackCompositionResolver`
  and the floor (ADR-0062). No mutation score is asked for.

**Target Platform**: the Charter service (jar), with the packs and charter contracts published as releases.

**Project Type**: an existing multi-module service plus two contracts.

**Performance Goals**: no change. The winner and the contest are computed per held id, over its holders, with the
builds-on reach the compose already computes.

**Constraints**: spec C-001 to C-009.

**Scale/Scope**:

- about 12 main classes across `packs`, `activations`, `pack-validation`, `kernel` and `web-transport`;
- about 10 contract schemas and 19 scenario files that touch overrides or contests;
- 2 example packs;
- 8 planted refusal fixtures;
- 1 ADR and about 9 records.

## Charter Check

| Rule (`.kittify/charter/charter.md`) | How this plan meets it |
|---|---|
| The model is canonical: no legacy reader, no deprecation window; Open Packs follows | One descriptor shape (`schema_version: "2.0"`). The 1.0 shape is refused, not read. Open Packs aligns in S4 after the release. |
| Tests and examples carry only the canonical shape | Example packs and scenarios carry the new entries. Only planted fixtures carry invalid shapes, as error-handling tests. No member is excluded from a round trip. |
| PROJECT_002: round-trip fidelity | Every new member is compared (FR-014, NFR-002). |
| Contract changes follow ADR-0022 | Both contracts take a `### Breaking` minor with a consumer note (design §4, §5). |
| Proportionate adversarial review at the plan point and before merge | Plan point: a two-lens self-review (design §13), stated as such. The dispatcher runs independent reviews. Before merge: in-session subagents, if available, and the landing review. |
| Purpose before proxy (DIRECTIVE_056) | Every change traces to a ruling or a design call with its purpose. No new code, refusal shape or notice is added beyond need (C-006, C-007). |
| Handle every finding when the work lands | The plan-point findings are fixed in the design. The escalations are §11 calls, not deferrals. |
| Mutation testing is targeted (ADR-0062) | Optional targeted run on the changed classes, with survivors triaged. |
| Commits end with the `Co-Authored-By: Claude <noreply@anthropic.com>` trailer, no model name | Every commit of this Mission. |

No violations, so Complexity Tracking is not needed.

## Project Structure

### Documentation (this mission)

```text
kitty-specs/composition-without-levels-01MACFJ0/
├── spec.md
├── design.md                 # the design at the plan point; §11 design calls; §13 self-review
├── plan.md                   # this file
├── research.md               # Phase 0: decisions and their evidence
├── data-model.md             # Phase 1: the entities and their rules
├── contracts/                # Phase 1: contract fragments as drafted
├── quickstart.md             # Phase 1: how a pack author replaces and settles
├── decisions/                # the intake Decision Moment
└── checklists/requirements.md
```

### Source code (repository root)

```text
contracts/packs/schemas/pack-descriptor.schema.json      # overrides forms, schema_version 2.0, depends_on.authored_against, pack_level clause
contracts/packs/CHANGELOG.md, contracts/packs/README.md   # ### Breaking; the explicit-override section
contracts/charter/schemas/LayerOverride.yaml, LayerOverrideSide.yaml, CharterRefusalCode.yaml,
  ActivationConfig.yaml, PackRegistrationNotices.yaml, OfferingPack.yaml, Effective*.yaml (level descriptions)
contracts/charter/changes/<date>-composition-without-levels.md
contracts/charter/scenarios/**                            # composition, layer-merge, presets, refusals
service/kernel/.../PackDescriptor.java, PackOverride.java, PackDependency (authored_against), RefusalCode.java
service/packs/.../domain/PackCompositionResolver.java, LayerMerge.java, LayerOverride.java, MergedClosure.java,
  PackGraph.java (reach), rules/EdgeIndexRules.java, PackCodes.java, RequiredFloor.java
service/packs/.../infra/storage/PackDescriptorReader.java, PackDescriptorDso.java, YamlSerializationStrategy.java
service/packs/.../application/GraphProjection.java, EffectivePromptQuery.java, PackRegistrationService (notices)
service/activations/.../EffectiveReadService.java, domain/EffectiveSet.java, DocumentRules / PresetRules (W17, floor),
  activation storage (presets)
service/activations/.../infra/packs/ClosureViewSession.java   # LayerOverrideSide without level
service/pack-validation/.../set/PackSetCheck.java; service/pack-doctor/.../Problems.java
service/web-transport/.../RefusalHandler.java
service/packs/src/testFixtures/resources/example-packs/{org-base,project,…}/pack.yaml
service/packs/src/testFixtures/resources/planted/…        # 8 refusal fixtures
docs/adr/0094-…md (number chosen when written); ADR-0048, 0053, 0059, 0012, 0066, 0020, 0038 notes
docs/architecture/composition-and-activation-rules.md, resolution-model.md, logical-model.md, descriptors.md
site/.contextive/definitions.yaml (glossary source; docs/glossary/ is regenerated from it)
docs/conformance/divergence-register.md, divergences.yaml   # DIV-218, DIV-219 (retired), DIV-225
docs/guides/compose-packs.md; docs/changelog/<date>-composition-without-levels.md
docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md §15 (S2 delivered, at landing)
```

## Phase 0: research

`research.md` records the decisions and their evidence. The rulings settle A, B, a1 and a5, and the design settles the
realization, subject to §11. Nothing needs further research. Three facts were verified for this plan:

- Open Packs is unaffected by the rules (`65469d02`).
- Charter's example packs need two changes.
- Applied presets are not stored today.

## Phase 1: design artefacts

- `data-model.md`: holder, winner, contest, replacement, settlement, applied preset, and the floor.
- `contracts/composition-without-levels-contract-fragments.md`: the descriptor's `overrides` and `depends_on`,
  `LayerOverrideSide`, the `CharterRefusalCode` removal, `ActivationConfig.presets` and the changelog fragments.
- `quickstart.md`: replacing, settling and fixing a refused closure.

## Work-package outline

These are for `/spec-kitty.tasks` after the §11 answers. They follow the model mission's shape: contract first, then
domain, reads, examples and records.

| WP | Title | Content | Depends on |
|---|---|---|---|
| WP01 | Packs contract and descriptor | Descriptor schema (the `overrides` forms, `schema_version` 2.0, `depends_on.authored_against`, the `pack_level` clause and the stale texts); the descriptor reader, DSO, writer and round trip; schema tests; the planted malformed fixtures; the packs CHANGELOG `### Breaking` | — |
| WP02 | Composition without levels | `PackCompositionResolver`: maximal-holder contests, entry validity, bare redefinition, settlement with a5, change contests, `STABLE_ORDER`, retiring `LEVEL_VIOLATION`. `LayerMerge`: the winner, steps, records, `LayerOverride.Side` without level, and settlement integrity (DC-5). `EdgeIndexRules` text. `RefusalCode`, `PackCodes`, `RefusalHandler`, pack-doctor `Problems`. Domain tests with permutations | WP01 |
| WP03 | Presets and the applied floor | The preset winner by dependency; `presetContests` keyed on `buildsOn`; `RequiredFloor` over the applied ids; `ActivationConfig.presets` (DC-2): storage, W17, the floor refusal on writes, and per-activation notices (`PackRegistrationNotices`) | WP02 |
| WP04 | Reads and charter contract | `LayerOverrideSide`; `CharterRefusalCode`; the level descriptions; the orders in `EffectiveReadService`, `EffectiveSet`, `GraphProjection` and `EffectivePromptQuery` (ADR-0066 d5); `PackSetCheck`; `ClosureViewSession`; the charter-contract fragment and consumer note; scenarios | WP02 (WP03 for the `ActivationConfig` and notices schemas) |
| WP05 | Canonical examples and scenarios | The example packs (`org-base`'s replacement; `project`'s settlement form, design §8); scenario packs rewritten to state dependency and entries; the 8 planted refusal fixtures; `golden/composition.json`; the whole-pack round trip; NFR-003 and SC-001 runs | WP02, WP03, WP04 |
| WP06 | Records | ADR-0094; supersession and amendment notes (ADR-0048, 0053, 0059, 0012, 0066, 0020, 0038, decision `01M6ZCXAJ9`); the rules doc (C5, C10, C14 to C18, C21, C29, C31, C34, W17, notation, the status table); resolution model, logical model, `descriptors.md`; the glossary source (`site/.contextive/definitions.yaml`) and the regenerated `docs/glossary/`; DIV-218, DIV-219 and DIV-225; the compose-packs guide; the changelog entry; the draft Open Packs S4 issue (`open-packs#TBD-s4-descriptor`) in `research/` | design approval; final text after WP05 |

**Lanes.**

- WP01, then WP02, then WP03 and WP04 in parallel, then WP05.
- WP06 can start once the ADR is accepted, and closes last.

### Sequencing against S1 and C

- **Tasks** may be generated once §11 is answered.
- **Implementation starts after C (#835) and S1 have merged to `main`** (spec C-001):
  1. `feat/keystone-s2-levels-out` is rebased onto that `main`, and the mission branch follows.
  2. The design's §10 lists what S2 relies on from each.
  3. If S1 is still open when tasks are ready, WP01 and WP06's ADR draft may proceed, because they touch no `ReadOnlyLevel`
     code. WP02 waits.
- **The ADR number** is chosen when it is written, against `main` and the open PRs. S1 may take one first.
- **The D5 relationships Mission** may join the same minor. It touches `Relationship` slot identity, not these classes.

### If a §11 answer differs from the recommendation

| Call and answer | Effect |
|---|---|
| DC-1 (b) or (c) | WP01 and WP02 change the entry carrier; the algorithm is the same |
| DC-2 (b) | WP03 drops the activation member; the floor is over the adopted closure's governing presets; the `ActivationConfig` change leaves WP04 |
| DC-2 (ii) | WP03 adds a `schemaVersion: 3` upgrade on read |
| DC-3 (b) or (c) | WP01 removes `pack_level`; WP05 changes about 180 fixture and scenario files; (c) is a separate Mission |
| DC-4 (a) | WP01 drops `depends_on.authored_against`; S3 breaks the descriptor again |
| DC-5 (b) | WP02 drops the settlement gate; DIV-219 stays (reworded) |
| DC-6 (b) | WP02 accepts agreeing unordered settlers |
| DC-7 (b) or (c) | WP01 adds a preset entry, or WP02 refuses same-id preset copies |

## Complexity Tracking

Not needed: no charter violation.
