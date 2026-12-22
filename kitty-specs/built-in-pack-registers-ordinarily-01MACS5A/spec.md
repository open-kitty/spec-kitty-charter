# Mission Specification: A built-in pack registers like any other pack

**Mission Branch**: `feat/keystone-s1-retire-level-guard` (planning on `kitty/mission-built-in-pack-registers-ordinarily-01MACS5A`)
**Created**: 2026-12-21
**Status**: Design decided at the plan point (design §11); in tasks
**Input**: Keystone step S1. The Architect's ruling C of 2026-12-21 ("then #818's level guard is retired"), relayed by
the dispatcher; the Operator's direction and rulings of 2026-12-21 in the Forward Bearings charter session (design
§0, R8). #835 (Keystone C, ADR-0093) has landed. Design: [design.md](design.md).

*The Mission's name is fixed at creation and predates the Operator's ruling on wording. Read it as: the pack level
decides no registration. Elsewhere these records say "the foundation packs" (ordinary packs that are published and
recommended for initial provisioning) or "a pack", and say "a pack that declares `pack_level: built-in`" only where
they describe the code being removed.*

## Intent Summary

The commission is the confirmed intent, and the rulings fix its points (design §0). Discovery ran in brief-intake mode.
Charter's design calls were answered on 2026-12-21 (design §11; Decision Moments in `decisions/`).

- **Primary actor:** an operator or a product installer that provisions packs, the foundation packs among them,
  through the Charter service. **Secondary:** a client that reads packs, such as Spec Kitty Core through the
  generated client.
- **Trigger:** a registration, a per-artifact or relationship write, a removal or a pack read of a pack whose
  `pack.yaml` declares `pack_level: built-in`, which today is refused.
- **Outcome:**
  - every pack is registered, replaced, written per artifact, removed and read through `getPack` and its document read
    by the same rules, whatever level its `pack.yaml` declares;
  - the registration result and `getPack` no longer answer a level;
  - a local modification shows on read (`registrationState`, ADR-0093), so a pack cannot pass as the release it was
    registered as;
  - a pack in a location the service does not own is refused by the storage check on every write path, a pack domain
    linked out of the configuration root included.
- **Rule that always holds:** "A pack is a pack" (the Operator, 2026-12-21; Keystone D3). The pack level decides no
  write, registration or read. Legitimate guarantees come from authored integrity, dependencies, activation and
  authorisation, never from another tier.
- **Boundary:** S1 retires the level guard and the level of the registration result. It does not retire the level's
  other uses (composition, placement, the descriptor), which are S2's; it does not prove a pack is an upstream release
  (#773's proof waits), add provisioning or add a read-only marker.

## Domain Language

| Term | Meaning | Avoid |
|---|---|---|
| foundation packs | Ordinary packs that are published and recommended for initial provisioning | "built-in packs", "bundled packs" |
| pack level | The `pack_level` a `pack.yaml` declares; being retired as a driver of behaviour (S1 for writes, registration and reads; S2 for the rest) | "tier", "trust level" |
| level guard | #818's `ReadOnlyLevel`: the refusal of every write into a pack that declares `pack_level: built-in`, and the `404` of its pack read | "read-only pack" |
| read-only location | A pack directory the service does not own: linked from outside the configuration root, in a pack domain linked out, or outside the writable root (ADR-0038 as amended; ADR-0081 D8) | "read-only level" |
| registration state | ADR-0093's `unrecorded`, `registered` or `modified` | "official", "tampered" |

## User Scenarios & Testing *(mandatory)*

### User Story 1: an installer registers the foundation packs (Priority: P1)

A product installer registers the foundation packs, then an org pack that depends on them, into an empty configuration
root, by `PUT /packs/{packId}` or `POST /packs`, as it registers any pack.

**Why this priority**: #773 and Keystone D3: "Register conforming published offerings through normal supported Charter
capabilities; do not require reclassification or direct storage manipulation."

**Independent Test**: register charter's example pack `built-in` (it declares `pack_level: built-in` and stands in for
a foundation pack, ADR-0070) from an archive into an empty root, then `org-base`, which depends on it.

