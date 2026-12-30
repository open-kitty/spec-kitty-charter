---
title: What the charter service is for
description: What the charter service is for, where it sits in the Brain, Build and Team Kitty product lines, and what this repository holds.
doc_status: active
updated: 2026-12-30T00:00:00Z
type: Context
kind: Explanation
related:
  - context/problem
  - context/system-context
  - adr/0001-java-service-with-openapi-contract
audience:
  - profile: charter-service-contributor
    guidance_text: Read this to learn what the charter is for and what this repository holds.
  - profile: core-maintainer
    guidance_text: Read this for where the charter sits among the product lines.
  - profile: governance-lead
    guidance_text: Read this to learn what the charter does for a team and where it sits.
  - profile: individual-developer
    guidance_text: Read this to learn what the charter does for your own projects.
  - profile: non-engineer-developer
    guidance_text: Start here; this page explains the charter without engineering detail.
---

# Product

## What the charter is for

Spec Kitty runs Missions from specification through review. At every step the agent doing
the work needs to know which rules apply: the directives, tactics, styleguides, procedures,
agent profiles and glossary that govern this project. The **charter** answers that
question. It takes the Charter Packs a project draws from (the foundation packs, its
organization's packs and its own pack, composed by what each builds on), applies what the project has activated, and
returns the guidance for one action.

Without a single answer to "what governs this step?", authored governance drops silently
somewhere between the pack and the agent. Spec Kitty's charter-resolution program
(`docs/plans/charter-resolution/` in the core repository) documents exactly that class of
defect. The charter exists so that there is one answer, derived from one source, and a failure to
produce it is reported.

## Where it sits

Spec Kitty Inc. names three product lines (core `docs/context/product-lines.md`):

| Line | Side | What it is |
|---|---|---|
| **Build Kitty** | open-core producer | The free CLI, its event ledger, and the Mission Status Read API |
| **Brain Kitty** | open-core producer | Governance: **the charter** (this repository), the open Charter Packs, doc-kitty |
| **Team Kitty** | consumer ("Multiplayer Mode") | UI surfaces (mission-ui, the pack composer) that read the Mission Status Read API across its public contract. The hosted product behind the name is not actively supported; nothing in this repository builds toward it |

The charter is a **producer**. Consumers reach it only across its published contract,
never through its internals.

## What this repository holds

| Part | What you find there |
|---|---|
| `contracts/charter/` | The OpenAPI contract, the source of record for every charter DTO ([ADR-0002](/adr/0002-contract-source-of-record/)), with its scenarios |
| `service/` | The Java 25 service that answers it |
| `docs/` | This documentation |

The service and its contract are released together. Spec Kitty core reads governance from the service, through a client
generated from the contract, once a project names an activation. The Python charter it replaced has been retired
([ADR-0008](/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts/)).

## Who uses it

- **The Spec Kitty runtime** (the CLI commands and the `next` state machine) asks the
  charter for action-scoped context, through DTOs generated from the contract.
- **Agent harnesses** may read guidance directly through the MCP adapter, without starting
  a CLI process per question ([ADR-0105](/adr/0105-guidance-is-served-over-mcp-by-the-running-service/)).
- **Pack authors** validate and assemble Charter Packs against the same rules the
  service applies.

## What it is not

- **Not an event producer.** The charter service does not write to the event ledger. Events come
  from the core CLI's one canonical event writer, which the runtime calls; see
  [Events and the ledger](/architecture/events-and-ledger/).
- **Not the pack content.** The governance content itself (the foundation packs and the open packs of organizations) is
  authored in [Open Packs](https://github.com/open-kitty/open-packs) and by the organizations and projects that write
  their own packs. The charter service loads and resolves packs; it does not own their text.
- **Not a managed service.** You run it yourself, on your machine or centrally for one team
  ([ADR-0034](/adr/0034-local-and-hosted-deployment-options/)).
