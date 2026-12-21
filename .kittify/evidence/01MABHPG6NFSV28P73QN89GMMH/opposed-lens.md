# Keystone Q1–Q4, Charter's six gaps: the opposed lens

Read-only. Charter `origin/main` `c9d2afee8` (worktree `wt-main-ro`); Open Packs `origin/main` `7965ea64`; Wayfinder #120 at `wf-keystone`. Paths below are under `service/packs/src/main/java/ai/speckitty/charter/packs/` unless stated. Nothing was run. This lens shares the model family of the lenses it checks.

## 1. The six gaps, checked

**Gap 1 (same-id override is decided by level).** The gap is real, but Wayfinder states it too narrowly. `LayerMerge.levelWinners` groups holders by `PackLevel` and the nearest level wins (`domain/LayerMerge.java:294-304`). At one level, a dependent that redefines its dependency's id is a contestant. `isDistribution` returns false for any contestant (`domain/PackCompositionResolver.java:1035`), so the dependent can never settle its own contest and is refused (`:846-867`). Wayfinder's "a dependent can't override" is the half it names. It leaves out the other half: across levels, a project pack that does **not** depend on an org pack still replaces that pack's `open` artefact (`domain/rules/EdgeIndexRules.java:53-82` judges integrity only, not dependency). Under Q1 that case becomes an unordered sibling contest and is refused. That changes behaviour for user-authored project packs. Open Packs is unaffected: it declares no `parent_pack` and no `overrides`, and its preset ids are distinct (checked across `packs/*/presets`).

Two further corrections:
- **The settlement rule is already keyed on dependency.** `isDistribution` requires a pack that reaches every contestant over `depends_on`/`parent_pack` (`:1044`). Level appears only in the filter "at the contest's level" (`:1040-1043`). Restating the rule without levels means deleting a filter, not designing a new rule.
- **Level ordering is also used outside the winner function**, which #120 does not list: the overrider order in `EffectiveReadService.java:1100-1102` (#439), `GraphProjection.java:41`, and the `level` on each `LayerOverride` side in the contract (`ClosureViewSession.java:809`). These are ordering residues. They are not domain rules.

**Gap 2 (presets ignore `depends_on`).** Confirmed. Preset contests are judged only along `parent_pack` (`PackCompositionResolver.java:1088-1095`), and no `overrides` entry can settle one (`:1061`). **#120's claim that a union along the chain "keeps today's behaviour" is wrong.** Today's floor has two parts:
- **Across levels:** the floor is a union (`LayerMerge.java:163-168`).
- **Within a level:** the `parent_pack` child's copy *replaces* the parent's, and "a copy a same-level copy replaced requires nothing" (`:191-193`).

A union along the chain therefore keeps the cross-level part and *tightens* `parent_pack` children. No current pack uses `parent_pack`, so nothing breaks, but the record should say "tightens" and not "preserves".

**Gap 3 (a local modification passes as the release).** Confirmed. #120 misses an existing invariant that already covers it. Whole-pack registration enforces "a label never names two contents" (IC-16, ADR-0065 D9): see `PackRegistrationService.java:524-546` and `PackVersionHistory.requireNotReused`. A per-artefact write moves the stored revision but records nothing in the history. The history keeps the revision the label was registered with (`infra/storage/PackCommitStore.java:584-590`). The stored pack then breaks IC-16 in substance, and **Charter already holds the evidence**: the history's (version, revision) pair against the stored revision. Restoring the release fails only because of `requireNewer` (`:536-539`, `:554-566`). `requireNotReused` would let the original pair through. Reachability: `ReadOnlyLevel` blocks writes to built-in packs (`domain/ReadOnlyLevel.java`), so today the gap applies to org and project packs. That includes every Open Packs pack declared `pack_level: org`: go, java, python, qa and others.

**Gap 4 (pins, retained revisions and ranges).** This is not new. ADR-0085 d2 already records "The service as built does not yet honor this" (`docs/adr/0085-…md:112-121`). `pinNotHeld` and `droppedPins` report it. Q4 calls the realisations "candidate" and "implementation considerations, not new architectural commitments". "Always latest" (the version left out of `PackPin`, `contracts/charter/schemas/PackPin.yaml:24-26`) works today. Nothing is owed until a consumer actually picks pin or range.

**Gap 5 (removal by a derived pack).** Real (ADR-0030 d7, `docs/adr/0030-…md`, decision 7). Q3 asks Charter to *preserve* the model, not to complete it. A project can still deactivate the artefact (allowed for `open` and `extendable`). Wait for a journey that needs pack-wide removal.

