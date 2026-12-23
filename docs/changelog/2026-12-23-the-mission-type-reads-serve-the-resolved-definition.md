---
okf_version: "0.2"
title: The mission-type reads serve the resolved definition
description: "The mission-type and step reads serve a type's work-package lifecycle with its guards and each step's transitions; the effective reads answer their own ETag."
doc_status: active
updated: 2026-12-23T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0089-the-mission-type-references-its-work-package-lifecycle
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
audience:
  - profile: contract-consumer
    guidance_text: Read this for the new members of the mission-type reads and their ETag, and what to regenerate.
  - profile: pack-author
    guidance_text: Read this to see how the lifecycle a mission type references reaches a consumer.
---

# The mission-type reads serve the resolved definition

The reads build [ADR-0089](/adr/0089-the-mission-type-references-its-work-package-lifecycle/) decision 11. What a pack
authors with `work_package_lifecycle`, step `transitions`, moves and completion is now served to a consumer, resolved.
Charter supplies the definition and evaluates nothing.

- **The mission-type reads** (`getPackMissionType`, `getEffectiveMissionType`) answer `workPackageLifecycle`:
  - the lifecycle, resolved in the pack that holds it;
  - its states, each with its optional `outcome`;
  - its transitions, one per source state, each with every guard entry that applies and that entry's `source`.

  They also answer `guards`, the definition of every guard named, `[]` when none is named.
- **Under an activation**, a step enhancement in force adds its lifecycle guards to the edges they name.
- **Each step** of `steps` answers its effective `transitions`: the authored ones, or the one implicit transition to
  the next step or `end`. It also answers its `workPackageMoves` and `completesWhen`. The step reads answer the same.
- **A reference that no longer resolves** is `pack_unreadable`; no partial definition is served.
- **The effective mission reads answer an `ETag`** and a `304` on a matching `If-None-Match` (#821). The pack-scoped
  reads keep the pack revision as their `ETag` and take no `If-None-Match`, as their contract says.
- **Consumers:** this is a breaking change of the charter contract. Regenerate the client. The serving packs must
  declare descriptor `schema_version` `2.0`.
