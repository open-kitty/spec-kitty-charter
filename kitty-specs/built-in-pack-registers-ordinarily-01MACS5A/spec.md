# Mission Specification: A built-in pack registers like any other pack

**Mission Branch**: `feat/keystone-s1-retire-level-guard` (planning on `kitty/mission-built-in-pack-registers-ordinarily-01MACS5A`)
**Created**: 2026-12-21
**Status**: Design at the plan point; the §11 calls await the dispatcher, the Architect and the Operator
**Input**: Keystone step S1. The Architect's ruling C of 2026-12-21 ("then #818's level guard is retired"), sequenced by
the Architect's ruling in the question dialogs of the Custodian Lab dispatcher session ("Then retire #818's
ReadOnlyLevel"), relayed by the dispatcher, who confirmed "start S1 as a Mission once #835 lands". #835 (Keystone C,
ADR-0093) has landed. Design: [design.md](design.md).

## Intent Summary

The commission is the confirmed intent: it names the objective, the rulings, the scope and what stays. So discovery
ran in brief-intake mode, with no further question. The rulings fix R1 and R4 to R7; R2 and R3 are Charter's readings
(design §0). The design's own choices (DC1 to DC12) go to the dispatcher, the Architect and the Operator at the plan point (design §11), not to a
discovery interview.

- **Primary actor:** an operator or a product installer that provisions packs, such as the foundation pack, through
  the Charter service. **Secondary:** a client that reads packs, such as Spec Kitty Core through the generated client.
- **Trigger:** a registration, a per-artifact or relationship write, a removal or a `getPack` of a pack whose
  `pack.yaml` declares `pack_level: built-in`.
- **Outcome:**
  - a built-in pack is registered, replaced, written per artifact, removed and read through `getPack` and its
    document read exactly as any other pack is;
  - a local modification of it shows on read (`registrationState`, ADR-0093), so it cannot pass as the release it was
    registered as;
  - a pack in a read-only storage location is still refused, at whatever level, by the storage check.
- **Rule that always holds:** the pack level decides no write and no read (Keystone D3, "A pack is a pack"). Authored
  integrity (`open`, `extendable`, `locked`) is unchanged and never depended on the level (Q3).
