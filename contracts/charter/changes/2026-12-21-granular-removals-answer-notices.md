### Breaking

- `deletePackArtifact` and `deletePackRelationship` answer `200` with a `PackContentRemoved` body (its `notices`, and
  `_links.artifacts`) in place of `204` with no body (ADR-0093, amending ADR-0065 D4 and reversing decision
  `DM-01M6TQ62HXYF362GAFS2BZ3PGF`). The `ETag`, the pack's new revision, is unchanged, and so is every refusal but
  one: a version history that cannot be read now refuses them `500 pack_unreadable`, as the restore's `### Changed`
  entry says.
  `deletePack` still answers `204`. A client that tested for `204` tests for `200`, and reads the `ETag` as before.
  `pack-write-notices.feature` and the existing removal scenarios pin it.
