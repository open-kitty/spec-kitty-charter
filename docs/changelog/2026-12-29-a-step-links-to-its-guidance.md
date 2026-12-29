---
okf_version: "0.2"
title: A step links to its guidance, and the guidance takes an agent profile
description: Both addresses for guidance stay and give one answer. The step's own address accepts an agent profile, and a step read links to it.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0102-a-step-s-guidance-has-an-address-of-its-own
  - adr/0088-a-charter-is-consulted-without-a-mission
  - guides/consult-a-charter-without-a-mission
  - development/hypermedia-hateoas
audience:
  - profile: contract-consumer
    guidance_text: Read this to choose between the two addresses for guidance and to reach a step's guidance by links.
  - profile: charter-service-contributor
    guidance_text: Read this before you change either context read.
---

# 2026-12-29 — A step links to its guidance, and the guidance takes an agent profile

**An agent that works a mission step can ask one address for the step's guidance and its profile's together, and can get
there by following links** (#784, [ADR-0102](/adr/0102-a-step-s-guidance-has-an-address-of-its-own/)).

- **Why.** Only the general address could combine a step with a profile. A client that read a step also had to build the
  address of its guidance itself.
- **What is new.** The step's address, `getEffectiveActionContext`, accepts `agentProfile`. A step read under an
  activation links its guidance as `effective-context`.
- **What stays.** Both addresses, and the answers to a request that states no profile, with one exception: where an
  artifact names a single glossary term, the step's address now lists the glossary that holds it. The general address
  already did.
- **When the mission type is not in force.** The step's address lists nothing. The general address still lists what your
  profile reaches and what holds for all work. Both name the mission type in `skipped.missionTypeNotInForce`.
- **For a client.** Nothing must change. Regenerate it to use the parameter.
  [Which address to use](/guides/consult-a-charter-without-a-mission/#which-address-to-use) says when to use which.
