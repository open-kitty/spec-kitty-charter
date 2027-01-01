<!-- spec-kitty:orientation -->
**Spec Kitty v4.0.0** - project: spec-kitty-charter (healthy)

Two usage patterns:
- **Full mission** (spec -> plan -> tasks -> implement -> review -> merge):
  trigger: "spec out", "create a mission", "write a spec", "plan this"
  -> run `/spec-kitty.specify` (slash-command agents), `$spec-kitty-specify` (codex), `/skill:spec-kitty-specify` (pi) or `/spec-kitty-specify` (antigravity, devin, letta, vibe)
- **Lightweight dispatch** (ad-hoc fix, question, or advice - no mission created):
  trigger: "hey spec kitty", "use spec kitty to", "spec kitty <anything>"
  -> **ALWAYS run `spec-kitty dispatch "<request verbatim>"` - do NOT answer directly.**
  If you work under a named profile, record it:
  `spec-kitty dispatch "<request verbatim>" --profile <profile-id>`
  Reason: `spec-kitty dispatch` opens and records the Op (a stated profile is
  recorded unverified). Skipping it leaves the work untracked.
  After finishing the work, close the Op with the command printed in the capsule
  (`spec-kitty profile-invocation complete --invocation-id <id> --outcome <done|failed|abandoned>`).
<!-- /spec-kitty:orientation -->

## Entering work

On entering new work here, use Open Packs' foundation procedure
[`orient-on-entering-work`](https://github.com/open-kitty/open-packs/blob/71814e0f1eb17c7c8dcbc2da14cd74ab1759f125/packs/foundation/procedures/orient-on-entering-work.procedure.yaml)
in proportion to the risk of the work; it is available guidance, not a gate.
Without web access, read it from a clone of open-kitty/open-packs that holds
`71814e0` (fetch that commit into a shallow clone), with
`git show 71814e0:packs/foundation/procedures/orient-on-entering-work.procedure.yaml`.

When a choice needs the Operator, put it as the escalation step of Open Packs' foundation tactic
[`autonomous-operation-protocol`](https://github.com/open-kitty/open-packs/blob/9e754b158e816c3f21d59826dfa74ecc48af4667/packs/foundation/tactics/autonomous-operation-protocol.tactic.yaml) asks: problem first.

## Consulting Charter

When your client is connected to a Charter service over MCP (server `charter`,
[how to connect](docs/guides/connect-an-agent-over-mcp.md)), ask it at the start of a task: `get_guidance` with
`activation: spec-kitty-charter`, plus `missionType`, `step` and `agentProfile` when the task has them. Read an item's
text with `read_item`. Only an item in state `active` binds. This file and `.kittify/charter/charter.md` come first.
Without a connection, carry on; it is not a gate.

`spec-kitty` itself is not connected to Charter here, and it ships no Mission Type. This project's Mission Types
(`software-dev`, `plan`, `research`, `documentation`) are supplied from Open Packs v0.8.1 in `.kittify/mission-types/`;
to change one, follow the [upgrade guide](https://open-kitty.github.io/spec-kitty/guides/how-to/installation/upgrade-to-4-0/).

Before a decision that reaches other repositories, such as a contract they consume, read the intended architecture in
[open-kitty/wayfinder](https://github.com/open-kitty/wayfinder/blob/main/docs/README.md). Accepted ADRs there, and pages the
Architect approved, are ratified; drafts are candidates, and research is evidence.

## Model rules for agents (operator, 2026-11-10)

Read `.kittify/charter/charter.md` before planning. Two rules from it that sessions have missed:

- **The charter's model is canonical.** When a shape changes, define the rationalized shape and
  replace the old one outright: no deprecation window, no legacy reader beside the new one, no
  "core first" ordering. `open-kitty/open-packs` follows the model; core aligns later through the
  generated client.
- **Tests and examples use only the canonical shape**, except tests of error handling (an invalid
  pack or invalid content). Update fixtures, example packs and contract examples with the model;
  never exclude a field from a parity or round-trip check to make a test pass.

## Issue rules for agents (operator, 2026-11-11)

Read `docs/development/issue-tracker.md` before you file or close an issue. In short:

- Handle every review finding when the work lands (`charter.md`, "How work lands"): fix a HIGH
  before the merge; fix a MEDIUM and fold a LOW or NIT too. Defer a finding below HIGH only when
  the size of its fix warrants it: file a MEDIUM with the `follow-up` label, record a LOW or NIT
  under "Not done". Escalate a finding that needs an operator decision. Only the operator accepts a
  deviation. File an issue only for a deferred MEDIUM, a defect outside the Mission's domain
  (boy-scout rule), or when the operator asks.
- At every closeout and landing, close the issues the work delivered (`Closes #N`, or close them
  with evidence) and tick the parent epic.
- Pack content goes to `open-kitty/open-packs`; core work goes to core's tracker,
  `open-kitty/spec-kitty` (operator, 2026-12-19; #361).

## Orchestration rules for agents (operator, 2026-11-25)

- No reviewer sessions: the runner runs its own adversarial review with in-session subagents, sized
  to the change's risk, handles each finding by severity and posts an "Adversarial review
  (in-session subagents)" comment that describes the review actually performed and its material
  limitations (`charter.md`, "Orchestrating cloud sessions"; "How work lands": proportionate review
  and corroboration).
  Detail: `docs/development/cloud-session-setup.md`, "Running several cloud sessions".

## Commit rules for agents (operator, 2026-11-25)

- Every commit a Claude agent session makes in this repository ends with
  `Co-Authored-By: Claude <noreply@anthropic.com>`, with no model name. No commit message or PR
  body names a model.

## Purpose before proxy (operator, 2026-12-08)

The "Purpose before proxy" directive binds all work here and wins over conflicting text. Read it in
the open-packs foundation pack, `DIRECTIVE_056` (`charter.md`, "Purpose before proxy", says where).
Integrity protections, PROJECT_002, the required CI gate and release requirements stay in force.
No separate attestation, checklist, test suite or recurring report is required merely to
demonstrate adherence.
