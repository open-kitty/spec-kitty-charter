# Mission Specification: Lifecycle provision

**Mission Branch**: `kitty/mission-lifecycle-provision-01MAE74A`
**Created**: 2026-12-22
**Status**: Draft
**Input**: Operation Crossroads, Undertaking I, "Charter lifecycle provision", the Operator/Architect's disposition of
22 December 2026, relayed by the Custodian Lab dispatcher, with his rulings of the same day:

- Go: "Go", open the Mission under #434.
- Q1: "Build them, guards but no actions" (Mission-level step transitions).
- Q3: "Same RC as S1+S2 if ready".
- Q2: the terminal-state `outcome` waits for a design he writes in Wayfinder.

Issue: [#434](https://github.com/open-kitty/spec-kitty-charter/issues/434), re-scoped on 22 December 2026
([comment](https://github.com/open-kitty/spec-kitty-charter/issues/434#issuecomment-7939807852)).
Decisions: [ADR-0089](../../docs/adr/0089-the-mission-type-references-its-work-package-lifecycle.md) decisions 1–11 and
[ADR-0050](../../docs/adr/0050-mission-types-and-lifecycles-as-declared-state-machines.md) decisions 8–13, as amended.
Both are Accepted; this Mission builds them and decides nothing they leave open.

## Intent Summary

- **Primary actor:** a pack author who writes a mission type and its work-package lifecycle. The consumer is a governed
  executor, today Spec Kitty Core, which obtains the definition from Charter.
- **Trigger:** the author wants a mission type to run on a lifecycle the author defines (or reuses from another pack),
  with its own transitions, guards and completion conditions, instead of on a consumer's built-in machine.
- **Outcome:** a mission type can reference one work-package lifecycle, add guards to its transitions, and declare per
  step the moves the step performs and when the step is complete. Steps may declare Mission-level transitions with
  guards, including branches and back-edges. Charter validates all of it under the referring pack's closure. It serves
  the complete resolved definition (steps, Mission-level transitions, lifecycle, guards and their implementations,
  added guards) on the pack read and on the activation read, so the executor needs no other source.
- **Rules that always hold:**
  - A mission type without `work_package_lifecycle` has no work-package lifecycle. Charter defines no default.
  - A step without `transitions` goes to the next step in the list, and the last step goes to `end`.
  - Lifecycle state and event names are the definition's own. Charter ties them to no events vocabulary.
- **Boundary:** Charter supplies and validates definitions. It does not execute them, evaluate guards, record
  progression facts or judge completion; operational coordination does (ADR-0050 decision 2; Keystone D8).

## Domain Language

| Term | Meaning | Avoid |
|---|---|---|
| work-package lifecycle | The lifecycle a mission type references for its Work Packages (ADR-0089 decision 1) | "submachine", "lane machine" |
| move | A step's declaration that it performs the lifecycle's edges from one state to another (ADR-0089 decision 4) | "transition" for a step's declaration |
| added guard | A guard a mission type or a step enhancement adds to lifecycle edges, add-only | "override guard" |
| Mission-level transition | A step's declared transition to another step or to `end` (ADR-0050 decision 8) | "back-edge" for any transition |
| resolved definition | A mission type with its referenced lifecycle, guards and additions embedded, as served | "compiled mission" |

## User Scenarios & Testing *(mandatory)*

### User Story 1: an author binds a mission type to a work-package lifecycle (Priority: P1)

A pack author adds `work_package_lifecycle` to a mission type, naming a lifecycle in the same pack. The author declares
on the implement and review steps the moves they perform, and on the review step that it completes when every Work
Package is in a terminal-for-the-recipe state. Charter accepts the pack and reads it back unchanged.

**Why this priority**: without the reference nothing can be definition-driven (Crossroads gap G1).

**Independent Test**: register an example pack whose mission type references its lifecycle and declares moves and
`completes_when`. The registration succeeds, the whole-pack round trip preserves every field, and the pack read answers
them.

**Acceptance Scenarios**:

1. **Given** a mission type referencing lifecycle `work-package` in its own pack, with `work_package_moves` on two steps
   and `completes_when` on one, **When** its pack is registered, **Then** it is accepted and the round trip preserves
   all three fields.
2. **Given** a mission type with no `work_package_lifecycle`, **When** it is read, **Then** the answer carries no
   lifecycle; Charter supplies no default.
3. **Given** a mission type adding a guard to the lifecycle edge `in_review -> approved` with `add_guards`, **When** it
   is registered, **Then** it is accepted, and the added guard's `config` is checked against the guard's
   `config_schema`.

### User Story 2: Charter refuses an inconsistent binding (Priority: P1)

The author makes a mistake, and Charter refuses the pack, saying what is wrong and where (ADR-0089 decision 7).

**Why this priority**: an executor must be able to trust any definition Charter serves.

**Independent Test**: each planted refusal fixture is refused with its code and location, and nothing is stored.

**Acceptance Scenarios**:

1. **Given** a step declaring `work_package_moves` or `completes_when` in a mission type with no
   `work_package_lifecycle`, **When** registered, **Then** it is refused.
2. **Given** a `work_package_lifecycle` naming no lifecycle in reach, **When** registered, **Then** it is refused.
3. **Given** a move whose `from` or `to` is not a state of the lifecycle, or between which the lifecycle declares no
   edge, or a move declared twice by one step, **When** registered, **Then** it is refused.
4. **Given** a `completes_when` naming an undeclared state, or with an empty `work_packages_in`, **When** registered,
   **Then** it is refused.
5. **Given** an `add_guards` or `add_lifecycle_guards` entry on a non-state or non-edge, **When** registered or
   composed, **Then** it is refused.
6. **Given** a step enhancement with `add_lifecycle_guards` whose target step's mission type has no
   `work_package_lifecycle`, **When** the enhancement and its target are composed, **Then** it is refused there (not
   when the enhancing pack registers alone).

### User Story 3: an author declares Mission-level progression with branches and back-edges (Priority: P1)

An author of a research mission type declares on `challenge-findings` a transition back to `investigate` on an event
`more-evidence-needed`, guarded, and a transition forward to `publish-findings`. Charter accepts it. Steps that declare
nothing still run in list order.

**Why this priority**: D8's progression concern; without it every definition is a list (Crossroads gap G2). Ruled by
the Operator on 22 December 2026: "Build them, guards but no actions".

**Independent Test**: register a mission type with a back-edge and a branch; it round trips and is served with its
transitions. Planted fixtures for each refusal are refused.

**Acceptance Scenarios**:

1. **Given** a step with `transitions: [{to: investigate, event: more-evidence-needed, guard: [...]}, {to:
   publish-findings}]`, **When** registered, **Then** it is accepted and served with both transitions.
2. **Given** a step with no `transitions`, **When** served, **Then** the read states its implicit transition to the
   next step (the last to `end`), marked implicit, so that every step's outgoing transitions are explicit in the
   answer.
3. **Given** a transition to a step id the mission type does not declare (and that is not `end`), a step named `end`,
   or a transition guard that does not resolve, **When** registered, **Then** it is refused. Two transitions of one
   step on the same event are not refused: a guard-selected branch is a legitimate form (ADR-0050 decision 10).
4. **Given** an `on_demand_steps` entry with `transitions`, **When** registered, **Then** it is refused (ADR-0050
   decision 11).

### User Story 4: an author reuses another pack's lifecycle and guards (Priority: P2)

A topical pack's mission type references `foundation::lifecycle:work-package` and adds a guard from a third pack, all in
its `depends_on` closure (ADR-0089 decision 10).

**Why this priority**: reusable lifecycle definitions are preferred (Event Horizon additional disposition 1); without
this, authors copy (Crossroads gap G14).

**Independent Test**: register two packs, one depending on the other; the reference resolves, and planted cross-pack
fixtures are refused with ADR-0053 decision 7's codes.

**Acceptance Scenarios**:

1. **Given** pack B depending on pack A, and B's mission type referencing `a::lifecycle:work-package`, **When** B
   registers, **Then** the reference resolves through B's closure.
2. **Given** a lifecycle transition's guard entry `a::guard:review-approved`, **When** registered in a pack depending on
   `a`, **Then** it resolves; today it is refused.
3. **Given** an unqualified reference to another pack's lifecycle, a reference to a pack outside the closure, or to a
   missing artifact, **When** registered, **Then** it is refused with `pack_reference_unqualified`,
   `pack_reference_pack_missing` or `pack_reference_artifact_missing`.
4. **Given** a lifecycle in another pack, **When** it is resolved for the referring mission type, **Then** its own guard
   references resolve in its own pack's closure.

### User Story 5: a governed executor obtains the complete definition from Charter (Priority: P1)

A consumer reads a mission type on the pack and under an activation, and receives everything it must interpret: steps
with Mission-level transitions and guards, `work_package_moves`, `completes_when`, the resolved work-package lifecycle
(states, transitions, guards), the mission type's added guards, each guard with its implementation, and, on the
activation read, the step enhancements' added lifecycle guards in force (ADR-0089 decision 11).

**Why this priority**: the consumer contract is the commission's intended outcome (Crossroads gap G15).

**Independent Test**: through the running service and the published contract (OpenAPI and the generated client), read
three materially different definitions and compare each answer with its authored files.

**Acceptance Scenarios**:

1. **Given** a registered and activated pack with a mission type referencing a lifecycle, **When** the activation
   mission-type read is called, **Then** the answer embeds the resolved lifecycle with its states, transitions and
   guards, the added guards merged by edge, and each guard's implementation (an asset reference or a built-in id).
2. **Given** the same on the pack read, **Then** the same definition is answered without activation additions.
3. **Given** a step enhancement in force that adds lifecycle guards, **When** the activation read is called, **Then**
   its guards appear on the lifecycle edges they target; on the pack read they do not.
4. **Given** three materially different definitions (the software-development control, a research definition and a
   retirement definition, adapted from Operation Crossroads' probes), **When** each is read, **Then** each answer
   carries its own state names, transitions, guards and completion conditions, with no incumbent name required.

### Edge Cases

- A lifecycle with `"*"` sources: moves and added guards address single states, and the edges they cover are computed
  with `"*"` expanded (ADR-0050 decision 17 as amended; ADR-0089 decisions 4 and 6).
- An added guard on an edge no step declares as a move (a move to `blocked`) is valid (ADR-0089 decision 6).
- A mission type referencing a lifecycle with no step declaring moves is valid; the lifecycle still binds.
- `completes_when` holds while the Mission has no Work Package (ADR-0089 decision 5, open question 6 as ruled).
- A YAML 1.1 boolean or null spelling as an event token is refused, as for lifecycle transitions (ADR-0050 decision 8
  as amended).
- An unreferenced lifecycle in a pack stays valid.
- A non-terminal state carrying `outcome` is refused; a terminal state may carry an author-defined outcome (Architect's
  ruling of 22 December 2026).

## Requirements *(mandatory)*

### Functional Requirements

| ID | Requirement | Source |
|---|---|---|
| FR-001 | The packs contract's mission type accepts an optional top-level `work_package_lifecycle` with a required `lifecycle` reference and an optional `add_guards` list of `{transition: {from, to}, guard: [GuardEntry]}` | ADR-0089 d1, d6 |
| FR-002 | A step, on-demand steps included, accepts an optional `work_package_moves` list of `{transition: {from, to}}` and an optional `completes_when: {work_packages_in: [state, ...]}` | ADR-0089 d4, d5 |
| FR-003 | A step of `steps` (an on-demand step declares none, ADR-0050 d11) accepts an optional `transitions` list of `{to, event?, guard?}`; `to` is a step id of the type or the reserved `end`; `guard` is a list of GuardEntry | ADR-0050 d8–11, d12 as amended |
| FR-004 | A step enhancement accepts an optional `add_lifecycle_guards` with the `add_guards` entry shape; an enhancement must add something, so it carries `prompt_fragments`, `add_lifecycle_guards` or both | ADR-0089 d6; #434; ADR-0066 |
| FR-005 | Charter refuses each inconsistency ADR-0089 decision 7 lists, with refusal codes and locations, and refuses the Mission-level transition inconsistencies of FR-003 | ADR-0089 d7; ADR-0050 d8–11 |
| FR-006 | Lifecycle and guard references may be qualified `<pack>::lifecycle:<id>` / `<pack>::guard:<id>` and resolve through the referring artifact's `depends_on` closure, with ADR-0053 decision 7's refusals; a lifecycle in another pack resolves its own guards in its own pack's closure | ADR-0089 d10 |
| FR-007 | The pack mission-type read and the activation mission-type read serve the resolved definition of User Story 5, so the executor needs no other source | ADR-0089 d11 |
| FR-008 | The activation read includes the step enhancements' `add_lifecycle_guards` in force; the pack read does not | ADR-0089 d11 |
| FR-009 | The new fields round trip without loss of meaning, and the example packs carry them where the recipe uses them | ADR-0036, ADR-0070 |
| FR-010 | Wording that still describes the submachine is updated (Javadoc of `ArtifactKind.LIFECYCLE` and `Lifecycle`, `lifecycle.schema.json`'s description, the two mission-type diagrams, the logical model's statechart row) | ADR-0089 Follow-ups |
| FR-011 | Three materially different definitions are qualified through the running service and the published contract | Commission |

### Non-Functional Requirements

| ID | Requirement |
|---|---|
| NFR-001 | Every contract change follows ADR-0022: a `### Breaking` CHANGELOG entry where a read's shape changes on the 0.x line, and versions, contract and docs land together. |
| NFR-002 | `./gradlew verifyAll` stays green on Java 25, including the whole-pack round trip and the contract scenarios. |
| NFR-003 | Tests and examples carry only the canonical shape; old or invalid shapes appear only as refusal fixtures. |
| NFR-004 | New fixture packs use the pack-descriptor schema S2 lands (`schema_version` "2.0") once the Mission rebases onto S2. |

### Constraints

| ID | Constraint |
|---|---|
| C-001 | No `submachine`, no alias, no reader of an old shape. |
| C-002 | No action points (`on_enter`, `on_exit`, `on_transition`), no emits (Operator, 22 Dec: "guards but no actions"). |
| C-003 | The terminal-state `outcome` follows the Architect's ruling of 22 December 2026: optional, author-defined, only on a terminal state, no universal vocabulary (built; was a pending slot). |
| C-004 | No field for anything without a decision: conditions over Work Package states on Mission-level transitions, decomposition, performer constraints, undertaking outcomes or completion. |
| C-005 | Charter does not evaluate guards, execute transitions or tie states to an events vocabulary. |
| C-006 | The read work builds on Keystone S2's effective-read shape (PackLevel removed, closure digest v2): rebase onto S2 before it. |

### Key Entities

- **MissionType** gains `workPackageLifecycle` (reference and added guards).
- **MissionStep** gains `workPackageMoves`, `completesWhen` and `transitions`.
- **StepEnhancement** gains `addLifecycleGuards`.
- **The resolved mission-type answer** embeds the lifecycle and guards.

## Success Criteria *(mandatory)*

| ID | Criterion |
|---|---|
| SC-001 | The three Crossroads definitions (control, research, retirement) register, activate and read back through the running service with their lifecycle, transitions, guards and completion conditions, and with no extension layer for gaps G1, G2, G4, G5, G14 and G15. |
| SC-002 | Every refusal in FR-005 and FR-006 has a planted fixture that is refused with its code. |
| SC-003 | A consumer generated from the published contract obtains the complete definition from one mission-type read. |
| SC-004 | `verifyAll` passes. |

## Out of Scope

- Step-enhancement emits, action points, and a step enhancement's `add_guards` on its target step's Mission-level
  transitions (ADR-0053 decision 22; all stay in #434). This Mission builds only `add_lifecycle_guards` on
  enhancements, which ADR-0089 decision 6 and decision 11 name.
- Open Packs authoring (open-kitty/open-packs#470, a separate Mission after a Charter snapshot).
- Core's receiving side (after this contract exists).
- #838's six needs; #821's revision identity on effective reads; #796's route shadowing.
