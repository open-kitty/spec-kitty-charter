---
okf_version: "0.2"
title: The install guide is re-qualified on service rc.10
description: Run the service is re-qualified on Linux x64 with service-v0.1.0-rc.10 and Open Packs v0.4.0 (schema 2.0, general-purpose); one pack-level sentence is corrected.
doc_status: active
updated: 2026-12-24T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/run-the-service
  - guides/check-packs
  - adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override
audience:
  - profile: governance-lead
    guidance_text: Read this to know which service release and which Open Packs release the install steps are qualified with.
---

# 2026-12-24 — The install guide is re-qualified on service rc.10

**[Run the service](/guides/run-the-service/) now installs `service-v0.1.0-rc.10` with Open Packs `v0.4.0`.** A
recorded walk-through on Linux x64 ran every qualified command of the guide against the published rc.10 assets and
the published `v0.4.0` archives, on Eclipse Temurin 25.0.5+8. Every step gave the result the guide states.

- **Versions:** `GET /info` answers `serviceVersion` `0.1.0-rc.10`, `contractVersion` `0.2.0-rc.10` and
  `packsContractVersion` `0.1.0-rc.5`.
- **The Open Packs pairing.** `v0.4.0` is the first Open Packs release written for Charter S2
  ([ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/)): every
  descriptor is `schema_version: "2.0"`. It is proven against this very release (its `charter.lock.yaml` pins
  `service-v0.1.0-rc.10`).
  - The rc.10 service registers the seven foundation packs, `python` and the guide's example project pack, and serves
    the packs placed.
  - The rc.10 `pack-doctor` finds no violation in the registered nine or in the placed eight (17 warnings over the
    placed packs, each a `README.md` or `.gitkeep` that is not pack content).
- **Changed in the guide:**
  - the versions, and the paragraph that held the page on rc.8 until both releases were out;
  - the aggregator's name: Open Packs renamed `built-in` to `general-purpose` in `v0.4.0`, so the guide registers
    `general-purpose` last and creates the activation over it;
  - the example project pack's `range` on `foundation`, now `==4.0.0`, the `foundation` version of `v0.4.0`.
- **A correction.** The guide said the offering lists the example `my-project` "as a `project` pack". Under S2 a
  `pack_level` is a display label that the offering echoes only when the pack declares one. The example declares none,
  so its `level` is `null`. The guide now says so, and says the registration index carries the label only where a
  pack declares it.
- **The jar journey** of rc.10 passed on linux-x64, linux-arm64 and windows-x64 (runs `51550125763`, `51551305350`).
- **Unchanged:** each platform's state. Linux x64 is qualified, now on rc.10; the user steps on the other platforms are
  not yet qualified.

The record is `.kittify/evidence/01MAM7KAGCEWRWKTBJ24M6THH0/install-walkthrough.md`.
