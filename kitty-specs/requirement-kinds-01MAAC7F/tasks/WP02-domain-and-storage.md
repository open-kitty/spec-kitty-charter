---
work_package_id: WP02
title: 'Domain and storage: the declaration held, guarded and round-tripped'
dependencies:
- WP01
requirement_refs:
- FR-001
- FR-002
- FR-004
- FR-006
- FR-007
- NFR-002
planning_base_branch: feat/requirement-kinds
merge_target_branch: feat/requirement-kinds
branch_strategy: Planning artifacts for this mission were generated on feat/requirement-kinds. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/requirement-kinds unless the human explicitly redirects the landing branch.
subtasks:
- T005
- T006
- T007
- T008
- T009
- T010
phase: Phase 2 - Domain
history:
- at: '2026-12-20T19:38:28Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
role: implementer
agent: claude
model: ''
authoritative_surface: service/missions/src/main/java/ai/speckitty/charter/missions/domain/
execution_mode: code_change
owned_files:
- service/missions/src/main/java/ai/speckitty/charter/missions/domain/RequirementKind.java
- service/missions/src/main/java/ai/speckitty/charter/missions/domain/MissionType.java
- service/missions/src/test/java/ai/speckitty/charter/missions/domain/RequirementKindTest.java
- service/missions/src/test/java/ai/speckitty/charter/missions/domain/MissionTypeTest.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/MissionTypeYaml.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/MissionTypeDso.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/MissionTypeBinding.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/RequirementKindsStorageTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/RequirementKindTermReferencesTest.java
create_intent:
- service/missions/src/main/java/ai/speckitty/charter/missions/domain/RequirementKind.java
- service/missions/src/test/java/ai/speckitty/charter/missions/domain/RequirementKindTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/RequirementKindsStorageTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/RequirementKindTermReferencesTest.java
tags: []
task_type: implement
---

# Work Package Prompt: WP02 - Domain and storage: the declaration held, guarded and round-tripped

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

