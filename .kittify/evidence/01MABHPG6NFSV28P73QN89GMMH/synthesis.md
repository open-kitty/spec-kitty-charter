# Keystone Q1–Q4: Charter's evaluation of Wayfinder #120's six gaps

Op 01MABHPG6NFSV28P73QN89GMMH (architect-alphonso). The evaluation was read-only, against Charter `origin/main` at `c9d2afee8` and Wayfinder #120 at `e14d0c9`. Two subagent lenses ran independently: an architect lens (`architect-lens.md`) and an opposed lens (`opposed-lens.md`), each citing file and line. This synthesis records where they agree, where they differ and what Charter recommends. Q5 is not addressed.

**Limitations.** Both lenses share one model family. Neither ran code. Open Packs was checked only for shared ids, `overrides` and `parent_pack`, and none were found.

## The gaps

| # | Gap | Verdict | Weight | Notes |
|---|---|---|---|---|
| 1 | A dependent can't override an artefact with the same id | Confirmed | High | The winner is chosen by level (`LayerMerge.levelWinners`). Within a level, a dependent that redefines its dependency's id is a contestant, and a contestant cannot settle its own contest (`PackCompositionResolver` `contests`, `settle` and `isDistribution`). **#120 states only half of it:** across levels, a project pack replaces an org pack's open artefact without depending on it (`EdgeIndexRules.java:53-82`). Under Q1 that becomes a refused sibling contest. This changes behaviour for user-written project packs; no Open Packs pack is affected. Three more places order by level and #120 does not list them: `EffectiveReadService.java:1100-1102`, `GraphProjection.java:41`, and the level on each `LayerOverride` side in the contract. `LEVEL_VIOLATION` (ADR-0048 d7) is a further rule that depends on levels. |
| 2 | Presets ignore `depends_on` | Confirmed | Medium | **#120 is wrong that a union keeps today's behaviour.** Today the floor is a union across levels. Within a level, a `parent_pack` child's copy replaces its parent's and drops the parent's must-haves (operator decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`, rules C29/C31). A union along the chain therefore *tightens* `parent_pack` children. No current pack uses `parent_pack`. |
| 3 | A locally modified pack can pass as the release | Confirmed | High | This breaks Charter's own invariant IC-16: one version label never names two contents. A per-artefact write changes the stored revision but not the version history (`PackCommitStore.java:584-604`). Restoring the release at the same version is refused only by `requireNewer` (`PackRegistrationService.java:531-566`). Nothing on read shows the difference, and granular writes return no `activationsAffected`. It reaches every org and project pack, including all of Open Packs' org packs. Today only #818's `ReadOnlyLevel` stops it, and only for built-in packs. |
| 4 | Pins aren't honoured; no retained revisions; no version range | Confirmed, already recorded | Low now | ADR-0085 d2/d5 already record it. "Always latest" works today. Nothing is owed until a consumer chooses pin or range (Q4). |
| 5 | A derived pack can't author a removal (ADR-0030 d7) | Confirmed | Low | Q3 asks Charter to preserve the integrity model, not complete it. Add a removal entry to `policy.schema.json` when a journey needs one. |
| 6 | The records disagree on deactivating an extendable artefact | Confirmed, records only | Low | The code, the logical model, ADR-0030 and the disposition's own table allow it, protecting only locked artefacts. ADR-0012 d1 and the `MutabilityLevel` javadoc forbid it. Fix: annotate ADR-0012 and the javadoc; the code is unchanged. |

## The design questions

### A. Settling a conflict without levels

**Recommendation (both lenses agree):**
- **The winner** is the holder that builds on every other holder of the id (`depends_on` ∪ `parent_pack`, the existing `PackGraph.buildsOn`), still subject to inherited integrity (C21).
- **An unordered holder** makes a contest. Only an `overrides` entry from a common dependent of every contestant can settle it.
- **If two settling entries disagree,** the more specific settler's entry prevails. If neither settler is more specific, the contest is refused, as `TWO_DISTRIBUTIONS` is today.
- **The refusal** tells the author to declare `depends_on`.
- **The change itself** is small: delete the level filter in `isDistribution`, retire `levelWinners`, and drop the other places that order by level (listed under gap 1) in the same change. `LEVEL_VIOLATION` goes after that.
- **The contract** keeps its shape; the behaviour change goes in a `### Breaking` fragment.

**Rejected:**
- Tie-breaks by depth, distance or closure order. Any of these becomes a hidden precedence framework, which Q1 rules out.
- A settlement field on the activation. It conflates precedence with authorization. Escalate it if anyone proposes it.

### B. Preset precedence and the required-presence floor

**Recommendation:**
- The floor (the must-haves) is the **union of every copy in the closure**. A union needs no order, so no precedence comes into it.
- Which copy's *selection* applies follows A's rule.
- Unordered holders are refused.
- Settling a preset contest through `overrides` waits until a journey needs it.

**Escalation (Operator):** this ends the relaxation decision `01M6ZCXAJ9MTTF9XJSR89F3NYG` allows, under which a same-level `parent_pack` child may drop its parent's must-haves. Under the union a dependent can never drop an upstream must-have. The alternative, where the more specific copy replaces the floor, would let a dependent drop one, so the only remaining protection of presence would be `locked`. That undoes Q3's "required while remaining extensible".

**Rejected:** union along `depends_on` with replacement along `parent_pack`. Without levels it lets a cross-level `parent_pack` child relax its parent, a looseness that does not exist today.

### C. How a local modification shows

**Recommendation:**
- **Derive it on read; store nothing new.**
  - When a pack's stored revision differs from the revision its version history recorded for that version, the pack is "modified since registered", and the read shows it.
  - `requireNewer` accepts an upload that matches the history entry, so the registered release can be restored.
  - Granular writes return `activationsAffected`.
  - Amend ADR-0081 d9, which keeps the history "for label reuse only".
  - All of this is additive and uses data Charter already holds. It restores IC-16.
- **Then:** #818's `ReadOnlyLevel` can be retired. ADR-0081's read-only-location check is a storage concern and stays.
- **Later, only when a pin or range journey is commissioned:** pins and recorded definitions carry the revision, and revisions are retained (gap 4).

**Rejected:**
- A version bump on every write. The server would have to rewrite `pack.yaml`. A local suffix such as `1.0+local` sorts above `1.0`, so restoring the release becomes even harder. A pinned version would be dropped at the next write.
- A stored provenance flag. It can drift from the content and is easily confused with authorization.
- Revision pins now. Without retained revisions, any write breaks them.

**Escalate if raised:** proving that a pack *is* the upstream release, for example by checking a digest against Open Packs (#773). Q2 rules out a publication service; this is the Architect's call, not Charter's.

## Sequencing

1. **Now, independently:** the gap 6 record fix, and C (derived "modified", restoring the release, `activationsAffected`).
2. **After C:** retire #818's level guard.
3. **After the Operator rules on B's escalation:** A and B land together, after confirming by full URN that Open Packs has no shared ids. Dropping `PackLevel` from composition comes after them.
4. **When a pin or range journey is commissioned:** gap 4 and revision pins.
5. **Gap 5:** when a journey needs a removal.

**rc.7:** nothing here gates it or conflicts with it. #818's Breaking fragment says "a built-in pack changes only by replacing its files". That is narrower than Q2 but accurate for rc.7. Retiring the guard later lifts a refusal; that change's fragment should say the sentence no longer holds.
