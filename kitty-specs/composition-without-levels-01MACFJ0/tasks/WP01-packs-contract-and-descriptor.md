---
work_package_id: WP01
title: 'The packs contract and the descriptor: overrides forms, schema_version 2.0, the pack_level label, drg-fragment'
dependencies: []
requirement_refs:
- FR-005
- FR-021
- NFR-005
planning_base_branch: feat/keystone-s2-levels-out
merge_target_branch: feat/keystone-s2-levels-out
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s2-levels-out. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s2-levels-out unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-composition-without-levels-01MACFJ0
base_commit: 362d803a7ae4a2b8926f221f6d95f36475e4064c
created_at: '2026-12-22T06:11:48.224995+00:00'
subtasks:
- T001
- T002
- T003
- T004
- T005
- T006
phase: Phase 1 - Contract and descriptor
history:
- at: '2026-12-22T00:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: contracts/packs/
create_intent:
- contracts/packs/schemas/drg-fragment.schema.json
- scripts/migrate/s2_descriptor_2_0.py
execution_mode: code_change
model: ''
owned_files:
- contracts/packs/schemas/pack-descriptor.schema.json
- contracts/packs/schemas/org-fragment.schema.json
- contracts/packs/schemas/drg-fragment.schema.json
- contracts/packs/file-kinds.yaml
- contracts/packs/conformance/classifier-cases.yaml
- contracts/packs/README.md
- contracts/packs/CHANGELOG.md
- service/kernel/src/main/java/ai/speckitty/charter/kernel/domain/PackDescriptor.java
- service/kernel/src/main/java/ai/speckitty/charter/kernel/domain/PackOverride.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/PackDescriptorReader.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/PackDescriptorDso.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/YamlSerializationStrategy.java
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/rules/Precedence.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/Wording.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/PackSchemas.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/FileSystemPackInspector.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/PackFileKind.java
- scripts/migrate/s2_descriptor_2_0.py
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP01 - The packs contract and the descriptor: overrides forms, schema_version 2.0, the pack_level label, drg-fragment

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

Change the authored descriptor once, as the packs contract's single break: the explicit `overrides` forms (a1, DC-1, DC-7/DC-17), the required `schema_version: "2.0"` (DC-12), `pack_level` as an optional free-text label (DC-3, DC-20), and the `drg-fragment` kind (DC-21). Composition semantics do not change in this WP: the old composition code reads the new descriptor shape.

## Context

- Design §4 (the shapes, verbatim), §3 step 2 (per-descriptor entry uniqueness), §14.4 (the refusal of a pre-2.0 descriptor is designed in WP07; here the schema simply refuses it).
- The current schema: `pack_level` enum and its `allOf` (`:45`, `:159-175`), `schema_version` const `1.0` and optional (`:154-158`), `overrides` `{artifact, member}` (`:84-98`).
- `PackDescriptor.declaredLevel` is read for placement by storage today; WP07 removes placement. Keep a temporary accessor only if a caller still compiles against it, and delete it in WP07.
- The script is how every fixture moves to 2.0 without hand edits (Charter rule: tests carry only the canonical shape). Its edits to files other WPs own are recorded out-of-map edits.
- Depends on: nothing (serial order WP01 → WP02 → WP03/WP04 → WP07 → WP08 → WP05 → WP06).
- Requirements: FR-005, FR-021, NFR-005.

## Rules that bind every work package of this Mission

- **Source of truth**: `design.md` (sections cited below), `spec.md`, `plan.md`, `data-model.md` and
  `contracts/composition-without-levels-contract-fragments.md` in the mission directory. ADR-0095 records the decisions.
- **Canonical model** (`.kittify/charter/charter.md`): no legacy reader, no deprecation window, no compatibility layer;
  tests and examples carry only the canonical shape, except error-handling fixtures.
- **No new tier and no level semantics** (R9, DC-20): nothing may read `pack_level` for meaning; it is a free display
  label passed through as authored.
