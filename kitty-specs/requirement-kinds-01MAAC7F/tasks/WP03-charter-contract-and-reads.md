---
work_package_id: WP03
title: The charter contract and the mission-type reads
dependencies:
- WP02
requirement_refs:
- FR-002
- FR-008
- FR-012
- SC-001
planning_base_branch: feat/requirement-kinds
merge_target_branch: feat/requirement-kinds
branch_strategy: Planning artifacts for this mission were generated on feat/requirement-kinds. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/requirement-kinds unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-requirement-kinds-01MAAC7F
base_commit: 13082c15f197b5e1661a721d5515c421dfff5059
created_at: '2026-12-20T20:43:03.597601+00:00'
subtasks:
- T011
- T012
- T013
- T014
- T015
phase: Phase 3 - Reads
agent: claude
history:
- at: '2026-12-20T19:38:28Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: reviewer-renata
authoritative_surface: contracts/charter/
create_intent:
- contracts/charter/schemas/RequirementKind.yaml
- contracts/charter/changes/2026-12-20-requirement-kinds.md
execution_mode: code_change
model: ''
owned_files:
- contracts/charter/schemas/MissionType.yaml
- contracts/charter/schemas/RequirementKind.yaml
- contracts/charter/examples/Artifact.mission-type.yaml
- contracts/charter/examples/Artifact.activation-mission-type.yaml
- contracts/charter/changes/2026-12-20-requirement-kinds.md
- contracts/charter/scenarios/mission-types.feature
- contracts/charter/scenarios/effective-mission-types.feature
- service/missions-edge/src/main/java/ai/speckitty/charter/missions/infra/api/MissionBodies.java
- service/missions-edge/src/test/java/ai/speckitty/charter/missions/infra/api/MissionTypeControllerTest.java
- service/missions-edge/src/test/java/ai/speckitty/charter/missions/infra/api/EffectiveMissionTypesControllerTest.java
role: reviewer
tags: []
task_type: implement
---

# Work Package Prompt: WP03 - The charter contract and the mission-type reads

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

Serve the declaration on the mission-type reads. `contracts/charter/schemas/MissionType.yaml` gains a **required**
member `requirementKinds` (possibly empty) after `expectedOutputArtifacts`, with a new `RequirementKind.yaml`;
`MissionBodies` answers it on `getPackMissionType` and `getEffectiveMissionType`; the contract examples and the
whole-body scenario answers carry it; new scenarios prove a declared list is answered whole in authored order, an
absent one as `[]`, and the layer-merge winner's list whole. A changelog fragment classes it `### Added` with the
consumer note.

## Context

- Spec: FR-002 (absent answers an empty list), FR-008 (served on the pack and effective reads, the winner's list
  whole), FR-012 (the consumer note: check that the charter changelog fragment carries it), SC-001.
- Plan IC-04; design section 4 (exact YAML for both schema files, the classification and the consumer note, decision
  7 of section 11); ADR-0092.
- WP02 gave `MissionType.requirementKinds()` (a `List<RequirementKind>`; `prefix()`, `term()` a
  `PackQualifiedReference`, `coverage()` a `RequirementKind.Coverage` with its wire token).
- The API models (`ai.speckitty.charter.api.model.*`) are generated from the contract, so adding the member and the
  new schema changes the generated `MissionType` constructor (required members are constructor arguments) and adds
  `ai.speckitty.charter.api.model.RequirementKind`. `MissionBodies.missionType(...)` is the only place that builds the
  wire `MissionType` (`MissionJson` only mixes in `NON_NULL`, which keeps an empty list).
- The contract scenarios author their packs inline (see the `Background` of `mission-types.feature`), so they do not
  depend on WP04's example packs. A declared term must resolve in the scenario's own pack: add a glossary context file
  to the scenario pack that holds the terms the declaration cites.
- `Artifact.mission-type.yaml` and `Artifact.activation-mission-type.yaml` are the contract examples of the two reads;
  `:contracts:check` validates examples against the bundle, and `deployable`'s tests read the examples directory.
- **Known transient red** in `:packs` (not this WP's module): `ExamplePackCoverageTest` until WP04. Not yours to fix.

## Branch Strategy

- Planning/base branch and final merge target: `feat/requirement-kinds`. Never push to `main`; the Operator merges.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not choose a base branch by hand. Start
  with: `spec-kitty agent action implement WP03 --agent claude --mission requirement-kinds-01MAAC7F`
- Depends on WP02. WP04 runs beside this WP on disjoint files.

## Rules that bind this WP

- **Canonical shape only** (charter; spec C-005): every example and scenario carries the canonical shape; there is no
  scenario of an older shape and no default set. Never exclude `requirementKinds` from a response check.
- **Tests**: the touched modules' tests and the affected contract scenarios, never the heavy suites in-mission (no
  `verifyAll`, no whole-pack round trip, no mutation run).
