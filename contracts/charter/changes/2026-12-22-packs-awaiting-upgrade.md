### Added

- `PackRegistrationNotices.packsAwaitingUpgrade`: every stored pack, other than the written one, whose `pack.yaml`
  predates descriptor `schema_version` `"2.0"`. The write's impact on such a pack's closures cannot be judged, so it is
  treated as absent: only the missing dependency on it is excused, and every other fault refuses the write as usual.
  Packs are registered again dependencies first without a deadlock (ADR-0095). Example:
  `PackRegistrationStatus.awaiting-upgrade`.
