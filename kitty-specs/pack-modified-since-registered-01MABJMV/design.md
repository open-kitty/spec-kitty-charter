# Design: a pack modified since it was registered says so

Mission `pack-modified-since-registered-01MABJMV`. Wayfinder #120, gap 3 (and the gap 6 record fix).

**Status: draft at the plan point, for the Operator's approval before tasks.**

**Input:** the Architect's ruling of 2026-12-21, "Accept, implement now". It was given in question dialogs in the
Custodian Lab dispatcher session and relayed by the dispatcher. It accepts Charter's evaluation (Op
`01MABHPG6NFSV28P73QN89GMMH`, `synthesis.md` §C and gap 6). The ruling fixes five points:

1. Derive "modified since registered" on read, with no stored flag and no version bump.
2. `requireNewer` accepts an upload that matches the history entry.
3. Granular writes return `activationsAffected`.
4. Amend ADR-0081 decision 9.
5. Annotate ADR-0012 decision 1 and the `MutabilityLevel` javadoc (gap 6).

This design settles the shape of each.

**Grounded in:**

- Charter `origin/main` at `c9d2afee8`.
- Wayfinder #120 at `e14d0c9`: `docs/context/architect-disposition-2026-12-20-keystone-q1-q4.md`, Q2 to Q4.
- The evaluation's `synthesis.md`, `architect-lens.md` and `opposed-lens.md`.

Line numbers are at `c9d2afee8`.

## 1. Decision summary

- **Derived state.** A stored pack is *modified since registered* when its revision differs from the revision the
  version history records for its stored `pack_version` (its *registered revision*). Nothing new is stored. The history
  already holds the pair (IC-16, ADR-0065 D9).
- **Where it shows.** Two members are added to the pack shapes:
  - `modifiedSinceRegistered` (boolean, required);
  - `registeredRevision` (sha256 digest, present only when the history records the stored version).

  They are added to `PackRegistration`, which covers `getPack` and the registration result, and to `OfferingPack`,
  which covers the offering and an activation's packs read (`ActivationPackList`). The effective artifact reads do not
  carry them.
- **Unrecorded is not modified.** A pack whose version the history does not record is answered `false`, with no
  `registeredRevision`. That is a built-in pack, or a pack placed as files and never written through the service.
  A granular write records the baseline first: before it changes a pack, it heals the stored pair into the history
  with the existing `healed` rule, as a registration and a pack `DELETE` already do. From then on, the edit shows.
- **Restore.** A registration at the stored `pack_version` whose revision equals the registered revision is accepted
  as a replacement (`replaced`). Every other same-version or older registration is still refused
  `409 pack_version_conflict`.
- **Notices on granular writes.** The granular writes answer the registration's `PackRegistrationNotices`, with
  `activationsAffected`, judged by the same code with the closures the write's impact check already composes:
  - the four per-artifact `POST`/`PUT` answers (`Artifact.notices`);
  - the relationship `PUT` (`RelationshipRegistered.notices`);
  - the two `DELETE`s, which answer `200` with a body in place of `204` (Breaking; §11 D3).
- **Records.** One new ADR, ADR-0093, which amends ADR-0081 D2 and D9 and ADR-0065 D4 and D9. ADR-0012 decision 1 and
  the `MutabilityLevel` javadoc get the gap 6 annotation.
- **Consumers.** Nothing changes for Open Packs. Core needs nothing until it reads the field. A generated client needs
  a service of this release, because the new boolean is required (the rc.5 precedent). The change is independent of
  rc.7.

## 2. The model

### 2.1 What the history holds today (evidence)

- `PackVersionHistory.Entry(packVersion, revision, registeredAt)` (`application/PackVersionHistory.java:32`). The store
  is `<writable root>/.history/<packId>.json` (`infra/storage/VersionHistoryStore.java:38-46`).
- A whole-pack create or replace stages the new pair and publishes it after the swap. First it heals the live pair,
  when the history has no entry for the live pair's version (`PackCommitStore.java:582-605`, `HistoryWrite.stage`).
- A pack `DELETE` heals the live pair and keeps the history (`PackCommitStore.java:710-734`, `healHistory`).
- A granular write (`commitEdited`, `PackCommitStore.java:357-389`; both `commit` and `remove` use it) does not touch
  the history. Its javadoc says why: "a per-artifact write moved the stored revision, which registers nothing"
  (`:584-590`; `PackVersionHistory.healed`, `:92-107`).
- `requireNotReused` refuses another revision under a held label (`:58-70`), and `appended` never records a pair twice
  (`:79-90`). So a label has at most one revision in the history, matched by PEP 440 equality (`sameLabel`,
  `:118-126`). "The history's revision for the stored version" is therefore well defined.

