# Mission Specification: Requirement kinds declared by the Mission definition

**Mission Branch**: `feat/requirement-kinds`
**Created**: 2026-12-20
**Status**: Approved design (Operator, 2026-12-20); ADR-0092 Accepted by the Architect (2026-12-20); in implementation
**Input**: charter #826 (supersedes #164), open-packs #443. Approved design:
[design.md](design.md) (Operator, 2026-12-20, "Approve design + §11", relayed by the Custodian Lab dispatcher).

## Intent Summary

- **Primary actor:** a pack author who writes a mission type. A Charter consumer, such as Spec Kitty Core, reads it.
- **Trigger:** the author writes or changes which kinds of requirement ID a mission type's Missions use.
- **Outcome:** the mission type declares its requirement kinds, each with a prefix, its defining glossary term and what
  coverage of its IDs means. Charter validates that declaration and serves it, and a consumer can then derive the kinds
  from the definition instead of from the mission type's id.
- **Rule that always holds:** a mission type that declares no kinds has none. There is no default set, and no kind is
  inferred from the type's name.
- **Boundary:** Charter declares and serves. Checking a specification against the declaration remains the consumer's
  interpretation. The research document-structure rule is not kind content (open-packs#412).

## Domain Language

| Term | Meaning | Avoid |
|---|---|---|
| requirement kind | One kind of requirement ID a mission type declares, such as FR or DR | "requirement type" (collides with Mission Type) |
| prefix | The kind's upper-case token in an ID (`FR` in `FR-001`) | "code", "tag" |
| coverage | What coverage of a kind's IDs means: `gated`, `reported` or `untracked` | "role" (means an actor role on steps), `must_map_to_wp` |
| requirement ID | `[<mission-slug>#]<PREFIX>-<digits>[<suffix>]` (a qualified one cites another Mission) | |

## User Scenarios & Testing *(mandatory)*

### User Story 1: a pack author declares a mission type's requirement kinds (Priority: P1)

A pack author adds the requirement kinds to a mission type: software-dev declares FR, NFR, C and SC; research declares
DR, AR and QR. Charter accepts the pack, stores the declaration and reads it back unchanged.

**Why this priority**: without the declaration, no consumer can stop keying kinds on the type id.

**Independent Test**: register the example pack's software-dev mission type with its four kinds. It is accepted, the
whole-pack round trip preserves the declaration, and the mission-type read answers it.

**Acceptance Scenarios**:

1. **Given** a mission type declaring FR (gated), NFR (untracked), C (untracked) and SC (reported), **When** its pack is
   registered, **Then** the registration succeeds and the mission-type read answers the four kinds in authored order.
2. **Given** a mission type with no `requirement_kinds` field, **When** it is read, **Then** the answer carries an empty
   list of requirement kinds, not a default set.
3. **Given** a research mission type declaring DR, AR and QR (all gated), **When** read under an activation, **Then**
   the effective read answers those three kinds.

### User Story 2: Charter refuses an invalid declaration (Priority: P1)

A pack author makes a mistake in the declaration and Charter refuses the pack, saying what is wrong and where.

**Why this priority**: a consumer must be able to trust any declaration Charter serves.

**Independent Test**: each planted refusal fixture is refused with its stated code and path, and nothing is stored.

**Acceptance Scenarios**:

1. **Given** two kinds with the same prefix, **When** the pack is registered, **Then** it is refused, naming
   `/requirement_kinds/<n>/prefix`.
2. **Given** a lower-case or over-long prefix (`fr`, `ABCDEFGHI`), **When** registered, **Then** it is refused as a
   schema violation.
3. **Given** an empty `requirement_kinds` list, **When** registered, **Then** it is refused; the author omits the field
   to declare none.
4. **Given** a kind whose `term` names another pack's term without qualifying it, or qualifies it with a pack that does
   not hold it, **When** registered, **Then** it is refused with the reference code the compose uses for such
   references.
5. **Given** a kind whose bare `term` resolves to no held glossary context, **When** registered, **Then** the
   registration succeeds; the term has no holder, as for an agent profile's references (ADR-0053 decision 7; no read
   reports it, because the term mints no edge).

