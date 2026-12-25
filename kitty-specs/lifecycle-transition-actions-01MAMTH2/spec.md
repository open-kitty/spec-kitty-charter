# Mission Specification: Lifecycle transition actions

**Mission Branch**: `kitty/mission-lifecycle-transition-actions-01MAMTH2`
**Created**: 2026-12-24
**Status**: Draft
**Input**: Commission from the Custodian Lab dispatcher, 24 December 2026, relaying the Operator's rulings of that day:
"New Charter Mission, next RC" (build lifecycle transition actions and release them in Charter rc.11), and "land" is
the action of the lifecycle transition `approved -> done`, performed by Core. The Operator's rulings in this Mission's
session question dialog, 24 December 2026:

- ADR-0096: "Accept" as drafted, the `run` kind and `action/1` included.
- The executor action list: "Contract list" (ADR-0096 open question 1, option a).
- Emit scope: "Build registry": this Mission also builds ADR-0051's event registry kind.

Decisions: [ADR-0050](../../docs/adr/0050-mission-types-and-lifecycles-as-declared-state-machines.md) decisions 15 and
16 (for `on_transition` on a lifecycle transition), as amended by
[ADR-0053](../../docs/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions.md) decision 17;
[ADR-0051](../../docs/adr/0051-event-registry-a-thin-provider-neutral-consistency-check.md) (the event registry);
[ADR-0096](../../docs/adr/0096-lifecycle-transitions-carry-actions-and-an-executor-may-provide-one.md) (all of it).
All are Accepted; this Mission builds them and decides nothing they leave open.

Related issues: [#434](https://github.com/open-kitty/spec-kitty-charter/issues/434) (its remaining action-point part,
for lifecycle `on_transition` only), [#157](https://github.com/open-kitty/spec-kitty-charter/issues/157) (trust, not
built here).

## Intent Summary

- **Primary actor:** a pack author who writes a work-package lifecycle. The consumer is a governed executor, today
  Spec Kitty Core (its work-package execution rebuild), which obtains the resolved definition from Charter.
- **Trigger:** the author wants a lifecycle transition to say what taking it entails: landing the work
  (`approved -> done` lands), announcing an event, or running a check-free pack script.
- **Outcome:** a lifecycle transition may carry `on_transition`, an ordered list of actions, each one of `emit`, `run`
  or `executor_action`. Charter validates every action under the pack's closure, refuses an executor action id the
  contract does not list with `executor_action_undeclared`, and serves the actions on each expanded edge of the
  resolved mission-type read, covered by its ETag. A pack may declare an event registry that `emit` resolves against.
- **Rules that always hold:**
  - A transition without `on_transition` has no actions; the served `actions` is empty.
  - The executor action ids are a closed list versioned with the contract. The first list is `land`.
  - Charter never runs an action, evaluates an asset or sends an event.
- **Boundary:** Charter is the definition and validation authority only; the executor performs every action
  (ADR-0050 decision 2). No execution semantics are built.

## Domain Language

| Term | Meaning | Avoid |
|---|---|---|
| action | One entry of `on_transition`: an `emit`, a `run` or an `executor_action` (ADR-0096 decision 1) | "hook", "handler" |
| action point | Where actions attach; here only a lifecycle transition's `on_transition` (ADR-0050 decision 15) | "trigger" |
| executor action | An action the executor performs with its own code, named by an id from the contract's closed list (ADR-0096 decision 3) | "builtin action", "capability" in field names |
| event registry | A pack artifact listing event types under namespaces it claims (ADR-0051) | "event catalog" |

## User Scenarios & Testing *(mandatory)*

### User Story 1: the software-development lifecycle says that `approved -> done` lands (Priority: P1)

A pack author adds `on_transition: [{executor_action: land}]` to the lifecycle edge `approved -> done`. Charter accepts
the pack, reads it back unchanged, and serves the action on that edge of the resolved mission-type read.

**Why this priority**: it is the need of the commission; without it a landed work package stays `approved`.

**Independent Test**: register an example pack whose lifecycle declares the action; the round trip preserves it, and
the pack read and the activation read serve `actions: [{kind: executor_action, executorAction: land, ...}]` on that edge.

**Acceptance Scenarios**:

1. **Given** a lifecycle whose `approved -> done` carries `on_transition: [{executor_action: land}]`, **When** its pack
   is registered, **Then** it is accepted and the whole-pack round trip preserves the action.
2. **Given** a dedicated fixture pack whose only action is that one, read through the resolved mission-type read,
   **When** the edge `approved -> done` is read,
   **Then** it carries one action of kind `executor_action` with id `land` and its source lifecycle and pack; every
   other edge carries `actions: []`.
3. **Given** a lifecycle edge with `from: "*"` and an action, **When** it is read, **Then** every expanded edge carries
   the action.

### User Story 2: Charter refuses an executor action it does not list (Priority: P1)

**Independent Test**: a pack naming `executor_action: deploy` is refused at registration and by `pack-doctor` with the
violation `executor_action_undeclared`, naming the lifecycle, the edge and the id; nothing is stored.

**Acceptance Scenarios**:

1. **Given** a lifecycle naming `executor_action: deploy`, **When** it is registered, **Then** it is refused with
   `executor_action_undeclared`.
2. **Given** an action entry with two kind keys, or none, **When** it is loaded, **Then** it is refused as a schema error.

