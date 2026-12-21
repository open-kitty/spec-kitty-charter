# Contract fragments as drafted (charter contract; the packs contract is unchanged)

The schema text is in design §3.1 (`PackRegistration`), §3.2 (`OfferingPack`) and §5.3 (`Artifact.notices`,
`RelationshipRegistered.notices`, `PackContentRemoved`). These are the changelog fragments. Dates are set when they
are written.

## `contracts/charter/changes/<date>-pack-modified-since-registered.md`

```markdown
### Added

- A stored pack says whether it is modified since registered (ADR-0093). `PackRegistration` (`getPack` and the
  registration result) and `OfferingPack` (`getOffering` and `listActivationPacks`) gain two members:
  - `modifiedSinceRegistered` (required): true when the stored revision differs from the revision the version history
    records for the stored `pack_version`, as after a per-artifact or relationship write;
  - `registeredRevision`: that recorded revision, absent when the history records no registration of the version.

  Nothing is stored: the service derives both from the version history it already keeps (IC-16). A client generated
  from this contract refuses an answer without `modifiedSinceRegistered`, so it needs a service of this release or
  later. False with no `registeredRevision` means the service records no registration of that version (a built-in
  pack, or a pack placed as files and never written through the service), not that the pack is a release.
- The granular writes answer the notices a registration answers (`PackRegistrationNotices`, with
  `activationsAffected`), judged by the same rule:
  - `Artifact.notices`, only in the answer of `registerPack{Directive,Paradigm,Styleguide,Toolguide}` and
    `putPack{…}`;
  - `RelationshipRegistered.notices`, required;
  - the new `PackContentRemoved`, the answer of the two `DELETE`s (see Breaking).
```

## `contracts/charter/changes/<date>-restore-the-registered-release.md`

```markdown
### Changed

- A registration at the stored `pack_version` whose content equals the revision that version was registered with
  restores it: the job succeeds with `outcome: replaced` and `previousVersion` equal to `version`, where it was
  refused `409 pack_version_conflict` (ADR-0093, amending ADR-0081 D2). Every other registration at the same or an
  older version is refused as before. The version history now also serves as the registered baseline, not for label
  reuse only (ADR-0081 D9); the `deletePack` description says so. The scenarios in
  `registration/modified-since-registered.feature` pin it.
```

## `contracts/charter/changes/<date>-granular-removals-answer-notices.md`

```markdown
### Breaking

- `deletePackArtifact` and `deletePackRelationship` answer `200` with a `PackContentRemoved` body (its `notices`: the
  floor, lock and affected-activation changes of the removal) in place of `204` with no body (ADR-0093, amending
  ADR-0065 D4). The `ETag`, the pack's new revision, is unchanged, and so is every refusal. A client that tested for
  `204` tests for `200`. The scenarios in `pack-write-notices.feature` and the existing removal scenarios pin it.
```
