---
title: "ADR-0105: Guidance is served over MCP by the running service"
description: "Accepted 2026-12-30. The service offers a read-only MCP endpoint with four tools, over the use cases and tokens that REST has."
doc_status: active
updated: 2026-12-30T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-30'
type: ADR
kind: ADR
related:
  - adr/0007-rest-hateoas-contract-of-record
  - adr/0006-onion-vertical-slices-archunit
  - adr/0087-scoped-bearer-tokens-and-the-four-authorities
  - adr/0088-a-charter-is-consulted-without-a-mission
  - adr/0100-how-an-item-stands-is-read-at-its-meta-address
  - adr/0101-an-answer-says-how-complete-it-is
audience:
  - profile: contract-consumer
    guidance_text: Read this to know what an agent can ask over MCP, and what only REST offers.
  - profile: charter-service-contributor
    guidance_text: Read this before you add an MCP tool or change the access guard.
---

<!-- cspell:ignore Streamable -->

# ADR-0105: Guidance is served over MCP by the running service

## Status

**Accepted**, 2026-12-30, for issue [#928](https://github.com/open-kitty/spec-kitty-charter/issues/928).

**Accepted by the Operator** on 30 December 2026, in a local session, after answering its three questions: an activation id
is required on every call (decision 4), the four tools are the first set (decision 3), and `list_items` also searches titles
(decision 8). The [choices made in the build](#choices-made-in-the-build) were added with the pull request that
builds it.

It replaces decision 5 of [ADR-0007](/adr/0007-rest-hateoas-contract-of-record/), "MCP is deferred". The rest of that record
stands: REST stays the contract of record.

It amends decisions 3 and 6 of [ADR-0087](/adr/0087-scoped-bearer-tokens-and-the-four-authorities/), for `/mcp` only.

## Context

ADR-0007 deferred an MCP adapter until there was a consumer, and kept a place for it: one more thin adapter over the same
use cases. Several local agent sessions now share one Charter service, and a session of a second provider is joining. Each
has to be taught the REST addresses in text, with shell helpers, and they stumble over the same points:

- Reading an item by name takes two requests since [ADR-0100](/adr/0100-how-an-item-stands-is-read-at-its-meta-address/).
- A list ends after one page, and an agent that does not follow the link concludes that an item is missing.
- What is in force but not listed has to be asked for separately.

An MCP client is told by the server which questions it can ask. That fits any provider that supports MCP.

## Decision

1. **The running service offers the endpoint**, at `/mcp` on its own port, over MCP's Streamable HTTP transport and without
   sessions. No program is started per agent session.
2. **It is read-only.** No tool registers a pack or changes an activation.
3. **Four tools:**

   | Tool | Answers | REST operation behind it |
   | --- | --- | --- |
   | `list_activations` | Which activations exist | `listActivations` |
   | `get_guidance` | What applies, for an optional mission step, agent profile and circumstances, and what else is in force | `getEffectiveConsultationContext` |
   | `read_item` | How one item stands, and its text | The item's `/meta` read, then the read it links |
   | `list_items` | The items of an activation or a pack, by kind or by words in the title | `listEffectiveArtifacts`, `listPackArtifacts` |

4. **Every tool that reads an activation requires its id.** There is no default. A missing id is an error that points to
   `list_activations`, so that an agent never works under another repository's governance without noticing.
5. **The tools call the use cases that REST calls**, and hold no rules of their own. If an agent needs something the use
   cases do not offer, it is added there and to REST as well.
   **Amended** by the Operator on 30 December 2026: for now, a tool may ask the REST read itself, inside the process, in
   place of the use case behind it ([below](#choices-made-in-the-build)).
6. **An answer keeps its meaning.** It carries what the REST answer behind it carries: `revision` and
   `governanceFingerprint` for an activation, `completeness` where
   [ADR-0101](/adr/0101-an-answer-says-how-complete-it-is/) requires it, and whether an item is in force or only offered.
   `list_activations` also names the activations that cannot be read. A list says when there is more. A refusal is a tool
   error with its `CharterRefusalCode`.
7. **The tokens and scopes of [ADR-0087](/adr/0087-scoped-bearer-tokens-and-the-four-authorities/) apply per tool.** Reading an
   activation takes `activation:read`; reading a pack takes `offering:read`. `read_item` takes `activation:read` for how
   the item stands. Its text takes the scope of the read it comes from, which is `offering:read` for a kind without an
   effective read of its own. Without that scope the tool still answers how the item stands, and says which scope the text
   needs. The browser and host checks stay in front
   (amended on 30 December 2026, [below](#amendment-2026-12-30-node-clients)).
8. **`list_items` can search titles.** The search is a new optional parameter of the two list reads behind it, so REST offers
   it too (decision 5). It narrows a list by title and does not search the text of items.

## Choices made in the build

- **A tool asks the REST read itself, inside the process.** The read runs as it does over HTTP, with the same parameters,
  refusals and limits, so the two surfaces cannot drift apart. Nothing goes over the network. Links are left out of an
  answer, because they lead to addresses an MCP client does not use.
- **The guard admits any valid token to exactly `/mcp`.** Each tool then judges the scope of the read behind it from the
  guard's own table. Every other address outside the contract keeps its rule.
- **Titles are served when a read asks for them**, with the new `include=title`. A title has to be looked up in its pack,
  so a read that does not ask pays nothing and answers as before. The tools always ask.
- **It ships in 0.3.0.** A new response property breaks a strict client
  ([ADR-0022](/adr/0022-contract-versions-start-at-0-x/)), so the titles cannot ship in a `0.2.x`. The Operator chose on
  30 December 2026 to move `main` to 0.3.0 instead of leaving the titles for later.
- **The title search finds words, not phrases.** `title` keeps the items whose title holds every word asked, in any order,
  upper and lower case alike.
- **`read_item` and `list_items` take an activation or a pack**, never both and never neither, so that an agent can also
  look beyond its activation. An answer from a pack says nothing about being in force.
- **Only Spring AI's transport is used**, `mcp-spring-webmvc`, with the MCP SDK it is built on. Its starter would add
  auto-configuration and model classes that the service has no use for.
  The newer Jackson that the SDK asks for is left out, so the service keeps the one Spring Boot manages.

## Amendment 2026-12-30: Node clients

**Decided by the Operator** on 30 December 2026, in the question dialog of a local session.

The guard refuses a request with `Origin`, `Sec-Fetch-Site` or `Sec-Fetch-Mode` as one from a browser. Node's own `fetch`
sends `Sec-Fetch-Mode: cors`, so an agent client built on it would be refused. At exactly `/mcp` that header alone no longer
counts. A browser that posts there from a web page sends `Origin`, which is still refused, as is `Sec-Fetch-Site`. The host
names and the token are checked as before, and every other address keeps the full check.

## What the build had to solve

- **The guard refuses the endpoint today.** An address outside the contract requires every scope, so a read-only token gets
  `403 scope_missing` at `/mcp`. All tools share one address, so the scope has to be judged by tool. The guard must admit a
  valid token to `/mcp` only, and each tool must check its own scope. Any other unknown address keeps its rule.
- **The browser check refuses some clients.** The guard refuses any request with a `Sec-Fetch-Mode` header, and Node's
  `fetch` sends one. An MCP client built on it gets `403` before its token is read. The build tries such a client first.
  Any relaxation is for `/mcp` only, keeps refusing `Origin`, `Sec-Fetch-Site` and foreign hosts, and needs the Operator's
  approval.
- **The library.** Spring AI 2.0.4 is built on Spring Boot 4.1.4, which the service uses, and offers a stateless server for
  Spring MVC. It serves the MCP revisions up to 25 November 2025, so a client that speaks only the revision of 28 July 2026
  cannot connect to it. Spring AI 2.1.1 supports that revision, but is built on Spring Boot 4.2.1. The build starts with
  2.0.4. Which clients can connect to it has to be tried, not assumed.
- **Titles change the contract.** The items of `listEffectiveArtifacts` and of `getEffectiveConsultationContext` carry no
  title today. They gain one, and `listEffectiveArtifacts` and `listPackArtifacts` get an optional title parameter. The
  contract comes first, and the build settles how words are matched. Paging and `completeness` keep their meaning.
- **The size of an answer.** Guidance with full text can be too long for an agent's context. A tool returns ids, kinds and
  titles, and the text only when asked.

## How it is checked

- One shared scenario holds `get_guidance` and the REST consultation equal for the same question.
- A read-only token can call the tools. A token without the scope is refused, and no token reaches a write.
- Two clients of different providers connect to a running service and read guidance.

## Consequences

### Positive

- An agent of any provider with MCP support can use Charter without a guide to its addresses.
- Reading an item and finding what is not listed take one call each.

### Negative

- A second surface to maintain and document, and a new dependency in the service.
- An MCP tool list is not part of the OpenAPI contract. A changed tool is a change for its users, and needs a line in the
  changelog.

### What it does not solve

- No tool lists the packs. An agent learns a pack's id from the items that other answers return.
- Each client still has to be given the address and a token once, and its sandbox must allow the connection.
- An agent still has to be told to consult Charter, which activation is its own, and that its repository's own rules come
  first. That belongs in the repository's `AGENTS.md`.

## Alternatives considered

- **A server per agent session, over standard input and output.** It would be one more program to install and update, and
  would either call this service or load a second copy of the packs.
- **A separate MCP service in front of REST.** Same objection, plus one more process to run.
- **Generating a tool for every REST operation.** Over 80 tools, many of them writes, would crowd an agent's context.
- **Only a better guide.** It costs nothing to build, but every new provider and session has to be taught again.

## Events

The Events services can take the same shape: an endpoint in a running service, read-only, with the project named in each
call. Two issues there cover it: [MCP on the read service](https://github.com/open-kitty/spec-kitty-events/issues/227) and
[one service for several projects](https://github.com/open-kitty/spec-kitty-events/issues/417). Today each Events service
serves one repository. On 30 December 2026 the Operator lifted the deferral of the second, which is designed first, so that
an agent needs one address for all its projects. Events decides both in its own records, and this record does not depend on
them.

## References

- Issue [#928](https://github.com/open-kitty/spec-kitty-charter/issues/928).
- [Spring AI, stateless MCP servers](https://docs.spring.io/spring-ai/reference/mcp/server/stateless.html).
- [MCP, Streamable HTTP transport, revision of 25 November 2025](https://modelcontextprotocol.io/specification/2025-11-25/basic/transports).
