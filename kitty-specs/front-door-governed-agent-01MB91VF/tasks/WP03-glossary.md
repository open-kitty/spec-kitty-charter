---
work_package_id: WP03
title: Glossary
dependencies:
- WP02
requirement_refs:
- FR-012
planning_base_branch: mission/front-door-governed-agent
merge_target_branch: mission/front-door-governed-agent
branch_strategy: Planning artifacts for this mission were generated on mission/front-door-governed-agent. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into mission/front-door-governed-agent unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-front-door-governed-agent-01MB91VF
base_commit: 5440bef163cfdea9378321a5d1d233d78a3be339
created_at: '2027-01-01T18:41:04.072677+00:00'
subtasks:
- T012
- T013
- T014
phase: Phase 3 - Glossary
history:
- at: '2027-01-01T17:30:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: ''
authoritative_surface: site/.contextive/
create_intent: []
execution_mode: code_change
model: ''
owned_files:
- site/.contextive/definitions.yaml
- docs/glossary/**
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP03 - Glossary

## Do This First: Load Agent Profile

Load an agent profile for the role below and behave according to its guidance before parsing the rest of this prompt.

- **Role**: `implementer`
- **Profile override**: `` (empty means: select from the role)
- **Agent/tool**: `claude`

---

## IMPORTANT: Review Feedback

- **Has review feedback?**: check `review_ref` in `spec-kitty agent tasks status`.
- **You must address all feedback** before your work is complete.
- **Report progress** with `spec-kitty agent tasks add-history <WPID> --note "..."`.

---

## Review Feedback

*[If this WP was returned from review, the reviewer feedback reference appears in the status event log.]*

---

## Markdown Formatting

Wrap HTML/XML tags in backticks. Use language identifiers in code blocks.

---

## Objectives & Success Criteria

- `site/.contextive/definitions.yaml` no longer names `built-in` as Open Packs' current aggregator (it is `general-purpose` since v0.4.0); `built-in` as a retired `pack_level` label stays.
- Canonical entries for Activation, Selection, Registration, Mission and Charter (the service, as against a project's charter).
- `docs/glossary/` rebuilt by the pinned toolkit; `check_docs.py terms` passes (FR-012).

## Context & Constraints

- `docs/guides/docsite.md` "Glossary": edit the source only, rebuild, commit source and pages together; no aliases (an alias becomes an `avoid` rule).
- Wayfinder's domain terms for Mission (an arrangement that coordinates an Undertaking) and the Charter domain; the README's usage.

## Branch Strategy

- **Strategy**: {{branch_strategy}}
- **Planning base branch**: {{planning_base_branch}}
- **Merge target branch**: {{merge_target_branch}}

> These fields are filled at finalization (with Spec Kitty: `spec-kitty agent mission finalize-tasks`).
> Do NOT change them by hand.

Start this work package with `spec-kitty agent action implement WP03 --agent <name> --mission front-door-governed-agent-01MB91VF`.

## Subtasks & Detailed Guidance

### Subtask T012 - The aggregator's name

- **Steps**: fix the definitions of Activation preset, Foundation pack, Technology pack, Fallback profile and the retired Settler entry where they name `built-in` as the aggregator.

### Subtask T013 - Five terms

- **Steps**: add Activation and Selection (Charter context), Registration, Mission, and Charter (the service) with `meta.status: canonical`; each definition short, consistent with the README and guides.

### Subtask T014 - Rebuild

- **Steps**: `(cd site && npm ci && npm run build)` with a `read:packages` token as `docsite.md` shows; `python3 scripts/docs/check_docs.py terms`; commit source and pages together.

## Test Strategy (required)

- Docs-only: evidence is the site build and `check_docs.py terms`.

## Risks & Mitigations

- The build needs the contract bundle (`./gradlew :contracts:bundleContract`) and a packages token.

## Review Guidance

- Read the five new definitions against Wayfinder and the README.
