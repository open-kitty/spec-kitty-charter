# Implementation Plan: Composition without levels

**Branch**: `kitty/mission-composition-without-levels-01MACFJ0`, which merges into `feat/keystone-s2-levels-out`.
**Date**: 2026-12-21, revised after two independent reviews and widened by the Operator's ruling retiring the pack level (design §14). **Spec**: [spec.md](spec.md). **Design**: [design.md](design.md).
**Input**: the Mission specification, `kitty-specs/composition-without-levels-01MACFJ0/spec.md`.

**The Operator's direction of 21 December (R10)** keeps the S1 to S4 arrangements, requires S2 to retire level semantics
from the assurance machinery too, and pauses further modelling until Saving Grace lands and Operation Crossroads
reports. No new question goes to the Operator from this plan.

**Planning answers.** The design is the engineering alignment, and planning stops here (the plan point). Two things are
needed before tasks:

1. **The answers to the open calls in design §11.**
   - The Operator decided DC-19 ("One Mission, separate retirement lane"), DC-20 (keep `pack_level` as a display label)
     and DC-22 (Open Packs renames its aggregator).
   - The Operator then decided DC-3 (free text, at most 64 characters), DC-12 (required `"2.0"`) and DC-21
     (`drg-fragment`). DC-23 keeps its recommendation, as relayed.
   - The dispatcher approves the rest, which are Charter's calls. None goes to the Operator. The Architect and the Operator ruled on DC-2, DC-5,
   DC-6, DC-7 and DC-14 on 2026-12-21: question dialogs in the Custodian Lab dispatcher session, relayed by the
   dispatcher, with Decision Moments in `decisions/`. The Operator's ruling of the same day retires the pack level
   (R9, design §14.1).
2. **The Architect's acceptance of ADR-0095** (spec C-009).

The outline carries out those rulings and assumes Charter's recommendations. The table at the end says what changes
when Charter's answer differs.

## Summary

Charter replaces level ordering with dependency precedence, in one breaking change:

- **The winner.** Over an acyclic closure, the holder that builds on every other holder of an id wins.
- **Contests.** Unordered holders, and separately unordered changers, are contests. Only a pack that builds on every
  contestant settles one. Between settlers, the one that builds on the others decides (a5). Unordered settlers that
  agree pass, and only disagreement refuses (DC-6).
- **Replacement.** A whole replacement is an explicit `overrides` entry that names the replaced pack and the version it
  was authored against (a1). A bare same-id redefinition is refused `pack_sibling_conflict`.
- **Presets.** The selection follows dependency order, and a dependent's copy needs an explicit preset replacement
  entry (DC-7). The floor is the union of every governing preset copy in the closure (DC-2), and nothing new is stored.
- **Level.** The pack level is retired as a concept (R9). Nothing behavioural reads it, and `PackLevel`, the level codes
  and diagnostics, level placement and the identity check's level clause go. The authored `pack_level` stays as an
  optional free-text display label (DC-20), passed through and answered on `OfferingPack.level` (DC-23). Nothing
  stored is migrated or refused.

Both contracts take a `### Breaking` minor, released with the service.

## Technical Context

**Language/Version**: Java 25, Spring Boot 4 (the service). The contracts are JSON Schema (packs) and OpenAPI 3.1
(charter).

**Primary Dependencies**: as today. Nothing new.

**Storage**: pack files are as today, with the new `overrides` forms. Activations change nothing (DC-2).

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

**Scale/Scope** (design §14.2):

- **Composition lane:**
  - about 20 main classes;
  - about 11 contract schemas;
  - about 19 scenario files plus the 7 preset scenarios;
  - 2 example-pack changes;
  - 9 planted refusal fixtures.
- **Retirement lane:**
  - 34 main files name `PackLevel` (after S1), and 13 more read a configured level;
  - 18 charter schemas, `pack-descriptor.schema.json`, about 23 examples, and the `charter-closure` tag in 18 files;
  - 191 Java test files with 1,298 constants;
  - `client-java`, `exercise.py`, and `check-packs.md`'s 5 examples.
- **Descriptor version and rename** (DC-12, DC-21), by committed scripts:
  - every `pack.yaml` gains `schema_version: "2.0"`: about 582 blocks in 91 feature files, 91 test resources, 71 Java
    tests that embed one, and 13 scripts;
  - the `drg-fragment` rename touches 57 files.
  - `pack_level` lines stay (DC-20).
- **Records:** 1 ADR, and 63 docs files plus the glossary source and 8 diagrams.

## Charter Check

