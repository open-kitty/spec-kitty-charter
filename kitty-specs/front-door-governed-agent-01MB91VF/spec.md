# Mission Specification: Front door to a governed agent

**Mission Branch**: `kitty/mission-front-door-governed-agent-01MB91VF` (lands on `mission/front-door-governed-agent`)
**Created**: 2027-01-01
**Status**: Draft
**Input**: Session brief from the Operator's orchestrating session, issues #944, #945, #230, #932, #234; discovery in
[research.md](research.md) and the [walk](research/walk-2027-01-01.md).

## Intent Summary

A new user, or someone upgrading to Spec Kitty core 4.0.0, reads the README and arrives at a running Charter 0.3.0
service holding the Open Packs 0.8.1 foundation packs, an activation, and an AI agent that asks it over MCP. Every step
is on one consistent set of pages, on one port, and every configuration key the service reads is in one reference that
a build check holds to the code. The glossary names what the pages rely on, and #234's state is settled with evidence.

Main at `b7ea025ab` already brings the README and `run-the-service.md` in line with core 4.0.0 (PR #941); this Mission
delivers what is left.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - An agent asks a jar-run service (Priority: P1)

Someone who started the jar from the README wants Claude Code or Codex to ask it for guidance. They follow
`connect-an-agent-over-mcp.md` alone: make a token for the agent, restart the jar with it, connect, and check.

**Why this priority**: it is the last step of the front door and the one the walk found incomplete.

**Independent Test**: the guide's commands, run on a fresh service, end with the agent answering `list_activations`.

**Acceptance Scenarios**:

1. **Given** a jar started as `run-the-service.md` shows, **When** the reader follows the MCP guide, **Then** they make
   the agent's token and its digest line on that page and connect without opening the container guide.
2. **Given** a connected client, **When** the reader runs the guide's check, **Then** it shows the activation they
   created.
3. **Given** a client that gets `401`, a `403` with no `code`, or a tool error `scope_missing`, **When** the reader looks
   the answer up in the guide's troubleshooting, **Then** it names the cause and the fix.

### User Story 2 - An operator looks a setting up (Priority: P1)

An operator wants to know what a key does, its default, its environment-variable form and whether it is a secret.

**Why this priority**: three guides keep partial lists today, and two state behaviour the code does not have.

**Independent Test**: the reference page lists every key the generated metadata holds, and the build check fails when a
key is added to the code but not to the page.

**Acceptance Scenarios**:

1. **Given** a new `@ConfigurationProperties` component, **When** it is not on the reference page, **Then** the check
   fails and names it.
2. **Given** a secret key, **When** the page shows a default for it, **Then** the check fails.
3. **Given** a reader of `service-build.md` or either run guide, **When** they look for a key, **Then** a link takes
   them to the reference.

### User Story 3 - A core 4.0.0 upgrader who had a charter.md (Priority: P2)

Someone upgrading to core 4.0.0 had `.kittify/charter/charter.md`. Core no longer reads it.

**Independent Test**: from the README, the reader finds what to do with it in one link.

**Acceptance Scenarios**:

1. **Given** a project with `.kittify/charter/charter.md`, **When** the reader follows "Using it with Spec Kitty",
   **Then** they learn that core 4.0.0 does not read it, and that they re-author what still applies as a project pack
   (or contribute reusable content to Open Packs).

### User Story 4 - A reader meets a term (Priority: P3)

A reader of the README meets activation, selection, registration, Mission or Charter, and the glossary defines it, with
the aggregator named `general-purpose`.

### Edge Cases

- A reader runs the container example and then follows the MCP guide: the host port is the same (`18080`).
- A client in a sandbox that blocks `127.0.0.1`: the guide names the symptom and says to allow the address; it does not
  reproduce every harness.
- A key read by `@Value` rather than a record (`charter.api.base-path`, the tokens): declared in additional metadata, so
  the check covers it too.

## Requirements *(mandatory)*

### Functional Requirements

| ID | Title | User Story | Priority | Status | Delivery | No-op passable? |
|----|-------|------------|----------|--------|----------|-----------------|
| FR-001 | Route charter.md upgraders | As a core 4.0.0 upgrader, I want to learn that `.kittify/charter/charter.md` is no longer read and that I re-author it as a project pack, so that my rules keep applying. No live page tells a core user to install Charter 0.2.x (#944). | High | Open | [evidenced-by-run] docs checks and a grep for `0.2.x` outside history | n-a |
| FR-002 | Release page names core | As a release maintainer, I want step 4 of the release procedure to ask which Spec Kitty core release reads the release, so that a release page never again tells core users the wrong line (#944). | Medium | Open | [evidenced-by-run] docs checks | n-a |
| FR-003 | Draft v0.3.0 page text | As the Operator, I want replacement text for the `v0.3.0` release page's core line, so that I can apply it (#944). | Medium | Open | [evidenced-by-run] the draft in the Mission directory | n-a |
| FR-004 | Agent token in the MCP guide | As a jar user, I want to make the agent's scoped token and its digest line, and start the jar with it, from the MCP guide, so that I need no container page (#945). | High | Open | [evidenced-by-run] the walk | n-a |
| FR-005 | Check after connecting | As a jar user, I want a check that asks `list_activations` and shows the answer, so that I know the agent can ask (#945). | High | Open | [evidenced-by-run] the walk | n-a |
| FR-006 | MCP troubleshooting | As a jar user, I want causes and fixes for `401`, a `403` for the `Host`, `scope_missing`, and a sandbox blocking loopback (#945). | High | Open | [evidenced-by-run] the walk's reproduced refusals | n-a |
| FR-007 | One host port | As a reader, I want every host-side example on `18080`, the compose example publishing `127.0.0.1:18080:8080`, so that the pages fit together (#945). | Medium | Open | [evidenced-by-run] grep of live pages, `ShippedConfigurationTest` | n-a |
| FR-008 | Generated configuration metadata | As a maintainer, I want the build to generate Spring configuration metadata for every `charter.*` key, records and hand-read keys alike (#230). | High | Open | [build] | no - the check of FR-010 reads it |
| FR-009 | Configuration reference page | As an operator, I want one page listing each key with type, default, profile, secret flag, environment-variable form and meaning, secrets without a default, and the Spring keys the service sets or refuses (#230). | High | Open | [build] | no - checked by FR-010 |
| FR-010 | Reference checked against the code | As a maintainer, I want a test that fails when the page and the metadata disagree: a key missing on either side, a type or default that differs, a secret shown with a default (#230). | High | Open | [build] | no - shown red by removing a row |
| FR-011 | Guides link the reference | As a reader, I want the key lists of `run-the-service.md`, `run-in-a-container.md` and `service-build.md` replaced by links, with the wrong "read at every request" and "root unset" claims corrected (#230). | Medium | Open | [evidenced-by-run] docs checks | n-a |
| FR-012 | Glossary | As a reader, I want the glossary to name the aggregator `general-purpose` and define Activation, Selection, Registration, Mission and Charter (the service), with the generated pages rebuilt (#932). | Medium | Open | [evidenced-by-run] docs build and `check_docs.py terms` | n-a |
| FR-013 | Settle #234 | As the Operator, I want #234 narrowed with evidence of the published image, leaving the SBOM and git in the image (#234). | Medium | Open | [evidenced-by-run] registry reads recorded in research.md | n-a |
| FR-014 | Record the walk | As a reader, I want the qualification tables of `run-the-service.md` and the MCP guide to name the 2027-01-01 walk with Charter 0.3.0 and Open Packs 0.8.1. | Low | Open | [evidenced-by-run] the walk record | n-a |

### Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Docs gates | `check_docs.py` (all eight checks), markdownlint-cli2 and cspell report 0 errors on the branch. | Quality | High | Open |
| NFR-002 | Build gates | The targeted gates of the touched modules pass on Java 25: compile, Spotless, Checkstyle, Error Prone and NullAway of `:packs` and `:deployable`, the new reference test and `ShippedConfigurationTest`; dependency verification strict. | Quality | High | Open |

### Constraints

| ID | Title | Constraint | Category | Priority | Status |
|----|-------|------------|----------|----------|--------|
| C-001 | No contract change | No change to `contracts/`, no new contract operation, no release. If one turns out to be needed, stop and escalate. | Technical | High | Open |
| C-002 | Canonical shape and docs conventions | Canonical shapes only; `doc_status`, `audience` personas that resolve under `docs/context/audience/` on touched pages (`SPEC_KITTY_DOCS_CONVENTIONS`). | Technical | High | Open |
| C-003 | Shared services untouched | The services on ports 18080 and 18190 and their data are not used for the walk or tests. | Operational | High | Open |
| C-004 | Verified dependency | The configuration processor enters the build with its SHA-256 in `gradle/verification-metadata.xml`, checked against Maven Central's published checksum. | Supply chain | High | Open |

### Key Entities

- **Configuration key**: a property the service reads; canonical kebab form, type, default, profile, secret flag,
  environment-variable form, meaning.
- **Scoped token entry**: `<name> sha256:<digest> <scope>...`, one per line in `charter.scoped-tokens`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Following only the README, `run-the-service.md` and the MCP guide, a fresh walk ends with an agent answering `list_activations` - [evidenced-by-run] | no-op passable: n-a
- **SC-002**: Every `charter.*` key in the generated metadata appears on the reference page, and removing one row makes the build check fail - [build] | no-op passable: no
- **SC-003**: No live page (outside ADRs, changelog and plans) names Charter `0.2.x` for core users, or a host port other than `18080` for the service - [evidenced-by-run] | no-op passable: n-a

## Clarifications

- 2027-01-01 Q: Where does the Mission run, given that spec-kitty works in the root checkout the parallel session
  shares? / A: In an own clone (Operator).
- 2027-01-01 Q: Is the extracted requirement set the intent, with #230's build change? / A: Confirm (Operator).

## Out of Scope / Non-Goals

- Changes to the container image (SBOM, git): left on #234.
- Editing the `v0.3.0` release page: the Operator applies the drafted text.
- Codex was not walked; the guide keeps its Codex section as reference, unwalked.

## Provenance

- Session brief (triage of 2027-01-01) - scope and outcome.
- #944, #945 (filed 2027-01-01), #230, #932, #234 - the issues.
- PR #941 - what main already delivers.

## Sizing

- **Expected work packages**: 4 (docs front door and MCP; configuration reference; glossary; issue settlement folded in)
- **Expected pull requests**: 1
