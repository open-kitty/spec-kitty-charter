---
okf_version: "0.2"
title: The docsite has a wider reading column with larger text
description: 'The docsite moves to @open-kitty/design 0.3.0: on a wide screen the reading column is 48rem instead of 36rem, and prose is 18px instead of 16px.'
doc_status: active
updated: 2026-12-31T00:00:00Z
type: Changelog
kind: Changelog
related:
  - changelog/2026-12-31-docsite-doc-toolkit-0-12-0
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you build the docsite locally; run npm ci in site/ again.
---

# 2026-12-31 — The docsite has a wider reading column with larger text

**The site is built with `@open-kitty/design` `0.3.0` instead of `0.2.0`.** The 36rem column that 0.2.0 set earlier
today used less than half of a wide screen and cramped tables.

## What changed

- **The reading column is 48rem wide** instead of 36rem. Tables, code and diagrams share it.
- **Prose is 18px on a screen of 40rem or wider** instead of 16px. Phones and print keep 16px.
- **A PlantUML diagram gets 20 seconds to render** instead of 10, so a build times out less often. This comes with
  `@open-kitty/doc-toolkit` `0.12.1` (was `0.12.0`). The diagram cache key moves along, so the first build renders every
  diagram again.

## What to do

Run `npm ci` in `site/` again.
