---
okf_version: "0.2"
title: spec-kitty-charter documentation
description: Documentation home for Charter, the service that answers which guidance applies to a project's work, and its OpenAPI contract.
doc_status: active
updated: 2026-12-30T00:00:00Z
kind: Hub
audience:
  - profile: charter-service-contributor
    guidance_text: Start here to find the section that answers your question, and the one status note that applies to every page.
  - profile: core-maintainer
    guidance_text: Use the section list to find the plans and decisions that need core action.
  - profile: governance-lead
    guidance_text: Read this for what the charter is and which section answers your question.
---

# spec-kitty-charter documentation

Documentation for **Charter**: the Java service and the OpenAPI contract it is built against. It holds Charter Packs,
and an activation selects what is in force from them for a project. Spec Kitty reads its governance from Charter, and
you can call it from your own tools over REST.

New here? Read [what Charter is for](/context/product/), then [run the service](/guides/run-the-service/).

This tree follows the [doc-kitty](https://github.com/open-kitty/doc-kitty) convention:
every folder is a section whose `README.md` is its index, every page carries frontmatter,
and the sections are registered in [`_meta/sections.yaml`](https://github.com/open-kitty/spec-kitty-charter/blob/main/docs/_meta/sections.yaml).

> **Status: released.** The contract and the service are built here and released together from `v0.2.0` on. [What each page's status line means](#status).

## Sections

- [Context](/context/) — why the charter was extracted and rewritten, the
  vocabulary it uses, and the systems around it. **Start with
  [the product](/context/product/).**
- [Glossary](/glossary/) — the charter, governance and product-line terms. This repository owns
  them ([ADR-0029](/adr/0029-charter-glossary-is-owned-here/)).
- [Architecture](/architecture/) — the target design: containers, the hexagonal service,
  the contract and its generated DTOs, the strangler stages and the service lifecycle. The
  [logical model](/architecture/logical-model/) and the [descriptors](/architecture/descriptors/)
  describe the charter components themselves.
- [Decision Records](/adr/) — decisions taken in this repository, and the core ADRs
  they build on.
- [Plans](/plans/) — the roadmap and the open questions.
- [API](/api/) — the public API: the service contract, the Javadoc of the service, and
  the Python package surface, which is designed only.
- [Conformance](/conformance/) — where the service answers differently from core on purpose,
  in one divergence register.
- [Development](/development/) — the conventions for changing the API: resource naming,
  hypermedia links and HTTP status codes.
- [Guides](/guides/) — running the service, consulting it, composing and checking packs, generating a client, and
  contributing.
- [Changelog](/changelog/) — dated record of notable changes.

## Quick reference

- Core CLI: [`open-kitty/spec-kitty`](https://github.com/open-kitty/spec-kitty)
- Event contracts: [`open-kitty/spec-kitty-events`](https://github.com/open-kitty/spec-kitty-events)
- Open Packs: [`open-kitty/open-packs`](https://github.com/open-kitty/open-packs)
- Docs toolkit: [`open-kitty/doc-kitty`](https://github.com/open-kitty/doc-kitty)
- Extraction epic: [spec-kitty#6099](https://github.com/open-kitty/spec-kitty/issues/6099).
  Its import-move precondition is done (spec-kitty#6188)

## Status

The charter contract and the Java service that answers it, released together from `v0.2.0` on, live here: [Roadmap](/plans/roadmap/) phase 1, the service, is built. Everything else the pages describe is the agreed direction and the target design. Each
page opens with what it gives you, then carries one status line, using these labels:

- **Partly built.** Some of it exists in this repository; the line says which part.
- **Design only.** Described here, built nowhere.
- **Exists in core.** The behavior was that of core's Python charter when the page was written. The design here must
  reproduce it. Core has since retired its Python charter.
- **Direction.** Stated by the operator, not yet in an ADR.
- **Designed API.** A part of the public service contract designed here but not yet built.

The governing decisions are core ADR [`2026-10-12-2`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/4.x/2026-10-12-2-charter-extraction-to-its-own-repository.md) (the charter gets its own repository),
core ADR [`2026-10-03-1`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/4.x/2026-10-03-1-charter-read-write-service-strangler.md) (a staged Java service strangler) and this repository's
[ADR-0001](/adr/0001-java-service-with-openapi-contract/) (Java, contract-first). Where the
Python charter lives while the strangler runs is decided in [open question 2](/plans/open-questions/).

## Credits

The docsite's look comes from the `@open-kitty/design` package:

- Open Kitty shield, by the Open Kitty contributors, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- [DINish](https://github.com/playbeing/dinish) typeface, copyright 2021-2024 The DINish Project Authors,
  [SIL Open Font License 1.1](https://openfontlicense.org).
- [JetBrains Mono](https://github.com/JetBrains/JetBrainsMono) typeface, copyright 2020 The JetBrains Mono
  Project Authors, [SIL Open Font License 1.1](https://openfontlicense.org).
