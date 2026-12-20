---
okf_version: "0.2"
title: Survivors that show code to remove
description: A surviving mutant may be resolved by simplifying, removing or moving the code it shows to be unnecessary, proposed for the Operator's acceptance.
doc_status: active
updated: 2026-12-20T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0062-nightly-mutation-floor
  - guides/service-build
audience:
  - profile: charter-service-contributor
    guidance_text: Read this when you triage a surviving mutant from a targeted run.
---

# 2026-12-20 — Survivors that show code to remove

A proposed amendment of [ADR-0062](/adr/0062-nightly-mutation-floor/), for the Operator's acceptance at merge, on the
K5::Custodian guidance of 2026-12-20: "Challenge necessity before improving enforcement."

- **A fourth outcome.** Reading a surviving mutant may show that the distinction it mutates is unnecessary, the code
  obsolete or the responsibility misplaced. Then the outcome is to simplify, remove or move that code, before
  strengthening a test, marking the mutant equivalent or accepting it.
- **Failing tests after a deletion.** A test that fails only because of that intentional deletion does not by itself
  show a violated requirement; it is updated or removed with the code, with the reason in the pull request.

The charter's "How work lands" bullet and the charter-pack tactic carry the same outcome. DIRECTIVE_041, the
targeted-run rule and the weekly run are unchanged.
