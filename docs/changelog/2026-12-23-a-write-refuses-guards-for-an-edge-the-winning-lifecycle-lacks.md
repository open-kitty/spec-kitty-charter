---
okf_version: "0.2"
title: A write refuses guards for a lifecycle edge that is not there
description: "A write that would put in force lifecycle guards for an edge the winning lifecycle lacks is refused 422 lifecycle_edge_missing, not caught only by later reads."
doc_status: active
updated: 2026-12-23T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0089-the-mission-type-references-its-work-package-lifecycle
audience:
  - profile: contract-consumer
    guidance_text: Read this for the new 422 code the activation and pack writes can answer.
  - profile: pack-author
    guidance_text: Read this when a registration or an activation write is refused lifecycle_edge_missing.
---

# A write refuses guards for a lifecycle edge that is not there

**A write could accept a step enhancement whose lifecycle guards applied to nothing, and only the later reads caught
it.** This happens when another pack replaces the mission type, and the winning version's lifecycle lacks the edge, or
it references no lifecycle ([ADR-0089](/adr/0089-the-mission-type-references-its-work-package-lifecycle/),
[#868](https://github.com/open-kitty/spec-kitty-charter/pull/868)).

- **Before:** the write was accepted, and the activation's mission-type reads then refused the definition with `500
  pack_unreadable`.
- **After:** the write is refused `422 lifecycle_edge_missing`, naming the enhancement, its pack, the edge and the
  version in force. This covers the activation writes, registration and the impact-checked pack writes. The reads are
  unchanged.
- **For operators:** a stored activation already in that state refuses every registration and impact-checked pack write
  whose closure it shares, unrelated ones included, until it is fixed: unselect or deactivate the enhancement, or change
  the packs. The detail names the activation.
