---
affected_files: []
cycle_number: 1
mission_slug: pack-modified-since-registered-01MABJMV
reproduction_command:
reviewed_at: '2026-12-21T07:32:10Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP03
---

# WP03 review 1 (claude::reviewer-renata): changes requested

Range 467774913bcb..080ec4f. Ran: `:packs:test :contracts:check :packs:spotlessCheck` (7807 tests, 0 failed, 10 skipped);
`:deployable:test` LinkChecksTest (18/18) and ContractConformanceTest (37/37); filtered contract suite (6 scenarios:
the four of pack-write-notices.feature, a pack-removal DELETE, a profile-references DELETE; all pass, switch gate fails
as expected under a filter).

## MEDIUM

**M1. Nothing pins the notices on the PUT path; a mutant that drops them stays green.**
`CommitStorePackWriteStore.java:279-281`. Every test that asserts notices of a per-artifact or relationship PUT either
uses a fake `PackWriteStore` (the five registration service tests, the controller tests) or asserts empty lists (the
body-only and relationship scenarios of `pack-write-notices.feature`, the exact bodies in directives/paradigms/
styleguides/toolguides/relationships.feature). Reproduced: replacing `new Committed(revision, notices)` with
`new Committed(revision, ImpactCheck.Notices.NONE)` left all 18 filtered scenarios (pack-write-notices + directives)
green. The `impact.committed` call in `commit` is likewise untested (no "told once, not on STALE/refusal" test as the
removal services have).
Fix: a test over the real store (e.g. in the ArtifactRemovalServiceTest-style rig, or a CommitStorePackWriteStore test)
where a PUT changes force and the answer carries it (e.g. a relationship PUT `requires` that pulls an artifact into an
activation's in-force set, or a PUT of an artifact an activation selects), plus `committed` told once after the swap
and not on a refused or stale write; and one contract scenario in pack-write-notices.feature where a PUT names a-1
(the "changes force" control for the body-only scenario).

## LOW

**L1. LinkChecks exemption is wider than the rule it documents.** `LinkChecks.java:119-121` exempts any DELETE answer
without `self`; the guide (`hypermedia-hateoas.md:125`) and `PackContentRemoved.yaml` limit it to the artifact and
relationship DELETEs. The only other DELETE with a body on a path with a GET is `deletePack?dryRun=true` (PackImpact),
which carries `self`; it would now lose detection if it dropped it. Narrow it to the two operations (or to a DELETE
whose answer is not a dry run) and add that control to LinkChecksTest.

**L2. The floor scenario does not pin activationsAffected.** `pack-write-notices.feature` last scenario: asserts
floorRemoved only; the `PackContentRemoved.directive.yaml` example claims a-1 is affected for the same shape. Assert
the activations list (whichever it is) so the example and the behaviour agree.

## NIT

- `CommitStorePackWriteStore.java:280` tells `committed(location.name(), ...)`; the removal services use
  `pack.value()`. Use one.
- Over-long javadoc lines: `DirectiveController.java:29`, `PackRemovalController.java:30`.
- Record in the WP's notes: the task's `Artifact.directive-written.yaml` was not created because the four
  `Artifact.{directive,paradigm,styleguide,toolguide}.yaml` are referenced only by write operations (fine, sound
  choice); PackNoticesMapper duplicates PackRegistrationMapper's notices mapping (WP01-owned) and should be folded at
  the merge.

## Checked and fine

- Notice rule (D6): `concluded` now asks the slice for every write; a body-only change names none because
  `ActivationImpactAdapter.differs` compares the in-force set and winners only (pinned by
  `ActivationImpactAffectedTest:141`) and end to end by the body-only scenario, which the in-force DELETE scenario makes
  discriminating.
- Timing: `committed` after the swap, under the locks, once per write; removal services call it themselves and the
  store's `remove` does not, so no double call; refusals and STALE throw before it.
- Hypermedia: sound and minimal; it follows from the Operator-approved shape (design §5.3: `_links.artifacts` only).
  No escalation needed; ADR-0093 (WP04) should state it.
- Contract: Added/Breaking split per ADR-0022; Breaking fragment names only the two DELETEs and says what a consumer
  changes; examples canonical; deletePack stays 204.