### User Story 3: a consumer learns the kinds and the ID format from the contract (Priority: P2)

A consumer such as Core reads one mission type's kinds and coverage, and the universal ID format, from Charter's
published contracts, with nothing keyed on type names.

**Why this priority**: it is what Core's adoption (in its 4.0 release work, after Saving Grace) depends on.

**Independent Test**: the packs contract README states the ID format once. The charter contract describes
`requirementKinds` and its meaning when it is empty. A generated client exposes the field.

**Acceptance Scenarios**:

1. **Given** the published packs contract, **When** a consumer reads it, **Then** it finds one statement of the ID
   format, and that statement applies to every kind and mission type.
2. **Given** the charter contract, **When** a client is generated, **Then** `requirementKinds` is a member of the
   mission-type answer, with `prefix`, `term` and `coverage`.

### Edge Cases

- A kind's term is held by another pack (a writing-pack documentation type citing foundation's terms). It must be
  pack-qualified (`foundation::term:…`), or the pack is refused.
- A layer overrides a mission type. The winner's list is answered whole; kinds are not merged across layers.
- A mission type that declares no kinds is valid, and its Missions have no requirement IDs.
- A qualified ID (`other-mission#FR-001`) cites another Mission and never counts as this Mission's own. This is stated
  in the format, not enforced by Charter.

## Requirements *(mandatory)*

### Functional Requirements

| ID | Title | User Story | Priority | Status | Delivery | No-op passable? |
|----|-------|------------|----------|--------|----------|-----------------|
| FR-001 | Declare requirement kinds | As a pack author, I want a mission type to declare its requirement kinds, each with a prefix, a glossary term and a coverage value (`gated`, `reported` or `untracked`), so that its Missions' kinds come from its definition. | High | Open | build | no |
| FR-002 | Absent means none | As a consumer, I want a mission type without the declaration to be served with no requirement kinds, never a default set, so that no kind is inferred from a type name. | High | Open | build | no |
| FR-003 | Refuse an empty declaration | As a pack author, I want an empty list of kinds refused, so that "none" has one spelling (omitting the field). | Medium | Open | build | no |
| FR-004 | Unique prefixes | As a consumer, I want a repeated prefix within a mission type refused at registration, naming where it repeats, so that every ID maps to one kind. | High | Open | build | no |
| FR-005 | Well-formed prefixes | As a consumer, I want a prefix that is not 1 to 8 upper-case letters refused, so that IDs match the one format. | Medium | Open | build | no |
| FR-006 | Resolved terms | As a consumer, I want each kind's term judged as a reference by the existing rule (ADR-0053 decision 7): refused when it names another pack's term unqualified or qualifies a pack that does not hold it, and accepted (no holder) when a bare term resolves nowhere, so that every kind's meaning is traceable. | High | Open | build | no |
| FR-007 | Faithful round trip | As the operator, I want the declaration to survive the whole-pack round trip unchanged, in authored order, with nothing excluded from the comparison, so that Charter never alters what an author wrote. | High | Open | build | no |
| FR-008 | Served on the mission-type reads | As a consumer, I want the pack and effective mission-type reads to answer the declared kinds (empty when none), the layer-merge winner's list whole, so that I can derive kinds and coverage from what Charter serves. | High | Open | build | no |
| FR-009 | One ID format, stated once | As a consumer, I want the packs contract to state the requirement-ID format once, the same for every kind and mission type, so that recognition is uniform and kinds vary only by declaration (check: the packs README holds a "Requirement IDs" section, which it does not today). | Medium | Open | build | no |
| FR-010 | Canonical examples | As a contributor, I want Charter's example packs and contract examples to carry the declaration in its canonical shape, with software-dev declaring FR, NFR, C and SC and research DR, AR and QR, and their glossary to hold a term for each kind, so that the model is shown and tested as it is. | Medium | Open | build | no |
| FR-011 | Recorded decision | As the Architect, I want the decision recorded as ADR-0092, amending ADR-0044 and ADR-0064 decision 11 and carrying out ADR-0050 d26 and ADR-0053 d24, so that the model's change is ruled and traceable (check: ADR-0092 exists, Accepted, and the two ADRs carry amendment notes). | High | Open | build | no |
| FR-012 | Consumer adoption stated | As Core's maintainers, I want the contract changelog and docs to state what a consumer must do (read an empty list as "no kinds"; derive gating from `coverage`), so that adoption needs no further design (check: the charter changelog fragment carries the consumer note). | Medium | Open | build | no |

### Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Additive packs change | 0 existing valid mission-type files become invalid under the new packs schema (the field is optional). | Compatibility | High | Open |
| NFR-002 | Round-trip fidelity | The whole-pack round trip reports 0 differences for every example pack carrying the declaration. | Reliability | High | Open |
| NFR-003 | Small release | The change ships in one Charter release (packs contract, charter contract and service together) with no dependency on any other open undertaking. | Delivery | High | Open |
| NFR-004 | Refusal clarity | 100% of the planted refusal fixtures are refused with a stated code, and with the JSON path of the offending member where the refusal kind carries one (schema and unique-prefix refusals). Reference refusals carry no file or pointer: their detail names the referring pack and the reference, as for every other reference (existing behaviour, not changed here). | Usability | Medium | Open |

### Constraints

| ID | Title | Constraint | Category | Priority | Status |
|----|-------|------------|----------|----------|--------|
| C-001 | No Core changes | This Mission changes nothing in Spec Kitty Core; Core adopts later, through the released contracts. | Business | High | Open |
| C-002 | Architect's ruling first | Implementation starts only after the Architect rules on ADR-0092. | Governance | High | Open |
| C-003 | No executable check | No pack-supplied executable check (asset or guard) is introduced; checking a specification stays the consumer's interpretation (B deferred). | Technical | High | Open |
| C-004 | No new artifact kind | The declaration is a field of the mission type; no new artifact kind is added (C not needed). | Technical | High | Open |
| C-005 | Canonical model | The charter's model is canonical: no default, no reader of an older shape, and tests and examples carry only the canonical shape, except the refusal fixtures. | Technical | High | Open |
| C-006 | Research structure out of scope | The research document-structure rule ("Research Question & Scope" and its labels) is not modelled here (open-packs#412). | Business | Medium | Open |
| C-007 | Not a Saving Grace prerequisite | Core adopts the declaration in its 4.0 release work, after Saving Grace (Operator, 2026-12-20); this Mission adds no prerequisite to Saving Grace. | Business | High | Open |

### Key Entities

- **Mission type**: a definition of a kind of Mission. It gains an optional list of requirement kinds.
- **Requirement kind**: a prefix, a reference to its defining glossary term, and a coverage value. It is unique by
  prefix within its mission type.
- **Glossary term**: the defining vocabulary a kind references. It is resolved, never copied.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A consumer derives a mission type's requirement kinds and their coverage from Charter's mission-type read
  alone, for both software-dev and research, with no reference to the type's id. — [build] · no-op passable: no
- **SC-002**: Every one of the four planted invalid declarations is refused, the planted unresolved bare term is
  accepted, not refused, and every valid example is accepted and round-trips with 0 differences. — [build] · no-op
  passable: no
- **SC-003**: The requirement-ID format is stated in exactly one place in the published contracts, where today it is
  stated in none. — [build] · no-op passable: no
- **SC-004**: The release that carries the declaration changes nothing outside this repository: 0 changes to Core or
  Open Packs are needed for it to ship. — [build] · no-op passable: no

## Assumptions

- Open Packs declares the kinds in its own mission types after the Charter release (software-dev FR/NFR/C/SC, research
  DR/AR/QR, plan none; documentation, qa and cave-dev are its choice). That work is tracked in open-packs#443, not here.
- The service ships before Open Packs declares, because its closed packs schema refuses an unknown field.
- Core's reader ignores unknown keys, so declaring early does not affect Core's reader before it adopts the field.
- The packs contract release also carries #807's already-merged change; that is noted in the plan, not reopened.