### 2.2 The derivation

```
registered(pack) = the history entry e with sameLabel(e.packVersion, stored.pack_version), if any
registeredRevision = registered(pack).revision            (absent when there is no entry)
modifiedSinceRegistered = registered(pack) present and registered(pack).revision != currentRevision(pack)
```

- `currentRevision` is the revision every pack read already answers as its `ETag` (`PackRevisions`). It is the same
  digest the history records: both are `revisionOf` over the stored tree (`PackCommitStore.java:664`, `:756`, `:908`).
  The upload's revision is comparable too: the registration stamps the manifest before it digests the staged tree
  (`PackRegistrationService.java:319-321`), which is why `UNCHANGED` works (`:532`).
- The derivation is a pure function beside `requireNotReused`: `PackVersionHistory.registeredFor(history, version)`,
  and a value `RegistrationState(Optional<PackRevision> registered, boolean modified)`.

### 2.3 The cases

| Pack | History entry for the stored version | Answer |
|---|---|---|
| Registered, never written since | yes, equal | `false`, `registeredRevision` = revision |
| Registered, then a granular write | yes, differs | `true`, `registeredRevision` = the release |
| Registered, written, then the release re-registered (§4) | yes, equal | `false` |
| Registered, then a newer version registered | yes, for the new version | `false` |
| Built-in pack (every write refused, #818; never registered) | none | `false`, no `registeredRevision`, on the offering and the activation's packs read; `getPack` refuses a built-in pack (`pack_not_found`) as today |
| Org or project pack placed as files, never written through the service | none | `false`, no `registeredRevision` |
| The same, after its first granular write (§2.4) | yes, the pre-write pair | `true` |
| Registered before the history existed (pre-IC-16), never written since | none until the next write heals it | `false`, no `registeredRevision` |
| Files edited on disk outside the service, same `pack_version` | yes, differs | `true` (out-of-band edits show too) |
| Files edited on disk, `pack_version` changed to an unrecorded label | none | `false`, no `registeredRevision` |
| No writable root configured (a read-only deployment) | none can exist | `false`, no `registeredRevision` |

`false` with no `registeredRevision` means *unrecorded*: the service knows of no registration of this version. It is
not a claim that the pack is a release; proving that is #773. A consumer that needs "is this the registered content"
tests `registeredRevision` present and `modifiedSinceRegistered` false.

### 2.4 A granular write records its baseline first

Without this step, a pack placed as files reads `false` forever, however often it is edited through the service. That
covers every Open Packs pack a project syncs by path, which is exactly the population gap 3 names (opposed lens:
"every Open Packs pack declared `pack_level: org`").

The rule:

- Before `commitEdited` stages its copy, under the locks the write already holds, it calls the existing `healHistory`
  on the live directory.
- That writes the live pair only when the history has no entry for the live version (`PackVersionHistory.healed`).
- It is the rule a registration (`HistoryWrite.stage`) and a pack `DELETE` (`removeWhole`) already apply. After this
  change, every service write heals the history before it changes a pack.

This keeps "no stored flag":

- It writes an IC-16 entry the service already keeps, and only for a version the history does not know.
- It never records the edited revision. That was the explicit hazard in `healed`'s javadoc, and it stays avoided.

Two failure cases:

- **A heal that fails.** The write fails before anything is swapped, so the pack is unchanged.
- **A heal that succeeds, then a swap that fails.** The pack is unchanged, and the entry is still true of it, as for a
  removal.

Because the heal is published before the swap, a swap that then fails leaves the history changed and the pack not:
an unrecorded pack gains its `registeredRevision`, and `modifiedSinceRegistered` stays `false`. The derived state is
unchanged, so a cached `ActivationPackList` (whose `ETag` covers the files, not the history) serves at most a body
without the new `registeredRevision`. That is accepted. Healing after the swap would be worse: a lost publish would let
the next write record the *edited* revision as the baseline, which is the hazard `healed` exists to prevent.

A history file that cannot be read now also refuses a granular write (`500 pack_unreadable`), as it refuses a
registration. That is the store's own rule: never read as empty (`VersionHistoryStore.java:11-12`).

## 3. Where it appears: the read shapes

### 3.1 `PackRegistration` (getPack and the registration result)

Two members, after `revision`; `modifiedSinceRegistered` joins `required`:

```yaml
  registeredRevision:
    allOf:
    - $ref: Sha256Digest.yaml
    description: >-
      The revision the pack's version history records for its pack_version (IC-16): the content that version was
      registered with. Absent when the history records no registration of this version (a pack placed as files and
      never written through the service). Equal to revision unless modifiedSinceRegistered.
    x-derived:
      rule: The revision of the version history's entry whose pack_version equals the stored pack_version by PEP 440
        equality.
      inputs:
      - the version history of the pack
      - the pack.yaml of the pack
  modifiedSinceRegistered:
    type: boolean
    description: >-
      Whether the stored pack differs from the content its pack_version was registered with: true when
      registeredRevision is present and differs from revision, as after a per-artifact or relationship write or an
      edit of the files. False when they are equal or when registeredRevision is absent. Re-registering the content of
      registeredRevision at the same pack_version restores it (ADR-0093). In the result of a registration whose
      outcome is created or replaced it is false; unchanged answers the stored pack's state.
    x-derived:
      rule: registeredRevision is present and differs from revision.
      inputs:
      - the version history of the pack
      - the stored files of the pack
```

The `version` member's description is amended as well. Today it reads "...refused pack_version_conflict unless it
sends the stored content, which is unchanged". It gains: "...or, at the stored version, the content registeredRevision
names, which restores it (replaced)".

A dry run answers what the write would leave: `false` for created and replaced, and the stored state for unchanged.

### 3.2 `OfferingPack` (the offering and `ActivationPackList`)

The same two members, with the same meaning. `modifiedSinceRegistered` joins `required`. Both carry `x-source`, as
the shape's other members do:

- `OfferingReadService.OfferingEntry.registration`;
- for the activation read, `ClosureSnapshot.PackEntry.registration`, mapped by `ActivationMapper.offeringPack`.

`OfferingPack` carries no `revision`, so the boolean is what a lister reads. `registeredRevision` is there so that
"unrecorded" and "registered and unchanged" are told apart without a second read.

- **The offering.** Built-in packs are listed, unrecorded: `false`, no `registeredRevision`.
- **The closure snapshot.** `OfferingReadService.entriesOf` is static, and the closure snapshot maps its compose with
  it. The state is filled in from the read port, inside the same verified read. A snapshot that is cached by the
  packs' fingerprint stays valid, for the reason below.
- **The ETag of `ActivationPackList`.** It covers "the fingerprint of the closure's packs". It needs no new input:
  - every history write the service makes accompanies a change of the pack's files (a registration, a granular write,
    whose heal precedes its swap) or the pack's removal;
  - an out-of-band edit of the history file alone is not a service write.