- **Commits**: every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.

## Subtasks

### Subtask T011: `MissionType.yaml` and `RequirementKind.yaml`

**Purpose**: the charter contract shape, exactly as design section 4.

**Steps**:
1. In `contracts/charter/schemas/MissionType.yaml`: add `requirementKinds` to `required` right after
   `expectedOutputArtifacts`, and the property right after the `expectedOutputArtifacts` property, copied from design
   section 4 (type array, description "The requirement kinds the mission type declares, in stored order; empty when it
   declares none, which means its Missions have no requirement IDs, never a default set.", `items: $ref:
   RequirementKind.yaml`, `x-source` path `service/missions/src/main/java/ai/speckitty/charter/missions/domain/MissionType.java`,
   symbol `MissionType.requirementKinds`).
2. Create `contracts/charter/schemas/RequirementKind.yaml` from design section 4 verbatim (`additionalProperties:
   false`, required `prefix, term, coverage`, the prefix pattern, the coverage enum, `x-source` naming
   `RequirementKind.java` / `RequirementKind`).
3. If `contracts/charter/openapi.yaml` lists schemas under `components.schemas` explicitly, add `RequirementKind`
   the way its siblings (for example `MissionExpectedArtifact`) are listed; if components are discovered by
   reference, add nothing.
4. Run `./gradlew :contracts:bundleContract :contracts:lintContract :contracts:checkClosedResponseObjects`. The lint
   requires a description and a citation (`x-source`) on properties; the closure check requires the new object to
   be closed.
5. **Breaking-change gate.** `contracts/lint/README.md` says the compatibility check raises
   `response-required-property-added` to `ERR`, and design section 4 classes this `### Added` by the rc.5 precedent
   (`packsContractVersion`, a new required response member). Find how rc.5's member passed `checkContractCompatibility`
   (its release baseline, a new minor while the major is 0, or an accepted entry) and confirm this change follows the
   same path. That task is the release gate, not run in-mission; if the precedent does not hold, stop and escalate to
   the Operator rather than reclassify the change.

**Files**: `MissionType.yaml` (about 12 lines), `RequirementKind.yaml` (new, about 22 lines).

**Validation**: the four contract tasks above pass.

### Subtask T012: `MissionBodies` and the controller tests

**Purpose**: answer the member on both reads.

**Steps**:
1. Regenerate the models (the build does it: `./gradlew :missions-edge:compileJava`) and read the new generated
   `MissionType` constructor's argument order.
2. In `MissionBodies.missionType(...)`, pass `type.requirementKinds().stream().map(MissionBodies::requirementKind)
   .toList()` in the position the constructor asks, with a private mapper
   `new ai.speckitty.charter.api.model.RequirementKind(kind.prefix(), kind.term().toString(),
   kind.coverage().token())` (or whatever the generated enum type for `coverage` needs: map the token through the
   generated enum's `fromValue`, never by `name().toLowerCase()`).
3. The effective read uses the same builder with the winner's `MissionType`, so the winner's list is answered whole
   (FR-008). Do not merge kinds across layers anywhere.
4. `MissionTypeControllerTest` and `EffectiveMissionTypesControllerTest`: add cases where the served type declares
   kinds (the four software-dev kinds) and assert `requirementKinds` in authored order with `prefix`, `term` (as
   written, a qualified one kept qualified) and `coverage`; and update the existing whole-body expectations to carry
   `"requirementKinds": []` for a type that declares none.

**Files**: `MissionBodies.java` (about 15 lines), the two controller tests (about 60 lines each added or changed).

**Validation**: `./gradlew :missions-edge:test` green.

### Subtask T013: The contract examples

**Purpose**: the examples show the canonical answer.

**Steps**:
1. `contracts/charter/examples/Artifact.mission-type.yaml` (software-dev): add `requirementKinds` after
   `expectedOutputArtifacts` with the four software-dev kinds (FR gated, NFR untracked, C untracked, SC reported;
   terms `term:spec-kitty-core/functional-requirement`, `.../non-functional-requirement`, `.../constraint`,
   `.../success-criterion`).
2. `contracts/charter/examples/Artifact.activation-mission-type.yaml`: add the same four kinds if it is the
   software-dev type under an activation; keep the two examples consistent with the type they show. If one example is
   meant to show a type with no kinds, give it `requirementKinds: []`, so the examples show both answers.
3. Check whether any test compares these examples with the example packs (`ProfileExamplesEdgeTest` does so for
   profiles; grep `charter.contractsDir` users for a mission-type check). If one compares them with
   `example-packs/built-in`, coordinate with WP04, which declares the same four kinds there.

**Files**: the two example files (about 12 lines each).

**Validation**: `./gradlew :contracts:check` (examples validate against the bundle) and `:deployable:test --tests
'*Examples*'` if such a test exists.

### Subtask T014: The contract scenarios

**Purpose**: prove the reads: a declared list whole, absent as `[]`, the winner's list whole.

**Steps**:
1. `mission-types.feature`: in the `Background` software-dev type, add the four software-dev kinds right after
   `requires_substantive_spec: true` (the file's key order), and add a glossary context file
   `glossaries/spec-kitty-core.glossary.yaml` to the scenario pack holding `functional-requirement`,
   `non-functional-requirement`, `constraint` and `success-criterion` (minimal terms: `id`, `name`, `definition`,
   `status: active`). Update the whole-body answer (around line 188) to carry `"requirementKinds"` with the four kinds
   in order. Add one scenario that reads a second mission type of the pack with no `requirement_kinds` and asserts the
   field at `/requirementKinds` holds exactly 0 items (absent answers `[]`, FR-002). Use only step phrases the glue
   already binds (the `UndefinedStepGuard` fails an unbound step).
2. `effective-mission-types.feature`: the whole-body answer (around line 221, `"expectedOutputArtifacts": []`) gets
   `"requirementKinds": []` if that type declares none. Add one scenario where an org pack and a project pack both
   hold `software-dev` with different declarations (for example org: FR, SC; project: FR, NFR, C, SC) and the
   effective read under the activation answers the winner's list whole, in its order, never a merge (FR-008, the
   design's "the layer-merge winner's list, whole"). Follow the file's existing layering scenarios for how the winner
   is set up.
3. Add a comment header line to each changed scenario naming this mission and FR-002/FR-008, as the files do for
   earlier missions.
4. Run the two features. The suite is `CharterContractSuite` in `:deployable`; try
   `CUCUMBER_FILTER_TAGS='@mission-types or @effective-mission-types' ./gradlew :deployable:test --tests '*CharterContractSuite*'`
   (use the tags the two files actually declare); if the filter is not honoured, run `CharterContractSuite` whole. It
   checks every response against the contract schema, so a missing `requirementKinds` fails it.

**Files**: the two feature files (about 80 lines added).

**Validation**: the suite green for both features.

### Subtask T015: The changelog fragment with the consumer note

**Purpose**: FR-012's check, and the ADR-0022 classification.

**Steps**:
1. Create `contracts/charter/changes/2026-12-20-requirement-kinds.md` (keep this name: it is the planned path) with
   exactly one block, per `contracts/charter/changes/README.md`:
   ```markdown
   ### Added

   - `MissionType` (`getPackMissionType`, `getEffectiveMissionType`) answers `requirementKinds`, required and possibly
     empty: the requirement kinds the mission type declares, each `{prefix, term, coverage}` (`RequirementKind`), in
     stored order; the effective read answers the layer-merge winner's list whole (ADR-0092). A client generated from
     this contract refuses a MissionType answer without `requirementKinds`, so it needs a service of this release or
     later. Read an empty list as "no requirement kinds", never as a cue to fall back to a built-in set.
   ```
2. The consumer note must be present word for word (design section 4); FR-012's check reads this fragment.

**Files**: the new fragment (about 8 lines).

**Validation**: `./gradlew :contracts:check` (fragment format) passes.

## Definition of Done

- `MissionType.yaml` requires `requirementKinds` after `expectedOutputArtifacts`; `RequirementKind.yaml` exists; both
  as design section 4; the contract bundles, lints and passes the closure check.
- Both reads answer `requirementKinds`: a declared list whole in authored order, `[]` when absent, the winner's list
  under an activation; controller tests and the two features prove it.
- Both contract examples carry the member.
- The fragment carries `### Added` and the consumer note.
- `./gradlew :contracts:check :missions-edge:test` green and the two features green in `CharterContractSuite`.
- Each subtask recorded with `spec-kitty agent tasks mark-status T01x --status done`.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>`.

## Risks

- A required response member must appear in every example and every whole-body scenario answer that returns a
  mission type; grep `"requiresSubstantiveSpec"` across `contracts/charter/` to find them all.
- The compatibility gate's treatment of an added required response member (T011 step 5).
- A scenario pack whose declared term no glossary holds may be refused at registration (WP02's reference check), or
  registered with a broken reference (see WP02's escalation): always add the glossary to the scenario pack.

## Reviewer Guidance

- Diff both schema files against design section 4.
- Check the layering scenario asserts the winner's whole list, not a union.
- Check the consumer note is verbatim and the classification is `### Added`.
