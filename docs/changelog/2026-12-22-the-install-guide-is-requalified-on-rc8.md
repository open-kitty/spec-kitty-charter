---
okf_version: "0.2"
title: The install guide is re-qualified on service rc.8
description: Run the service is re-qualified on Linux x64 with service-v0.1.0-rc.8, Open Packs v0.3.0 and Temurin 25.0.5, the foundation packs' registration included.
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
  - The rc.8 `pack-doctor` finds no violation in the nine (17 warnings, each a `README.md` or `.gitkeep` that is not
    pack content).
- **Newly qualified: registering the foundation packs.** On a fresh configuration root, the six members and then
  `built-in` each registered, and an activation over `built-in` was created. The guide no longer calls this path
  unqualified.
- **Changed in the guide:**
  - the versions;
  - the pairing paragraph;
  - the example project pack's `range` on `foundation`, now `==3.14.0`, the `foundation` version of `v0.3.0`.
- **The jar journey** of rc.8 passed on linux-x64, linux-arm64, windows-x64 and macOS arm64 (workflow runs
  `51186501510` and `51188070396`). This was read from the runs, not run here.
- **Unchanged:** the platform table. Linux x64 is qualified. The user steps on the other platforms are not yet
  qualified.

The record is `.kittify/evidence/01MAG1SH46E0583ZMBPNZSTS7Y/install-walkthrough.md`.
