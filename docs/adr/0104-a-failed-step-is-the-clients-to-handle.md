---
title: "ADR-0104: A failed step is the client's to handle; success and failure transitions are not modelled yet"
description: "Accepted 2026-12-29. A mission type declares no dedicated transition for a step's success or failure. The client retries a failed step and continues."
doc_status: active
updated: 2026-12-30T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-29'
type: ADR
kind: ADR
related:
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0054-guards-are-enforced-checks-implemented-by-executable-assets
audience:
  - profile: pack-author
    guidance_text: Read this before you try to author what happens when a step fails.
  - profile: core-maintainer
    guidance_text: Read this for who handles a failed step, and what the definition does not say about it.
  - profile: charter-service-contributor
    guidance_text: Read this before you add an outcome, or an exemption from a blocking output, to a step transition.
---

# ADR-0104: A failed step is the client's to handle; success and failure transitions are not modelled yet

## Status

**Accepted**, 2026-12-29, for issue [#923](https://github.com/open-kitty/spec-kitty-charter/issues/923).

**Decided by the Operator** on 29 December 2026, in the question dialog of a Core session:

> currently, a failed step can simply be handled by the client, retry and continue. Modeling an explicit 'onSuccess' or
> 'onFail' lifecycle transition isn't yet needed. Store the idea/decision as an ADR. No code change needed at this point.

This replaces an answer the Operator gave earlier that day in the same session: that Core would take a step's authored
transition on the event `failed` or `blocked`. That answer was not built.

## Context

A step may declare `transitions: [{to, event?, guard?}]`
([ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/) decisions 8 to 11). `event` is a free token
the client interprets. Nothing in the contract says that a token means the step succeeded or failed.

Core issue [spec-kitty#8711](https://github.com/open-kitty/spec-kitty/issues/8711) proposed that Core take the exit the
definition declares when a step is reported `failed` or `blocked`. That raised a second question. ADR-0050 decision 13 has a
blocking output guard every transition out of its step, so a step that failed to produce that output could not leave by an
exit authored for its failure.

## Decision

1. **A mission type declares no dedicated success or failure transition for a step.** No `onSuccess` or `onFail` is added,
   and no event name is reserved for either. A procedure step's `onSuccess` and `onFailure` are prose guidance in another
   kind, and are unaffected.
2. **A failed step is the client's to handle:** it retries the step and continues. This follows ADR-0050 decision 2, by
   which running the machine is the client's concern.
3. **This decision changes nothing in the contract, the service, Core or the packs.** ADR-0050 decision 13 stands as
   written, and every declared transition keeps its meaning, whatever its event.

## The idea, kept for later

If a definition ever needs to say where a failed step leads, two questions come together:

- **How the outcome is named:** a dedicated field, or an agreed event name on an ordinary transition.
- **Whether a blocking output holds that exit back.** The options recorded on #923 are to keep decision 13, to let a
  transition declare that its step's blocking outputs do not guard it, to exempt fixed event names, or to guard only
  `next`. None is chosen.

Decision 13 also holds back exits that are not failures: `publish-findings` in Open Packs' `research-inquiry` cannot return
to `investigate` before `findings.md` exists (#923).

Reopen this when a real mission type needs a failed step to lead somewhere other than to another attempt at the same step.

## Consequences

- Pack authors write no exit for a step that was reported failed or blocked. A step's guidance says what its performer does
  when the work does not pass. A transition on an event that completes the step, such as `reinvestigate` in
  `research-inquiry`, is not a failure exit and stays valid.
- **In Core, a client retries by redoing the work and reporting success for the same step**
  ([spec-kitty#8692](https://github.com/open-kitty/spec-kitty/pull/8692); the Operator decided this on the same day). That
  clears the block a reported `failed` or `blocked` left. The step's checks still apply: the mission leaves the step when
  they pass and it has no more work to hand out. The failure stays in the history.
- Open Packs' `plan` type tells the reviewer to report `blocked` when a plan does not pass. The review step then stays open,
  and a later success completes it. The definition does not send the mission back to its `plan` step.

## Alternatives considered

- **Take the authored transition on `failed` or `blocked`, and refuse by name when there is none.** Not needed yet, and it
  would first need the question on decision 13 settled.

## References

- ADR-0050 decisions 2, 8 to 11 and 13; ADR-0054 decision 2, for a transition's `guard`.
- Issue #923; Core issue [spec-kitty#8711](https://github.com/open-kitty/spec-kitty/issues/8711).
