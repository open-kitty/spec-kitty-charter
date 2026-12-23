---
okf_version: "0.2"
title: The install guide is re-qualified on service rc.8
description: Run the service is re-qualified on Linux x64 with service-v0.1.0-rc.8 and Open Packs v0.3.0; its walk-through now registers the foundation packs.
doc_status: active
updated: 2026-12-22T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/run-the-service
  - guides/check-packs
audience:
  - profile: governance-lead
    guidance_text: Read this to know which service release and which Open Packs release the install steps are qualified with.
---

# 2026-12-22 — The install guide is re-qualified on service rc.8

**[Run the service](/guides/run-the-service/) now installs `service-v0.1.0-rc.8` with Open Packs `v0.3.0`.** A recorded
walk-through on Linux x64 ran every qualified command of the guide against the published rc.8 assets, on Eclipse
Temurin 25.0.5+8. Every step gave the result the guide states.

- **Versions:** `GET /info` answers `serviceVersion` `0.1.0-rc.8`, `contractVersion` `0.2.0-rc.8` and
  `packsContractVersion` `0.1.0-rc.4`.
- **The Open Packs pairing.** `v0.3.0` is proven against `service-v0.1.0-rc.7`, which reads the packs contract rc.8
  reads (`0.1.0-rc.4`).
  - The rc.8 service serves the seven foundation packs placed, with no warning in its log.
  - It registers those seven, `python` and the guide's example project pack.
  - The rc.8 `pack-doctor` finds no violation in the nine.
- **The walk-through now registers the foundation packs**, as any pack is registered: the six members, then
  `built-in`, each `created`. A `register` shell function sends each archive and waits for its status. The org pack
  and the project pack use it too. Placing the packs is the documented alternative, and it was run as well. Until now
  the guide placed them and called registering them unqualified.
- **Changed in the guide:**
  - the foundation-pack journey, now registration;
  - the versions;
  - the pairing paragraph;
  - the example project pack's `range` on `foundation`, now `==3.14.0`, the `foundation` version of `v0.3.0`.
- **The jar journey** of rc.8 passed on linux-x64, linux-arm64, windows-x64 and macOS arm64 (workflow runs
  `51186501510` and `51188070396`). This was read from the runs, not run here.
- **Unchanged:** the platform table. Linux x64 is qualified. The user steps on the other platforms are not yet
  qualified.

The record is `.kittify/evidence/01MAG1SH46E0583ZMBPNZSTS7Y/install-walkthrough.md`.
