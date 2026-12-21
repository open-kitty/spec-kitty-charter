---
okf_version: "0.2"
title: A pack modified since it was registered says so
description: A stored pack answers registrationState; its recorded content restores at the same version; granular writes answer notices, and two DELETEs answer 200.
doc_status: active
updated: 2026-12-21T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version
  - adr/0081-pack-uninstall-and-the-version-order
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0012-pack-mutability-policy
  - guides/compose-packs
  - conformance/divergence-register
audience:
  - profile: contract-consumer
    guidance_text: Read this for the new registrationState member, the restore, and the DELETE answers that change from 204 to 200.
  - profile: pack-author
    guidance_text: Read this for when a pack you edited through the service reads modified, and how to restore the content you registered.
  - profile: charter-service-contributor
    guidance_text: Read this if you change the version history or a granular write.
---

# 2026-12-21 — A pack modified since it was registered says so

**A per-artifact or relationship write changed a registered pack under the same version, and nothing said so.** The
Architect ruled "Accept, implement now" on 2026-12-21 (Wayfinder #120, gap 3);
[ADR-0093](/adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version/) records it.

- **The state on read.** `getPack`, the registration result, the offering and an activation's packs read answer
  `registrationState`: `registered`, `modified` or `unrecorded`, against the revision the service first recorded for
  the pack's version (`registeredRevision`). Nothing new is stored; no value says a pack is an upstream release.
- **The restore.** Uploading the recorded content at the stored version restores it (`replaced`). Other content at
  the same or an older version is still refused `409 pack_version_conflict`. A pack placed as files gets its baseline
  before its first write through the service, so its files restore it too.
- **Notices on granular writes.** They answer the notices a registration answers. `deletePackArtifact` and
  `deletePackRelationship` answer `200 PackContentRemoved` in place of `204` (`### Breaking`; `deletePack` still
  answers `204`). An unreadable version history refuses `500 pack_unreadable`.
- **The records.** ADR-0081 and ADR-0065 carry amendments, and ADR-0012 decision 1 and the `MutabilityLevel` javadoc
  now say an `extendable` artifact may be deactivated (gap 6). See [Compose packs](/guides/compose-packs/) and
  [DIV-602](/conformance/divergence-register/#div-602-a-replacement-moves-the-version-forward-and-a-version-is-never-reused-with-other-content).
- **Release.** One Charter release after rc.7; Core and Open Packs change nothing to ship it. A generated client needs
  a service of this release, since `registrationState` and `RelationshipRegistered.notices` are required.
