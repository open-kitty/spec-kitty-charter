---
title: What Charter is for
description: What Charter is for, who asks it what applies to their work, what it leaves to them, and what this repository holds.
doc_status: active
updated: 2027-01-01T00:00:00Z
type: Context
kind: Explanation
related:
  - context/problem
  - context/system-context
  - adr/0001-java-service-with-openapi-contract
audience:
  - profile: charter-service-contributor
    guidance_text: Read this to learn what Charter is for and what this repository holds.
  - profile: core-maintainer
    guidance_text: Read this for what Charter answers for and what stays with core.
  - profile: governance-lead
    guidance_text: Read this to learn what Charter does for a team.
  - profile: individual-developer
    guidance_text: Read this to learn what Charter does for your own projects.
  - profile: non-engineer-developer
    guidance_text: Start here; this page explains Charter without engineering detail.
---

# Product

## What Charter is for

Anyone doing a piece of work needs to know which rules apply to it: the directives, tactics, styleguides, procedures,
agent profiles and glossary the project has established. **Charter** answers that question. It holds the Charter Packs a
project draws from, records what the project's authorized adopter establishes from them as an activation, and returns
the guidance that applies.

You need no Mission to ask. State what you can, such as a profile or an activity, over REST or MCP. If you have a
Mission, state its Mission Type and step too. Charter answers the same way every time, says how each item stands and
why, or refuses and says why.

Without one answer to "what governs this work?", authored guidance drops silently somewhere between the pack and the
person or agent doing the work. Charter exists so that there is one answer, and a failure to produce it is reported.

## Where it sits

Charter is one of Open Kitty's independently useful capabilities. It does not execute or coordinate work; for now,
applying, verifying and enforcing what applies stay with the consumer. Wayfinder's
[ecosystem portfolio](https://github.com/open-kitty/wayfinder/blob/main/docs/architecture/ecosystem-portfolio.md) says
how it relates to the other capabilities.

## What this repository holds

| Part | What you find there |
|---|---|
| `contracts/charter/` | The OpenAPI contract, the source of record for every charter DTO ([ADR-0002](/adr/0002-contract-source-of-record/)), with its scenarios |
| `service/` | The Java 25 service that answers it |
| `docs/` | This documentation |

One tag releases every artefact at one version. The Python charter that the service replaced is retired
([ADR-0008](/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts/)).

## Who uses it

- **People and AI agents** ask what applies to their work, with or without a Mission. Agents can ask directly over MCP
  ([ADR-0105](/adr/0105-guidance-is-served-over-mcp-by-the-running-service/)).
- **Spec Kitty core** is one client. It asks at each step of a Mission, through a client generated from the contract.
- **Pack authors** check and assemble Charter Packs against the same rules the service applies.

## What it is not

- **Not an event producer.** The Charter service does not write to the event ledger. Core writes
  the events of its own work; see
  [Events and the ledger](/architecture/events-and-ledger/).
- **Not the pack content.** The governance content itself (the foundation packs and the open packs of organizations) is
  authored in [Open Packs](https://github.com/open-kitty/open-packs) and by the organizations and projects that write
  their own packs. The Charter service loads and resolves packs; it does not own their text.
- **Not a managed service.** You run it yourself, on your machine or centrally for one team
  ([ADR-0034](/adr/0034-local-and-hosted-deployment-options/)).
