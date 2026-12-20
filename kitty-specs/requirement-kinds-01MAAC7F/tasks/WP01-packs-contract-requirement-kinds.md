---
work_package_id: WP01
title: 'The packs contract: requirement_kinds and the one ID format'
dependencies: []
requirement_refs:
- FR-001
- FR-002
- FR-003
- FR-005
- FR-009
- NFR-001
- SC-003
planning_base_branch: feat/requirement-kinds
merge_target_branch: feat/requirement-kinds
branch_strategy: Planning artifacts for this mission were generated on feat/requirement-kinds. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/requirement-kinds unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-requirement-kinds-01MAAC7F
base_commit: 5c78b39bfbb069b90605623422b181d50568675f
created_at: '2026-12-20T19:58:14.976328+00:00'
subtasks:
- T001
- T002
- T003
- T004
phase: Phase 1 - Contract
agent: claude
history:
- at: '2026-12-20T19:38:28Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: reviewer-renata
authoritative_surface: contracts/packs/
execution_mode: code_change
model: ''
owned_files:
- contracts/packs/schemas/mission-type.schema.json
- contracts/packs/README.md
- contracts/packs/CHANGELOG.md
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/MissionTypeSchemaTest.java
- service/packs/src/test/resources/schema-fixtures/mission-type/accepted.mission-type.yaml
role: reviewer
tags: []
task_type: implement
---

# Work Package Prompt: WP01 - The packs contract: requirement_kinds and the one ID format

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

Add the optional top-level `requirement_kinds` field and its closed item shape `$defs/RequirementKind` to the packs
contract's mission-type schema, exactly as design section 3 drafts them; state the requirement-ID format once, in a
new "Requirement IDs" section of `contracts/packs/README.md`; and record the addition in the packs CHANGELOG.

## Context

- Spec: FR-001 (declare kinds: prefix, term, coverage), FR-002 (absent means none: the schema states it), FR-003
  (an empty list is refused: `minItems: 1`), FR-005 (prefix `^[A-Z]{1,8}$`), FR-009 (one ID format, stated once),
  NFR-001 (the field is optional: no existing valid mission-type file becomes invalid), SC-003 (the format is stated
  in exactly one place of the published contracts).
- Plan IC-01. Design section 3 is the source of truth; `contracts/requirement-kinds-contract-fragments.md` in the
  mission directory holds the same fragments for copying. ADR-0092 decisions 1 to 4 are Accepted.
- The service reads the packs schemas from the classpath (`/packs/schemas/<kind>.schema.json`, copied from
  `contracts/packs/schemas/` by `service/packs/build.gradle.kts`), so this change is live for `:packs` tests at once.
- Nothing in the service reads the field yet: WP02 adds the reader and writer. Do not add the field to any example
  pack here (the reader would drop it and the round trip would fail); WP04 adds the examples.
- **Known transient red**: `ExamplePackCoverageTest.everySchemaPropertyHasAnExample` requires every schema property
  to be set by some example. After this WP it reports exactly the `requirement_kinds` pointers and nothing else. That
  is expected until WP04 and must be the only red. Do not silence it, exclude it or add an example to make it pass.

## Branch Strategy

- Planning/base branch and final merge target: `feat/requirement-kinds`. The tasks were generated on the mission
  branch `kitty/mission-requirement-kinds-01MAAC7F`. Never push to `main`; the Operator merges.
- Execution worktrees are allocated per computed lane from `lanes.json` (written by `finalize-tasks`); do not choose a
  base branch by hand. Start with:
  `spec-kitty agent action implement WP01 --agent claude --mission requirement-kinds-01MAAC7F`

## Rules that bind this WP

- **Canonical shape only** (charter, "The charter's model is canonical"; spec C-005): tests and examples carry only
  the canonical shape, except tests of error handling (the refusal rows of T002). No default, no reader of an older
  shape, no field excluded from a parity or round-trip check.
- **Tests**: run the touched modules' tests and the affected contract checks, never the heavy suites in-mission (no
  `verifyAll`, no whole-pack or Open Packs round trip, no mutation run).
