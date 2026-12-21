---
okf_version: "0.2"
title: The pack level decides no write, registration or read
description: The foundation packs register, change, are removed and are read as any pack; the registration result answers no level; a linked-out pack domain is read-only on every write.
doc_status: active
updated: 2026-12-21T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0094-the-pack-level-decides-no-write-registration-or-read
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0081-pack-uninstall-and-the-version-order
  - adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version
  - guides/run-the-service
  - guides/compose-packs
audience:
  - profile: contract-consumer
    guidance_text: Read this for the removed PackRegistration.level and the refusals that no longer answer.
  - profile: governance-lead
    guidance_text: Read this for how the foundation packs are given to the service now.
  - profile: pack-author
    guidance_text: Read this for why a pack that declares pack_level built-in is now registered and written like any pack.
---

# 2026-12-21 — The pack level decides no write, registration or read

**A pack that declared `pack_level: built-in` could not be registered, written, removed or read through the service,
so the foundation packs could only be placed as files.** Ruling C and the Operator's direction ("A pack is a pack")
retire that; [ADR-0094](/adr/0094-the-pack-level-decides-no-write-registration-or-read/) records it. The rule of the
[2026-12-20 entry](/changelog/2026-12-20-a-built-in-pack-is-read-only-on-every-write/), that such a pack is read-only
on every write, no longer holds.

- **Every pack by the same rules.** The 14 writes that refused such a pack `409 registration_conflict` treat it as any
  pack, and `getPack` and `getPackDocument` answer it. A local change shows as `modified` (ADR-0093).
- **The foundation packs are ordinary packs**, published and recommended for initial provisioning. They are registered
  in dependency order like any pack, and placing them as files stays supported.
  [Run the service](/guides/run-the-service/#give-it-the-open-packs-foundation-packs) stays qualified on placement
  until the next candidate re-qualifies the registration path.
- **The registration result answers no level** (`### Breaking`). `PackRegistration.level` is removed; regenerate a
  client generated from `0.2.0-rc.7`.
- **What still protects a pack:** its locks against the packs built on it, its dependents, and `offering:publish`.
  No Charter-mediated read-only offering exists yet; ADR-0094 records it as open.
- **A pack domain linked out of the configuration root is read-only on every write**, the create and the removal
  included (ADR-0081 decision 8).
- **The records.** ADR-0065 D3's read-only rule, `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1 are superseded; ADR-0081
  decision 8 is amended. One Charter release after rc.7; Core and Open Packs change nothing to ship it.
