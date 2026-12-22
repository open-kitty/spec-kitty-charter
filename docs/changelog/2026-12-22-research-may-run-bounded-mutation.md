---
okf_version: "0.2"
title: Research may make a bounded local mutation run
description: An Op that researches tests or the mutation signal may make the same narrowed PIT run that mission work may, not only mission work.
doc_status: active
updated: 2026-12-22T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0062-nightly-mutation-floor
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you run PIT locally for an investigation rather than a mission.
---

# 2026-12-22 — Research may make a bounded local mutation run

**The targeted-run rule named only mission work, yet Operation Canary's researcher needed local runs** when the weekly
run's reports could not be reached. [ADR-0062](/adr/0062-nightly-mutation-floor/) (amendment of 2026-12-22) and the
charter now say so explicitly, and record Canary's runs as permitted research.

- **Allowed:** an Op researching tests or the mutation signal may run PIT narrowed to the named classes it needs
  evidence about, with `-I service/packs/pit-targets.init.gradle` and `-Dpit.classes=<fully qualified names>`; a module
  or shard only when the workflow's reports cannot be reached. Its record states the command and holds the triage; no
  floor, margin or score comes from it.
- **Unchanged:** the weekly run and its scope, `infra.storage` included. Canary found that the per-PR gates do not reach
  storage's consequential crash-repair, lock-release and failure-cleanup paths.
