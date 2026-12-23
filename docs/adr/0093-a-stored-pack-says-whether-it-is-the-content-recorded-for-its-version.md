---
title: "ADR-0093: A stored pack says whether it is the content recorded for its version, and that content can be restored"
description: "Accepted (R1–R5, ruling C; ruling (b)); DC1–DC7 open review items. A pack's registrationState is derived on read; its recorded content restores; granular writes answer notices."
doc_status: active
updated: 2026-12-22T00:00:00Z
decision_status: Accepted; decision 1's reference to #773 re-pointed and decision 7 noted 2026-12-21 (ADR-0094); amended 2026-12-22 (an unreadable history refuses the unchanged re-send)
decision_date: '2026-12-21'
type: ADR
kind: ADR
related:
  - adr/0081-pack-uninstall-and-the-version-order
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0012-pack-mutability-policy
  - adr/0030-removal-is-distinct-from-deactivation
  - adr/0022-contract-versions-start-at-0-x
  - adr/0094-the-pack-level-decides-no-write-registration-or-read
audience:
  - profile: contract-consumer
    guidance_text: Read this for what registrationState and registeredRevision say, how a modified pack is restored, and what the granular writes now answer.
  - profile: charter-service-contributor
    guidance_text: Read this before you change the version history, the restore, the heal before a granular write or the notices of a write.
  - profile: core-maintainer
    guidance_text: Read this for what a generated client reads, and why no value of registrationState says a pack is an upstream release.
  - profile: pack-author
    guidance_text: Read this for when a pack you edited through the service reads modified, and how to bring back the content you registered.
---

# ADR-0093: A stored pack says whether it is the content recorded for its version, and that content can be restored

## Status

**Accepted**, 2026-12-21. Mission `pack-modified-since-registered-01MABJMV`, for Wayfinder #120 gap 3 and the gap 6
records. The design is `kitty-specs/pack-modified-since-registered-01MABJMV/design.md`.

- **R1 to R5 are the Architect's ruling C**: "Accept, implement now", 2026-12-21, given in question dialogs in the
  Custodian Lab dispatcher session and relayed by the dispatcher. The ruling accepts Charter's evaluation (Op
  `01MABHPG6NFSV28P73QN89GMMH`, `synthesis.md` §C and gap 6). The ruled points are:
  - **R1.** "Modified since registered" is derived on read, with no stored flag and no version bump.
  - **R2.** An upload that matches the history entry is accepted, so the registered release can be restored at the
    same version.
  - **R3.** Granular writes return `activationsAffected`, as a whole-pack registration does.
  - **R4.** ADR-0081 decision 9 is amended.
  - **R5.** The gap 6 records are fixed now: ADR-0012 decision 1, the `MutabilityLevel` javadoc, and a dated note on
    ADR-0030's Context. The ruling orders the fix. What the corrected records say, that an `extendable` artifact may
    be deactivated, is Charter's own resolution of a question Wayfinder #123's open decisions leave to Charter
    ("Charter's to resolve"). It is carried out under that order; the Architect did not rule on its content, and the
    dispatcher relayed on 2026-12-21 that this Charter call stands and is not to be credited to the Architect. ADR-0030
    decision 1 does not decide it: it separates removal from deactivation, and its text on deactivation agrees.
- **The result reports what a replace replaced: ruling (b), "Report what it replaced"**, the Operator and the
  Architect, 2026-12-21, given in question dialogs in the Custodian Lab dispatcher session and relayed by the
  dispatcher. It answers the escalation of a restore over a `modified` pack (Consequences): the loss is disclosed, and
  the registration result reports the prior state, an additive change (decision 4). Option (c), requiring `If-Match`
  for such a restore, was not chosen.