- **Boundary:** this retires a refusal. It does not prove a pack is an upstream release (#773's digest waits), change
  precedence or composition by level (S2), rename or remove `PackLevel`, add a first-start provisioning, or add any
  new read-only marker.

## Domain Language

| Term | Meaning | Avoid |
|---|---|---|
| pack level | The `pack_level` a `pack.yaml` declares (`built-in`, `org`, `project`): a placement label after this Mission, deciding no write or read | "tier", "trust level" |
| level guard | #818's `ReadOnlyLevel`: the refusal `409 registration_conflict` of every write into a pack at the built-in level, and the `404` of `getPack` and its document read | "read-only pack" |
| read-only location | A pack whose directory the service does not own: linked from outside the configuration root, or outside the writable root (ADR-0038 as amended; ADR-0081 D8) | "read-only level" |
| ordinary registration | The whole-pack registration of ADR-0065 and ADR-0081, the same for every pack | "built-in provisioning" |
| registration state | ADR-0093's `unrecorded`, `registered` or `modified` | "official", "tampered" |

## User Scenarios & Testing *(mandatory)*

### User Story 1: an installer registers the foundation pack through ordinary registration (Priority: P1)

A product installer registers a released built-in pack, then an org pack that depends on it, into an empty
configuration root, by `PUT /packs/{packId}` or `POST /packs`, as it registers any pack.

**Why this priority**: this is #773 and the Keystone D3 direction: "Register conforming published offerings through
normal supported Charter capabilities; do not require reclassification or direct storage manipulation."

**Independent Test**: register charter's example `built-in` pack from an archive into an empty root, then `org-base`,
which depends on it. Both succeed, and `getPack` reads each as `registered`.

**Acceptance Scenarios**:

1. **Given** an empty configuration root, **When** an archive whose `pack.yaml` declares `pack_level: built-in` is
   registered, **Then** the job ends `succeeded` with outcome `created`, and `getPack` answers `200` with
   `level: built-in` and `registrationState: registered`.
2. **Given** that pack, **When** an org pack that depends on it is registered, **Then** it succeeds.
3. **Given** that pack, **When** a newer release of it is registered, **Then** it is `replaced`, under the version
   order of ADR-0081 D2 and the restore of ADR-0093, as for any pack.
4. **Given** a built-in pack stored at `1.0.0`, **When** an upload of the same `pack_id` declares `pack_level: org`,
   **Then** it is still refused `422 validation_failed` ("a replace keeps the level"), as today (design DC4).

### User Story 2: an operator edits a built-in pack piecemeal and sees that it is modified (Priority: P1)

An operator hotfixes one directive of a stored built-in pack through the per-artifact write. The write is accepted
as for any pack, and every read says the pack is no longer the content recorded for its version.

**Why this priority**: Q2 keeps granular writes and asks that a locally modified pack not pass as an unchanged
release. C makes that visible, so the level guard is no longer needed for it.

**Independent Test**: on a stored built-in pack, `PUT` one directive, then read the pack, the offering and an
activation's packs.

**Acceptance Scenarios**:

1. **Given** a built-in pack placed as files or registered, **When** a per-artifact write, a relationship write or
   either granular `DELETE` changes it, **Then** it is done and answers the registration's notices (ADR-0093), as for
   an org pack.
2. **Given** that pack after the write, **When** it is read by `getPack`, the offering or an activation's packs read,
   **Then** each answers `registrationState: modified`.
3. **Given** a built-in pack with an artifact its own `policy.yaml` locks, **When** the pack itself writes that
   artifact, **Then** the write is allowed, as for any pack (a pack's own policy never binds it, B8); **and when** a
   pack built on it overrides that artifact, **Then** that is still refused, by the lock (Q3).
4. **Given** an org pack that locks an artifact of the built-in pack it builds on, **When** the built-in pack's copy is
   written, **Then** the write is allowed and the notices name the affected activations; the org pack's dependents
   still cannot override it (design §4, DC12, for the Architect).
5. **Given** a built-in pack placed as files, reading `unrecorded`, **When** a granular write changes it, **Then** it
   reads `modified`; **and when** the same files are uploaded at the same version, **Then** it reads `registered`.

### User Story 3: an operator removes a built-in pack (Priority: P2)

An operator uninstalls a built-in pack that nothing depends on, to run with another offering or an empty catalogue.

**Why this priority**: B5 of 2026-12-19 asks that Charter run with alternative offerings or an empty catalogue; today
a registered or placed built-in pack can never be removed.

**Independent Test**: `DELETE /packs/{packId}` on a built-in pack with no dependents.

**Acceptance Scenarios**:

1. **Given** a built-in pack stored in the pack domain with no dependents, **When** it is deleted, **Then** it is
   removed (`204`).
2. **Given** a built-in pack an org pack depends on, **When** it is deleted, **Then** it is refused
   `409 pack_has_dependents`, as for any pack.

### User Story 4: a pack in a read-only location is still refused (Priority: P1)

A deployer links a pack into the pack domain from outside the configuration root, or configures one outside the
writable root. Whatever its level, the service does not write or remove it.

**Why this priority**: the evaluation, accepted by ruling C: "ADR-0081's read-only-location check is a storage concern
and stays." Retiring the level guard must not open a storage location the service does not own.

**Independent Test**: a built-in pack and an org pack in a read-only location; each write and the removal are refused
by the storage check, with the storage check's own answer and detail, and nothing changes.

**Acceptance Scenarios**:

1. **Given** a built-in pack in a fixed location outside the writable root, **When** it is deleted, **Then** it is
   refused `409 registration_conflict` with the detail "is in a read-only location", and nothing changes.
2. **Given** a built-in pack linked from outside the configuration root, **When** a per-artifact write targets it,
   **Then** it is refused by the storage check (`500 pack_unreadable`, "read-only through the service"), and nothing
   is written.
3. **Given** a pack domain that is itself a link to a directory outside the configuration root, **When** a pack in it
   is removed or a new pack is created in it, **Then** it is refused by the storage check, and nothing outside the
   configuration root is written or deleted.
4. **Given** the same packs at the org level, **Then** every answer is the same: the check does not read the level.

### Edge Cases

- **Where built-in packs sit by default:** in the writable `<config-root>/packs`, so no storage check applies and
  every lifted refusal is visible (design §3.1).
- **A pack placed as files that declares `built-in`:** it reads `unrecorded` until its first service write, which
  records its baseline (ADR-0093 decision 2), as any placed pack.
- **A registration that declares `built-in` over a stored org pack:** refused `422` by the identity check (a replace
  keeps the level), as an `org` upload over a stored `built-in` pack is.
- **Dependents:** removing a built-in pack another pack depends on is `409 pack_has_dependents`.
- **Presets of a built-in pack:** their `pack` link now leads to a pack read that answers `200`, not `404`.
- **A write that would also be refused on other grounds:** which refusal answers stays outside the contract, as #818
  recorded; the level is no longer one of the grounds.

## Requirements *(mandatory)*

### Functional Requirements

| ID | Title | User Story | Priority | Status | Delivery | No-op passable? |
|----|-------|------------|----------|--------|----------|-----------------|
| FR-001 | Registration ignores the level | As an installer, I want a whole-pack registration (`PUT /packs/{packId}`, `POST /packs`) of a pack that declares `built-in` judged exactly as any other registration, so that the foundation pack enters through ordinary registration. | High | Open | build | no |
| FR-002 | Granular writes ignore the level | As an operator, I want the per-artifact writes, the relationship write and both granular `DELETE`s into a built-in pack judged exactly as into any pack, so that the level decides no mutability (Q2, D3). | High | Open | build | no |
| FR-003 | Removal ignores the level | As an operator, I want `DELETE /packs/{packId}` of a built-in pack judged exactly as for any pack (dependents, compose, location), so that a built-in pack can be uninstalled. | High | Open | build | no |
| FR-004 | Reads ignore the level | As a client, I want `getPack` and `getPackDocument` to answer a built-in pack as any pack, with its level, revision and registration state, so that no read hides a pack by its level. | High | Open | build | no |
| FR-005 | The level is answered on the pack read | As a client, I want `PackRegistration.level` to admit `built-in`, so that the read and the registration result can name a built-in pack. | High | Open | build | no |
| FR-006 | The storage check holds on every path | As a deployer, I want a pack in a read-only location refused by the storage check on every write path, with today's codes and details, at every level, so that the service never writes a directory it does not own. That includes a pack in a pack domain linked from outside the configuration root, which the create and the removal do not check today (design §3.3). | High | Open | build | no |
| FR-007 | Integrity is unchanged | As a pack author, I want my `locked` and `extendable` artifacts protected from the packs built on mine exactly as today, so that retiring the level guard changes no integrity guarantee (Q3). | High | Open | ratchet | yes |
| FR-008 | The guard is gone, not hidden | As a maintainer, I want `ReadOnlyLevel` and every call to it deleted, with no replacement rule keyed on the level, so that no write or read path can refuse by level. | High | Open | build | no |
| FR-009 | Contract and scenarios follow | As a consumer, I want the contract's prose, the changed enum, the scenarios and the changelog fragments to describe the new behaviour, and to say that rc.7's "a built-in pack changes only by replacing its files" no longer holds, so that a generated client and a reader learn it from the contract (ADR-0022). | High | Open | build | no |
| FR-010 | Records follow | As the Architect, I want ADR-0065 D3's read-only rule superseded, the operator decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` recorded as superseded, ADR-0081 D8 amended and ADR-0093 cross-referenced, separating the ruled points from Charter's design calls, so that no record still says a built-in pack is read-only. | High | Open | build | no |
| FR-011 | Guides follow | As an operator, I want the run-the-service and compose-packs guides and the status-code reference to say how a built-in pack is registered, written and removed, so that the documented journey matches the service. | Medium | Open | build | no |

### Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | No new guard | The change adds 0 refusal codes, 0 new checks and 0 stored fields, and removes 1 rule (`ReadOnlyLevel`) and its 3 call sites plus the 1 read refusal. | Simplicity | High | Open |
| NFR-002 | Integrity independence | 0 classes of the integrity model (`MutabilityPolicySource`, `PerPackPolicy`, `ScopedPolicies`, `EdgeIndexRules`, the activation lock and floor checks in `DocumentRules`) read `PackLevel` before or after the change. | Reliability | High | Open |
| NFR-003 | Round trip | The whole-pack round trip reports 0 differences over the example packs. No pack file and no packs-contract schema changes. | Reliability | High | Open |
| NFR-004 | No added cost | A write or a read adds 0 composes and 0 listings to what it does today (the guard's listing lookup is removed). | Performance | Medium | Open |
| NFR-005 | One release, no consumer change needed to ship | The change ships in one Charter release and needs 0 changes in Core or Open Packs to ship. | Delivery | High | Open |

### Constraints

| ID | Title | Constraint | Category | Priority | Status |
|----|-------|------------|----------|----------|--------|
| C-001 | Rulings | The ruled points R1 and R4 to R7 (design §0) are fixed; R2 and R3 are Charter's readings. Charter's design calls DC1 to DC12 await the answers of design §11, and stay open review items for the pre-merge review. | Governance | High | Open |
| C-002 | The storage check stays | ADR-0081's read-only-location check (D8, P9) and ADR-0038's read-only link rule are unchanged, in code, code and detail. | Technical | High | Open |
| C-003 | Out of scope | Composition and precedence by level, `pack_level_violation`, `PackLevel` itself (S2); #773's proof of the upstream release (waits, dialog Q7); first-start provisioning (#773 option 3); a renamed level (#773 option 2); a non-level read-only marker. | Business | High | Open |
| C-004 | Canonical model | One behaviour, no transition flag and no legacy reader. Tests and examples carry the canonical shape; a refusal test stays only where it tests a refusal that remains. | Technical | High | Open |
| C-005 | Contract rules | The charter contract follows ADR-0022 (0.x) with fragments under `contracts/charter/changes/`; a new response enum value is `### Breaking` (`docs/development/rest-resource-conventions.md`). The packs contract is unchanged. | Technical | High | Open |
| C-006 | Sequencing | After C (#835, landed) and before S2. S2 relies on this Mission (design §10). | Business | High | Open |

### Key Entities

- **Pack level** (`PackLevel`): unchanged as a value; after this Mission a placement label read by storage placement,
  the identity check of a replace and, until S2, composition.
- **Read-only location**: a storage fact of a pack's directory, judged by the store on each write path.
- **Registration state**: ADR-0093's derived state, now answered for built-in packs by `getPack` too.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Of the 16 pack write and read operations that refuse a built-in pack today (14 writes, `getPack`,
  `getPackDocument`), 0 refuse it after the change, and each answers a built-in pack exactly as it answers the same
  request on an org pack. — [build] · no-op passable: no
- **SC-002**: The foundation journey of #773 (a built-in pack registered from an archive into an empty root, then an
  org pack that depends on it) passes in 1 contract scenario. — [build] · no-op passable: no
- **SC-003**: A pack in a read-only location, a linked-out pack domain included, is refused on 4 of 4 write paths
  (create, replace, granular write, removal) at both the built-in and the org level, with each path's code. — [build]
  · no-op passable: no
- **SC-004**: After one granular write to a built-in pack, 3 of 3 pack reads answer `modified`. — [build] · no-op
  passable: no
- **SC-005**: 0 records in this repository's ADRs, guides, contract prose and status-code reference still say a
  built-in pack is read-only or cannot be registered, except dated history (changelogs, notes kept as written). —
  [build] · no-op passable: no

## Assumptions

- Open Packs needs no change: its seven built-in packs keep `pack_level: built-in`, and may now be registered.
- Core reads pack YAML today and is unaffected until it reads the service. A client generated from this contract
  reads `built-in` in `PackRegistration.level`.
- Issues: the PR refers to #773 and #818, and closes #773 if the Operator so answers (design §11 DC9), re-pointing its
  references to Wayfinder's open decisions. #773's questions 4 and 5 go to Keystone §15 and "Not done". No issue is
  filed.
- Unserved after S1: no Charter-mediated read-only offering exists (design §11 DC7); it stays open.
