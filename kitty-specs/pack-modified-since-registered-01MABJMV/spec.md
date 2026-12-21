# Mission Specification: A pack modified since it was registered says so

**Mission Branch**: `feat/pack-modified-since-registered` (planning on `kitty/mission-pack-modified-since-registered-01MABJMV`)
**Created**: 2026-12-21
**Status**: Design approved by the Operator, 2026-12-21 (relayed by the dispatcher); in tasks
**Input**: the Architect's ruling of 2026-12-21, "Accept, implement now". It was given in question dialogs in the
Custodian Lab dispatcher session and relayed by the dispatcher, on Charter's evaluation of Wayfinder #120's six gaps
(Op `01MABHPG6NFSV28P73QN89GMMH`, recommendation C and the gap 6 record fix). Design: [design.md](design.md).

## Intent Summary

The commission is the confirmed intent: a comprehensive brief with objective, constraints, approach and scope. So
discovery ran in brief-intake mode, with no further question. The ruling fixes five points (design R1 to R5). The
design's own choices (DC1 to DC7) go to the Operator at the plan point (design §11), not to a discovery interview.

- **Primary actor:** a client of the Charter service that reads or lists packs, such as Spec Kitty Core or an
  operator's tooling. **Secondary:** an operator or authoring tool that edits a stored pack piecemeal.
- **Trigger:** a per-artifact or per-relationship write changes a pack's content without changing its `pack_version`.
- **Outcome:**
  - every pack read and pack listing says whether the stored pack is the content the service recorded for its
    version, is modified from it, or has no such record (the effective artifact reads are excluded);
  - the recorded content can be restored at its own version;
  - a granular write names the activations whose in-force set it changed, as a whole-pack registration does.
- **Rule that always holds:** one version label never names two contents (IC-16). The state is derived from the
  version history the service already keeps. Nothing new is stored, no version is bumped, and no answer says "not
  modified" when the service does not know.
