# Tasks: Composition without levels

**Mission**: `composition-without-levels-01MACFJ0` | **Planning branch**: `kitty/mission-composition-without-levels-01MACFJ0` | **Merge target**: `feat/keystone-s2-levels-out` (then one pull request to `main`, which the Operator merges).
**Inputs**: [spec.md](spec.md), [plan.md](plan.md), [design.md](design.md) (the source of truth), [data-model.md](data-model.md), [contracts/](contracts/), [quickstart.md](quickstart.md). S1 has landed (#843, ADR-0094); the ADR for this Mission is ADR-0095.

Eight work packages in a **serial order** (review M2): WP01 → WP02 → WP03 and WP04 (in parallel) → WP07 → WP08 → WP05 → WP06. WP02 to WP04 rewrite classes that still read the level until WP07 removes it, so no lane can skip ahead.

- **Composition lane:** WP01 (contract and descriptor), WP02 (composition), WP03 (presets and the floor), WP04 (reads and the charter contract), then WP05 (examples and scenarios).
- **Retirement lane:** WP07 (the level out of storage, registration, placement and diagnostics; the 2.0 upgrade path; #823's guarantee) and WP08 (the test tree and the assurance machinery, by a committed, re-runnable script).
- **Records:** WP06, last.

**Committed scripts.** Two committed, re-runnable scripts carry the mechanical changes, each committed before its diff: `scripts/migrate/s2_descriptor_2_0.py` (WP01: `schema_version: "2.0"`, the old settlement entry's `version`, the `drg-fragment` rename, across every `pack.yaml`) and `scripts/migrate/s2_retire_pack_level.py` (WP08: `PackLevel` out of 191 test files). Their edits to files other WPs own are recorded out-of-map edits.

**One known transient red.** From WP02 until WP05 hands off, the contract scenarios whose outcome was decided by level, by a bare same-id redefinition or by an unrelated cross-level replacement may fail, and only those; each hand-off names them. Also allowed (runner, 22 Dec): scenarios whose only change is the retired level's own text (refusal texts that said "at <level>", listings that ordered by level), named at hand-off. From WP07 until WP08, test compilation is broken by `PackLevel`'s deletion; WP07 hands off with main code compiling and WP08 restores the tests. Every other check is green at every hand-off.

## Subtask Index

| ID | Description | WP | Parallel |
|----|-------------|----|----------|
| T001 | `pack-descriptor.schema.json`: `schema_version` required const `"2.0"`; `pack_level` an optional free string (1 to 64 chars, single line) with the … | WP01 |  |
| T002 | Rename the file kind `org-fragment` to `drg-fragment`: the schema file, `file-kinds.yaml:170`, `classifier-cases.yaml:55`, and the Java that names … | WP01 |  |
| T003 | Kernel and storage: `PackDescriptor` carries `schemaVersion` (required `2.0`), `label` (`Optional<String>`, was `declaredLevel`), and `overrides` … | WP01 |  |
| T004 | The committed, re-runnable script `scripts/migrate/s2_descriptor_2_0.py`: sets `schema_version: "2.0"` in every `pack.yaml` (files and the YAML … | WP01 |  |
| T005 | Schema and storage tests: accepted canonical descriptor; refused `"1.0"`, unversioned, old entry, both `replaces` and `member`, malformed label; … | WP01 |  |
| T006 | `contracts/packs/CHANGELOG.md` `### Breaking` (contract fragments file) and `contracts/packs/README.md` (the explicit overrides, the label, the … | WP01 |  |
| T007 | Cycles first: `compose` judges C6 before any per-id rule; no per-id rule runs over a cyclic closure (design §3 precondition) | WP02 |  |
| T008 | Winner and contests by maximal holders over `buildsOn`; direct-replacement rule (a1) with `pack_sibling_conflict` for a bare redefinition; … | WP02 |  |
| T009 | Settlement: counting settlers only; non-counting entries ignored and named only when unsettled (DC-13); a5 with agreement (DC-6, DC-18: same … | WP02 |  |
| T010 | Steps follow their mission type (design §3 Steps); `LayerOverride` records as design §3 Records; `LayerOverride.Side` without level | WP02 |  |
| T011 | Retire `LEVEL_VIOLATION` (`levelViolation`, `rank`, `RefusalCode.PACK_LEVEL_VIOLATION`, `PackCodes`, `RefusalHandler`, pack-doctor `Problems`); … | WP02 |  |
| T012 | `CompositionWithoutLevelsTest`: one test per row of design §3's refusal table and per §8 behaviour change, each with its passing twin; a … | WP02 |  |
| T013 | The preset winner: the holder that builds on every other holder, gated by the preset replacement entry (DC-7, DC-17); unordered holders refused … | WP03 | [P] |
| T014 | The floor: the union of the must-have items of every governing copy in the closure (DC-2), per closure, no level; `copiesInForceAtEachLevel` goes; … | WP03 | [P] |
| T015 | `closureFingerprint` drops the level input; the tag becomes `charter-closure/v2` in code (DC-25; contract text in WP04) | WP03 | [P] |
| T016 | `PresetWithoutLevelsTest`: a dependent's copy applies with an entry and is refused without one; a parent's must-have stays required under the … | WP03 | [P] |
| T017 | Charter contract: remove `PackLevel.yaml` and its `_index` entry; remove `level` from the 16 per-artifact schemas; `OfferingPack.level` an … | WP04 | [P] |
| T018 | The deciding overrider order: dependency order, then URN (DC-14) in `InForceResolution.inRuledOrder`, `EffectiveReadService.outOfForce` and … | WP04 | [P] |
| T019 | Read carriers and mappers lose the level; `OfferingReadService` maps the authored label to `OfferingPack.level`; `ActivationImpactAdapter.differs` … | WP04 | [P] |
| T020 | Contract examples (about 23) lose `level`, except `OfferingPack` in `Offering` and `ActivationPackList`; the charter fragment `### Breaking` with … | WP04 | [P] |
| T021 | Tests for the order: a mark names the overrider of the pack built on first; unrelated overriders by URN; fragment order follows dependencies | WP04 | [P] |
| T022 | Delete `PackLevel`; `ConfiguredPack(id)`, `PackLocation(name, root)`, `PackRoot(name, locator)`; storage serves a pack by its directory and lists … | WP07 |  |
| T023 | The identity check keeps only `pack_id` (S1's DC4 level clause goes); DC-24: for a stored descriptor that fails the schema, registration and … | WP07 |  |
| T024 | The pre-2.0 refusal: `pack_unreadable` at `/schema_version` (or `/overrides/<n>`) with the remedy text of design §14.4; the impact-check rule that … | WP07 |  |
| T025 | Retire `LevelRules`, `OrgFragmentRules`, `PACK_LEVEL_MISSING`, its violation twin, `PACK_LEVEL_MISMATCH`, `ORG_FRAGMENT_MISSING`, `PackSetCheck`'s … | WP07 |  |
| T026 | `ListingDeterminismPropertyTest` (design §14.8): entries fed in every permutation give the same `all()` and `fingerprint()`; a `built-in` label … | WP07 |  |
| T027 | `UpgradeToSchemaTwoTest`: replace over an unversioned, a `"1.0"` and an old-entry stored descriptor; a two-pack chain re-registered dependencies … | WP07 |  |
| T028 | `scripts/migrate/s2_retire_pack_level.py`: rewrites `ConfiguredPack(id, PackLevel.X)` → `ConfiguredPack(id)`, `PackLocation`/`PackRoot` … | WP08 |  |
| T029 | The 146 level-asserting test methods in 76 files (design §14.7): each composition outcome rewritten to the dependency guarantee it protects … | WP08 |  |
| T030 | Tables and gates: `ReservedRefusalCodesTest`, `PackCodesCoverageTest`, `PlacementCodesCoverageTest`, the two `HexagonalArchitectureTest` rules … | WP08 |  |
| T031 | The planted and load fixtures that exist only for level semantics (design §14.7 list): retire `org-fragment-missing`, the two … | WP08 |  |
| T032 | Example packs (design §8): `org-base` replaces `built-in`'s `routing_catalog:default` explicitly; `project` stops holding `reasons-canvas-writing` … | WP05 |  |
| T033 | Contract scenarios: retire the level-refusal scenarios (`errors`, `activation-write-proposed-packs`, `composition`); rewrite the 16 candidate … | WP05 |  |
| T034 | New scenarios for every row of design §3's refusal table and §8's behaviour changes, each with its passing twin; the 7 same-id preset scenarios … | WP05 |  |
| T035 | Planted refusal fixtures under `planted/s2-*` (design §8 list of 9); SC-005's Open Packs re-check by full URN (`op_urns.py` method in research.md) … | WP05 |  |
| T036 | ADR-0095: R1 to R10 labelled Decided or Relayed, the dialog decisions, Charter's DCs as open review items (design §9); Proposed, then Accepted by … | WP06 |  |
| T037 | Supersession and amendment notes by clause (design §9): ADR-0048 d5, d7, d9, d10 and the 2026-11-18 amendment; ADR-0053 d5, d6, d8; ADR-0059 d3; … | WP06 |  |
| T038 | Rules and models: the composition rules (notation, C5, C6 first, C10 retired, C14 to C18, C21, C29, C31, C34, W17, the status table), the … | WP06 |  |
| T039 | Divergences (DIV-218, DIV-219 retired, DIV-225, the PACK_LEVEL_MISSING entry), the compose-packs guide (replace, settle, upgrade remedy), the … | WP06 |  |

## WP01: The packs contract and the descriptor: overrides forms, schema_version 2.0, the pack_level label, drg-fragment

**Prompt**: [tasks/WP01-packs-contract-and-descriptor.md](tasks/WP01-packs-contract-and-descriptor.md)

**Dependencies**: none.

**Included subtasks**:

T001 `pack-descriptor.schema.json`: `schema_version` required const `"2.0"`; `pack_level` an optional free string (1 to 64 ch… (WP01)
T002 Rename the file kind `org-fragment` to `drg-fragment`: the schema file, `file-kinds.yaml:170`, `classifier-cases.yaml:55… (WP01)
T003 Kernel and storage: `PackDescriptor` carries `schemaVersion` (required `2.0`), `label` (`Optional<String>`, was `declare… (WP01)
T004 The committed, re-runnable script `scripts/migrate/s2_descriptor_2_0.py`: sets `schema_version: "2.0"` in every `pack.ya… (WP01)
T005 Schema and storage tests: accepted canonical descriptor; refused `"1.0"`, unversioned, old entry, both `replaces` and `m… (WP01)
T006 `contracts/packs/CHANGELOG.md` `### Breaking` (contract fragments file) and `contracts/packs/README.md` (the explicit ov… (WP01)

## WP02: Composition without levels: winner, contests, replacement, settlement and a5

**Prompt**: [tasks/WP02-composition-without-levels.md](tasks/WP02-composition-without-levels.md)

**Dependencies**: Depends on WP01.

**Included subtasks**:

T007 Cycles first: `compose` judges C6 before any per-id rule; no per-id rule runs over a cyclic closure (design §3 precondit… (WP02)
T008 Winner and contests by maximal holders over `buildsOn`; direct-replacement rule (a1) with `pack_sibling_conflict` for a … (WP02)
T009 Settlement: counting settlers only; non-counting entries ignored and named only when unsettled (DC-13); a5 with agreemen… (WP02)
T010 Steps follow their mission type (design §3 Steps); `LayerOverride` records as design §3 Records; `LayerOverride.Side` wi… (WP02)
T011 Retire `LEVEL_VIOLATION` (`levelViolation`, `rank`, `RefusalCode.PACK_LEVEL_VIOLATION`, `PackCodes`, `RefusalHandler`, p… (WP02)
T012 `CompositionWithoutLevelsTest`: one test per row of design §3's refusal table and per §8 behaviour change, each with its… (WP02)

## WP03: Presets and the floor: dependency winner with a preset entry, the closure-wide union, the closure tag

**Prompt**: [tasks/WP03-presets-and-the-floor.md](tasks/WP03-presets-and-the-floor.md)

**Dependencies**: Depends on WP02.

**Included subtasks**:

T013 The preset winner: the holder that builds on every other holder, gated by the preset replacement entry (DC-7, DC-17); un… (WP03)
T014 The floor: the union of the must-have items of every governing copy in the closure (DC-2), per closure, no level; `copie… (WP03)
T015 `closureFingerprint` drops the level input; the tag becomes `charter-closure/v2` in code (DC-25; contract text in WP04) (WP03)
T016 `PresetWithoutLevelsTest`: a dependent's copy applies with an entry and is refused without one; a parent's must-have sta… (WP03)

## WP04: Reads and the charter contract: no PackLevel, the label on OfferingPack, the deciding overrider order

**Prompt**: [tasks/WP04-reads-and-charter-contract.md](tasks/WP04-reads-and-charter-contract.md)

**Dependencies**: Depends on WP02.

**Included subtasks**:

T017 Charter contract: remove `PackLevel.yaml` and its `_index` entry; remove `level` from the 16 per-artifact schemas; `Offe… (WP04)
T018 The deciding overrider order: dependency order, then URN (DC-14) in `InForceResolution.inRuledOrder`, `EffectiveReadServ… (WP04)
T019 Read carriers and mappers lose the level; `OfferingReadService` maps the authored label to `OfferingPack.level`; `Activa… (WP04)
T020 Contract examples (about 23) lose `level`, except `OfferingPack` in `Offering` and `ActivationPackList`; the charter fra… (WP04)
T021 Tests for the order: a mark names the overrider of the pack built on first; unrelated overriders by URN; fragment order … (WP04)

## WP07: Retire the level: storage, identity, placement, diagnostics, the upgrade path and the fingerprint guarantee

**Prompt**: [tasks/WP07-retire-the-level.md](tasks/WP07-retire-the-level.md)

**Dependencies**: Depends on WP03, WP04.

**Included subtasks**:

T022 Delete `PackLevel`; `ConfiguredPack(id)`, `PackLocation(name, root)`, `PackRoot(name, locator)`; storage serves a pack b… (WP07)
T023 The identity check keeps only `pack_id` (S1's DC4 level clause goes); DC-24: for a stored descriptor that fails the sche… (WP07)
T024 The pre-2.0 refusal: `pack_unreadable` at `/schema_version` (or `/overrides/<n>`) with the remedy text of design §14.4; … (WP07)
T025 Retire `LevelRules`, `OrgFragmentRules`, `PACK_LEVEL_MISSING`, its violation twin, `PACK_LEVEL_MISMATCH`, `ORG_FRAGMENT_… (WP07)
T026 `ListingDeterminismPropertyTest` (design §14.8): entries fed in every permutation give the same `all()` and `fingerprint… (WP07)
T027 `UpgradeToSchemaTwoTest`: replace over an unversioned, a `"1.0"` and an old-entry stored descriptor; a two-pack chain re… (WP07)

## WP08: Retire the level in tests and assurance machinery (a committed, re-runnable script)

**Prompt**: [tasks/WP08-retire-the-level-in-tests-and-assurance.md](tasks/WP08-retire-the-level-in-tests-and-assurance.md)

**Dependencies**: Depends on WP07.

**Included subtasks**:

T028 `scripts/migrate/s2_retire_pack_level.py`: rewrites `ConfiguredPack(id, PackLevel.X)` → `ConfiguredPack(id)`, `PackLocat… (WP08)
T029 The 146 level-asserting test methods in 76 files (design §14.7): each composition outcome rewritten to the dependency gu… (WP08)
T030 Tables and gates: `ReservedRefusalCodesTest`, `PackCodesCoverageTest`, `PlacementCodesCoverageTest`, the two `HexagonalA… (WP08)
T031 The planted and load fixtures that exist only for level semantics (design §14.7 list): retire `org-fragment-missing`, th… (WP08)

## WP05: Canonical examples and contract scenarios

**Prompt**: [tasks/WP05-canonical-examples-and-scenarios.md](tasks/WP05-canonical-examples-and-scenarios.md)

**Dependencies**: Depends on WP08.

**Included subtasks**:

T032 Example packs (design §8): `org-base` replaces `built-in`'s `routing_catalog:default` explicitly; `project` stops holdin… (WP05)
T033 Contract scenarios: retire the level-refusal scenarios (`errors`, `activation-write-proposed-packs`, `composition`); rew… (WP05)
T034 New scenarios for every row of design §3's refusal table and §8's behaviour changes, each with its passing twin; the 7 s… (WP05)
T035 Planted refusal fixtures under `planted/s2-*` (design §8 list of 9); SC-005's Open Packs re-check by full URN (`op_urns.… (WP05)

## WP06: Records and docs: ADR-0095, supersessions, rules, glossary, changelog, S4 and Core drafts

**Prompt**: [tasks/WP06-records-and-docs.md](tasks/WP06-records-and-docs.md)

**Dependencies**: Depends on WP05.

**Included subtasks**:

T036 ADR-0095: R1 to R10 labelled Decided or Relayed, the dialog decisions, Charter's DCs as open review items (design §9); P… (WP06)
T037 Supersession and amendment notes by clause (design §9): ADR-0048 d5, d7, d9, d10 and the 2026-11-18 amendment; ADR-0053 … (WP06)
T038 Rules and models: the composition rules (notation, C5, C6 first, C10 retired, C14 to C18, C21, C29, C31, C34, W17, the s… (WP06)
T039 Divergences (DIV-218, DIV-219 retired, DIV-225, the PACK_LEVEL_MISSING entry), the compose-packs guide (replace, settle,… (WP06)

## MVP and landing

There is no partial MVP: A, B, a1 and a5 land with the level retirement as one breaking change (C-002, DC-19), in one pull request and one release. Open Packs' S4 release follows Charter's tag (design §14.6).