- **DC1 to DC7 are this Mission's design calls**, made without that ruling. The Operator approved them on 2026-12-21
  ("Approve all as recommended"; for the `DELETE`s, "200 with notices, reverse DM"), in the same session, relayed by
  the dispatcher (Decision Moments `01MABM210RS73KMXRTFBG8JY6W` and `01MABM251HFXPH9D0TXGB7YQA1`). They are **open
  review items** for the pre-merge review, as ADR-0081's design calls were:
  - **DC1.** The read's shape: the three-state `registrationState` plus `registeredRevision` (decision 3).
  - **DC2.** The heal before a granular write, from the pack's canonical form (decision 2).
  - **DC3.** The two `DELETE`s answer `200` with a body (decision 6).
  - **DC4.** The full notices object (floor, locks and activations), not `activationsAffected` alone (decision 6).
  - **DC5.** The restore at the stored version only, an interpretation of R2 (decision 4).
  - **DC6.** A version history that cannot be read refuses the reads (decision 2).
  - **DC7.** The registration states join the `ActivationPackList` entity tag (decision 3).
- **Decision 6 supersedes the operator's Decision Moment `DM-01M6TQ62HXYF362GAFS2BZ3PGF`**, ADR-0065 D4's "answers
  `204`" for the relationship `DELETE`, and with it the artifact `DELETE`'s `204`. The Operator reversed it explicitly.
  `deletePack` still answers `204`.

## Context

- **A granular write changes a registered pack and nothing says so.** A per-artifact `PUT` or a relationship write
  moves the stored revision but keeps the `pack_version`. A client that reads the pack, or an activation that pins the
  version, cannot tell the registered release from an edited copy. Wayfinder records the direction (Q2, ruling C): "A
  hotfix must not masquerade as an unchanged upstream publication."
- **The history already holds the evidence.** Since IC-16, the version history keeps the revision each `pack_version`
  was first stored with (ADR-0065 D9). ADR-0081 decision 9 kept it "for label reuse only".
- **The release cannot be restored.** ADR-0081 decision 2 refuses every same-version upload with other content, so
  after a per-artifact write the registered archive itself is refused `409 pack_version_conflict`.
- **Packs placed as files have no record.** A pack a project syncs by path was never registered. Its version has no
  history entry until a pack `DELETE` or a later registration heals one, so it could never read as modified.
- **Granular writes discard their notices.** Every granular write already runs the impact check, but its floor, lock
  and activation notices were dropped, and the two `DELETE`s answered `204` with no body. Q4 asks that no change of
  force be silent.
- **Gap 6.** ADR-0012 decision 1's table, and the `MutabilityLevel` javadoc that repeats it, forbid deactivating an
  `extendable` artifact. The activation writes refuse only a `locked` or a required target (W25). Wayfinder lists the
  question as Charter's to resolve.

## Decision

