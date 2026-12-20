---
work_package_id: WP05
title: Records and docs
dependencies: []
requirement_refs:
- FR-011
- FR-012
planning_base_branch: feat/requirement-kinds
merge_target_branch: feat/requirement-kinds
branch_strategy: Planning artifacts for this mission were generated on feat/requirement-kinds. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/requirement-kinds unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-requirement-kinds-01MAAC7F
base_commit: 45a7ade3efcf94abe473d7a94ed7f50bc9faad24
created_at: '2026-12-20T19:58:03.430157+00:00'
subtasks:
- T021
- T022
- T023
- T024
phase: Phase 4 - Records
agent: claude
history:
- at: '2026-12-20T19:38:28Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: reviewer-renata
authoritative_surface: docs/
create_intent:
- docs/changelog/2026-12-20-a-mission-type-declares-its-requirement-kinds.md
execution_mode: code_change
model: ''
owned_files:
- docs/adr/0044-mission-types-consolidated-into-one-sanitized-shape.md
- docs/adr/0064-graph-documents-are-the-only-source-of-relationships.md
- docs/guides/compose-packs.md
- docs/conformance/divergence-register.md
- docs/conformance/divergences.yaml
- docs/changelog/2026-12-20-a-mission-type-declares-its-requirement-kinds.md
role: reviewer
tags: []
task_type: implement
---

# Work Package Prompt: WP05 - Records and docs

## ⚡ Do This First: Load Agent Profile

Use the `/spk-charter-profile-load` skill to load the agent profile specified in the frontmatter, and behave
according to its guidance before parsing the rest of this prompt.

- **Profile**: `curator-carla`
- **Role**: `curator`
- **Agent/tool**: `claude`

If no profile is specified, run `spec-kitty agent profile list` and select the best match for this work package's
`task_type` and `authoritative_surface`.

---

## Objective

Record the decision where it amends earlier records, and tell pack authors and consumers. ADR-0044 gets an amendment
note (a new top-level field in its closed shape); ADR-0064 decision 11's table gets the requirement-kind `term` row and
a dated note; `docs/guides/compose-packs.md` says how to declare kinds; the divergence register gets one entry ("Core
keys kinds by type id until its flip"), on its page and in its YAML; `docs/changelog/` gets an entry.

## Context

- Spec: FR-011 (ADR-0092 exists, Accepted, and the two ADRs carry amendment notes; check: both notes present),
  FR-012 (the docs state what a consumer must do: read an empty list as "no kinds"; derive gating from `coverage`).
- Plan IC-06; design sections 5 (the decision 11 row), 9 (delivery and Core's flip) and 10 (records); ADR-0092 itself
  says "Those records gain their amendment notes when this one is implemented, not before": this WP lands with the
  code in the same pull request.
- **ADR-0092 is Accepted by the Architect (2026-12-20). Do not edit it**, except to fix a broken link you find; it is
  not in this WP's files.
- This WP is docs-only and has no dependency: it describes the approved design (design sections 3 and 4 are the
  shapes). Word it from the design and ADR-0092, not from code that may still be in flight.
- The divergence register has two files that must agree: `docs/conformance/divergence-register.md` (the page) and
  `docs/conformance/divergences.yaml` (machine-readable). `DivergenceRegisterTest` fails when an id is on one and not
  the other, or listed twice. The plan names only the page; both are needed.

## Branch Strategy

- Planning/base branch and final merge target: `feat/requirement-kinds`. Never push to `main`; the Operator merges.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not choose a base branch by hand. Start
  with: `spec-kitty agent action implement WP05 --agent claude --mission requirement-kinds-01MAAC7F`

## Rules that bind this WP

- **Canonical shape only** (charter; spec C-005): every example in the docs is the canonical shape (`requirement_kinds`
  with `prefix`, `term`, `coverage`); no default set is described, and no older shape (`must_map_to_wp`, `role`) is
  shown except where a record says it was rejected.
- **Tests**: run the docs checks and `DivergenceRegisterTest` (`./gradlew :deployable:test --tests
  '*DivergenceRegisterTest*'`, or the module that holds it: `grep -rl DivergenceRegisterTest service`), never the
  heavy suites in-mission.
- **Commits**: every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.
- Follow the repository's docs conventions: frontmatter fields (`updated`, `doc_status`, `related`), one sentence per
  line where the file does so, and the plain-English rules of the documentation style guide.

## Subtasks

### Subtask T021: ADR-0044 and ADR-0064 amendment notes

**Purpose**: FR-011's check.

**Steps**:
1. `docs/adr/0044-mission-types-consolidated-into-one-sanitized-shape.md`:
   - add `### Amendment 2026-12-20 (ADR-0092): a mission type declares its requirement kinds` after the last
     amendment (2026-12-17): decision 3's closed shape gains the optional top-level `requirement_kinds` (a list of
     `{prefix, term, coverage}`; absent means none, an empty list is refused), beside `requires_substantive_spec`;
     link ADR-0092 for the rules;
   - extend the frontmatter `decision_status` with "and 2026-12-20 (ADR-0092)" and bump `updated`; add ADR-0092 to
     `related` if the file lists related records.
2. `docs/adr/0064-graph-documents-are-the-only-source-of-relationships.md`, decision 11's table (around line 221):
   - add one row: "mission-type requirement-kind `term` | the kind's defining vocabulary; judged as a reference
     (`writtenReferences`), mints no edge. *Added 2026-12-20, see the note below the table*";
   - below the table, after the 2026-11-26 note, add a dated note: "*Amended 2026-12-20 (ADR-0092):* a mission type's
     requirement-kind `term` is plain data judged as a reference, as an agent profile's references are since
     2026-11-26. No `vocabulary` relation is derived from it: no consumer needs the edge, and deriving it would make
     the activation cascade carry glossary contexts behind every mission type.";
   - extend `decision_status` with "and a note of 2026-12-20 on requirement-kind terms (ADR-0092)" and bump `updated`.
3. Keep the ADRs' existing wording otherwise; do not restate ADR-0092's decisions.

**Files**: the two ADRs (about 15 lines each).

**Validation**: the docs frontmatter check and link check pass.

### Subtask T022: `compose-packs.md`: declaring requirement kinds

**Purpose**: tell a pack author how to declare kinds (quickstart.md is the short form).

**Steps**:
1. Add a short section (for example `## Declare a mission type's requirement kinds`) near "Reference another pack's
   artifact", since the qualification rule is the same:
   - the YAML (the software-dev example of design section 3);
   - omit the field for a type whose Missions use no requirement IDs; an empty list is refused;
   - each `term` must resolve: bare in the type's own pack, `<pack>::term:...` when another pack holds it (refused
     `pack_reference_unqualified` otherwise);
   - a repeated prefix is refused at `/requirement_kinds/<n>/prefix`;
   - the ID format is the packs contract's (`contracts/packs/README.md`, "Requirement IDs"); link it, do not restate it;
   - what a consumer does: reads the kinds from the mission-type read's `requirementKinds`, an empty list meaning no
     kinds, and derives gating from `coverage` (FR-012).