- **Boundary:** this shows a modification. It does not prove that a pack *is* an upstream release (#773), retire #818's
  built-in guard, change precedence (A, B) or honour pins (gaps 4 and 5).

## Domain Language

| Term | Meaning | Avoid |
|---|---|---|
| version history | The `(pack_version, revision, registeredAt)` entries the service recorded for a pack name (IC-16, ADR-0065 D9) | "audit log" |
| registered revision | The revision the service first recorded for the stored `pack_version`: at its registration, or before the service's first write to a pack placed as files | "release digest", "upstream revision" |
| registration state | `registered` (stored revision = registered revision), `modified` (differs), `unrecorded` (no record for the version) | "dirty", "tampered", "unofficial" |
| restore | A registration at the stored version whose content equals the registered revision | "rollback", "downgrade" |
| granular write | A per-artifact or per-relationship write or removal | "partial registration" |

## User Scenarios & Testing *(mandatory)*

### User Story 1: a reader sees that a stored pack was modified since it was registered (Priority: P1)

An org pack is registered at `1.0.0`. An operator then replaces one of its directives through the per-artifact write.
A client reading the pack, the offering or an activation's packs sees that the pack at `1.0.0` is no longer the
content the service recorded for `1.0.0`.

**Why this priority**: this is the gap itself. Without it, a locally modified pack passes as the release (Q2).

**Independent Test**:

1. Register a pack and read it: `registered`.
2. Write one directive through the per-artifact path.
3. Read it again: `modified`, with the registered revision unchanged and the revision moved.

**Acceptance Scenarios**:

1. **Given** a pack registered at `1.0.0` and not written since, **When** it is read, **Then** its state is
   `registered`, and its registered revision equals its revision.
2. **Given** that pack after a per-artifact write, **When** it is read by `getPack`, the offering or the activation's
   packs read, **Then** each answer says `modified`, and names the registered revision, which differs from the
   revision.
3. **Given** a built-in pack, or an org pack placed as files and never written through the service, **When** it is
   listed by the offering (and, for the placed pack, read by `getPack`), **Then** its state is `unrecorded` and it
   carries no registered revision.
4. **Given** an org pack placed as files, **When** a granular write changes it, **Then** the canonical revision of the
   pack as it stood before the write becomes the registered revision of its version, and the pack reads `modified`.

### User Story 2: an operator restores the registered release at its own version (Priority: P1)

The operator decides the local edit was a mistake, and re-registers the `1.0.0` archive as published, or the files as
they were placed.

**Why this priority**: without it, the only way back is a delete and re-install, and the pack's dependents refuse the
delete.

**Independent Test**: after Story 1's modification, register the original `1.0.0` archive. It is accepted, and the pack
reads `registered`. A `1.0.0` archive with any other content is still refused.

**Acceptance Scenarios**:

1. **Given** a pack `modified` at `1.0.0`, **When** the archive whose content equals the registered revision is
   registered at `1.0.0`, **Then** the registration succeeds with outcome `replaced`, and the pack reads `registered`.
2. **Given** the same pack, **When** a `1.0.0` archive with other content is registered, **Then** it is refused `409
   pack_version_conflict`, as today.
3. **Given** a pack stored at `1.1.0`, **When** the registered content of `1.0.0` is sent, **Then** it is refused as not
   newer, as today. A restore is at the stored version only (design DC5).

### User Story 3: a granular write names the activations it affects (Priority: P2)

An operator removes a directive that an activation has in force, through the per-artifact `DELETE`. The answer names
that activation, as a whole-pack registration that removed it would.

**Why this priority**: Q4, "availability is not adoption". A change of force must not be silent, whichever path made
it.

**Independent Test**: with one stored activation over the pack, add, replace and remove artifacts and edges through
the granular writes. Each answer's notices name the activation exactly when its in-force set changed.

**Acceptance Scenarios**:

1. **Given** an activation over a pack, **When** a granular write removes a directive the activation has in force,
   **Then** the answer's notices name the activation.
2. **Given** the same, **When** a granular write replaces only that directive's body, **Then** the notices name no
   activation, and the pack reads `modified`. The notice compares the in-force set and each winner's pack, level and
   policy, as for a registration.
3. **Given** the same, **When** a relationship write changes nothing in force, **Then** the answer carries notices with
   every list empty.

### User Story 4: the records agree on deactivating an extendable artifact (Priority: P3)

A pack author reads ADR-0012 or the `MutabilityLevel` javadoc and learns what the service does: a project may
deactivate an `extendable` artifact, and only a `locked` or required one refuses it.

**Why this priority**: it is records only (gap 6); the code already does this.

**Independent Test**: ADR-0012 decision 1 carries the annotation, and the javadoc states the rule in force. No code
or test changes.

**Acceptance Scenarios**:

1. **Given** ADR-0012 decision 1's table, **When** it is read, **Then** an annotation says deactivation is the
   project's activation choice (ADR-0030 d1), refused only for a locked or required target.

### Edge Cases

- **Two labels of one version** (`1.0`, `1.0.0`): the registered revision is looked up by PEP 440 equality. If a
  history file holds duplicates, the oldest entry wins.
- **A history file that cannot be read:** the read refuses `500 pack_unreadable`. It is never read as empty (design
  §11 D7).
- **No writable root:** every pack is `unrecorded`, and granular writes skip the heal.
- **A pack placed at a version a since-deleted registration recorded:** it is judged against that record (IC-16).
- **The window between a registration's swap and its history publish:** the read can briefly answer the earlier
  state. The activation packs read's entity tag covers the state, so it never serves that state from cache afterwards.
- **A dry-run registration:** it answers what the write would leave. A created or replaced pack is `registered`.
- **An `unchanged` registration that re-sends the modified content:** the pack stays `modified`.
- **A restore** is judged as every replacement is: preconditions, mutability, inbound references and impact.
- **A pin on `1.0.0`** keeps matching a modified `1.0.0`. The read shows the modification; revision pins are gap 4.

## Requirements *(mandatory)*

### Functional Requirements

| ID | Title | User Story | Priority | Status | Delivery | No-op passable? |
|----|-------|------------|----------|--------|----------|-----------------|
| FR-001 | Registration state on the pack read | As a client, I want `getPack` and the registration result to answer the registration state (`unrecorded`, `registered` or `modified`) and, unless unrecorded, the registered revision, so that a modified pack cannot pass as its release. | High | Open | build | no |
| FR-002 | On the offering and the activation's packs read | As a client, I want every offering entry and every pack of an activation's closure to answer the same, so that I see a modification wherever packs are listed. The activation packs read's entity tag changes when a state changes. | High | Open | build | no |
| FR-003 | Derived, never stored | As the Architect, I want the state derived on read from the stored revision and the version history, with no stored flag, no new file and no version bump, so that it cannot drift from the content. | High | Open | build | no |
| FR-004 | Unknown is stated | As a client, I want a pack whose version the service has no record of answered `unrecorded`, never as unmodified, so that the answer is honest about what the service knows. | High | Open | build | no |
| FR-005 | A granular write records the baseline first | As the operator, I want a granular write to a pack whose version is unrecorded to record the pack's canonical revision as it stood before the write, so that a pack placed as files reads `modified` after its first edit and can be restored by uploading its files. Approved by the Operator (design §11 D2). | High | Open | build | no |
| FR-006 | Restore at the same version | As an operator, I want a registration at the stored `pack_version` whose content equals the registered revision accepted as a replacement, so that the registered release can be restored without a delete. | High | Open | build | no |
| FR-007 | Other same-version content still refused | As a client, I want every other same-version or older registration refused `409 pack_version_conflict` as today, so that IC-16 and the forward order (ADR-0081 D2) hold. | High | Open | ratchet | yes |
| FR-008 | Granular writes return notices | As a client, I want the per-artifact writes, the per-artifact `DELETE`, the relationship write and the relationship `DELETE` to answer the registration's notices (`activationsAffected` included), judged by the same rule, so that no change of force is silent. The two `DELETE`s answer `200 PackContentRemoved`; `deletePack` stays `204` (design §11 D3). | High | Open | build | no |
| FR-009 | Contract records the change | As a consumer, I want the contract to describe the new members, the restore and the write answers, with changelog fragments, examples and scenarios, so that a generated client and a reader learn it from the contract (ADR-0022). | High | Open | build | no |
| FR-010 | Decision recorded | As the Architect, I want the decision recorded as ADR-0093, separating the ruled points from the design calls, and amending ADR-0081 decisions 2 and 9 and ADR-0065 D4 and D9, so that the history's second use is ruled and traceable. Check: ADR-0093 exists, and the ADRs carry the notes. | High | Open | build | no |
| FR-011 | Gap 6 records corrected | As a pack author, I want ADR-0012 decision 1 annotated, and the `MutabilityLevel` javadoc rewritten to the rule in force, so that they say an `extendable` artifact may be deactivated. Check: both done, and no code changes. | Low | Open | build | no |
| FR-012 | Docs and divergence register follow | As a reader, I want DIV-602, the guides and the registration prose to describe the restore and the registration state, so that no record still says the history is "for label reuse only". | Medium | Open | build | no |

### Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Additive read | 0 existing members of `OfferingPack` or `PackRegistration` change meaning or become absent; the two new members are additions. | Compatibility | High | Open |
| NFR-002 | Read cost | A pack read computes the state with at most 1 history-file read per listed pack and at most 1 revision per pack whose version is recorded. It adds 0 composes. | Performance | High | Open |
| NFR-003 | Write cost | Naming activations on a granular write adds 0 composes and 0 listings of the configured locations to what the write's impact check already does (`PerArtifactImpactTest`'s listing bound holds). It reads the stored activations once more, as a registration does. The canonical heal runs at most once per unrecorded version. | Performance | High | Open |
| NFR-004 | Round trip | The whole-pack round trip reports 0 differences over the example packs. No pack file and no packs-contract schema changes. | Reliability | High | Open |
| NFR-005 | One release, no consumer change | The change ships in one Charter release, and needs 0 changes in Core or Open Packs to ship. | Delivery | High | Open |