### 3.3 Not on the effective reads

`HoldingPack`, `EffectiveArtifact` and the other effective reads do not carry the state:

- A client joins a holder's `packId` to the activation's packs read, which carries it.
- Putting it on every holder would repeat one pack fact on every artifact. That is the minimal and additive cut the
  commission asks for.

## 4. The restore rule

### 4.1 Today (evidence)

- `applyVersionRule` (`PackRegistrationService.java:531-547`):
  - the same revision as stored is `UNCHANGED` (`:532-534`);
  - the same label as stored calls `requireNewer` (`:535-540`), which refuses an equal version: "send a newer
    pack_version, or the content that is stored" (`:554-566`);
  - then `requireNotReused` (`:541-545`), which would *accept* the registered revision.
- `requireNewer` runs a second time after the preconditions, for every replacement (`:396`). Both call sites must
  admit a restore. This is a finding: the evaluation names only `:531-566`.

### 4.2 The rule

A replacement is a **restore** when all of these hold:

- a pack is stored;
- the upload's `pack_version` is the stored one by `sameLabel`;
- the upload's revision differs from the stored revision (otherwise it is `UNCHANGED`);
- the history's entry for that label has the upload's revision.

A restore skips `requireNewer` at both sites. Everything else runs as for any replacement:

- the preconditions (`If-Match`, `If-None-Match`);
- the mutability gate over the staged writes;
- the inbound-reference scan;
- the impact check and its notices;
- the commit, whose history write appends nothing (`appended` holds the pair).

The outcome is `replaced`, and `previousVersion` equals `version`.

**Still refused, unchanged:**

- the same version with any other content (`409 pack_version_conflict`, the same detail);
- an older version, including an older version's registered content (ADR-0081 D2: a restore is at the stored version
  only);
- a label the history holds with another revision (`requireNotReused`);
- a same-version upload when the history does not record the version. Here the service knows no release to restore,
  and with §2.4 this happens only for a pack the service never wrote.

**Order of checks.** The restore test reads the history that `applyVersionRule` already reads, before the
preconditions, so ADR-0081 D2's order holds. The refusal detail of `requireNewer` for the equal case gains: "...or the
content that is stored, or the content it was registered with".

### 4.3 Why not a new outcome `restored`

Adding an enum value to `outcome` would break every generated client that switches over it exhaustively. `replaced`
with `previousVersion == version` already says it, and the scenario pins it.

## 5. Granular writes answer the registration's notices

### 5.1 Today (evidence)

