---
okf_version: "0.2"
title: A lifecycle edge names the authority it requires, and an activation names where its holders are found
description: "A transition declares the kind of authority taking it requires, and an activation may name its authority source; Charter holds no holder."
doc_status: active
updated: 2026-12-25T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0097-a-definition-declares-the-authority-a-decision-requires-and-an-activation-may-name-its-source
  - adr/0096-lifecycle-transitions-carry-actions-and-an-executor-may-provide-one
  - adr/0088-a-charter-is-consulted-without-a-mission
audience:
  - profile: pack-author
    guidance_text: Read this before you declare which authority cancelling, landing or another lifecycle move requires.
  - profile: contract-consumer
    guidance_text: Read this for the authority member of each lifecycle edge and the activation's authority source.
---

# A lifecycle edge names the authority it requires, and an activation names where its holders are found

**A definition could say who performs a step, but not which authority taking a lifecycle edge requires, nor where the
holders of an authority are found.** So Core could record who cancelled a work package, but could not check that the
actor was entitled to
([ADR-0097](/adr/0097-a-definition-declares-the-authority-a-decision-requires-and-an-activation-may-name-its-source/),
accepted by the Operator on 25 December 2026; [#864](https://github.com/open-kitty/spec-kitty-charter/issues/864)).

- **Before:** a lifecycle transition carried `from`, `to`, `event`, `guard` and `on_transition`, and the activation
  document carried `packs`, `selected`, `deactivated` and `environment`.
- **After:**
  - A lifecycle transition may declare `authority`, a role token naming the kind of authority taking it requires, for
    example `authority: operator` on a `cancel` edge. A `"*"` or list `from` carries it onto every edge it expands to,
    and the resolved mission-type read serves it as `MissionLifecycleTransition.authority`, covered by the read's
    `ETag`.
  - A step's `role` is the authority kind the step's decisions require. Its shape does not change.
  - An activation may name `authoritySource: {uri}`, an identifier of where the holders and their delegations are found.
    The activation read, `getActivation`, serves it, and the revision covers it. An activation that names none keeps its
    revision.
- **What Charter does not do:** it holds no holder, identity or delegation, and never fetches or checks the source. A
  guard still evaluates a condition, not an actor's entitlement.
- **What Core does with it:** it resolves the kind only against the source, and with no source named proceeds and
  records the decision as asserted (ADR-0097 decision 5). Cancelling an undertaking always requires `operator`.
- **For consumers:** two closed response schemas gain a member, so regenerate clients (`### Breaking`).
