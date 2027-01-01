---
okf_version: "0.2"
title: API
description: The Charter API — the service contract released as v0.3.0 over REST and MCP, its Javadoc and OpenAPI reference, and the record of core's retired Python surface.
doc_status: draft
updated: 2027-01-01T00:00:00Z
type: API
kind: Hub
related:
  - conformance/divergence-register
  - architecture/contract-and-dtos
  - architecture/logical-model
  - adr/0001-java-service-with-openapi-contract
  - adr/0002-contract-source-of-record
  - adr/0004-public-api-returns-generated-dtos
audience:
  - profile: contract-consumer
    guidance_text: Read this to find which public surface to call and how far to trust it.
---

# API

> **Built and released.** The Java service serves the contract released as `v0.3.0`, over REST and over MCP
> (read-only). The [service contract](/api/service-contract/) page lists each operation's status, including what is
> still only designed. Names and shapes may still change while the major version is 0
> ([Versioning and compatibility](/api/compatibility/)).

Charter has one public surface, the service contract. Core had a second one, an in-process Python API. It is retired:
the service replaced core's Python charter
([ADR-0008](/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts/),
[ADR-0010](/adr/0010-cutover-scope-and-seam-boundary/)). The contract derives from core ADR
[`2026-10-03-1`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/4.x/2026-10-03-1-charter-read-write-service-strangler.md),
[ADR-0001](/adr/0001-java-service-with-openapi-contract/) and [ADR-0002](/adr/0002-contract-source-of-record/).

| Surface | Kind | Consumers | Basis |
|---|---|---|---|
| [Service contract](/api/service-contract/) | OpenAPI 3.1 over loopback REST; four read-only tools over MCP ([ADR-0105](/adr/0105-guidance-is-served-over-mcp-by-the-running-service/)) | Spec Kitty core (through generated DTOs, per [ADR-0004](/adr/0004-public-api-returns-generated-dtos/)), agent harnesses | ADR-0001, ADR-0002, core ADR `2026-10-03-1` |

## Decision: the API returns generated DTOs

[ADR-0004](/adr/0004-public-api-returns-generated-dtos/) (Accepted, 2026-10-14) settles it:
the public API returns DTOs generated from the OpenAPI contract, generated per client
language for each integration client surface (Python for core and the CLI, Java for the service, others as needed).
Core's hand-written types behind `charter.offering.api` were transitional and went with that surface.

The service answers from one [logical model](/architecture/logical-model/). The conformance corpus in
[Contract and DTOs](/architecture/contract-and-dtos/) holds it to that.

- [Python package](/api/python-package/) — historical: the symbols, types and errors of core's retired
  in-process surface.
- [Service contract](/api/service-contract/) — the built and planned operations, the error model and the
  transports.
- [Divergence register](/conformance/divergence-register/) — where the service answers differently from
  core on purpose, with a stable id for each difference.
- [Versioning and compatibility](/api/compatibility/) — how the contract is versioned and what a
  consumer can rely on.
- [Java API reference (Javadoc)](/api/javadoc/) — the Javadoc of the service's hand-written
  Java modules, built by the main build and published with this site.
- [OpenAPI reference](/reference/api/main/) — the built contract as readable operation pages, with the
  raw [`openapi.yaml`](/reference/api/main/openapi.yaml) and its [checksum](/reference/api/main/openapi.yaml.sha256).
