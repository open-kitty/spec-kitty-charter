---
affected_files: []
cycle_number: 1
mission_slug: composition-without-levels-01MACFJ0
reproduction_command:
reviewed_at: '2026-12-22T13:39:52Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP04
---

# WP04 review (reviewer-renata), cycle 1: changes requested

Range 48de69426..a5603c591 (311541df0, a5603c591). The direction is right and most claims hold; one MEDIUM blocks.
(The move-task commit collided with a concurrent WP03 commit, so the draft was lost and this file was restored by
hand. The lane transition itself is recorded, event 01MAEZNPJGD5WQ35RM31C22B0T.)

## MEDIUM-1: the out-of-force marking's DC-14 order is pinned by no test

`EffectiveReadService.outOfForce` (`service/activations/src/main/java/ai/speckitty/charter/activations/application/EffectiveReadService.java:1102-1107`)
is the second site where the overrider order decides which overrider a mark names (design §7, DC-14). Probes on a
scratch copy of a5603c591:

- with `merged::buildsOn` replaced by `(a, b) -> false` (dependency order dropped), `:activations:test` stays green;
- with the tie-break reversed (`Comparator.reverseOrder()`), `:activations:test` stays green.

No `:deployable` scenario asserts `replacedBy` or `replacementUndetermined` either. The DoD asks for DC-14 pinned
"including the related and unrelated cases". Today that holds only for `InForceResolution`. Fix: add a test on the
fallback path, for example in `EffectiveReadServiceHeldTest` or a sibling. It should show two cases. First, a fallback
out of force whose conditional overriders sit in a base pack and a pack that builds on it, with URNs that sort the other
way: the mark names the base pack's overrider. Second, unrelated overriders: the mark follows the URN. Both probe
mutants must then turn it red.

## LOW-1: `OfferingPack.level` is looser than the label it mirrors

`contracts/charter/schemas/OfferingPack.yaml:40-43` has `minLength: 1` and `maxLength: 64`, but no
`pattern: '^[^\r\n]*$'`. The descriptor's `pack_level` carries that pattern
(`contracts/packs/schemas/pack-descriptor.schema.json`, WP01: "the label refuses a carriage return"). The mirror should
state the same constraint.

## LOW-2: dead contract lint guarding the removed enum

`contracts/lint/ruleset.yaml:402-417` (`pack-level-token-spelling`), the `|built-in` carve-out in `enum-snake-case`
(`:400`), the rule's row in `contracts/lint/README.md:183` and the fixture
`contracts/lint/fixtures/pack-level-token-spelling.yaml` all guard the `PackLevel` enum. No `built-in` enum is left in
the contract. No WP owns their retirement, and the canonical-model rule replaces the old shape outright: retire them
here, beside the enum.

## NIT-1: stale level wording in an owned file

`ActivationImpactAdapter.java:36`, `:125` and `:142` still say "its pack, level or policy" and "a winner's pack, level and
policy". `MergedSnapshot.Winner` has no level any more.

## NIT-2: broken comment wrapping

`InForceResolutionOverridersTest.java:241` ("// Among" / "// related packs") and `:259` ("// order" / "// (omega").

## NIT-3: hand-edited generated glossary page

The text of `docs/glossary/charter/README.md:586` matches `site/.contextive/definitions.yaml` word for word. The page's
`generated:` stamp (`:8-11`, `at` and `content_hash`) now describes an older output. doc-kitty-glossary is not available
here, so I could not regenerate the page. Record it under "Not done" so that WP06 regenerates it, or note it in the
hand-off.

## Verified, no finding

- **The 16 new `:deployable` reds.** I read each failure message. Each one is the level token alone, or a listing whose
  order DC-11 now gives:
  - model-recommendation ×6: the bodies are equal once `level` is removed, and the candidate order is unchanged.
  - effective-overriders ×2: `satisfiedBy` is now by URN, a listing.
  - effective-step-prompt ×3: the level token. In squad R1, `team` depends only on `built-in`, so the closure order is
    built-in, aa-spdd, team, zz-org-arch.
  - offering ×2, effective-agent-profile, effective-routing-catalogs, layer-merge US6 AS1: the level member or token.

  No red shows a wrong new order. WP02's 152 reds are a subset of the 168.
- **`DependencyOrder`** is deterministic. It sorts by the tie-break first, then places the first item that can be placed.
  It reads no level, name tier or file order, and it uses WP02's transitive `BuildsOn`. Removing the tie-break sort turns
  3 `DependencyOrderTest` tests red. Reversing the URN tie-break in `InForceResolution` turns 3 packs tests red.
- **The contract.** The fragment lists all 16 removed members and `PackLevel`, and documents `OfferingPack.level` as an
  optional label that decides nothing. `:contracts:check` is green. No field is excluded from any parity or round-trip
  check. The `WireTokenParityTest` rows go legitimately, because the generated enums no longer exist.
- **WP03 (lane-c).** 14 files overlap. A trial merge of ca6135d7b is clean, and `compileTestJava` is green on the merge.
