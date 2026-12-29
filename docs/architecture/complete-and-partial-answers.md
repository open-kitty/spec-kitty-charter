---
title: Complete and partial answers
description: Charter answers with what it can and is clear about what is partial. How an answer says so, when Charter refuses, and what happens when one pack cannot be read.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Architecture
kind: Explanation
related:
  - adr/0101-an-answer-says-how-complete-it-is
  - architecture/resolution-model
  - architecture/offering-and-activation
  - api/service-contract
  - development/http-status-codes
  - guides/compose-packs
audience:
  - profile: contract-consumer
    guidance_text: Read this before you use an answer of Charter, to know how it tells you that something is missing.
  - profile: charter-service-contributor
    guidance_text: Read this before you add a read, to decide between a partial answer and a refusal.
---

# Complete and partial answers

**Charter answers with what it can, and is clear about what is partial.** It reports truthfully. The client judges
whether the answer is enough for what it is about to do.

```mermaid
flowchart LR
    ask["<b>A client asks</b><br/>What applies? or<br/>Which packs are there?"]
    judge{"<b>Can Charter give<br/>a meaningful,<br/>truthful answer?</b>"}
    complete["<b>Complete</b><br/>200, completeness: complete<br/>May be empty: nothing applies"]
    partial["<b>Partial</b><br/>200, completeness: partial<br/>What is there, plus<br/>what is missing and why"]
    none["<b>No answer</b><br/>4xx or 5xx, with the reason<br/>Not found, unavailable,<br/>or not safe to answer"]
    decide["<b>The client decides</b><br/>Is this enough for<br/>what I am about to do?"]
    ask --> judge
    judge --> complete
    judge --> partial
    judge --> none
    complete --> decide
    partial --> decide
```

- **Complete.** Nothing is missing. An empty list is a complete answer: nothing applies.
- **Partial.** What the answer holds is true, and the answer names what is missing and why.
- **No answer.** Charter refuses when what is missing could change the meaning of the rest. The refusal gives the
  reason and holds no part of an answer.

## Which answers say it

An answer says how complete it is when Charter puts it together from several parts, because a missing part would not
show. A read of one thing answers it or refuses.

The member is `completeness`, and it is required. Check it on every answer that has it. The place that names what is
missing depends on the answer:

| Answer | Can be partial today | What is missing, and why |
|---|---|---|
| The offering, `GET /offering` | Yes | `refusedClosures`: each pack that is not served, the reason, the packs to fix and, in `missingPacks`, the packs that nobody configured |
| One item of a pack, `GET /packs/{packId}/artifacts/{kind}/{artifactId}` | Yes, when a graph shard of the pack cannot be read | `diagnostics`: `node_attribution_indeterminate`, with the shards. The item's `node` is not served |
| The lists, contexts, graph, reports and selections under an activation | No. Every answer is `complete` | Charter refuses instead |

The answers under an activation have the member so that a client checks it from the start. Partial guidance could then
be added later without a new break of the contract.

## When one pack cannot be read

A pack cannot be read when the content of one of its files is invalid.

| Question | Before | Now |
|---|---|---|
| Which packs are there? | Refused completely | **Partial**: the readable packs, plus the broken ones with the reason. Still refused if `pack.yaml` itself cannot be read |
| What applies in my project? **The project does not use that pack** | Answered | Answered, marked `complete` |
| What applies in my project? **The project uses that pack** | Refused | Still refused: a missing rule could change the rest. Partial guidance would be a later, separate decision |

- **A pack that builds on a broken pack is not served either.** What it offers cannot be known. Its entry in
  `refusedClosures` names the broken pack in `packs`.
- **A file that storage cannot hand over is a different case.** Charter then cannot compute the fingerprint that every
  read is verified against, so it refuses each of these reads, for every project.

## Why guidance is refused

Packs override and add to each other. When one pack of a project cannot be read, Charter cannot know whether that pack
overrides a rule, locks it or removes it. To serve the other rules as if they apply would state something that Charter
does not know. [ADR-0101](/adr/0101-an-answer-says-how-complete-it-is/) records the decision.
