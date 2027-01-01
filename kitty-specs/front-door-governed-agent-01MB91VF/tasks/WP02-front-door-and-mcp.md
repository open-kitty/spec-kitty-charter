---
work_package_id: WP02
title: The front door and the MCP path
dependencies:
- WP01
requirement_refs:
- FR-001
- FR-002
- FR-003
- FR-004
- FR-005
- FR-006
- FR-007
- FR-011
- FR-013
- FR-014
- NFR-001
- C-002
- C-003
planning_base_branch: mission/front-door-governed-agent
merge_target_branch: mission/front-door-governed-agent
branch_strategy: Planning artifacts for this mission were generated on mission/front-door-governed-agent. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into mission/front-door-governed-agent unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-front-door-governed-agent-01MB91VF
base_commit: f6444a73981ab5b6dab36e0ded7b615b60b13c60
created_at: '2027-01-01T18:21:09.912341+00:00'
subtasks:
- T006
- T007
- T008
- T009
- T010
- T011
phase: Phase 2 - Front door
history:
- at: '2027-01-01T17:30:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: ''
authoritative_surface: docs/guides/
create_intent: []
execution_mode: code_change
model: ''
owned_files:
- README.md
- deploy/compose/compose.yaml
- docs/guides/connect-an-agent-over-mcp.md
- docs/guides/run-the-service.md
- docs/guides/run-in-a-container.md
- docs/guides/service-build.md
- docs/guides/generate-a-client.md
- docs/guides/README.md
- docs/_meta/**
role: implementer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP02 - The front door and the MCP path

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

- `connect-an-agent-over-mcp.md` alone takes a jar user from a running service to an agent that answers `list_activations`, with the token made on the page (FR-004, FR-005) and troubleshooting for `401`, `403` (`Host`), `scope_missing` and a sandbox blocking loopback (FR-006).
- Every host-side example uses `18080`; the compose example publishes `127.0.0.1:18080:8080` (FR-007).
- The key lists of `run-the-service.md`, `run-in-a-container.md` and `service-build.md` become links to the reference; "a flag is read at every request" and "the configuration root is unset" are corrected (FR-011).
- `.kittify/charter/charter.md` upgraders have a route (FR-001); release procedure step 4 names the core release (FR-002); the `v0.3.0` release page text is drafted (FR-003); the #234 narrowing is written (FR-013); the qualification tables name the 2027-01-01 walk (FR-014).
- Docs gates pass (NFR-001); docs conventions kept (C-002); the shared services untouched (C-003).

## Context & Constraints

- Spec, plan (IC-02), `research.md` (D2 to D4, D7), `research/walk-2027-01-01.md` (the refusals as the client sees them).
- Governance: `SPEC_KITTY_DOCS_CONVENTIONS`; `DIRECTIVE_037`; the repository's writing rules in `docs/` (plain, short sentences; no marketing).
- Core v4.0.0 `docs/guides/how-to/installation/upgrade-to-4-0.md` section 3 is the source for the charter.md route.
- Only key lists move to the reference; refusals, limits and behaviour stay where they are.

## Branch Strategy

- **Strategy**: {{branch_strategy}}
- **Planning base branch**: {{planning_base_branch}}
- **Merge target branch**: {{merge_target_branch}}

> These fields are filled at finalization (with Spec Kitty: `spec-kitty agent mission finalize-tasks`).
> Do NOT change them by hand.

Start this work package with `spec-kitty agent action implement WP02 --agent <name> --mission front-door-governed-agent-01MB91VF`.

## Subtasks & Detailed Guidance

### Subtask T006 - The MCP guide

- **Steps**: "Before you start": a running jar, per run-the-service. New "Make the agent's token": `openssl rand -hex 32` into `~/.config/charter/agent.token` (mode 600), the digest line `agent sha256:<digest> activation:read offering:read`, restart the jar with `CHARTER_SCOPED_TOKENS`; why only the two read scopes. "Connect" as now. New "Check the connection": `claude mcp list`, then ask the agent to call `list_activations`, and a curl of `/mcp` with the token for clients without a prompt; expected answer. New "When it does not connect": `401` (`WWW-Authenticate: Bearer`: no, wrong or expired token; the helper's path; whitespace), `403` with no `code` (the `Host` is not `localhost`, `127.0.0.1` or `[::1]`: connect by one of those; under the container profile, list the name in `charter.container.allowed-hosts`), tool error `scope_missing` naming the scope (the token's line lacks it), `read_item` with `itemRefused` (needs `offering:read`), and a client in a sandbox (connection refused or timed out while curl from a normal terminal works: allow `127.0.0.1` and the port in the sandbox). Qualification: walked 2027-01-01 with Claude Code 2.1.358, jar 0.3.0, Open Packs 0.8.1; Codex not walked.

### Subtask T007 - One host port

- **Steps**: compose `127.0.0.1:18080:8080` (and its comment); container guide host-side curls on `18080`, note that inside the container the port is `8080`; `generate-a-client.md` example `http://127.0.0.1:18080`; MCP guide drops "(the container example publishes `8080`)".

### Subtask T008 - Links to the reference

- **Steps**: `service-build.md` "Registering packs" and "Fetching toolguide guides" tables → a sentence and a link, keep the behaviour bullets; `run-in-a-container.md` "Where settings come from" keeps the file/env mechanics, links the reference for the keys; `run-the-service.md` "Other sources of a registration" table → keep (it is a how-to with the flags the step needs) and link; correct "read at every request" (read at start; restart to change) and "root unset" (the image sets it; the check refuses a root that is not an existing absolute directory).

### Subtask T009 - Upgraders and release rule

- **Steps**: README "Using it with Spec Kitty": one sentence for projects that had `.kittify/charter/charter.md`, linking run-the-service "Add your project's own pack" and core's upgrade guide section 3. `run-the-service.md` "Add your project's own pack": extend the `.kittify/charter-packs` paragraph to `charter.md`. `service-build.md` Step 4: the message names which Spec Kitty core release reads this release, from core's release notes.

### Subtask T010 - Records and drafts

- **Steps**: qualification row of run-the-service: walked 2027-01-01 with Charter 0.3.0 and Open Packs 0.8.1, record in the Mission's research; draft `kitty-specs/front-door-governed-agent-01MB91VF/release-page-v0.3.0.md` is a planning artefact written by the orchestrator, not by this WP (its `owned_files` exclude `kitty-specs/`).

### Subtask T011 - Docs gates

- **Steps**: `python3 scripts/docs/check_docs.py`, markdownlint-cli2 and cspell as `docs/guides/docsite.md` describes.

## Test Strategy (required)

- Docs-only: no test owed. Evidence: the docs gates (T011) and the walk record; `ShippedConfigurationTest` still passes after the compose change (`./gradlew :deployable:test --tests '*ShippedConfigurationTest'`).

## Risks & Mitigations

- Links to a section that another WP renames: check with `check_docs.py links`.

## Review Guidance

- Walk the MCP guide's commands mentally against the walk record; check each troubleshooting entry against a reproduced answer.