**Gap 6 (deactivating `extendable`).** This is a stale record, not an open design question. ADR-0012 d1's table refuses deactivating `extendable` (`docs/adr/0012-…md:83-86`). Its "superseded in part by ADR-0030" note covers only removal. ADR-0030 d1 makes deactivation "the project's choice", and permits pack-wide *removal* of `extendable`, which is stronger than deactivation. The code refuses only locked or required targets (`activations/domain/DocumentRules.java:420-440`). The disposition's own table uses ADR-0030's column, and it names only "deactivating locked artefacts". Q3 also says required presence, not integrity, protects presence. Fix: annotate ADR-0012 d1 and keep the code. This is not "Charter's to resolve" as an open question; it is a one-line correction to the record.

## 2. Open questions A, B and C

### A. Settling contests without levels
- **Minimal:**
  - The winner is the holder that reaches every other holder over `buildsOn`.
  - Otherwise, the existing `settle()` applies with the level filter replaced: the settler is a non-contestant that reaches every contestant, and no other such settler builds on it.
  - Two unordered settlers keep the existing `TWO_DISTRIBUTIONS` refusal (`:1000-1005`).
  - `forbiddenLayerOverride` continues to apply integrity unchanged.
  - Make the sibling refusal tell the author to "declare `depends_on`". Pack authors whose packs relied on crossing levels need that hint more than any mechanism.
- **Risks of the obvious answer:**
  - **A hidden precedence framework appears** as soon as anything breaks ties by depth, by distance to the activation, or by closure order. Allow reachability only, never metrics.
  - **Settling a contest inside the activation** looks like a fix for #120's D6 strain, where settling needs the publisher scope. It is a new precedence surface, and it mixes authority over the activation with composition (Q3).
- **Counter-recommendation:** do not drop levels from the winner function on their own. Drop them together with the ordering residues, in one change, so that no presentation order still reads as precedence.

### B. Preset precedence and the floor
- **Minimal:**
  - The floor is a union over every preset copy in the closure. A union is commutative, so **the floor needs no precedence at all**, and there are no level or dependency choices to make.
  - Precedence is needed only for the *applied* copy, which holds the selection suggestions (ADR-0030 d2 calls presets "suggest a selection"). Use A's reachability rule. Refuse unordered holders, which no real pack produces today.
  - Add no settlement entry for presets.
- **Risks of the obvious answer:**
  - "Union along the chain" quietly tightens `parent_pack` (above).
  - The opposite reading, where the more specific copy replaces the floor, lets a dependent drop an upstream requirement. That undoes Q3's "required while remaining extensible", because the only way left to protect presence would be `locked`.
- **Counter-recommendation:** use a closure-wide union for the floor and specificity for the applied copy. Record that this tightens `parent_pack`.

### C. How a local modification shows
- **Minimal:**
  1. **Derive the state on read.** A stored revision that differs from the history's revision for the stored `pack_version` means "modified since registered". Show both values; they are already stored.
  2. **Let `requireNewer` accept an upload whose (version, revision) equals the history entry**, so the release can be restored.

  Pins keep the version label. Pin and range semantics wait for Q4's consumer. ADR-0081 d9 ("for label reuse only") needs an amendment, which is Charter's to make.
- **Risks of each candidate:**
  - **A version bump on every granular write:**
    - The server would rewrite `pack.yaml`, so exported content stops matching what the author wrote.
    - PEP 440 local segments do not order (`:551-552`), and `1.0+local` sorts above `1.0`. That blocks restoring the release even harder.
    - A pinned "1.0" falls into `pinNotHeld` and is dropped at the next write. A hotfix would silently drop pins.
  - **A stored provenance flag:**
    - It is a second state that can drift from content.
    - Named as trust (for example "verified" or "upstream"), it conflates modification with authorisation and with supply-chain verification. Q2 rules out a publication service.
  - **Revision-carrying pins:** with one held revision (gap 4), any write breaks every such pin. They mean nothing before retention exists.
- **Counter-recommendation:** use the derived signal. Charter can truthfully claim "this content is not what was registered under this label". It cannot claim "this is the upstream release": checking a digest against Open Packs (#773) is a publication concern.

**Order with #818.** I agree with #120: retire the built-in write refusal only together with C. Otherwise the foundation pack becomes editable in place with no signal on read.

## 3. Escalate, do not decide in Charter
1. **Settling a contest inside the activation**, if anyone proposes it. It is a precedence surface and an authority question, and Q1 rules out a framework.
2. **Proving a pack is the upstream release** (digest verification against Open Packs). Q2 excludes publication and staging services, so this needs the Architect.
3. **Under B, letting a dependent drop an upstream must-have.** Escalate only if Charter chooses replacement for the floor. The union loosens nothing, so it can be Charter's own choice.

Not escalations: gap 6 (a record fix), gaps 4 and 5 (wait for a consumer), and the behaviour change Q1 makes to cross-level contests between non-dependents (Q1 decides it; teach it through the refusal text).
