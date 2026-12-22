### Added

- `PackRegistrationNotices.packsAwaitingUpgrade`: the stored packs whose pre-2.0 descriptor is the only fault of a
  closure a write joins. The write is not refused for them, so packs are registered again dependencies first without
  a deadlock (ADR-0095).
