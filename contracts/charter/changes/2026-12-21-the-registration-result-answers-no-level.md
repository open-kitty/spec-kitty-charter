### Breaking

- `PackRegistration.level` is removed: the result of a registration (`getPackRegistration`'s `result`) and `getPack`
  answer no level. It was a required member, so a client generated from `0.2.0-rc.7` refuses an answer without it;
  regenerate the client from this contract. No replacement member is offered. A consumer that needs the level a pack
  declares reads `pack_level` from the pack's descriptor (`pack.yaml`), or the pack's `level` in `getOffering`, for as
  long as those carry it.
- `0.2.0-rc.7`'s "a built-in pack changes only by replacing its files" no longer holds: no write refuses a pack for
  the level it declares, so a pack that declares `pack_level: built-in` is created, written and removed through the
  service as any pack (see Changed). A consumer that relied on the `409 registration_conflict` to keep such a pack
  unchanged no longer gets it; the pack's `registrationState` shows a local change as `modified`.
