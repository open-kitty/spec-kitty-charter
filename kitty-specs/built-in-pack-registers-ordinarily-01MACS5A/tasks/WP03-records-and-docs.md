---
work_package_id: WP03
title: Records and docs
dependencies:
- WP01
- WP02
requirement_refs:
- FR-010
- FR-011
- NFR-005
- SC-005
planning_base_branch: feat/keystone-s1-retire-level-guard
merge_target_branch: feat/keystone-s1-retire-level-guard
branch_strategy: Planning artifacts for this mission were generated on feat/keystone-s1-retire-level-guard. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/keystone-s1-retire-level-guard unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-built-in-pack-registers-ordinarily-01MACS5A
base_commit: 27c0d8e05e136fc2b80414fe3550440c92ce8101
created_at: '2026-12-21T21:01:23.575423+00:00'
subtasks:
- T012
- T013
- T014
- T015
phase: Phase 3 - Records
agent: claude
history:
- at: '2026-12-21T18:00:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: curator-carla
authoritative_surface: docs/
create_intent:
- docs/adr/0094-the-pack-level-decides-no-write-registration-or-read.md
- docs/changelog/2026-12-21-the-pack-level-decides-no-write-registration-or-read.md
execution_mode: code_change
model: ''
owned_files:
- docs/adr/0094-the-pack-level-decides-no-write-registration-or-read.md
- docs/adr/0065-pack-registration-replaces-the-whole-pack.md
- docs/adr/0081-pack-uninstall-and-the-version-order.md
- docs/adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version.md
- docs/architecture/composition-and-activation-rules.md
- docs/guides/run-the-service.md
- docs/guides/compose-packs.md
- docs/development/http-status-codes.md
- docs/changelog/2026-12-21-the-pack-level-decides-no-write-registration-or-read.md
- docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md
role: curator
tags: []
task_type: implement
---

# Work Package Prompt: WP03: Records and docs

## Do This First: Load Agent Profile

Use the `/spk-charter-profile-load` skill to load the agent profile in the frontmatter, and behave according to its
guidance before parsing the rest of this prompt.

- **Profile**: `curator-carla`; **Role**: `curator`; **Agent/tool**: `claude`

---

## Objective

Record the retirement and correct every record that says a pack is read-only or unregistrable by its level. No
behaviour changes.

## Context

- **Spec:** FR-010, FR-011; SC-005. **Design:** §0 (cite each ruling as given), §5, §8, §9, §11.
- **Read WP01 and WP02's final contract text first.** The records quote it.
- **Wording (R8.3):** "the foundation packs", ordinary packs published and recommended for initial provisioning. No
  "built-in registration", no "bundled location". "A pack that declares `pack_level: built-in`" only for the removed
  code.

## Subtasks

### T012: ADR-0094

- Confirm 0094 is free against `main` and the open PRs; if taken, take the next free number and fix every reference
  in this Mission (S2's ADR then moves accordingly; tell the coordinator).
- Front matter as ADR-0093's. Status: Accepted; the ruled points R1 and R4 to R8 quoted, the Operator's direction
  verbatim with its Wayfinder sources; R2 and R3 labelled as Charter's readings; DC1 to DC12 with their answers and
  Decision Moments, as open review items; the supersession of `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and G1 acknowledged by
  the Operator (DC11).
- Decision, Open (the Charter-mediated read-only offering, DC7 (d); the level's remaining uses, S2), Consequences,
  Alternatives (widening the level, not taken; a non-level read-only marker), References. State DC4's question (design
  §5.1).

### T013: notes and G1

- ADR-0065: `decision_status`, a dated note, an inline note on D3 (design §8.2).
- ADR-0081: `decision_status`, a note on D8 (drop "a built-in pack"; the domain-link fix).
- ADR-0093: a note on decision 7; decision 1's "Proving that is #773" re-pointed to Wayfinder's open-decisions entry.
- `composition-and-activation-rules.md`: G1 (`:567-571`) and its row (`:1622`) marked superseded.

### T014: guides, status codes, changelog

- `run-the-service.md:182-189` and `:470-472`: register the foundation packs, in dependency order, as ordinary packs;
  placing files stays supported (ADR-0086); no special semantics.
- `compose-packs.md:253-262`, `:376`, `:435`, `:449`: the level rule goes; the location rule stays.
- `http-status-codes.md:79`: the level clauses go.
- The release changelog entry; it says the 2026-12-20 entry's rule no longer holds.
- Run the docs checks: `check_docs.py`, markdownlint-cli2, cspell.

### T015: Keystone §15 and the Wayfinder note

- §15: a dated line that S1 is done; under "Still waiting", "#773" re-pointed; the read-only offering lifecycle; #773's
  questions 4 and 5.
- A note for the dispatcher, in the PR description (not a file): the reconciliation of ADR-0065 D3, #773 and
  #818 is done; the read-only offering lifecycle stays open.

## Definition of Done

- SC-005 holds by grep over `docs/` and `contracts/` (dated history excepted); the docs checks pass.
- Each subtask is recorded with `spec-kitty agent tasks mark-status <Txxx> --status done`.

## Branch Strategy

- **Planning branch** and **final merge target:** `feat/keystone-s1-retire-level-guard`.
- Run `spec-kitty agent action implement WP03 --agent <name> --mission built-in-pack-registers-ordinarily-01MACS5A`.
