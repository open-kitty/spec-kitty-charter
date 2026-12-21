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
- The result of a `replaced` registration reports the pack it replaced (ADR-0093, ruling (b)): `PackRegistration`
  gains two optional members, present only when `outcome` is `replaced`, a dry run's included:
  - `previousRevision`: the revision of the stored pack the replace discarded;
  - `previousRegistrationState`: that pack's `registrationState` (`registered`, `modified` or `unrecorded`), judged
    under the locks before the swap as `getPack` judges it.

  A restore over a `modified` pack answers `previousRegistrationState: modified`: it discarded the changes the
  per-artifact and relationship writes made, at `previousRevision`. A client that ignores unknown members is
  unaffected.
- The registration state of an `unchanged` result is read from the version history each time
  `getPackRegistration` is read, so it can differ between two reads, and a history that cannot be read answers
  `500 pack_unreadable` there.
- The scenarios in `registration/registration-state.feature` pin it.
