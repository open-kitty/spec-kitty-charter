# Keystone Q1–Q4 gaps: architect lens (architect-alphonso)

Read-only. Charter `origin/main` = `c9d2afee8` (clean worktree at `/tmp/claude-0/s/926661446777/scratchpad/wt-main-ro`); Wayfinder PR #120 at `/tmp/claude-0/s/926661446777/scratchpad/wf-keystone`. The eight commits since Wayfinder's pin `74a5c97` touch profiles and storage tests only; no line cited by Part III moved in substance. No `.codegraph/` in Charter, so grep and reading. Profile loaded with `spec-kitty agent profile show`. No Op opened: the coordinator's brief is the unit. Nothing was run. Paths below are relative to `service/packs/src/main/java/ai/speckitty/charter/packs/` unless they start with `docs/` or `contracts/`.

## 1. The six gaps, verified

**Gap 1: a dependent cannot override a same-id artefact. CONFIRMED.**
- `domain/LayerMerge.java:294-305` `levelWinners` groups the holders by `PackLevel` (EnumMap) and keeps one per level. `attempt` (`:114-128`) takes `.getLast()`, the level nearest the project, whether or not that holder depends on the others.
- Within a level, `PackCompositionResolver.contests` (`:840-870`) makes any two definers of one id a contest. There is no `related`/`buildsOn` exception for artefacts; presets have one, for `parent_pack` only.
- `settle` (`:942-975`) accepts an entry only from `isDistribution` (`:1032-1045`). That pack must not be a contestant, and "no pack of the contest's level depends on" it. A level comparison at `:1040-1043` (ADR-0048 Amendment 2026-11-18, `docs/adr/0048…:95-112`).
- So C, which holds the id and depends on A, can never settle its own contest.
- One more level-keyed rule the summary misses: `LEVEL_VIOLATION` (`PackCompositionResolver.java:175-176`, `levelViolation` `:1256ff`, ADR-0048 d7). It forbids depending on a pack farther from built-in. That rule is why "level nearest the project" and "dependent" agree today whenever the holders are related.
- Integrity is already keyed on dependency, not level:
  - C21 judges over `C∖{w}` (`docs/architecture/composition-and-activation-rules.md:286-289`);
  - C22 and A15 scope a lock to what the declaring pack builds on (`:298-303`);
  - ADR-0012 d8 already states the rule "over merge order, not over a fixed tier ladder" (`docs/adr/0012…:130-134`).
- **Weight: high.** It decides Q1 directly and blocks dropping levels. It changes no Open Packs result today: the opposed lens found no shared ids, no `overrides` and no `parent_pack`.

**Gap 2: presets ignore `depends_on`, and no `overrides` entry settles one. CONFIRMED.**
- In `LayerMerge.java`:
  - `mergedPresets` (`:170-187`) picks the winner with `levelWinners(..., lastHolder)`;
  - `copiesInForceAtEachLevel` (`:195-202`) unions must-have items over one copy per level, so a copy replaced within a level "requires nothing";
  - `floorOf` (`:233-245`) uses that union.
- `presetContests` (`PackCompositionResolver.java:1070-1101`) refuses two same-level holders not related by `parent_pack` (`:1104`). Its javadoc says "no `overrides` edge settles a contest" (`:1062`).
- Rules C29 and C31 (`rules.md:394-412`) record this, with operator decision `01M6ZCXAJ9MTTF9XJSR89F3NYG` (A1): "within a level the replacing copy wins and the replaced copy requires nothing".
- **Weight: medium-high.** The union is the Decided "no silent relaxation" guarantee. Removing levels without restating it either drops the guarantee or turns a union into an unsettleable refusal.

**Gap 3: a locally modified pack can pass as the release. CONFIRMED.**
- `contracts/charter/schemas/PackPin.yaml:18-27`: `version` is "as the pack declares it (pack_version)", with no revision.
- `infra/storage/PackCommitStore.java:585-604`: "a per-artifact write moved the stored revision, which registers nothing". The history keeps the release revision, and a removal leaves history untouched (`:290`).
- `application/PackRegistrationService.java:531-546` `applyVersionRule`. For the same label with another revision, it calls `requireNewer` (`:554-566`), which refuses: "send a newer pack_version, or the content that is stored".
  - `PackVersionHistory.requireNotReused` (`:58-70`) would accept the release, since its revision matches the history.
  - So the restore is blocked by the stored-version rule alone.
- On read, `OfferingPack` carries `version` and no revision or provenance flag. `PackSourceRecord.yaml:1-4` says "never persisted … Absent … on getPack". The granular writes return no `activationsAffected`.
- **Weight: high under Q2.** Today only #818's `ReadOnlyLevel` (`domain/ReadOnlyLevel.java:15-47`) stops this for built-in packs. It is wired at:
  - `PackMutabilityPolicy.java:335-343`, inside the `MutabilityCheck` seam (`domain/MutabilityCheck.java:13`);
  - `PackRegistrationService.java:429`;
  - `PackUninstallService.java:138`.

