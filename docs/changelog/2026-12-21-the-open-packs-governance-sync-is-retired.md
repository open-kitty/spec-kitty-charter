---
okf_version: "0.2"
title: The Open Packs governance sync is retired
description: "openPacksRef, syncPacks, the pack lockfile, the CI pack steps and the org pack entries are removed; this repository no longer syncs or registers Open Packs' packs."
doc_status: active
updated: 2026-12-21T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0070-charter-tests-own-example-packs-not-open-packs-content
  - adr/0092-a-mission-type-declares-its-requirement-kinds
  - guides/service-build
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for why a new worktree no longer syncs packs and CI no longer checks out Open Packs.
  - profile: pack-author
    guidance_text: Read this for why charter no longer bumps a pin of Open Packs.
---

# 2026-12-21 — The Open Packs governance sync is retired

The Operator decided "Retire the sync" on 21 December. `openPacksRef` fed only ADR-0070 decision 5's sync of
`packs/internal` and `packs/qa` into this repository's org layer, and that org layer was already lost under the as-is
CLI.

- **Removed:** `openPacksRef` in `gradle.properties`, the `syncPacks` task, `scripts/packs/sync_packs.py`,
  `packs/open-packs.lock.yaml` and their `.gitignore` entries.
- **CI:** `service.yml`, `sonar.yml`, `mutation-testing.yml` and `timing-nightly.yml` no longer check out Open Packs or
  sync the packs. The Sonar summary drops its pack-sync row.
- **Config:** `.kittify/config.yaml` registers no org pack.
- **Records:** ADR-0070 decision 5 carries an amendment that waits on the Architect's sign-off. ADR-0092's delivery
  order no longer has Charter bump `openPacksRef`, and ADR-0036 carries a note. The charter states the present state.
- **Unchanged:** charter's tests read charter's own example packs, and a local drift test still takes
  `-PopenPacksDir=<path>`.