- **Not to do** (the Operator's qualification): superseded tests are not kept by reproducing the old implementation.
  For example, no built-in-first sort is kept only so that a test passes; retire the test and verify the guarantee it
  protected directly.
- **Out-of-map edits**: the committed migration scripts (WP01's descriptor script, WP08's level script) edit files that
  other WPs own. Those edits are mechanical, re-runnable and reviewed as the script plus its diff; any other edit
  outside `owned_files` needs a one-line rationale in the commit message.
- **Known transient red**: from WP02 until WP05 hands off, the contract scenarios (`:deployable` Cucumber suite) whose
  outcome was decided by level, by a bare same-id redefinition or by an unrelated cross-level replacement may fail,
  and only those. Every unit test and every other check must be green at each hand-off; name the failing scenarios
  in the hand-off note.
- Gate before hand-off: `./gradlew verifyAll` on Java 25 (with the transient-red allowance above). Mutation testing is
  optional, targeted and triaged (ADR-0062); no score is asked for.

## Subtasks

### T001

`pack-descriptor.schema.json`: `schema_version` required const `"2.0"`; `pack_level` an optional free string (1 to 64 chars, single line) with the conditional requirement removed; the three `overrides` forms (replacement, preset replacement, settlement) with `$defs/VersionLabel`; the stale "Until #358/#357" texts rewritten (design §4).

### T002

Rename the file kind `org-fragment` to `drg-fragment`: the schema file, `file-kinds.yaml:170`, `classifier-cases.yaml:55`, and the Java that names the kind token (DC-21).

### T003

Kernel and storage: `PackDescriptor` carries `schemaVersion` (required `2.0`), `label` (`Optional<String>`, was `declaredLevel`), and `overrides` as a sealed `PackOverride` with `Replacement`, `PresetReplacement` and `Settlement`; the reader, DSO, YAML strategy and `Precedence` field order read and write them as authored; the per-descriptor uniqueness rules of design §3 step 2.

### T004

The committed, re-runnable script `scripts/migrate/s2_descriptor_2_0.py`: sets `schema_version: "2.0"` in every `pack.yaml` (files and the YAML blocks inside `.feature` files, test resources and Java text blocks), converts an old `{artifact, member}` entry to `{artifact, member, version: <member's pack_version>}`, and renames `org-fragment` references; idempotent; run it and commit its diff separately.

### T005

Schema and storage tests: accepted canonical descriptor; refused `"1.0"`, unversioned, old entry, both `replaces` and `member`, malformed label; label round-trips as written, including absent.

### T006

`contracts/packs/CHANGELOG.md` `### Breaking` (contract fragments file) and `contracts/packs/README.md` (the explicit overrides, the label, the 2.0 version, `drg-fragment`).

## Definition of Done

- The schema validates the canonical example of the contract fragments and refuses each planted old shape.
- Every `pack.yaml` in the repository is `schema_version: "2.0"`, by the script, and the script re-run is a no-op.
- The label passes the round trip unchanged; no main class reads it for meaning (grep).
- `./gradlew verifyAll` green (no transient red yet: composition is unchanged).

## Risks

- The text-block `pack.yaml`s in Java tests: the script must handle them; review its diff by sampling.
- Old `{artifact, member}` entries whose member pack has no `pack_version` reachable: the script fails loudly, never guesses.

## Reviewer guidance

- Check each change against the cited design section, not against the incumbent code.
- Check that nothing reads `pack_level` for meaning, and that no test was kept by reproducing old behaviour.
- Check the hand-off note: transient-red scenarios named (WP02 to WP08), out-of-map edits listed with rationale.

## Branch Strategy

- Planning branch and final merge target: `feat/keystone-s2-levels-out` (then one pull request to `main`, which the
  Operator merges). Never commit on `main`.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not pick a base branch by hand.
- Implement with: `spec-kitty agent action implement WP01 --agent claude --mission composition-without-levels-01MACFJ0`
- Every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.