**Acceptance Scenarios**:

1. **Given** an empty configuration root, **When** an archive whose `pack.yaml` declares `pack_level: built-in` is
   registered, **Then** the job ends `succeeded` with outcome `created`, and `getPack` answers `200` with
   `registrationState: registered` and no `level`.
2. **Given** that pack, **When** an org pack that depends on it is registered, **Then** it succeeds.
3. **Given** that pack, **When** a newer release of it is registered, **Then** it is `replaced`, under ADR-0081 D2's
   version order and ADR-0093's restore.
4. **Given** that pack stored, **When** an upload of the same `pack_id` declares another `pack_level`, **Then** it is
   refused `422 validation_failed` ("a replace keeps the level"), as today (DC4, design §5.1).

### User Story 2: an operator edits a pack piecemeal and sees that it is modified (Priority: P1)

An operator hotfixes one directive of a stored foundation pack through the per-artifact write. It is accepted as for
any pack, and every read says the pack is no longer the content recorded for its version.

**Why this priority**: Q2 keeps granular writes and asks that a locally modified pack not pass as an unchanged
release. ADR-0093 makes that visible, so the level guard is not needed for it.

**Independent Test**: on a stored pack that declares `pack_level: built-in`, `PUT` one directive, then read the pack,
the offering and an activation's packs.

**Acceptance Scenarios**:

1. **Given** a stored foundation pack, **When** a per-artifact write, a relationship write or either granular `DELETE`
   changes it, **Then** it is done and answers the registration's notices (ADR-0093).
2. **Given** that pack after the write, **When** it is read by `getPack`, the offering or an activation's packs read,
   **Then** each answers `registrationState: modified`.
