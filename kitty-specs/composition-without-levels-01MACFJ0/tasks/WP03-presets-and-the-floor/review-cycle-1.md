---
affected_files: []
cycle_number: 1
mission_slug: composition-without-levels-01MACFJ0
reproduction_command:
reviewed_at: '2026-12-22T13:11:57Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP03
---

# WP03 review, cycle 1 (reviewer-renata)

Verdict: changes requested. The #717 guarantee holds in every attack I ran, the preset winner, the floor and the
`charter-closure/v2` tag are right, and `:deployable` shows the same 152 reds as WP02. Three items need folding first.

## How the review was done

- I read the diff `018c0a0f9..ca6135d7b` against design §3, §6 and §14.8, and DC-2, DC-7 and DC-25.
- I ran seven end-to-end #717 scenarios in a throwaway worktree (a probe feature plus a print step, since removed).
- I ran two break probes.
- I ran `:deployable:test` in full and diffed its reds against WP02's list.

## Findings

### MEDIUM 1: the pin read ignores settlements, so a coherent configuration is refused

- **Where:** `ClosureView.java:1260-1296` (`versionsWithin`); `ClosureViewSession.java:398-412` (`pinOf`).
- **Repro:**
  - `pa` holds `human-reviewer` as human and `pb` holds it as an agent. Neither builds on the other.
  - `suspicious` depends on both, settles the contest for `pb` (`{artifact, member: pb, version}`) and pins
    `reviewer: human-reviewer`.
  - `GET /activations/d/roles/reviewer/profile-selection` answers 422 `role_pin_overridden` and says "pb overrides it".
- **Why it is wrong:** `pb`'s copy is the copy in force in the pinner's own closure, by the pinner's own settlement.
  Nobody overrides the pin.
- **What the user can do:** only restructure. The pinner can hold its own copy and replace both, or drop the pin.
- **Security:** none. The read is a superset of the true winner, so it never under-refuses.
- **Not a new rule:** same-level pairs were already treated this way.
- **What to do:**
  - Either make the pin read follow the pinner's own closure winner, settlement included (for example, the merge
    winner of the sub-closure).
  - Or, if the fix is too large for this WP, file a `follow-up` issue and say so in the hand-off.
- **Fix the Javadoc either way.** "Given a pack's own closure, it is that closure's dependency winner" (`:1263`) is
  untrue for a settled contest. Say that settlements are not read and that the read errs toward refusal.

### LOW 2: the preset-winner rule is written twice, and no test keeps the copies equal

- **Where:** `ClosureQueries.winningPresets` (`:485-507`) and `ClosureView.buildsOn` (`:1308`) duplicate
  `LayerMerge.mergedPresets` and `PackCompositionResolver.BuildsOn.maximal`.
- **Effect:** the serving path (`ActivationPresetService`, `PacksAvailability`) reads the query copy, and only
  `LayerMergeTest` covers the merge copy.
- **Today:** the two agree.
- **Fix:** add a parity assertion in `PresetWithoutLevelsTest`: for each id, `view.presets()` equals
  `view.merged()`'s presets, by holder and by preset. A chain of three holders is enough.

### LOW 3: a `pinOf` claim is inaccurate

- **The claim** (commit note): "a lock refuses earlier, at compose".
- **What happens instead:**
  - Activation create accepts the closure (201).
  - The read answers 500 `override_not_permitted`.
  - Registration refuses the replacing pack.
- **Status:** this follows the contract; it is not a defect. Correct the claim in the hand-off note.

### For the runner (not WP03's)

- `contracts/charter/schemas/TabooList.yaml:38-41` and `VocabularyTermList.yaml:38-41` still document
  `charter-closure/v1`, with the level. No WP owns them: WP04 owns `Effective*.yaml` and the two `Activation*` files.
  Add them to WP04.
- `docs/architecture/offering-and-activation.md:556` belongs to WP06.
- `contracts/charter/CHANGELOG.md:3362` is history: leave it.

## #717 attack results (lane-c, ca6135d7b)

| Case | Result |
|---|---|
| A dependent of the pinner replaces the human copy with an agent (canonical `{artifact, replaces, version}`) | 422 `role_pin_overridden`, naming suspicious and agent-review |
| The same, with the profile locked by the pinner | 500 `override_not_permitted` on read (create 201) |
| An unrelated sibling, both packs listed | 422 `pack_sibling_conflict` at activation create |
| A dependency of the pinner holds an agent copy; the pinner pins without holding one | 200, pinned to the agent (right) |
| The pinner itself replaces a human copy with an agent | 200, pinned to the agent (right) |
| The pinner settles an unordered contest for the agent copy | 422, a false refusal (MEDIUM 1) |
| The pinner settles the same contest for the human copy | 200, pinned to the human (right) |

## Probes

- **The pin:** inverting the maximality in `versionsWithin` fails both `ClosureViewPinnedVersionTest` tests.
- **The preset winner:** inverting it in `winningPresets` fails `PresetWithoutLevelsTest` and three `ClosureQueriesTest`
  tests.
- Both restored.

## Red list

`:deployable:test` gives 2834 tests and 152 failed. The set is identical to WP02's 152.
