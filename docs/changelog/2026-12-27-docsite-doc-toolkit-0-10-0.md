---
okf_version: "0.2"
title: The docsite builds on doc-kitty 0.10.0 and takes reader comments
description: 'The docsite moves to @open-kitty/doc-toolkit 0.10.0: pages end in a comments block backed by the org hub''s Discussions, and the frame fills wide screens.'
doc_status: active
updated: 2026-12-27T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0003-docs-follow-doc-kitty
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you run the docsite gates by hand; commands that read ../docs now need --root ..
---

# 2026-12-27 — The docsite builds on doc-kitty 0.10.0 and takes reader comments

**The site is built with `@open-kitty/doc-toolkit` `0.10.0` instead of `0.9.1`.** Before, a reader had no place
on a page to respond. Now each published page ends in a comments block. Astro, Starlight, Playwright and the
PlantUML render service stay as they were.

## What changed

- **Reader comments.** The block shows a disclosure first and loads giscus only when the reader presses "Load
  comments". The threads live in the "Page comments" Discussions category of the org hub,
  `open-kitty/open-kitty.github.io`, under terms prefixed `spec-kitty-charter:` (the default `specific`
  mapping), shared with every Open Kitty site. Drafts and generated pages, such as the glossary, get none
  ([doc-kitty ADR-0094](https://github.com/open-kitty/doc-kitty/blob/v0.10.0/docs/adr/0094-page-comments-through-hosted-giscus.md)).
- **The frame fills the window.** Before, on a screen wider than 1920px the frame stopped at 120rem with a gutter
  on each side. Now it is full width, as Starlight's own layout is
  ([ADR-0095](https://github.com/open-kitty/doc-kitty/blob/v0.10.0/docs/adr/0095-full-width-frame-default.md)).
- **The gates pass `--root ..`.** 0.10.0 refuses a path argument outside the project root, so `validate` and
  `check:okf`, which run from `site/` on `../docs`, pass `--root ..` to each command.
- The diagram render cache key moves to `dk-diagram-0.10.0-`, so the first build after this change renders every
  diagram again.

## Not adopted

- Dropping the `@astrojs/markdown-satteri` pin (doc-kitty #531): the pin still works, and removing it is a
  separate dependency change.
- The token-free install from the Release tarballs (#544): CI already installs from GitHub Packages with the
  workflow token.

## What to do

Run `npm ci` in `site/` again. If you run a gate by hand from `site/` on `../docs`, add `--root ..`.
