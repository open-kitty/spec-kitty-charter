# Work Packages: Front door to a governed agent

**Inputs**: Design documents from `kitty-specs/front-door-governed-agent-01MB91VF/`
**Prerequisites**: plan.md, spec.md, research.md, data-model.md, quickstart.md

**Tests**: WP01 owes one test (`ConfigurationReferenceTest`): the agreement of page and code has a lasting regression
risk. WP02 and WP03 are docs: their evidence is the docs gates, the walk and the glossary build.

**Organization**: subtasks (`Txxx`) roll up into work packages (`WPxx`).

**Prompt Files**: `tasks/WPxx-slug.md`.

## Subtask Format: `[Txxx] [P?] Description`

Subtasks are reference rows; completion is recorded with `spec-kitty agent tasks mark-status`.

---

## Work Package WP01: Configuration metadata and its reference (Priority: P1)

**Goal**: every `charter.*` key in one reference page that a test holds to generated metadata (#230).
**Independent Test**: `./gradlew :deployable:test --tests '*ConfigurationReferenceTest'` passes, and fails naming the key when a row is removed.
**Prompt**: `tasks/WP01-configuration-reference.md`
**Requirement Refs**: FR-008, FR-009, FR-010, NFR-002, C-004

### Included Subtasks

T001 Add `spring-boot-configuration-processor` to the catalog and to `annotationProcessor` of `:packs` and `:deployable`; record its SHA-256
T002 Declare the hand-read keys in `additional-spring-configuration-metadata.json`
T003 Write `ConfigurationReferenceTest` against a page skeleton, and show it red
T004 Write `docs/guides/configuration-reference.md` and make the test green
T005 Declare the page as a test input in `service/deployable/build.gradle.kts`

### Dependencies

- None.

### Risks & Mitigations

- Record descriptions may not be generated (Q1): the test does not compare them.

---

## Work Package WP02: The front door and the MCP path (Priority: P1)

**Goal**: README to an agent asking, on one set of pages, one port, with the key lists replaced by links (#944, #945, #230 docs part).
**Independent Test**: the docs gates pass; a walk of the MCP guide ends with `list_activations` answering.
**Prompt**: `tasks/WP02-front-door-and-mcp.md`
**Requirement Refs**: FR-001, FR-002, FR-003, FR-004, FR-005, FR-006, FR-007, FR-011, FR-013, FR-014, NFR-001, C-002, C-003

### Included Subtasks

T006 Rewrite `connect-an-agent-over-mcp.md`: token for the jar, restart, connect, check, troubleshooting, qualification
T007 One host port: `deploy/compose/compose.yaml` publishes `127.0.0.1:18080:8080`; container guide, `generate-a-client.md`
T008 Replace the key lists in `run-the-service.md`, `run-in-a-container.md`, `service-build.md` by links; fix the two wrong claims
T009 Route `.kittify/charter/charter.md` upgraders (README and `run-the-service.md`); release procedure step 4 names core
T010 Update the qualification table of `run-the-service.md`; draft the `v0.3.0` release page text; #234 narrowing text
T011 Run the docs gates

### Dependencies

- Depends on WP01 (links to the reference page).

---

## Work Package WP03: Glossary (Priority: P3)

**Goal**: the aggregator named `general-purpose`, and entries for Activation, Selection, Registration, Mission and Charter (#932).
**Independent Test**: the site build rewrites `docs/glossary/`, and `check_docs.py terms` passes.
**Prompt**: `tasks/WP03-glossary.md`
**Requirement Refs**: FR-012

### Included Subtasks

T012 Correct the `built-in` mentions that name the current aggregator in `site/.contextive/definitions.yaml`
T013 Add the five terms
T014 Rebuild `docs/glossary/` with the pinned toolkit and run the terms check

### Dependencies

- Depends on WP02 (shared `docs/_meta/` word lists).

## MVP Scope

WP01 and WP02: together they make the front door walkable and the reference exist. WP03 is independent in value.