- Every granular write already runs the impact check as `ImpactCheck.Write`:
  - `CommitStorePackWriteStore.requireClosuresCompose`, `:320-338`;
  - `ArtifactRemovalService`, `:183-184`;
  - `RelationshipRemovalService`, `:184`.
- `ClosureImpactCheck.judge` passes `namingActivations = false` for a `Write` and `true` for a `Registration`
  (`ClosureImpactCheck.java:166-170`, `:321-330`). The floor and lock notices are computed for both, and the granular
  paths discard them (`noticesOrRefuse` results unused).
- `ClosureImpactCheckActivationsAffectedTest.aPerArtifactWriteDoesNotAskTheActivationsSliceBecauseItsAnswerDeclaresNoNotices`
  (`:107`) pins today's choice. That test changes with the model.
- `ActivationImpactAdapter.activationsAffected` names an activation when its in-force set, or a winner's pack, level
  or policy, differs over the closures the check composed. A body or an enforcement change names none ("a directive's
  enforcement is pack content, as a body is").

### 5.2 The design

- `judge(Write)` names activations (`true`). The answer is the same `Notices` a registration gets:
  - `floorAdded` and `floorRemoved` are non-empty when an artifact `DELETE` removes a preset item (ADR-0065 D4);
  - `locksAdded` and `locksRemoved` are normally empty;
  - `activationsAffected` is judged by the same rule.
- The semantics are identical to a registration's. A body-only change names no activation, and the pack reads as
  modified since registered (§2). Widening the notice to body changes would change registrations too; it is out of
  scope (§11 D5).
- The notices are carried out of the write:
  - `PackWriteStore.commit` and `PackRemovalStore.remove` return them with the revision;
  - each service's `Registered` or removal result carries them;
  - after the commit, the write calls `ImpactCheck.committed(packId, notices)`, as a registration does
    (`PackRegistrationService.java:806`).

### 5.3 The contract shape

| Operation | Today | After |
|---|---|---|
| `registerPack{Directive,Paradigm,Styleguide,Toolguide}`, `putPack{...}` | `201`/`200` `Artifact` | `Artifact` with `notices` |
| `putPackRelationship` | `201`/`200` `RelationshipRegistered` | with `notices` (required) |
| `deletePackArtifact` | `204`, no body, `ETag` | `200` `PackContentRemoved`, `ETag` |
| `deletePackRelationship` | `204`, no body, `ETag` | `200` `PackContentRemoved`, `ETag` |

- **`Artifact.notices`** (optional, `$ref: PackRegistrationNotices.yaml`): "Only in the answer of a per-artifact write,
  and always there". `Artifact` is the envelope the item reads share, which already varies members by read (`node`,
  `diagnostics`).
- **`RelationshipRegistered.notices`** (required): the shape is a write answer only.
- **`PackContentRemoved`** (new):

  ```yaml
  title: PackContentRemoved
  description: >-
    The answer of DELETE of an artifact (deletePackArtifact) or of a registered edge (deletePackRelationship): what the
    removal changed of the floor, the locks and the activations in force. The ETag is the pack's new revision.
  type: object
  additionalProperties: false
  required: [notices, _links]
  properties:
    notices:
      $ref: PackRegistrationNotices.yaml
    _links:
      $ref: Links.yaml   # artifacts: the pack's artifact list, as RelationshipRegistered
  ```

- **`PackRegistrationNotices`** keeps its name and shape. Its description changes from "Only in the result of a
  succeeded registration" to "In the result of a succeeded registration and in the answer of every granular write".

## 6. Contract impact

### 6.1 Classification (ADR-0022, 0.x)

| Change | Class | Why |
|---|---|---|
| `modifiedSinceRegistered` (required) and `registeredRevision` on `PackRegistration` and `OfferingPack` | Added | A new response member, required as in the rc.5 `packsContractVersion` and rc.7 `requirementKinds` precedents. Consumer note below. |
| `Artifact.notices`, `RelationshipRegistered.notices`, `PackContentRemoved` | Added | New response members and a new schema |
| A same-version registration of the registered content now succeeds (`replaced`) | Changed | A refusal is lifted. No shape change, and a client that sent it got `409` before |
| `deletePackArtifact`, `deletePackRelationship`: `200` with a body in place of `204` | Breaking | A response status is removed |
| Description edits: `PackRegistration.version`, `deletePack` ("for the label-reuse rule only"), `PackRegistrationNotices` | Changed (prose) | Folded into the fragments above |

The packs contract is unchanged, since no pack file changes. NFR-004 holds trivially.

### 6.2 Fragments under `contracts/charter/changes/`

One `###` block per file (`changes/README.md`):

