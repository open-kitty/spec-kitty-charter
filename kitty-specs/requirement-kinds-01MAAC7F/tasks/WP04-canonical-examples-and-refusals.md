---
work_package_id: WP04
title: Canonical examples, refusal fixtures and the snapshots they move
dependencies:
- WP02
requirement_refs:
- FR-003
- FR-004
- FR-005
- FR-006
- FR-010
- NFR-002
- NFR-004
- SC-002
planning_base_branch: feat/requirement-kinds
merge_target_branch: feat/requirement-kinds
branch_strategy: Planning artifacts for this mission were generated on feat/requirement-kinds. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/requirement-kinds unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-requirement-kinds-01MAAC7F
base_commit: 13082c15f197b5e1661a721d5515c421dfff5059
created_at: '2026-12-20T20:43:03.122971+00:00'
subtasks:
- T016
- T017
- T018
- T019
- T020
phase: Phase 3 - Examples
agent: claude
history:
- at: '2026-12-20T19:38:28Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: reviewer-renata
authoritative_surface: service/packs/src/testFixtures/resources/
create_intent:
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/RequirementKindPlantsTest.java
- service/packs/src/test/resources/roundtrip-fixtures/mission-type/glossaries/spec-kitty-core.glossary.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/expected.json
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/pack.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/drg/fragment.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/mission_type.graph.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/missions/rx/rx.mission-type.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/glossaries/core.glossary.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/expected.json
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/pack.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/drg/fragment.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/mission_type.graph.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/missions/rx/rx.mission-type.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/glossaries/core.glossary.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/expected.json
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/files/pack.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/files/drg/fragment.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/files/mission_type.graph.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/files/missions/rx/rx.mission-type.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/expected.json
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/pack.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/drg/fragment.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/mission_type.graph.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/missions/rx/rx.mission-type.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/glossaries/core.glossary.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unqualified-across-packs/expected.json
execution_mode: code_change
model: ''
owned_files:
- service/packs/src/testFixtures/resources/example-packs/built-in/missions/software-dev/software-dev.mission-type.yaml
- service/packs/src/testFixtures/resources/example-packs/built-in/glossaries/spec-kitty-core.glossary.yaml
- service/packs/src/testFixtures/resources/example-packs/built-in/pack-manifest.yaml
- service/packs/src/test/resources/roundtrip-fixtures/mission-type/**
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/expected.json
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/pack.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/drg/fragment.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/mission_type.graph.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/missions/rx/rx.mission-type.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-duplicate-prefix/files/glossaries/core.glossary.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/expected.json
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/pack.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/drg/fragment.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/mission_type.graph.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/missions/rx/rx.mission-type.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-prefix-lower-case/files/glossaries/core.glossary.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/expected.json
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/files/pack.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/files/drg/fragment.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/files/mission_type.graph.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-empty-list/files/missions/rx/rx.mission-type.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/expected.json
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/pack.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/drg/fragment.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/mission_type.graph.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/missions/rx/rx.mission-type.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unresolved/files/glossaries/core.glossary.yaml
- service/packs/src/testFixtures/resources/planted/requirement-kinds-term-unqualified-across-packs/expected.json
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/RequirementKindPlantsTest.java
- service/packs/src/test/resources/golden/surfaces.json
- service/packs/src/test/resources/golden/composition.json
- service/pack-validation/src/test/resources/golden/validate.json
- service/packs/src/test/resources/facts/example-packs.json
role: reviewer
tags: []
task_type: implement
---

# Work Package Prompt: WP04 - Canonical examples, refusal fixtures and the snapshots they move

## ⚡ Do This First: Load Agent Profile

Use the `/spk-charter-profile-load` skill to load the agent profile specified in the frontmatter, and behave
according to its guidance before parsing the rest of this prompt.

- **Profile**: `java-jenny`
- **Role**: `implementer`
- **Agent/tool**: `claude`

If no profile is specified, run `spec-kitty agent profile list` and select the best match for this work package's
`task_type` and `authoritative_surface`.

---

## Objective

Make Charter's example packs and fixtures show the model as it is: the example `built-in` pack's software-dev
mission type declares FR, NFR, C and SC; its glossary holds a term for each kind and a generic `requirement-id`; the
round-trip research fixture declares DR, AR and QR. Plant four refusals (a duplicate prefix, a lower-case prefix
`fr`, an empty list, an unqualified cross-pack term), each refused with its code and, where the refusal kind carries
one, the pointer of the offending member; and one plant whose bare term resolves nowhere, which registers and is
accepted, not refused (no holder) (ADR-0053 d7; spec User Story 2 scenario 5; design section 3 rule 2). Regenerate, and read, every snapshot those changes move.

## Context

- Spec: FR-010 (canonical examples), FR-003, FR-004, FR-005, FR-006 (the refusals), NFR-002 (0 round-trip
  differences), NFR-004 (100% of plants refused with a code and the member's JSON path), SC-002.
- Plan IC-05; design section 5 ("Example packs and fixtures, in the canonical shape only"); design section 3 for the
  two declarations.
- WP01 (schema) and WP02 (domain, YAML form, `uniqueItems` rule, reference judgement) are done. A **bare term that no held context
  resolves** is accepted, not refused, with no holder (resolved 2026-12-20; WP02 T010 step 3, spec User Story 2 scenario 5).
- This WP turns `ExamplePackCoverageTest.everySchemaPropertyHasAnExample` green again (it has named the
  `requirement_kinds` pointers since WP01).
- The snapshot files that move with example packs and plants, and how each is regenerated:
  - `example-packs/built-in/pack-manifest.yaml`: `CHARTER_RESTAMP_EXAMPLE_MANIFESTS=true ./gradlew :packs:test
    --tests '*ManifestStampHelper*' --rerun` (see `ManifestStampHelper`'s javadoc); a stale manifest is refused
    `manifest_stale`.
  - `packs/src/test/resources/golden/surfaces.json` and `composition.json`: `./gradlew :packs:test --tests
    '*SurfaceGoldenTest' --tests '*CompositionGoldenTest' -Dgolden.update=true` (javadoc of both tests).
  - `pack-validation/src/test/resources/golden/validate.json`: `./gradlew :pack-validation:test --tests
    '*ValidateGoldenTest' -Dgolden.update=true`.
  - `packs/src/test/resources/facts/example-packs.json`: a hand-kept snapshot read by `CompositionFactsBuilderTest`
    and `ReadoutFactsTest` (no update switch): edit the `built-in` entry to what the failing test reports, and check
    each added reference is one of the four kind terms.
- `planted/core-verdicts.json` (core's own verdicts, `scripts/packs/core_verdicts.py`) is not gating and is not
  refreshed here; say so in the hand-off.

## Branch Strategy

- Planning/base branch and final merge target: `feat/requirement-kinds`. Never push to `main`; the Operator merges.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not choose a base branch by hand. Start
  with: `spec-kitty agent action implement WP04 --agent claude --mission requirement-kinds-01MAAC7F`
- Depends on WP02. WP03 runs beside this WP on disjoint files.

## Rules that bind this WP

- **Canonical shape only** (charter; spec C-005): the example packs, the research fixture and every control carry only
  the canonical shape. The five plants are the only non-canonical shapes, as error-handling tests. Never exclude a
  field from a round-trip or parity check to make a test pass, and never hand-edit a golden to hide a difference: read
  each regenerated diff and explain it in the hand-off.
- **Tests**: the touched modules' tests and the affected contract scenarios, never the heavy suites in-mission (no
  `verifyAll`, no `:pack-validation:wholePackRoundTrip`, no Open Packs round trip, no mutation run).
- **Commits**: every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.

## Subtasks

### Subtask T016: The example pack: software-dev and its glossary

**Purpose**: the canonical software-dev declaration, resolved in its own pack.

**Steps**:
1. `example-packs/built-in/missions/software-dev/software-dev.mission-type.yaml`: add, right after
   `requires_substantive_spec` (schema order; add the key in that position even if the file has no
   `requires_substantive_spec` line, i.e. before `path_conventions`):
   ```yaml
   requirement_kinds:
   - prefix: FR
     term: term:spec-kitty-core/functional-requirement
     coverage: gated
   - prefix: NFR
     term: term:spec-kitty-core/non-functional-requirement
     coverage: untracked
   - prefix: C
     term: term:spec-kitty-core/constraint
     coverage: untracked
   - prefix: SC
     term: term:spec-kitty-core/success-criterion
     coverage: reported
   ```
   Write it in the block style the writer produces, so the file round-trips byte for byte.
2. `example-packs/built-in/glossaries/spec-kitty-core.glossary.yaml`: add terms `functional-requirement`,
   `non-functional-requirement` and `constraint` (each `id`, `name`, `definition`, `status: active`; definitions in
   the glossary's voice: what the kind is, not how Core checks it). `success-criterion` exists; its definition names
   Core's finalize behaviour and the SC kind: leave it unless it contradicts `coverage: reported`.
3. Make `requirement-id` generic (design section 5): its definition names no kinds. Suggested text: "A stable
   identifier for one requirement a Mission's specification declares: an optional mission-slug qualifier, a prefix
   the Mission's mission type declares in its requirement kinds, a hyphen, a digit string whose width is significant,
   and an optional single lowercase letter suffix. The format is the packs contract's ("Requirement IDs"). Not to be
   confused with an implementation-concern ID or a work package ID."
4. Restamp the built-in manifest (command above) and check the diff touches exactly the two changed files' hashes.

**Files**: the mission type (12 lines), the glossary (about 20 lines), `pack-manifest.yaml` (2 hashes).

**Validation**: `./gradlew :packs:test --tests '*ExamplePack*' --tests '*ManifestStampHelper*'` green;
`ExamplePackCoverageTest` green.

### Subtask T017: The round-trip research fixture

**Purpose**: the canonical research declaration (DR, AR, QR, all gated; no SC, FR, NFR or C: design section 3 and
section 11 decision 3).

**Steps**:
1. `roundtrip-fixtures/mission-type/missions/research/research.mission-type.yaml`: add after
   `requires_substantive_spec: true`:
   ```yaml
   requirement_kinds:
   - prefix: DR
     term: term:spec-kitty-core/data-collection-requirement
     coverage: gated
   - prefix: AR
     term: term:spec-kitty-core/analysis-requirement
     coverage: gated
   - prefix: QR
     term: term:spec-kitty-core/quality-requirement
     coverage: gated
   ```
2. The fixture pack holds no glossary. Add `roundtrip-fixtures/mission-type/glossaries/spec-kitty-core.glossary.yaml`
   holding the three terms (and a `glossary.graph.yaml` only if the pack's other kinds show the convention requires
   one; the example `built-in` pack has one), so the fixture is a valid pack under composition too.
3. Run every test that reads this fixture (`grep -rln "\"mission-type\"" service/packs/src/test/java`, for example
   `MissionTypeBindingTest`, `KindBindingsTest`, `PackRootSpellingTest`, `ArtifactReadServiceTest`,
   `StepDocumentRulesTest`, `PackFileKindTest`, `VocabularyEqualityTest`). If one pins the fixture's file or artifact
   count, the new glossary moves it: update that assertion as a small out-of-map edit with a one-line rationale in the
   commit message (it is a different WP's file only by accident of naming; no other WP of this mission touches it).

**Files**: the research type (10 lines), a new glossary (about 25 lines).

**Validation**: `./gradlew :packs:test --tests '*MissionType*' --tests '*KindBindings*' --tests '*PackRootSpelling*'
--tests '*ArtifactReadService*'` green; the type writes back byte for byte.

### Subtask T018: Five plants: four refusals and one accepted bare term

**Purpose**: one fault per plant, error-handling fixtures (the only non-canonical shapes).

**Steps**:
1. Model each plant on `planted/duplicate-step-id`, file for file (the frontmatter's `owned_files` and
   `create_intent` list exactly these): `files/pack.yaml` (the plants' org descriptor, `name: qa`),
   `files/drg/fragment.yaml` (`nodes: []`, `edges: []`), `files/mission_type.graph.yaml` with a `requires` edge from
   `mission_type:rx` to each step (or the type is also refused `mission_step_unlinked`),
   `files/missions/rx/rx.mission-type.yaml`, and `expected.json` with `covers` (this mission's FR ids),
   `configuredLevel`, `findings` and `load`. The duplicate-prefix, lower-case and unresolved-term plants also hold
   `files/glossaries/core.glossary.yaml` (context `core`, terms cited as `term:core/<term>`), so each plant has exactly
   one fault; the empty-list plant cites no term and holds no glossary. If a plant needs a file not listed, add it as a
   recorded out-of-map edit.
2. The plants (directory names fixed by this WP's ownership):
   - `requirement-kinds-duplicate-prefix`: kinds FR, SC, FR (terms resolve). Expect `artifact_schema_error` (or the
     code the `uniqueItems` rule surfaces under: read `glossary-term-id-duplicate/expected.json`) at
     `["requirement_kinds", "2", "prefix"]`, and the load refused with pointer `/requirement_kinds/2/prefix`, keyword
     `uniqueItems` (FR-004).
   - `requirement-kinds-prefix-lower-case`: one kind with prefix `fr`. Expect `artifact_schema_error` at
     `["requirement_kinds", "0", "prefix"]` (FR-005).
   - `requirement-kinds-empty-list`: `requirement_kinds: []`. Expect `artifact_schema_error` at
     `["requirement_kinds"]` (FR-003).
   - `requirement-kinds-term-unresolved`: one kind whose **bare** term (`term:core/no-such-term`) the plant's own glossary
     context `core` does not hold. It is **not** a refusal: validate mode and the load accept it and the term has
     no holder; nothing reports it, because the term mints no edge (as for an agent profile's references). Write
     `expected.json` from what validate mode and the load actually answer (no finding; `load` accepted). If the
     planted-fixture harness cannot express an accepted plant, keep the plant's files and `expected.json` and prove the outcome in `RequirementKindPlantsTest`
     instead, naming the method in `proven_by`; record which you did in the hand-off. Never invent an outcome the code
     does not produce.
   - `requirement-kinds-term-unqualified-across-packs`: needs two packs, which a plant's single `files/` tree cannot
     hold. Make it a plant with only `expected.json` (`covers`, `proven_by`), as `planted/c1-identity` does, naming the
     `RequirementKindPlantsTest` method that proves it (T019).
3. Fill `findings` and `load` from what validate mode and the load actually answer (run the plant once and read the
   output; then write `expected.json`), checking each answer is the intended single fault.

**Files**: five plant directories (about 10 files in all); four are refusals, one is the accepted bare term.

**Validation**: `HeldSetAgreementTest`, `TreeCensusTest`, `PlantedFixtures`-based rule tests (`MissionTypeRulesTest`
and siblings) and `PlantedParityTest` (`:pack-doctor`) pick the plants up; all green after T020's goldens.

### Subtask T019: `RequirementKindPlantsTest`

**Purpose**: each plant refused by validate mode, the store's load and the registration's staged load, beside a clean
control (NFR-004, SC-002).

**Steps**:
1. Create `service/packs/src/test/java/.../packs/infra/storage/RequirementKindPlantsTest.java` modelled on
   `MissionTypePlantsTest` (its `planted(host, name)`, `validate(...)`, `WholePackStore.load`, `StagedReads.contents`
   and `assertClean` helpers; copy what you need, do not edit that class).
2. For the duplicate-prefix, lower-case and empty-list plants: validate mode gives exactly the expected finding (code,
   file `missions/rx/rx.mission-type.yaml`, place); the load refuses with the expected pointer; the registration's
   staged load refuses `VALIDATION_FAILED` with one violation at that pointer. Then the control: the same pack with
   the fault repaired (a third distinct prefix, `FR`, the field omitted) validates, loads and registers clean.
   For the unresolved bare term: the pack validates, loads and registers (`CREATED`), and the term has no holder;
   its control (the term added to the glossary) registers with the term held.
3. The cross-pack plant: register a `base` pack holding the term and a `derived` pack whose mission type cites it
   bare, with `depends_on` on `base` (the `TermReferencesTest` rig); expect `PACK_REFERENCE_UNQUALIFIED` naming the
   term; the control `base::term:...` registers. The method's name is the one the plant's `proven_by` cites.
4. Record, for NFR-004, the pointer each refusal carries. If a reference refusal carries no member path, say so in
   the hand-off (it is a recorded gap for the Operator, not something to fake).

**Files**: `RequirementKindPlantsTest.java` (new, about 220 lines).

**Validation**: `./gradlew :packs:test --tests '*RequirementKindPlantsTest*'` green.

### Subtask T020: Regenerate and read the snapshots

**Purpose**: the goldens and facts reflect the new examples and plants, and nothing else.

**Steps**:
1. Run the three golden updates and the facts edit listed in Context, after T016 to T018.
2. Read every diff. Expected: new `planted/requirement-kinds-*` subjects (and `+pack.yaml` variants where a plant has
   no `pack.yaml`); for `example-packs/built-in`, the four kind terms among the references and the moved manifest or
   digest values; nothing else. Any other change is a finding: stop and explain it.
3. Re-run without the update switch: the golden tests compare clean.

**Files**: `golden/surfaces.json`, `golden/composition.json`, `golden/validate.json`, `facts/example-packs.json`.

**Validation**: `./gradlew :packs:test :pack-validation:test :pack-doctor:test` green, including
`ExamplePackCoverageTest`, `SurfaceGoldenTest`, `CompositionGoldenTest`, `ValidateGoldenTest`,
`CompositionFactsBuilderTest`, `ReadoutFactsTest`, `HeldSetAgreementTest`, `PlantedParityTest`.

## Definition of Done

- The example software-dev type declares FR, NFR, C, SC; the research fixture DR, AR, QR; both round-trip with 0
  differences; the example glossary holds the kind terms and a generic `requirement-id`; the manifest is restamped.
- Five plants exist under `planted/requirement-kinds-*`: four are refused with their code (and pointer where the
  refusal kind carries one), beside a clean control; the unresolved bare term registers, accepted with no holder.
- Goldens and facts are regenerated, their diffs explained in the hand-off.
- `./gradlew :packs:test :pack-validation:test :pack-doctor:test` green, with `ExamplePackCoverageTest` green again.
- Each subtask recorded with `spec-kitty agent tasks mark-status T0xx --status done`.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>`.

## Risks

- Example-pack digests move: restamp, then check `:deployable` tests that read example digests still pass (run
  `./gradlew :deployable:test --tests '*ExamplePack*'` if any exist).
- A plant with an accidental second fault (an unlinked step, an unresolved term) makes its expectation wrong: start
  from a sibling plant that is clean apart from its one fault.
- A golden diff that changes subjects outside this mission's plants or `example-packs/built-in`.

## Reviewer Guidance

- Check each plant has exactly one fault and a control that differs only in it.
- Read the golden and facts diffs; they should only add the new subjects and the four references.
- Check the unresolved-term plant matches the recorded ruling.
