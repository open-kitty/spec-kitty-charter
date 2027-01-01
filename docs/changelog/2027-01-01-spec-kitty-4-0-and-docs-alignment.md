---
okf_version: "0.2"
title: The project is on Spec Kitty 4.0.0 and the docs are current
description: The project moves to Spec Kitty 4.0.0 with Mission Types from Open Packs v0.8.1, and the docs are brought in line with Charter 0.3.0.
doc_status: active
updated: 2027-01-01T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/run-the-service
  - development/cloud-session-setup
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you contribute here; install Spec Kitty 4.0.0.
---

# 2027-01-01 — The project is on Spec Kitty 4.0.0 and the docs are current

**This repository now runs on Spec Kitty 4.0.0, and its docs describe Charter as released.** Users of the service
have nothing to do.

## What changed

- **The project is on Spec Kitty 4.0.0.** Its Mission Types are supplied from Open Packs v0.8.1.
- **The governance files that 4.0 no longer reads are removed.**
- **The README and docs describe Charter as Wayfinder does,** and explain Open Packs.
- **The guides are current for Charter 0.3.0 and Spec Kitty 4.0.0.** Core's Python surface is marked historical.

## What to do

Contributors: install Spec Kitty 4.0.0, as
[Set up a Claude Code cloud session](/development/cloud-session-setup/#step-3-prepare-each-session) shows.

In an existing clone, run `spec-kitty init` once: it removes the generated `spec-kitty-charter` skill in
`.agents/skills/` that 4.0 no longer renders, if you have not edited it.
