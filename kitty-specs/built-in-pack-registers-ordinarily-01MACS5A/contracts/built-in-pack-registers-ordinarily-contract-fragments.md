# Contract fragments as drafted (charter contract; the packs contract is unchanged)

The schema change is design §1 and §6.1 (`PackRegistration.level` → `$ref: PackLevel.yaml`). The fragments follow, one
`###` block per file, each owned by one WP. Dates are set when they are written. They land in `0.2.0-SNAPSHOT`, which
already holds Breaking fragments. The wording waits for the answers of design §11 (DC2, DC3). The Breaking fragment
says only what breaks and what a consumer changes; the lifted refusals are listed once, in the Changed fragment.

## WP01: `contracts/charter/changes/<date>-a-built-in-pack-is-registered-like-any-pack.md`

```markdown
### Breaking

- `PackRegistration.level` (`getPack` and the registration result) now admits `built-in`: it is `PackLevel`, as every
  other level member is, because a built-in pack is now registered and read like any other pack (ADR-0094). A client
  generated from an earlier contract with a strict enum refuses a `PackRegistration` of a built-in pack, so regenerate
  from this contract. The rc.7 migration note "Change a built-in pack only by replacing its files" no longer holds: a
  consumer that relied on `409 registration_conflict` to keep a built-in pack unchanged reads `registrationState`
  instead (ADR-0093), which says `modified` once the pack is edited. No refusal code is added or removed.
```

## WP02: `contracts/charter/changes/<date>-built-in-pack-writes-and-reads.md`

```markdown
### Changed

- A pack's level no longer decides a write or a read (ADR-0094; the Architect's ruling C of 2026-12-21 and Keystone
  D3, "A pack is a pack"). The per-artifact and relationship writes, both granular `DELETE`s, `deletePack` and both
  registrations no longer refuse a built-in pack `409 registration_conflict`; `getPack` and `getPackDocument` answer it
  where they answered `404 pack_not_found`, with its level, revision and `registrationState`. A preset's `pack` link to
  a built-in pack now resolves. A pack in a location the service does not own is still refused, at every level, with
  each path's code; a pack domain linked from outside the configuration root is now also refused on `deletePack`
  (`409 registration_conflict`) and on a registration that would create a pack (`validation_failed`), as the other
  writes already refused it. Scenarios: `pack-write-refusals.feature`, `registration/pack-uninstall.feature`,
  `registration/whole-pack-registration.feature` and `pack-document.feature` show a built-in pack written, removed,
  registered and read; `registration/registration-state.feature` reads it through `getPack`; the new
  `registration/built-in-pack-registration.feature` registers the built-in example pack into an empty root and then a
  pack that depends on it (#773), and restores a placed built-in pack after an edit.
```
