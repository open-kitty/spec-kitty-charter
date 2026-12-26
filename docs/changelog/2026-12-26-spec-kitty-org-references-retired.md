---
okf_version: "0.2"
title: Live references to the spec-kitty GitHub organization now name open-kitty
description: "Live docs, tests, example packs and the known-failure issue form now point at open-kitty repositories; the LICENSE restores the Spec Kitty notice and names Open Kitty Community."
doc_status: active
updated: 2026-12-26T00:00:00Z
type: Changelog
kind: Changelog
audience:
  - profile: charter-service-contributor
    guidance_text: Read this before you file a known failure or cite a core or open-packs repository.
---

# Live references to the spec-kitty GitHub organization now name open-kitty

**The repositories this one cites moved from the `spec-kitty` GitHub organization to `open-kitty`.** Live
references now name their new homes; dated records (ADRs, changelog entries, plans, Mission and Op records) are
left as they were written.

- **Known failures:** a `whole-pack/known-failures.yaml` entry names its issue as `open-kitty/open-packs#<number>`.
  The former `spec-kitty/spec-kitty-open-packs#<number>` form is refused; no entry used it.
- **Docs and examples:** the ADR index, the issue-tracker rules, the service build guide and the example packs and
  contract examples name `open-kitty/spec-kitty` and `open-kitty/open-packs`. The examples use the neutral
  sample handle `@example-maintainer` in place of a team of the former organization; only `.github/CODEOWNERS`
  names a maintainer (Operator ruling, 26 December 2026).
- **LICENSE:** the original `Copyright (c) 2026 Spec Kitty, Inc.` line is restored for historical attribution, with
  `Copyright (c) 2026 Open Kitty Community`, the current holder, below it.
- **Docs and agent notes:** live docs no longer name private repositories of the former organization, and
  the agent notes drop the obsolete Docker policy for the hosted SaaS, which is no longer maintained.
