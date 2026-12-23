### Added

- `PackRegistrationNotices.packsAwaitingUpgrade`: every stored pack, other than the written one, whose `pack.yaml`
  predates descriptor `schema_version` `"2.0"` (it declares none, or a version string below `"2.0"`). The write's
  impact on such a pack's closures cannot be judged, so it is treated as absent: only what that absence causes for a
  pack that builds on it is excused (the dependency on it, and the overrides entries and references naming it), and
  every other fault refuses the write as usual, a pack's naming a pre-2.0 pack it does not build on included.
  Packs are registered again dependencies first without a deadlock (ADR-0095). Example:
  `PackRegistrationStatus.awaiting-upgrade`.