| Rule (`.kittify/charter/charter.md`) | How this plan meets it |
|---|---|
| The model is canonical: no legacy reader, no deprecation window; Open Packs follows | `schema_version: "2.0"` is required, with no compatibility layer (DC-12). A pre-2.0 descriptor is refused with a remedy, and a replace over it reads only its identity (DC-24), never the old shape. `pack_level` is a free display label that nothing reads for meaning (DC-20). Open Packs follows in S4 (design §14.6). |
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
contracts/packs/schemas/pack-descriptor.schema.json      # overrides forms, pack_level removed, schema_version 2.0
contracts/packs/schemas/org-fragment.schema.json, file-kinds.yaml, conformance/classifier-cases.yaml  # DC-21
contracts/charter/schemas/PackLevel.yaml (removed) and the 17 schemas that refer to it; DiagnosticCode.yaml
contracts/packs/CHANGELOG.md, contracts/packs/README.md
contracts/charter/schemas/LayerOverride.yaml, LayerOverrideSide.yaml, CharterRefusalCode.yaml,
  PackRegistrationNotices.yaml, OfferingPack.yaml, Effective*.yaml (level descriptions), ActivationConfig.yaml (text)
contracts/charter/examples/EffectiveGraph.layer-override.yaml
contracts/charter/changes/<date>-composition-without-levels.md; contracts/charter/scenarios/**
service/kernel/.../PackDescriptor.java, PackOverride.java, RefusalCode.java
service/packs/.../domain/PackCompositionResolver.java, LayerMerge.java, LayerOverride.java, MergedClosure.java,
  InForceResolution.java, rules/EdgeIndexRules.java, PackCodes.java, RequiredFloor.java, Diagnostic.java
service/packs/.../infra/storage/PackDescriptorReader.java, PackDescriptorDso.java, YamlSerializationStrategy.java
service/packs/.../application/ClosureQueries.java, ClosureView.java, GraphProjection.java, EffectivePromptQuery.java
service/activations/.../EffectiveReadService.java, EffectiveReadMapper, domain/EffectiveSet.java, MergedSnapshot.java,
  infra/packs/ClosureViewSession.java
service/pack-validation/.../set/PackSetCheck.java, placement/LevelRules.java; service/pack-doctor/.../Problems.java
service/web-transport/.../RefusalHandler.java; WireTokenParityTest
service/packs/src/testFixtures/resources/example-packs/{org-base,project}/…; planted/… (9 fixtures; core-verdicts.json kept)
docs/adr/0095-…md; notes on ADR-0048, 0053, 0059, 0012, 0030, 0066, 0038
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
| WP01 | Packs contract and descriptor | The `overrides` forms, the preset replacement form included (DC-17); dropping the `pack_level` clause; the stale texts and the `pack_level` purpose text; the descriptor reader, DSO, writer and round trip; schema tests; the old-form fixture; the packs CHANGELOG `### Breaking` | — |
| WP02 | Composition without levels | `PackCompositionResolver`: cycles first; maximal-holder and change contests; structural entry validity (DC-16); bare redefinition; settlement with a5 as refined by DC-6 (agreement), and non-counting entries (DC-13); `STABLE_ORDER`; retiring `LEVEL_VIOLATION`. `LayerMerge`: the winner, steps, integrity per replacement and DC-5, records, `LayerOverride.Side` without level. `EdgeIndexRules` text. `RefusalCode`, `PackCodes`, `RefusalHandler`, pack-doctor `Problems`. Domain tests with permutations | WP01 |
| WP03 | Presets and the floor | The preset winner by dependency with the preset replacement entry required (DC-7; `LayerMerge`, `ClosureQueries.winningPresets`); `presetContests` on `buildsOn`; the closure-wide union floor without levels (DC-2; `RequiredFloor`, `ClosureView.floor` and the other floor sites of design §6); the notices text | WP02 |
| WP04 | Reads and the charter contract | `LayerOverrideSide`, `MergedSnapshot`, `ClosureViewSession`, `EffectiveReadMapper`, `WireTokenParityTest` and the contract example; `CharterRefusalCode`; the level descriptions; the deciding overrider order, dependency then URN (`InForceResolution.inRuledOrder`, `EffectiveReadService`, `conditionallyOverriddenBy`; DC-14); the `satisfiedBy` and `GraphProjection` order; `EffectivePromptQuery` (DC-11); `closureFingerprint`; `PackSetCheck`; dropping `PACK_LEVEL_MISSING`; the charter fragment; scenarios | WP02 (WP03 for the notices) |
| WP05 | Canonical examples and scenarios | The example packs (design §8); scenario packs restated with `depends_on` and entries, and those whose subject is now a refused contest (for example `layer-merge.feature:26-87`); the 7 same-id preset scenarios in 5 feature files (design §8: entries where related, refusals where not) and about 5 preset unit-test classes; agreeing and disagreeing settler scenarios (DC-6); the 9 planted fixtures; `golden/composition.json`; the `core-verdicts.json` parity expectation; the whole-pack round trip; the NFR-003 and SC-001 runs | WP02, WP03, WP04 |
| WP07 | Retire the level: contract and domain | `PackLevel` and its 16 per-artifact `level` members (DC-23 (a): `OfferingPack.level` stays as an optional string); `pack_level_mismatch` and `pack_level_missing`; `pack_level` as an optional free label (DC-3) with its conditional requirement gone; the label passed through (reader, DSO, writer, round trip); `ConfiguredPack`, `PackLocation` and `PackRoot` without a level; `StorageRootLocations` placement and listing; the identity check's level half; the read carriers and mappers; `LevelRules`, `OrgFragmentRules`, `PackSetCheck`'s `NO_LEVEL`; pack-doctor `Arguments`, `ConfigRoot` and `ReportWriter`; `charter-closure/v2` (DC-25); the listing sorted by configured id only, with the order-independence and sensitivity property test of design §14.8 replacing #823's built-in-first assertion;  the upgrade path of design §14.4: the pre-2.0 refusal and its remedy text; DC-24's raw read of `pack_id`, `name` and `pack_version` across every replace gate; the uniqueness fix; the impact-check rule that a fault caused only by another pack's pre-2.0 descriptor does not refuse. The tests are a replace over an unversioned, a `"1.0"` and an old-entry descriptor, and a dependency-first re-registration of a two-pack chain; `schema_version: "2.0"` required; the `drg-fragment` rename (DC-21) | WP03 and WP04 |
| WP08 | Retire the level: tests and assurance machinery | Committed, re-runnable scripts: one for the 191 Java test files (`ConfiguredPack(id, PackLevel.X)` → `ConfiguredPack(id)`, and the `PackLevel` imports); one that sets `schema_version: "2.0"` in every `pack.yaml` of the features, test resources, embedded Java descriptors and scripts; one for the `drg-fragment` rename; the 146 level-asserting test methods in 76 files, each rewritten to the guarantee it protects or retired (design §14.7); the code tables, the two `HexagonalArchitectureTest` rules, `WireTokenParityTest`, `golden/composition.json`'s 7 level entries, the contract scenarios, fixtures, planted packs, and golden and corpus files that design §14.7 names under the Operator's qualification (level refusals, level precedence and built-in-first order), each retired or restated to the guarantee it protects; #823's listing test, retired in favour of WP07's property test; the `service.yml` comments; about 23 contract examples; `client-java`; `exercise.py`; the `core-verdicts.json` parity expectation; a planted fixture proving the label changes no answer | WP07 |
| WP06 | Records | ADR-0095 (R-points labelled Decided or Relayed); the clause-level supersessions and amendments of design §9; the rules doc; resolution and logical models; `descriptors.md`; the status-code and service-contract docs; the glossary source and its regenerated `docs/glossary/`; DIV-218, DIV-219, DIV-225 and the new entry; the compose guide; the changelog; the draft Open Packs S4 issue and the Wayfinder note in `research/` | design approval; final text after WP05 |

**Lanes.**

- **Serial order** (review M2), since WP02 to WP04 rewrite classes that read the level until WP07 removes it:
  **WP01 → WP02 → WP03 and WP04 → WP07 → WP08 → WP05 → WP06.** Only WP03 and WP04 may run in parallel.
- Each work package is a separately reviewable commit.
- **Records:** WP06 can start once the ADR is accepted, covers both lanes, and closes last. It includes the level
  vocabulary in the 63 docs files and the draft Open Packs issue `open-packs#TBD-s4-retire-pack-level` (house rule, tier docs, level checks, the aggregator rename of DC-22).
- **Review:** the composition lane is reviewed in depth. The retirement lane is checked by compilation, the round trip,
  the scenarios and NFR-006's count.

### Sequencing against S1 and C

- **Tasks** may be generated once §11 is answered.
- **Implementation starts after C (#835) and S1 have merged to `main`** (C-001):
  1. `feat/keystone-s2-levels-out` is rebased onto that `main`, and the mission branch follows.
  2. S1 must have removed `ReadOnlyLevel`, its three call sites and `PackSummaryQuery.java:147`'s built-in case (design
     §10).
  3. If S1 is still open, WP01 and WP06's ADR draft may proceed. WP02 waits.
- **The ADR number** is chosen when it is written, against `main` and the open PRs.
- **The D5 relationships Mission** may join the same minor.

### If an open §11 answer differs from the recommendation

| Call and answer | Effect |
|---|---|
| DC-1 (b) or (c) | WP01 and WP02 change the entry carrier; the algorithm is the same |
| DC-4 (b) | WP01 adds `depends_on.authored_against`; 29 feature files (135 entries), the example packs and the planted fixtures change |
| DC-13 (b) | WP02 keeps refusing entries that do not count |
| DC-16 (b) | WP02 and WP04 add a refusal code |
| DC-17 (b) | WP01 uses `artifact: preset:<id>` |
| DC-18 (b) | WP02 also compares authored-against versions |
| DC-25 (b) | The closure tag stays `v1` with changed inputs |

## Not to do

- Superseded tests are not kept by reproducing the old implementation. For example, no built-in-first sort is kept
  only so that a test passes; the test is retired, and the guarantee it protected is verified directly (the Operator's
  qualification, design §14.7).
- No compatibility layer for pre-2.0 descriptors, and no reader of the old shape (DC-12).
- No new tier, label semantics or ordering by label (R9, DC-20).

## Complexity Tracking

Not needed: no charter violation.