1. **The registration state is derived on read.** The *registered revision* of a stored pack is the revision of the
   oldest version-history entry whose `pack_version` equals the stored one by PEP 440 equality. The pack is
   `registered` when its revision equals it, `modified` when it differs, and `unrecorded` when the history holds no
   entry for the version. Nothing new is stored, and no version is bumped.

   - **What it records.** `registrationState` records what the service observed: the revision it first recorded for
     the version, at a registration or before its first write to a pack placed as files. It is not a claim about
     where the content came from.
   - **It is closed to release proof.** None of its three values says, or will say, that a pack is the upstream
     release. Proving that is an open decision in Wayfinder's
     [open decisions](https://github.com/open-kitty/wayfinder/blob/main/docs/plans/open-decisions.md#provisioning-the-foundation-pack-and-product-composition) ("Still open on pack composition"), which the ruling defers ("Proving the upstream release
     (#773 digest) waits"). *(Re-pointed 2026-12-21, ADR-0094's DC9: this read "Proving that is
     [#773](https://github.com/open-kitty/spec-kitty-charter/issues/773)"; #773 closes with ADR-0094.)*
   - **It is not Q8's authored-against version.** Keystone ruling Q8 asks a dependent to declare the source pack and
     the version it depends on, the version the dependent was authored against. That is a fact a dependent declares
     about its source. `registrationState` is a fact the service observed about one stored pack. Neither stands in for
     the other (the assessment of Wayfinder #123, item a1).
   - **The comparator for any future release proof.** Any proof of the upstream release (#773) compares revisions by
     the canonical revision function, application `PackCanonicalForm`: the revision a registration of a tree stores.
     The proof goes in a separate member, never as a fourth value of `registrationState`.
2. **`unrecorded` is stated, never read as unmodified, and every service write records its baseline first.**
   - Before a per-artifact or relationship write changes a pack whose version the history does not know, the write
     records the pack's canonical revision: the revision a registration of the pack's files would store
     (`PackCanonicalForm`: the files the read does not hold dropped, the manifest stamped). The whole-pack registration
     and the pack `DELETE` heal the same way. From then on an edit shows as `modified`, and uploading the files
     restores the pack.
   - The heal writes only for a version the history does not know, and never records the edited revision. In a
     granular write it runs immediately before the swap, after the revalidation, so a refused write records nothing.
     Without a writable root there is no history, the heal is skipped, and the pack stays `unrecorded`.
   - When the live pack cannot be read there is no canonical form. The heal then records the raw revision, so the
     label stays taken; only restorability is lost.
   - A version history that cannot be read is never read as empty. It refuses the reads that answer the state, and
     every write that would heal it, with `500 pack_unreadable`, and nothing is written. A whole-pack registration
     that re-sends the stored content is such a write (amendment of 2026-12-22).
3. **Where it shows.** `PackRegistration` (`getPack` and the registration result) and `OfferingPack` (`getOffering`
   and `listActivationPacks`) carry `registrationState` (required) and `registeredRevision` (absent when
   `unrecorded`). The effective reads do not; a client joins a holder's `packId` to the activation's packs read. The
   entity tag of `listActivationPacks` covers the states, because the history can change without the files. The
   `ETag` of `getPack` stays the revision, the value an `If-Match` names, and its description states that it does not
   cover the state.
4. **The registered content restores at the stored version (amends ADR-0081 decision 2).** A registration at the
   stored `pack_version` whose revision differs from the stored one and equals that version's registered revision is
   a replacement: it skips the version order, runs every other check of a replacement (the preconditions, the
   mutability gate, the inbound references, the impact check and its notices), and ends `replaced` with
   `previousVersion` equal to `version`. Every `replaced` result, a dry run's included, also reports the pack it
   replaced as it stood under the locks before the swap: `previousRevision`, and `previousRegistrationState`, judged
   as the pack read judges it (ruling (b)). A restore over a `modified` pack so says that it discarded the granular
   changes at `previousRevision`. Every other same-version or older registration is still refused
   `409 pack_version_conflict`, the registered content of an older version included: a restore over a newer stored
   version would be a downgrade, which ADR-0081 decision 2 refuses and the ruling did not address (DC5). No new
   outcome is added, since a new enum value would break every generated client that switches over it.
5. **The history serves label reuse and records the baseline.** It keeps the label rule of ADR-0065 D9 and ADR-0081
   decision 9, and it is also the baseline the registration state and the restore read. This amends ADR-0081
   decision 9 ("for label reuse only") and ADR-0065 D9.
6. **Granular writes answer the registration's notices, and the two `DELETE`s answer `200` (amends ADR-0065 D4).**
   - The per-artifact `POST` and `PUT` answer `Artifact.notices`, the relationship `PUT` answers
     `RelationshipRegistered.notices`, and `deletePackArtifact` and `deletePackRelationship` answer
     `200 PackContentRemoved` in place of `204`. Each is the whole `PackRegistrationNotices`: the floor lists, the
     lock lists and `activationsAffected`.
   - The rule is the registration's: an activation is named when its in-force set, or a winner's pack, level or
     policy, changes. A body-only change names none; the read shows `modified` instead.
   - A removal names the activations it affects. It never refuses or changes one: a saved selection of a removed
     artifact still reads as stale and is dropped on the next write.
   - **The hypermedia rule.** The answer of `deletePackArtifact` and `deletePackRelationship` carries no `self`,
     because the resource is gone. Its only link is `_links.artifacts`, the pack's artifact list. LinkChecks exempts
     exactly those two `DELETE`s; every other `DELETE` with a body, the dry run of `deletePack` among them, keeps the
     `self` rule. This follows from the shape the Operator approved (design §5.3), and WP03's review found that it
     needs no escalation.
7. **Out of scope.** Retiring #818's level guard, the Architect's rulings A and B, Wayfinder #120 gaps 4 and 5, and
   #773's proof of the upstream release.
   *(Noted 2026-12-21: [ADR-0094](/adr/0094-the-pack-level-decides-no-write-registration-or-read/) retires #818's
   level guard, in Keystone step S1. The proof of the upstream release stays open, tracked in Wayfinder's
   [open decisions](https://github.com/open-kitty/wayfinder/blob/main/docs/plans/open-decisions.md#provisioning-the-foundation-pack-and-product-composition).)*

The contract follows (ADR-0022, 0.x): the states, the notices and the report of the replaced pack are `### Added`;
the restore and the prose are `### Changed`; the two `DELETE`s' `200` is `### Breaking`. The packs contract is
unchanged.

## Consequences

### Positive

- A recorded pack edited through the service, or on disk, reads `modified`, and no answer says a pack is unmodified
  when the service has no record of its version.
- The registered release can be brought back by uploading it, at the version it already has.
- A granular write that changes force says so, as a registration does, including a removal.
- The records agree on deactivation: only a `locked` or required target refuses it.

### Negative

- **Breaking for clients that tested the `DELETE`s for `204`.** They test for `200` and read the `ETag` as before.
- **A generated client needs a service of this release**, because `registrationState` and
  `RelationshipRegistered.notices` are required.
- **A restore over a `modified` pack discards its granular changes, and they cannot be recovered from the
  service.** `If-Match` is optional on a registration, so an unattended re-send of the registered archive at the stored
  version, a sync or a CI re-upload, replaces a pack that per-artifact or relationship writes changed, a hotfix among
  them. A change of bodies only names no activation, so the notices can be empty. The history keeps only the first
  revision recorded for a version, so the changes are not held anywhere. `restore-the-registered-release.feature`
  shows it: the directive the `PUT` added answers `404` after the restore.
  - The result reports it (ruling (b)): `previousRegistrationState` is `modified`, and `previousRevision` names the
    revision whose changes were discarded. A client that reads the result learns of the loss; one that does not read
    it, or reads only `outcome`, does not, and the changes are gone either way.
  - To protect the changes, a client reads the pack's `registrationState` before it sends, or sends `If-Match` with the
    revision it last read. A registration compares `If-Match` with the stored pack's current revision, at acceptance
    and again under the registry lock (`PackRegistrationService.Preconditions.requireMet`), so after a granular write
    an `If-Match` read before it is stale and the registration is refused `412`.
  - The escalation of this loss is answered by ruling (b) (Status). Requiring `If-Match` for a restore over a
    `modified` pack, option (c), was not chosen, so `If-Match` stays optional.
- **An unreadable history refuses more.** A granular write, a same-version upload and a `deletePack` that did not read
  the history before now answer `500 pack_unreadable` when it cannot be read. So does a replace whose stored version's
  history entry holds a revision that is no revision token, since the state of the pack it replaces cannot be judged,
  as `getPack` cannot judge it.

### Risks

- **Read cost.** One revision per recorded pack per read, bounded as NFR-002 states.
- **A pre-IC-16 pack edited before this release** has its edited content as its baseline from its next write. That
  cannot be recovered.
- **A pin on a modified version still matches.** It is now visible. Revision pins are gap 4.
- **The state can be transient across a whole-pack replace** that lands between the activation's packs read and its
  state read. The next read is consistent, and the entity tag never keeps such an answer.

## Amendment, 2026-12-22: an unreadable history refuses the unchanged re-send

The Operator ruled on 2026-12-22, as a follow-up correction: a whole-pack registration whose content equals the stored
pack's, and whose version history cannot be read, is refused with the existing `500 pack_unreadable`. It no longer
answers `unchanged`. Matching content does not establish a successful registration when the history that says what was
registered cannot be read. The service reads the history before it judges the re-send `unchanged`, a dry run included.
Nothing is written: the stored pack and the unreadable history are kept as they are, and the history is not treated as
absent. This corrects the heal of the unchanged re-send that the interim release shipped (service `0.1.0-rc.8`, contract
`0.2.0-rc.8`): on an unreadable history it skipped the heal, and the registration ended as an `unchanged` success
whose status read then answered `500 pack_unreadable`. The registration now ends `refused` with that problem.

## Alternatives considered

### A stored provenance flag, or a version bump on a granular write

Rejected by the ruling (R1).

### A boolean `modifiedSinceRegistered`

A required `false` would also mean "unknown" for an unrecorded pack, which lets that pack read as unmodified.

### Omitting the member when unrecorded

Honest, but a reader must infer meaning from absence. The three-state member says it.

### No heal before a granular write, or a heal from the raw files

Without a heal, a pack placed as files reads `unrecorded` forever. A baseline healed from the raw files often cannot
be restored, because a registration drops files it does not hold and stamps the manifest before it digests.

### The `DELETE`s keep `204`, or answer `200` only on `Prefer: return=representation`

Keeping `204` does not meet R3 for the removals, the granular writes most likely to change force. `Prefer` keeps
`204` as the default, so a client that does not ask learns nothing, and the operation gets two answer shapes.

### A new outcome `restored`, the state on the effective reads, or renaming `PackRegistrationNotices`

Each breaks clients, or repeats one pack fact on every artifact, for no change of meaning.

## References

- Design: `kitty-specs/pack-modified-since-registered-01MABJMV/design.md` (§8, §10 and §11).
- [ADR-0081](/adr/0081-pack-uninstall-and-the-version-order/) decisions 2 and 9,
  [ADR-0065](/adr/0065-pack-registration-replaces-the-whole-pack/) D4 and D9,
  [ADR-0012](/adr/0012-pack-mutability-policy/) decision 1,
  [ADR-0030](/adr/0030-removal-is-distinct-from-deactivation/) decision 1,
  [ADR-0022](/adr/0022-contract-versions-start-at-0-x/).
- Wayfinder: [the Architect's rulings A to C of 21 December](https://github.com/open-kitty/wayfinder/blob/main/docs/context/architect-rulings-2026-12-21-keystone-gaps.md);
  Keystone rulings Q2, Q4 and Q8 in
  [the consolidated handover](https://github.com/open-kitty/wayfinder/blob/main/docs/context/architect-handover-2026-12-21-keystone-consolidated.md);
  Wayfinder #120 (gaps 3 and 6) and #123.
- Charter [#773](https://github.com/open-kitty/spec-kitty-charter/issues/773) and
  [#818](https://github.com/open-kitty/spec-kitty-charter/issues/818).
- `contracts/charter/schemas/PackRegistration.yaml`, `OfferingPack.yaml`, `PackContentRemoved.yaml` and
  `PackRegistrationNotices.yaml`; `contracts/charter/scenarios/registration/registration-state.feature`,
  `registration/restore-the-registered-release.feature` and `pack-write-notices.feature`.
- `service/packs/src/main/java/ai/speckitty/charter/packs/application/PackVersionHistory.java`,
  `RegistrationState.java`, `PackCanonicalForm.java`, `PackRegistrationService.java` and `ClosureImpactCheck.java`.
