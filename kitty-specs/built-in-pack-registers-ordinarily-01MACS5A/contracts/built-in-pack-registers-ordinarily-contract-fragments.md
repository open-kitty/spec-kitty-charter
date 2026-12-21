# Contract fragments as drafted (charter contract; the packs contract is unchanged)

The schema change is design §1 and §6.1 (`PackRegistration.level` → `$ref: PackLevel.yaml`). The fragments follow, one
`###` block per file, each owned by one WP. Dates are set when they are written. They land in `0.2.0-SNAPSHOT`, which
already holds Breaking fragments. The wording waits for the answers of design §11 (DC2, DC3).

## WP01: `contracts/charter/changes/<date>-a-built-in-pack-is-registered-like-any-pack.md`

```markdown
### Breaking

- A built-in pack is registered, written and removed like any other pack (ADR-0094; the Architect's ruling C of
  2026-12-21 and Keystone D3, "A pack is a pack"). `PackRegistration.level` (`getPack` and the registration result) now
  admits `built-in`: it is `PackLevel`, as every other level member is. A client generated from an earlier contract
  with a strict enum refuses a `PackRegistration` of a built-in pack, so regenerate from this contract.
  The rc.7 entry "a built-in pack is read-only on every write" and its migration note, "Change a built-in pack only by
  replacing its files", no longer hold: the per-artifact and relationship writes, both granular `DELETE`s, `deletePack`
  and both registrations no longer refuse a pack for its level. A consumer that relied on `409 registration_conflict`
  to keep a built-in pack unchanged reads `registrationState` instead (ADR-0093): a pack edited since it was recorded
  reads `modified`. A pack in a read-only location is refused as before, at every level, by the same codes. No refusal
  code is added or removed.
```

## WP02: `contracts/charter/changes/<date>-built-in-pack-writes-and-reads.md`

```markdown
### Changed

- `getPack` and `getPackDocument` answer a built-in pack as any pack, where they answered `404 pack_not_found`: its
  level, revision and `registrationState`, and its document when it holds a `README.md`. A preset's `pack` link to a
  built-in pack now resolves. The `409` descriptions of the pack writes no longer name a built-in pack; `deletePack`'s
  still names a pack in a read-only location and a linked pack. Scenarios: `pack-write-refusals.feature`,
  `registration/pack-uninstall.feature`, `registration/whole-pack-registration.feature` and `pack-document.feature`
  now show a built-in pack written, removed, registered and read; `registration/registration-state.feature` reads it
  through `getPack`; the new `registration/built-in-pack-registration.feature` registers the built-in example pack into
  an empty root and then a pack that depends on it (#773).
```
