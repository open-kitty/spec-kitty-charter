### Changed

- The level a pack declares no longer decides access: no registration, write, removal or read is refused because a
  pack declares a level (ADR-0094; #773). Two level rules remain until S2: a replace may not change its declared level
  (`422`, ADR-0094's DC4), and the composition still refuses `pack_level_violation`. A pack that declares
  `pack_level: built-in` was refused `409 registration_conflict` by 14 operations, and `404 pack_not_found` by two
  reads; each now answers it as any pack. The foundation packs are ordinary packs that are published and recommended
  for initial provisioning, and they are registered, written, removed and read as any pack. No refusal code is added
  or removed, and no shape changes but `PackRegistration.level` (see Breaking).
  - `registerPackFromArchive` and `registerPackFromSource` create or replace such a pack by the checks every pack
    meets: the location, the `pack_id` and name, the identity of a replace (the same `pack_id` and the same declared
    level, `422`), the version order and the restore, the preconditions, the locks of the packs it builds on, the
    inbound references and the impact check.
  - The 11 granular writes (`registerPack{Directive,Paradigm,Styleguide,Toolguide}`,
    `putPack{Directive,Paradigm,Styleguide,Toolguide}`, `putPackRelationship`, `deletePackRelationship` and
    `deletePackArtifact`) write into such a pack as into any pack. A pack's own locks do not bind it (B8): they still
    refuse an override by the packs built on it. The write answers its notices and the pack then reads `modified`.
  - `deletePack` removes such a pack as any pack: refused `409 pack_has_dependents` while a pack or an activation
    depends on it, and `409 registration_conflict` in a read-only location or as a link.
  - `getPack` answers such a pack's `PackRegistration` with its `registrationState`, where it was `404
    pack_not_found`, and `getPackDocument` answers its `README.md`. A preset's `pack` link, which named
    `/packs/{packId}` for every pack, now resolves for such a pack too.
- A lock that a pack declares over an artifact of a pack it builds on judges the packs built on the locking pack, never
  the source pack: a write into the source pack is done under it, the notices name the affected activations, and the
  source reads `modified` (ADR-0094, DC12).
- A pack domain linked out of the configuration root is read-only through the service on every write (#285, ADR-0038
  as amended): a create into it, and its dry run, is refused `422 validation_failed`; the dry run of a replace of a
  pack in it is refused `500 pack_unreadable`, the replace's own answer, where it predicted success; and `deletePack`
  and its dry run of a pack in it are refused `409 registration_conflict`. The replace itself and the granular writes
  were already refused `500 pack_unreadable`. Nothing is written. The location is judged before the identity, the
  `unchanged` answer and the preconditions, so a replace of a pack in such a domain that re-sends the stored pack
  (`unchanged` before) or sends a stale `If-Match` (`412` before) is now refused `500 pack_unreadable` too, and so is
  its dry run. Whether that order should change is not contracted; #844 tracks it.
- The prose of `getPack`, `getPackDocument`, `PackDocumentNotFound`, `OfferingPack.registrationState`,
  `CharterRefusalCode` (`registration_conflict`) and the write paths' `409` answers no longer names a level.
- The scenarios in `registration/foundation-packs-register-ordinarily.feature` pin it, with charter's example pack
  `built-in` standing in for a foundation pack (ADR-0070).
