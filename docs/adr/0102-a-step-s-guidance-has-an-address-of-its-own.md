---
title: "ADR-0102: A step's guidance has an address of its own, which takes an agent profile"
description: "Accepted 2026-12-29. Both context addresses stay on one domain service. The step's address accepts an agent profile, and a step read links to it."
doc_status: active
updated: 2026-12-29T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-29'
type: ADR
kind: ADR
related:
  - adr/0018-action-context-read-and-seam-access-surface
  - adr/0019-packs-resource-model-and-hypermedia
  - adr/0088-a-charter-is-consulted-without-a-mission
  - adr/0100-how-an-item-stands-is-read-at-its-meta-address
  - development/hypermedia-hateoas
  - guides/consult-a-charter-without-a-mission
audience:
  - profile: contract-consumer
    guidance_text: Read this to know which address to ask for guidance, and when the two differ.
  - profile: charter-service-contributor
    guidance_text: Read this before you change either context read or the links that lead to one.
---

# ADR-0102: A step's guidance has an address of its own, which takes an agent profile

## Status

**Accepted**, 2026-12-29, for issue [#784](https://github.com/open-kitty/spec-kitty-charter/issues/784).

**Decided by the Operator** on 29 December 2026, recorded on that issue: decisions 1 to 5 below.

The Operator then accepted this record, with the [choices made in the build](#choices-made-in-the-build) and the change
for a single glossary term among them, together with the merge of pull request
[#921](https://github.com/open-kitty/spec-kitty-charter/pull/921). Both were given in a local session.

It extends [ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/). That record says the action context never
answers `appliesThrough: profile`; with a stated profile it now does.

## Context

Two addresses answer what guidance applies to a mission step:

- the step's own, `getEffectiveActionContext`, at `…/mission-types/{missionType}/actions/{action}/context`;
- the general one, `getEffectiveConsultationContext`, at `…/activations/{activationId}/context`, where the step, the agent
  profile and the circumstances are all optional.

Only the general one could combine a step with an agent profile. An agent that works a step as a profile had to know that,
or missed what its profile requires. A step read did not link its guidance either, so a client had to build that address.

An earlier proposal on the issue was to retire the step's address. The Operator decided against it: a Mission is part of
the context, and a step is an identifiable resource, so its guidance keeps an address of its own.

## Decision

1. **Both addresses stay, on the same domain service.** Nothing is retired. On the general address every parameter stays
   optional.
2. **The step's address accepts an optional `agentProfile`**, with the meaning, validation and refusals it has on the
   general one. A request without it is answered as before.
3. **Links lead from the activation to a mission type, to its steps and to the guidance for a step.** A client builds no
   address.
4. **A mission type that is not in force keeps its present answer on each address.** The step's address lists nothing. The
   general one still lists what the stated profile reaches and what is project-wide. Both name the mission type in
   `skipped.missionTypeNotInForce`, and the contract and the guide tell a client to read that member.
5. **One shared contract scenario holds the two answers equal** for a mission type in force, with and without an agent
   profile.

## Choices made in the build

- **Only one link was missing.** The activation already led to its mission types, and each entry of a mission type's
  `steps` already linked its step as `self`. The step read gains `effective-context`, the relation the activation, the
  prompt and the consultation already use for the same read. No relation is new.
- **The step's link is a template** over the read's optional query parameters, so that a client can state a profile
  without building an address. The template on the activation and the consultation names the same parameters.
- **The link is there whether or not the mission type is in force**, because the read answers in both cases.
- **A pack's step read has no such link.** A pack puts nothing in force.
- **The stated profile is answered in a new optional member, `agentProfile`**, in the shape the consultation uses.
  Without it, a client could not tell a profile that adds nothing from one that is not in force.
- **A glossary term is listed as its glossary context at both addresses.** The two shared one walk but copied its result
  in two places, and the step's address left such a term out. Decision 5 and "answered as before" in decision 2 cannot
  both hold there, so the copying is now shared too, and the step's address lists the glossary context even without a
  profile. Only a `vocabulary` relationship to a single term is affected, not one to the glossary context.
- **On a consultation that walked a step, `effective-context` repeats the request's profile, `env`, `include` and
  `depth`.** Without the profile it would lead to a different answer.

## Consequences

### Positive

- One question has one answer, whichever address a client starts from.
- An agent gets its step's guidance and its profile's in one request at the address the step links.

### Negative

- Two addresses stay to be explained. The guide says which to use when.
- The two answers differ for a mission type not in force. A client that judges by an empty list draws the wrong
  conclusion at one of them.

### Risks

- The addresses could drift apart. One walk answers both, and the shared scenario fails when they differ.

## Alternatives considered

- **Retire the step's address.** The Operator decided against it.
- **Answer the project-wide items at the step's address too when the mission type is not in force.** It would make the two
  equal in every case, but would present guidance for a step that cannot run. The Operator kept the present answers.
- **Link `consultation` with the step filled in from the step read.** It answers the same, but passes by the step's own
  address.

## Not decided here

- The members only the general answer has: `notListed`, `unadoptedRequirements` and `consulted`.
- `skipped` for a mission type in force. The step's address leaves other mission types' bound artifacts out of
  `missionTypeNotInForce`, and the general one keeps them. This was so before.

## References

- [#784](https://github.com/open-kitty/spec-kitty-charter/issues/784): the proposal, the measurements and the decision.
- [Hypermedia relations](/development/hypermedia-hateoas/): the table of relations.