- **Commits**: every commit ends with the trailer `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model
  name. No commit message names a model.

## Subtasks

### Subtask T001: The schema field and `$defs/RequirementKind`

**Purpose**: make the field part of the closed mission-type shape.

**Steps**:
1. In `contracts/packs/schemas/mission-type.schema.json`, under `properties`, insert `requirement_kinds` **immediately
   after `requires_substantive_spec`** (before `path_conventions`). The property order is the writer's key order in
   WP02 (`MissionTypeYaml` writes keys in schema order), so this position is fixed: WP02 writes the key there.
2. Copy the property exactly from design section 3: `title`, `description` (the sentence beginning "The kinds of
   requirement ID a Mission of this type declares ..."), `type: array`, `minItems: 1`,
   `items: {"$ref": "#/$defs/RequirementKind"}`. Do not add `uniqueItems`: uniqueness is by prefix, a domain rule
   (WP02), and `uniqueItems` on whole objects would neither name the prefix nor catch two kinds with one prefix.
3. Under `$defs`, add `RequirementKind` exactly as design section 3: `additionalProperties: false`, `required:
   [prefix, term, coverage]`; `prefix` with `pattern: ^[A-Z]{1,8}$`; `term` with the pattern copied byte for byte
   from `glossary.schema.json`'s `see_also` items (its line 88); `coverage` with `enum: [gated, reported,
   untracked]` and the description text from the design. Place it after the existing `$defs` entries.
4. Do not add `requirement_kinds` to the top-level `required` list (it is optional: NFR-001).
5. Keep the file's formatting (indentation, key style) consistent with the rest of the schema.

**Files**: `contracts/packs/schemas/mission-type.schema.json` (about 35 lines added).

**Validation**:
- `./gradlew :packs:test --tests '*PackSchemasTest*'` (metaschema, `$id`, local refs) is green.
- `./gradlew :packs:test --tests '*VocabularyEqualityTest*'` is green (it pins kind vocabularies and the substep
  delegation enum, not the field list; confirm nothing there moved).

### Subtask T002: `MissionTypeSchemaTest`: canonical fixture, refusals and pattern parity

**Purpose**: prove the schema accepts the canonical shape and refuses each malformed one with the keyword and pointer
a pack author will see.

**Steps**:
1. `service/packs/src/test/resources/schema-fixtures/mission-type/accepted.mission-type.yaml` is a research mission
   type. Add the canonical research declaration right after `requires_substantive_spec: true` (schema order):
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
   This is a schema fixture only; nothing resolves its terms. Check that every test reading this fixture
   (`accepted()` in `MissionTypeSchemaTest`, and any other user: `grep -rn "schema-fixtures/mission-type"`) still
   passes.
2. Add rows to the existing refusal table (`@ParameterizedTest` with `@CsvSource`, the `'before' >> 'after' |
   expected facts` form) that each mutate the accepted fixture once and expect exactly one schema fact:
   - a lower-case prefix `fr` (`pattern /requirement_kinds/0/prefix`);
   - an over-long prefix `ABCDEFGHI` (`pattern ...`);
   - an empty list `requirement_kinds: []` (`minItems /requirement_kinds`);
   - an unknown member on a kind, for example `note: x` (`additionalProperties /requirement_kinds/0 ...`);
   - a kind without `coverage` (`required /requirement_kinds/0 ...`);
   - a coverage outside the enum, for example `blocking` (`enum /requirement_kinds/0/coverage`);
   - a term that is not a term reference, for example `functional-requirement` (`pattern .../term`).
   Write each expected fact in the exact format the table already uses; run the test to read the formatter's output
   rather than guessing it.
3. Add one acceptance case: the same fixture without `requirement_kinds` is accepted (absent is valid, NFR-001), and
   one with a pack-qualified term `foundation::term:spec-kitty-core/success-criterion` is accepted.
4. Add a parity test: the `RequirementKind` `term` pattern
   (`/$defs/RequirementKind/properties/term/pattern`) equals, as text, the `see_also` item pattern of
   `glossary.schema.json`. Read both through the same classpath resource path the class already uses. Name the test
   after the rule ("the requirement-kind term pattern is the glossary see_also pattern").
5. Two repeated prefixes are **not** a schema refusal (WP02 adds that rule); do not assert one here.

**Files**: `MissionTypeSchemaTest.java` (about 40 lines added), `accepted.mission-type.yaml` (9 lines added).

**Validation**: `./gradlew :packs:test --tests '*MissionTypeSchemaTest*'` green, with each new row failing if its
mutation is reverted (spot-check one by temporarily removing the `minItems`).

### Subtask T003: README: the "Requirement IDs" section

**Purpose**: state the ID format once in the published contract (FR-009, SC-003). Today it is stated nowhere.

**Steps**:
1. In `contracts/packs/README.md`, add a section `## Requirement IDs` with the text of design section 3's README
   block, verbatim (from "A requirement ID names one requirement ..." to "... how a client recognises IDs in a
   document is the client's."). Place it after the schema overview and before `## Validate a file` (or wherever the
   README describes artifact content rather than procedures).
