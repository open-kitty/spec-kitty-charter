---
okf_version: "0.2"
title: Lifecycle transitions carry actions, and Charter has event registries
description: "A lifecycle transition declares what taking it entails: land, a pack asset run or an event, served on every edge of the mission-type read."
doc_status: active
updated: 2026-12-25T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0096-lifecycle-transitions-carry-actions-and-an-executor-may-provide-one
  - adr/0051-event-registry-a-thin-provider-neutral-consistency-check
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
audience:
  - profile: pack-author
    guidance_text: Read this before you declare that a lifecycle transition lands, runs a script or emits an event.
  - profile: contract-consumer
    guidance_text: Read this for the actions member of each lifecycle edge and the new event registry read.
---

# Lifecycle transitions carry actions, and Charter has event registries

**A lifecycle could say which transitions exist and what guards them, but not what taking one entails.** So a
software-development work package stayed `approved` after it landed: nothing in the definition said that landing is
what `approved -> done` does ([ADR-0096](/adr/0096-lifecycle-transitions-carry-actions-and-an-executor-may-provide-one/),
accepted by the Operator on 24 December 2026).

- **Before:** a transition carried `from`, `to`, `event` and `guard` only, and `MissionLifecycleTransition` served the
  same.
- **After:** a transition may carry `on_transition`, an ordered list of actions:
  - `executor_action: land`, an action the executor performs with its own code. The ids are a closed list in the
    packs contract; any other id is refused with `executor_action_undeclared`.
    `land` is an authored invocation, not a meaning of `approved` or `done`; a failed landing is not recorded as taken.
  - `run: {asset}`, a pack code asset with an `executable` block, in the pack or in a pack of its `depends_on`
    closure. A guard's `implemented_by` may now name another pack's asset the same way
    ([ADR-0054](/adr/0054-guards-are-enforced-checks-implemented-by-executable-assets/) decision 11).
  - `emit`, an event type of an event registry (below), written as `{namespace, type}` (canonical) or joined, and kept
    as written.
    The read serves the entry it resolved to; one that resolves to none is refused with `event_unresolved`.
- **The read:** every edge of the resolved mission-type read serves `actions`, empty when there are none, and its
  `ETag` covers them. Charter performs none of them: the executor does.
- **Event registries** ([ADR-0051](/adr/0051-event-registry-a-thin-provider-neutral-consistency-check/)): a pack may
  hold `event_registries/<id>.event-registry.yaml`, read at `/packs/{packId}/artifacts/event_registry/{id}`. Two
  registries of a compose that claim overlapping namespaces are refused with `event_namespace_overlap`. A write that
  proposes the packs answers these `422`.
- **For consumers:** `MissionLifecycleTransition` gains a required member, so a generated client must regenerate
  (`### Breaking`).
