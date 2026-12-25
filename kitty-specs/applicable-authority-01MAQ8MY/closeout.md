# Closeout: applicable authority (#864, ADR-0097)

## What shipped

- **A lifecycle edge declares the authority it requires.** This is `authority`, a role token, on `lifecycle.schema.json`'s
  `Transition`. It is served as `MissionLifecycleTransition.authority` on every expanded edge, and covered by the
  read's `ETag`.
- **A step's `role` is the authority kind its decisions require.** Its shape is unchanged, and it is served by the
  step read.
- **An activation names its authority source.** This is `ActivationConfig.authoritySource: {uri}`. It is served by
  the activation reads and covered by the revision. Every write path keeps it. An activation that names none keeps
  its revision.
- **Charter holds no holder, identity or delegation, and never contacts the source.** What Core does with the
  declarations is stated in the contract's descriptions (ADR-0097 decision 5, Keystone D7).

## Issues

See `issue-matrix.json`. #864 is fixed. #882 is unchanged and deferred: independence stays with guards.

## Review

- **The ADR:** an opposed reviewer and a fidelity reviewer, both in-session subagents, before the Operator's
  acceptance. The opposed reviewer's two main points were taken: a step's role already carries the kind, and "refuse
  when no source is named" broke D7.
- **The build:** one adversarial reviewer (in-session subagent). It found 1 HIGH, 2 MEDIUM, 3 LOW and 3 NIT.
  - The HIGH: three activation write paths dropped `authoritySource`. Fixed and tested.
  - All others were fixed, except the NITs. The two "remember" steps in the revision scenario serve different steps.
    The landing review fixed the other, the patterns' difference on Unicode whitespace: the contract's pattern now
    spells ECMA-262's whitespace, so every validator reads it alike.
- **verifyAll:** 17,463 tests, 0 failures, 11 skipped.

## Not done

- **Open Packs:** the foundation work-package lifecycle's `cancel` edge should declare `authority: operator`. It goes
  through the dispatcher after the release, for S4.
- **Core:** resolving and verifying holders against the source, and the fixed `operator` authority for cancelling an
  undertaking. Both are Core's work (related, as #864 names them: open-kitty/spec-kitty#8500 and
  open-kitty/spec-kitty#8454).
- **Work packages:** tracked in `tasks.md` and the pull request, not as spec-kitty WP files, as in
  `lifecycle-transition-actions-01MAMTH2`.
