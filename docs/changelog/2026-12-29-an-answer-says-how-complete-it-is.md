---
okf_version: "0.2"
title: An answer says how complete it is
description: Answers that are put together from several parts carry a required completeness member, and one pack that cannot be read no longer hides the others in the offering.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0101-an-answer-says-how-complete-it-is
  - architecture/complete-and-partial-answers
  - api/service-contract
audience:
  - profile: contract-consumer
    guidance_text: Read this before you regenerate a client of the offering or of the guidance reads.
  - profile: charter-service-contributor
    guidance_text: Read this for when a read answers in part and when it refuses.
---

# 2026-12-29 — An answer says how complete it is

**Charter answers with what it can, and is clear about what is partial** (#841, #777,
[ADR-0101](/adr/0101-an-answer-says-how-complete-it-is/), proposed). See
[Complete and partial answers](/architecture/complete-and-partial-answers/).

- **What is new.** `completeness` is `complete` or `partial`. It is on the offering, on one item of a pack, and on the
  answers under an activation that are put together from several parts.
- **The offering.** One pack with an invalid file no longer refuses the whole offering. The other packs are served, and
  `refusedClosures` lists the broken pack and each pack that builds on it. An unreadable `pack.yaml` still refuses it.
- **Guidance does not change.** It is refused when a pack it builds on cannot be read. What is served is `complete`.
- **One item of a pack.** Its `node` is served when only `drg/fragment.yaml` cannot be read.
- **A missing pack is named.** `missingPacks` holds the `pack_id` that is needed and that no configured pack declares.
- **For a client.** Regenerate it, and check `completeness`. Do not read a `200` of the offering as proof that every
  pack is sound.
