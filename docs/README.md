---
okf_version: "0.2"
title: spec-kitty-charter documentation
description: Documentation home for Charter, the service that answers which guidance applies to a project's work, and its OpenAPI contract.
doc_status: active
updated: 2027-01-01T00:00:00Z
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

Documentation for **Charter**: the Charter service and the contracts it is built against.

Charter is an independently useful library of ways of working and the service that resolves, deterministically, which of the governance a project has established applies to a piece of work. It supplies that guidance and the executable definitions to any person, tool or agent, over REST or MCP, and leaves applying it to them.

Charter holds the packs that authors such as [Open Packs](https://github.com/open-kitty/open-packs) publish, and records
what a project's authorized adopter establishes from them as an activation. Ask it what applies to your work: state
what you can, such as a profile, an activity, or a Mission Type and step if you have one. It answers the same way every
time, says how each item stands and why, or refuses and says why. It also supplies the executable definitions a governed
Spec Kitty project runs. Charter does not execute or coordinate work. For now, applying, verifying and enforcing what applies
stay with the consumer. Spec Kitty core is one client, through a client generated from Charter's published contract. Agents
can ask it directly over MCP, with no Mission at all.

New here? Read [what Charter is for](/context/product/), then [run the service](/guides/run-the-service/).

This tree follows the [doc-kitty](https://github.com/open-kitty/doc-kitty) convention:
every folder is a section whose `README.md` is its index, every page carries frontmatter,
and the sections are registered in [`_meta/sections.yaml`](https://github.com/open-kitty/spec-kitty-charter/blob/main/docs/_meta/sections.yaml).

> **Status: released.** The current release is Charter 0.3.0; every artefact ships together. [What each page's status line means](#status).

## Sections

- [Context](/context/) — why the charter was extracted and rewritten, the
  vocabulary it uses, and the systems around it. **Start with
  [the product](/context/product/).**
- [Guides](/guides/) — running the service, consulting it, composing and checking packs, generating a client, and
  contributing.
- [API](/api/) — the public API: the service contract, the Javadoc of the service, and
  the record of core's retired Python surface.
- [Glossary](/glossary/) — the Charter and governance terms. This repository owns
  them ([ADR-0029](/adr/0029-charter-glossary-is-owned-here/)).
- [Architecture](/architecture/) — the target design: containers, the hexagonal service,
  the contract and its generated DTOs, the strangler stages and the service lifecycle. The
  [logical model](/architecture/logical-model/) and the [descriptors](/architecture/descriptors/)
  describe the charter components themselves.
- [Decision Records](/adr/) — decisions taken in this repository, and the core ADRs
  they build on.
- [Plans](/plans/) — the roadmap and the open questions.
- [Conformance](/conformance/) — where the service answers differently from core on purpose,
  in one divergence register.
- [Development](/development/) — how to work in this repository: API conventions, issue tracker, cloud sessions.
- [Changelog](/changelog/) — dated record of notable changes.

## Quick reference

- Core CLI: [`open-kitty/spec-kitty`](https://github.com/open-kitty/spec-kitty)
- Event contracts: [`open-kitty/spec-kitty-events`](https://github.com/open-kitty/spec-kitty-events)
- Open Packs: [`open-kitty/open-packs`](https://github.com/open-kitty/open-packs)
- Docs toolkit: [`open-kitty/doc-kitty`](https://github.com/open-kitty/doc-kitty)

## Status

[Roadmap](/plans/roadmap/) phase 1, the service, is built. Everything else the pages describe is the agreed direction
and the target design. Each page opens with what it gives you, then carries one status line, using these labels:

- **Partly built.** Some of it exists in this repository; the line says which part.
- **Design only.** Described here, built nowhere.
- **Exists in core.** The behavior was that of core's Python charter when the page was written. The design here must
  reproduce it. Core has since retired its Python charter.
- **Direction.** Stated by the operator, not yet in an ADR.
- **Designed API.** A part of the public service contract designed here but not yet built.

The governing decisions are core ADR [`2026-10-12-2`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/4.x/2026-10-12-2-charter-extraction-to-its-own-repository.md) (the charter gets its own repository),
core ADR [`2026-10-03-1`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/4.x/2026-10-03-1-charter-read-write-service-strangler.md) (a staged Java service strangler) and this repository's
[ADR-0001](/adr/0001-java-service-with-openapi-contract/) (Java, contract-first). Core's Python charter is retired
([ADR-0008](/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts/)). The extraction was tracked in
[spec-kitty#6099](https://github.com/open-kitty/spec-kitty/issues/6099).

## Credits

The docsite's look comes from the `@open-kitty/design` package:

- Open Kitty shield, by the Open Kitty contributors, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).
- [DINish](https://github.com/playbeing/dinish) typeface, copyright 2021-2024 The DINish Project Authors,
  [SIL Open Font License 1.1](https://openfontlicense.org).
- [JetBrains Mono](https://github.com/JetBrains/JetBrainsMono) typeface, copyright 2020 The JetBrains Mono
  Project Authors, [SIL Open Font License 1.1](https://openfontlicense.org).