3. **Given** a pack with an artifact its own `policy.yaml` locks, **When** the pack itself writes that artifact, **Then**
   the write is allowed (a pack's own policy never binds it, B8); **and when** a pack built on it overrides that
   artifact, **Then** that is still refused, by the lock (Q3).
4. **Given** an org pack that locks an artifact of a pack it builds on, **When** the source pack's copy is written,
   **Then** the write is allowed and the notices name the affected activations; the org pack's dependents still cannot
   override it (design §4, DC12, accepted by the Architect).
5. **Given** a foundation pack placed as files, reading `unrecorded`, **When** a granular write changes it, **Then** it
   reads `modified`; **and when** the same files are uploaded at the same version, **Then** it reads `registered`.

### User Story 3: an operator removes a foundation pack (Priority: P2)

An operator uninstalls a foundation pack that nothing depends on, to run with another offering or an empty catalogue.

**Why this priority**: B5 of 2026-12-19: Charter must run with alternative offerings or an empty catalogue.

**Acceptance Scenarios**:

1. **Given** a foundation pack in the pack domain with no dependents, **When** it is deleted, **Then** it is removed
   (`204`).
2. **Given** a foundation pack an org pack depends on, **When** it is deleted, **Then** it is refused
   `409 pack_has_dependents`.

### User Story 4: a pack in a read-only location is still refused (Priority: P1)

A deployer links a pack, or the whole pack domain, into the configuration root from outside it, or configures a pack
outside the writable root. Whatever its level, the service writes and removes nothing there.

**Why this priority**: Keystone D3: "Retain genuine read-only guarantees". Retiring the level guard must not open a
location the service does not own; today the level guard alone stops one such removal (design §3.3).

**Acceptance Scenarios**:

1. **Given** a pack in a fixed location outside the writable root, **When** it is deleted, **Then** it is refused
   `409 registration_conflict` with the detail "is in a read-only location", and nothing changes.
2. **Given** a pack linked from outside the configuration root, **When** a per-artifact write targets it, **Then** it
   is refused `500 pack_unreadable` ("read-only through the service"), and nothing is written.
3. **Given** a pack domain that is a link to a directory outside the configuration root, **When** a pack in it is
   removed or a new pack is created in it, **Then** it is refused by the storage check, and nothing outside the
   configuration root is written or deleted.
4. **Given** each of these packs at any declared level, **Then** every answer is the same.

### Edge Cases

- **Where the foundation packs sit by default:** in the writable `<config-root>/packs`, so no storage check applies and
  every lifted refusal is visible (design §3.1).
- **A pack placed as files:** it reads `unrecorded` until its first service write records its baseline (ADR-0093).
- **A registration that changes the declared level of a stored pack:** refused `422` by the identity check (DC4).
- **Dependents:** removing a pack another pack depends on is `409 pack_has_dependents`.
- **Presets:** a preset's `pack` link to a pack that declares `pack_level: built-in` now leads to a read that answers
  `200`.
- **A write that would also be refused on other grounds:** which refusal answers stays outside the contract; the level
  is no longer one of the grounds.

## Requirements *(mandatory)*

### Functional Requirements

| ID | Title | User Story | Priority | Status | Delivery | No-op passable? |
|----|-------|------------|----------|--------|----------|-----------------|
| FR-001 | Registration ignores the level | As an installer, I want a whole-pack registration (`PUT /packs/{packId}`, `POST /packs`) judged by the same checks whatever level the pack declares, so that the foundation packs enter through ordinary registration. | High | Open | build | no |
| FR-002 | Granular writes ignore the level | As an operator, I want the per-artifact writes, the relationship write and both granular `DELETE`s judged by the same checks whatever level the pack declares, so that the level decides no mutability (Q2, D3). | High | Open | build | no |
| FR-003 | Removal ignores the level | As an operator, I want `DELETE /packs/{packId}` judged by the same checks (dependents, compose, location) whatever level the pack declares, so that any pack can be uninstalled. | High | Open | build | no |
| FR-004 | Reads ignore the level | As a client, I want `getPack` and `getPackDocument` to answer every configured pack, with its revision and registration state, so that no read hides a pack by its level. | High | Open | build | no |
| FR-005 | The registration result answers no level | As a client, I want `PackRegistration` (`getPack` and the registration result) without a `level` member, so that the contract carries no level for a registration (the Operator's DC2 ruling). | High | Open | build | no |
| FR-006 | The storage check holds on every path | As a deployer, I want a pack in a read-only location refused on every write path, with each path's code, at every level, a pack domain linked out of the configuration root included, so that the service never writes or deletes a directory it does not own. | High | Open | build | no |
| FR-007 | Integrity is unchanged | As a pack author, I want my `locked` and `extendable` artifacts protected from the packs built on mine exactly as today, so that retiring the level guard changes no integrity guarantee (Q3). | High | Open | ratchet | yes |
| FR-008 | The guard is gone, not replaced | As a maintainer, I want `ReadOnlyLevel` and every call to it deleted, with no replacement rule keyed on the level or on another tier, so that no write or read path refuses by level. | High | Open | build | no |
| FR-009 | Contract and scenarios follow | As a consumer, I want the contract's prose, the removed member, the examples, the scenarios and the changelog fragments to describe the new behaviour, and to say that rc.7's "a built-in pack changes only by replacing its files" no longer holds (ADR-0022). | High | Open | build | no |
| FR-010 | Records follow | As the Architect, I want ADR-0094 to record the retirement, superseding ADR-0065 D3's read-only rule, the operator decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1, amending ADR-0081 D8 and cross-referencing ADR-0093, with the ruled points kept apart from Charter's design calls. | High | Open | build | no |
| FR-011 | Guides follow | As an operator, I want the guides and the status-code reference to describe registering the foundation packs as ordinary packs, so that the documented journey matches the service. | Medium | Open | build | no |

### Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | No new guard | The change adds 0 refusal codes, 0 tier or classification checks and 0 stored fields; it removes 1 rule (`ReadOnlyLevel`), its 3 call sites, 1 read refusal and 1 response member. | Simplicity | High | Open |
| NFR-002 | Integrity independence | 0 classes of the integrity model (`MutabilityPolicySource`, `PerPackPolicy`, `ScopedPolicies`, `EdgeIndexRules`, the activation lock and floor checks in `DocumentRules`) decide by `PackLevel` before or after the change: no decision reads the pack level. `EdgeIndexRules` reads it only for the text of its `override_not_permitted` message (`EdgeIndexRules`, where it builds that detail), a residual use that S2 retires. | Reliability | High | Open |
| NFR-003 | Round trip | The whole-pack round trip reports 0 differences over the example packs. No pack file and no packs-contract schema changes. | Reliability | High | Open |
| NFR-004 | No added cost | A write or a read adds 0 composes and 0 listings to what it does today. | Performance | Medium | Open |
| NFR-005 | One release | The change ships in one Charter release and needs 0 changes in Core or Open Packs to ship. | Delivery | High | Open |

### Constraints

| ID | Title | Constraint | Category | Priority | Status |
|----|-------|------------|----------|----------|--------|
| C-001 | Rulings | The ruled points (design §0) are fixed. Charter's design calls are decided as recorded in design §11 and stay open review items for the pre-merge review. | Governance | High | Open |
| C-002 | The storage check stays and holds | ADR-0081 D8 and ADR-0038's read-only rule keep their codes and details, and S1 makes the create and the removal honour them for a linked-out pack domain. | Technical | High | Open |
| C-003 | Out of scope | The level's remaining uses (composition, placement, the descriptor, `OfferingPack.level`, the effective reads' `level`) are S2's; #773's proof of the upstream release waits; provisioning; a read-only offering lifecycle (open, DC7). | Business | High | Open |
| C-004 | Canonical model | No transition flag and no legacy reader. Tests and examples carry the canonical shape; a refusal test stays only for a refusal that remains. | Technical | High | Open |
| C-005 | Contract rules | ADR-0022 (0.x), fragments under `contracts/charter/changes/`; a removed response member is `### Breaking`. The packs contract is unchanged. | Technical | High | Open |
| C-006 | Sequencing | After C (#835) and before S2, which relies on it (design §10). | Business | High | Open |

### Key Entities

- **Pack level** (`PackLevel`): unchanged as a value in S1; after S1 it decides no write, registration or read, and is
  absent from the registration result.
- **Read-only location**: a storage fact of a pack's directory, judged by the store on each write path.
- **Registration state**: ADR-0093's derived state, answered for every pack by `getPack`.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Of the 16 pack write and read operations that refuse a pack that declares `pack_level: built-in` today
  (14 writes, `getPack`, `getPackDocument`), 0 refuse it after the change, and each answers it as it answers the same
  request on any other pack. — [build] · no-op passable: no
- **SC-002**: The #773 journey (a foundation pack registered from an archive into an empty root, then an org pack that
  depends on it) passes in 1 contract scenario. — [build] · no-op passable: no
- **SC-003**: A pack in a read-only location, a linked-out pack domain included, is refused on 4 of 4 write paths
  (create, replace, granular write, removal), whatever level it declares, with each path's code. — [build] · no-op
  passable: no
- **SC-004**: After one granular write to a foundation pack, 3 of 3 pack reads answer `modified`. — [build] · no-op
  passable: no
- **SC-005**: 0 answers of `getPack` or of a registration result carry `level`, and 0 records in this repository's ADRs,
  guides, contract prose and status-code reference still say a pack is read-only or cannot be registered because of
  its level, except dated history. — [build] · no-op passable: no

## Assumptions

- Open Packs needs no change to ship this: its seven packs that declare `pack_level: built-in` may now be registered.
  The descriptor's `pack_level` is S2's to retire (coordinated with Open Packs there).
- Core reads pack YAML today and is unaffected until it reads the service; a client generated from this contract has
  no `PackRegistration.level`.
- Issues: the PR refers to #773 and #818 and closes #773 (DC9), re-pointing its references to Wayfinder's open
  decisions; #773's questions 4 and 5 go to Keystone §15 and "Not done". No issue is filed.
- Unserved after S1: no Charter-mediated read-only offering exists (DC7); it stays open.
