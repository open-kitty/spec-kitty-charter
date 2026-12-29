---
title: "ADR-0100: How an item stands under an activation is read at its /meta address"
description: "Accepted 2026-12-29. The generic item read is retired. /meta tells how an item stands, for each kind an activation can select, and the item's content comes from its own read."
doc_status: active
updated: 2026-12-29T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-29'
type: ADR
kind: ADR
related:
  - adr/0020-offering-and-activations
  - adr/0071-procedures-are-a-served-read-kind
  - adr/0077-kind-taxonomy-and-step-authority
  - adr/0087-scoped-bearer-tokens-and-the-four-authorities
  - adr/0088-a-charter-is-consulted-without-a-mission
  - development/hypermedia-hateoas
audience:
  - profile: contract-consumer
    guidance_text: Read this to change a client that reads one item under an activation.
  - profile: charter-service-contributor
    guidance_text: Read this before you add a read of an item under an activation, or a second operation on an address.
---

# ADR-0100: How an item stands under an activation is read at its /meta address

## Status

**Accepted**, 2026-12-29, for issue [#796](https://github.com/open-kitty/spec-kitty-charter/issues/796). Decider: the
Operator, who first approved retiring the generic item read `getEffectiveArtifact` and adding `getEffectiveArtifactMeta`
without the item's body, and then approved the merge of pull request
[#917](https://github.com/open-kitty/spec-kitty-charter/pull/917) with this record. Both were given in a local session.
The rest of the record follows the assessment on that issue.

## Context

`getEffectiveArtifact` was declared at `/activations/{activationId}/artifacts/{kind}/{artifactId}`. Six kinds also have
an effective read of their own at a literal path, such as `/artifacts/mission_type/{id}`. For those kinds both
operations have one address, and the service answers it with the kind's own read.

A generated client chooses an operation, not an answer. One that called `getEffectiveArtifact` for a mission type decoded
an `Artifact` as an `EffectiveArtifactRead` and failed. The links led it there: an item of any kind carried
`effective-artifact`, and nothing told the client which operation answers that link.

The generic read also mixed two questions: how an item stands under the activation, and what it says. The second was
already answered by the pack-scoped read that each item links as `artifact`.

## Decision

1. **`getEffectiveArtifact` is retired.** Its address answers only for a kind with an effective read of its own.
2. **`getEffectiveArtifactMeta` answers how an item stands**, at
   `GET /activations/{activationId}/artifacts/{kind}/{artifactId}/meta`: the pack that holds the version in force, its
   state, the reason, the policy, its applicability and what overrides it. It takes `env`, and answers an `ETag`.
3. **It carries no content.** `body`, `considerations` and `explicitAllowances` leave `EffectiveArtifactRead`, and
   `include` and `depth` leave the operation. The content is read through the `artifact` link.
4. **Every item with a standing links `meta`.** This holds for lists, both context reads, graph nodes, governance
   entries, references, delegation candidates and profile selection. The links of a tension to its source and target lead
   to `/meta` too.
5. **`effective-artifact` appears only where the kind has an effective read of its own**: `agent_profile`,
   `mission_type`, `asset`, `skill`, `glossary` and `routing_catalog`. Those reads gain a `meta` link and are otherwise
   unchanged. A mission step keeps its link.
6. **An asset has no standing.** An asset is never selected, so it has no state (operator ruling
   `DM-01M78S3RNPZ5ZFV5AR6H1X6HV1`). Its `/meta` is `404 kind_not_found`, and the answer names the asset's own read. An
   asset links no `meta`.
7. **A link says that an item can be read.** An item of the effective list with a `meta` link has a standing to read, and
   an `artifact` link beside it for the content. An asset has `effective-artifact` in place of `meta`. An `anti_pattern`
   and a `step_enhancement` have neither, because no read serves these kinds. This was so before.
8. **Two operations that can have one address declare the same success schema.** A contract test holds this, so the
   defect cannot return for another kind.

## Consequences

### Positive

- A generated client can follow every link of an item and decode the answer, for every kind.
- One read tells how an item stands. A mission type had no such read, so Pack Composer could not show its state
  ([#35](https://github.com/open-kitty/pack-composer/issues/35)).

### Negative

- **One extra request per item.** A client that read a named item with `include=body` now reads `/meta` and then
  `artifact`. Local sessions read items that way. A client that needs the content only can skip `/meta`.
- The change is breaking. A generated client regenerates, and a client that builds the old address gets `404` for
  a kind without an effective read of its own.
- **Pack Composer uses what goes.** Its item page reads the old address for every kind. Its open pull request
  [#38](https://github.com/open-kitty/pack-composer/pull/38) shows a name as a link only when the item has
  `effective-artifact`. Unchanged, the page would fail for six kinds and those names would become plain text. It must
  follow `meta` for the standing and `artifact` for the content, and test for `meta`.
- **The content of one item can need another scope.** The retired read served it with `activation:read`. For the six
  kinds without an effective read of their own, `artifact` is a pack-scoped read and needs `offering:read`
  ([ADR-0087](/adr/0087-scoped-bearer-tokens-and-the-four-authorities/)). A token with `activation:read` alone still
  gets that content with `include=body` on the effective list and the context reads.

### Risks

- The two requests are not one snapshot. A pack can change between them. The `Charter-Source-Fingerprint` of both
  answers shows it.

## Alternatives considered

- **Keep the read and tell clients to avoid it for some kinds.** Every client then keeps a table of kinds, and the next
  kind with a read of its own breaks it.
- **Answer a union at the old address.** The generators decode a union poorly, and the two questions stay mixed.
- **Keep `include=body` on `/meta`.** It saves the extra request, but the content then has two homes. The Operator
  approved the read without the body.

## Not decided here

- The pack-scoped reads. There, a templated and a literal read of one address already declare the same schema.
- `include=body` on the effective list and the context reads. It stays.
- The Mission-only context route ([#784](https://github.com/open-kitty/spec-kitty-charter/issues/784)). It stays.

## References

- [#796](https://github.com/open-kitty/spec-kitty-charter/issues/796): the defect and the assessment.
- [Hypermedia relations](/development/hypermedia-hateoas/): the table of relations.
