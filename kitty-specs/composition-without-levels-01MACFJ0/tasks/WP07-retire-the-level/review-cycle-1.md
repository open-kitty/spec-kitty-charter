---
affected_files: []
cycle_number: 1
mission_slug: composition-without-levels-01MACFJ0
reproduction_command:
reviewed_at: '2026-12-22T16:22:54Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP07
---

# WP07 review 1 (reviewer-renata): changes requested

Lane `kitty/mission-composition-without-levels-01MACFJ0-lane-g` at `5f7ed5f80`. Main code compiles (`compileJava`, every
module). The WP07 tests (`:packs:wp07Test`, 42 tests) pass. The init script only drops the uncompilable testFixtures
from the classpath, and its sources are byte-identical to the lane's. Test compilation fails only in
`:packs:compileTestFixturesJava` (`ExamplePacks`, `GoldenSubjects`: `PackLevel` only), which matches the transient-red
list.

## HIGH

**H1. The §14.4 exception hides a write's own break, and the hidden break deadlocks the upgrade.**
`ClosureImpactCheck.java:276` (`PreSchemaTwo.excuses`) and `:780` (`settle`).

A closure's compose stops at the first unreadable descriptor. So "the refusal is a pre-2.0 `pack_unreadable`" does not
mean "the pre-2.0 descriptor is the only fault". Every other fault the write causes in that closure goes unjudged.

Reproduced on the lane's wiring (the `UpgradeToSchemaTwoTest` rig):
- stored: `base` 1.0.0 (2.0); `docs` (pre-2.0); `hub` (2.0), depending on `base >=1.0,<1.1` and on `docs`;
- registering `base` 1.1.0 is **accepted**, with `packsAwaitingUpgrade: [docs]`. That notice says docs is the only
  fault, which is false. Either order of `depends_on` gives the same result;
- control, with no `docs`: the same write is refused `pack_dependency_out_of_range`;
- next, registering `docs` 2.0 is refused `pack_dependency_out_of_range` for base's break. That blames a pack that did
  nothing;
- registering `hub` with a corrected range is refused `pack_unreadable`, because `docs` is a dependency;
- this is a deadlock, and only removing `hub` gets out of it. It is the outcome the rule exists to prevent.

Fix: an excused closure must still be judged on everything that does not need the unreadable descriptor. At least:
- the readable members' dependency ranges on, and references to, the written pack;
- or compose the closure with the pre-2.0 pack's subtree marked unknown, and refuse any other fault.

Add the scenario above as a test.

## MEDIUM

**M1. `packsAwaitingUpgrade` misses the main case.** `PackRegistrationNotices.yaml:76`.
- With `base` and `team` both pre-2.0 and `team` depending on `base`, registering `base` succeeds with
  `packsAwaitingUpgrade: []`.
- The service cannot see `team`'s closure, because `team`'s `depends_on` is unreadable. Only activation closures and
  readable dependents are covered.
- The schema text promises every pre-2.0 pack in "a closure the write joins".
- Fix: state the field's real reach in the schema and the fragment, or name the closures the service can see.
- Also:
  - `aChainIsRegisteredAgainDependenciesFirst` still passes with the exception disabled. Only
    `aBystanders…` (`UpgradeToSchemaTwoTest.java:181`) guards it (probe: forcing `excuses` false fails exactly that
    test);
  - no contract example shows the new field populated.

**M2. Fold the dead code now; don't defer it.**
- The load's warnings path (`WholePackStore.java:276` `held.warnings()` and its `StoreRead`/`Assembly` source) is always
  empty.
- `PromptFacts.DeclaredSlot.holdsText` (`PromptFacts.java:91`) is unused.
- `Precedence.comparator`'s `firstGroup` is only ever `Set.of()` (`PackVerdicts.java:20`).
- These are a few files. Under "How work lands", dead code this small is folded with the change.

## LOW / NIT (fold)

- L1. `PackRegistrationService.java:503`: "declares no pack_id ULID and pack_version" is ambiguous when only one is
  missing or invalid. Name the field that is missing.
- L2. Record the extra `pack_version` refusal in design §14.4's identity row. The rule is sound: the version rule has
  nothing to compare without it, it is consistent with "no compatibility layer", and the remedy works (probed: removal
  succeeds with a 2.0 dependent present, and registration then succeeds).

## Verified, no finding

- DC-24 raw identity: the replace, the uniqueness checks without the skip, and the read-only remedy.
- Dependencies-first order. The reverse order's refusal names `base` and its remedy.
- The builds-on guard is covered (probe: disabling it fails `aChainIsRegisteredAgainDependenciesFirst`).
- `LayerMerge.mergedPresets` matches the deleted rule.
- The prompt-slot code is retained, and the level codes are gone.
- Deletions: the placement package, `setCheck`, `PackResult.level` and `--pack :<level>` have no remaining main-code,
  API or contract callers. Create-reservation skipping survives in `directoryOf`.
- Stale docs (`docs/guides/check-packs.md` `:<level>`, `DIV-022` `org_fragment_missing`) belong to WP06's map.
- Property test: making the listing follow input order (with both the `TreeSet` and the sort removed) fails it, and
  the label test catches a built-in-first sort. Removing only the explicit sort passes, because the `TreeSet` already
  orders the entries.
