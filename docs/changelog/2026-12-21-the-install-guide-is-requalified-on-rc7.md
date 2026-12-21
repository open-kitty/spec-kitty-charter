---
okf_version: "0.2"
title: The install guide is re-qualified on service rc.7
description: Run the service is re-qualified on Linux x64 with service-v0.1.0-rc.7, Open Packs v0.2.1 and Temurin 25.0.5, by a recorded walk-through.
doc_status: active
updated: 2026-12-21T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/run-the-service
  - guides/check-packs
audience:
  - profile: governance-lead
    guidance_text: Read this to know which service release and which Open Packs release the install steps are qualified with.
---

# 2026-12-21 — The install guide is re-qualified on service rc.7

**[Run the service](/guides/run-the-service/) now installs `service-v0.1.0-rc.7`.** The Operator ruled "Re-qualify on
rc.7". A recorded walk-through on Linux x64 ran every qualified command of the guide against the released rc.7 assets,
with Open Packs `v0.2.1`, on Eclipse Temurin 25.0.5+8. Every step gave the result it gave on rc.6. No command changed
except the version.

- **Versions:** `GET /info` answers `serviceVersion` `0.1.0-rc.7`, `contractVersion` `0.2.0-rc.7` and
  `packsContractVersion` `0.1.0-rc.4`.
- **The Open Packs pairing, stated plainly.** No Open Packs release is written for packs contract `0.1.0-rc.4`.
  `v0.2.1`, the latest, is proven against an unreleased charter commit that precedes packs contract `0.1.0-rc.3`. The
  rc.7 service serves its seven built-in packs and registers its `python` org pack with no refusal and no warning, and
  the rc.7 `pack-doctor` finds no violation in them (17 warnings, each a `README.md` or `.gitkeep` that is not pack
  content). None of its packs writes what packs contract `0.1.0-rc.4` refuses.
- **The jar journey** of the rc.7 release passed on linux-x64, linux-arm64, windows-x64 and macOS arm64.
- **Unchanged:** the platform table. Linux x64 is qualified, and the user steps on the other platforms are not yet
  qualified.

The record is `.kittify/evidence/01MAC8TF4X84EYJ34HH095NB60/install-walkthrough.md`.
