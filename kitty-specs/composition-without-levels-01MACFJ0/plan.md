# Implementation Plan: Composition without levels

**Branch**: `kitty/mission-composition-without-levels-01MACFJ0`, which merges into `feat/keystone-s2-levels-out`.
**Date**: 2026-12-21, revised after two independent reviews. **Spec**: [spec.md](spec.md). **Design**: [design.md](design.md).
**Input**: the Mission specification, `kitty-specs/composition-without-levels-01MACFJ0/spec.md`.

**Planning answers.** The design is the engineering alignment, and planning stops here (the plan point). Two things are
needed before tasks:

1. **The answers to design §11**, each by the party named there:
   - the Architect: DC-2, DC-5, DC-6 and DC-7;
   - the Operator: DC-14, and DC-2's ADR-0020 reversal if (a) is chosen;
   - the dispatcher, approving Charter's calls: the rest.
2. **The Architect's acceptance of ADR-0094** (spec C-009).

The outline assumes every §11 recommendation. The table at the end says what changes when an answer differs.

## Summary

Charter replaces level ordering with dependency precedence, in one breaking change:

- **The winner.** Over an acyclic closure, the holder that builds on every other holder of an id wins.
- **Contests.** Unordered holders, and separately unordered changers, are contests. Only a pack that builds on every
  contestant settles one. Between settlers, the one that builds on the others decides (a5).
- **Replacement.** A whole replacement is an explicit `overrides` entry that names the replaced pack and the version it
  was authored against (a1). A bare same-id redefinition is refused `pack_sibling_conflict`.
- **Presets.** The selection follows dependency order. The floor is a union of preset copies, with its reach decided by
  DC-2.
- **Level.** The level decides and orders nothing in composition. It stays as a storage placement label.
  `pack_level_violation`, `pack_level_missing` and `LayerOverrideSide.level` go.

Both contracts take a `### Breaking` minor, released with the service.

## Technical Context

**Language/Version**: Java 25, Spring Boot 4 (the service). The contracts are JSON Schema (packs) and OpenAPI 3.1
(charter).

**Primary Dependencies**: as today. Nothing new.

**Storage**: pack files are as today, with the new `overrides` forms. Under DC-2 (b), activations change nothing.
Under (a), they gain `presets`.

**Testing**:

- Contract scenarios (Cucumber), written first.
- JUnit domain tests:
  - permutation tests for order independence (NFR-003);
  - level-permutation runs (SC-001).
- Planted refusal fixtures.
- The whole-pack round trip (PROJECT_002).
- `./gradlew verifyAll` on Java 25 is the gate.
- An optional, triaged mutation run over the changed classes only (ADR-0062).

**Target Platform**: the Charter service (jar) and the two contracts, released together.

**Project Type**: an existing multi-module service plus two contracts.

**Performance Goals**: no change. The rules run per held id over its holders, with the reach the compose computes.

**Constraints**: spec C-001 to C-009.

