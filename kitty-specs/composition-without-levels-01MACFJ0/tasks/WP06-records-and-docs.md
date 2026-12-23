---
work_package_id: WP06
title: 'Records and docs: ADR-0095, supersessions, rules, glossary, changelog, S4 and Core drafts'
dependencies:
- WP05
requirement_refs:
- FR-016
- FR-017
- FR-025
- FR-013
planning_base_branch: feat/keystone-s2-levels-out
merge_target_branch: feat/keystone-s2-levels-out
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s2-levels-out. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s2-levels-out unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-composition-without-levels-01MACFJ0
base_commit: 453c50422fe0db29bf1332a1f5bfd1d6b16d3edc
created_at: '2026-12-22T23:25:53.848290+00:00'
subtasks:
- T036
- T037
- T038
- T039
phase: Phase 6 - Records
history:
- at: '2026-12-22T00:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: architect-alphonso
authoritative_surface: docs/
create_intent:
- docs/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override.md
- docs/changelog/2026-12-22-composition-without-levels.md
execution_mode: code_change
model: ''
owned_files:
- kitty-specs/layer-merge-and-effective-reads-01M6R0J6/decisions/DM-01M6ZCXAJ9MTTF9XJSR89F3NYG.md
- kitty-specs/storage-profile-guarantees-01MA9NHX/spec.md
- docs/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override.md
- docs/adr/0048-pack-composition-and-the-named-packs-split.md
- docs/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions.md
- docs/architecture/**
- docs/guides/**
- docs/conformance/**
- docs/changelog/2026-12-22-composition-without-levels.md
- docs/development/http-status-codes.md
- docs/api/service-contract.md
- docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md
role: architect
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP06 - Records and docs: ADR-0095, supersessions, rules, glossary, changelog, S4 and Core drafts

## ⚡ Do This First: Load Agent Profile

Use the `/spk-charter-profile-load` skill to load the agent profile specified in the frontmatter, and behave
according to its guidance before parsing the rest of this prompt.

- **Profile**: `architect-alphonso`
- **Role**: `architect`
- **Agent/tool**: `claude`

If no profile is specified, run `spec-kitty agent profile list` and select the best match for this work package's
`task_type` and `authoritative_surface`.

---

## Objective

Record the decisions and bring every record and doc in line with the delivered model, last, so the text describes what the code does.

## Context

- Design §9 (records), §14 (the ruling, inventory, Open Packs and Core), the contract fragments file.
- Draft issues are written into the mission's `research/` with placeholders; the dispatcher files them (charter, "Orchestrating cloud sessions").
- Docs checks: `check_docs.py`, markdownlint-cli2 and cspell must pass.
- Depends on: WP05 (serial order WP01 → WP02 → WP03/WP04 → WP07 → WP08 → WP05 → WP06).
- Requirements: FR-016, FR-017, FR-025, FR-013.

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

### T036

ADR-0095: R1 to R10 labelled Decided or Relayed, the dialog decisions, Charter's DCs as open review items (design §9); Proposed, then Accepted by the Architect.

### T037

Supersession and amendment notes by clause (design §9): ADR-0048 d5, d7, d9, d10 and the 2026-11-18 amendment; ADR-0053 d5, d6, d8; ADR-0059 d3; ADR-0012 d1, d8; ADR-0030 d2; ADR-0066 d5 and its unversioned slot path; ADR-0038 d3 and line 126; #439's ruling; decision `01M6ZCXAJ9`; the dated level-vocabulary notes; the storage-profile G4 note.

### T038

Rules and models: the composition rules (notation, C5, C6 first, C10 retired, C14 to C18, C21, C29, C31, C34, W17, the status table), the resolution and logical models, `descriptors.md`, diagrams; the 63 docs files of the inventory rewritten without tiers; the glossary source `site/.contextive/definitions.yaml` ("Pack Level" out, "Layer override" and "Overrides edge" rewritten) and its regenerated `docs/glossary/` (an out-of-map edit of `site/`, recorded).

### T039

Divergences (DIV-218, DIV-219 retired, DIV-225, the PACK_LEVEL_MISSING entry), the compose-packs guide (replace, settle, upgrade remedy), the changelog entry, the Keystone page §15 note; draft issues in `research/`: `open-packs#TBD-s4-retire-pack-level` and the Core item, plus the Wayfinder note for the Navigator (design §9, §14.6).

## Definition of Done

- ADR-0095 exists and every listed record carries its note.
- No current doc presents a pack level as a tier (the docs grep of design §14.2).
- Docs checks green.
- Draft issues present in `research/`.

## Risks

- Editing generated `docs/glossary/` instead of its source: edit `site/.contextive/definitions.yaml` and regenerate.

## Reviewer guidance

- Check each change against the cited design section, not against the incumbent code.
- Check that nothing reads `pack_level` for meaning, and that no test was kept by reproducing old behaviour.
- Check the hand-off note: transient-red scenarios named (WP02 to WP08), out-of-map edits listed with rationale.

## Branch Strategy

- Planning branch and final merge target: `feat/keystone-s2-levels-out` (then one pull request to `main`, which the
  Operator merges). Never commit on `main`.
- Execution worktrees are allocated per computed lane from `lanes.json`; do not pick a base branch by hand.
- Implement with: `spec-kitty agent action implement WP06 --agent claude --mission composition-without-levels-01MACFJ0`
- Every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name.