- `<date>-pack-modified-since-registered.md`, `### Added`. The consumer note: "A client generated from this contract
  refuses a PackRegistration or OfferingPack answer without `modifiedSinceRegistered`, so it needs a service of this
  release or later. False with no `registeredRevision` means the service records no registration of that version,
  not that the pack is a release."
- `<date>-restore-the-registered-release.md`, `### Changed`.
- `<date>-granular-removals-answer-notices.md`, `### Breaking`. What a consumer changes: "deletePackArtifact and
  deletePackRelationship answer 200 with a PackContentRemoved body; read the ETag as before; a client that tested for
  204 tests for 200".

### 6.3 Examples, all in the canonical shape

- **Updated:**
  - `Offering.three-levels.yaml`: a built-in entry unrecorded, an org entry registered and unchanged, and one modified;
  - `ActivationPackList.two-packs.yaml`;
  - `PackRegistration.stored.yaml`;
  - `PackRegistrationStatus.succeeded.yaml` and `.dry-run.yaml`;
  - `RelationshipRegistered.requires.yaml` and `.tension.yaml`.
- **New:**
  - `Artifact.directive-written.yaml`: the write answer with `notices`. The item reads keep `Artifact.directive.yaml`,
    without `notices`;
  - `PackContentRemoved.directive.yaml`;
  - `PackRegistration.modified.yaml`.

### 6.4 Scenarios (`contracts/charter/scenarios/`)

- **New: `registration/modified-since-registered.feature`.**
  - Register `v1`. `getPack` reads false, with `registeredRevision` equal to the revision.
  - Then a per-artifact `PUT`: `getPack`, `/offering` and the activation's packs read true, with
    `registeredRevision` unchanged.
  - Restore `v1`: `replaced`, `previousVersion` equal to `version`, and false.
  - The same version with other content is still `409`, and the stored pack is unchanged.
  - A built-in pack and a placed pack are unrecorded.
  - A placed pack's first granular write makes it modified.
- **New: `pack-write-notices.feature`.** With one activation over the pack:
  - a per-artifact `DELETE` of an in-force directive names it;
  - a body-only `PUT` names none, while the pack reads modified;
  - a relationship `PUT` that changes nothing in force answers empty lists;
  - an artifact `DELETE` that removes a preset item answers `floorRemoved`.
- **Updated: about 33 steps.** They expect `204` from `deletePackArtifact` or `deletePackRelationship` (7 feature
  files); they expect `200`, and the ETag steps stay.
- **Unchanged:** `version-order.feature`'s and `whole-pack-registration.feature`'s same-version refusals. They send
  other content, so they still hold.

## 7. Charter changes, at the design level

| Concern | Change |
|---|---|
| Pure rule | `PackVersionHistory.registeredFor(history, version)`. `RegistrationState` (application): `of(currentRevision, Optional<Entry>)`, and `REGISTERED_NOW(revision)` for created and replaced |
| Read port | A new read port `PackRegistrations.registration(PackIdentifier, String packVersion)` → `RegistrationState` (`PackRevisions` is a `@FunctionalInterface` and stays one), implemented by the commit store over `VersionHistoryStore`. It reads the history first and computes the revision only when an entry exists (NFR-002). With no writable root it answers unrecorded |
| `getPack` | `PackSummaryQuery.Summary` gains the state. `PackRegistrationMapper` maps it |
| Registration result | `RegistrationOutcome` carries the state (§3.1) |
| Offering | `OfferingReadService.OfferingEntry` gains `registration`. `OfferingController.pack` maps it |
| Activation packs | `ClosureSnapshot.PackEntry` gains `registration`, filled through `PacksAvailability`. `ActivationMapper.offeringPack` maps it |
| Restore | `PackRegistrationService.applyVersionRule` computes `restore` once. `requireNewer` is skipped at `:396` and `:539` for it. The detail wording changes |
| Heal on granular write | `PackCommitStore.commitEdited` calls `healHistory(liveDir, resolved.name)` after the `If-Match` check and before staging. The history is keyed by the configured name (`resolved.name`), as a registration and a pack `DELETE` key it, never by an identifier a route may also accept |
| Notices | `ClosureImpactCheck.judge(Write)` names activations. `PackWriteStore.commit` and `PackRemovalStore.remove` return notices. The registration services and the removal services carry them. Controllers map them to `Artifact.notices`, `RelationshipRegistered.notices` and `PackContentRemoved`. `ActivationImpact` javadoc: "a registration" becomes "a write" |
| Tests that change with the model | `ClosureImpactCheckActivationsAffectedTest:107`, which now asks. `PackVersionHistoryTest:265`, which gains the restore without a removal. The `204` expectations |

No pack-content reader or writer changes, so the whole-pack round trip is untouched (NFR-004). Mutation testing, if
run, is targeted at `PackVersionHistory`, `RegistrationState` and `PackRegistrationService` (ADR-0062).

