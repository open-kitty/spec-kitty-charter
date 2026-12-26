# Mission Specification: review independence guard

**Mission Branch**: `kitty/mission-review-independence-guard-01MASTHH` (into `feat/897-review-independence-guard`)
**Created**: 2026-12-26
**Status**: Accepted design (Operator rulings of 26 Dec 2026, below)
**Input**: charter #897, "contract-packs: a built-in review-independence guard (configurable separation rule)".

## Purpose

Review independence is a governance guarantee. Spec Kitty Core hard-codes it today as
`REVIEW_NOT_INDEPENDENT`. On 26 Dec 2026 the Operator ruled that it belongs to the definition, as a declared
guard, and that Core keeps its interim check until a definition declares one. No built-in guard can express it
today (`guard.schema.json`, packs contract `0.1.0-rc.7`, has six).

This Mission adds the built-in guard `builtin:review-independent` to the packs contract. A definition states, in
the guard entry's `config`, which recorded transitions name the reviewers and the implementers, and which actor
dimensions must differ. The guard knows no lifecycle words and no methodology.

## Operator rulings (26 Dec 2026, in this session's question dialog)

1. Cloud Kitty takes #897 instead of the Custodian Lab, as a Mission, and may push and open a PR for the
   Charter Lander.
2. **Events in config.** The guard knows no lifecycle words. Config names the reviewer events, the implementer
   events and, optionally, the events that restart the history it reads.
3. **Dimensions are `role`, `profile` and `tool` only.** `model` and `session` may be added later as an additive
   widening. The foundation pack's rule, roles differ and the profile or the tool differs, is
   `separation: [[role], [profile, tool]]`.
4. **`on_indeterminate` stays the guard author's** (ADR-0054 decision 8). The ADR amendment states the risk that
   `pass` turns missing evidence into a pass.

## User scenarios

### US1 (P1): a pack declares review independence on its approving edges

A pack author writes a guard `implemented_by: builtin:review-independent` and names it on the edges that approve
work, with config:

```yaml
- ref: review-independent
  config:
    separation: [[role], [profile, tool]]
    reviewer_events: [start_review, approve]
    implementer_events: [claim, start, next]   # next: the event-less move to for_review
    since_events: [reset]
```

Acceptance:

1. **Given** that pack, **when** Charter loads it, **then** it loads and the resolved definition serves the guard
   and the entry's config.
2. **Given** an entry naming the guard with no config, or a config outside the published schema (an unknown
   dimension, an empty clause, a missing `reviewer_events`), **when** Charter loads it, **then** it is refused,
   naming the guard and the problem.
3. **Given** a guard `implemented_by: builtin:review-independent` that declares its own `config_schema`, **when**
   Charter loads it, **then** it is refused: the built-in's config schema is the contract's.
4. The same checks hold when the entry reaches the guard across packs (`<pack>::guard:<id>`, `add_guards`).

### US2 (P1): a client implements the guard from the contract alone

A client reads the published config schema and its descriptions and evaluates the guard the same way any other
client would:

- **Window.** The subject's recorded transitions (the work package's for a lifecycle edge, the Mission's for a
  step transition), after the most recent one whose event is in `since_events`, or all of them when there is none
  or `since_events` is absent. The guarded transition itself is in the window.
- **Reviewers** are the actors of the window's transitions whose event is in `reviewer_events`; **implementers**
  are those whose event is in `implementer_events`.
- **Pass** when every reviewer is separated from every implementer: for each clause of `separation`, at least one
  of its dimensions is recorded on both actors with different values. A dimension missing on either actor never
  counts as differing. Dimensions are the values recorded on the actor, never inferred from the event.
- **Fail** when some reviewer and implementer are not separated. A hand-off (A claims, B starts, B reviews) fails,
  because B is both.
- **Could not evaluate (2)** when there is no reviewer or no implementer in the window, or the history cannot be
  read. `on_indeterminate` and the entry's `blocking` apply as for any guard.
- Identities are compared as recorded; the guard verifies no identity (Wayfinder, "What an assurance claim
  establishes"). An act not recorded as a transition is invisible to it.

## Requirements

### Functional Requirements

| ID | Requirement |
|---|---|
| FR-001 | `guard.schema.json`'s closed `builtin:` list gains `review-independent`; the service's `BuiltinGuard` gains it. |
| FR-002 | The packs contract publishes `interfaces/builtin-review-independent.config.schema.json`: the config's shape and, in its descriptions, the evaluation in US2. |
| FR-003 | Charter checks an entry's config for this built-in against the published schema, at load and at composition, from the same bundled file (no Java copy of the rule). |
| FR-004 | A guard implemented by this built-in that declares `config_schema` is refused at load. |
| FR-005 | The charter contract's `MissionGuard.configSchema` and `MissionGuardEntry.config` descriptions say where a built-in's config schema comes from; a `changes/` fragment records it. |
| FR-006 | ADR-0054 gains an amendment (accepted by the Operator, 26 Dec 2026) that adds the id, the contract-owned config schema, the evaluation, and the `on_indeterminate` risk. |
| FR-007 | Charter's example pack carries the guard and an entry with config (canonical shape), so the whole-pack round trip covers it. |
| FR-008 | The packs CHANGELOG records the change under `0.1.0-SNAPSHOT`, with a `### Breaking` line for readers with a closed list of built-in ids (precedent: `event_registry`, rc.6). |

## Out of scope

- Putting the guard on Open Packs' edges (open-packs #531) and retiring Core's interim check (core #8538).
- Regenerating any charter copy (on hold).
- Releasing: a GitHub release only, on the Operator's go.

## Success criteria

- `./gradlew verifyAll` passes on Java 25, the whole-pack round trip included.
- Every US1 acceptance scenario has a test that would fail without the change.
