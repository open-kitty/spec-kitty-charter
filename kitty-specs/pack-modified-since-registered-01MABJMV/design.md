# Design: a pack modified since it was registered says so

Mission `pack-modified-since-registered-01MABJMV`. Wayfinder #120, gap 3 (and the gap 6 record fix).

**Status: approved by the Operator on 2026-12-21.** The approval was given in question dialogs in the Custodian Lab
dispatcher session and relayed by the dispatcher (§11; Decision Moments `01MABM210RS73KMXRTFBG8JY6W` and
`01MABM251HFXPH9D0TXGB7YQA1`). Two independent reviews were folded in before it (§14).

**Input:** the Architect's ruling of 2026-12-21, "Accept, implement now". It was given in question dialogs in the
Custodian Lab dispatcher session and relayed by the dispatcher. It accepts Charter's evaluation (Op
`01MABHPG6NFSV28P73QN89GMMH`, `synthesis.md` §C and gap 6).

**What the ruling fixes** (R1 to R5):

- **R1.** Derive "modified since registered" on read, with no stored flag and no version bump.
- **R2.** `requireNewer` accepts an upload that matches the history entry, so the registered release can be restored
  at the same version.
- **R3.** Granular writes return `activationsAffected`, as whole-pack registration does.
- **R4.** Amend ADR-0081 decision 9.
- **R5.** Annotate ADR-0012 decision 1 and the `MutabilityLevel` javadoc (gap 6, records only).

**What this design decides on its own** (DC1 to DC7). They are not part of the ruling. The Operator approved them on
2026-12-21 (§11), and they stay open review items for the pre-merge review:

- **DC1.** The read's field names and shape: the tri-state `registrationState` plus `registeredRevision`.
- **DC2.** The heal on granular writes, from the pack's canonical form (§2.4).
- **DC3.** The `DELETE`s answer `200` with a body.
- **DC4.** The full notices object (floor, locks and activations), not `activationsAffected` alone.
- **DC5.** Restore at the stored version only. This is an interpretation of R2.
- **DC6.** An unreadable history refuses the reads.
- **DC7.** The registration state joins the `ActivationPackList` entity tag.

**Grounded in:**

- Charter `origin/main` at `c9d2afee8`; line numbers are at that commit.
- Wayfinder #120 at `e14d0c9`: `docs/context/architect-disposition-2026-12-20-keystone-q1-q4.md`, Q2 to Q4.
- The evaluation's `synthesis.md`, `architect-lens.md` and `opposed-lens.md`.

## 1. Decision summary

- **Derived state (R1).** The *registered revision* of a stored pack is the revision the service first recorded in the
  version history for the pack's `pack_version`. It was recorded either at the version's registration, or before the
  service's first write to a pack placed as files. The pack's state is:
  - `modified` when its revision differs from the registered revision;
  - `registered` when it equals it;
  - `unrecorded` when the history holds no entry for the version.

  Nothing new is stored. The registered revision is a record of what the service saw. It is not a claim that the pack
  is an upstream release; proving that is #773.
- **Where it shows (DC1).** `PackRegistration` (`getPack` and the registration result) and `OfferingPack` (the
  offering and `listActivationPacks`) gain two members:
  - `registrationState` (`unrecorded | registered | modified`, required);
  - `registeredRevision` (sha256 digest, present unless `unrecorded`).

  No answer reads `false` for "unknown". The effective artifact reads do not carry them.
- **The baseline for packs placed as files (DC2).** Before a granular write changes a pack whose version is
  unrecorded, it records the pack's canonical revision in the history. That is the revision a registration of the
  pack's files would have. From then on, the edit shows, and the release can be restored by uploading those files.
- **Restore (R2, DC5).** A registration at the stored `pack_version` whose revision equals the registered revision is
  a replacement (`replaced`). Every other same-version or older registration is still refused
  `409 pack_version_conflict`.
- **Notices on granular writes (R3, DC3, DC4).** The granular writes answer the registration's
  `PackRegistrationNotices`, judged by the same code over the closures the write's impact check already composes:
  - the per-artifact `POST`/`PUT` answers (`Artifact.notices`);
  - the relationship `PUT` (`RelationshipRegistered.notices`);
  - the two `DELETE`s, which answer `200 PackContentRemoved` in place of `204` (Breaking; it reverses
    `DM-01M6TQ62HXYF362GAFS2BZ3PGF`, §11 D3).
- **Records (R4, R5).** ADR-0093 records the ruled points and the design calls apart. It amends ADR-0081 D2 and D9
  and ADR-0065 D4 and D9. ADR-0012 decision 1 is annotated, and the `MutabilityLevel` javadoc is rewritten to the rule
  in force.
- **Consumers.**
  - Open Packs: nothing to do.
  - Core: nothing until it reads the field.
  - A generated client needs a service of this release, because the new member is required.
  - The change is independent of rc.7.

## 2. The model

### 2.1 What the history holds today (evidence)

- `PackVersionHistory.Entry(packVersion, revision, registeredAt)` (`application/PackVersionHistory.java:32`). The store
  is `<writable root>/.history/<packId>.json` (`infra/storage/VersionHistoryStore.java:38-46`).
- **A whole-pack create or replace** stages the new pair and publishes it *after* the swap (`PackCommitStore.java:666-668`,
  `:757-760`). A failed publish is only logged (`:616-623`), and the next registration heals it. Before staging, the
  write heals the live pair when the history has no entry for its version (`HistoryWrite.stage`, `:591-605`).
- **A pack `DELETE`** heals the live pair and keeps the history (`:710-734`).
- **A granular write** (`commitEdited`, `:357-389`, which both `commit` and `remove` use) does not touch the history:
  "a per-artifact write moved the stored revision, which registers nothing" (`:584-590`; `healed`, `:92-107`).
