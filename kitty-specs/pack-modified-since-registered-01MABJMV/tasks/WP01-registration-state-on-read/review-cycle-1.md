---
affected_files: []
cycle_number: 1
mission_slug: pack-modified-since-registered-01MABJMV
reproduction_command:
reviewed_at: '2026-12-21T08:13:07Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP01
---

# WP01 review, cycle 1 (claude::reviewer-renata)

Verdict: changes requested, for one MEDIUM. The derivation, the reads, the ETag and the contract are sound; the rest
are LOW and NIT items to fold.

## MEDIUM 1: the `unchanged` result's state has no test (a mutant survives)

`PackRegistrationMapper.registrationOf` (`PackRegistrationMapper.java:168-174`) asks the port for an `UNCHANGED`
outcome. I replaced that branch locally with `RegistrationState.registeredNow(outcome.revision())`. All of
`:packs:test` (7,825 tests) still passed, and so did the five `registration-state.feature` scenarios. The scenario
"Sending the stored content again is unchanged and still reads registered" cannot tell the two apart, because the
stored pack is registered in both.

An `unchanged` result that is not `registered` can happen: re-sending a modified pack's content, or re-sending a pack
placed as files (`applyVersionRule` returns before any history write). Answering `registered` there is the lie this
feature exists to prevent (FR-001, "a modified pack cannot pass as its release"). The contract states the rule
(`PackRegistration.registrationState`: "unchanged answers the stored pack's state"), and the DoD asks for a test of
each new behaviour.

Fix: add a mapper unit test in which the port answers `MODIFIED` (and `UNRECORDED`) for an `UNCHANGED` outcome at
the outcome's revision, and assert the body carries that state. Also assert that `CREATED` and `REPLACED`, dry run
included, answer `registered` at the outcome revision without consulting the port.

## LOW 1: the activation packs read takes the state outside the verified read

`PacksAvailability.packList` (`PacksAvailability.java:145-150`) reads the states after `ClosureQueries.snapshot` has
returned. Design §3.2 says the states are read "inside the same verified read".

The ETag and the body cannot disagree, because `closureTag` digests the body's own fingerprint and states, and the
next read's fingerprint differs. The body can still be inconsistent with itself for one read. Suppose a replace
v1→v2 lands between the two reads: the entry lists 1.0.0, while the state compares v1's history entry with v2's
revision and answers a false `modified`.

`ClosureQueries.snapshotWithin` exists for exactly this case: compose and read the states inside one
`ConsistentRead.read`, and a change becomes `stale_input` and is retried. Either fold that in, or record the departure
and its bounded effect in design.md §3.2.

## LOW 2: an `unchanged` result is judged on every status poll

The state is computed when `getPackRegistration` maps the status, not when the job ends. So the status read now
reads the history file. It can answer 500 `pack_unreadable`, and its answer can change between polls. The operation
description still says "The status is read from the registration jobs, not from a pack file".

Amend that sentence, for example: "except the registrationState of an unchanged result, read from the version
history". Alternatively, capture the state when the job ends (that needs `RegistrationOutcome`, which WP02 owns).

## NIT 1: the public `PacksAvailability(ClosureQueries)` constructor defaults to "no history"

That constructor (`PacksAvailability.java:106-108`) is used only by tests, but it is public in main code. A future
wiring through it would silently answer `unrecorded` everywhere. Make it package-private, or move it to test fixtures,
or name it for what it does (for example a static `withoutHistory(...)`).

## Checked and sound (no action)

- The §2.3 rows: I ran a scratch adapter test (since deleted). The oldest duplicate wins through the file;
  `3.0.0+x` matches `3.0.0`; a history kept from a deleted registration answers registered or modified; the window
  before history publish answers unrecorded without reading the pack; no writable root answers unrecorded; an
  unreadable or non-digest history answers `PACK_UNREADABLE`.
- The `RegisteredOffering` departure keeps the states out of the cached compose (NFR-002).
- `PackEntry.registration` is Optional and filled only by `packList`. A walk reads none, which is tested.
- The ETag test pins a state-only change (`packsAnswersAnotherTagWhenOnlyARegistrationStateChanges`). Mutating
  `closureTag` to drop the state fails it.
- Out-of-map edits are justified and minimal. The only overlap is `paths/packs_packId.yaml` with WP02: one
  example `$ref` in getPack's 200, a separate hunk from WP02's ETag-gap prose. WP02 builds on WP01.
- Contract: classified Added; the fragment wording matches design §3.1; examples are canonical; NullOmissionTest
  passes (184).