**Gap 4: pins not honoured, no old revisions, no range field. CONFIRMED, and narrow.**
- ADR-0085 d2 (`docs/adr/0085…:112-121`) says "The service as built does not yet honor this" (`pinNotHeld`, `droppedPins`).
- ADR-0085 d5 (`:136-147`): the history maps a version to a digest only.
- `PackPin.version` is a single exact string. Ranges exist only in `depends_on` (`Pep440Range`).
- "Always latest" is ADR-0085 d1, a `PackPin` without a `version`, and works today. **Weight: only for the pin and range preferences.** Not for the execution qualification, which Wayfinder ADR-0007 I-1 carries.

**Gap 5: a derived pack cannot author a removal. CONFIRMED.**
- ADR-0030 d3 decides removal of `open` and `extendable` artefacts. d7 (`docs/adr/0030…:91-95`) leaves "a removal entry and a role lock" to later records.
- `contracts/packs/schemas/policy.schema.json` is closed (`additionalProperties: false`) and has no removal key. C26 is "Ruled, not built" (`rules.md:~349-352`).
- **Weight: low.** It is in Q3's table, but no journey needs it now.

**Gap 6: records disagree on deactivating an `extendable` artefact. CONFIRMED.**
- Two sources forbid it: ADR-0012 d1's table (`docs/adr/0012…:79-92`), and the `MutabilityLevel` javadoc (`domain/MutabilityLevel.java:10-20`).
- Three sources allow it:
  - `DocumentRules.floorRefusal` (`activations/…/DocumentRules.java:425-440`) refuses only locked and required targets (W25);
  - `docs/architecture/logical-model.md:254-266` has no deactivate column, and says deactivation "is not a mutability" operation;
  - ADR-0030 d1 makes deactivation the project's choice.
- Charter marks it ⚠ Unclear (`rules.md:923-926`).
- Q3's table **replaces** ADR-0012's "Deactivate" column with "Remove from derived pack", and names only "deactivating locked artefacts". That is strong evidence for the logical model's reading.
- **Weight: low.** It is a records fix, and the code already behaves the preserving way.

## 2. Design questions

### A. How conflicts are settled once levels are gone