2. Add the section to the guide's "What a registration is refused for" list if that list enumerates refusals.

**Files**: `docs/guides/compose-packs.md` (about 30 lines).

**Validation**: the docs checks pass; the link to the packs README resolves.

### Subtask T023: The divergence register entry

**Purpose**: record where Charter and Core differ on purpose until Core flips.

**Steps**:
1. Read the register's YAML header (schema and id blocks). The mission-type block is `DIV-501..599` (ADR-0044); take
   the next free id there.
2. Add to `divergences.yaml`: `surface` "requirement kinds of a mission type"; `core` "keys a Mission's requirement
   kinds on the mission type's id (`requirement_mapping/grammar.py` `_kinds_for`, `mission_finalize_validation.py`),
   and does not read `requirement_kinds`"; `service` "validates and serves the kinds a mission type declares
   (`requirement_kinds`; `requirementKinds` on the mission-type reads); absent means none"; `rationale` (behaviour
   follows the declared definition, INV-01); `ruling` "ADR-0092"; `status` per the register's rules (`proposed` if
   the gate must not enforce it until Core reads packs that declare kinds; `open` if the difference stands today;
   decide by the header's definitions and say why in the hand-off); `since: 2026-12-20`; `evidence` citing Core's
   files at the commit the design names (75477148) and this repository's schema and `MissionType.java`; `note`:
   "Core adopts targeted at 4.0.0 without blocking it (design section 8); the research document-structure rule stays
   Core's interim (open-packs#412)."
3. Add the same entry to `divergence-register.md` in the mission-types block, in the page's format; bump `updated`.

**Files**: the two register files (about 20 lines each).

**Validation**: `DivergenceRegisterTest` green.

### Subtask T024: The changelog entry

**Purpose**: the dated record of the change (generated index; ADR-0047).

**Steps**:
1. Create `docs/changelog/2026-12-20-a-mission-type-declares-its-requirement-kinds.md` with the frontmatter of a recent
   sibling entry (for example `2026-12-20-a-built-in-pack-is-read-only-on-every-write.md`): `title`, `description`,
   `doc_status`, `updated`, `type: Changelog`, `kind`, `related` (ADR-0092, ADR-0044, ADR-0064).
2. Body: what changed for a pack author (the optional field; absent means none; `[]` refused; unique prefix; terms
   resolved), for a consumer (`requirementKinds` on both reads, required, possibly empty; read empty as none; derive
   gating from `coverage`; a generated client needs a service of this release or later), and the release order (the
   service ships before Open Packs declares; Core adopts later, see open-packs#443).
3. Do not edit `docs/changelog/README.md`: its list is generated.

**Files**: the new entry (about 30 lines).

**Validation**: the docs frontmatter check and `scripts/docs/generate_indexes.py --check` (or the build's docs check)
pass.

## Definition of Done

- ADR-0044 and ADR-0064 carry dated amendment notes for ADR-0092 (FR-011's check); ADR-0064 decision 11's table has
  the requirement-kind `term` row; ADR-0092 is untouched.
- `compose-packs.md` explains declaring kinds and what a consumer does (FR-012).
- The register's page and YAML hold the same new entry; `DivergenceRegisterTest` green.
- The `docs/changelog/` entry exists with valid frontmatter.
- The docs checks pass.
- Each subtask recorded with `spec-kitty agent tasks mark-status T02x --status done`.
- Commits end with `Co-Authored-By: Claude <noreply@anthropic.com>`.

## Risks

- Marking a register entry `open` makes the conformance gate and the pack-doctor parity test enforce it; check what
  they read before choosing the status.
- Restating the ID format outside the packs README would break SC-003 ("stated in exactly one place"): link it.

## Reviewer Guidance

- Check both amendment notes exist and match ADR-0092's decisions 1 and 6.
- Check the register id is free and on both files.
- Check no doc shows a default kind set or `must_map_to_wp` as current.
