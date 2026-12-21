---
okf_version: "0.2"
title: Each release's contract is authoritative for that release
description: ADR-0022 D6 and the charter follow Keystone D1; the records that the rulings of 21 December overtake carry dated notes and a follow-up sequence.
doc_status: active
updated: 2026-12-21T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0022-contract-versions-start-at-0-x
  - plans/engineering-notes/keystone-architectural-coherence-2026-12-20
audience:
  - profile: contract-consumer
    guidance_text: Read this for what a released contract promises and when 1.0.0 comes.
  - profile: charter-service-contributor
    guidance_text: Read this before you change pack composition, presets or relationship identity.
---

# 2026-12-21 — Each release's contract is authoritative for that release

- **ADR-0022 D6 is replaced** to match Keystone disposition D1, on the Architect's answer "Amend D6" of 21 December.
  Each released contract is authoritative for that release. Consumers adopt a release through the generated client,
  and a qualified released candidate may serve Core's present release. 1.0.0 is still the Operator's call, but it no
  longer waits on a switched route.
- **The charter** drops the core oracle and the core-compatibility clauses that were to return at incorporation. The
  Operator accepts this text at merge.
- **Records the rulings overtake** carry dated notes and keep describing what the service does until the behavior
  changes:
  - the level ordering and the settler rule (ADR-0048, ADR-0053, the resolution model, C15, C17, C18, C21 and C34);
  - the preset floor (C29, C31);
  - the one-relationship-per-pair rule (ADR-0027, ADR-0036, ADR-0045);
  - built-in registration (ADR-0065 D3).

  The "Until #358" texts are marked stale. The sequence is in
  [Operation Keystone, section 15](/plans/engineering-notes/keystone-architectural-coherence-2026-12-20/#15-addendum-the-keystone-rulings-of-20-and-21-december-and-the-follow-up-sequence).
