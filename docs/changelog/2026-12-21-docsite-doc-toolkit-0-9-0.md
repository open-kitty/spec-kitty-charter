---
okf_version: "0.2"
title: The docsite builds on doc-kitty 0.9.0, with edit links and a version note for agents
description: 'The docsite moves to @open-kitty/doc-toolkit 0.9.0, astro 7.4.13 and Node 22.23.4, links each page to its edit view and opens the LLM index (`llms.txt`) with a version stance.'
doc_status: active
updated: 2026-12-21T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0003-docs-follow-doc-kitty
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you build the docsite locally; it now needs Node 22.23.4 or later.
---

# 2026-12-21 — The docsite builds on doc-kitty 0.9.0, with edit links and a version note for agents

**The site is built with `@open-kitty/doc-toolkit` `0.9.0` instead of `0.8.2`.** The toolkit's `astro` peer floor
is now 7.4.13, the first `astro` whose Vite range leaves out the critical Vite dev-server advisory; the lockfile
held Vite 8.3.4 and now holds 8.4.5, published the same day. `astro` 7.4.13 needs Node 22.23.4, so the `engines`
field moves to it and `site/.nvmrc` and the docs-site workflow to the 22.23 line. Starlight 0.42, Playwright 1.62.1 and the PlantUML render service stay as they
were.

## What changed

- **Source links name the file's repository path.** Each authored page's source link was
  `blob/main/site/../docs/…`; it is now `blob/main/docs/…`.
- **Each authored page links to its edit view on GitHub.** The four generated glossary pages carry the link too
  ([doc-kitty #150](https://github.com/open-kitty/doc-kitty/issues/150)): their generator refuses the `editUrl` key
  that would turn it off. Change a term in `site/.contextive/definitions.yaml`, not on the page.
- **`llms.txt` opens with a version stance.** It says the site documents `main`, not a release, where the
  pre-releases are, and that the OpenAPI pages describe the unreleased `main` contract.
- **The MCP pointer names the published server.** `llms.txt` and `api/index.json` now name
  `@open-kitty/doc-kitty-mcp` on GitHub Packages beside the build-from-source steps.
- **Fewer build warnings.** The toolkit no longer looks up its generated pages in the docs collection, so the build
  prints one `Entry docs → … was not found` warning (for `404`) instead of 229, two for each of 114 pages.
- The diagram render cache key moves to `dk-diagram-0.9.0-`, so the first build after this change renders every
  diagram again.

## Not adopted

- The sub-processor catalog: this repository names no sub-processors.
- `starlight.head` now adds to the toolkit's head entries: the site sets no `starlight.head`.
- The skills installer (`dockitty-skills`, 0.8.4) and the group index for a hand-written sidebar (0.8.3): agents
  here follow the Spec Kitty doctrine, and the sidebar is generated.
- The catalog gate honouring `exclude`: the site excludes no folder and runs no catalog gate.

## What to do

Use Node 22.23.4 or later, then run `npm ci` in `site/` again.
