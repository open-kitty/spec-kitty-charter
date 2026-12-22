---
affected_files: []
cycle_number: 1
mission_slug: built-in-pack-registers-ordinarily-01MACS5A
reproduction_command:
reviewed_at: '2026-12-21T19:46:08Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP01
---

# WP01 review 1 (reviewer-renata): changes requested

## M1 (MEDIUM): a dry-run replace in a linked-out pack domain predicts success

- `PackCommitStore.requireWritableLocation` (`PackCommitStore.java:482-501`): when the entry exists, it checks only that
  the entry is a plain directory resolving to `<real root>/<packId>`. In a pack domain linked out of the configuration
  root that holds, so it passes; it never consults `Locations.whyReadOnly`.
- `PackRegistrationService.decide` (`:403-431`): a `DRY_RUN` returns `REPLACED` before `commit`, so the one check that
  refuses (`writableRealDirectory`, via `replaceWhole`) never runs. The real run is refused `500 pack_unreadable`; the
  dry run says it would succeed. `packs_packId.yaml:61-62` promises a dry run ends with "the outcome it would have had".
- Regression in S1: before WP01, `ReadOnlyLevel` at the identity step refused every dry-run replace of a stored pack
  declaring built-in (DC4 forces the upload to declare built-in too). That guard is gone, and FR-006 / SC-003 claim the
  storage check holds on every path, a linked-out domain included.
- Reproduced: a probe in `LinkedPackDomainWritesTest` calling `store.requireWritableLocation("pack-a")` over
  `linkedOutDomain(level)` raised nothing, at both levels.
- Fix: before a replace's dry run returns, judge the stored pack's real directory with `whyReadOnly`, keeping the
  replace's code (`500 pack_unreadable`, DC5 and design §3.2). Or refuse in the registration's location step, if you
  record the code change. Add a unit test: a dry-run replace in a linked-out domain, at built-in and org, is refused
  and changes nothing.

## N1 (NIT): fragment cross-reference

`2026-12-21-the-registration-result-answers-no-level.md` says "(see Changed)", which resolves only once WP02's
`### Changed` fragment lands. Fine inside the Mission; keep the wording aligned with it.

## Checked and fine

- `ReadOnlyLevel` deleted with all three call sites; no write path keys on `PackLevel` except DC4
  (`PackRegistrationService.java:487`). `PackSummaryQuery.java:159` (getPack's 404) is WP02's, and the interim mismatch
  with `packs_packId.yaml` is acceptable inside one Mission.
- Locks and policy read `MutabilityLevel` only; integrity unaffected.
- Mutation: removing the `whyReadOnly` checks in `requireOwnedDomain` and `requireRemovableEntry` fails 4 of 14
  `LinkedPackDomainWritesTest` cases (create and remove, both levels).
- `PackRegistration.level` removal is classified Breaking; the examples use the canonical shape; the pointers to
  `pack_level` and `getOffering`'s level add no new semantics.
- Scenarios assert outcomes, the relationship PUT replaces in its slot (200), and the switch gate shows 79 of 81 ready
  with a 409 on each rewritten write and a 404 on deletePack.
- `:packs:test` 7876 tests (0 failed, 10 skipped); `:contracts:check`, spotless and checkstyle pass;
  `CharterContractSuite` 1874 tests, 0 failed.
