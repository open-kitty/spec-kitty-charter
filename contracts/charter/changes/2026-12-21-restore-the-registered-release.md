### Changed

- A registration at the stored `pack_version`, whose content equals that version's `registeredRevision`, restores it.
  The job succeeds with `outcome: replaced` and `previousVersion` equal to `version`, where it was refused
  `409 pack_version_conflict` (ADR-0093, amending ADR-0081 D2). Every other check of a replacement still applies:
  the preconditions, the level's mutability, the inbound references and the impact notices.
- A restore over a `modified` pack discards the changes the per-artifact and relationship writes made, and they cannot
  be recovered from the service: the history keeps only the first revision recorded for a version. A change of bodies
  only names no activation, so its notices can be empty. The result says so: `previousRegistrationState` is `modified`
  and `previousRevision` names the discarded revision (`### Added`). `If-Match` stays optional, so an unattended
  re-send of the registered archive still discards them. To protect them, read the pack's `registrationState` first,
  or send `If-Match` with the revision last read: it is compared with the stored pack's current revision, so after a
  granular write a stale one is refused `412`.
- Every other registration at the same or an older version is refused as before, and the refusal's detail for the
  same version now also names the content it was registered with.
- The version history now also records the baseline the registration state and the restore read, not only label reuse
  (ADR-0081 D9): before the service's first write to a pack placed as files, and before a `deletePack`, it records the
  revision a registration of the pack's files would have. Uploading those files then restores the pack. The
  `deletePack` description says so.
- A version history that cannot be read is never read as empty, so it now answers `500 pack_unreadable` in four
  more places (ADR-0093):
  - a registration at the stored version with content other than the stored one, which `409
    pack_version_conflict` answered: whether it restores is read from the history before the version order;
  - a `deletePack` of a pack whose own files cannot be read, which was removed;
  - a per-artifact or relationship write, `deletePackArtifact` and `deletePackRelationship` among them, which did not
    read the history: it records the baseline before the write;
  - a replace whose stored version's history entry holds a revision that is no revision token, which was replaced:
    the state of the pack it replaces cannot be judged, as `getPack` cannot judge it.

  Nothing is written in any of them.
- The `getPack` description states that its `ETag`, the revision, does not cover `registrationState` or
  `registeredRevision`.
- The scenarios in `registration/restore-the-registered-release.feature` pin it.
