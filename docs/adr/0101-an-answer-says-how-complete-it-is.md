---
title: "ADR-0101: An answer says how complete it is"
description: "Accepted 2026-12-29. An answer put together from several parts says if it is complete or partial. The offering serves the readable packs. Guidance stays refused."
doc_status: active
updated: 2026-12-29T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-29'
type: ADR
kind: ADR
related:
  - adr/0020-offering-and-activations
  - adr/0045-tension-beside-the-relationships-and-nodes-keep-every-declared-field
  - adr/0048-pack-composition-and-the-named-packs-split
  - adr/0100-how-an-item-stands-is-read-at-its-meta-address
  - architecture/complete-and-partial-answers
  - development/http-status-codes
audience:
  - profile: contract-consumer
    guidance_text: Read this to know which answers can be partial and what to check.
  - profile: charter-service-contributor
    guidance_text: Read this before you add a read, or refuse one because a part cannot be read.
---

# ADR-0101: An answer says how complete it is

## Status

**Accepted**, 2026-12-29, for issues [#841](https://github.com/open-kitty/spec-kitty-charter/issues/841) and
[#777](https://github.com/open-kitty/spec-kitty-charter/issues/777).

Decider: the Operator, who approved the direction on 29 December 2026: "adding the completeness field to all these answers now, but keeping
that refusal. -> I agree. I also like your diagram, be sure to add that to the charter documentation, so it is clear
the system follows the 'answer with what it can, but be clear about partiality'". "That refusal" is decision 5.

The Operator then approved this record, with the exact set of answers, the names and the details, together with the
merge of pull request [#920](https://github.com/open-kitty/spec-kitty-charter/pull/920). Both were given in a local
session.

## Context

The Architect ruled on 21 December 2026 for all of Spec Kitty: a meaningful result, complete, partial or empty, is a
`200` that says how complete it is, with structured reasons for what is unresolved. A failure is a `4xx` or `5xx`.
Material whose applicability is not settled is never presented as applicable. Charter reports; the consumer judges.

Charter did not follow this in three places:

- One invalid file in one pack refused the whole offering, although the other packs were sound.
- The offering and the pack item read could leave something out. A client had to know that a non-empty
  `refusedClosures` or a `diagnostics` meant this.
- An unreadable `drg/fragment.yaml` withheld an item's `node`, although a fragment node declares no part of it.

## Decision

1. **An answer says how complete it is when Charter puts it together from several parts**, because a missing part would
   not show. `completeness` is required there and is `complete` or `partial`. These answers have it: the offering, the
   pack item read, and under an activation the lists, both contexts, the graph, the tensions, the skipped report, the
   closure's packs, the references, the vocabulary terms and taboos, the step prompt, the profile selections, the model
   recommendation, the agent profile and the mission type.
2. **A read of one thing has no such member.** It answers the thing or refuses: an item's `/meta`, one asset, skill,
   glossary or routing catalog, a step or a skeleton. The Contextive export is a third party's format without a place
   for it. A page of stored artifacts and the answer of a write state what is stored.
3. **The offering serves the packs it can read.** A pack whose content is invalid, and each pack that builds on it, is
   listed in `refusedClosures` as `pack_unreadable`, with the broken pack in `packs`. The answer is then `partial`, as
   it is for a composition fault. An unreadable `pack.yaml` still refuses the whole offering, because Charter then does
   not know what the pack is or which packs build on it.
4. **An unreadable fragment withholds nothing from the pack item read.** A fragment node has no `provenance` and no
   `tags`. The read is `partial` only when a graph shard cannot be read, and its `diagnostics` name the shard.
5. **Guidance under an activation stays refused** when its closure holds a pack that cannot be read. Every guidance
   answer that is served is `complete`. The contract tells a client to check the member, so partial guidance can be
   added later without a new break.
6. **A refusal names the pack that is missing.** `missingPacks` holds the `pack_id` of each pack that is needed and that
   no configured pack declares, on the problem answer and on a refused closure. Before, only the text of `detail` had it.

`refusedClosures` and `diagnostics` stay the only places that say what is missing. No second list repeats them.

## Consequences

### Positive

- One broken pack no longer hides the others, so a client can show which pack to fix.
- A client learns from one member whether something is missing, on every answer that could miss something.

### Negative

- The change is breaking: the response schemas are closed. A generated client must regenerate.
- A client that took a `200` of the offering to mean that every pack file is valid must now check `completeness`.
- Under an activation the member has one value today. A client checks something that does not vary yet.
- `Artifact` is one schema for many operations, so the other answers that use it carry the member too, always
  `complete`. Two operations that can have one address must declare one schema
  ([ADR-0100](/adr/0100-how-an-item-stands-is-read-at-its-meta-address/), decision 8). The lists share theirs likewise.

### Risks

- A file that storage cannot hand over still refuses every read, because the fingerprint covers every pack. An
  unreadable version history of a served pack still refuses the offering.

## Alternatives considered

- **Only the offering and the pack item read carry the member.** Partial guidance would then need a new break.
- **Leave the member out when the answer is complete.** A client could not tell a complete answer from a service that
  does not report it. The ruling asks for a mandatory outcome.
- **Serve partial guidance now.** A rule that the unreadable pack overrides or removes would be shown as applicable.
- **A general list of missing parts on every answer.** It would repeat `refusedClosures` and `diagnostics`.

## Not decided here

- Partial guidance under an activation.
- The Mission-only context route ([#784](https://github.com/open-kitty/spec-kitty-charter/issues/784)).

## References

- [Complete and partial answers](/architecture/complete-and-partial-answers/): the principle, with a diagram.
- [#841](https://github.com/open-kitty/spec-kitty-charter/issues/841) and
  [#777](https://github.com/open-kitty/spec-kitty-charter/issues/777).