**Scale/Scope** (from the code review's counts):

- about 20 main classes across `packs`, `activations`, `pack-validation`, `kernel` and `web-transport`;
- about 12 contract schemas and examples;
- about 19 scenario files touching overrides and contests, plus those that expected an unrelated cross-level replacement;
- 2 example packs;
- 8 planted refusal fixtures;
- 1 ADR and about 12 records and docs.

## Charter Check

| Rule (`.kittify/charter/charter.md`) | How this plan meets it |
|---|---|
| The model is canonical: no legacy reader, no deprecation window; Open Packs follows | The old `overrides` form is refused by the closed schema, and nothing reads it. `schema_version` is unchanged (DC-12 (b)). The unversioned descriptor's ADR-0066 slot path predates S2 and is recorded as a follow-up, not added to. Open Packs aligns in S4. |
| Tests and examples carry only the canonical shape | The example packs and scenarios carry the new entries. Only planted fixtures carry invalid shapes. No member is excluded from a round trip. |
| PROJECT_002: round-trip fidelity | Every new member is compared (FR-014, NFR-002). |
| Contract changes follow ADR-0022 | Both contracts take a `### Breaking` minor with a consumer note (design §4, §5). |
| Proportionate adversarial review at the plan point and before merge | Plan point: a self-review, and two independent reviews (code and dispositions) run by the dispatcher, each recorded with what it read and its limits (design §13). Before merge: in-session subagents and the landing review. |
| Handle every finding when the work lands | Every plan-point finding is folded into the design (§13), and none is deferred. The open choices are §11 calls with a named decider. |
| Purpose before proxy (DIRECTIVE_056) | The proxy diagnostic `pack_level_missing` is dropped. No new code, refusal shape or notice is added beyond need. |
| Mutation testing is targeted (ADR-0062) | Optional, triaged, and over the changed classes only. |
| Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>`, no model name | Every commit of this Mission. |

No violations.

## Project Structure

### Documentation (this mission)

```text
kitty-specs/composition-without-levels-01MACFJ0/
├── spec.md
├── design.md                 # the design; §11 design calls with deciders; §13 reviews at the plan point
├── plan.md                   # this file
├── research.md
├── data-model.md
├── contracts/
├── quickstart.md
├── decisions/
└── checklists/requirements.md
```

### Source code (repository root)

```text
contracts/packs/schemas/pack-descriptor.schema.json      # overrides forms, pack_level clause and texts
contracts/packs/CHANGELOG.md, contracts/packs/README.md
contracts/charter/schemas/LayerOverride.yaml, LayerOverrideSide.yaml, CharterRefusalCode.yaml,
  PackRegistrationNotices.yaml, OfferingPack.yaml, Effective*.yaml (level descriptions), ActivationConfig.yaml
contracts/charter/examples/EffectiveGraph.layer-override.yaml
contracts/charter/changes/<date>-composition-without-levels.md; contracts/charter/scenarios/**
service/kernel/.../PackDescriptor.java, PackOverride.java, RefusalCode.java
service/packs/.../domain/PackCompositionResolver.java, LayerMerge.java, LayerOverride.java, MergedClosure.java,
  InForceResolution.java, rules/EdgeIndexRules.java, PackCodes.java, RequiredFloor.java, Diagnostic.java
service/packs/.../infra/storage/PackDescriptorReader.java, PackDescriptorDso.java, YamlSerializationStrategy.java
service/packs/.../application/ClosureQueries.java, ClosureView.java, GraphProjection.java, EffectivePromptQuery.java
service/activations/.../EffectiveReadService.java, EffectiveReadMapper, domain/EffectiveSet.java, MergedSnapshot.java,
  infra/packs/ClosureViewSession.java (and, under DC-2 (a), DocumentRules, ActivationPresetService, storage)
service/pack-validation/.../set/PackSetCheck.java, placement/LevelRules.java; service/pack-doctor/.../Problems.java
service/web-transport/.../RefusalHandler.java; WireTokenParityTest
service/packs/src/testFixtures/resources/example-packs/{org-base,project}/…; planted/… (8 fixtures; core-verdicts.json kept)
docs/adr/0094-…md; notes on ADR-0048, 0053, 0059, 0012, 0030, 0066, 0038 (and 0020 under DC-2 (a))
docs/architecture/composition-and-activation-rules.md, resolution-model.md, logical-model.md, descriptors.md
docs/development/http-status-codes.md, docs/api/service-contract.md, docs/guides/compose-packs.md
site/.contextive/definitions.yaml (glossary source; docs/glossary/ is regenerated from it)
docs/conformance/divergence-register.md, divergences.yaml   # DIV-218, DIV-219, DIV-225, a PACK_LEVEL_MISSING entry
docs/changelog/<date>-composition-without-levels.md; the Keystone page §15 (at landing)
```

## Phase 0 and Phase 1

- `research.md` records the decisions and the verified facts.
- `data-model.md`, `contracts/` and `quickstart.md` follow the design and its recommended calls.

## Work-package outline

| WP | Title | Content | Depends on |
|---|---|---|---|
| WP01 | Packs contract and descriptor | The `overrides` forms; dropping the `pack_level` clause; the stale texts and the `pack_level` purpose text; the descriptor reader, DSO, writer and round trip; schema tests; the old-form fixture; the packs CHANGELOG `### Breaking` | — |
| WP02 | Composition without levels | `PackCompositionResolver`: cycles first; maximal-holder and change contests; structural entry validity (DC-16); bare redefinition; settlement with a5 and non-counting entries (DC-13); `STABLE_ORDER`; retiring `LEVEL_VIOLATION`. `LayerMerge`: the winner, steps, integrity per replacement and DC-5, records, `LayerOverride.Side` without level. `EdgeIndexRules` text. `RefusalCode`, `PackCodes`, `RefusalHandler`, pack-doctor `Problems`. Domain tests with permutations | WP01 |
| WP03 | Presets and the floor | The preset winner by dependency (`LayerMerge`, `ClosureQueries.winningPresets`); `presetContests` on `buildsOn`; the union floor without levels (`RequiredFloor`, `ClosureView.floor`); the notices text. Under DC-2 (a) only: `ActivationConfig.presets`, the per-activation floor at the §6 sites, W17 and un-apply | WP02 |
| WP04 | Reads and the charter contract | `LayerOverrideSide`, `MergedSnapshot`, `ClosureViewSession`, `EffectiveReadMapper`, `WireTokenParityTest` and the contract example; `CharterRefusalCode`; the level descriptions; the deciding overrider order (`InForceResolution.inRuledOrder`, `EffectiveReadService`, `conditionallyOverriddenBy`; DC-14); the `satisfiedBy` and `GraphProjection` order; `EffectivePromptQuery` (DC-11); `closureFingerprint`; `PackSetCheck`; dropping `PACK_LEVEL_MISSING`; the charter fragment; scenarios | WP02 (WP03 for the notices) |
| WP05 | Canonical examples and scenarios | The example packs (design §8); scenario packs restated with `depends_on` and entries, and those whose subject is now a refused contest (for example `layer-merge.feature:26-87`); the 8 planted fixtures; `golden/composition.json`; the `core-verdicts.json` parity expectation; the whole-pack round trip; the NFR-003 and SC-001 runs | WP02, WP03, WP04 |
| WP06 | Records | ADR-0094 (R-points labelled Decided or Relayed); the clause-level supersessions and amendments of design §9; the rules doc; resolution and logical models; `descriptors.md`; the status-code and service-contract docs; the glossary source and its regenerated `docs/glossary/`; DIV-218, DIV-219, DIV-225 and the new entry; the compose guide; the changelog; the draft Open Packs S4 issue and the Wayfinder note in `research/` | design approval; final text after WP05 |

**Lanes.**

- WP01, then WP02, then WP03 and WP04 in parallel, then WP05.
- WP06 can start once the ADR is accepted, and closes last.

### Sequencing against S1 and C

- **Tasks** may be generated once §11 is answered.
- **Implementation starts after C (#835) and S1 have merged to `main`** (C-001):
  1. `feat/keystone-s2-levels-out` is rebased onto that `main`, and the mission branch follows.
  2. S1 must have removed `ReadOnlyLevel`, its three call sites and `PackSummaryQuery.java:147`'s built-in case (design
     §10).
  3. If S1 is still open, WP01 and WP06's ADR draft may proceed. WP02 waits.
- **The ADR number** is chosen when it is written, against `main` and the open PRs.
- **The D5 relationships Mission** may join the same minor.

### If a §11 answer differs from the recommendation

| Call and answer | Effect |
|---|---|
| DC-1 (b) or (c) | WP01 and WP02 change the entry carrier; the algorithm is the same |
| DC-2 (a) | WP03 adds `ActivationConfig.presets`, the per-activation floor at about six sites (design §6), W17 and un-apply. WP04 adds the client-breaking member and its note. WP06 adds the ADR-0020 amendment, by the Operator. Under (ii), also a `schemaVersion: 3` upgrade |
| DC-3 (b) | WP01 removes `pack_level`; WP05 changes about 250 files |
| DC-4 (b) | WP01 adds `depends_on.authored_against`; WP05 changes 29 feature files (135 entries), the example packs and the planted fixtures |
| DC-5 (b) | WP02 drops the settlement gate; DIV-219 is reworded, not retired |
| DC-6 (b) | WP02 accepts agreeing unordered settlers |
| DC-7 (b) or (c) | WP01 adds a preset entry, or WP02 refuses same-id preset copies |
| DC-12 (a) | WP01 requires `"2.0"`; WP05 changes about 660 `pack.yaml` blocks; retiring ADR-0066's slot path joins WP02 |
| DC-13 (b) | WP02 keeps refusing entries that do not count, including when a contest ends |
| DC-14 (a) or (c) | WP04 changes the deciding order, and the marks change with it |
| DC-16 (b) | WP02 and WP04 add a refusal code |

## Complexity Tracking

Not needed: no charter violation.
