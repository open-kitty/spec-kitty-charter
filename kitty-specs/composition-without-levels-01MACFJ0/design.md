# Design: composition without levels

Mission `composition-without-levels-01MACFJ0`: Keystone step S2, which is rulings A and B, answer 1 (a1) and answer 5 (a5),
landed as one breaking change.

**Status: a design at the plan point.** Its §11 design calls go to the dispatcher and the Architect before tasks.
Nothing here is approved yet. A self-review was done at the plan point (§13).

**Grounded in:**

- Charter `origin/main` `827475117`, and Mission C's branch `feat/pack-modified-since-registered-01MABJMV` (#835,
  `70bd386d2`), read only;
- Wayfinder `d01c443`, which includes the merged #123;
- Open Packs `65469d02`;
- Charter's evaluation, Op `01MABHPG6NFSV28P73QN89GMMH` (`synthesis.md`, `architect-lens.md`, `opposed-lens.md`), and
  the #123 assessment, Op `01MABQMJSB9K1DJXE57D9GGR6V`.

Line numbers are at `827475117` unless stated.

## 1. Decision summary

- **The winner** is the holder that builds on every other holder of the id (`depends_on` ∪ `parent_pack`,
  `PackGraph.buildsOn`), and it remains subject to inherited integrity (C21).
- **Unordered holders are a contest.** Only a settlement entry from a pack that builds on every contestant settles it.
  When two such packs settle it, the one that builds on the other decides. When neither does, the closure is refused.
- **A whole replacement is an explicit `overrides` entry.** It names the artifact, the replaced pack by `pack_id`, and the
  version label it was authored against. A holder that builds on another holder without such an entry is refused.
- **Refusals reuse two codes.** Every new refusal is `pack_sibling_conflict` (the compose refusal) or
  `override_not_permitted` (integrity). No code and no shape is added, and `pack_level_violation` is removed.
- **Presets:**
  - The selection that applies is the copy of the holder that builds on every other holder. Unordered holders are
    refused, and no entry can settle them.
  - The floor is the union of the must-have items of every copy of each preset **the activation applied**. That needs
    a stored fact Charter does not hold today: which presets an activation applied (DC-2).
- **The level orders nothing.** It is taken out of every place that orders or decides by it (§7): the six sites the
  evaluation named, and five more found here. `LayerOverrideSide.level`, `pack_level_violation` and the "`depends_on`
  requires `pack_level`" clause leave the contracts.
- **Both contracts take a `### Breaking` minor.** The behaviour changes for packs users write: an unrelated project
  pack that replaced an org artifact is now refused, and a dependent that redefines an id now needs an entry.
- **Open Packs** holds no shared id, no `overrides` entry and no `parent_pack` (re-verified by full URN). Under the
  recommended calls, its S4 work is the descriptor shape only.
- **The record is a new ADR,** ADR-0094, provisional: its number is chosen when it is written. It separates the
  ruled points (R1 to R8) from Charter's design calls (DC-0 to DC-13).

## 2. The model

```mermaid
flowchart TD
  H["Holders of id u in the closure"] --> M{"One holder builds on<br/>every other?"}
  M -->|yes| W["Winner w"]
  W --> E{"w names each copy it<br/>directly replaces<br/>(replacement entry)?"}
  E -->|no| R1["refuse pack_sibling_conflict<br/>(bare redefinition, a1)"]
  E -->|yes| I{"each replaced copy open<br/>along C minus w? (C21)"}
  I -->|no| R2["refuse override_not_permitted"]
  I -->|yes| OK["w's copy in force"]
  M -->|no| T["Contest: the contestants T are the holders<br/>no other holder builds on"]
  T --> S{"valid settlements: from a pack that<br/>builds on all of T, holds no copy,<br/>names a member of T"}
  S -->|none| R3["refuse pack_sibling_conflict<br/>(declare depends_on, or settle<br/>from a common dependent)"]
  S -->|"settlers S"| SS{"one settler builds on<br/>every other settler? (a5)"}
  SS -->|no| R4["refuse pack_sibling_conflict<br/>(settlers unordered, a5)"]
  SS -->|yes| SI{"integrity of the displaced<br/>copies (DC-5)"}
  SI -->|fails| R2
  SI -->|holds| OK2["the named member's copy in force"]
```

Holding, replacing and settling are three different acts, and each one is explicit:

- **Holding** is having a copy of the id.
- **Replacing** is a holder's own copy wholly substituting the copy of a pack it builds on (Q8: "wholly replacing an
  artefact via an explicit semantic override").
- **Settling** is a pack that builds on every contestant, but holds no copy, choosing one contestant's copy.

Enhancing (`enhances`) and the graph's `overrides` relation between two different ids (C27) are not changed here. They
are already explicit relationships.

**Grounds:**

- **D3:** "A pack is a pack". Levels "must not intrinsically determine … precedence or governance resolution".
- **Q1:** "the most specific applicable dependent definition wins over its dependencies, except where upstream content
  is protected".
- **Ruling A, a1 and a5**, as relayed. Wayfinder's composing-packs reference states them
  (`docs/architecture/domain/knowledge-establishment-and-guidance.md:437-520` at `d01c443`).
- **Q3:** authored integrity (open, extendable, locked) carries protection, not origin.
- **Q8:** three facts are kept apart: the authored-against version, the permitted range and the selected revision.

## 3. The composition algorithm

