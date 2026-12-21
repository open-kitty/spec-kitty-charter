### Changed

- A registration at the stored `pack_version`, whose content equals that version's `registeredRevision`, restores it.
  The job succeeds with `outcome: replaced` and `previousVersion` equal to `version`, where it was refused
  `409 pack_version_conflict` (ADR-0093, amending ADR-0081 D2). Every other check of a replacement still applies:
  the preconditions, the level's mutability, the inbound references and the impact notices.
- Every other registration at the same or an older version is refused as before, and the refusal's detail for the
  same version now also names the content it was registered with.
- The version history now also records the baseline the registration state and the restore read, not only label reuse
  (ADR-0081 D9): before the service's first write to a pack placed as files, and before a `deletePack`, it records the
  revision a registration of the pack's files would have. Uploading those files then restores the pack. The
  `deletePack` description says so.
- A version history that cannot be read is never read as empty, so it now answers `500 pack_unreadable` in three
  more places (ADR-0093):
  - a registration at the stored version with content other than the stored one, which `409
    pack_version_conflict` answered: whether it restores is read from the history before the version order;
  - a `deletePack` of a pack whose own files cannot be read, which was removed;
  - a per-artifact or relationship write, which did not read the history: it records the baseline before the write.

  Nothing is written in any of them.
- The `getPack` description states that its `ETag`, the revision, does not cover `registrationState` or
  `registeredRevision`.
- The scenarios in `registration/restore-the-registered-release.feature` pin it.
