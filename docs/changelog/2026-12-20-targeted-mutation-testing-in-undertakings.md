---
okf_version: "0.2"
title: Targeted mutation testing in undertakings
description: A mission or Op may run PIT narrowed to its classes and review the surviving mutants; the weekly run is unchanged.
doc_status: active
updated: 2026-12-20T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0062-nightly-mutation-floor
  - guides/service-build
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you want PIT evidence in a mission or Op, or read a surviving mutant.
---

# 2026-12-20 — Targeted mutation testing in undertakings

On the Operator and Architect's disposition of 2026-12-20 (section 6), a mission or Op may run mutation testing
narrowed to the classes it changes, or that a review needs evidence about, and triage each surviving mutant
([ADR-0062](/adr/0062-nightly-mutation-floor/), amendment of 2026-12-20).

- **How.** `-I service/packs/pit-targets.init.gradle` on any module, with `-Dpit.classes` naming the classes, never a
  wildcard or a mutation group; the pull request states the exact command and where the triage is recorded. Each
  survivor is triaged in ADR-0062 decision 7's order: an existing assertion strengthened or a behavior not yet pinned
  tested, equivalent with a reason, or accepted with an owner. A test whose only purpose is the mutant is never
  allowed (DIRECTIVE_041). A survivor of a module-scoped run may be killed by another module's tests: read it, do not
  count it.
- **No numbers asked.** No brief, acceptance criterion or Definition of Done asks for a score, margin or floor. This
  replaces the rule of 2026-11-20 that no PIT ran in mission work, in the charter and in the charter-pack tactic and
  style guides agents load.

The weekly run, its scope, its floors and its schedule are unchanged until Operation Canary has looked at what the
runs find (the Operator, 2026-12-20).