## 8. Records

### 8.1 A new ADR, ADR-0093, rather than amendments alone

**Recommendation: a new ADR**, "A stored pack shows whether it is modified since registered, and its registered
release can be restored". Three reasons:

- The change adds a contract-visible concept, the registered revision.
- It changes three accepted decisions across two ADRs: ADR-0081 D2 and D9, and ADR-0065 D4 and D9.
- Its rationale (Q2's "must not misrepresent", Q4's "availability is not adoption", IC-16) would otherwise be split
  across three amendment notes.

ADR-0081 itself was written this way: a new ADR that amends ADR-0065. 0093 is free against `main` and the open PRs
(#831 holds 0092; checked 2026-12-21). The number is provisional, and is confirmed against `main` and the open PRs
when the ADR is written (charter, "Orchestrating cloud sessions").

Decisions:

1. "Modified since registered" is derived on read from the version history and the stored revision. Nothing is stored
   and no version is bumped.
2. Unrecorded is not modified. Every service write heals the history before it changes a pack.
3. The two members on `PackRegistration` and `OfferingPack`, and not on the effective reads.
4. The restore (amends ADR-0081 D2).
5. The history serves label reuse *and* is the registered baseline of the reads and the restore. This amends ADR-0081
   D9 ("for label reuse only") and ADR-0065 D9.
6. Granular writes answer the registration's notices, and the two `DELETE`s answer `200` (amends ADR-0065 D4's
   "answers 204").
7. Out of scope: #818's guard, A and B, gaps 4 and 5, and #773.

**Status.** The ADR cites the Architect's answer as given: "Accept, implement now", 2026-12-21, in the dispatcher
session, relayed by the dispatcher. That ruling accepted the recommendation. The field names, the heal and the `200`
are this design's. Whether ADR-0093 is written Accepted on the ruling plus the Operator's approval of this design, or
Proposed for the Architect, is §11 D1.

### 8.2 Amendment notes

- **ADR-0081.** An "Amendment 2026-12-2x (ADR-0093)" section annotating D2 (a restore at the stored version) and D9
  ("for label reuse only" becomes "for label reuse and as the registered baseline"). `decision_status` and `related`
  are updated, in the ADR-0044/0092 style.
- **ADR-0065.** The same, for D4 (the `DELETE` answers) and D9.

### 8.3 Gap 6, records only

