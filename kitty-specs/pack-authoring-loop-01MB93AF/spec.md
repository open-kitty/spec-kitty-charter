# Mission Specification: Pack-authoring loop

**Mission Branch**: `mission/pack-authoring-loop`
**Created**: 2027-01-02
**Status**: Draft
**Input**: The Operator's triage of 2027-01-01: deliver #918, #543, #813 and #943 as one loop for people who write packs.

A pack author edits a pack outside Charter. Today they learn what is wrong with it only by registering it, which needs
publishing rights. They cannot get a stored pack back, some of its templates cannot be read, and a list page does not say
whether this pack changed. This Mission closes that loop: check, register, download, read, notice a change.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Check a draft before publishing it (Priority: P1)

A pack author, or Pack Composer on their behalf, sends one draft item or a whole draft pack and gets back everything that is
wrong with it. They hold reading rights only. Nothing is stored.

**Why this priority**: it is the step that does not exist today without publishing rights, and Pack Composer's editor
depends on it (#918).

**Independent Test**: check a faulty draft with a reading token, fix what the answer names, check again, then register the
same pack with a publishing token and see it accepted.

**Acceptance Scenarios**:

1. **Given** a reader and a valid draft pack, **When** they check it, **Then** the answer says it is valid, and the packs
   the service holds are the same as before.
2. **Given** a draft pack with faults in three items, **When** it is checked, **Then** one answer lists all three, each with
   the problem code a registration gives and the item it concerns.
3. **Given** a draft item that refers to an item no stored pack holds, **When** it is checked for a named stored pack,
   **Then** the answer names the missing item.
4. **Given** a draft pack that depends on a pack the service does not hold, **When** it is checked, **Then** the answer
   names that pack.
5. **Given** a draft found invalid, **When** the answer arrives, **Then** it is a successful answer that lists problems,
   not a failed request.
6. **Given** a caller without reading rights, **When** they check a draft, **Then** they are refused.

---

### User Story 2 - Download a stored pack (Priority: P2)

A reader downloads a pack as the service holds it, to publish it to its own repository, back it up or move it to another
service.

**Why this priority**: Pack Composer needs it to publish a finished pack (#543, #919). Registering works without it.

**Independent Test**: download an example pack in each format and register it again under the same identity.

**Acceptance Scenarios**:

1. **Given** a stored pack, **When** a reader downloads it as a gzip-compressed tar or as a zip, **Then** they get one
   archive that holds the whole pack at one revision.
2. **Given** a downloaded archive, **When** it is registered again under the same identity, **Then** the outcome is
   `unchanged`.
3. **Given** a pack that has not changed, **When** it is downloaded twice in one format, **Then** both archives are the same
   bytes.
4. **Given** a reader who already has the current revision, **When** they ask again and name that revision, **Then** they are
   told nothing changed and get no archive.
5. **Given** a registration that reported files as not held, **When** the pack is downloaded, **Then** those files are
   absent, and the published description of the download says such files are never included.

---

### User Story 3 - Read every template a pack links (Priority: P2)

A reader follows a link from an item to a template and can read the template, wherever in the pack it is stored.

**Why this priority**: today such a link leads nowhere, for content that Open Packs already ships (#813).

**Independent Test**: register an example pack whose tactic suggests a pack-level template, follow the link, and read it.

**Acceptance Scenarios**:

1. **Given** a stored pack whose tactic suggests a template outside its Mission Types, **When** a reader reads the template
   by the identity in the link, **Then** they get its exact content.
2. **Given** an activation that includes that pack, **When** a reader lists the tactic's references, **Then** the
   template is linked and can be read through the activation.
3. **Given** a template of a Mission Type, **When** it is read as it is today, **Then** the answer is unchanged.

---

### User Story 4 - See whether this pack changed (Priority: P2)

A client shows a list of a pack's items and can tell from the page itself whether the pack is still at the revision it knows.

**Why this priority**: it saves Pack Composer one read for each change to any other pack (#943). The same work fixes three
reads that can leave a client with an outdated answer.

**Independent Test**: read a list page, change another pack, read the page again, then change this pack and read it again.

**Acceptance Scenarios**:

1. **Given** a stored pack, **When** any page of its item list is read, **Then** the page names the same revision as the
   pack's own read.
2. **Given** a page already read, **When** another pack changes, **Then** the page names the same revision as before.
3. **Given** a page already read, **When** this pack's content changes, **Then** the next page read names a new revision.
4. **Given** a client that names the current revision, **When** it reads the pack, an item or an agent profile, **Then** it
   gets the full answer, as the contract says.

### Edge Cases

- A draft too broken to open, or not an archive: the answer says so, and does not claim the rest was checked.
- A fault that prevents a later check: the answer names the checks that were not made, so "no other problems" is never
  implied.
- A draft that replaces a stored pack: it is judged as that replacement, version order and the packs that depend on it
  included.
- A draft item that has the same identity as a stored item: it is judged as its replacement, and what the old one held and the
  new one lacks counts as removed.
- The stored pack already has problems: an item check lists them apart from those the draft causes.
- A draft that equals the stored pack: it is valid, as its registration would answer `unchanged`.
- A pack that was placed on disk by hand: it can be downloaded, but registering it again can record it anew or refuse it.
- The stored packs change between the check and the registration: the registration may then refuse what the check accepted.
- A pack is replaced while it is being downloaded or listed: the answer comes wholly from one revision.
- A pack was changed item by item since it was registered: the download is the pack as it is now.
- A stored pack is larger than a registration accepts: the download is refused with a named problem, never cut short.
- A template in a Mission Type and a pack-level template share an identity: the reader is never given the wrong one.
- A link names a template the pack does not hold: the read says it was not found.

## Requirements *(mandatory)*

### Functional Requirements

| ID | Title | Requirement | Priority | Status | Delivery | No-op passable? |
|----|-------|-------------|----------|--------|----------|-----------------|
| FR-001 | Check a whole draft pack | When a caller with reading rights submits a draft pack, the service shall answer whether it is valid and list its problems. | High | Open | [build] | no |
| FR-002 | Check one draft item | When a caller with reading rights submits the draft files of an item for a named stored pack, the service shall judge the pack as it would be with those files in it, leaving out the version order, and list the problems the draft causes. Every kind of item that an author writes in a pack can be checked. | High | Open | [build] | no |
| FR-003 | Same rules and codes | The service shall judge a draft by the rules of a registration and report each problem with the code a registration gives for it. | High | Open | [build] | no |
| FR-004 | All problems at once | When a draft has several problems, the service shall list them in one answer, each with the item it concerns, and the place in it when known. | High | Open | [build] | no |
| FR-005 | Say what was not checked | If a problem prevents further checks, then the service shall name the checks it did not make. | Medium | Open | [build] | no |
| FR-006 | Judge against the stored packs | The service shall judge a draft together with the packs and activations it holds, and name each pack or item the draft needs and the service lacks. | High | Open | [build] | no |
| FR-007 | An invalid draft is an answer | When a draft is judged and found invalid, the service shall answer successfully with the list of problems. | Medium | Open | [build] | no |
| FR-008 | Checking stores nothing | The service shall leave every pack, activation and version history unchanged by a check, whatever its outcome. | High | Open | [ratchet] | yes - paired with the faulty draft of FR-001 on the same fixture |
| FR-009 | Download in two formats | When a caller with reading rights asks for a stored pack as an archive, the service shall answer it in the requested format, gzip-compressed tar or zip. | High | Open | [build] | no |
| FR-010 | The download registers as unchanged | When a pack that was registered through the service, and perhaps changed item by item since, is downloaded and registered again under the same identity, and the stored pack has not changed meanwhile, the service shall report the outcome `unchanged`. | High | Open | [build] | no |
| FR-011 | Same revision, same bytes | The service shall answer identical bytes for the same pack revision and format of a pack whose manifest is current. | Medium | Open | [build] | no |
| FR-012 | Skip a download already held | When the caller names the current revision of a pack whose manifest is current, the service shall answer that nothing changed, without the archive. | Medium | Open | [build] | no |
| FR-013 | Say what a download leaves out | The contract shall state that files reported as not held at registration are absent from the download. | Medium | Open | [evidenced-by-run] the contract checks in `verifyAll` and the plan-point review | n-a |
| FR-014 | Refuse a download clearly | If the pack is unknown, the format is not offered, or a registration would refuse the archive for its size, its number of files or a file name, then the service shall refuse, say why, and send no partial archive. | Medium | Open | [build] | no |
| FR-015 | The pack links its download | When a pack is read, the service shall include a link to its download. | Low | Open | [build] | no |
| FR-016 | Serve every template of a pack | When a reader asks a pack for a template by the identity a link names, the service shall answer its exact content, wherever in the pack it is stored. | High | Open | [build] | no |
| FR-017 | Link and serve them through an activation | When an item references a template that a pack holds, the service shall link the template in the list of the item's references, by pack and by activation, and serve it at both. | High | Open | [build] | no |
| FR-018 | Mission Type templates stay as they are | The service shall keep answering the templates of a Mission Type as it does today. | High | Open | [ratchet] | yes - paired with FR-016 on the same example pack |
| FR-019 | List pages name the revision | When a page of a pack's item list is read, the service shall name the pack's revision in its `ETag`, equal to the one the pack's own read gives. | High | Open | [build] | no |
| FR-020 | Page and revision agree | The service shall take a page's items and its revision from one state of the pack. | High | Open | [build] | no |
| FR-021 | No undeclared 304 | When a caller names the current revision on `getPack`, `getPackArtifact`, `getPackAgentProfile` or `listPackArtifacts`, the service shall answer 200 with the body. | High | Open | [build] | no |
| FR-022 | Correct the ETag's description | The contract shall name every read that honours `If-None-Match` against the pack revision. | Low | Open | [evidenced-by-run] the contract checks in `verifyAll` and the plan-point review | n-a |

### Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Bounded checking | A draft larger than a registration accepts (32 MiB) is refused before it is read in full, an archive that expands beyond a registration's limits is refused by the same limits, and a body that has not arrived within 60 seconds, or a check that has not ended within 90, is ended. | Security | High | Open |
| NFR-002 | Checks do not crowd out publishing | With as many checks arriving and running as the service admits at once, a registration is still accepted, and one check more is refused with a time to retry. | Reliability | High | Open |
| NFR-003 | Nothing is left behind | After a check ends, by success, refusal or failure, 0 files of the draft remain on the service. | Security | High | Open |
| NFR-004 | Whole-pack fidelity | 100% of charter's example packs that register can be downloaded in both formats and register again as `unchanged`. | Reliability | High | Open |

### Constraints

| ID | Title | Constraint | Category | Priority | Status |
|----|-------|------------|----------|----------|--------|
| C-001 | Stay within 0.3.x | Every contract change is additive under the contract's breaking-change check, so it can ship in a 0.3.x patch. A change that cannot goes to the Operator before it is implemented. | Technical | High | Open |
| C-002 | Reading rights suffice | Checking, downloading and reading a pack's templates need `offering:read`; reading a template through an activation needs `activation:read`, as the other activation reads do. None needs a publishing right. | Security | High | Open |
| C-003 | One set of rules | A check and a registration use the same rules, so they cannot drift apart. | Technical | High | Open |
| C-004 | Ratified decisions are amended openly | ADR-0075 decision 9 (no operation serves the check report) is amended in an ADR, and so is every other accepted decision this work changes. | Technical | High | Open |
| C-005 | Examples are charter's own | Scenarios and tests use charter's own example packs (ADR-0070). | Technical | Medium | Open |
| C-006 | The Operator approves | The Operator approves the contract changes at the plan point and merges the result. | Business | High | Open |

### Key Entities

- **Draft**: one item or a whole pack that is submitted to be checked. It is never stored.
- **Check result**: whether the draft is valid, its problems, and the checks that were not made.
- **Pack revision**: the token that names a pack's stored content, and nothing outside the pack.
- **Pack archive**: the stored pack at one revision, in a format a registration accepts.
- **Pack-level template**: a template stored outside a pack's Mission Types.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: A person with reading rights only takes a faulty draft to a valid one without publishing anything - [build] | no-op passable: no
- **SC-002**: While the stored packs and activations stay the same, every whole draft pack found valid is accepted at registration, and every invalid one refused, over charter's example packs and its set of invalid packs - [build] | no-op passable: no
- **SC-003**: Every example pack makes the round trip from download to registration with no change - [build] | no-op passable: no
- **SC-004**: No template linked by an example pack, and held by it, is unreadable - [build] | no-op passable: no
- **SC-005**: A client that shows a list makes 0 extra reads of its pack when only other packs changed - [build] | no-op passable: no

## Assumptions

- A check says nothing about the future: it holds for the stored packs at the moment of the check.
- The size limit of a check is that of a registration.
- A problem lists at most 100 places and counts the rest, as a registration does.
- Identical bytes are promised within one release of the service, not across releases.
- Whether a check answers directly or as a job, the routes and the release line are decided in the plan.

## Clarifications

- 2027-01-01 Q: What happens to #939 here, now that PR #940 and PR #942 build it? / A: It is out of scope (Operator).
- 2027-01-02 Q: Does the Intent Summary say what to build, with pack-level templates served rather than refused, and drafts
  judged against the stored packs? / A: Confirmed (Operator).

## Out of Scope / Non-Goals

- The base directory of a `path_pattern` (follow-up: #939) - delivered by PR #940 and PR #942.
- A 304 on `getPack` - standing rulings exclude it (PR #500, ADR-0071, ADR-0093).
- Templates in an action context - a standing decision keeps them out (`01M702A71YF7WNDTG2AA89K8ZA`, ADR-0059). The reference
  lists link them.
- Storing drafts in Charter - a draft stays with its editor.
- Downloading what an activation puts in force, merged over packs, and signing an archive - #543 excludes both.
- Pack content, and changes in Core or Pack Composer - they belong to those repositories.

## Provenance

- #918, #543 (with the need from #919), #813 and #943, with their comments.
- `research.md` in this directory: the grounding, the #943 findings and the release evidence.
