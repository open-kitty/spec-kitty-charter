### Breaking

- A built-in pack is read-only on every write, as ADR-0065 D3 decides: the per-artifact writes (`registerPack` and
  `putPack` of a directive, a paradigm, a styleguide or a toolguide), `putPackRelationship`, `deletePackRelationship`
  and `deletePackArtifact` now refuse a pack storage serves at the built-in level with `409 registration_conflict`
  and write nothing, the answer the whole-pack registration and `deletePack` already gave. Before, only those two
  refused it, so a built-in pack placed as files under the configuration root took piecemeal edits. Each operation
  already declared `409` and the code; the descriptions of their `409` now name the case. No shape changes, and no
  write into an org or project pack changes. A write that would
  also be refused on other grounds (a missing or stale If-Match, an unknown pack, artifact or edge, invalid content) may be
  answered with that refusal instead; which refusal answers is not part of the contract, and nothing is written either
  way. A consumer that
  changed a built-in pack's artifacts or registered edges through these writes stops doing so: a built-in pack changes
  only by replacing its files where it is placed. The scenarios in `pack-write-refusals.feature` and
  `registration/pack-uninstall.feature` pin it.
