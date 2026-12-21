# Mission Specification: A pack modified since it was registered says so

**Mission Branch**: `feat/pack-modified-since-registered` (planning on `kitty/mission-pack-modified-since-registered-01MABJMV`)
**Created**: 2026-12-21
**Status**: Draft design at the plan point, for the Operator's approval before tasks
**Input**: the Architect's ruling of 2026-12-21, "Accept, implement now", given in question dialogs in the Custodian
Lab dispatcher session and relayed by the dispatcher, on Charter's evaluation of Wayfinder #120's six gaps
(Op `01MABHPG6NFSV28P73QN89GMMH`, recommendation C and the gap 6 record fix). Design: [design.md](design.md).

## Intent Summary

The commission is the confirmed intent. It is a comprehensive brief (objective, constraints, approach and scope), so
discovery ran in brief-intake mode with no further question: the Architect's ruling fixes the five decisions below,
and the open design choices go to the Operator at the plan point (design §11), not to a discovery interview.

- **Primary actor:** a client of the Charter service that reads packs or activations, such as Spec Kitty Core or an
  operator's tooling. Secondary: an operator or authoring tool that edits a stored pack piecemeal.
- **Trigger:** a per-artifact or per-relationship write changes a registered pack's content without changing its
  `pack_version`.
- **Outcome:** every pack read says whether the stored pack is still the content its version was registered with. The
  registered release can be restored at its own version. A granular write names the activations whose in-force set it
  changed, as a whole-pack registration does.
- **Rule that always holds:** one version label never names two contents (IC-16). The service derives the state from
  the version history it already keeps; it stores no flag and bumps no version.
