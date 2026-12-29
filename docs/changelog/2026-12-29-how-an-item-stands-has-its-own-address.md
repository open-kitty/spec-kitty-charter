---
okf_version: "0.2"
title: How an item stands has its own address
description: The generic read of one item under an activation is replaced by a /meta read that says how the item stands, for each kind an activation can select.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0100-how-an-item-stands-is-read-at-its-meta-address
  - api/service-contract
  - development/hypermedia-hateoas
audience:
  - profile: contract-consumer
    guidance_text: Read this before you regenerate a client that reads one item under an activation.
  - profile: charter-service-contributor
    guidance_text: Read this for the relation every item now links.
---

# 2026-12-29 — How an item stands has its own address

**A client can follow every link of an item and decode the answer** (#796,
[ADR-0100](/adr/0100-how-an-item-stands-is-read-at-its-meta-address/), proposed).

- **Why.** A mission type and five other kinds have a read of their own at the address of the generic item read. A
  generated client that used the generic read for a mission type could not decode the answer.
- **What is new.** `getEffectiveArtifactMeta`, at the item's address followed by `/meta`, tells whether the item is in
  force and why. Items link it as `meta`.
- **What goes.** `getEffectiveArtifact`. The link `effective-artifact` stays only for kinds with an effective read of
  their own.
- **For a client.** Regenerate it. Read the state at `/meta` and the content through the `artifact` link. That is one
  extra request for each item you read with `include=body` before. An item can be read when it links `meta`. Pack
  Composer reads the old address and must change.
- **For a token.** `artifact` needs `offering:read`. With `activation:read` alone, use `include=body` on the effective
  list or a context read.
- **What does not change.** The reads that belong to one kind, apart from a `meta` link; the pack-scoped reads; and
  `include=body` on the effective list and the context reads.
- **An exception.** An asset cannot be selected, so it has no state and no `/meta`.
