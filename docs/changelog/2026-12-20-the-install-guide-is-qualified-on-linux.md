---
okf_version: "0.2"
title: The install guide is corrected and qualified on Linux x64
description: Run the service installs from the published release with Open Packs content, is out of draft, and is qualified on Linux x64 by a recorded walk-through.
doc_status: active
updated: 2026-12-20T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/run-the-service
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0090-the-service-is-distributed-as-a-jar-native-image-retired
audience:
  - profile: governance-lead
    guidance_text: Read this to know which install steps are qualified, and on which platforms.
---

# 2026-12-20 — The install guide is corrected and qualified on Linux x64

**[Run the service](/guides/run-the-service/) is out of draft.** It installs the service from its published release
and gives it [Open Packs](https://github.com/open-kitty/open-packs) content, where it used to need the example packs
of a source checkout. A recorded walk-through on Linux x64, of `service-v0.1.0-rc.6` with Open Packs `v0.2.1`,
qualifies it, as the Operator and Architect asked on 2026-12-20.

- **The journey:** download the jar and `SHA256SUMS`, check them and the provenance attestation; start on an empty
  configuration root, whose offering is empty; place the Open Packs `built-in` pack and its six members; create an
  activation, apply the `minimal` preset and read the effective guidance; switch registration on and register the
  `python` org pack.
- **Placement, not registration, for the foundation packs.** A built-in pack cannot be registered
  ([ADR-0065](/adr/0065-pack-registration-replaces-the-whole-pack/) D3, `409 registration_conflict`), so the guide
  places them. Registration stays off by default. Whether a released foundational offering may be registered is open
  ([#773](https://github.com/open-kitty/spec-kitty-charter/issues/773)).
- **Platforms.** Linux x64 is qualified by the walk-through. On Linux arm64 and Windows x64 the release's jar journey
  qualifies the jar's launch, over a smoke pack, not the guide's steps; macOS arm64 runs that journey without gating.
  Their user steps are marked not yet qualified, and the guide gives no commands for them.
- **Corrected:** the API root does not link the pack resources; the README's release state (rc.6 is the latest
  service and contract pre-release), its build requirements (no Open Packs checkout for `verifyAll`) and the
  repository name `open-kitty/open-packs`; the configuration-root comments of `application.yaml`; and the `ConfigRoot` Javadoc, which still
  described packs as provisioned only by copying and no activation API as served.
- **Unchanged:** the service, its contract and CI. No job or recurring gate was added.

The record is `.kittify/evidence/01MA9CZG7MYJA9C2TCZAXVC5CR/install-walkthrough.md`.