- **Boundary:** this shows a modification; it does not prove that a pack *is* an upstream release (#773), retire
  #818's built-in guard, change precedence (A, B), or honour pins (gaps 4 and 5). Each is a later Mission.

## Domain Language

| Term | Meaning | Avoid |
|---|---|---|
| version history | The `(pack_version, revision, registeredAt)` entries a pack name was registered with (IC-16, ADR-0065 D9) | "audit log" |
| registered revision | The revision the version history records for the stored pack's `pack_version` | "release digest", "upstream revision" |
| modified since registered | The stored revision differs from the registered revision | "dirty", "tampered", "unofficial" |
| unrecorded | The history holds no entry for the stored `pack_version` (a built-in pack, or a pack never written through the service) | "unregistered" (the pack is configured) |
| restore | A same-version registration whose content equals the registered revision | "rollback", "downgrade" |
| granular write | A per-artifact or per-relationship write or removal | "partial registration" |

## User Scenarios & Testing *(mandatory)*

### User Story 1: a reader sees that a stored pack was modified since it was registered (Priority: P1)

An org pack is registered at `1.0.0`. An operator then replaces one of its directives through the per-artifact write.
A client reading the pack, the offering or an activation's packs sees that the pack at `1.0.0` is no longer the
content `1.0.0` was registered with.

**Why this priority**: it is the gap. Without it a locally modified pack passes as the release (Q2).

**Independent Test**: register a pack, read it (not modified, registered revision equal to the revision), write one
directive through the per-artifact path, read it again (modified, registered revision unchanged, revision moved).

**Acceptance Scenarios**:

1. **Given** a pack registered at `1.0.0` and not written since, **When** it is read, **Then** the answer says it is
   not modified since registered, and its registered revision equals its revision.
2. **Given** that pack after a per-artifact write, **When** it is read by `getPack`, the offering or the activation's
   packs read, **Then** each answer says it is modified since registered, and `getPack` names the registered revision,
   which differs from the revision.
3. **Given** a built-in pack, or an org pack placed as files and never written through the service, **When** it is
   listed by the offering (and, for the placed pack, read by `getPack`), **Then** it is not modified since registered and carries no registered revision (unrecorded).
4. **Given** an org pack placed as files with no history entry, **When** a granular write changes it, **Then** the
   pack as it stood before the write becomes the registered revision of its version, and the pack now reads as
   modified since registered.

### User Story 2: an operator restores the registered release at its own version (Priority: P1)

The operator decides the local edit was a mistake and re-registers the release archive, `1.0.0` as published.

**Why this priority**: without it, the only way back is a delete and re-install, which its dependents refuse.

**Independent Test**: after the modification of Story 1, register the original `1.0.0` archive. It is accepted, the
pack reads as not modified, and a `1.0.0` archive with any other content is still refused.

**Acceptance Scenarios**:

1. **Given** a pack modified since registered at `1.0.0`, **When** the archive whose content equals the registered
   revision is registered at `1.0.0`, **Then** the registration succeeds with outcome `replaced`, and the pack reads
   as not modified since registered.
2. **Given** the same pack, **When** a `1.0.0` archive with other content is registered, **Then** it is refused `409
   pack_version_conflict`, as today.
3. **Given** a pack stored at `1.1.0`, **When** the registered content of `1.0.0` is sent, **Then** it is refused as
   not newer, as today: a restore is at the stored version only.

### User Story 3: a granular write names the activations it affects (Priority: P2)

An operator removes a directive that an activation has in force, through the per-artifact `DELETE`. The answer names
that activation, as a whole-pack registration that removed it would.

**Why this priority**: Q4 "availability is not adoption": a change of force must not be silent, whichever path made
it.

**Independent Test**: with one stored activation over the pack, add, replace and remove artifacts and edges through the
granular writes; each answer's notices name the activation exactly when its in-force set changed.

**Acceptance Scenarios**:

1. **Given** an activation over a pack, **When** a granular write removes a directive the activation has in force,
   **Then** the answer's notices name the activation.
2. **Given** the same, **When** a granular write replaces only that directive's body, **Then** the notices name no
   activation (the notice compares the in-force set and each winner's pack, level and policy, as for a registration),
   and the pack reads as modified since registered.
3. **Given** the same, **When** a relationship write changes nothing in force, **Then** the answer carries notices with
   every list empty.

### User Story 4: the records agree on deactivating an extendable artifact (Priority: P3)

A pack author reading ADR-0012 or the `MutabilityLevel` javadoc learns what the service does: a project may deactivate
an `extendable` artifact; only `locked` (and a required item) refuses it.

**Why this priority**: records only (gap 6); the code is already right.

**Independent Test**: ADR-0012 decision 1 and the javadoc carry the annotation; no code or test changes.

**Acceptance Scenarios**:

1. **Given** ADR-0012 decision 1's table, **When** read, **Then** an annotation says deactivation is the project's
   activation choice (ADR-0030 d1), refused only for a locked or required target, and the table's Deactivate column
   is read with it.

### Edge Cases

- Two labels of one version (`1.0`, `1.0.0`): the registered revision is looked up by PEP 440 equality, as the history
  matches labels.
- A history file that cannot be read: the read refuses `500 pack_unreadable`, as a write does; it is never read as
  empty (design §5.4, an Operator question).
- A dry-run registration: the result says what the write would leave; a created or replaced pack is never modified.
- A registration that is `unchanged` because it re-sends the modified content: the pack stays modified since registered.
- A restore is judged as every replacement is (preconditions, mutability, inbound references, impact); only the version
  order changes.
- A pin on `1.0.0` keeps matching a modified `1.0.0`: the read shows the modification; revision pins are gap 4.

## Requirements *(mandatory)*

### Functional Requirements

| ID | Title | User Story | Priority | Status | Delivery | No-op passable? |
|----|-------|------------|----------|--------|----------|-----------------|
| FR-001 | Modified since registered on the pack read | As a client, I want `getPack` to answer whether the stored pack is modified since registered and, when the history records its version, the registered revision, so that a modified pack cannot pass as its release. | High | Open | build | no |
| FR-002 | On the offering and the activation's packs read | As a client, I want every offering entry and every pack of an activation's closure to answer the same two facts, so that I see a modification wherever I list packs. | High | Open | build | no |
| FR-003 | Derived, never stored | As the Architect, I want the state derived on read from the stored revision and the version history, with no stored flag, no new file and no version bump, so that it cannot drift from the content. | High | Open | build | no |
| FR-004 | Unrecorded is not modified | As a client, I want a pack whose version the history does not record (a built-in pack, or one never written through the service) answered as not modified and with no registered revision, so that "unrecorded" is distinguishable from "registered and unchanged". | Medium | Open | build | no |
| FR-005 | A granular write records the baseline first | As the operator, I want a granular write to a pack whose version the history does not record to record the pack as it stood before the write (the existing heal rule), so that a pack placed as files reads as modified after its first edit through the service (subject to the Operator's design §11 D4). | High | Open | build | no |
| FR-006 | Restore at the same version | As an operator, I want a registration at the stored `pack_version` whose content equals the registered revision accepted as a replacement, so that the registered release can be restored without a delete. | High | Open | build | no |
| FR-007 | Other same-version content still refused | As a client, I want every other same-version or older registration refused `409 pack_version_conflict` as today, so that IC-16 and the forward order (ADR-0081 D2) hold. | High | Open | ratchet | yes |
| FR-008 | Granular writes return notices | As a client, I want the per-artifact writes, the per-artifact `DELETE`, the relationship write and the relationship `DELETE` to answer the registration's notices (`PackRegistrationNotices`), `activationsAffected` included, judged by the same rule, so that no change of force is silent. | High | Open | build | no |
| FR-009 | Contract records the change | As a consumer, I want the contract to describe the new members, the restore and the write answers, with a changelog fragment, examples and scenarios, so that a generated client and a reader learn it from the contract (ADR-0022). | High | Open | build | no |
| FR-010 | Decision recorded | As the Architect, I want the decision recorded as ADR-0093, amending ADR-0081 decisions 2 and 9 and ADR-0065 D9, so that the history's second use is ruled and traceable (check: ADR-0093 exists and the two ADRs carry amendment notes). | High | Open | build | no |
| FR-011 | Gap 6 records corrected | As a pack author, I want ADR-0012 decision 1 and the `MutabilityLevel` javadoc annotated so that they say an `extendable` artifact may be deactivated and only a locked or required one is protected (check: both carry the annotation; no code changes). | Low | Open | build | no |
| FR-012 | Docs and divergence register follow | As a reader, I want DIV-602, the compose guide and the registration docs to describe the restore and the derived state, so that no record keeps saying the history is "for label reuse only". | Medium | Open | build | no |

### Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Additive read | 0 existing members of `OfferingPack` or `PackRegistration` change meaning or become absent; the two new members are additions. | Compatibility | High | Open |
| NFR-002 | Read cost | A pack read computes the state with at most 1 history-file read per listed pack in the writable root and at most 1 revision per pack whose history records its version; 0 additional composes. | Performance | High | Open |
| NFR-003 | Write cost | Naming activations on a granular write adds 0 composes and 0 listings of the configured locations to what the write's impact check already does (`PerArtifactImpactTest`'s listing bound holds); it reads the stored activations once more, as a registration does. | Performance | High | Open |
| NFR-004 | Round trip | The whole-pack round trip reports 0 differences over the example packs; no pack file or packs-contract schema changes. | Reliability | High | Open |
| NFR-005 | One release, no consumer change | The change ships in one Charter release and needs 0 changes in Core or Open Packs to ship. | Delivery | High | Open |

### Constraints

| ID | Title | Constraint | Category | Priority | Status |
|----|-------|------------|----------|----------|--------|
| C-001 | Architect's ruling | The five points of the 2026-12-21 ruling are fixed; the design settles their shape only. | Governance | High | Open |
| C-002 | No stored flag, no version bump | Nothing new is persisted beyond the existing version history; no write rewrites `pack.yaml`. | Technical | High | Open |
| C-003 | Out of scope | Retiring #818's `ReadOnlyLevel`, A+B (levels removed, preset floor as a union), gaps 4 and 5, and proving a pack is the upstream release (#773) are later Missions. | Business | High | Open |
| C-004 | Canonical model | One shape, no legacy reader and no deprecation window; tests and examples carry only the canonical shape, except refusal tests. | Technical | High | Open |
| C-005 | Contract rules | The charter contract follows ADR-0022 (0.x); the change adds a fragment under `contracts/charter/changes/`. The packs contract is unchanged. | Technical | High | Open |
| C-006 | Independent of rc.7 | Nothing here gates or changes the rc.7 candidate; the release of this change is later and the Operator's. | Business | Medium | Open |

### Key Entities

- **Version history entry**: `(pack_version, revision, registeredAt)`, at most one revision per label.
- **Registration state** (derived, never stored): the registered revision, if any, and whether the stored revision
  differs from it.
- **Notices**: the registration's floor, lock and affected-activation lists, now also on the granular writes.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: After one granular write to a registered pack, 3 of 3 pack reads (`getPack`, the offering, the
  activation's packs) say it is modified since registered; before the write, 0 of 3 do. — [build] · no-op passable: no
- **SC-002**: The registered release is restored at its own version in 1 registration, with no delete, and every
  other same-version content is still refused. — [build] · no-op passable: no
- **SC-003** (with design §11 D3 as recommended): 4 of 4 granular write operation families (artifact write, artifact delete, relationship write,
  relationship delete) answer the activations they affect, and 0 answer one they do not. — [build] · no-op passable: no
- **SC-004**: 0 records in this repository still say the version history serves label reuse only, or that an
  `extendable` artifact cannot be deactivated. — [build] · no-op passable: no

## Assumptions

- Open Packs keeps registering whole packs; nothing changes for it. Its org packs are the main beneficiaries of the
  read (opposed lens, gap 3).
- Core reads pack YAML directly today, so it is unaffected until it reads the service; a client generated from the new
  contract needs a service of this release or later (the required member).
- No charter issue is filed for this Mission yet; the dispatcher files or names one before the PR (design §11).
