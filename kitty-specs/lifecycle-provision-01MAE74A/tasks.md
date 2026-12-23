# Tasks: Lifecycle provision

**Mission**: `lifecycle-provision-01MAE74A` | **Branch**: `kitty/mission-lifecycle-provision-01MAE74A` | **Merge
target**: `main`, by one pull request that the Operator merges (rebased onto Keystone S2 before WP04).
**Inputs**: [spec.md](spec.md), [plan.md](plan.md), [plan-review.md](plan-review.md), [research.md](research.md),
ADR-0089 and ADR-0050 (Accepted).

There are six work packages, run in series by one runner:

- WP01–WP03 build on `main`.
- WP04 starts after the rebase onto S2.
- `ExamplePackCoverageTest.everySchemaPropertyHasAnExample` requires an example for every schema property. WP01
  therefore extends the built-in example pack in the same WP, so no transient red is accepted.

## Subtask Index

| ID | Description | WP |
|----|-------------|----|
| T001 | Packs schemas: `work_package_lifecycle`, `work_package_moves`, `completes_when`, `transitions`, `end` reserved; step enhancement `add_lifecycle_guards`; lifecycle description wording | WP01 |
| T002 | Missions domain: `LifecycleReference`, `StateEdge`, `AddedGuards`, `WorkPackageLifecycle`, `StepTransition`, `StepProgression`; `MissionStep.progression`, `MissionType.workPackageLifecycle`; the decided per-file refusals | WP01 |
| T003 | Storage: DSO, YAML read/write/rules, binding for mission types and step enhancements | WP01 |
| T004 | Example pack: built-in software-dev references its lifecycle, declares moves and completion; an enhancement adds a lifecycle guard; round trip | WP01 |
| T005 | Tests: schema twins, binding and round trip, domain rules, the parity test for the restated definitions, `QualifierParityTest` | WP01 |
| T006 | Wording follow-ups (`ArtifactKind`, `Lifecycle` Javadoc); packs CHANGELOG `### Added` | WP01 |
| T007 | Closure: lifecycle resolution; moves, `completes_when` and `add_guards` checked against states and edges; guard resolution and config for step transitions and added guards; one guard per source and edge | WP02 |
| T008 | Planted refusal fixtures and tests for each refusal of ADR-0089 decision 7 judged per pack | WP02 |
| T009 | Cross-pack `lifecycle:` and `guard:` references through `depends_on` at composition; the same consistency checks against another pack's lifecycle; lifecycle guards in their own pack's closure | WP03 |
| T010 | `add_lifecycle_guards` judged when composed with its target (decision 7, last refusal) | WP03 |
| T011 | The dependents check sees lifecycle and guard references | WP03 |
| T012 | Two-pack fixtures and composition tests | WP03 |
| T013 | Rebase onto S2 | WP04 |
| T014 | Contract components and the pack and activation mission-type and step reads (plan item 5) | WP04 |
| T015 | Resolution service across the closure; enhancements in force on the activation read; unreadable answer | WP04 |
| T016 | Controller and service tests; contract examples; charter changelog fragment (`### Breaking`) | WP04 |
| T017 | Contract scenarios: registration refusals, reads of the resolved definition | WP05 |
| T018 | Qualification: three Crossroads definitions through the running jar and the generated client | WP05 |
| T019 | Docs: descriptor schemas, pack-schema pages, the two diagrams, logical model; docs changelog | WP06 |
| T020 | ADR-0089 and ADR-0050 "built" amendments; field name recorded | WP06 |
| T021 | Pre-PR review, `verifyAll`, draft PR | WP06 |

## WP01 - The shape

**Goal**: the new fields exist in the packs contract, the model and storage, round trip, and carry the refusals that
need no lifecycle. Covers FR-001 to FR-004, part of FR-005, FR-009 and FR-010. **Prompt**: `tasks/WP01-shape.md`.

T001, T002, T003, T004, T005, T006

**Dependencies**: none.

## WP02 - Same-pack consistency

**Goal**: the closure checks the binding against the referenced lifecycle and resolves every guard entry. Covers
FR-005. **Prompt**: `tasks/WP02-closure.md`.

T007, T008

**Dependencies**: WP01.

## WP03 - Across packs

**Goal**: cross-pack lifecycle and guard references resolve, are checked and are protected (FR-006, FR-004).
**Prompt**: `tasks/WP03-across-packs.md`.

T009, T010, T011, T012

**Dependencies**: WP02.

## WP04 - The reads

**Goal**: the pack and activation mission-type reads serve the resolved definition (FR-007, FR-008). **Prompt**:
`tasks/WP04-reads.md`.

T013, T014, T015, T016

**Dependencies**: WP03, and S2.

## WP05 - Qualification

**Goal**: contract scenarios, and three materially different definitions through the service and client (FR-011,
SC-001 to SC-003). **Prompt**: `tasks/WP05-qualification.md`.

T017, T018

**Dependencies**: WP04.

## WP06 - Closeout

**Goal**: docs, ADR notes, review and the draft PR (FR-010, NFR-001, NFR-002). **Prompt**: `tasks/WP06-closeout.md`.

T019, T020, T021

**Dependencies**: WP05.