Hold a mission type's requirement kinds in the canonical model: a new value object `RequirementKind(prefix, term,
coverage)`, `MissionType.requirementKinds()` (authored order, empty when absent) with a unique-prefix guard, and each
kind's `term` returned by `writtenReferences()` so the compose's existing reference check judges it, with **no**
derived `vocabulary` relation. Read and write `requirement_kinds` in the YAML form faithfully: absent round-trips as
absent, order is kept, and a repeated prefix is reported as `uniqueItems` at `/requirement_kinds/<n>/prefix`.

## Context

- Spec: FR-001, FR-002 (absent means none), FR-004 (unique prefixes, refused naming where), FR-006 (terms resolved as
  references), FR-007 (faithful round trip, nothing excluded); NFR-002.
- Plan IC-02 and IC-03; design section 5 ("Domain", "Reader, writer and binding", "Term validation", "ADR-0064
  decision 11 table"); data-model.md; ADR-0092 decisions 2, 3, 5 and 6.
- WP01 put `requirement_kinds` in the schema **right after `requires_substantive_spec`**, with
  `$defs/RequirementKind`. The schema has already refused malformed prefixes, an empty list, unknown members and bad
  coverage before `MissionTypeYaml.read` runs; the reader never sees them.
- Precedents to copy, not reinvent:
  - the unique-key guard: `MissionType.KEY_RULES` (expected-output artifact keys) for the domain side;
  - the `uniqueItems` report at a member pointer: `GlossaryYaml.rules(...)` (term ids) and `PrincipleYaml` (ADR-0067);
  - a kind that writes references without minting an edge: `AgentProfile.writtenReferences()` (ADR-0064 decision 11,
    amendment of 2026-11-26), which leaves `derivedRelationships()` empty;
  - term references as `PackQualifiedReference` (kernel): `GlossaryTerm.seeAlso()`, `PackQualifiedReference.parse`.
- `CompositionFactsBuilder.build` (line ~214) adds every artifact's `writtenReferences()` to the compose facts, so
  overriding it is the whole wiring of the term check (design: "no new checker is needed"). `DomainRepositoryService`
  (line ~511) also reads `writtenReferences()` for the reference reads and the inbound scan: a declared term will now
  show up there too, which is intended.
- **Known transient red** from WP01: `ExamplePackCoverageTest.everySchemaPropertyHasAnExample` names the
  `requirement_kinds` pointers until WP04 adds the examples. Leave it; do not add example-pack content here (WP04 owns
  the example packs, the planted fixtures and every snapshot).

## Branch Strategy

- Planning/base branch and final merge target: `feat/requirement-kinds`. Never push to `main`; the Operator merges.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not choose a base branch by hand. Start
  with: `spec-kitty agent action implement WP02 --agent claude --mission requirement-kinds-01MAAC7F`
- This WP depends on WP01; the claim is refused until WP01 is approved or done.

## Rules that bind this WP

- **Canonical shape only** (charter; spec C-005): one shape, no default kinds, no reader of an older shape, and tests
  carry only the canonical shape except tests of error handling (the repeated-prefix and unresolved-term cases). Never
  exclude `requirement_kinds` from a round-trip or parity comparison.
- **Tests**: the touched modules' tests and the affected contract scenarios, never the heavy suites in-mission (no
  `verifyAll`, no whole-pack or Open Packs round trip, no mutation run; a targeted PIT run on `RequirementKind` and the
  uniqueness rule is optional, survivors triaged, no score).
- **Commits**: every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.

## Subtasks

### Subtask T005: `RequirementKind` and `Coverage`

**Purpose**: the value object a mission type holds.

**Steps**:
1. Create `service/missions/src/main/java/ai/speckitty/charter/missions/domain/RequirementKind.java`: a `record
   RequirementKind(String prefix, PackQualifiedReference term, Coverage coverage)` with a nested
   `enum Coverage { GATED, REPORTED, UNTRACKED }` carrying its wire token (`gated`, `reported`, `untracked`) and a
   `static Coverage ofToken(String)` that throws `IllegalArgumentException` on an unknown token (the schema has
   already refused one; this is the API-built guard). The contract's `x-source` names
   `RequirementKind.java`, symbol `RequirementKind` (design section 4), so keep that file and type name.
2. Guard the invariants in the compact constructor with the module's `ModularRuleset`/`Constraints` style (see
   `MissionType.RULES`): `prefix` matches `^[A-Z]{1,8}$`; `term` names a term (`term.asUrn()` is present and its kind
   is the term kind; reuse whatever `GlossaryTerm`'s `SEE_ALSO_RULES` uses to check "names a term", do not write a
   second regex); `coverage` non-null. A breach throws the same `ConstraintBreachException` the other domain values
   throw.
3. Javadoc: one paragraph per member, quoting the coverage meanings from design section 3 (`gated`: every ID must
   map to planned work; `reported`: coverage is reported, never blocks; `untracked`: declared and citable only).
   Say that absent means none and that the term is a reference judged by the compose, minting no edge (ADR-0092).

**Files**: `RequirementKind.java` (new, about 90 lines).

**Validation**: `RequirementKindTest` (T009 lists the cases) green.

### Subtask T006: `MissionType.requirementKinds()`, unique prefix, `writtenReferences()`

**Purpose**: the mission type holds the declaration and guards it.

**Steps**:
1. Add `private final List<RequirementKind> requirementKinds;` set with `List.copyOf(builder.requirementKinds)`.
2. Builder: `public Builder requirementKind(RequirementKind value)` appends (null refused, as `step(...)` does). No
   bulk setter is needed unless the binding wants one; if you add one, it replaces, it does not merge.
3. Accessor `public List<RequirementKind> requirementKinds()`: javadoc "in authored order; empty when the type
   declares none, which means its Missions have no requirement IDs, never a default set" (FR-002).
4. Unique prefix: add a rule like `KEY_RULES` ("A requirement-kind prefix stands once in a mission type.") guarded at
   construction over the prefixes. Comparison is exact (prefixes are upper case by the pattern, which makes the rule
   sound for Core's case-insensitive matching; design section 3, rule 1).
5. Do **not** add a rule that the list is non-empty: an empty list is the domain's spelling of "none". The schema's
   `minItems: 1` refuses `[]` in a file (FR-003); the writer omits an empty list (T007).
6. Override `writtenReferences()`: return each kind's `term`, in authored order, duplicates removed (`distinct()`),
   as `AgentProfile.writtenReferences()` does. Leave `derivedRelationships()` at its default (empty): no
   `vocabulary` edge (ADR-0064 decision 11 row, design section 5; the rejected alternative would make the activation
   cascade carry glossary contexts behind every mission type).
7. Update the class javadoc: the type also declares its requirement kinds (ADR-0092).

**Files**: `MissionType.java` (about 50 lines added).

**Validation**: `MissionTypeTest` cases (T009) green; `./gradlew :missions:test` green.

### Subtask T007: `MissionTypeDso` and `MissionTypeYaml`

**Purpose**: read and write the field in schema order, absent as absent.

**Steps**:
1. `MissionTypeDso`: add a component `List<Kind> requirementKinds` (a nested `record Kind(String prefix, String term,
   String coverage)`, strings as written, like the other DSO records) right after `requiresSubstantiveSpec`, copied
   with `List.copyOf`. Update the javadoc `@param` list and every constructor call site (the compiler lists them).
2. `MissionTypeYaml.read`: read `requirement_kinds` with `mappings(root, "requirement_kinds")` (an absent key gives an
   empty list), each item `required(k, "prefix")`, `required(k, "term")`, `required(k, "coverage")`.
3. `MissionTypeYaml.write`: right after the `requires_substantive_spec` block, write `requirement_kinds` as a list of
   mappings with keys in schema order `prefix, term, coverage`, **only when the list is non-empty** (S16: an empty
   optional list is left out). Use the emitter's existing `mappings(...)` helper, which already omits empty lists if
   that is how `expected_output_artifacts` is handled; confirm by reading `YamlDumpEmitter`.
4. `MissionTypeYaml.rules(Map<?, ?> root, String file)`: override (today the default from `YamlFormat` is used) and
   report each repeated prefix once, at the first repeat, as `new SchemaViolation(file, List.of("requirement_kinds",
   String.valueOf(i), "prefix"), "uniqueItems", Optional.empty(), Optional.of(prefix), Map.of())`, exactly as
   `GlossaryYaml.rules` does for term ids. Read the prefixes from the raw root (the rules run on a schema-valid root).
   If `MissionTypeYaml` gains other rules later they append to the same list.
5. Update the enum's javadoc (keys in schema order, the repeated-prefix rule).

**Files**: `MissionTypeDso.java` (about 25 lines), `MissionTypeYaml.java` (about 40 lines).

**Validation**: `RequirementKindsStorageTest` (T009) green; `./gradlew :packs:test --tests '*MissionType*'` green.

### Subtask T008: `MissionTypeBinding`

**Purpose**: DSO to entity and back, with nothing lost.

**Steps**:
1. `toEntity`: for each `MissionTypeDso.Kind`, `builder.requirementKind(new RequirementKind(kind.prefix(),
   PackQualifiedReference.parse(kind.term()), RequirementKind.Coverage.ofToken(kind.coverage())))`, in order.
2. `toDso`: map back with `term().toString()` (the reference's written form; confirm `PackQualifiedReference.toString`
   gives the text as written, qualifier included, as `see_also` round-trips) and the coverage token.
3. If the binding checks named files or companions per field, nothing changes: the kinds name no file.

**Files**: `MissionTypeBinding.java` (about 20 lines).

**Validation**: the round-trip cases of T009.

### Subtask T009: Domain and storage tests

**Purpose**: prove FR-001, FR-002, FR-004, FR-007 at the unit level, in the canonical shape.

**Steps**:
1. `RequirementKindTest` (new): a valid kind; prefix `fr`, empty, `ABCDEFGHI`, `F1` refused; a term that names no term
   (`directive:D1`) refused; each coverage token maps both ways; an unknown token refused.
2. `MissionTypeTest` (existing): `requirementKinds()` is empty when none is set; kinds come back in the order added;
   two kinds with prefix `FR` are refused at build with the rule's message; `writtenReferences()` returns the terms
   in order without duplicates (two kinds citing the same term give it once); `derivedRelationships()` stays empty
   with kinds declared.
3. `RequirementKindsStorageTest` (new, `service/packs/src/test/java/.../packs/infra/storage/`), using the style of
   the existing `MissionTypeBindingTest`/`GlossaryYamlTest` (YAML text in, DSO/entity out, `YamlSerializationStrategy`):
   - a file with the software-dev declaration (FR gated, NFR untracked, C untracked, SC reported; terms
     `term:spec-kitty-core/functional-requirement`, `.../non-functional-requirement`, `.../constraint`,
     `.../success-criterion`) reads to the four kinds in order and writes back **byte for byte** the same text;
   - a pack-qualified term `foundation::term:spec-kitty-core/success-criterion` round-trips as written;
   - a file without the field reads to an empty list and writes back without the key (absent stays absent);
   - the written key sits right after `requires_substantive_spec` and before `path_conventions`;
   - a repeated prefix (`FR` twice, at indexes 0 and 2) gives exactly one violation `uniqueItems` at
     `/requirement_kinds/2/prefix` from `MissionTypeYaml.rules`, and validate mode and the store's load both refuse
     the file with that pointer (follow how `GlossaryPlantedRefusalsTest` or `MissionTypePlantsTest` drive validate
     mode and `WholePackStore.load` on a temporary pack; build the pack in `@TempDir`, do not add a planted fixture:
     WP04 owns `planted/`).
4. Do not edit `DomainRoundTripTest`, `GeneratedPackTree` or the goldens. If a whole-pack or generated round-trip test
   in `:packs` now fails because a generator does not know the field, stop and report it rather than exclude the
   field.

**Files**: `RequirementKindTest.java` (new, about 80 lines), `MissionTypeTest.java` (about 60 lines added),
`RequirementKindsStorageTest.java` (new, about 160 lines).

**Validation**: `./gradlew :missions:test :packs:test --tests '*RequirementKind*' --tests '*MissionType*'` green.

### Subtask T010: The term judged as a reference, with no edge (verify first)

**Purpose**: prove FR-006 through the compose's existing reference check, and that no `vocabulary` relation is
derived.

**Steps**:
1. Create `RequirementKindTermReferencesTest` in `service/packs/src/test/java/.../packs/application/`, modelled on
   `TermReferencesTest` (its `Rig`, `Packs.of(...)`, `glossary(...)` helpers, two packs `base` and `derived` with
   `depends_on`). The derived pack holds a mission type (with a `requires` edge to each step in a
   `mission_type.graph.yaml`, or the type is refused `mission_step_unlinked`: see `MissionTypePlantsTest`).
2. Cases:
   - a bare term its own pack's glossary holds: registers (`CREATED`);
   - a bare term only `base` holds: refused `PACK_REFERENCE_UNQUALIFIED`, the message naming the term; the control
     `base::term:...` registers;
   - a qualified term `base::term:g/nope` that `base` does not hold: refused `PACK_REFERENCE_ARTIFACT_MISSING`;
   - with kinds declared, the composed closure shows **no** `vocabulary` link from `mission_type:<id>`
     (`EdgeIndex.of(...).writtenLinks()` as in `TermReferencesTest.writtenLinks`), and the mission type's terms are
     among the pack's compose-fact `references()`.
3. **Verify, then escalate if needed: a bare term that no held context resolves.** Today the compose does not refuse a
   bare reference that resolves nowhere: `TermReferencesTest.rigWithBase` registers a pack whose `see_also` and
   `vocabulary` edge name `term:g/nope` and gets `CREATED` ("a broken bare term reference is reported, never
   refused"), and `PackCompositionResolver.referenceFaults` raises no fault for an unresolved bare reference. The spec
   (FR-006; User Story 2, scenario 4) and design section 3 rule 2 say such a kind's term is refused
   `pack_reference_artifact_missing`. Write the case and observe the outcome. If the pack registers, **stop and
   escalate to the Operator** (in plain text, with the observed outcome and the two options: a requirement-kind rule
   that refuses an unresolved bare term, which design section 5's "no new checker" did not foresee; or accept
   "reported, not refused" for the bare case and amend the spec and design). Do not add a checker, and do not weaken
   the test, without that ruling. Record the ruling in the WP's hand-off and in the test's javadoc.
4. NFR-004 asks for the JSON path of the offending member. Record what pointer the reference refusal carries (the
   file only, or a member path). If it carries none, note it in the hand-off for the Operator; do not invent one.

**Files**: `RequirementKindTermReferencesTest.java` (new, about 180 lines).

**Validation**: `./gradlew :packs:test --tests '*RequirementKindTermReferencesTest*' --tests '*TermReferencesTest*'`
green (the second unchanged).

## Definition of Done

- `RequirementKind` with `Coverage` exists in `missions/domain`; `MissionType.requirementKinds()` keeps authored
  order, is empty when absent, refuses a repeated prefix; `writtenReferences()` returns the terms; no derived edge.
- `MissionTypeDso`/`MissionTypeYaml`/`MissionTypeBinding` read and write `requirement_kinds` right after
  `requires_substantive_spec`, omit it when empty, keep order and the written term text, and report a repeated prefix
  as `uniqueItems` at `/requirement_kinds/<n>/prefix`.
- The compose judges each term as a reference: unqualified across packs and missing-in-named-pack are refused with
  the existing codes. The bare-unresolved case has an Operator ruling recorded, and the test matches it.
- `./gradlew :missions:test :packs:test` green except the known `ExamplePackCoverageTest` gap on the
  `requirement_kinds` pointers.
- Each subtask recorded with `spec-kitty agent tasks mark-status T0xx --status done`.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>`.

## Risks

- A writer that writes `requirement_kinds: []` breaks "absent round-trips as absent" (FR-007): test it.
- `PackQualifiedReference.toString` might normalize the written form; the round trip must keep the text as written.
- Reference reads or inbound-scan answers elsewhere may now include mission types citing terms; that is intended,
  but if an existing test pins those answers over a pack whose mission type declares kinds, report it (no example
  declares kinds until WP04).
- Mutating shared fixtures: do not touch `planted/`, the example packs or any golden; WP04 owns them.

## Reviewer Guidance

- Check `derivedRelationships()` is untouched and a test proves no `vocabulary` link from the mission type.
- Check the violation pointer and keyword against `GlossaryYaml.rules`.
- Check the writer's key position and the omit-empty case.
- Check the bare-unresolved outcome was escalated, not papered over.
