---
okf_version: "0.2"
title: Packs compose by dependency, and the pack level is retired
description: The holder that builds on every other holder wins by an explicit replacement; contests are settled from a common dependent; pack_level is a display label; descriptors are 2.0.
doc_status: active
updated: 2026-12-22T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override
  - guides/compose-packs
  - architecture/composition-and-activation-rules
  - guides/check-packs
audience:
  - profile: pack-author
    guidance_text: Read this for the overrides entries your pack now declares, the refusals that are new, and the 2.0 descriptor.
  - profile: contract-consumer
    guidance_text: Read this for the removed PackLevel and level members, the optional OfferingPack.level and the closure tag v2.
  - profile: governance-lead
    guidance_text: Read this for how the foundation packs and an organization's pack now compose, and how stored packs are upgraded.
---

# 2026-12-22 — Packs compose by dependency, and the pack level is retired

**A pack is a pack.** Composition no longer reads a level: built-in, org and project decide nothing.
[ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/) records the
rulings; the [composition rules](/architecture/composition-and-activation-rules/) state them.

- **Replace explicitly.** The holder that builds on every other holder of an id wins, naming each copy it replaces
  with `{artifact, replaces, version}` (presets: `{preset, replaces, version}`); without it, `pack_sibling_conflict`.
  The entry is added by a whole-pack registration
  ([guide](/guides/compose-packs/#replace-an-artifact-of-a-pack-you-build-on)).
- **Settle a contest.** Unordered holders are refused unless a pack that builds on all of them settles it with
  `{artifact, member, version}`.
- **Behavior changes** (`### Breaking`). A pack that replaced another's artifact without depending on it is now a
  refused contest; any pack may depend on any pack; the floor is every governing preset copy in the closure.
- **The level is a label.** `pack_level` is optional free text, answered as `OfferingPack.level`. `PackLevel`, the
  reads' `level` and the three level codes are removed; the closure tag is `charter-closure/v2`.
- **Descriptors are `schema_version: "2.0"`**, and `org-fragment` is `drg-fragment`. A stored pre-2.0 pack refuses the
  closures that hold it `pack_unreadable` until its 2.0 release is registered
  ([upgrade](/guides/compose-packs/#upgrade-a-stored-pack-to-schema_version-20)).
- **Consumers.** Regenerate your client. Open Packs moves its packs to 2.0 and renames its aggregator in its next
  release; until then this service refuses its current packs. Charter's example pack `built-in` is now `baseline`.