- **Uniqueness.** `requireNotReused` (`:58-70`) and `appended` (`:79-90`) keep at most one revision per label, matched
  by PEP 440 equality (`sameLabel`, `:118-126`). A history file can hold two entries for one label only in two cases:
  legacy text that is not a PEP 440 version, compared as text; or a hand edit. Then the **oldest entry** (the first
  recorded) is the registered revision, as IC-16's "first registration names the label" reads.

### 2.2 The derivation

```
entry           = the oldest history entry e with sameLabel(e.packVersion, stored.pack_version), if any
registeredRevision = entry.revision                       (absent when there is no entry)
registrationState  = unrecorded  if no entry
                     registered  if entry.revision == currentRevision(pack)
                     modified    otherwise
```

- `currentRevision` is the pack read's revision (`PackRevisions`). It is the same digest the history records: both are
  `revisionOf` over the stored tree (`:664`, `:756`, `:908`). An upload's revision is comparable, because the
  registration drops the files it does not hold and stamps the manifest before it digests (`PackRegistrationService.java:316-321`).
  That is why `UNCHANGED` works (`:532`).
- The derivation is a pure function beside `requireNotReused`:
  - `PackVersionHistory.registeredFor(history, version)`;
  - a value `RegistrationState(State state, Optional<PackRevision> registered)`.

### 2.3 The cases