- **ADR-0012 decision 1.** An italic annotation under the table, beside the existing ADR-0030 note: "*Annotated
  2026-12-2x (Wayfinder #120 gap 6, the Architect's ruling of 2026-12-21): the Deactivate column is superseded by
  ADR-0030 decision 1. Deactivation is the project's activation choice, refused only for a `locked` or required
  target (W25, `DocumentRules.floorRefusal`); an `extendable` artifact may be deactivated.*"
- **`MutabilityLevel` javadoc** (`domain/MutabilityLevel.java:10-20`). A javadoc is living documentation, not a
  decision record, so it states the rule in force: `deactivate` reads `yes` for `extendable`. A note says that ADR-0012
  decision 1's column is superseded by ADR-0030 decision 1 (only a `locked` or required target refuses deactivation).
  The second table, the four registration operations the code implements, is unchanged.
- No code or test changes for gap 6.

### 8.4 Docs

- **DIV-602 and its `divergences.yaml` twin.** Two changes:
  - "a re-send ... after a per-artifact PUT moved the revision is 409" becomes "is a restore (`replaced`)";
  - the derived state is added.
- **`contracts/charter/paths/packs_packId.yaml` `deletePack`:** "for the label-reuse rule only" is replaced.
- **`docs/guides/compose-packs.md`, `docs/architecture/composition-and-activation-rules.md`:** a short note on the
  derived state and the restore.
- **`docs/changelog/<date>-a-pack-modified-since-registered-says-so.md`.**

## 9. Consequences for Open Packs and Core, and rc.7

- **Open Packs.** Nothing to do. It registers whole packs, which read `false`. Its org packs are now protected by
  honesty, not prevention: a project's local edit of them shows. It regenerates nothing, because the packs contract
  is unchanged.
- **Core.** It reads pack YAML directly today, so nothing changes for it. When it consumes the service through the
  generated client:
  - it regenerates;
  - it may show `modifiedSinceRegistered` beside a pack's version;
  - it reads the `DELETE`s' `200`.

  Under Q5's lens, Core must not recompute the state itself. It reads it.
- **#818.** `ReadOnlyLevel` is untouched. Retiring it is the next Mission, and that change's fragment says that "a
  built-in pack changes only by replacing its files" no longer holds. After that retirement, built-in packs gain this
  protection through §2.4 with no further change.
- **rc.7.** Nothing here gates rc.7 or conflicts with it. This change lands on `main` after the Operator's merge and
  ships in a later candidate the Operator cuts (C-006).

## 10. Alternatives considered

- **A stored provenance flag.** Rejected by the ruling: it can drift from the content and is easily confused with
  authorization.
- **A version bump on every granular write.** Rejected by the ruling:
  - it rewrites `pack.yaml`;
  - `1.0+local` sorts above `1.0`;
  - pins drop.
- **A tri-state enum (`registered | modified | unrecorded`)** in place of the boolean and the revision. It is more
  explicit, but the boolean is what most readers test, the revision is what a restore needs, and the commission named
  the pair. Kept as an Operator option (§11 D2).
- **Only the boolean on `OfferingPack`.** It cannot tell unrecorded from unchanged without a `getPack` per pack.
- **No heal on granular writes (§2.4).** Simpler, but every pack placed as files reads `false` after any edit. That
  leaves the gap open for the packs it most concerns.
- **Keep the `DELETE`s at `204`, with notices only on the writes that already answer a body.** Not breaking, but
  the removals are the writes most likely to change force, so FR-008 would fail where it matters. A response header
  carrying the list was rejected too: it would be a second shape for the same notices.
- **Rename `PackRegistrationNotices` to `PackWriteNotices`.** That is canonical naming, but it is a breaking rename
  of a generated type for no change of meaning. Kept as a NIT for the Operator.
- **A new outcome `restored`.** Rejected (§4.3).
- **The state on the effective reads.** Rejected (§3.3).

## 11. Decisions for the Operator

1. **ADR-0093's status.** Recommended: written Accepted, citing the Architect's ruling and the Operator's approval of
   this design. The alternative is Proposed, for the Architect to accept the text.
2. **The read shape.** Recommended: `modifiedSinceRegistered` (required) plus `registeredRevision` (optional) on both
   shapes. The alternative is a tri-state `registration` enum.
3. **The `DELETE`s answer `200 PackContentRemoved` (Breaking).** Recommended. The alternative is `204` kept, with
   FR-008 narrowed to the writes that answer a body.
4. **The heal on granular writes (§2.4).** Recommended. It is needed for packs placed as files, and it adds a
   history-file failure mode to granular writes.
5. **The notice semantics stay the registration's.** A body-only change names no activation, and the read shows the
   modification instead. Widening the notice is a separate decision.
6. **An unreadable history file refuses the read** (`500 pack_unreadable`, the store's rule), for `getPack`, the
   offering and the activation's packs. The alternative is to answer it unrecorded. That never blocks a read, but it
   can hide a modification.
7. **The tracking issue.** No charter issue exists for this Mission. The dispatcher files one (or names one) for the
   PR's `Closes`.

## 12. Risks

- **Read cost on the offering.** One revision per recorded pack per read. `CompositionFactsCache` already digests every
  pack per read, so the order of cost is unchanged. NFR-002 bounds it, and a revision cache keyed by `digestOf` is
  allowed if a measurement asks for it.
- **The Breaking `204` to `200`.** About 33 scenario steps and any hand-written client that tests `204` must change.
  Core has no such client today.
- **Heal on a pre-IC-16 pack.** A pack registered before the history existed, and edited through the service before
  this release, has its *edited* content recorded as the baseline at its next granular write. Its earlier edit is not
  shown. This cannot be recovered from data the service holds, and is accepted.
- **A pin on a modified version still matches.** That is unchanged, and visible now. Revision pins are gap 4.

## 13. Work-package outline (no tasks.md yet)

| WP | Scope | Requirements |
|---|---|---|
| WP01 | The derived state on read: the rule, the port, `getPack`, the registration result, the offering, the activation's packs; the `Added` fragment; examples; `modified-since-registered.feature` (read scenarios) | FR-001 to FR-004, FR-009; NFR-001, NFR-002 |
| WP02 | The history write side: the heal on granular writes and the restore rule; the `Changed` fragment; the restore scenarios | FR-005 to FR-007, FR-009 |
| WP03 | Notices on granular writes: the impact check names activations, the plumbing, `Artifact.notices`, `RelationshipRegistered.notices`, `PackContentRemoved`, the `DELETE`s at `200`; the `Breaking` fragment; `pack-write-notices.feature`; the `204` steps | FR-008, FR-009; NFR-003 |
| WP04 | Records and docs: ADR-0093; the ADR-0081 and ADR-0065 amendments; the ADR-0012 and `MutabilityLevel` gap 6 annotation; DIV-602 and its twin; the `deletePack` prose; the guides; the release changelog | FR-010 to FR-012 |

WP02 depends on WP01's `RegistrationState`. WP03 is independent of both. WP04 follows the others' wording. The four
WPs land as one PR into `feat/pack-modified-since-registered`.

## 14. Adversarial review at the plan point

### How it was arranged, and its limitations

- **The brief asked for two in-session subagents:**
  - one checking the design against the code;
  - one checking it against the dispositions and the charter.
- **What was available.** This planning agent had no subagent tool. An attempt to start two headless reviewer
  processes in the container was blocked by the session's permission classifier. A blocked action is not retried, and
  no reviewer session was created (charter: no reviewer sessions).
- **What was done instead.** The author ran the two lenses as two separate passes after drafting. Each pass re-read
  its evidence, not the design's summary of it:
  - the code lens read `PackVersionHistory`, `VersionHistoryStore`, `PackCommitStore`, `PackRegistrationService`,
    `ClosureImpactCheck`, `ArtifactRemovalService`, `WriteFacts`, `CommitStorePackWriteStore`,
    `ActivationImpactAdapter`, `OfferingReadService` and `PacksAvailability`, and the contract paths, schemas, examples
    and scenarios;
  - the dispositions lens read the Q2 to Q4 disposition, the evaluation's three files, the charter, `AGENTS.md`, and
    ADR-0012, ADR-0030, ADR-0065 and ADR-0081.
- **Material limitations:**
  - Production and assessment were not separated: the reviewer is the author, so anchoring on the design's own
    framing is likely. The findings are the ones a re-read found, not an independent search.
  - No code was run. The claims about behaviour (revision comparability, notices for writes) rest on reading.
  - **The Operator should treat this as a self-review.** An independent pass before tasks, or at the latest the
    before-merge review, is recommended. That review should probe §2.4 (the heal), §4 (the restore) and §5.3 (the
    `DELETE`s) in particular.

### Findings and how each was handled

| # | Lens | Sev. | Finding | Handling |
|---|---|---|---|---|
| 1 | code | MEDIUM | The heal on a granular write was keyed by `pack.value()`. The history is keyed by the configured name; a route identifier must never key it | Fixed: §7 keys it by `resolved.name` |
| 2 | code | MEDIUM | `requireNewer` runs twice (`:396` and `:539`). The evaluation cited only the first range | Folded into §4.1 and §7 before review, and confirmed |
| 3 | dispositions | MEDIUM | The restore changes ADR-0081 **D2**, and the `DELETE` answers change ADR-0065 **D4**. The ruling names only D9 | Folded into §8 and research "Findings", and confirmed. ADR-0093 amends D2, D9 (ADR-0081) and D4, D9 (ADR-0065) |
| 4 | dispositions | MEDIUM | Two elements go beyond the five ruled points: the heal on granular writes and the Breaking `204` to `200`. They must not pass as ruled | Each is an Operator decision (§11 D3, D4). Spec FR-005 and SC-003 name their dependency |
| 5 | code | LOW | A heal published before a swap that then fails changes the history without the files. A cached `ActivationPackList` can then serve a body without the new `registeredRevision` | Documented in §2.4 as accepted, with why healing after the swap is worse |
| 6 | code | LOW | NFR-003 said nothing about the activation store. Naming activations reads the stored activations once more, as a registration does | Fixed in NFR-003 |
| 7 | code | LOW | The closure snapshot builds its entries with the static `entriesOf`, so the state cannot come from it | Fixed: §3.2 says the state is filled from the read port in the same verified read, and why a fingerprint-keyed snapshot stays valid |
| 8 | dispositions | LOW | Annotating the `MutabilityLevel` javadoc would keep a wrong table in living documentation | Fixed: §8.3 has the javadoc state the rule in force, with a note on ADR-0012's superseded column |
| 9 | code | NIT | `getPack` refuses built-in packs, so "unrecorded" is answered for them only by the listing reads | Fixed in the §2.3 table and spec Story 1, scenario 3 |
| 10 | dispositions | NIT | The charter has the ADR number chosen when the ADR is written | Fixed: §8.1 marks 0093 as provisional |
| 11 | dispositions | (checked, no finding) | Q2: no staging, publication service or version framework is added. "Registered", not "published" or "upstream", is the term, so registration and publication stay distinct. #773 stays out. Q4: the notices make a change of force visible on every path, and pins stay gap 4. The canonical model holds: no dual status, no legacy reader, examples carry the new member | none |
| 12 | code | (checked, no finding) | Revisions are comparable: the history and the stored revision are both `revisionOf` over the stored tree, and the upload is stamped before its digest. The restore appends nothing to the history (`healed` and `appended` hold the pair). An artifact `DELETE`'s facts drop preset items (`WriteFacts.withoutArtifact`), so `floorRemoved` is real | none |

No HIGH was found. No finding is deferred. Open Operator decisions are §11 D1 to D7.