The algorithm is stated per artifact id `u`, a bare URN. A step `action:M/s` is decided by its mission type `M`, as
today (Q5 of #358, now keyed on dependency). Let `H` be the holders of `u` in closure `C`, and `≤` the builds-on order.
`a ≤ b` means `b` builds on `a` or `b = a`.

1. **Direct replacements (a1).**
   - For every holder `h`, every holder `q < h` that no other holder `r` with `q < r < h` lies between is one `h`
     replaces directly.
   - `h` must declare a replacement entry `{artifact: u, replaces: pid(q), version: v}` for each such `q`.
   - A missing entry is refused `pack_sibling_conflict`, naming `h` and then `q`. The detail says that `h` redefines an
     artifact of a pack it builds on without a replacement entry, and that the fix is to declare one.
   - Naming a holder further down the chain (`q' < q < h`) is allowed and changes nothing (DC-8).
2. **Entry validity.** Each is refused `pack_sibling_conflict`, naming the declaring pack first:
   - a replacement whose declaring pack does not hold `u`;
   - a replacement whose `replaces` names a pack the declarer does not build on, or one that holds no copy of `u`;
   - a settlement whose declaring pack holds `u`. A holder replaces, it does not settle.
   - Within one descriptor, the pair `(artifact, replaces)` is unique. There is at most one settlement per artifact,
     and an artifact never has both forms. These are refused on read, as a second entry on one artifact is today.
3. **The contestants** `T` are the maximal holders, `{h ∈ H | ¬∃h' ∈ H. h < h'}`.
4. **A winner.** If `|T| = 1`, its member `w` builds on every other holder (a finite partial order with one maximal
   element) and is the winner.
   - Every other copy is replaced. Each replacement is judged by C21: `μ_{C∖{w}}(u) = open`, otherwise
     `override_not_permitted`. This is unchanged except that the winner is no longer chosen by level.
5. **A contest.** If `|T| ≥ 2`:
   - **The candidate entries** are the settlements `{artifact: u, member: m, version: v}` with `m ∈ T`, declared by
     any pack of `C`.
   - **Who may settle.** A candidate is valid when its declarer `d` builds on every member of `T`. Such a `d` holds no
     copy: if it did, it would be a holder above `T`.
   - **Refusals** (each `pack_sibling_conflict`, as today's `NOT_THE_DISTRIBUTION` and `NOT_A_CONTESTANT` already
     refuse):
     - a candidate whose declarer does not build on every contestant, naming that declarer first;
     - an entry on `u` whose member is not in `T`.
   - **No valid settler.** The refusal names the contestants. Its detail says to declare `depends_on` between them, or
     to settle the contest from a pack that builds on all of them. This is the opposed lens's teaching point.
   - **a5.** Let `S` be the valid settlers and `S*` its maximal members.
     - If `|S*| = 1`, its entry's member `m` wins.
     - Otherwise the closure is refused, naming the settlers in `S*` first, "until a pack that builds on all of them
       settles it". This applies even when they name the same member (DC-6).
     - A new pack that builds on every settler and declares its own settlement becomes the one maximal settler. That
       is answer 5's "until a common dependent settles it", with no new rule.
   - **Integrity:** DC-5.
6. **Change contests.**
   - Two packs whose artifacts both carry a graph `overrides` edge to `u` (`changes`, C14) contest it only when
     unordered.
   - They are settled by the same entries and rule as in step 5. A settlement there only clears the refusal, as it
     does today.
   - Two ordered changers do not contest. Today they do when they are at one level.
7. **No order breaks a tie.**
   - The answer depends only on `H`, `≤`, the entries and the policies.
   - The closure order keeps a deterministic tie (configured id, §7). It names packs in refusals and lists records. It
     never decides.

**What a settlement is not.** A settlement does not hold content. A pack that wants its own text in force holds a copy
and replaces, with its own entries.

**A settlement whose contest has ended.** When the contestants have since become ordered, the entry settles nothing.
It is not refused, as today, because refusing would break a settler whenever an upstream pack adds a `depends_on`.
S3's notice is where such an entry surfaces (DC-13).

**Records.**

- One `LayerOverride` is kept per copy a winner replaces, as today. A chain `A < B < C` gives two records, both naming
  `C` as the winner.
- A copy displaced by a settlement has no record. The winner's provenance shows the settlement, as DIV-218 states
  today.

### Refusals

| Case | Code | Packs named, in order |
|---|---|---|
| Unordered holders, no valid settlement | `pack_sibling_conflict` | the contestants (stable order, the second first, as today) |
| Bare redefinition: a holder without a replacement entry for a copy it directly replaces | `pack_sibling_conflict` | the redefining holder, then the replaced holder |
| A replacement naming a pack not built on, or not holding the artifact; a replacement by a non-holder | `pack_sibling_conflict` | the declarer, then the named pack |
| A settlement from a pack that does not build on every contestant, or that holds a copy | `pack_sibling_conflict` | the declarer, then the contestants |
| A settlement naming a non-contestant | `pack_sibling_conflict` | the contestants |
| Two or more maximal settlers (a5) | `pack_sibling_conflict` | the maximal settlers, then the contestants |
| Two unordered holders of a preset id | `pack_sibling_conflict` | both holders |
| Replaced copy not `open` along `C ∖ {w}` (C21), or a settlement's displaced copy (DC-5) | `override_not_permitted` | the winner, then the owner of the copy |
| A malformed entry (both `replaces` and `member`, no `version`, a malformed ULID or label) | schema violation, as today for `pack.yaml` (`validation_failed` at registration, `pack_unreadable` on read) | the pack |

Each keeps its existing HTTP status per path: `422` at registration and on activation create or replace, and `500` on a
read of a stored closure that no longer composes, as rules C14, C15 and C21 give today. Every refusal detail drops "at
<level>". The `Settlement.Kind` names become `NO_SETTLEMENT`, `NOT_A_CONTESTANT`, `NOT_A_COMMON_DEPENDENT` and
`SETTLERS_UNORDERED`; the wire is unchanged.

## 4. The packs-contract shape (`pack-descriptor.schema.json`)

**`overrides`.** It is recommended as two entry forms in one list (DC-1). The item becomes:

```json
"items": {
  "title": "Pack Override",
  "description": "An explicit override (ADR-0094). A replacement (replaces) says that this pack's own copy of artifact wholly replaces the copy the named pack holds, a pack this pack builds on. A settlement (member) says which contestant's copy is in force in a contest of holders that none builds on all of, and only a pack that builds on every contestant and holds no copy may declare one. Both name the pack by pack_id and the version label of that pack the entry was authored against.",
  "oneOf": [
    {
      "title": "Replacement",
      "type": "object",
      "additionalProperties": false,
      "required": ["artifact", "replaces", "version"],
      "properties": {
        "artifact": { "type": "string", "minLength": 1, "description": "The bare URN of the artifact this pack holds and replaces." },
        "replaces": { "$ref": "#/$defs/Ulid", "description": "The pack_id of the pack whose copy this pack's copy replaces; a pack this pack builds on over depends_on or parent_pack." },
        "version": { "$ref": "#/$defs/VersionLabel", "description": "The pack_version of the replaced pack this replacement was authored against (Q8). Kept as written; a later selected version does not rewrite it." }
      }
    },
    {
      "title": "Settlement",
      "type": "object",
      "additionalProperties": false,
      "required": ["artifact", "member", "version"],
      "properties": {
        "artifact": { "type": "string", "minLength": 1, "description": "The bare URN of the contested artifact (for a step, its mission type)." },
        "member": { "$ref": "#/$defs/Ulid", "description": "The pack_id of the contestant whose copy is in force." },
        "version": { "$ref": "#/$defs/VersionLabel", "description": "The pack_version of the member this settlement was authored against." }
      }
    }
  ]
}
```

`$defs.VersionLabel` is `{"type": "string", "minLength": 1}`, and it is checked as a PEP 440 version on read, as
`requireNewer` orders versions (DC-9). The list's `uniqueItems` stays. The domain rules of §3 step 2 cover what the
schema cannot express.

**`depends_on` and `pack_level`.**

- Delete the `allOf` that requires `pack_level` when `depends_on` is non-empty (schema `:159-175`), and the sentence
  "A pack that declares a dependency must also declare pack_level" (`:86`, `:57`).
- Under DC-3 (a), `pack_level` stays an optional, descriptive label of where storage places the pack, and decides
  nothing in composition.
- Under DC-4 (b), each `depends_on` item gains a required `authored_against` (`VersionLabel`): the version of that pack
  the depending pack was written against. It is a separate fact from `range` (Q8's three facts).

**`schema_version`.** The const becomes `"2.0"` (DC-12). Its description says what the version declares: the
`overrides` forms, and `depends_on` without `pack_level`. A `"1.0"` descriptor is refused, naming `schema_version`.
There is no reader of the 1.0 shape (canonical model).

**Descriptions retired.**

- The top-level description's "Until #358 … Until #357 …" (`:5`) and the `overrides` description (`:86`) are rewritten.
  They say what the entries mean now.
- The `pack_level` paragraph drops "Required when depends_on is non-empty" and the `pack_level_missing` diagnostic
  sentence. `pack_level_missing` stays as a storage-placement diagnostic under DC-3 (a).

**Classification: packs contract, `### Breaking`.** These change in one minor:

- the `overrides` item shape;
- the `schema_version` const;
- `depends_on.authored_against` (DC-4);
- the composition outcomes.

## 5. The charter-contract shape

| Schema | Change |
|---|---|
| `LayerOverrideSide.yaml` | `level` is removed: `required: [packId]`. The description is "One version of an artifact in a replacement: the configured identifier of the pack that holds it." |
| `LayerOverride.yaml` | Description: "One version of an artifact that the winner replaced whole (ADR-0059 D3, by an explicit replacement, ADR-0094)…". "A later level" and "replaced at two levels" go. The name stays (DC-10). |
| `CharterRefusalCode.yaml` | `pack_level_violation` is removed from the enum (`:323`), the list at `:246` and `x-refusal` (`:660`). The `artifact_required` floor text (`:80-85`, "across the levels", "an earlier level's pack") is rewritten to §6's floor. `pack_sibling_conflict` and `override_not_permitted` get descriptions without level. |
| `ActivationConfig.yaml` | Under DC-2 (a), a new member `presets` (ids, canonical: deduplicated and sorted) holds the presets the activation applied. The description of `packs` drops "two packs of one level". The "Not in the document … applied presets" sentence is replaced. |
| `PackRegistrationNotices.yaml` (as Mission C leaves it) | `floorAdded` and `floorRemoved` describe the floor as "the union of the must-have items of every copy in the closure of each preset an activation applied". The level text goes. |
| `OfferingPack.yaml` `level` | "The first key of the offering's order" goes, since the order is dependency, then configured id. The level is "where storage places the pack; it decides nothing" (DC-3 (a)). |
| Every effective read's `level` member (`EffectiveArtifact.yaml:59` and 17 others) | Description only, under DC-3 (a): "the level of the pack that holds the version in force, a label of where storage places it; it decides nothing". Their `x-derived` rules drop "after the layer merge" level wording. |
| `paths/offering.yaml`, `responses/OfferingUnreadable.yaml`, `_shared/schemas/Problem.yaml` | Any `pack_level_violation` example or mention goes. |

**Classification: charter contract, `### Breaking`.**

- A response member is removed (`LayerOverrideSide.level`), and an enum value is removed (`pack_level_violation`).
  Under DC-2, a stored-document member is added and the floor's meaning changes.
- Composition outcomes change: closures that composed now refuse (§8).
- **Consumer note:** "Regenerate your client. A replaced version carries no level. `pack_level_violation` is no longer
  raised. A closure in which a pack replaced another's artifact without depending on it, or redefined an id without a
  replacement entry, is refused `pack_sibling_conflict`. The floor follows the presets an activation applied."

## 6. Presets

- **The selection.** For a preset id, the copy whose selection applies (W17) is the copy of the holder that builds on
  every other holder (ruling B's refinement, "Dependency order").
  - Two holders that neither builds on the other are refused `pack_sibling_conflict`. This is `presetContests`, keyed
    on `buildsOn` instead of on level and `parent_pack`.
  - Today, unrelated holders at two levels compose, and the project copy wins. After S2 they are refused.
  - No entry settles a preset contest. Presets are not artifacts, and adding one is Charter's call that waits for a
    journey (C-007).
  - A dependent's same-id copy needs no entry under DC-7 (a).
- **The floor.** `Req₀(D, C)` is the union of the must-have items of every copy in `C` of each preset id the activation
  `D` applied. `Req(D, C) = Req₀ ∩ H(C)`, and the unheld items are reported as today.
  - A replaced copy keeps its must-have items. This ends decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`'s relaxation: within a
    `parent_pack` line, the child's copy used to require nothing of what the parent's required.
  - No current pack uses `parent_pack` (Open Packs and example packs, verified).
  - `copiesInForceAtEachLevel` and the per-level union go.
- **What "applied" is, and how Charter knows it (DC-2).**
  - Today the activation document does not record applied presets. ADR-0020 ruling 3 (2026-10-31, `:215`, `:626`)
    left `appliedPresets` out as "provenance only".
  - The floor today is the union over every governing preset in the closure (C31), so it never needed to know.
  - "Applied only" makes the applied set semantic. Charter must hold it, and must not infer it from the selection: a
    preset's items can be selected by hand, and an applied preset's items can be deselected later.
  - **Recommended:** the activation records it. Applying a preset (W17) adds its id to `presets`. A create or replace
    may set the list, and the floor follows the list.
  - **A consequence to confirm.** An organisation's governing preset no longer binds an activation that did not apply
    it. Only a lock binds without application. That follows from the refinement ("availability is not adoption", Q4).
    It must be confirmed with the consequence in view, since Q3 says protections bind "inside the adopted dependency
    closure and established selection".
- **Notices.** The registration and granular-write notices judge `floorAdded` and `floorRemoved` per affected
  activation, by its applied presets. `activationsAffected` lists the activations whose floor changed.

## 7. Every place that orders or decides by level, and its fate

| Site | Today | After S2 |
|---|---|---|
| `LayerMerge.levelWinners` (`LayerMerge.java:294-305`), `attempt` (`:114-128`), `settledBy`'s level filter (`:325`) | Per-level winners, nearest level wins | Deleted; §3's winner and settlement through one function |
| `LayerMerge.mergedPresets`, `copiesInForceAtEachLevel`, `floorOf` (`:170-245`) | Per-level preset winner and union | §6: dependency winner; the floor over applied ids |
| `PackCompositionResolver.contests` (`:836-870`) | Groups contestants by level | §3: the maximal holders |
| `PackCompositionResolver.settle` / `isDistribution` (`:942-1045`) | The distribution pack, with "no pack of the contest's level depends on it" | §3 step 5 and a5; `isDistribution` and the `DISTRIBUTION` text go |
| `PackCompositionResolver.presetContests` (`:1070-1101`) | Same level, not `parent_pack`-related | Unordered by `buildsOn` |
| `LEVEL_VIOLATION`, `levelViolation`, `rank` (`:176`, `:1220`, `:1248`, `:1259-1283`); `RefusalCode.PACK_LEVEL_VIOLATION`; `PackCodes:107`; `RefusalHandler:57`, `:503`; pack-doctor `Problems` | Refuses depending on a pack farther from built-in | Retired |
| `STABLE_ORDER` (`PackCompositionResolver.java:52-54`; C5) | Ties broken by level, then configured id | Ties by configured id (code points) only. Also found here. A one-time change of closure order, fold order and fingerprint (#823 G4) |
| `EdgeIndexRules.forbiddenLayerOverride` (`EdgeIndexRules.java:53-82`) | Message says "at <level>" and "replaced by a later level"; the override comes from the level winner | The gate unchanged (C21); text without level; overrides come from §3, so an unrelated cross-level replacement never reaches it: it is a refused contest |
| `EffectiveReadService.outOfForce` (`EffectiveReadService.java:1078`, `:1098-1103`) | Overriders sorted by winning pack's level, then URN (#439) | URN only |
| `EffectiveSet` `satisfiedBy`, `overriddenBy` and `conditionallyOverriddenBy` order (`EffectiveSet.java:157-161`; resolution model L241) | By winning pack's level, then URN | URN only. Also found here |
| `GraphProjection.OVERRIDE_ORDER` (`GraphProjection.java:40-42`) | (artifact, loser level, loser pack) | (artifact, loser pack) |
| `EffectivePromptQuery.ORDER` (`EffectivePromptQuery.java:56-57`; ADR-0066 d5) | Fragments by level, then pack name, then enhancement id | Closure order of the enhancing pack (dependencies first, ties by configured id), then enhancement id (DC-11). Also found here |
| `PackSetCheck` (`pack-validation/.../set/PackSetCheck.java:47`, `:86`, `:160-167`) | The set check runs only when every pack has a level (`NO_LEVEL`) | Composition no longer needs a level; the precondition and `NO_LEVEL` go. Also found here |
| `LayerOverride.Side` (`LayerOverride.java`), `LayerOverrideSide.level` in the contract (`ClosureViewSession.java:809` maps it) | Carries the level | Carries the pack only |
| `MergedClosure.Winner.level`, `EffectiveHeldWinner`, the effective read `level` members | The winner's level, descriptive | Kept as a descriptive label under DC-3 (a). It decides nothing |
| `StorageRootLocations.java:168` (built-in first in the listing), `:493-523` (level from `pack_level`) | Storage placement and listing | Unchanged: storage, not composition (DC-3 (a)) |

## 8. Behaviour changes for existing packs

| Situation | Before S2 | After S2 |
|---|---|---|
| Dependent and dependency at one level hold one id | Refused: the dependent is a contestant and cannot settle | Dependent wins with a replacement entry; refused without one (a1) |
| Project pack replaces an org pack's `open` artifact, depending on it, no entry | Project copy wins (layer) | Refused (bare redefinition) until it declares a replacement entry |
| **Project pack replaces an org pack's `open` artifact without depending on it** (the evaluation's half of gap 1) | Project copy wins | **Refused** (an unordered contest) until it declares `depends_on` and a replacement, or a common dependent settles it |
| Unrelated packs at different levels hold one id | Nearest level wins | Refused contest |
| Two settlements from packs where one builds on the other | Refused (`TWO_DISTRIBUTIONS` or `NOT_THE_DISTRIBUTION`) | The one that builds on the other wins (a5) |
| A project pack that builds on an org settler (Amendment 2026-11-18's case) | The org pack stays the distribution | Unchanged in effect: the project pack settles nothing unless it declares an entry; if it does, it wins over the org settler (a5) |
| A pack depends on a pack configured farther from built-in | `pack_level_violation` | Accepted |
| `parent_pack` child's preset copy | Replaces the parent's must-haves (relaxation) | The union keeps the parent's must-haves (B) |
| Unrelated packs hold one preset id at different levels | Project copy applies | Refused |
| A governing preset in the closure that the activation never applied | Its must-haves bind | They bind only once applied (DC-2) |
| A settlement displacing a locked contestant copy | Allowed (DIV-219, "recorded, not ruled") | Refused `override_not_permitted` under DC-5 (a) |

**Open Packs** (re-verified at `65469d02` by full URN with
`/tmp/claude-0/s/926661446777/scratchpad/s2-tools/op_urns.py`):

- 19 packs and 747 artifact URNs. None is shared, also when case-folded.
- Eight preset ids, all distinct.
- No descriptor `overrides`, no `parent_pack`, and no graph `overrides` edge. Five `enhances` edges.
- `pack_level`: 12 `org` and 7 `built-in`.

No Open Packs pack changes outcome. **S4** (after the release), filed in `spec-kitty-open-packs` with an
`open-packs#TBD-s4-descriptor` placeholder:

- `schema_version: "2.0"` (DC-12);
- `depends_on[].authored_against` on every dependency (DC-4 (b));
- its own copy of the descriptor schema and its Python checks follow;
- `pack_level` may stay (DC-3 (a)).

**Charter's example packs.** The same script, over `service/packs/src/testFixtures/resources/example-packs`, finds the
two cases the model changes:

- **`routing_catalog:default`** is held by `built-in` and `org-base`, and `org-base` depends on `built-in`. That is a
  bare redefinition today. `org-base` gains `{artifact: routing_catalog:default, replaces: 01ARWG13C000000000000000FG,
  version: "1.0.0"}`.
- **`styleguide:reasons-canvas-writing`** is held by `org-alt`, `org-base` and `project`, and `project` depends on
  both org packs. Today the org contest is settled by `project` and the project copy wins across levels. After S2,
  `project` is the winner and needs replacement entries naming `org-alt` and `org-base`, and its settlement entry has no
  contest left, which is refused (§3 step 2).

So that the examples carry both forms (FR-014), one example pair keeps a real contest settled by a common dependent:

- **Recommended:** `project` stops holding `reasons-canvas-writing` and keeps its settlement naming `org-base`. That
  moves the in-force copy from `project`'s to `org-base`'s, and the scenarios that read it change with it.
- **Alternative:** a new small example pack, which costs a new round-trip subject.

The two graph `overrides` edges (`org-base`, `project`) are C27 relations between different ids and are unchanged.
Every example descriptor takes `schema_version: "2.0"` and the `authored_against` values.

**Fixtures and scenarios**, under "tests and examples carry only the canonical shape":

- Scenario packs that rely on cross-level same-id replacement gain `depends_on` and replacement entries.
- Those that rely on level for a winner are rewritten to state dependency.
- The `pack_level_violation` scenarios are removed with the rule. There is no fixture of the retired code.
- About 19 feature files touch overrides, contests or the level rule (`grep`), and 88 feature files and 91 test
  resources declare `pack_level`. Under DC-3 (a) the declarations stay, and only those that decide something change.
- The new refusal fixtures under `testFixtures/resources/planted/` are:
  - a bare redefinition;
  - a replacement naming a pack not built on;
  - a settlement by a non-common dependent;
  - a settlement by a holder;
  - two unordered settlers;
  - an unordered preset pair;
  - a settlement displacing a locked copy (DC-5);
  - a `"1.0"` descriptor.
- `service/packs/src/test/resources/golden/composition.json` loses its `pack_level_violation` entries.

## 9. Records

**ADR-0094** (provisional number), "Packs compose by dependency, and a whole replacement is an explicit override".
Status: Proposed, and Accepted by the Architect before implementation (C-009). Like ADR-0093, it separates the ruled
points from the design calls.

- **R1 to R8, ruled by the Architect.** R1 to R7 were given on 20 and 21 December in question dialogs in the Custodian
  Lab dispatcher session and relayed by the dispatcher. They are recorded in Wayfinder at `d01c443` (rulings record,
  answers 1 and 5, and §15 of the Keystone page).
  - **R1 (A).** "The winner is the holder that builds on every other holder (depends_on ∪ parent_pack), subject to
    inherited integrity."
  - **R2 (A).** "Unordered holders are a contest settled only by an overrides entry from a common dependent."
    Incomparable holders with no settling entry are refused.
  - **R3 (A, D3).** "No depth or order tie-breaks." Level ordering is removed everywhere, and with it the level rule
    (`pack_level_violation`, ADR-0048 d7).
  - **R4 (B).** "The required-presence floor is the union across the closure". The `parent_pack` relaxation of decision
    `01M6ZCXAJ9MTTF9XJSR89F3NYG` ends and is superseded.
  - **R5 (B, dialog Q5 and Q6, relayed).** "Dependency order; applied only": dependency order decides which copy's
    selection applies, and the union covers only presets the activation applied.
  - **R6 (a1, dialog Q2, relayed).** A whole replacement is an explicit override naming its target and the version it
    was authored against. A bare same-id redefinition is refused, with the same compose refusal as a5 and no new shape.
  - **R7 (a5).** "The settlers are themselves a contest: the one that builds on the other wins; if unordered, the
    composition is refused and surfaced until a common dependent settles it. No new rule."
  - **R8 (dialog Q3, relayed).** The stable id of a named pack is the ULID `pack_id`.
- **DC-0 to DC-13, Charter's design calls.**
  - **DC-0** is already answered, relayed. The authored-against form is a version label (dialog Q4, Charter's call).
    Settling a preset contest through `overrides` waits for a journey.
  - **DC-1 to DC-13** are as §11 decides. They are open review items until the pre-merge review.
- **Supersedes:**
  - ADR-0048 d5 (`parent_pack` is lineage only), d7 (the level rule) and d10 (an id is unique in a compose; now unique
    unless explicitly replaced);
  - its Amendment 2026-11-18 (the derived distribution pack);
  - decision 9's "the distribution pack may settle" (now a common dependent);
  - ADR-0053 d6 (across levels the layer merge applies) and d8 (`pack_level` required with `depends_on`);
  - decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`.
- **Amends:**
  - ADR-0053 d5 (who settles);
  - ADR-0059 decision 3 (the grain stays whole replacement; the mechanism is the explicit entry);
  - ADR-0012 d1 and d8, where they say "replaced by a later level", now "replaced by a dependent's replacement entry";
  - ADR-0066 d5 (fragment order, DC-11);
  - ADR-0020 ruling 3 (applied presets left out, DC-2);
  - ADR-0038 d3, a note that `pack_level` places a pack and decides nothing else (DC-3).
  - The ADR-0053 d6 amendment carries out the 2026-11-18 single-settler amendment's replacement and ADR-0053 d6's
    supersession, which #834's pointer notes announce.
- **Rules** (`docs/architecture/composition-and-activation-rules.md`):
  - In the notation, `L`, merge order, `lv` as a decider and "the level that applies" are removed. `≤` (builds on),
    `ovr(p)` with two forms, and `applied(D)` are added.
  - C5 ties by configured id. C10 is retired.
  - C14 to C17 become the contest, settlement, identity and winner rules of §3. C18 keeps whole replacement, by the
    explicit entry. C21's text drops the level.
  - C29, C31 and C34 become §6. W17 records the application, and E-rules that cite a level are reworded.
  - The status table is updated, and #834's "Noted 2026-12-21" pointers are replaced by the rules.
- **Other records:**
  - `docs/architecture/resolution-model.md`: L91-92, L175, L184 and L241.
  - `docs/architecture/logical-model.md:196`.
  - `docs/architecture/descriptors.md:83`, `:86`.
  - The glossary source `site/.contextive/definitions.yaml`: "Overrides edge" (`:257`) and "Layer override". The
    generated `docs/glossary/charter/README.md` (`:556`, `:644`) is regenerated from it, never edited.
  - `docs/conformance/divergence-register.md` and `divergences.yaml`: DIV-219 is retired (its gap is closed by DC-5),
    and DIV-218 and DIV-225 are reworded.
  - `docs/guides/compose-packs.md`: how to replace and how to settle.
  - Changelog fragments: `contracts/charter/changes/<date>-composition-without-levels.md` (`### Breaking`, with §5's
    consumer note), the packs CHANGELOG's `### Breaking` lines, and a `docs/changelog/` entry.
  - The Keystone page §15: S2 is marked delivered at landing.
- **Wayfinder:** a comment on the composing-packs page's open items ("whether dependency order also decides preset
  precedence", and the applied-only reach), so the Navigator can mark them realized.

## 10. Sequencing and dependencies

```text
C (#835) ──► S1 (retire ReadOnlyLevel + ADR-0065 D3) ──► S2 (this) ──► S3 (Q8 notice) ──► S4 (Open Packs aligns, after release)
                                                         └─ optional, in parallel: D5 relationships Mission, same minor
```

**What S2 relies on from S1.**

1. **No write path refuses by level.**
   - `ReadOnlyLevel` and its wiring are gone: `PackMutabilityPolicy.java:335-343`, `PackRegistrationService.java:429`,
     `PackUninstallService.java:138`, and `MutabilityCheck`'s level case.
   - After S2, no domain rule reads `PackLevel`. S2's records can then say "the level decides nothing" truthfully.
   - Without S1 the level would still gate writes to built-in packs, which contradicts D3 and S2's ADR.
2. **ADR-0065 D3 is superseded.** The built-in pack registers through ordinary registration. A replacement or
   settlement entry names `built-in` by `pack_id` and a version, like any pack.
   - S2 does not depend on how S1 words its fragment. It does depend on S1's fragment and S2's sitting in the same or
     an earlier minor.
3. **S1 leaves `PackLevel` as a placement label only.** S2 keeps it that way (DC-3 (a)).

**What S2 relies on from C (#835).**

- `PackRegistrationNotices` on every write (C's DC4). S2 rewrites only the floor text and the per-activation floor
  judgement.
- `registrationState`. S2 does not use it; S3 will.

**What S3 takes from S2.** The authored-against versions:

- on replacement and settlement entries (R6);
- on `depends_on`, under DC-4 (b).

S3 derives the notice on read from three inputs: the selected upstream version is newer than the authored-against one,
or the upstream pack reads `modified` (C), plus a notice on a new upstream registration. S2 adds no notice. Keying on
the ULID `pack_id` (R8) is what lets S3 compare across a pack's renames.

**D5.** It is independent. It changes `Relationship` slot identity, not composition precedence. If both land in one
minor, their fragments are separate.

## 11. Design calls for the dispatcher and the Architect

Each call lists options and a recommendation. "Architect" marks a call that touches a ruling's scope or a consequence
the Architect should see; the rest are Charter's, listed for the dispatcher.

1. **DC-1, the shape of the explicit entries.**
   - (a) Two forms in the one `overrides` list: `{artifact, replaces, version}` and `{artifact, member, version}` (§4).
   - (b) Two lists, `overrides` for replacements and `settles` for settlements.
   - (c) One form `{artifact, pack, version, as: replace|settle}`.
   - **Recommend (a).** The rulings call both "an overrides entry". Distinct field names make the direction explicit:
     `replaces` names the loser, `member` the winner. (c) reuses one field with two inverse meanings.
2. **DC-2, how "applied" is known (Architect, for the consequence).**
   - (a) The activation records the presets it applied: `ActivationConfig.presets`, written by W17 and editable on
     create or replace. The floor follows it. This amends ADR-0020 ruling 3, whose reason ("provenance only") no longer
     holds.
   - (b) Read "applied" as "held in the adopted closure". That is today's reach without levels, needs no stored fact,
     and is the option the refinement did not choose.
   - (c) Read it as the presets of the activation's root packs. That is inference, and it is rejected.
   - **Recommend (a).** Confirm the consequence: a governing preset no longer binds an activation that did not apply
     it, so only locks bind without application (§6).
   - **Sub-call, existing stored activations:**
     - (i) Absent means none applied. Existing activations lose their preset floor until presets are re-applied,
       stated in `### Breaking`.
     - (ii) A `schemaVersion: 3` upgrade on read seeds `presets` with the closure's governing presets, which keeps
       today's force. It is a reader of the old shape, which the charter's model rule forbids for packs; the v1-to-v2
       upgrade is the activation precedent.
     - **Recommend (i).** It is pre-1.0, no consumer has adopted, and it follows the canonical-model rule. The
       Operator should choose (ii) if any deployment's floors must survive.
3. **DC-3, `pack_level` in the descriptor.**
   - (a) Keep it as an optional, descriptive label of where storage places the pack. It decides nothing, and only the
     `depends_on` requirement is dropped.
   - (b) Remove it from the descriptor now. The configuration root would then serve every pack at org, `project` would
     become unreachable, the read `level` members would mislead, and about 180 fixture and scenario files would change.
   - (c) Retire the level altogether: the descriptor field, every read `level` member and `PackLevel`. That is its own
     breaking change.
   - **Recommend (a)** for S2, with (c) as a separate decision. The cost is that (c), if chosen later, breaks the
     descriptor once more, by removing one optional key.
4. **DC-4, authored-against on `depends_on` (Architect, for Q8's scope).**
   - (a) Only on `overrides` entries now. S3 adds the rest, which breaks the descriptor again.
   - (b) Also a required `authored_against` on each `depends_on` entry. It covers every relationship into that pack
     (graph `overrides` and `enhances` edges, references), so S3 can notice them, and the descriptor breaks once.
   - (c) A version on each graph edge, which breaks the graph-document schema too.
   - **Recommend (b).** Q8: "an artefact that depends on, overrides or enhances material in another pack must identify
     the source pack by stable ID and declare the version on which it depends". The pack-level carrier is the smallest
     one that meets it. Open Packs adds one value per dependency in S4.
5. **DC-5, integrity of a settlement (Architect, for ruling A's "subject to inherited integrity").**
   - (a) A settlement may displace a contestant's copy only when the artifact is `open` along the closure without the
     member and the settler. Otherwise it is `override_not_permitted`, and DIV-219's recorded gap closes.
   - (b) It stays ungated, as today (DIV-219).
   - **Recommend (a).** A settler builds on every contestant, so their locks are protections it adopted (Q3, C22's
     scope).
6. **DC-6, unordered settlers who agree (Architect, a reading of a5).**
   - (a) They are refused like any unordered settlers, as today's `TWO_DISTRIBUTIONS` refuses agreeing distributions.
   - (b) They are accepted when they name one member.
   - **Recommend (a).** Answer 5 makes settlers "themselves a contest", and holders contest whatever their content.
7. **DC-7, presets under a1 (Architect, for a1's reach).**
   - (a) A dependent's same-id preset copy needs no entry. Dependency order decides the selection, and the union floor
     keeps every obligation.
   - (b) a1 applies: `overrides` can name a preset.
   - (c) Same-id preset copies are refused.
   - **Recommend (a).** A preset only suggests a selection (ADR-0030 d2), and ruling B already prevents dropping
     must-haves. (b) adds the preset entry that C-007 defers.
8. **DC-8, which copies a replacement must name.**
   - (a) Each copy it directly replaces. Naming others below is allowed.
   - (b) Every holder it builds on.
   - (c) One entry per artifact, naming any holder.
   - **Recommend (a).** In a chain the author wrote against the copy directly below, and a diamond needs both.
9. **DC-9, checking the authored-against version.**
   - (a) Its form only (a PEP 440 version). How it compares with the selected version is S3's notice, never a
     refusal.
   - (b) Also refuse a label outside the declarer's `depends_on` range.
   - **Recommend (a).** Q8: "The new version is useful information, not automatic evidence of a defect". A range
     mismatch is surfaced by S3, not refused.
10. **DC-10, the name `LayerOverride`.**
    - (a) Keep `LayerOverride`, `layerOverrides` and `LayerOverrideSide`, drop `level` and redefine the descriptions.
    - (b) Rename them to `Replacement` and the like.
    - **Recommend (a).** It is the smallest consumer change, and "layer" reads as "a version laid over another". (b) is
      the more rational name, at a rename's cost across the effective reads.
11. **DC-11, presentation order without level.**
    - The closure order ties by configured id. Prompt fragments follow the enhancing pack's closure order, then the
      enhancement id (amends ADR-0066 d5). Overriders, `satisfiedBy` and `overriddenBy` are ordered by URN.
    - The alternative is pack name.
    - **Recommend as stated.** Dependents' fragments then follow their dependencies' fragments.
12. **DC-12, `schema_version`.**
    - (a) Bump the const to `"2.0"`.
    - (b) Keep `"1.0"` with a changed shape.
    - **Recommend (a).** An old descriptor is then refused naming its version, not a missing field.
13. **DC-13, a settlement whose contest ended.**
    - (a) Ignored, as today.
    - (b) Refused.
    - **Recommend (a).** Refusing it would break a settler whenever an upstream pack adds a `depends_on`. S3 is where it
      surfaces.

## 12. Risks

- **The blast radius of a Breaking composition change.** User-written project packs that relied on level, or on bare
  redefinition, are refused after the release.
  - The refusal names both packs and says what to declare.
  - The fragment states it.
  - No consumer has adopted the service yet (Core aligns through the generated client after 4.0 work; D1).
- **DC-2 is the largest new surface.** It is a stored activation member, and it may meet resistance as a reversal of
  ADR-0020 ruling 3. If the Architect reads "applied" as (b), the activation change drops out and S2 shrinks.
- **Fixture churn.** Hundreds of tests construct `ConfiguredPack(id, PackLevel.X)`; 179 test classes name a level
  constant. Most keep compiling under DC-3 (a). The work is in scenarios whose outcome was level-decided.
- **The one-time closure-order change** (C5 ties) moves fingerprints and fold order (#823 G4). It is stated, not
  hidden.
- **The merge and the compose must agree.** They do today through `settle`, and §3 keeps one function for both.

## 13. Plan-point review (self-review)

**How it was arranged.** No subagent tool was available in this session, so the planner reviewed its own design in two
separate passes, recorded here:

- a **code lens**: every claim about current behaviour, re-read at the cited lines;
- a **dispositions lens**: every rule checked against the ruling texts in Wayfinder `d01c443` and the merged #834 §15.

**Limitations:**

- Planner and reviewer are the same session and the same model, so the review is not independent. It mainly catches
  gaps and misreadings, and cannot catch a shared misconception.
- No code was run.
- The dispatcher will run independent reviews after this.

**Findings and handling:**

| # | Lens | Sev. | Finding | Handling |
|---|---|---|---|---|
| F1 | Dispositions | HIGH | The first draft took "applied" as known. ADR-0020 ruling 3 leaves applied presets out of the activation, and C31 unions every governing preset of the closure, so "applied only" has no stored basis. | Added §6's analysis and DC-2 with its consequence, both escalated. FR-013 states the requirement without choosing the mechanism. |
| F2 | Code | HIGH | The commission's list of level-ordered sites is incomplete. `STABLE_ORDER`'s level rank (C5), `EffectivePromptQuery.ORDER` (ADR-0066 d5), the `satisfiedBy` and `overriddenBy` order, and `PackSetCheck`'s `NO_LEVEL` precondition also order or decide by level. | Added to §7, FR-008 and DC-11. |
| F3 | Code | MEDIUM | Charter's own example packs break under a1. `org-base` bare-redefines `routing_catalog:default`, and `project`'s settlement loses its contest once `project` is the winner. | §8 gives the canonical example changes, and FR-014 asks for both entry forms. |
| F4 | Dispositions | MEDIUM | Ruling A's "subject to inherited integrity" leaves DIV-219's ungated settlement open. | DC-5 (escalated). |
| F5 | Dispositions | MEDIUM | Q8 asks for authored-against on dependencies and enhancements too. Putting it only on `overrides` breaks the descriptor a second time in S3. | DC-4 (escalated). |
| F6 | Code | MEDIUM | A holder declaring a settlement, and a replacement by a non-holder, are new invalid shapes the old code never saw. | §3 step 2 refuses them with the existing code. |
| F7 | Dispositions | LOW | a5's wording leaves agreeing unordered settlers ambiguous. | DC-6. |
| F8 | Code | LOW | `contests(..., changedArtifacts, "change")` also groups by level, which the commission's list does not name. | §3 step 6. |
| F9 | Dispositions | LOW | Removing the field `pack_level` versus its requirement is ambiguous in the commission. | DC-3, with costs. |
| F10 | Code | NIT | The `pack_level_missing` diagnostic would read oddly once composition needs no level. | Kept as a storage-placement diagnostic under DC-3 (a); noted in §4. |
| F11 | Dispositions | LOW | §15 of the Keystone page lists C18 among the rules S2 rewrites, and the first draft's records list and FR-016 omitted it (and C5). | Added to §9 and FR-016. |
| F12 | Code | LOW | `conditionallyOverriddenBy` (`EffectiveSet.java:160`) is ordered by level as well as `satisfiedBy`. | Added to §7. |
| F13 | Code | NIT | `CharterRefusalCode.yaml:80-85` (`artifact_required`) restates the per-level floor. | Added to §5. |
| F14 | Code | LOW | The first draft named `docs/glossary/charter/README.md` as the glossary source. `.markdownlint-cli2.jsonc` shows it is generated from `site/.contextive/definitions.yaml`. | Corrected in §9 and the plan. |

No finding is deferred. The HIGH findings were fixed in the design before commit, and the escalations are in §11.
