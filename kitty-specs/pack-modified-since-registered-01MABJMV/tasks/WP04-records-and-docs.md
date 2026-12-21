---
work_package_id: WP04
title: Records and docs
dependencies:
- WP01
- WP02
- WP03
requirement_refs:
- FR-010
- FR-011
- FR-012
- NFR-005
- SC-004
planning_base_branch: feat/pack-modified-since-registered
merge_target_branch: feat/pack-modified-since-registered
branch_strategy: Planning artifacts for this mission were generated on feat/pack-modified-since-registered. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/pack-modified-since-registered unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-pack-modified-since-registered-01MABJMV
base_commit: d1025382fd24c6f6347007abd0b6cf45f4275218
created_at: '2026-12-21T10:02:39.720637+00:00'
subtasks:
- T018
- T019
- T020
- T021
phase: Phase 3 - Records
agent: claude
history:
- at: '2026-12-21T06:40:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: curator-carla
authoritative_surface: docs/
create_intent:
- docs/adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version.md
- docs/changelog/2026-12-21-a-pack-modified-since-registered-says-so.md
execution_mode: code_change
model: ''
owned_files:
- docs/adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version.md
- docs/adr/0081-pack-uninstall-and-the-version-order.md
- docs/adr/0065-pack-registration-replaces-the-whole-pack.md
- docs/adr/0012-pack-mutability-policy.md
- service/packs/src/main/java/ai/speckitty/charter/packs/domain/MutabilityLevel.java
- docs/conformance/divergence-register.md
- docs/conformance/divergences.yaml
- docs/guides/compose-packs.md
- docs/architecture/composition-and-activation-rules.md
- docs/changelog/2026-12-21-a-pack-modified-since-registered-says-so.md
role: curator
tags: []
task_type: implement
---

# Work Package Prompt: WP04: Records and docs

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

Record the change and correct the records:

- ADR-0093, plus amendment notes in ADR-0081 and ADR-0065, including the supersession of
  `DM-01M6TQ62HXYF362GAFS2BZ3PGF`;
- the gap 6 records, in ADR-0012 and the `MutabilityLevel` javadoc;
- DIV-602, the guides and the changelog.

No behaviour changes. The `MutabilityLevel` edit is javadoc only.

## Context

- **Spec:** FR-010 to FR-012; SC-004.
- **Design:** §8 (the ADR, its planned Status text, the notes, gap 6, the docs), §11 (the Operator's answers), and §9.
- **Source attribution, used verbatim:**
  - The Architect's ruling: "Accept, implement now", 2026-12-21, given in question dialogs in the Custodian Lab
    dispatcher session and relayed by the dispatcher.
  - The Operator's approval: "Approve all as recommended", and for the `DELETE`s "200 with notices, reverse DM",
    2026-12-21, in the same session, relayed by the dispatcher. Decision Moments `01MABM210RS73KMXRTFBG8JY6W` and
    `01MABM251HFXPH9D0TXGB7YQA1`.
- **Read WP01 to WP03's final contract text first.** The records quote it.

## Subtasks

### T018: ADR-0093

- Confirm 0093 is free against `main` and the open PRs. If it is taken, take the next free number, and fix every
  reference in this Mission.
- Use the ADR-0092 front matter style. `decision_status: Accepted`, `decision_date: '2026-12-21'`, and `related`
  lists 0081, 0065, 0012, 0030 and 0022.
- **Status:** the planned text in design §8.1, verbatim in substance:
  - R1 to R5 ruled by the Architect;
  - DC1 to DC7 approved by the Operator and listed as open review items for the pre-merge review, as in ADR-0081's
    precedent;
  - decision 6 supersedes `DM-01M6TQ62HXYF362GAFS2BZ3PGF`.
- **Decisions 1 to 7** as in design §8.1, then Context, Consequences (positive, negative, risks), Alternatives (design
  §10) and References.

### T019: the amendment notes

- **ADR-0081:** an "Amendment 2026-12-21 (ADR-0093)" section for D2 (the restore at the stored version) and D9 (the
  history also records the registered baseline). Update `decision_status`, `updated` and `related`.
- **ADR-0065:** the same, for D9 and for D4. The D4 note covers:
  - the `DELETE`s answer `200 PackContentRemoved`;
  - "does not consult activations" now reads "names the activations it affects; never refuses or changes one";
  - the supersession line from design §8.2.

### T020: gap 6

- ADR-0012 decision 1: the italic annotation from design §8.3, under the table, beside the existing ADR-0030 note.
- `MutabilityLevel` javadoc (`:10-20`): rewrite the first table so that `deactivate` is `yes` for `extendable`. Add one
  sentence: ADR-0012 decision 1's column is superseded by ADR-0030 decision 1, and only a `locked` or required target
  refuses deactivation (W25). The second table and the code are unchanged.

### T021: DIV-602, the guides and the changelog

- `divergence-register.md` and its twin `divergences.yaml` (`DivergenceRegisterTest`), DIV-602:
  - a re-send after a per-artifact `PUT` is now a restore (`replaced`);
  - add the registration state;
  - update the evidence list (the new scenarios).
- `docs/guides/compose-packs.md` and `docs/architecture/composition-and-activation-rules.md`: a short note on the
  registration state, the restore and the notices on granular writes.
- `docs/changelog/2026-12-21-a-pack-modified-since-registered-says-so.md`, in the style of its neighbours. It states
  that the change ships in one Charter release after rc.7, with nothing for Core or Open Packs to change (NFR-005).

## Branch Strategy

- **Planning branch:** `feat/pack-modified-since-registered`. **Final merge target:**
  `feat/pack-modified-since-registered`. The branch then goes to `main` in one PR, which the Operator merges.
- **Where to work:** the execution worktree is allocated per computed lane from `lanes.json`. Run `spec-kitty agent
  action implement <WP> --agent claude` and work where it puts you.
- **Commits:** every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>` and names no model. Never push
  to `main`.

## Definition of Done

- The docs checks pass: `check_docs.py` (all eight), markdownlint-cli2 and cspell.
- `DivergenceRegisterTest` passes.
- `./gradlew :packs:compileJava` passes (javadoc only).
- No record in the repository still says the history serves "label reuse only", or that `extendable` cannot be
  deactivated (SC-004). Check with a grep.
- Every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>`.

## Risks and reviewer guidance

- Attribution must be exact. Separate what the Architect ruled from what the Operator approved.
