---
title: "ADR-0099: A lifecycle state may exclude its contribution from incorporation"
description: "Accepted 2026-12-29. A lifecycle state may declare incorporation: excluded, so an executor knows a contribution is not to be incorporated without reading names."
doc_status: active
updated: 2026-12-29T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-29'
type: ADR
kind: ADR
related:
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0089-the-mission-type-references-its-work-package-lifecycle
  - adr/0096-lifecycle-transitions-carry-actions-and-an-executor-may-provide-one
audience:
  - profile: pack-author
    guidance_text: Read this to say in a lifecycle that the work of a package that ends, or waits, in a state is not to be incorporated.
  - profile: core-maintainer
    guidance_text: Read this for the declaration consolidation reads, and what it must not infer when the declaration is absent.
  - profile: charter-service-contributor
    guidance_text: Read this before you add a value to incorporation or a rule about it.
---

# ADR-0099: A lifecycle state may exclude its contribution from incorporation

## Status

**Accepted**, 2026-12-29. Decider: the Architect, first-hand in a Core session, including the executor's duty to refuse in
decision 3. The schema, the read and the tests are on the pull request that carries this record.

The Architect's direction of 29 December 2026, given first-hand in the question dialog of a Core session: make
"contribution disposition explicitly expressible in the authored lifecycle rather than inferring it from the relationship
between terminal states and landing destinations", by "the smallest coherent contract extension", after considering "the
existing transition-action contract before introducing another concept".

## Context

Core lands a whole branch, and several work packages can share one. When a work package will not be landed, its commits must be
kept out of the target. The lifecycle cannot say so today:

- `terminal` says that the work ended, not what becomes of its contribution.
- `outcome` is the author's own word, with no universal vocabulary (ADR-0089 decision 12), so an executor cannot act on it.
- `executor_action: land` says that an edge lands. An edge without it says nothing: `in_review -> approved` does not land
  either.

So Core compares the state's name with `canceled`. Inferring the answer instead, as "terminal, and not entered by a
landing edge", assumes one topology: it fails with several landing destinations, with a state reached by different edges,
and where incorporation and the recorded progression are apart.

## Decision

1. **A lifecycle state may declare `incorporation: excluded`:** the contribution of a work package that stands in the state is
   not to be incorporated. `excluded` is the only value.
2. **Four facts stay apart.** The field answers the second only.

   | Fact | Where it is |
   |---|---|
   | The work ended | `terminal` on the state |
   | Its contribution is excluded from incorporation | `incorporation: excluded` on the state |
   | Incorporation occurred | The executor's record of a performed `land` action |
   | An operator discontinued the work | The executor's record of that act: who, and by which edge or other means |

   None is read from another. Any state may declare the field, not only a terminal one: work on hold has not ended. An
   operator's cancellation may lead to a state that excludes, by an edge that requires `authority: operator` (ADR-0097
   decision 6); that the operator discontinued the work is still known from the record, not from the state.
3. **Absent means undeclared, and undeclared is not permission.** Permission comes only from taking a `land` edge whose guards
   pass. An executor does not infer an exclusion from names, outcomes or edges. Where a branch it is about to incorporate
   holds the contribution of a work package for which it takes no `land` edge in that run, for which no landing is recorded,
   and whose state does not exclude, it refuses and names the work package and its state.
4. **A `land` edge neither enters nor leaves a state that excludes.** An action is performed while the work package still
   stands in the source state, so either end would have the lifecycle say both "incorporate" and "do not". `from: '*'` counts
   as every non-terminal state. The lifecycle is refused at the state's `incorporation`. Work on hold that is to be landed
   returns to a state that does not exclude first.
5. **The declaration looks forward.** Entering a state that excludes neither undoes nor denies an incorporation that was
   already recorded. What to do about landed work that is later withdrawn is not declared here.
6. **The resolved read serves it** as `MissionLifecycleState.incorporation`, absent when undeclared, covered by the `ETag`.

## Consequences

- An executor reads one field of the state a work package stands in. The answer does not depend on the path taken there.
- Charter refuses nothing a pack declares today. An author adds one line to the states it applies to; Open Packs'
  `work-package` is to declare it on `canceled`.
- **Consumers have work to do.** Under decision 3, an executor refuses a branch that holds canceled work when the lifecycle
  lacks the line. Core refuses an unknown state field, and copies the fields of the served state by hand, so it must
  learn the field before it can run a definition that uses it.
- How contributions are grouped when they are incorporated is not decided here: whether an undertaking may land in parts stays
  open (Wayfinder, SA-1). Nor is what becomes of the contribution of work an operator discontinued in a state that excludes
  nothing; decision 3 has the executor refuse.
- It answers part of ADR-0089's open question 4: this one disposition is declared. Assessment, acceptance, publication and
  preservation are not.

## Alternatives considered

- **An executor action, `executor_action: withhold`,** on the transition or on the state's `on_enter` (ADR-0050 decision 15,
  not built). It needs no new field: the list of ids is closed and widens by a contract minor. Rejected. An action is
  performed, and its outcome recorded, before the move is recorded; here there is nothing to perform, and an executor
  would record that it succeeded in doing nothing. The effect would be a standing one that a later consolidation has to look
  up in the history.
- **A flag on the transition.** A forced move may take no declared edge (ADR-0050 decision 20), and then no edge gives an
  answer; the state always does. The case for it is one state reached both by a landing and by a cancellation, which a state
  field cannot tell apart. That author declares two states, which also tells every other reader which of the two happened.
- **A fixed `outcome` value.** It gives one author-defined word a universal meaning, which the ruling of 22 December 2026
  declined.
- **A boolean, `incorporate: false`.** Its `true` would read as a permission that guards and the `land` edge give.

## References

- ADR-0050 decision 17; ADR-0089 decision 12 and open question 4; ADR-0096 decisions 1 to 4.
- Wayfinder: [contribution and disposition](https://github.com/open-kitty/wayfinder/blob/main/docs/architecture/domain/work-packages-and-execution.md#contribution-and-disposition);
  [open decisions](https://github.com/open-kitty/wayfinder/blob/main/docs/plans/open-decisions.md), SA-1.
- Core issue [spec-kitty#8538](https://github.com/open-kitty/spec-kitty/issues/8538).
