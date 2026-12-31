---
okf_version: "0.2"
title: The docsite builds on doc-kitty 0.12.0 with Open Kitty Design 0.2.0
description: 'The docsite moves to @open-kitty/doc-toolkit 0.12.0 and @open-kitty/design 0.2.0: wide tables scroll by keyboard, lines are shorter, and search files are complete.'
doc_status: active
updated: 2026-12-31T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0003-docs-follow-doc-kitty
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you build the docsite locally; run npm ci in site/ again.
---

# 2026-12-31 — The docsite builds on doc-kitty 0.12.0 with Open Kitty Design 0.2.0

**The site is built with `@open-kitty/doc-toolkit` `0.12.0` instead of `0.10.0`, and `@open-kitty/design` `0.2.0`
instead of `0.1.1`.** The two move together, because Design 0.2.0 styles what doc-kitty added in 0.11.

## What changed

- **Tables work on small screens and with a keyboard.** Each table sits in its own scroll region, which a keyboard
  can focus and a screen reader announces.
- **Lines of prose are shorter.** Design 0.2.0 sets a reading column of 36rem, about 85 characters a line.
- **The footer has headings.** The links to the machine-readable versions of the site and of the page are two
  labelled groups.
- **Search files are complete.** Pagefind moves from 1.5.2 to 1.6.0. The older version could, in rare builds, leave
  a search file empty or cut off although the build succeeded.
- The diagram render cache key moves to `dk-diagram-0.12.0-`, so the first build after this change renders every
  diagram again.

## What to do

Run `npm ci` in `site/` again. Pagefind 1.6.0 crashes on an x64 Linux machine whose processor lacks BMI2, so build the
site on another machine if yours is that old.