2. Where the README describes the mission-type schema (the line that lists "`mission-type` with its two step schemas
   (ADR-0044)"), add a short clause that a mission type may declare `requirement_kinds` (ADR-0092), linking the new
   section. Do not restate the format there.
3. Grep the contracts for any other statement of the ID format (`grep -rn "FR-001\|<PREFIX>-" contracts/`) and make
   sure the README section is the only normative one (SC-003).

**Files**: `contracts/packs/README.md` (about 15 lines added).

**Validation**: the section renders as Markdown; the docs link check (if run for `contracts/`) passes.

### Subtask T004: CHANGELOG `### Added`

**Purpose**: record the additive contract change (ADR-0022; design section 4, "Changelog classification").

**Steps**:
1. In `contracts/packs/CHANGELOG.md`, under `## 0.1.0-SNAPSHOT`, add an `### Added` subsection after `### Breaking`
   (or add to it if one exists) with one entry: `mission-type.schema.json`: an optional `requirement_kinds` list, each
   kind `{prefix, term, coverage}` (`coverage`: `gated`, `reported` or `untracked`); absent means the type has no
   requirement kinds, an empty list is refused; the ID format is stated once in the README, "Requirement IDs"
   (ADR-0092). The field is optional, so every existing file stays valid.
2. Do not touch the existing `### Breaking` entry (#807's skill change, released with rc.4 as well).

**Files**: `contracts/packs/CHANGELOG.md` (about 6 lines).

**Validation**: `./gradlew :contracts:checkPacksChangelog` passes (it needs the full Git history and tags; if the
clone is shallow, say so in the hand-off rather than skip silently).

## Definition of Done

- The schema holds `requirement_kinds` right after `requires_substantive_spec` and `$defs/RequirementKind`, both
  exactly as design section 3; the field is not required.
- `MissionTypeSchemaTest` covers the canonical declaration, absence, a qualified term, and the seven schema refusals,
  plus the term-pattern parity with `see_also`.
- The README has one "Requirement IDs" section, the only statement of the format in the contracts.
- The CHANGELOG `0.1.0-SNAPSHOT` has the `### Added` line.
- `./gradlew :packs:test` is green except `ExamplePackCoverageTest.everySchemaPropertyHasAnExample`, which names
  exactly the `requirement_kinds` pointers (record its output in the hand-off).
- Each subtask's completion is recorded with `spec-kitty agent tasks mark-status T00x --status done` (event-sourced;
  there is no checkbox to tick).
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>`.

## Risks

- A test elsewhere pins the mission-type schema's property list or property count: find it with
  `grep -rn "on_demand_steps\|requires_substantive_spec" service/*/src/test` and update it to the canonical list.
- The `see_also` pattern contains escapes; copy it from the JSON file, not from Markdown, to avoid a lost backslash.

## Reviewer Guidance

- Diff the schema fragment against design section 3 character by character (description texts included).
- Check the property position (after `requires_substantive_spec`) and that `required` is unchanged.
- Check that the only red test is the coverage test, with only the `requirement_kinds` pointers.
