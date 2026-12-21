# Contract fragments as drafted (charter contract; the packs contract is unchanged)

The schema text is in design §3.1 (`PackRegistration`), §3.2 (`OfferingPack`, the `ActivationPackList` tag) and §5.3
(`Artifact.notices`, `RelationshipRegistered.notices`, `PackContentRemoved`). The changelog fragments follow, one
`###` block per file, each owned by one WP. Dates are set when they are written. The `### Breaking` lands in
`0.2.0-SNAPSHOT`, which already holds Breaking fragments.

## WP01: `contracts/charter/changes/<date>-pack-registration-state.md`

```markdown
### Added

- A stored pack says whether it is the content the service recorded for its version (ADR-0093). `PackRegistration`
  (`getPack` and the registration result) and `OfferingPack` (`getOffering` and `listActivationPacks`) gain two
  members:
  - `registrationState` (required):
    - `registered` when the stored revision equals the revision the service first recorded for the stored
      `pack_version` (at its registration, or before the service's first write to a pack placed as files);
    - `modified` when it differs, as after a per-artifact or relationship write;
    - `unrecorded` when the service holds no record of the version.
  - `registeredRevision`: that recorded revision, absent when `unrecorded`.

  Nothing is stored: both are derived from the version history the service already keeps (IC-16). A client generated
  from this contract refuses an answer without `registrationState`, so it needs a service of this release or later.
  No value says a pack is an upstream release. The entity tag of `listActivationPacks` now also covers these states.
```

## WP02: `contracts/charter/changes/<date>-restore-the-registered-release.md`

```markdown
### Changed

- A registration at the stored `pack_version`, whose content equals that version's `registeredRevision`, restores it.
  The job succeeds with `outcome: replaced` and `previousVersion` equal to `version`, where it was refused
  `409 pack_version_conflict` (ADR-0093, amending ADR-0081 D2).
- Every other registration at the same or an older version is refused as before.
- The version history now also records the baseline the registration state and the restore read, not only label reuse
  (ADR-0081 D9). The `deletePack` description says so.
- The scenarios in `registration/restore-the-registered-release.feature` pin it.
```

## WP03: `contracts/charter/changes/<date>-granular-writes-answer-notices.md`

```markdown
### Added

- The granular writes answer the notices a registration answers (`PackRegistrationNotices`: the floor, lock and
  affected-activation changes), judged by the same rule (ADR-0093):
  - `Artifact.notices`, only in the answer of `registerPack{Directive,Paradigm,Styleguide,Toolguide}` and `putPack{…}`;
  - `RelationshipRegistered.notices`, required;
  - `PackContentRemoved.notices`, the answer of the two `DELETE`s (see Breaking).

  A client generated from this contract refuses a `RelationshipRegistered` answer without `notices`, so it needs a
  service of this release or later.
```

## WP03: `contracts/charter/changes/<date>-granular-removals-answer-notices.md`

```markdown
### Breaking

- `deletePackArtifact` and `deletePackRelationship` answer `200` with a `PackContentRemoved` body (its `notices`) in
  place of `204` with no body (ADR-0093, amending ADR-0065 D4 and reversing decision `DM-01M6TQ62HXYF362GAFS2BZ3PGF`).
- The `ETag`, the pack's new revision, is unchanged, and so is every refusal. `deletePack` still answers `204`.
- A client that tested for `204` tests for `200`.
- `pack-write-notices.feature` and the existing removal scenarios pin it.
```
