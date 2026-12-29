---
okf_version: "0.2"
title: A consultation says why it lists an item
description: Both context reads name the relationships that brought an item in, with their authored conditions, and say whether the item is listed in its own right.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0088-a-charter-is-consulted-without-a-mission
  - guides/consult-a-charter-without-a-mission
audience:
  - profile: contract-consumer
    guidance_text: Read this before you regenerate a client; three response schemas change.
  - profile: governance-lead
    guidance_text: Read this to see how a conditional requirement is now told from an unconditional one.
---

# 2026-12-29 — A consultation says why it lists an item

**An item required only in some cases can now be told from one that always applies** (#782, and the titles #783 asks for;
[ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/)).

- **Why.** A requirement was listed without the condition its author wrote, so it read as one for all work.
- **What is new.** An item carries `reachedBy`, the `requires` and `suggests` relationships that led to it, each with its
  `when` and `reason`, and `listedInOwnRight`, whether the read starts from it. A `when` limits an item only when
  `listedInOwnRight` is false.
- **Requirements not adopted.** `unadoptedRequirements` gives each requiring relationship with its condition, where it
  gave a bare URN.
- **Titles.** An artifact asked by name, or named in the `not_listed` inventory, comes with its title.
- **What does not change.** Which items are listed, their order, their standing and `appliesThrough`. Charter serves a
  condition and does not evaluate it.
- **For a client.** Regenerate it: the changes are breaking for a client with closed schemas.
  [Consult a Charter without a mission](/guides/consult-a-charter-without-a-mission/) shows how to read them.