| Pack | History entry for the stored version | `registrationState` |
|---|---|---|
| Registered, never written since | yes, equal | `registered` |
| Registered, then a granular write | yes, differs | `modified` |
| Registered, written, then the release re-registered (§4) | yes, equal | `registered` |
| Registered, then a newer version registered | yes, for the new version | `registered` |
| Built-in pack (every write refused, #818; never registered) | none | `unrecorded`, on the offering and the activation's packs read. `getPack` refuses a built-in pack (`pack_not_found`) as today |
| Org or project pack placed as files, never written through the service | none | `unrecorded` |
| The same, after its first granular write (§2.4) | yes, its canonical pre-write revision | `modified` |
| Placed at a version that a since-deleted registration of the same name recorded (a pack `DELETE` keeps the history, `:713`) | yes, that registration's | `registered` if the files are that content, else `modified`. IC-16 holds: the label already names that content, and a registration of other content under it is refused as well |
| Registered before the history existed (pre-IC-16), never written since | none until a write heals it | `unrecorded` |
| Files edited on disk outside the service, same `pack_version` | yes, differs | `modified` (out-of-band edits show too) |
| Files edited on disk, `pack_version` changed to an unrecorded label | none | `unrecorded` |
| No writable root configured (a fixed set of locations) | none can exist | `unrecorded` |
| In the window between a create or replace's swap and its history publish, or after a lost publish | the earlier history | `unrecorded`, or the earlier version's state, until published or healed |

### 2.4 A granular write records its baseline first (DC2)

Without this step, a pack placed as files reads `unrecorded` forever, however often it is edited through the service.
That covers every Open Packs pack a project syncs by path, the population gap 3 names (opposed lens: "every Open Packs
pack declared `pack_level: org`").

**The rule.**

- In `commitEdited`, after `requireNoNewViolation` has passed and the edited copy's revision is computed, and
  immediately before `rename.swap` (`:377-379`), the write heals the history from the live directory. This is the
  place `removeWhole` heals (`:711`). A write the revalidation refuses publishes nothing.
- The heal writes an entry only when the history has no entry for the live version (`PackVersionHistory.healed`).
- When there is no writable root (`writableRoot()` refuses, `:523-528`), the heal is skipped. This is the case for the
  fixtures `CommitStores`, `SlowSwapCommitStores`, `PresetRoundTripTest` and `ScenarioLocations`, and for any fixed set
  of locations. The pack then stays `unrecorded`.
- The history is keyed as `replaceWhole` keys it (`pack.value()`; `PackLocator` matches the configured name exactly).

**The revision it records is the canonical one.** The live files can differ from what a registration of them stores:
the registration drops files the read does not hold and stamps the manifest (`PackRegistrationService.java:316-321`),
and the revision covers the manifest and the README (`PackFileSet.java:317-327`). If the heal recorded the raw
`revisionOf(live)`, uploading the same files would produce another revision, and the baseline could never be
restored.

So the heal derives the canonical revision instead, by the registration's own steps:

1. copy the live tree beside it;
2. drop the files the read does not hold;
3. stamp the manifest;
4. digest the result.

This costs one read of the pack, once per unrecorded version. If the live pack cannot be read, there is no canonical
form. The heal then falls back to the raw live revision (`revisionOf(live)`, today's rule), so the label stays taken
(IC-16). This matters at a pack `DELETE`, which is how an operator clears an unreadable pack (ADR-0081 D7). Only
restorability is lost, and that limit is stated. A raw revision that cannot be computed either writes nothing, as
today (`storedPair`). Two further points:

- The canonical revision is the one `registeredRevision` answers. The state is `modified` after the write in either
  case.
- The two existing heal sites (`HistoryWrite.stage` and `removeWhole`) record the raw live revision, which has the same
  restorability limit. They change to the same shared function in WP02, in this Mission's domain.

**This keeps "no stored flag" (R1).** It writes an IC-16 entry the service already keeps, only for a version the
history does not know, and never the edited revision. That was the hazard in `healed`'s javadoc, and it stays avoided.

**Failure cases.**

- A heal that fails refuses the write before the swap, so the pack is unchanged. An unreadable history file now refuses
  a granular write (`500 pack_unreadable`), as it refuses a registration. That is the store's own rule: never read as
  empty (`VersionHistoryStore.java:11-12`).
- A heal that succeeds, then a swap that fails, leaves the history changed and the pack not. An unrecorded pack becomes
  `registered` or stays as it was. The entity tag of §3.2 includes the state, so no cached read answers a stale body.

## 3. Where it appears: the read shapes (DC1)

### 3.1 `PackRegistration` (getPack and the registration result)

Two members, after `revision`; `registrationState` joins `required`:

```yaml
  registrationState:
    type: string
    enum: [unrecorded, registered, modified]
    description: >-
      Whether the stored pack is the content the service recorded for its pack_version: registered when the revision
      equals registeredRevision; modified when it differs, as after a per-artifact or relationship write or an edit of
      the files; unrecorded when the service holds no record of this pack_version (a pack placed as files and never
      written through the service, or a version whose record was never written). It says what the service recorded,
      not whether the pack is an upstream release. Re-registering the content registeredRevision names, at the same
      pack_version, restores it (ADR-0093). In the result of a registration whose outcome is created or replaced it
      is registered; unchanged answers the stored pack's state.
    x-derived:
      rule: unrecorded without a version-history entry for the stored pack_version; registered when that entry's
        revision equals revision; modified otherwise.
      inputs:
      - the version history of the pack
      - the stored files of the pack
  registeredRevision:
    allOf:
    - $ref: Sha256Digest.yaml
    description: >-
      The revision the service first recorded for the pack's pack_version (IC-16): at its registration, or before the
      service's first write to a pack placed as files. Absent when registrationState is unrecorded.
    x-derived:
      rule: The revision of the oldest version-history entry whose pack_version equals the stored pack_version by
        PEP 440 equality.
      inputs:
      - the version history of the pack
      - the pack.yaml of the pack
```

- **`version`.** The member's description is amended. Today it reads "...refused pack_version_conflict unless it sends
  the stored content, which is unchanged". It gains: "...or, at the stored version, the content registeredRevision
  names, which restores it (replaced)".
- **A dry run** answers what the write would leave: `registered` for created and replaced, and the stored state for
  unchanged.
- **The ETag of `getPack`.** It stays the revision, because it is the value an `If-Match` names. Its gap: two answers
  with one revision can differ in `registrationState` and `registeredRevision`, for example around a heal or a lost
  publish. `getPack` takes no `If-None-Match`, so no `304` can serve a stale body. The gap is documented in the
  operation's description.

### 3.2 `OfferingPack` (the offering and `ActivationPackList`)

The same two members, with the same meaning. `registrationState` joins `required`. Both carry `x-source`, as the
shape's other members do:

- `OfferingReadService.OfferingEntry.registration`;
- for the activation read, `ClosureSnapshot.PackEntry.registration`, mapped by `ActivationMapper.offeringPack`.

Three further points:

- **The offering** lists built-in packs as `unrecorded`. `getOffering` takes no `If-None-Match`.
- **The closure snapshot.** `OfferingReadService.entriesOf` is static, and the closure snapshot maps its compose with
  it. The state is not cached with the compose.
  - *As implemented (WP01, review cycle 1, LOW 1):* the offering reads the states inside its verified read
    (`OfferingReadService.registeredOffering`). The activation's packs read (`PacksAvailability.packList`) reads them
    right after `ClosureQueries.snapshot` returns, for the versions that read found, and only on that read, so no walk
    pays for them (NFR-002). Reading them inside the same `ConsistentRead` would mean composing through
    `snapshotWithin` with a read, retry and whole-source fingerprint of the adapter's own, and losing the compose memo;
    that was judged disproportionate.
  - *Bounded effect:* a whole-pack replace that lands between the two reads can make one answer judge the new
    revision against the old version's history entry, a transient `modified` (or `unrecorded`) beside the old
    version. The next read is consistent. The entity tag digests the same states and fingerprint as the body, so no
    `304` can keep that answer: the next read's fingerprint differs.
- **The entity tag of `ActivationPackList` (DC7).** Today it is `closureTag(activation revision, closure fingerprint)`
  (`ActivationService.java:390`). It answers `304` on `If-None-Match`. The history changes without the files in three
  cases:
  - between a registration's swap and its publish, or after a lost publish (`:614-623`);
  - after a heal followed by a failed swap;
  - after a restore, which brings back an earlier revision whose recorded state may have changed.

  So the tag gains the closure's registration states: a digest over each pack's `(registrationState,
  registeredRevision)`. `ActivationPackListETag.yaml`'s description says so.

### 3.3 Not on the effective reads

`HoldingPack`, `EffectiveArtifact` and the other effective reads do not carry the state:

- A client joins a holder's `packId` to the activation's packs read.
- Repeating one pack fact on every artifact is not the minimal, additive cut the commission asks for.

## 4. The restore rule (R2, DC5)

### 4.1 Today (evidence)

- `applyVersionRule` (`PackRegistrationService.java:531-547`):
  - the same revision as stored is `UNCHANGED` (`:532-534`);
  - the same label as stored calls `requireNewer` (`:535-540`), which refuses an equal version (`:554-566`);
  - then `requireNotReused` (`:541-545`), which would *accept* the registered revision.
- `requireNewer` runs a second time after the preconditions, for every replacement (`:396`). Both call sites must admit
  a restore. The evaluation named only `:531-566`.

### 4.2 The rule

A replacement is a **restore** when all of these hold:

- a pack is stored;
- the upload's `pack_version` is the stored one by `sameLabel`;
- the upload's revision differs from the stored revision (otherwise it is `UNCHANGED`);
- the registered revision of that label (§2.2) equals the upload's revision.

The upload's revision is computed by the registration's canonical steps, as the registered revision is (§2.4), so
uploading the files that were registered, or that were placed before the first write, matches.

A restore skips `requireNewer` at both sites. Everything else runs as for any replacement:

- the preconditions;
- the mutability gate;
- the inbound-reference scan;
- the impact check and its notices;
- the commit, whose history write appends nothing (`appended` holds the pair).

The outcome is `replaced`, and `previousVersion` equals `version`.

**Still refused, unchanged:**

- the same version with any other content;
- an older version, its registered content included;
- a label the history holds with another revision;
- a same-version upload when the version is unrecorded.

**DC5 is an interpretation.** R2 says "restored at the same version". This design reads that as *the stored version
only*, keeping ADR-0081 D2's forward order. Restoring an older version's registered content over a newer stored
version would be a downgrade, which D2 refuses and the ruling did not address (§11 D5).

**Order of checks.** The restore test reads the history that `applyVersionRule` already reads, before the
preconditions, so D2's order holds. The `requireNewer` detail for the equal case gains: "...or the content that is
stored, or the content it was registered with".

### 4.3 Why not a new outcome `restored`

Adding an enum value to `outcome` would break every generated client that switches over it. `replaced` with
`previousVersion == version` already says it, and the scenario pins it.

## 5. Granular writes answer the registration's notices (R3, DC3, DC4)

### 5.1 Today (evidence)

- Every granular write already runs the impact check as `ImpactCheck.Write`:
  - `CommitStorePackWriteStore.requireClosuresCompose`, `:320-338`;
  - `ArtifactRemovalService`, `:183-184`;
  - `RelationshipRemovalService`, `:184`.
- `ClosureImpactCheck.judge` passes `namingActivations = false` for a `Write` (`:166-170`, `:321-330`). The floor and
  lock notices are computed, and then discarded.
- An artifact `DELETE` drops the preset items that name the artifact from the facts (`WriteFacts.withoutArtifact`), so
  `floorRemoved` is real.
- `ClosureImpactCheckActivationsAffectedTest:107` pins today's choice. That test changes with the model.
- `ActivationImpactAdapter.differs` names an activation when its in-force set, or a winner's pack, level or policy,
  differs. A body or an enforcement change names none.

### 5.2 The design

- **`judge(Write)` names activations.** The answer is the whole `Notices`, as a registration's is (DC4): the floor
  lists, the lock lists and `activationsAffected`. R3 names only `activationsAffected`. The floor and lock lists come
  at no cost, and an artifact `DELETE`'s `floorRemoved` is a change of force a client otherwise cannot see. The
  alternative is `activationsAffected` alone (§11 D4).
- **The semantics are the registration's.** A body-only change names no activation; the read shows `modified` instead
  (§11 D6).
- **The notices are carried out of the write.**
  - `PackWriteStore.commit` returns them with the revision (`CommitStorePackWriteStore` computes them);
  - the artifact and relationship removal services keep the result of their own `impact.judge` call, so
    `PackRemovalStore` is unchanged (analysis I2);
  - The services' results carry them.
  - After the commit, `ImpactCheck.committed(packId, notices)` is called, as for a registration
    (`PackRegistrationService.java:806`).

### 5.3 The contract shape

| Operation | Today | After |
|---|---|---|
| `registerPack{Directive,Paradigm,Styleguide,Toolguide}`, `putPack{...}` | `201`/`200` `Artifact` | `Artifact` with `notices` |
| `putPackRelationship` | `201`/`200` `RelationshipRegistered` | with `notices` (required) |
| `deletePackArtifact` | `204`, no body, `ETag` | `200` `PackContentRemoved`, `ETag` |
| `deletePackRelationship` | `204`, no body, `ETag` | `200` `PackContentRemoved`, `ETag` |
| `deletePack` (whole pack) | `204` | unchanged: not a granular write, and it has no closure to judge (`judgeRemoval`) |

- **`Artifact.notices`** (optional, `$ref: PackRegistrationNotices.yaml`): only in the answer of a per-artifact write,
  and always there.
- **`RelationshipRegistered.notices`**: required.
- **`PackContentRemoved`** (new): `required: [notices, _links]`. `notices` is a `PackRegistrationNotices`, and
  `_links.artifacts` is the pack's artifact list. Its description: "The answer of deletePackArtifact or
  deletePackRelationship: what the removal changed of the floor, the locks and the activations in force. The ETag is
  the pack's new revision."
- **`PackRegistrationNotices`** keeps its name and shape. Its description names every carrier:
  - the registration result;
  - `PackImpact` (a dry run of `deletePack`, `PackImpact.yaml:65`);
  - `Artifact`, `RelationshipRegistered` and `PackContentRemoved`.

**Why `200`, and the alternatives (§11 D3).**

- **`204` kept, with no notices on the `DELETE`s.** This does not meet R3 for the removals, which are the granular
  writes most likely to change force, unless the Architect narrows R3.
- **`Prefer: return=representation` (RFC 7240).** `204` stays the default and `200 PackContentRemoved` answers on
  request. That is non-breaking (Added). But a client that does not ask learns nothing, against Q4's "no change of
  force silent", and the operation gets two answer shapes, which the canonical-model rule avoids.
- **`200` always.** Recommended. It reverses the operator's Decision Moment `DM-01M6TQ62HXYF362GAFS2BZ3PGF`, recorded in
  ADR-0065 D4 ("answers `204`"). It also amends D4's "A `DELETE` does not consult activations" (`0065:214`): the
  removal now names the activations it affects. It still neither refuses nor changes an activation. The Operator
  acknowledges the reversal, as for ADR-0081's reversal of B1.

## 6. Contract impact

### 6.1 Classification (ADR-0022, 0.x)

| Change | Class | Why |
|---|---|---|
| `registrationState` (required) and `registeredRevision` on `PackRegistration` and `OfferingPack` | Added | A new response member, required as in the rc.5 `packsContractVersion` and rc.7 `requirementKinds` precedents. Consumer note |
| `Artifact.notices`, `RelationshipRegistered.notices` (required), `PackContentRemoved` | Added | New members and a new schema. Consumer note for the required one |
| A same-version registration of the registered content succeeds (`replaced`) | Changed | A refusal is lifted, with no shape change |
| `deletePackArtifact`, `deletePackRelationship`: `200` with a body in place of `204` | Breaking | A response status is removed |
| `ActivationPackListETag` covers the registration states | Added, with the states | An opaque tag's inputs change, and consumers never parse it. Its line rides in WP01's `Added` fragment, beside the states it covers (amended in WP02's review, 2026-12-21) |
| Prose: `PackRegistration.version`, `getPack` (the ETag gap), `deletePack` ("for the label-reuse rule only"), `PackRegistrationNotices` | Changed | Folded into the fragments below |

The packs contract is unchanged, since no pack file changes. The `### Breaking` lands in `0.2.0-SNAPSHOT`, which already
holds Breaking fragments (for example `2026-12-20-built-in-pack-read-only-on-every-write.md`). Its next candidate is
therefore already a breaking minor under ADR-0022 D2.

### 6.2 Fragments under `contracts/charter/changes/`

One `###` block per file:

- `<date>-pack-registration-state.md`, `### Added` (WP01). Consumer note: "A client generated from this contract
  refuses a PackRegistration or OfferingPack answer without `registrationState`, so it needs a service of this release
  or later. `unrecorded` means the service holds no record of that version; no value says a pack is an upstream
  release."
- `<date>-granular-writes-answer-notices.md`, `### Added` (WP03). Consumer note: "A client generated from this contract
  refuses a RelationshipRegistered answer without `notices`, so it needs a service of this release or later."
- `<date>-restore-the-registered-release.md`, `### Changed` (WP02). The `ActivationPackList` tag's line is in WP01's
  `Added` fragment, beside the states it covers (amended in WP02's review, 2026-12-21).
- `<date>-granular-removals-answer-notices.md`, `### Breaking` (WP03). What a consumer changes: "test for 200 where it
  tested for 204, and read the ETag as before".

### 6.3 Examples, all in the canonical shape

- **WP01.**
  - `Offering.three-levels.yaml`: built-in `unrecorded`, one org pack `registered`, one `modified`.
  - `ActivationPackList.two-packs.yaml`.
  - `PackRegistration.stored.yaml`.
  - `PackRegistrationStatus.succeeded.yaml` and `.dry-run.yaml`.
  - New: `PackRegistration.modified.yaml`.
- **WP03.**
  - `RelationshipRegistered.requires.yaml` and `.tension.yaml`.
  - New: `Artifact.directive-written.yaml`. The item reads keep `Artifact.directive.yaml`, without `notices`.
  - New: `PackContentRemoved.directive.yaml`.

### 6.4 Scenarios (`contracts/charter/scenarios/`)

- **WP01: `registration/registration-state.feature`.** Register `v1`: `getPack` reads `registered`. A per-artifact `PUT`
  follows: `getPack`, `/offering` and the activation's packs read `modified`, with `registeredRevision` unchanged. A
  built-in pack and a placed pack read `unrecorded`. The activation's packs `ETag` changes when only the state
  changes.
- **WP02: `registration/restore-the-registered-release.feature`.**
  - Restore `v1`: `replaced`, `previousVersion` equal to `version`, then `registered`.
  - The same version with other content: still `409`.
  - A placed pack's first granular write makes it `modified`, and uploading its placed files restores it.
- **WP03: `pack-write-notices.feature`.** With one activation over the pack:
  - an artifact `DELETE` of an in-force directive names it;
  - a body-only `PUT` names none;
  - a relationship `PUT` that changes nothing in force answers empty lists;
  - an artifact `DELETE` that removes a preset item answers `floorRemoved`.
- **WP03: updated steps.** About 33 steps in up to 7 feature files expect `204` from the two `DELETE`s. They change to
  `200`, and the ETag steps stay.
- **Unchanged:** the same-version refusals in `version-order.feature` and `whole-pack-registration.feature`. They send
  other content.

## 7. Charter changes, at the design level

| Concern | Change | WP |
|---|---|---|
| Pure rule | `PackVersionHistory.registeredFor` (oldest matching entry); `RegistrationState` | 01 |
| Read port | A new `PackRegistrations.registration(PackIdentifier, packVersion)`, over `VersionHistoryStore`. It reads the history first, computes the revision only when an entry exists, and answers `unrecorded` with no writable root (NFR-002) | 01 |
| `getPack`, offering, activation packs | `PackSummaryQuery.Summary`, `OfferingEntry` and `ClosureSnapshot.PackEntry` carry the state; the mappers map it | 01 |
| Registration result | `PackRegistrationMapper` fills it, and `RegistrationOutcome` is unchanged: `registered` with `registeredRevision = revision` for created and replaced, by construction (dry run included); for unchanged, the stored pack's state from the read port | 01 |
| `ActivationPackList` tag | `ActivationService` adds the states' digest to `closureTag` | 01 |
| Canonical heal | A shared `canonicalRevisionOf(live)` (copy, drop unheld files, stamp manifest, digest). Used by the new heal in `commitEdited` (before `rename.swap`, skipped without a writable root) and by the two existing heal sites | 02 |
| Restore | `applyVersionRule` computes `restore` once; `requireNewer` is skipped at `:396` and `:539` for it | 02 |
| Notices | `judge(Write)` names activations; the stores, services and controllers carry them; the `ActivationImpact` javadoc changes "a registration" to "a write" | 03 |
| Tests that change with the model | `ClosureImpactCheckActivationsAffectedTest:107`; `PackVersionHistoryTest:265` (the restore without a removal); the `204` expectations | 02, 03 |

No pack-content reader or writer changes, so the whole-pack round trip is untouched (NFR-004). Mutation testing, if
run, is targeted at `PackVersionHistory`, `RegistrationState` and `PackRegistrationService` (ADR-0062).

## 8. Records

### 8.1 A new ADR, ADR-0093

**Recommendation: a new ADR**, "A stored pack says whether it is the content recorded for its version, and that
content can be restored". The reasons:

- It adds a contract-visible concept.
- It changes ADR-0081 D2 and D9 and ADR-0065 D4 and D9.
- Its rationale (Q2's "must not misrepresent", Q4's "availability is not adoption", IC-16) would otherwise be split
  across notes.

ADR-0081 itself was written this way. The number 0093 is provisional, and is confirmed against `main` and the open PRs
when the ADR is written.

**Its Status separates the ruled from the designed**, following ADR-0081's precedent:

The planned Status text:

> **Accepted**, 2026-12-21.
>
> - **R1 to R5** were ruled by the Architect: "Accept, implement now", given in question dialogs in the Custodian Lab
>   dispatcher session and relayed by the dispatcher.
> - **DC1 to DC7** are this Mission's design calls, made without that ruling. The Operator approved them on 2026-12-21
>   ("Approve all as recommended"; for the `DELETE`s, "200 with notices, reverse DM"), in the same session, relayed by
>   the dispatcher (Decision Moments `01MABM210RS73KMXRTFBG8JY6W` and `01MABM251HFXPH9D0TXGB7YQA1`). They are open
>   review items for the pre-merge review.
> - **Decision 6 supersedes the operator's Decision Moment `DM-01M6TQ62HXYF362GAFS2BZ3PGF`**, ADR-0065 D4's "answers
>   `204`" for the relationship `DELETE`, and with it the artifact `DELETE`'s `204`. The Operator reversed it
>   explicitly. `deletePack` still answers `204`.

**Decisions:**

1. The registration state is derived on read from the history and the stored revision. Nothing is stored, and no
   version is bumped.
2. `unrecorded` is stated, never read as unmodified. Every service write heals the history from the pack's canonical
   form before it changes the pack.
3. The two members on `PackRegistration` and `OfferingPack`, not on the effective reads, and in the activation packs
   tag.
4. The restore at the stored version (amends ADR-0081 D2).
5. The history serves label reuse *and* records the baseline of the reads and the restore. This amends ADR-0081 D9
   ("for label reuse only") and ADR-0065 D9.
6. Granular writes answer the registration's notices, and the two `DELETE`s answer `200`. This amends ADR-0065 D4's
   "answers 204" and "does not consult activations".
7. Out of scope: #818's guard, A and B, gaps 4 and 5, and #773.

### 8.2 Amendment notes

Each note cites the Architect's ruling directly: "Accept, implement now", 2026-12-21, given in the Custodian Lab
dispatcher session and relayed by the dispatcher. The design calls are attributed to ADR-0093 and the Operator's
approval.

- **ADR-0081:** an "Amendment 2026-12-2x (ADR-0093)" section annotating D2 and D9. `decision_status` and `related` are
  updated.
- **ADR-0065:** the same, for D4 and D9. The D4 note covers three things:
  - the `DELETE` answers;
  - the activations sentence;
  - a supersession line: "*`DM-01M6TQ62HXYF362GAFS2BZ3PGF` (answers `204`) is superseded by ADR-0093 decision 6,
    on the Operator's reversal of 2026-12-21; the artifact and relationship `DELETE`s answer `200 PackContentRemoved`;
    `deletePack` still answers `204`.*"

### 8.3 Gap 6, records only (R5)

- **ADR-0012 decision 1.** An italic annotation under the table, beside the existing ADR-0030 note: "*Annotated
  2026-12-2x (Wayfinder #120 gap 6; the Architect's ruling of 2026-12-21, relayed by the dispatcher): the Deactivate
  column is superseded by ADR-0030 decision 1. Deactivation is the project's activation choice, refused only for a
  `locked` or required target (W25, `DocumentRules.floorRefusal`); an `extendable` artifact may be deactivated.*"
- **`MutabilityLevel` javadoc** (`domain/MutabilityLevel.java:10-20`). It is rewritten, not annotated: a javadoc is
  living documentation. It states the rule in force (`deactivate` is `yes` for `extendable`), and adds one sentence:
  ADR-0012 decision 1's column is superseded by ADR-0030 decision 1. The second table is unchanged.
- No code or test changes.

### 8.4 Docs

- **DIV-602 and its `divergences.yaml` twin.** The re-send after a per-artifact `PUT` is now a restore, and the
  registration state is added.
- **`deletePack`:** "for the label-reuse rule only" is replaced.
- **The guides:** `docs/guides/compose-packs.md` and `docs/architecture/composition-and-activation-rules.md` get a
  short note.
- **The changelog:** `docs/changelog/<date>-a-pack-modified-since-registered-says-so.md`.

### 8.5 Issues

No tracking issue is filed (issue rules: only a deferred MEDIUM, an out-of-domain defect, or an Operator request). The
PR refers to wayfinder#120 (gaps 3 and 6), #818 and #773.

## 9. Consequences for Open Packs and Core, and rc.7

- **Open Packs.** Nothing to do, and the packs contract is unchanged. Its packs read `registered` when registered
  whole. When placed by a project, they read `unrecorded` until the project's first edit through the service, and
  `modified` after it.
- **Core.** It reads pack YAML today, so nothing changes for it. When it consumes the generated client:
  - it regenerates;
  - it may show `registrationState`;
  - it reads the `DELETE`s' `200`.

  It does not recompute the state (Q5's lens).
- **#818.** `ReadOnlyLevel` is untouched. After its retirement (the next Mission), built-in packs gain this through
  §2.4 with no further change.
- **rc.7.** Nothing here gates rc.7 or conflicts with it. The release is later, and the Operator's.

## 10. Alternatives considered

- **A stored provenance flag; a version bump.** Rejected by the ruling.
- **A boolean `modifiedSinceRegistered` plus `registeredRevision`.** It was the first draft. A required `false` would
  also mean "unknown" for an unrecorded pack, which lets that pack read as unmodified, against Q2's honesty.
- **Omitting the field when unrecorded.** It is honest, but a reader must infer meaning from absence. The tri-state
  says it.
- **No heal on granular writes.** Placed packs would stay `unrecorded` after any edit.
- **A heal from the raw live revision.** Often unrestorable (§2.4). The limit could be stated instead (§11 D2).
- **The `DELETE`s: `204` kept, or `Prefer: return=representation`.** See §5.3.
- **Renaming `PackRegistrationNotices` to `PackWriteNotices`.** Breaking for no change of meaning. Not done.
- **A new outcome `restored`; the state on the effective reads.** Rejected (§4.3, §3.3).

## 11. Decisions for the Operator: answered

The Operator answered on 2026-12-21, in question dialogs in the Custodian Lab dispatcher session, relayed by the
dispatcher. The answers are recorded as Decision Moments `01MABM210RS73KMXRTFBG8JY6W` (D1, D2 and D4 to D8) and
`01MABM251HFXPH9D0TXGB7YQA1` (D3).

| # | Question | Answer |
|---|---|---|
| D1 | ADR-0093's status | "Approve all as recommended": Accepted, with DC1 to DC7 listed as open review items (§8.1) |
| D2 | The heal (DC2) | As recommended: record the canonical revision before the first service write, at all three heal sites. The Operator approved it as a design call beyond the ruling |
| D3 | The `DELETE`s (DC3) | "200 with notices, reverse DM": `deletePackArtifact` and `deletePackRelationship` answer `200 PackContentRemoved`. This is Breaking, and supersedes `DM-01M6TQ62HXYF362GAFS2BZ3PGF` (ADR-0065 D4's "answers 204"); the supersession is recorded in ADR-0093 and the ADR-0065 note. `deletePack` stays `204` |
| D4 | The notices object (DC4) | As recommended: one full `PackRegistrationNotices` shape |
| D5 | Restore scope (DC5) | As recommended: at the stored version only |
| D6 | The notice rule | As recommended: the registration's |
| D7 | An unreadable history (DC6) | As recommended: `500 pack_unreadable` |
| D8 | The read shape (DC1) | As recommended: the three-state `registrationState` plus `registeredRevision` |

**Release.** The change releases after rc.7. The next candidate's `### Breaking` then carries the `DELETE` change, so
its fragment says plainly what a consumer changes (§6.2).

## 12. Risks

- **Read cost.** One revision per recorded pack per read. `CompositionFactsCache` already digests each pack per read, so
  NFR-002 bounds the cost. A revision cache keyed by `digestOf` is allowed if a measurement asks.
- **Heal cost.** One canonical read per unrecorded version, on its first granular write only.
- **The Breaking `204` to `200`.** About 33 scenario steps, and any client that tests for `204`. Core has none today.
- **A pre-IC-16 pack edited before this release.** Its edited content becomes the baseline at its next write. This
  cannot be recovered and is accepted.
- **A pin on a modified version still matches.** It is now visible. Revision pins are gap 4.

## 13. Work-package outline (no tasks.md yet)

| WP | Scope | Requirements | Depends on |
|---|---|---|---|
| WP01 | The registration state on read: the rule, the port, the four read sites, the `ActivationPackList` tag; its `Added` fragment, with the tag's line; the read examples; `registration-state.feature` | FR-001 to FR-004, FR-009; NFR-001, NFR-002 | none |
| WP02 | The history write side: the canonical heal at all three sites, and the restore; the `Changed` fragment; `restore-the-registered-release.feature` (with the placed-pack scenarios) | FR-005 to FR-007, FR-009 | WP01 |
| WP03 | Notices on granular writes: the impact check, the plumbing, the three schemas plus `PackContentRemoved`, the `DELETE`s at `200`; its `Added` and `Breaking` fragments; its examples; `pack-write-notices.feature`; the `204` steps | FR-008, FR-009; NFR-003 | none |
| WP04 | Records and docs: ADR-0093; the ADR-0081 and ADR-0065 notes; the ADR-0012 annotation; the `MutabilityLevel` rewrite; DIV-602; the prose; the guides; the changelog | FR-010 to FR-012 | WP01 to WP03 (wording) |

They land as one PR into `feat/pack-modified-since-registered`.

## 14. Adversarial review at the plan point

### How it was arranged

1. **The author's pass.** This planning agent had no subagent tool, and an attempt to start headless reviewer
   processes was blocked by the session's permission classifier (not retried). The author re-read the evidence in two
   passes, one per lens, and folded findings A1 to A9 below. It is a self-review: not separated from production, and
   anchored on the draft.
2. **Two independent reviews, arranged by the coordinating session and relayed to this agent.**
   - **The code lens** checked the design's claims against the code at `c9d2afee8`, citing file and line:
     - the history's write and publish paths;
     - the registration's canonicalization;
     - the revision's file set;
     - the heal's placement and fixtures;
     - the entity tags;
     - the work-package split.

     Verdict: needs changes, with no HIGH.
   - **The dispositions lens** checked the design against the Architect's ruling, the Wayfinder Q2 to Q4
     dispositions, the evaluation, the charter's issue and model rules, and ADR-0065, ADR-0081 and ADR-0022. Verdict:
     sound, with the MEDIUMs to fix before tasks.

**Limitations.**

- This agent saw the two reviews' findings as relayed, not their transcripts. How each was run, whether either ran
  code, and what each did not read is not known here. Their findings cite file and line, not executions.
- Both reviews, like the author, are the same model family.
- Nothing has been run. The behavioural claims (revision comparability, the canonical heal, the notices for writes) rest
  on reading and are to be proven by the WPs' tests.

### Findings and how each was handled

**Code lens.**

| # | Sev. | Finding | Handling |
|---|---|---|---|
| C-M1 | MEDIUM | §3.2's "the tag needs no new input" was false: a registration publishes after the swap, a lost publish is only logged, and a restore brings back an earlier tag | Fixed: §3.2, the `ActivationPackList` tag covers the states (DC7). `getPack` keeps the revision as `ETag`, and the gap is documented (§3.1). §2.3 has a row for the window |
| C-M2 | MEDIUM | A healed baseline from the raw live files is often unrestorable (canonicalization; the manifest and README are in the revision) | Fixed: §2.4 heals from the canonical form at all three heal sites. §4.2 corrected. The alternative and its stated limit are §11 D2 |
| C-M3 | MEDIUM | The heal would fail every granular write with no writable root | Fixed: §2.4 skips the heal, and the pack stays `unrecorded` |
| C-M4 | MEDIUM | A heal before staging publishes history for a write the revalidation then refuses | Fixed: §2.4 heals immediately before `rename.swap`, as `removeWhole` does |
| C-L1 | LOW | A kept history from a deleted registration becomes the baseline of a pack later placed at that version | Fixed: a §2.3 row |
| C-L2 | LOW | `Prefer: return=representation` was not weighed, and `deletePack` stays `204` | Fixed: §5.3, §10, §11 D3 |
| C-L3 | LOW | The WPs overlapped: fragments, examples and a scenario crossed WP01, WP02 and WP03 | Fixed: §6.2 to §6.4 assign each to one WP, and §13 states the dependencies |
| C-N1 | NIT | `PackRegistrationNotices`' description must name `PackImpact` | Fixed: §5.3 |
| C-N2 | NIT | The consumer note must name `RelationshipRegistered.notices` | Fixed: §6.2, in WP03's `Added` fragment |
| C-N3 | NIT | Check that the Breaking fragment lands in an already-breaking section | Checked: `0.2.0-SNAPSHOT` already holds Breaking fragments (§6.1) |
| C-N4 | NIT | Say which entry wins for duplicates | Fixed: the oldest (§2.1, §2.2) |
| C-N5 | NIT | The self-review's finding A1 had a wrong premise | Corrected: A1 is withdrawn below. The heal keys as `replaceWhole` does (§2.4) |

**Dispositions lens.**

| # | Sev. | Finding | Handling |
|---|---|---|---|
| D-M1 | MEDIUM | `registeredRevision` is what the service first recorded, not "the content it was registered with", and must not imply an upstream release | Fixed: §1, §3.1, the fragments |
| D-M2 | MEDIUM | A required `false` meaning "unknown" goes against Q2's honesty | Fixed: the tri-state `registrationState` is recommended (DC1, §11 D8), and the boolean is moved to §10 |
| D-M3 | MEDIUM | `204` to `200` reverses `DM-01M6TQ62HXYF362GAFS2BZ3PGF`, and D4's "does not consult activations" must be amended | Fixed: named in §5.3 and §8, acknowledgement asked in §11 D3, and D4 amended in §8.1 and §8.2 |
| D-M4 | MEDIUM | ADR-0093 must separate the ruled points from the design calls | Fixed: R1 to R5 against DC1 to DC7 in the preamble, §8.1's Status listing DC1 to DC7 as open review items, and §11 D1 |
| D-L5 | LOW | No tracking issue is needed; the PR refers to wayfinder#120, #818 and #773 | Fixed: §8.5; the old D7 is dropped; spec Assumptions updated |
| D-L6 | LOW | Restore at the stored version only is an interpretation | Fixed: §4.2 (DC5), §11 D5 |
| D-L7 | LOW | The absolute ETag claim in §3.2 is false | Fixed with C-M1 |
| D-N1 | NIT | The spec's Outcome said "every pack read", but the effective reads are excluded | Fixed in spec.md |
| D-N2 | NIT | The javadoc is rewritten, not annotated | Fixed: §8.3 |
| D-N3 | NIT | The amendment notes must cite the Architect's ruling directly | Fixed: §8.2 |
| D-Q | (missing questions) | The full notices object, and restore at the stored version only | Added: §11 D4 and D5 |

**The author's pass** (kept, as corrected).

| # | Sev. | Finding | Handling |
|---|---|---|---|
| A1 | — | Claimed the heal must key by `resolved.name` | **Withdrawn** (C-N5). `replaceWhole` keys by `pack.value()`, and `PackLocator` matches the configured name exactly |
| A2 | MEDIUM | `requireNewer` runs twice (`:396`, `:539`) | Folded: §4.1 |
| A3 | MEDIUM | The restore and the `DELETE`s also amend ADR-0081 D2 and ADR-0065 D4 | Folded: §8 |
| A4 | MEDIUM | The heal and the `200` go beyond the ruling | Folded and widened by D-M4: DC1 to DC7 |
| A5 | LOW | A heal followed by a failed swap changes the history alone | Superseded by C-M1 (DC7) |
| A6 | LOW | NFR-003 must count the extra activation-store read | Folded in spec.md |
| A7 | LOW | The static `entriesOf` cannot supply the state | Folded: §3.2 |
| A8 | LOW | Rewrite the javadoc, not annotate it | Folded: §8.3 (also D-N2) |
| A9 | NIT | Built-in packs are answered only by the listing reads, and the ADR number is provisional | Folded: §2.3, §8.1 |

No HIGH was found by any review. Nothing is deferred. Every open choice is in §11.
