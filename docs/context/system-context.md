---
title: System context
description: Who and what talks to the Charter service (people, agents, Spec Kitty core and the Charter Packs) and which contract each edge uses.
doc_status: active
updated: 2027-01-01T00:00:00Z
type: Context
kind: Explanation
related:
  - architecture/overview
  - architecture/events-and-ledger
  - architecture/contract-and-dtos
audience:
  - profile: charter-service-contributor
    guidance_text: Read this for the systems around the service and the contract each edge uses.
  - profile: core-maintainer
    guidance_text: Read this for which contract each core interaction uses.
---

# System context

Charter sits between pack content and whoever does the work. People establish governance, agents ask directly, and
Spec Kitty core is one client.

```mermaid
flowchart LR
  packs["Charter Packs<br/>foundation · an organization's · a project's<br/><i>open-kitty/open-packs and others</i>"]
  people["people<br/><i>establish governance and ask</i>"]
  agents["AI agents"]
  core["<b>spec-kitty core</b><br/>one client"]
  charter["<b>Charter service</b><br/>Java · this repository"]
  contract(["Charter OpenAPI contract<br/>contracts/charter/"])

  packs -->|registered or placed| charter
  charter -->|implements| contract
  contract -->|client generated into| core
  people -->|REST| charter
  agents -->|REST or MCP| charter
  core -->|REST| charter
```

## The edges

| From | To | Contract | Notes |
|---|---|---|---|
| Charter service | Charter Packs | The pack schemas, the JSON Schemas in [`contracts/packs/schemas/`](https://github.com/open-kitty/spec-kitty-charter/tree/main/contracts/packs/schemas) (`pack.yaml`, presets, CRG shards and fragments, artifact YAML, the `README.md` pack document) | A service gets packs from its configuration root, or by registration while it runs. |
| People | Charter service | **The Charter OpenAPI contract** | The project's authorized adopter establishes governance as an activation. Anyone with the token can ask what applies. |
| AI agents | Charter service | The same contract, over REST or MCP | MCP is read-only, at `/mcp` ([ADR-0105](/adr/0105-guidance-is-served-over-mcp-by-the-running-service/)). |
| Spec Kitty core | Charter service | The same contract | Core calls the service through the client it generates from the released contract, on loopback (local option) or at a configured endpoint (hosted option, [ADR-0034](/adr/0034-local-and-hosted-deployment-options/)). |

## Two contract homes, on purpose

There are two families of contracts and they must not mix:

- **The Charter contract** (this repository, `contracts/charter/`, [ADR-0002](/adr/0002-contract-source-of-record/))
  describes the request and response shapes of governance reads and, later, writes. Charter
  DTOs come only from there.
- **spec-kitty-events** describes what is appended to the ledger: the event envelope, with
  its `schema_version`, and the typed payloads. The core's one canonical event writer
  appends only these (operator, 2026-10-14).

Charter DTOs never go into spec-kitty-events, and event shapes never go into the charter
contract. If a governance change ever needs to be published as an event (for example an
activation), that event is defined in spec-kitty-events and emitted by the core's one
canonical event writer, not by the Charter service. See [Events and the ledger](/architecture/events-and-ledger/).

## Neighbors in detail

- **Spec Kitty core.** Executes and coordinates work, and owns its event ledger. It is one client of Charter.
- **Open Packs** (`open-kitty/open-packs`). Authors the shared packs and publishes them as checked archives. Its packs
  are ordinary packs; any `pack_level` they declare is a display label
  ([ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/)).
- **spec-kitty-events.** The event contract package. Producers and consumers depend on it, not on each other.
- **doc-kitty.** The docs toolkit whose convention this `docs/` tree follows.
