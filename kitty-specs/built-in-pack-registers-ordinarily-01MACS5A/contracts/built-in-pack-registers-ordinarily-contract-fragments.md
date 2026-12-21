# Contract fragments as drafted (charter contract; the packs contract is unchanged)

The schema change: `PackRegistration.level` is removed (the Operator's ruling on DC2, design §0 R8.2). One `###` block
per file, each owned by one WP; dates are set when written. They land in `0.2.0-SNAPSHOT`, which already holds
Breaking fragments. The Breaking fragment says only what breaks and what a consumer changes; the lifted refusals are
in the Changed fragment.

## WP01: `contracts/charter/changes/<date>-the-registration-result-answers-no-level.md`

```markdown
### Breaking

- `PackRegistration` (`getPack` and the result of `registerPackFromArchive` and `registerPackFromSource`) no longer
  has `level`. A pack's level decides no write, registration or read (ADR-0094), and the registration result carries
  none. A client generated from an earlier contract requires the member, so regenerate from this contract, and stop
  reading `level` from a registration; no replacement is offered. The rc.7 migration note "Change a built-in pack only
  by replacing its files" no longer holds: a consumer that relied on `409 registration_conflict` to keep such a pack
  unchanged reads `registrationState` instead (ADR-0093), which says `modified` once the pack is edited. No refusal
  code is added or removed.
```

## WP02: `contracts/charter/changes/<date>-the-pack-level-decides-no-write-or-read.md`

```markdown
### Changed

- A pack's level no longer decides a write or a read (ADR-0094; the Architect's ruling C and the Operator's direction
  of 2026-12-21, "A pack is a pack"). The per-artifact and relationship writes, both granular `DELETE`s, `deletePack`
  and both registrations no longer refuse a pack that declares `pack_level: built-in` with `409 registration_conflict`;
  `getPack` and `getPackDocument` answer every configured pack, where they answered `404 pack_not_found` for such a
  pack. A preset's `pack` link now always resolves. A pack in a location the service does not own is still refused,
  whatever its level, with each path's code; a pack domain linked from outside the configuration root is now also
  refused on `deletePack` (`409 registration_conflict`) and on a registration that would create a pack
  (`422 validation_failed`), as the other writes already refused it. Scenarios: `pack-write-refusals.feature`,
  `registration/pack-uninstall.feature`, `registration/whole-pack-registration.feature` and `pack-document.feature`
  show such a pack written, removed, registered and read; `registration/registration-state.feature` reads it through
  `getPack`; the new `registration/foundation-packs-register-ordinarily.feature` registers a foundation pack into an
  empty root and then a pack that depends on it (#773), and restores a placed pack after an edit.
```