- **A1. Specificity winner plus a level-free settlement.**
  - Winner rule: among the holders of an id, the holder that builds on every other holder (`PackGraph.buildsOn`: `depends_on` ∪ `parent_pack`) wins, subject to C21 over `C∖{w}`. Holders not ordered that way are a contest.
  - Settlement: a contest is settled only by an `overrides` entry from a common dependent of all contestants. If two such entries disagree, the one from the more specific pack prevails. If they come from incomparable packs, the contest is refused (today's `TWO_DISTRIBUTIONS`).
  - Contract: no shape change. Refusal texts are restated, since `NOT_THE_DISTRIBUTION` loses "at the contest's level".
  - Stored model: none.
  - Behaviour changes, to be stated in a changelog fragment, not made silently:
    - same-level dependents go from refused to accepted;
    - unrelated holders at different levels go from accepted to refused.
  - Open Packs: no change today. Core: no change; it consumes the resolution.
  - Fit: this is Q1 literally, and integrity is untouched.
- **A2. As A1, but a bare same-id definition is never an override by itself.**
  - A dependent must also declare an `overrides` entry naming itself; today a contestant may not.
  - It is more explicit and keeps ADR-0048 d9's "specialist packs only add".
  - It breaks every cross-level replacement accepted today (ADR-0053 d6), adds authoring work, and Q1 does not ask for it.
- **A3. Keep the level as the cross-level winner and fix only the within-level case.** Smallest diff, but it contradicts D3 ("a pack is a pack") and keeps `isDistribution`'s level clause. Rejected.
- **A4. An activation-level resolution field.** This is a precedence mechanism in the activation, which is close to what Q1 rules out ("no independent precedence framework"). It would ease the journey strain (D6 in the Wayfinder research): settling selected siblings needs `offering:publish` to author a settling pack. Not now.

**Recommendation: A1.**
- It restates two existing rules, ADR-0053 d6's layer override and ADR-0048's distribution, with dependency in place of level.
- It relies on whole replacement (C18, ADR-0059 D3) only as Charter already does. It does not decide Wayfinder's open KD12/Q8 beyond current behaviour.
- Smallest change, in one pull request:
  - in `LayerMerge`, replace `levelWinners` with the specificity winner; `settledBy`'s level filter on `typeHolders` (`:325`) goes;
  - in `isDistribution`, the level clause becomes "no other common dependent is more specific";
  - in `contests`, group by unordered holders, not by level;
  - restate C15, C17, C29 and C34 and ADR-0048's amendment.
- It retires the level as a winner key, the per-level distribution and, with them, `LEVEL_VIOLATION`'s reason to exist.
- Before landing, check Open Packs for shared ids **by full URN**. Also note the one-time change to the fingerprint and fold order (#823 G4).

### B. Preset precedence and the required-presence floor

- **B1. Specificity winner; the floor is the union of every copy in the closure.**
  - The copy applied is the specificity winner, as in A1. Must-have items are the union over all copies of the id in the closure. In a valid compose those copies form one chain, so this is the same as a union along the chain.
  - Unordered holders stay a refusal (`presetContests`, keyed on `buildsOn`).
  - Contract and stored model: none. Open Packs: none, since preset ids are distinct.
  - Fit with Q3: it keeps required presence as its own lever and keeps "no silent relaxation".
  - Cost: it reverses the A1 operator decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`. A `parent_pack` child at the same level could no longer relax its parent's must-have items.
- **B2. The most specific copy wins whole, including its must-have items.** A dependent can then drop a requirement. That breaks the Decided cross-level union and Q3's "a consumer must not nominally adopt … while … removing" protected guidance. Rejected.
- **B3. Union along `depends_on`, replacement along `parent_pack`.** This keeps both existing behaviours, re-keyed. Without levels, though, a cross-level `parent_pack` child, which is unioned today, gains the power to relax. That is a new loosening. Not recommended.
- **B4. Extend `settle` to preset ids.** This adds a descriptor shape (packs contract and Open Packs schema). Defer it until two unrelated packs really share a preset id.

**Recommendation: B1, with B4 deferred.**
- Retire: `copiesInForceAtEachLevel`, the level key in `mergedPresets` and `presetContests`, and the "per level" wording of C29 and C31.
- Relaxation within a lineage is expressible today in another way: author a convenience preset with no must-have items (ADR-0031, ADR-0042).
- B1 reverses a recorded operator decision, so it is **an escalation, not Charter's call alone**. Charter states B1 as the reading that preserves "no silent relaxation" and asks the Operator to accept retiring A1's same-level relaxation.

### C. How a local modification shows

- **C1. A granular write bumps `pack_version`**, for example a PEP 440 local segment.
  - The write must rewrite the descriptor. Local segments do not order (`requireNewer` javadoc), so a version pin would silently stop matching. Authoring journeys produce version noise.
  - It touches Core's display and Open Packs' release identity. Q2 asks for no version-management framework. Not recommended.
- **C2. Provenance on read, plus a restore path.**
  - Read: `getPack` and `OfferingPack` gain `registeredRevision`, the history's revision for the stored `pack_version` (ADR-0065 D9 already holds it), and/or a derived `modified` flag.
  - Restore: a same-version upload equal to the registered revision is accepted as a restore. This narrows `requireNewer`.
  - Notice: the granular writes return the existing `notices.activationsAffected`.
  - Contract: additive. Stored model: nothing new. Open Packs: none. Core: shows the flag.
  - Fit: Q2's "not misrepresent" is met by honesty, not prevention. Q4 adoption is no longer silent.
- **C3. Pins and recorded definitions carry the revision or digest.**
  - Meaningful only once pins are honoured and revisions retained (gap 4). Without that, every hotfix makes a revision pin `pinNotHeld`.
  - Adds `PackPin.revision`, and Core records a digest (I-1).
- **C4. C2 now, C3 when the pin or range preference is built.**

**Recommendation: C4.**
- C2 is the smallest coherent change, and the one that lets #818 go.
  - `ReadOnlyLevel` can be retired as soon as C2 is released.
  - Keep ADR-0081's read-only-location check: that is storage writability, which is legitimate.
  - Authorisation stays with ADR-0087's `offering:publish`, the Q3 seam.
  - Do not re-home any provenance successor inside `MutabilityCheck` as a mutability level. Three seams stay distinct.
- C3 joins gap 4's work (retained revisions, honoured pins, and a range field reusing the PEP 440 grammar of ADR-0053 d4), when a consumer journey asks for "pin" or "range".
- It retires #773's remaining "immutability" half. The digest-bearing source (option b) survives as C3's input.

### Gaps 5 and 6 (no options needed)

- **Gap 6:** amend ADR-0012 d1 and the `MutabilityLevel` javadoc. Deactivation is the project's activation choice (ADR-0030 d1); locked and required targets refuse it (W25), and `extendable` may be deactivated. Records only; the code already does this.
- **Gap 5:** an additive `removals` entry in `policy.schema.json`, whose canonical shape Open Packs follows. Land it when a journey asks.

## 3. Sequencing

1. **Independent now:** the gap 6 records fix, and C2 (with notice and restore).
2. **#818's `ReadOnlyLevel`:** after C2, not before. Otherwise a version-pinned activation takes in an edit to `foundation` unseen.
3. **A and B land together** as one merge change, since they share the winner function. Before they land:
   - the Operator rules on B1's reversal of A1;
   - Open Packs is checked by full URN.
   Dropping `PackLevel` from composition, `LEVEL_VIOLATION` included, follows A and B and does not precede them.
4. **C3 and gap 4:** after C2, and only when the pin or range preference is commissioned. **Gap 5:** on demand.
5. **rc.7: nothing here gates it or conflicts with it.**
   - rc.7 carries #818's `### Breaking` fragment (`contracts/charter/changes/2026-12-20-built-in-pack-read-only-on-every-write.md`). Retiring it later only lifts a refusal, which consumers see as non-breaking.
   - One sentence of that fragment, "a built-in pack changes only by replacing its files", is narrower than Q2. It is accurate for rc.7. The retiring change's fragment should say it no longer holds.
   - Nothing in rc.7 newly encodes level-winner semantics.
6. **Q5:** not addressed.
