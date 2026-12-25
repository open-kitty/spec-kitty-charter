# Mission Specification: Applicable authority

**Mission Branch**: `kitty/mission-applicable-authority-01MAQ8MY`
**Created**: 2026-12-25
**Status**: Draft
**Input**: Commission from the Custodian Lab dispatcher, 25 December 2026, relaying the Operator: "#864 start now". The
Operator's rulings, the same day:

- In this Mission's question dialog: "Kind + consumed source". Charter declares the kind of authority a decision
  requires. An activation may name an external authority source that Core consults; Charter serves the pointer and
  neither owns nor mediates the data.
- In the dispatcher session's question dialog, relayed:
  - ADR-0097: "Accept as drafted."
  - Undertaking cancellation: "Fixed: always the operator role."
  - The pointer: "On the activation."
  - A step-level authority, and authority added by a mission type: "No to both, for now."
  - Release target: the next Charter release candidate (rc.12).

Decision: [ADR-0097](../../docs/adr/0097-a-definition-declares-the-authority-a-decision-requires-and-an-activation-may-name-its-source.md),
Accepted. This Mission builds it and decides nothing it leaves open.

Related issues: [#864](https://github.com/open-kitty/spec-kitty-charter/issues/864) (delivered),
[#882](https://github.com/open-kitty/spec-kitty-charter/issues/882) (independence stays with guards; not built here).

## Intent Summary

- **Primary actors:**
  - a pack author who writes a lifecycle;
  - a project that establishes an activation;
  - the governed executor, today Spec Kitty Core, which reads the resolved definition and the activation and checks an
    actor's authority against the named source.
- **Outcome:**
  - A lifecycle transition may declare `authority: <role-token>`, the kind of authority taking it requires. The resolved
    mission-type reads serve it on each expanded edge.
  - An activation may name `authoritySource: {uri}`. `getActivation` serves it, and its revision and ETag cover it.
- **Rules that always hold:**
  - Charter holds no holder, identity or delegation. It never fetches, resolves or checks the authority source.
  - An authority token is a role token, with the role pattern, so `generic` is refused. It names a kind.
  - A step's `role` keeps its shape. ADR-0097 decision 1 gives it its meaning; no field is added for steps.
  - Nothing a pack or an activation could say before is refused now.
- **Boundary:** Charter declares and serves. Core resolves holders, verifies, refuses and records (ADR-0097 decision 5).

## User Scenarios & Testing

### User Story 1: A lifecycle edge declares the authority it requires (Priority: P1)

A pack author writes `authority: operator` on a work package's `cancel` edge. Registration accepts it. The resolved
mission-type read serves `authority: operator` on every edge the `from` list expands to, and nothing on the edges that
declare none.

**Acceptance Scenarios:**

1. **Given** a lifecycle whose `cancel` edge, `from: '*'`, declares `authority: operator`, **when** the pack is
   registered and its mission type is read resolved, **then** each expanded `cancel` edge has `authority` `operator`,
   and the other edges have no `authority` member.
2. **Given** an edge with `authority: generic`, **when** the pack is registered, **then** it is refused `422
   validation_failed` with the schema violation of the role pattern.
3. **Given** an edge whose `authority` changes, **when** the resolved read is repeated with the earlier `ETag`, **then**
   the answer is `200` with a new `ETag`.
4. **Given** pack-doctor, **when** it checks the same packs, **then** it answers as the registration does.

### User Story 2: An activation names its authority source (Priority: P1)

A project creates an activation with `authoritySource: {uri: "https://directory.example/governance"}`. The activation
reads serve it, the revision changes when it changes, and Charter never contacts the URI.

**Acceptance Scenarios:**

1. **Given** a create or replace with `authoritySource`, **when** the activation is read, **then** `authoritySource` is
   served as written, and the revision and ETag cover it.
2. **Given** an activation without `authoritySource`, **when** it is read, **then** the member is absent, and its
   revision is the one it had before this Mission.
3. **Given** an `authoritySource` with no `uri`, an empty `uri`, a `uri` that is not an absolute URI, or another member,
   **when** it is written, **then** it is refused, as any other invalid activation document is.

### User Story 3: Core is told what the declarations mean (Priority: P2)

The contract's descriptions and the docs say what Core does with an edge's `authority`, a step's `role` and the
activation's `authoritySource`: ADR-0097 decision 5, D7's rows, and the fixed `operator` authority for cancelling an
undertaking.

## Requirements

### Functional Requirements

- **FR-001:** `lifecycle.schema.json` `Transition` takes an optional `authority`, with the constraints of
  `mission-type.schema.json` `Step.role`: a local `RoleToken` definition, since packs schemas are self-contained, and a
  test that keeps the two equal.
- **FR-002:** The lifecycle load carries `authority` onto every edge a `"*"` or list `from` expands to.
- **FR-003:** The resolved mission-type reads serve `MissionLifecycleTransition.authority`, absent when none is
  declared. The read's ETag covers it.
- **FR-004:** `ActivationConfig` (the canonical JSON Schema and the contract schema) takes an optional
  `authoritySource: {uri}`. The `uri` is an absolute URI, at most 2048 characters, with no other member.
- **FR-005:** The activation's canonical document, its revision and its ETag carry `authoritySource`. An activation
  without it keeps its revision unchanged.
- **FR-006:** `getActivation` serves `authoritySource`, absent when none is named; `listActivations` does not.
- **FR-007:** Charter never dereferences `authoritySource.uri`.
- **FR-008:** The contract and packs changelogs record the change: a packs minor (additive), and a charter minor with
  `### Breaking` entries for the new response members.
- **FR-009:** The docs record it: the lifecycle and activation schema pages, the service-contract rows, and ADR-0097's
  built amendment.

### Key Entities

- **Authority kind:** a role token on a lifecycle edge, or a step's `role`, naming the kind of authority taking it
  requires.
- **Authority source:** an identifier on an activation, naming where holders and delegations are found.

## Success Criteria

- **SC-001:** Each acceptance scenario has a test, and runs through the running service in the qualification.
- **SC-002:** A pack and an activation written before this Mission read and fingerprint unchanged.
- **SC-003:** `./gradlew verifyAll` passes.

## Assumptions

- No new refusal code: an invalid `authority` is the existing schema violation, and an invalid `authoritySource` the
  existing invalid-activation refusal (ADR-0097, "Dedicated violation codes ... Dropped").
- The Open Packs change (the foundation `cancel` edge declares `authority: operator`) is filed through the dispatcher
  after the release, for S4, and is not part of this Mission.
