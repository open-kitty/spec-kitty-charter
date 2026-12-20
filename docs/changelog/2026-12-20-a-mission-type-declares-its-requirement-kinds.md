---
okf_version: "0.2"
title: A mission type declares its requirement kinds
description: A mission type may declare its requirement kinds (prefix, term, coverage) in requirement_kinds, and the mission-type reads serve them as requirementKinds.
doc_status: active
updated: 2026-12-20T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0092-a-mission-type-declares-its-requirement-kinds
  - adr/0044-mission-types-consolidated-into-one-sanitized-shape
  - adr/0064-graph-documents-are-the-only-source-of-relationships
  - guides/compose-packs
  - conformance/divergence-register
audience:
  - profile: pack-author
    guidance_text: Read this for the new optional requirement_kinds field of a mission type and what it refuses.
  - profile: contract-consumer
    guidance_text: Read this before you read requirementKinds, and for the service release a generated client needs.
  - profile: core-maintainer
    guidance_text: Read this for what Core reads instead of its built-in kinds, and for the release order.
---

# 2026-12-20 — A mission type declares its requirement kinds

**A mission type now names the kinds of requirement ID its Missions use, so the kinds can move out of Core, which keys
them by the type's id until it adopts the field** ([ADR-0092](/adr/0092-a-mission-type-declares-its-requirement-kinds/),
[#826](https://github.com/open-kitty/spec-kitty-charter/issues/826)).

- **For a pack author.** A mission-type file may carry an optional top-level `requirement_kinds`: a list of kinds,
  each with a `prefix`, the glossary `term` that defines it and a `coverage` (`gated`, `reported` or `untracked`).
  Absent means the type has none, never a default set; an empty list is refused. A repeated prefix is refused. A
  kind's term is judged as a reference: a term another pack holds must be qualified. Existing files stay valid.
  [Compose packs](/guides/compose-packs/#declare-a-mission-types-requirement-kinds) says how to declare them.
- **For a consumer.** Both mission-type reads answer `requirementKinds`, a required member that may be empty. Read an
  empty list as "no requirement kinds", never as a cue to fall back to built-in kinds; derive what gates or is
  reported from each kind's `coverage`. A generated client refuses a mission type without `requirementKinds`, so it
  needs this release's service or later.
- **The records.** [ADR-0044](/adr/0044-mission-types-consolidated-into-one-sanitized-shape/) and
  [ADR-0064](/adr/0064-graph-documents-are-the-only-source-of-relationships/) carry amendment notes, and
  [DIV-506](/conformance/divergence-register/#div-506-the-requirement-kinds-of-a-mission-type) records where Core
  differs until it adopts.
- **The release order.** The service ships first: its closed schema refuses a pack that declares kinds until it
  reads the field. Open Packs declares its kinds next, and Core adopts them in its 4.0 release work, after
  Saving Grace ([open-packs#443](https://github.com/open-kitty/open-packs/issues/443)).