### Constraints

| ID | Title | Constraint | Category | Priority | Status |
|----|-------|------------|----------|----------|--------|
| C-001 | Architect's ruling | The five ruled points (R1 to R5) are fixed. The design's own calls (DC1 to DC7) were approved by the Operator on 2026-12-21 (design §11), and remain open review items for the pre-merge review. | Governance | High | Open |
| C-002 | No stored flag, no version bump | Nothing new is persisted beyond the existing version history, and no write rewrites `pack.yaml`. | Technical | High | Open |
| C-003 | Out of scope | Retiring #818's `ReadOnlyLevel`, A+B, gaps 4 and 5, and proving a pack is the upstream release (#773) are later Missions. | Business | High | Open |
| C-004 | Canonical model | One shape, no legacy reader and no deprecation window. Tests and examples carry only the canonical shape, except refusal tests. | Technical | High | Open |
| C-005 | Contract rules | The charter contract follows ADR-0022 (0.x), and the change adds fragments under `contracts/charter/changes/`. The packs contract is unchanged. | Technical | High | Open |
| C-006 | Independent of rc.7 | Nothing here gates or changes rc.7. The release of this change is later, and the Operator's. | Business | Medium | Open |

### Key Entities

- **Version history entry**: `(pack_version, revision, registeredAt)`, at most one revision per label (the oldest if a
  file holds more).
- **Registration state** (derived, never stored): `unrecorded`, `registered` or `modified`, with the registered
  revision unless unrecorded.
- **Notices**: the registration's floor, lock and affected-activation lists, now also on the granular writes.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: After one granular write to a registered pack, 3 of 3 pack reads (`getPack`, the offering, the
  activation's packs) answer `modified`; before the write, 0 of 3 do. — [build] · no-op passable: no
- **SC-002**: The registered release is restored at its own version in 1 registration, with no delete, and every other
  same-version content is still refused. — [build] · no-op passable: no
- **SC-003**: 4 of 4 granular write operation families (artifact write, artifact
  delete, relationship write, relationship delete) answer the activations they affect, and 0 answer one they do not.
  — [build] · no-op passable: no
- **SC-004**: 0 answers say a pack is unmodified when the service has no record of its version, and 0 records in this
  repository still say the version history serves label reuse only, or that an `extendable` artifact cannot be
  deactivated. — [build] · no-op passable: no

## Assumptions

- Open Packs keeps registering whole packs, and nothing changes for it. Its packs placed by projects are the main
  beneficiaries of the heal (opposed lens, gap 3).
- Core reads pack YAML directly today, so it is unaffected until it reads the service. A client generated from the new
  contract needs a service of this release or later, because of the required members.
- No tracking issue is filed (issue rules). The PR refers to wayfinder#120 (gaps 3 and 6), #818 and #773.