### User Story 3: a transition emits an event that a registry declares (Priority: P2)

**Independent Test**: a pack with an event registry claiming namespace `org.example.review` and a lifecycle edge
emitting `org.example.review.requested` is accepted; the same edge emitting an event no registry in the closure lists is
refused.

**Acceptance Scenarios**:

1. **Given** an emit whose event is listed by a registry in the pack's `depends_on` closure, **When** registered,
   **Then** accepted, and the served action carries the event.
2. **Given** an emit no registry of the closure lists, **When** registered, **Then** refused with the violation `event_unresolved` (ADR-0051
   decision 9).
3. **Given** two registries of one compose claiming overlapping namespaces, **When** registered or activated
   together, **Then** refused with the violation `event_namespace_overlap` (ADR-0051 decisions 6 and 7).

### User Story 4: a transition runs a pack code asset (Priority: P2)

**Acceptance Scenarios**:

1. **Given** `run: {asset: asset:notify}` where the asset declares an `executable` block, **When** registered,
   **Then** accepted, and the served action names the asset and its pack.
2. **Given** `run` naming an asset that is missing, or declares no `executable` block, **When** registered, **Then**
   refused: `artifact_schema_error` in the same pack, `pack_reference_artifact_missing` across packs.

### User Story 5: the executor sees a changed action (Priority: P1)

**Acceptance Scenarios**:

1. **Given** a client holds the ETag of a resolved read, **When** an action on one edge changes and the pack is
   re-registered, **Then** the read answers a new ETag and `If-None-Match` with the old tag answers 200.

### Edge Cases

- `config` on an action is an open object and round-trips as written.
- An action list is ordered; the served order is the authored order.
- A step enhancement or a mission type's `add_guards` cannot add actions (ADR-0096 decision 7): the fields are refused
  by the closed schemas as today.

## Requirements *(mandatory)*

### Functional Requirements

| ID | Requirement | Status |
|---|---|---|
| FR-001 | `lifecycle.schema.json` `Transition` gains optional `on_transition`: a non-empty ordered list of actions, each with exactly one of `emit`, `run`, `executor_action` (ADR-0096 d1–d3) | Proposed |
| FR-002 | `executor_action` ids are a closed list in the packs contract (`lifecycle.schema.json`), served as the charter contract's enum, first `land`; an id outside it is refused at load, before a whole-pack write and by `pack-doctor`, with violation `executor_action_undeclared` (ADR-0096 d4) | Proposed |
| FR-003 | `run.asset` resolves in the pack's `depends_on` closure to an asset with an `executable` block; otherwise refused with the guard reference refusals (ADR-0096 d2, d6) | Proposed |
| FR-004 | An `event_registry` kind is registered within the whole pack, stored, round-tripped and read at `/packs/{packId}/artifacts/event_registry/{id}` (ADR-0051 d4; the per-kind PUT not built, Operator 24 Dec); a namespace is claimed by one registry per compose, overlap refused (ADR-0051 d1–d8, d10, d13) | Proposed |
| FR-005 | An `emit` must resolve against a registry in the pack's `depends_on` closure, otherwise `event_unresolved` (ADR-0051 d9); both authoring forms kept as written, the resolved definition serving `{namespace, type}` from the matching entry, the joined form documented and discouraged (Operator 25 Dec; ADR-0051 Amendment 2026-12-25) | Proposed |
| FR-006 | `MissionLifecycleTransition` gains required `actions` (empty when none), each served with kind, operand, `config` and source, on every expanded edge, in authored order (ADR-0096 d5) | Proposed |
| FR-007 | The resolved mission-type read's ETag covers the actions (ADR-0096 d5) | Proposed |
| FR-008 | The contract CHANGELOG records the change under `### Breaking` (a closed served shape gains a required field) | Proposed |
| FR-010 | A guard's or a `run`'s `<pack>::asset:<id>` resolves through the referring pack's `depends_on` closure (ADR-0054 d11; Operator 24 Dec, "Include guards") | Proposed |
| FR-009 | Qualification through the running service jar and the generated client, as #871 did, covering US1, US2 and US5 | Proposed |

### Non-Functional Requirements

| ID | Requirement | Status |
|---|---|---|
| NFR-001 | Whole-pack round trip over charter's example packs stays lossless with the new fields (ADR-0070, ADR-0036) | Proposed |
| NFR-002 | `./gradlew verifyAll` green on Java 25 with strict dependency verification; no new dependency | Proposed |

### Constraints

| ID | Constraint | Status |
|---|---|---|
| C-001 | Charter builds no execution semantics: it does not run actions, send events or evaluate assets | Proposed |
| C-002 | Only the canonical shape in tests and examples; old shapes only in error-handling tests | Proposed |
| C-003 | `on_enter`, `on_exit`, step-transition actions and enhancement-added actions are not built | Proposed |

## Success Criteria *(mandatory)*

- SC-001: a definition read through the running service tells Core that `approved -> done` performs `land`.
- SC-002: every refusal of US2–US4 answers its named code with the location, and stores nothing.
- SC-003: a changed action changes the resolved read's ETag.

## Assumptions

- The resolved read shape is #859's (`getEffectiveMissionType` and the pack read).
- Open Packs' foundation lifecycle gains the `land` action in Open Packs, filed there as a draft issue.
