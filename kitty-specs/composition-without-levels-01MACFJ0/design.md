# Design: composition without levels

Mission `composition-without-levels-01MACFJ0`: Keystone step S2, which is rulings A and B, answer 1 (a1) and answer 5 (a5),
landed as one breaking change.

**Status: a design at the plan point, revised after two independent reviews (§13).** The Architect and the Operator
ruled on DC-2, DC-5, DC-6, DC-7 and DC-14 on 21 December (§11, Decided by dialog). Charter's own calls go to the
dispatcher. Implementation waits for S1.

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
  `PackGraph.buildsOn`), and it remains subject to inherited integrity (C21). The per-id rules run only over an acyclic
  closure.
- **Unordered holders are a contest.** Only a settlement entry from a pack that builds on every contestant settles it.
  When two such packs settle it, the one that builds on the other decides (a5). When neither does, they pass if they
  agree on the outcome, and the closure is refused only when they disagree (DC-6, Decided).
- **A whole replacement is an explicit `overrides` entry.** It names the artifact, the replaced pack by `pack_id`, and the
  version label it was authored against. A holder that builds on another holder without such an entry is refused.
- **Refusals reuse two codes.** Every new refusal is `pack_sibling_conflict` (the compose refusal) or
  `override_not_permitted` (integrity), and `pack_level_violation` is removed. Using `pack_sibling_conflict` for
  invalid entries is Charter's call (DC-16). The ruling's "no new shape" covers only bare redefinition.
- **Presets:**
  - The copy whose selection applies is the holder that builds on every other holder, and that holder must name each
    copy it directly replaces with an explicit `overrides` entry, as for artifacts (DC-7, Decided). Unordered holders
    are refused, and no entry can settle them.
  - The floor is the union of the must-have items of every governing preset copy in the closure (DC-2, Decided).
    Nothing new is stored, and today's binding is kept.
- **The level decides and orders nothing in composition.** It is taken out of every place that orders or decides by it
  in composition and in the reads (§7): the six sites the evaluation named, and 13 more found by this design and the
  code review. The level stays as a placement label of storage (DC-3), and `pack_level_missing` goes.
  `LayerOverrideSide.level`, `pack_level_violation` and the "`depends_on` requires `pack_level`" clause leave the
  contracts.
- **Both contracts take a `### Breaking` minor.** The behaviour changes for packs users write: an unrelated project
  pack that replaced an org artifact is now refused, and a dependent that redefines an id now needs an entry.
- **Open Packs** holds no shared id, no `overrides` entry and no `parent_pack` (re-verified by full URN). It changes no
  outcome. Under the recommended calls, its S4 work is nothing for the rules and nothing for the descriptor, unless it
  later uses `overrides`.
- **The record is a new ADR,** ADR-0094, provisional: its number is chosen when it is written. It separates the
  ruled points (R1 to R8, each labelled Decided or Relayed, and the five calls Decided by dialog) from Charter's own
  design calls.

## 2. The model

```mermaid
flowchart TD
  P{"Closure acyclic?<br/>(C6, Kahn's pass)"} -->|no| RC["refuse pack_dependency_cycle;<br/>no per-id rule runs"]
  P -->|yes| H["Holders of id u in the closure"]
  H --> M{"One holder builds on<br/>every other?"}
  M -->|yes| W["Winner w"]
  W --> E{"every holder names each copy<br/>it directly replaces<br/>(replacement entry)?"}
  E -->|no| R1["refuse pack_sibling_conflict<br/>(bare redefinition, a1)"]
  E -->|yes| I{"each replaced copy open along<br/>C minus its replacer? (C21)"}
  I -->|no| R2["refuse override_not_permitted"]
  I -->|yes| OK["w's copy in force"]
  M -->|no| T["Contest: the contestants T are the holders<br/>no other holder builds on"]
  T --> S{"valid settlements: from a pack that<br/>builds on all of T, holds no copy,<br/>names a member of T"}
  S -->|none| R3["refuse pack_sibling_conflict<br/>(declare depends_on, or settle from a<br/>common dependent; names entries that did not count)"]
  S -->|"settlers S"| SS{"one maximal settler, or all<br/>maximal settlers agree?<br/>(a5, refined by DC-6)"}
  SS -->|no| R4["refuse pack_sibling_conflict<br/>(unordered settlers disagree)"]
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
are already explicit relationships. Two enhancers of one non-step artifact still do not contest (A14 and C14, as built).
ADR-0048 d9's text that "`enhances` … is refused" between siblings stays superseded by A14; it is noted in ADR-0094.

**Grounds:**

- **D3:** "A pack is a pack". Levels "must not intrinsically determine … precedence or governance resolution".
- **Q1:** "the most specific applicable dependent definition wins over its dependencies, except where upstream content
  is protected".
- **Ruling A, a1 and a5.** Wayfinder's composing-packs reference states them
  (`docs/architecture/domain/knowledge-establishment-and-guidance.md:437-520` at `d01c443`).
- **Q3:** authored integrity (open, extendable, locked) carries protection, not origin.
- **Q8:** three facts are kept apart: the authored-against version, the permitted range and the selected revision.

## 3. The composition algorithm

**Precondition: an acyclic closure.**

- The per-id rules below are defined only over a closure whose `depends_on` ∪ `parent_pack` graph is acyclic.
- Today the compose judges sibling contests before cycles (`PackCompositionResolver.java:405-414`; Kahn's pass
  `:1284-1314`). With a cycle `A ↔ B`, where both and an unrelated `C` hold `u`, `C` would be the only maximal holder
  and "win", and the first refusal would be the contest, not the cycle.
- The compose therefore judges cycles (C6) first. When there is one, it refuses `pack_dependency_cycle` and runs no
  per-id rule. This is a change to the order of refusals only.

The algorithm is stated per artifact id `u`, a bare URN. Let `H` be the holders of `u` in closure `C`, and `<` the strict
builds-on order: `a < b` means `b` builds on `a`. Steps follow their own rule, below.

1. **Direct replacements (a1).**
   - For every holder `h`, every holder `q < h` with no holder `r` such that `q < r < h` is a copy `h` replaces
     directly.
   - `h` must declare a replacement entry `{artifact: u, replaces: pid(q), version: v}` for each such `q`.
   - A missing entry is refused `pack_sibling_conflict`, naming `h` and then `q`. The detail says that `h` redefines an
     artifact of a pack it builds on without a replacement entry, and that the fix is to declare one.
   - Naming a holder further down the chain (`q' < q < h`) is allowed and changes nothing (DC-8).
   - This holds for every holder, not only the winner. A holder below a contest still names the copies it replaces.
2. **Structural entry validity.** Each of these is refused `pack_sibling_conflict` (DC-16), naming the declaring pack
   first:
   - a replacement whose declaring pack does not hold `u`;
   - a replacement whose `replaces` names a pack the declarer does not build on, or one that holds no copy of `u`;
   - a settlement whose declaring pack holds `u`. A holder replaces; it does not settle.
   - Within one descriptor, `(artifact, replaces)`, `(preset, replaces)` and `(artifact, member)` are each unique. An artifact never
     carries both forms from one pack. These are refused on read, as a second entry on one artifact is today.
   - These conditions depend only on the declaring pack and what it builds on, so they cannot be broken by a change in
     another pack.
3. **The contestants** `T` are the maximal holders, `{h ∈ H | ¬∃h' ∈ H. h < h'}`.
4. **A winner.** If `|T| = 1`, its member `w` builds on every other holder (a finite partial order with one maximal
   element) and is the winner.
5. **A contest.** If `|T| ≥ 2`:
   - **The candidates** are the settlements `{artifact: u, member: m, version: v}` with `m ∈ T`.
   - **Who may settle.** A candidate counts when its declarer `d` builds on every member of `T`.
   - **Entries that do not count** are ignored, never refused on their own (DC-13). These are a candidate whose declarer
     does not build on every contestant, and a settlement whose member is not in `T`.
     - Both conditions can change when another pack changes, such as a new unrelated holder joining or an upstream pack
       adding a `depends_on`.
     - When the contest stays unsettled, the refusal names the entries that did not count and why.
     - Today `NOT_THE_DISTRIBUTION` and `NOT_A_CONTESTANT` refuse such entries even beside a valid one. That
       asymmetry goes.
   - **No counting settler.** The closure is refused `pack_sibling_conflict`, naming the contestants. The detail says
     to declare `depends_on` between them, or to settle the contest from a pack that builds on all of them. Under
     DC-5 (Decided) it also says when no settlement could pass integrity (§3 "Integrity").
   - **a5, as refined by DC-6 (Decided).** Let `S` be the counting settlers and `S*` its maximal members.
     - If `|S*| = 1`, its entry's member `m` wins.
     - If `|S*| ≥ 2` and every settler in `S*` **agrees**, their common member `m` wins.
     - Otherwise the closure is refused, naming the disagreeing settlers in `S*` first, "until a pack that builds on all
       of them settles it".
     - **Agree** means: the entries settle the same contest (the same artifact `u`, and the same kind of contest,
       holders or changers) and name the same `member`. Since a closure holds one version of each pack, the same
       member is the same copy at the same selected version, so the outcome is identical.
     - The authored-against `version` need not match (DC-18, Charter's call). It is each settler's own provenance, not
       part of the outcome: refusing two settlers that put the same copy in force because they wrote against different
       versions of it would be a refusal by proxy. S3's notice reads each entry's version on its own.
     - Settlers below a maximal settler do not take part: the maximal settler that builds on them decides over them
       (a5's "the one that builds on the other wins").
     - A pack that builds on every disagreeing settler and declares its own settlement becomes the one maximal settler.
       That is answer 5's "until a common dependent settles it".
6. **Change contests (DC-15).**
   - The packs that change `u` are those whose artifacts carry a graph `overrides` edge to `u` (C14's `changes`).
   - Their contest is separate from the holders' contest. Its contestants `Tc` are the maximal changers, and it exists
     only when `|Tc| ≥ 2`.
   - A settlement `{artifact: u, member: m}` with `m ∈ Tc` counts for the change contest by the same rules as step 5.
     That is why `(artifact, member)`, not `artifact`, is unique in a descriptor: one pack may settle both contests of
     one id with two entries.
   - A settlement of a change contest clears the refusal, as it does today; every applicable edge still applies (C27).
   - Two ordered changers do not contest. Today they do when they are at one level.

**Integrity.**

- **Every replacement** `h replaces q` is judged by C21 over the closure without the replacer: `μ_{C∖{h}}(u) = open`,
  otherwise `override_not_permitted`.
- **In a chain** with a winner, that means each entry of each holder is judged. For example, `B` replacing `A` is judged
  over `C∖{B}`.
- **In a contest settled for `m`:**
  - each contestant's own replacements below it are judged as above, whether or not that contestant wins;
  - each displaced contestant copy is judged under DC-5 (Decided): it may be displaced only when it is `open` along
    the closure without the member and the settler(s).
- **Example.** `A` holds `u`; `B` and `C` build on `A`, hold `u` and replace `A`'s copy; `D` builds on `B` and `C`,
  holds no copy, and settles for `B`.
  - `B`'s and `C`'s replacements of `A` are each judged by C21.
  - `C`'s displaced copy is judged by DC-5.
  - `B`'s copy is in force.

**Records** (`LayerOverride`):

- There is one record per copy not in force that a replacement entry replaced. Its winner side names the copy in force.
  In the example above, there is one record `(winner B, loser A)`.
- A copy displaced by a settlement (`C`'s above) has no record. The winner's provenance shows the settlement, as DIV-218
  states today.
- A chain `A < B < C` with winner `C` gives two records, `(C, A)` and `(C, B)`.

**Steps.**

- A step `action:M/s` is part of its mission type `M` (the Q5 rule of #358, now keyed on dependency).
- **No step entries.** Replacement and settlement entries name `M`, and they cover `M`'s steps. Step 1 asks no entry for
  a step.
- **When `M` has a winner `w`.** The copies of `s` follow the winner rule over the holders of `s`, with `M`'s entries
  standing for the steps.
  - When `w` holds `s`, its copy is in force.
  - When `w` does not hold `s`, the maximal holder of `s` among the packs `w` builds on is in force. This keeps today's
    "a winning `M` keeps the unique steps of the versions it replaced" (A7, DIV-243).
  - For example, `B` replaces `A`'s `M` and does not hold `s`, which `A` holds: `A`'s `s` stays in force as a step of
    `B`'s `M`.
- **When `M` is settled for `m`.**
  - When `m` holds `s`, its copy is in force.
  - Otherwise the maximal holder of `s` among the packs `m` builds on is in force.
  - Otherwise no copy of `s` is in force: `s` was held only on the losing contestants' lines.
- **A step contest no entry settles** reaches the merge and is refused there `pack_sibling_conflict`, as today, because
  the compose leaves steps out of the definition contest.

**No order breaks a tie.**

- The answer depends only on `H`, `<`, the entries and the policies.
- The closure order keeps a deterministic tie (configured id, §7). It only names packs in refusals and orders lists.

### Refusals

| Case | Code | Packs named, in order |
|---|---|---|
| A dependency cycle | `pack_dependency_cycle` (judged first; no per-id rule runs) | as today |
| Unordered holders, no counting settlement | `pack_sibling_conflict` | the contestants (stable order, the second first, as today); the detail names the entries that did not count |
| Bare redefinition: a holder without a replacement entry for a copy it directly replaces | `pack_sibling_conflict` | the redefining holder, then the replaced holder |
| A replacement by a non-holder, or one naming a pack not built on or not holding `u` | `pack_sibling_conflict` (DC-16) | the declarer, then the named pack |
| A settlement declared by a holder of `u` | `pack_sibling_conflict` (DC-16) | the declarer, then the contestants |
| Two or more maximal settlers that do not agree (a5 as refined by DC-6) | `pack_sibling_conflict` | the disagreeing maximal settlers, then the contestants |
| Two unordered holders of a preset id | `pack_sibling_conflict` | both holders |
| A preset holder that builds on another holder of the id without a preset replacement entry naming it (DC-7) | `pack_sibling_conflict` | the redefining holder, then the replaced holder |
| A replaced copy not `open` along `C ∖ {replacer}` (C21), or a displaced copy under DC-5 | `override_not_permitted` | the winner, then the owner of the copy |
| A malformed entry (both `replaces` and `member`, no `version`, a malformed ULID or label) | schema violation, as today for `pack.yaml` (`validation_failed` at registration, `pack_unreadable` on read) | the pack |

Each keeps its existing HTTP status per path: `422` at registration and on activation create or replace, and `500` on a
read of a stored closure that no longer composes, as rules C14, C15 and C21 give today.

- Every refusal detail drops "at <level>".
- The `Settlement.Kind` names become `NO_SETTLEMENT` and `SETTLERS_UNORDERED`. `NOT_THE_DISTRIBUTION` and
  `NOT_A_CONTESTANT` go: those entries no longer refuse alone.
- The wire is unchanged.

## 4. The packs-contract shape (`pack-descriptor.schema.json`)

**`overrides`.** It is recommended as two entry forms in one list (DC-1). The item becomes:

```json
"items": {
  "title": "Pack Override",
  "description": "An explicit override (ADR-0094). A replacement (replaces) says that this pack's own copy of artifact wholly replaces the copy the named pack holds, a pack this pack builds on. A settlement (member) says which contestant's copy is in force in a contest of holders, or of packs that change the artifact, that none builds on all of; it counts only when this pack builds on every contestant and holds no copy. Both name the pack by pack_id and the version label of that pack the entry was authored against.",
  "oneOf": [
    {
      "title": "Replacement",
      "type": "object",
      "additionalProperties": false,
      "required": ["artifact", "replaces", "version"],
      "properties": {
        "artifact": { "type": "string", "minLength": 1, "description": "The bare URN of the artifact this pack holds and replaces (for a mission type, its steps too)." },
        "replaces": { "$ref": "#/$defs/Ulid", "description": "The pack_id of the pack whose copy this pack's copy replaces; a pack this pack builds on over depends_on or parent_pack." },
        "version": { "$ref": "#/$defs/VersionLabel", "description": "The pack_version of the replaced pack this replacement was authored against (Q8). Kept as written; a later selected version does not rewrite it." }
      }
    },
    {
      "title": "Preset replacement",
      "type": "object",
      "additionalProperties": false,
      "required": ["preset", "replaces", "version"],
      "properties": {
        "preset": { "type": "string", "minLength": 1, "description": "The id of a preset this pack holds whose selection replaces the named pack's copy; the must-have items of both copies stay on the floor (ruling B)." },
        "replaces": { "$ref": "#/$defs/Ulid", "description": "The pack_id of the pack, one this pack builds on, whose copy of the preset this pack's copy replaces." },
        "version": { "$ref": "#/$defs/VersionLabel", "description": "The pack_version of the replaced pack this replacement was authored against." }
      }
    },
    {
      "title": "Settlement",
      "type": "object",
      "additionalProperties": false,
      "required": ["artifact", "member", "version"],
      "properties": {
        "artifact": { "type": "string", "minLength": 1, "description": "The bare URN of the contested artifact (for a step, its mission type)." },
        "member": { "$ref": "#/$defs/Ulid", "description": "The pack_id of the contestant whose copy (or change) is in force." },
        "version": { "$ref": "#/$defs/VersionLabel", "description": "The pack_version of the member this settlement was authored against." }
      }
    }
  ]
}
```

The preset form uses a `preset` key, not `artifact`, because a preset has no URN (`Pre(p)` stands apart from `holds`)
(DC-17). There is no preset settlement form (C-007).

`$defs.VersionLabel` is `{"type": "string", "minLength": 1}`, and it is checked as a PEP 440 version on read, as
`requireNewer` orders versions (DC-9). The list's `uniqueItems` stays. The domain rules of §3 step 2 cover what the
schema cannot express.

**`depends_on` and `pack_level`.**

- Delete the `allOf` that requires `pack_level` when `depends_on` is non-empty (`:159-175`), and the sentence "A pack
  that declares a dependency must also declare pack_level" (`:86`, `:57`).
- `depends_on` gains nothing in S2 (DC-4 (a)). Whether, and at what grain, other relationships carry an authored-against
  version is S3's design, under a8.

**`pack_level`: what it is for.** It is kept as an optional label of where storage places the pack (DC-3 (a)), and it
decides nothing in composition. Its remaining purpose is placement:

- the configuration root serves a pack at the level its `pack_level` names, or at org without one
  (`StorageRootLocations.java:509-523`);
- a replace may not change it (`PackRegistrationService.java:464-467`);
- an org pack is its fragment (`OrgFragmentRules.java:37-46`);
- `PACK_LEVEL_MISMATCH` (`LevelRules`) keeps a declared placement and a configured one consistent;
- the reads' `level` members report it.

The `pack_level_missing` diagnostic goes. Once the level decides nothing in composition, a missing label is no defect,
and the diagnostic's own text ("required once the deprecation window closes") would be false. The planted core verdict
`planted/core-verdicts.json:1181-1213` is kept as the record of Core's verdict. Its parity expectation records the
deliberate difference, and a divergence entry is added. DC-3 (c), retiring the label everywhere, is a recorded
follow-up (§9).

**`schema_version` (DC-12).** It is not required (`:154-158`). An unversioned descriptor is "the legacy shape" (`:8-9`;
`PackDescriptor.java:23`, `:79`), which only selects ADR-0066's slot behaviour.

- **Recommended (b):** S2 leaves `schema_version` as it is.
- **Why this keeps no reader of an old S2 shape beside the new one:**
  - an old `overrides` entry `{artifact, member}` has no `version`, and the closed schema refuses it whether or not the
    descriptor is versioned;
  - the dropped `pack_level` requirement needs no reader at all.
- **The unversioned path is not S2's.** It predates S2, as ADR-0066's legacy slot rule. Retiring it is recorded as a
  follow-up (§9).
- **The cost of (b):** `schema_version` does not mark S2's shape. Validity is the signal.
- **The cost of (a)**, requiring `"2.0"`:
  - 574 of 582 scenario `pack.yaml` blocks and 83 of 91 test-resource `pack.yaml` files are unversioned (code review
    count), plus the example packs and 19 Open Packs packs, 9 of which are unversioned;
  - and it retires ADR-0066's legacy slot behaviour, which changes behaviour.

**Descriptions retired.**

- The top-level description's "Until #358 … Until #357 …" (`:5`) and the `overrides` description (`:86`) are rewritten.
  They say what the entries mean now.
- The `pack_level` paragraph drops "Required when depends_on is non-empty" and the `pack_level_missing` sentence. It
  states placement as its only purpose.

**Classification: packs contract, `### Breaking`.** The `overrides` item shape changes, and so do the composition
outcomes.

## 5. The charter-contract shape

| Schema or page | Change |
|---|---|
| `LayerOverrideSide.yaml` | `level` is removed: `required: [packId]`. The description is "One version of an artifact in a replacement: the configured identifier of the pack that holds it." |
| `LayerOverride.yaml` | Description: "One version of an artifact that an explicit replacement replaced whole (ADR-0059 D3 for the grain, ADR-0094)…". "A later level" and "replaced at two levels" go. Its name is DC-10. |
| `examples/EffectiveGraph.layer-override.yaml:35`, `:38` | The `level` members go |
| `CharterRefusalCode.yaml` | `pack_level_violation` is removed from the enum (`:323`), the compose list (`:246`) and `x-refusal` (`:660`). The `artifact_required` floor text (`:80-85`) is rewritten to §6's floor. `pack_sibling_conflict` and `override_not_permitted` get descriptions without level. |
| `ActivationConfig.yaml` | No new member (DC-2, Decided). The description of `packs` drops "two packs of one level". |
| `PackRegistrationNotices.yaml` (as Mission C leaves it) | `floorAdded` and `floorRemoved` describe §6's floor. The level text goes. |
| `OfferingPack.yaml` `level` | "The first key of the offering's order" goes, since the order is dependency, then configured id. The level is "where storage places the pack; it decides nothing in composition". |
| Every effective read's `level` member (`EffectiveArtifact.yaml:59` and 17 others) | Description only: "the level of the pack that holds the version in force, a placement label; it decides nothing in composition". `x-derived` drops "after the layer merge". |
| `paths/offering.yaml`, `responses/OfferingUnreadable.yaml`, `_shared/schemas/Problem.yaml` | Any `pack_level_violation` example or mention goes. |
| Docs naming `pack_level_violation` | `docs/development/http-status-codes.md`, `docs/api/service-contract.md`, `docs/guides/compose-packs.md`, and the glossary source `site/.contextive/definitions.yaml`, from which `docs/glossary/governance/README.md` is regenerated. `docs/architecture/pack-registration-distribution.md` too, if it names it at implementation time. |

**Classification: charter contract, `### Breaking`.**

- A response member is removed (`LayerOverrideSide.level`), and an enum value is removed (`pack_level_violation`).
- Composition outcomes change: closures that composed now refuse (§8).
- **Consumer note:** "Regenerate your client. A replaced version carries no level. `pack_level_violation` is no longer
  raised. A closure in which a pack replaced another's artifact without depending on it, or redefined an id without a
  replacement entry, is refused `pack_sibling_conflict`. So is a dependent's copy of a preset without a preset
  replacement entry. Unordered settlers that agree now pass. Environment marks name overriders in dependency order,
  then URN."

## 6. Presets

**The selection (R5's "Dependency order", with DC-7 Decided: "Require an entry").**

- For a preset id `π`, the holders are the packs whose `Pre(p)` holds a copy of `π`. The same builds-on order applies.
- **Explicit entry.** A holder `h` that builds on another holder `q` of `π` must declare a preset replacement entry
  `{preset: π, replaces: pid(q), version: v}` for each copy it directly replaces (the DC-8 rule, as for artifacts).
  Without it, the closure is refused `pack_sibling_conflict`, naming `h` and then `q`. The detail says that `h` redefines
  a preset of a pack it builds on without a preset replacement entry.
- **The copy whose selection applies** (W17) is the copy of the holder that builds on every other holder, once every
  required entry is present.
- **Unordered holders** are refused `pack_sibling_conflict`. This is `presetContests`, keyed on `buildsOn` instead of on
  level and `parent_pack`. No entry settles a preset contest (C-007: Charter's call, waiting for a journey).
- **No integrity gate.** A preset has no mutability level (the policy file names artifacts and kinds), and the floor
  keeps every obligation, so a preset replacement is judged by nothing like C21.
- `ClosureQueries.winningPresets` (`:477-491`) picks "the last holder in merge order" today, for W17
  (`ActivationPresetService:22`, `ClosureView:78`). It becomes the dependency winner, gated by the entries.

**Reconciling DC-7 with ruling B.**

- **What the rulings say:**
  - Ruling B as recorded in Wayfinder (`architect-rulings-2026-12-21-keystone-gaps.md`): "The required-presence floor
    is the union across the closure." It says nothing about which copy's selection applies.
  - Its relayed refinement (dialog Q5): "dependency order decides which copy's selection applies".
- **The reconciliation.** Dependency order still decides: the copy that applies is always the one of the holder that
  builds on every other. The entry does not choose a different copy and does not break a tie. It is a precondition that
  makes the replacement intended and traceable, exactly as a1 stands beside ruling A for artifacts. Ruling A names the
  winner, and a1 requires the winner's replacement to be explicit.
- **The floor is untouched.** A preset replacement replaces the selection only. Both copies' must-have items stay on
  the floor (R4), so this is not a whole replacement in a1's sense; the entry form says so.
- **No contradiction found.** Neither ruling B's recorded text nor the relayed refinement says that dependency order
  alone suffices, or that no entry may be required. Two places should still be checked by Cloud Kitty, not assumed (the
  Wayfinder note, §9):
  - Wayfinder `d01c443` lists "whether dependency order also decides preset precedence" as open. DC-7 and R5 now answer
    it together.
  - The #123 assessment's option (i) for dialog Q5 read "unordered ones refused unless an `overrides` entry settles
    them", with settlement deferred. That concerns settling unordered holders, which stays out (C-007), not ordered
    holders, which DC-7 governs.

**The floor (DC-2 Decided: "(b) Every governing copy in closure").**

- `Req₀(C)` is the union of the must-have items of every governing copy of every preset id held in `C`, with no level.
  `Req(C) = Req₀(C) ∩ H(C)`, and the unheld items are reported as today. The floor stays per closure.
- A replaced copy keeps its must-have items. This ends decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`'s relaxation, under which
  a `parent_pack` child's copy required nothing of what the parent's required (R4). No current pack uses `parent_pack`
  (Open Packs and example packs, verified).
- Nothing new is stored. `ActivationConfig` does not change, and ADR-0020 ruling 3 stands. The floor sites keep their
  per-closure shape and lose only the level: `ClosureSnapshot:20`, `:296`; `InForceResolution:182`;
  `DocumentRules:425-449`; `ActivationExclusionService:111-116`; `ClosureImpactCheck:80`; `ClosureView.floor`
  (`ClosureQueries:358`).
- `copiesInForceAtEachLevel` and the per-level union go.
- This supersedes the relayed "applied only" half of R5 (§9). Wayfinder still lists that reach as open; the Wayfinder
  note flags it for Cloud Kitty.

**Notices.** The registration and granular-write notices judge `floorAdded` and `floorRemoved` by this floor, per
closure as today, without levels.

## 7. Every place that orders or decides by level, and its fate

The rows marked "also found" were not in the commission's list: (D) found by this design, (R) found by the code review.

| Site | Today | After S2 |
|---|---|---|
| `LayerMerge.levelWinners` (`LayerMerge.java:294-305`), `attempt` (`:101-128`), `settledBy`'s level filter (`:321-325`) | Per-level winners, nearest level wins | Deleted; §3's winner and settlement through one function |
| `LayerMerge.mergedPresets`, `copiesInForceAtEachLevel`, `floorOf` (`:170-245`) | Per-level preset winner and union | §6 |
| `PackCompositionResolver.contests` (`:836-870`) | Groups contestants by level | §3: maximal holders and changers |
| `PackCompositionResolver.settle` / `isDistribution` (`:942-1045`) | The distribution pack, with "no pack of the contest's level depends on it" | §3 step 5 and a5 |
| `PackCompositionResolver.presetContests` (`:1070-1101`) | Same level, not `parent_pack`-related | Unordered by `buildsOn` |
| `PackCompositionResolver.compose` order (`:405-414`) (R) | Contests judged before cycles | Cycles first; no per-id rule over a cyclic closure |
| `LEVEL_VIOLATION`, `levelViolation`, `rank` (`:176`, `:1220`, `:1248`, `:1259-1283`); `RefusalCode.PACK_LEVEL_VIOLATION`; `PackCodes:107`; `RefusalHandler:57`, `:503`; pack-doctor `Problems` | Refuses depending on a pack farther from built-in | Retired |
| `STABLE_ORDER` (`PackCompositionResolver.java:52-54`; C5) (D) | Ties broken by level, then configured id | Configured id only; a one-time change of closure order and fold order |
| `ClosureQueries.closureFingerprint` (`:323-324`) (R) | Digests each pack's level | Drops the level; with the order change, a one-time fingerprint change (#823 G4) |
| `ClosureQueries.winningPresets` (`:477-491`) and `ClosureView.floor` (`:358`) (R) | The last holder in merge order; the per-closure floor | §6 |
| `EdgeIndexRules.forbiddenLayerOverride` (`EdgeIndexRules.java:53-82`) | Message "at <level>", "replaced by a later level"; overrides come from the level winner | The gate is unchanged (C21); the text is without level; the replacements come from §3 |
| `InForceResolution.inRuledOrder` (`:532-542`, used at `:424`, `:528`, `:635`) (R) | Overriders ordered by winning pack's level, then URN (#439); `EnvironmentMarking.judge` (`:128-131`, `:146`) takes the **first** applicable or undetermined overrider, so the order **decides** which overrider a mark names | Dependency order (an overrider of a pack built on comes first), then URN (DC-14, Decided; amends #439) |
| `EffectiveReadService.outOfForce` (`:1078`, `:1098-1103`) | The same ruled order | DC-14's order |
| `EffectiveSet` `satisfiedBy` and `conditionallyOverriddenBy` (`EffectiveSet.java:157-161`; resolution model L241) (D) | The same ruled order | DC-14's order for `conditionallyOverriddenBy` (it feeds the marks); `satisfiedBy` and `overriddenBy` are listings, by URN |
| `EffectiveReadMapper:537-540` (R) | Maps the level into the read | Follows the contract (§5) |
| `GraphProjection.OVERRIDE_ORDER` (`GraphProjection.java:40-42`) | (artifact, loser level, loser pack) | (artifact, loser pack) |
| `EffectivePromptQuery.ORDER` (`:56-57`; ADR-0066 d5) (D) | Fragments by level, then pack name, then enhancement id | DC-11 |
| `PackSetCheck` (`:47`, `:86`, `:160-167`) (D) | The set check runs only when every pack has a level (`NO_LEVEL`) | The precondition and `NO_LEVEL` go |
| `LayerOverride.Side`; `MergedSnapshot.LayerOverride.Side.level` (`MergedSnapshot.java:113`); `ClosureViewSession.java:809` (R) | Carries the level | Carries the pack only |
| `WireTokenParityTest:257-260` (R) | Pins the level on the wire | Follows the contract |
| `MergedClosure.Winner.level`, `EffectiveHeldWinner`, the effective read `level` members | The winner's level, descriptive | Kept as a placement label (DC-3 (a)) |
| `StorageRootLocations.java:168`, `:509-523`; `PackRegistrationService.java:464-467`; `OrgFragmentRules:37-46`; `LevelRules` | Storage placement and its checks | Unchanged: placement, not composition. `PACK_LEVEL_MISSING` goes (§4) |

## 8. Behaviour changes for existing packs

| Situation | Before S2 | After S2 |
|---|---|---|
| Dependent and dependency at one level hold one id | Refused: the dependent is a contestant and cannot settle | Dependent wins with a replacement entry; refused without one (a1) |
| Project pack replaces an org pack's `open` artifact, depending on it, no entry | Project copy wins (layer) | Refused (bare redefinition) until it declares a replacement entry |
| **Project pack replaces an org pack's `open` artifact without depending on it** (the evaluation's half of gap 1) | Project copy wins | **Refused** (an unordered contest) until it declares `depends_on` and a replacement, or a common dependent settles it |
| Unrelated packs at different levels hold one id (for example `layer-merge.feature:26-87`) | Nearest level wins | Refused contest |
| Two settlements from packs where one builds on the other | Refused (`TWO_DISTRIBUTIONS` or `NOT_THE_DISTRIBUTION`) | The one that builds on the other wins (a5) |
| A settlement entry that does not count beside one that does | Refused (`NOT_THE_DISTRIBUTION`) | Ignored; named only if the contest stays unsettled (DC-13) |
| A pack depends on a pack configured farther from built-in | `pack_level_violation` | Accepted |
| A cycle beside a same-id contest | `pack_sibling_conflict` listed before the cycle | `pack_dependency_cycle` only |
| `parent_pack` child's preset copy | Replaces the parent's must-haves (relaxation) | The union keeps the parent's must-haves (B) |
| Unrelated packs hold one preset id at different levels | Project copy applies | Refused |
| A settlement displacing an extendable or locked contestant copy | Allowed (DIV-219, "recorded, not ruled") | Refused `override_not_permitted` (DC-5, Decided). `extendable` is the built-in default (ADR-0012 d5), so this can make many contests unsettleable; the refusal says so (§11) |
| Two unordered settlers that name the same member | Refused (`TWO_DISTRIBUTIONS`) | Accepted: they agree (DC-6, Decided) |
| A dependent holds its own copy of a preset id its dependency holds | Its copy applies (by level, or as a `parent_pack` child) | Its copy applies only with a preset replacement entry; refused without one (DC-7, Decided) |
| Marks naming an overrider where overriders sit at different levels | The nearest-built-in overrider is named | Related packs: unchanged in effect (the overrider of the pack built on is first). Unrelated packs: by URN (DC-14, Decided) |
| A governing preset in the closure that the activation never applied | Its must-haves bind | Unchanged: they bind (DC-2, Decided) |

**Open Packs** (re-verified at `65469d02` by full URN with
`/tmp/claude-0/s/926661446777/scratchpad/s2-tools/op_urns.py`):

- 19 packs and 747 artifact URNs. None is shared, also when case-folded.
- Eight preset ids, all distinct.
- No descriptor `overrides`, no `parent_pack`, and no graph `overrides` edge. Five `enhances` edges.
- `pack_level`: 12 `org` and 7 `built-in`. 10 packs declare `schema_version`.

No Open Packs pack changes outcome. **S4**, after the release, is filed in `spec-kitty-open-packs` with an
`open-packs#TBD-s4-descriptor` placeholder. It is only:

- its own copy of the descriptor schema and its Python checks follow the new `overrides` forms;
- it may keep `pack_level` (DC-3 (a)).

No Open Packs descriptor changes unless it starts to use `overrides`.

**Charter's example packs.** The same script, over `service/packs/src/testFixtures/resources/example-packs`, finds the
two cases the model changes:

- **`routing_catalog:default`** is held by `built-in` and `org-base`, and `org-base` depends on `built-in`. That is a
  bare redefinition. `org-base` gains `{artifact: routing_catalog:default, replaces: 01ARWG13C000000000000000FG,
  version: "1.0.0"}`.
- **`styleguide:reasons-canvas-writing`** is held by `org-alt`, `org-base` and `project`, and `project` depends on
  both org packs. Today the org contest is settled by `project`, and the project copy wins across levels. After S2,
  `project` is the winner and needs replacement entries naming `org-alt` and `org-base`. Its settlement entry is then a
  settlement by a holder, which is refused (§3 step 2).

So that the examples carry both forms (FR-014), one example pair keeps a real contest settled by a common dependent:

- **Recommended:** `project` stops holding `reasons-canvas-writing` and keeps its settlement naming `org-base`. That
  moves the in-force copy to `org-base`'s, and the scenarios that read it change with it.
- **Alternative:** a new small example pack, which costs a new round-trip subject.

The two graph `overrides` edges are C27 relations between different ids and are unchanged.

**Fixtures and scenarios**, under "tests and examples carry only the canonical shape":

- Scenario packs that rely on a level for a winner, or on bare same-id replacement, are rewritten to state `depends_on`
  and entries. Where the scenario's subject is an unrelated contest, it now expects the refusal: for example
  `layer-merge.feature:26-87`.
- About 19 feature files touch overrides, contests or the level rule.
- **Same-id preset copies (DC-7).** 7 scenarios in 5 feature files hold one preset id in two packs:
  `activation-register.feature` (`aaa-child`/`zzz-parent`), `activation-presets.feature` (`shared`/`main`),
  `layer-merge.feature` (two: `house`/`core`, `aaa-child`/`zzz-parent`) and `composition.feature` (three: `left`/`right`,
  `parent`/`child`, `house`/`team`).
  - Where one holder builds on the other, the dependent gains a preset replacement entry.
  - Where they are unrelated (for example `left`/`right`), the scenario stays a refused contest.
  - The unit tests of the preset winner and floor (`LayerMerge`, `presetContests`, `ClosureQueries` and
    `CompositionGoldenTest`, about 5 classes of the 20 that build presets) gain entries too.
  - The example packs and Open Packs hold no same-id preset copy (preset ids distinct), so they need none.
- The 29 feature files with 135 `depends_on` entries need no change under DC-4 (a). Under DC-4 (b) they would each need
  `authored_against`.
- 88 feature files, 91 test resources and 71 Java test files declare or construct a level. They keep it under DC-3 (a).
  DC-3 (b) would change about 250 files.
- The `pack_level_violation` scenarios and `golden/composition.json` entries are removed with the rule. There is no
  fixture of the retired code.
- The `PACK_LEVEL_MISSING` plant in `planted/core-verdicts.json` is kept (§4).
- The new refusal fixtures under `testFixtures/resources/planted/` are:
  - a bare redefinition;
  - a replacement naming a pack not built on;
  - a settlement by a holder;
  - an unordered preset pair;
  - a settlement displacing an extendable copy (DC-5);
  - a dependent's same-id preset copy without a preset replacement entry (DC-7);
  - two unordered settlers that disagree, beside a passing twin in which they agree (DC-6);
  - a cycle beside a contest;
  - an old `{artifact, member}` entry with no `version`.

## 9. Records

**ADR-0094** (provisional number), "Packs compose by dependency, and a whole replacement is an explicit override".
Status: Proposed, and Accepted by the Architect before implementation (C-009). Like ADR-0093, it separates the ruled
points from the design calls. Each ruled point is labelled with its provenance, as the Keystone page §15 does:

- **Decided (Wayfinder):** recorded in Wayfinder at `d01c443`, in the rulings record or the Architect's answers.
- **Relayed:** a dialog answer in the Custodian Lab dispatcher session, relayed by the dispatcher, and not yet recorded
  in Wayfinder.

The R-points:

- **R1 (A, Decided).** "The winner is the holder that builds on every other holder (depends_on ∪ parent_pack), subject
  to inherited integrity."
- **R2 (A, Decided).** "Unordered holders are a contest settled only by an overrides entry from a common dependent."
- **R3 (A and D3, Decided).** "No depth or order tie-breaks." The level decides nothing.
- **R4 (B, Decided).** "The required-presence floor is the union across the closure." The `parent_pack` relaxation of
  decision `01M6ZCXAJ9MTTF9XJSR89F3NYG` ends.
- **R5 (B refinement, dialog Q5 and Q6, Relayed).** "Dependency order; applied only." Its "applied only" half is
  **superseded by DC-2** (below). Its "Dependency order" half stands, with DC-7's entry.
- **R6 (a1).**
  - Decided: "A whole replacement must be an explicit override naming its target and authored-against version". The
    Wayfinder text continues: "refused or surfaced".
  - Relayed (dialog Q2): "refused", "with the same compose refusal as a5", "no new shape".
- **R7 (a5, Decided).** "The settlers are themselves a contest: the one that builds on the other wins; if unordered, the
  composition is refused and surfaced until a common dependent settles it. No new rule." **Refined by DC-6**:
  unordered settlers that agree pass.
- **R8 (dialog Q3, Relayed).** The stable id of a named pack is the ULID `pack_id`.

**Decided by dialog** (21 December 2026, question dialogs in the Custodian Lab dispatcher session, relayed by the
dispatcher; Decision Moments in `decisions/`):

- **DC-2 (Architect and Operator):** "(b) Every governing copy in closure". The floor is the union of every governing
  preset copy in the closure. Nothing new is stored, and today's binding is kept. It supersedes R5's "applied only".
  ADR-0020 ruling 3 stands. (`01MACH4SE3GPP2PHC0YKRDZMTF`)
- **DC-5 (Architect):** "(a) Only an 'open' copy". A settlement may displace only an open copy. DIV-219 retires.
  (`01MACH4XVFY0CDDYH8K8KPDPG9`)
- **DC-6 (Architect):** "Accept when they agree". Unordered settlers that agree on the outcome pass; only disagreement
  refuses. It refines a5 (R7). (`01MACH51Z8X8V7A4QRN40Q0X0C`)
- **DC-7 (Architect):** "Require an entry". A dependent's same-id preset copy needs an explicit `overrides` entry, as a1
  requires for artefacts. (`01MACH560RVZKB8N62A42NSR50`)
- **DC-14 (Operator):** "(b) Dependency order, then URN", for the overrider order that decides environment marks. It
  amends the operator ruling of 2026-11-12 on #439. (`01MACH59EWS0MZETE2197MHWS3`)

**Charter's design calls:**

- **DC-0** (dialog Q4, Relayed) is already answered: the authored-against form is a version label. Charter's own call
  is that settling a preset contest through `overrides` waits for a journey.
- **DC-1, DC-3, DC-4, DC-8 to DC-13, DC-15 to DC-18** are as §11 states. They are open review items until the
  pre-merge review.

**Supersedes, by clause:**

- **ADR-0048 d5:** "`parent_pack` is lineage only; it sets no load order" is superseded, since `parent_pack` builds on
  for precedence. The rest of d5 stands.
- **ADR-0048 d7:** the level rule, retired whole.
- **ADR-0048 d10:** "an id must be unique across every pack in a compose" is superseded. An id is unique unless
  explicitly replaced, and a contest is refused unless settled. "URNs stay global and unqualified" and "which pack holds
  an artifact is provenance, not identity" **stand**.
- **ADR-0048 Amendment 2026-11-18:** the derived distribution pack and the level clause are superseded by R2 and R7.
- **ADR-0048 d9:** "the distribution pack may settle it" now reads "a pack that builds on every contestant", and
  ordered changers no longer conflict.
- **ADR-0053 d6:** "A compose is one `depends_on` closure at one level", "Across levels the layer merge applies" and its
  amendment's "unique within a level … across levels … a legitimate layer override" are superseded. "Pack ids and pack
  names are unique across a compose without exception", on which d7's qualified references rely, **stands**.
- **ADR-0053 d8:** the `pack_level` requirement with `depends_on` is superseded. The undeclared level still places a
  pack at org.
- **Decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`:** superseded.

**Amends:**

- ADR-0053 d5 (who settles);
- ADR-0059 decision 3 (the grain stays whole replacement; the mechanism is the explicit entry);
- ADR-0012 d1 and d8, where they say "replaced by a later level", now "replaced by an explicit replacement";
- ADR-0030 d2: "change existing ones within their level" now reads "replace existing ones by an explicit replacement, as
  integrity allows";
- ADR-0066 d5 (fragment order, DC-11);
- ADR-0038 d3, a note that `pack_level` places a pack and decides nothing in composition;
- the operator ruling of 2026-11-12 on #439 (the overrider order), by DC-14.

ADR-0094 itself carries out the pointer notes #834 left on ADR-0048's 2026-11-18 amendment and on ADR-0053 d6, which
announce that S2 replaces them.

**Rules** (`docs/architecture/composition-and-activation-rules.md`):

- In the notation, `L`, merge order, `lv` as a decider and "the level that applies" are removed. `<` (builds on),
  `ovr(p)` with its three forms are added.
- C5 ties by configured id. C6 is judged first. C10 is retired.
- C14 to C17 become §3's contest, settlement, identity and winner rules. C18 keeps whole replacement, by the explicit
  entry. C21's text drops the level.
- C29, C31 and C34 become §6 (C29 with DC-7's entry; C31 the closure-wide union).
- E-rules that cite a level are reworded, as are W17's "winning preset" and the status table. #834's "Noted 2026-12-21"
  pointers are replaced by the rules.

**Other records:**

- `docs/architecture/resolution-model.md` L91-92, L175, L184 and L241; `logical-model.md:196`;
  `descriptors.md:83`, `:86`.
- The glossary source `site/.contextive/definitions.yaml`: "Overrides edge" (`:257`), "Layer override" and the
  governance entry that names `pack_level_violation`. `docs/glossary/` is regenerated from it, never edited.
- `docs/development/http-status-codes.md` and `docs/api/service-contract.md` (§5).
- The divergence register and `divergences.yaml`:
  - DIV-219 is retired (DC-5);
  - DIV-218 and DIV-225 are reworded;
  - a new entry records the dropped `PACK_LEVEL_MISSING` against Core's verdict.
- `docs/guides/compose-packs.md`: how to replace and how to settle.
- Changelog fragments: `contracts/charter/changes/<date>-composition-without-levels.md`, the packs CHANGELOG's
  `### Breaking` lines, and a `docs/changelog/` entry.
- The Keystone page §15: S2 is marked delivered at landing.

**Recorded follow-ups** (named here; the dispatcher files them, not this Mission):

- **DC-3 (c):** retire the level label everywhere, meaning the descriptor field, the read `level` members and
  `PackLevel`. It is a further descriptor change.
- **The unversioned descriptor's legacy slot path (ADR-0066).** It is a reader of an old shape that predates S2.

**Wayfinder, flagged for Cloud Kitty.** A note to the Navigator asking it to:

- record the relayed dialog answers (Q2 to Q6), and the S2 rulings of 21 December (DC-2, DC-5, DC-6, DC-7, DC-14);
- close the composing-packs page's open item "whether ruling B's union reaches presets an activation never applied":
  DC-2 answers it, every governing copy in the closure. That also supersedes the relayed "applied only" half of R5;
- close the open item "whether dependency order also decides preset precedence": dependency order decides, and an
  explicit entry is required (DC-7, §6);
- record answer 5's refinement: unordered settlers that agree pass (DC-6);
- check the DC-7 reconciliation of §6 against ruling B as recorded, and report any contradiction. This design found
  none.

## 10. Sequencing and dependencies

```text
C (#835) ──► S1 (retire ReadOnlyLevel + ADR-0065 D3) ──► S2 (this) ──► S3 (Q8 notice) ──► S4 (Open Packs aligns, after release)
                                                         └─ optional, in parallel: D5 relationships Mission, same minor
```

**What S2 relies on from S1.**

1. **No write path refuses by level.**
   - `ReadOnlyLevel` and its wiring are gone: `PackMutabilityPolicy.java:335-343`, `PackRegistrationService.java:429`,
     `PackUninstallService.java:138`, and `MutabilityCheck`'s level case.
   - `PackSummaryQuery.java:147`, which answers `PACK_NOT_FOUND` for a built-in pack, is ADR-0065 D3 behaviour and goes
     with S1.
   - After S2, no **composition** rule reads `PackLevel`. Placement still does (§4).
2. **ADR-0065 D3 is superseded.** The built-in pack registers through ordinary registration, so an entry names
   `built-in` by `pack_id` and a version like any pack.
3. **S1 leaves `PackLevel` as a placement label.** S2 keeps it so (DC-3 (a)).

**What S2 relies on from C (#835).**

- `PackRegistrationNotices` on every write. S2 rewrites only the floor text and judgement.
- `registrationState`. S2 does not use it; S3 will.

**What S3 takes from S2.**

- The authored-against versions on replacement and settlement entries (R6).
- S3 decides whether other relationships carry one, and at what grain (DC-4 (a), a8). That may change the descriptor
  again in S3. It is S3's design, not part of S2's single break.
- Keying on the ULID `pack_id` (R8) lets S3 compare across renames.

**D5.** It is independent. It changes `Relationship` slot identity, not composition precedence.

## 11. Design calls

### Decided by dialog, 21 December 2026

Given in question dialogs in the Custodian Lab dispatcher session and relayed by the dispatcher. Each has a Decision
Moment in `decisions/`.

- **DC-2, the floor's reach. Architect and Operator: "(b) Every governing copy in closure".**
  - The floor is the union of every governing preset copy in the closure. Nothing new is stored, and today's binding
    is kept (§6).
  - It supersedes the relayed "applied only" half of R5. No `ActivationConfig.presets`, and ADR-0020 ruling 3 stands.
  - The rejected options were (a) only applied presets, stored per activation, and (c) the root packs' presets.
- **DC-5, settlement integrity. Architect: "(a) Only an 'open' copy".**
  - A settlement may displace a contestant's copy only when it is `open` along the closure without the member and the
    settler(s). Otherwise the refusal is `override_not_permitted`, and DIV-219 retires.
  - **The consequence stands.** `extendable` is the built-in default (ADR-0012 d5), so a contest whose displaced copy
    is extendable or locked is unsettleable.
  - **The refusal must not say "settle from a common dependent".** Its remedy text reads: "the copy of <pack> is
    <extendable|locked> along the closure, so no settlement can displace it. Keep only one holder in the activation's
    closure, or ask the author of <pack> to open it." NFR-004 holds the text to the case.
- **DC-6, agreeing settlers. Architect: "Accept when they agree".** This departs from Charter's recommendation, which
  was to refuse them.
  - Unordered maximal settlers that agree on the outcome pass. Only disagreement refuses. It refines a5 (R7).
  - "Agree" is defined in §3 step 5: the same contest and the same member. The authored-against version need not
    match (DC-18).
- **DC-7, presets under a1. Architect: "Require an entry".** This departs from Charter's recommendation (no entry).
  - A dependent's same-id preset copy needs an explicit preset replacement entry. Dependency order still orders, but
    alone it does not pick the copy.
  - §6 holds the reconciliation with ruling B. It found no contradiction, and the Wayfinder note asks Cloud Kitty to
    check it.
- **DC-14, the overrider order that decides marks. Operator: "(b) Dependency order, then URN".**
  - An overrider of a pack built on comes first, then the URN. It amends the operator ruling of 2026-11-12 on #439.
  - Among related packs, the marks keep today's results. Among unrelated packs, they follow the URN.

### Charter's calls, for the dispatcher's approval

1. **DC-1, the shape of the explicit entries.** Charter decides.
   - (a) Two forms in the one `overrides` list (§4).
   - (b) Two lists, `overrides` for replacements and `settles` for settlements.
   - (c) One form with a `role` field.
   - **Recommend (a).** The rulings call both "an overrides entry". `replaces` names the loser and `member` the winner,
     so the direction is explicit.
2. **DC-3, `pack_level`.** Charter decides; the Architect is informed.
   - (a) Keep it as an optional placement label. It decides nothing in composition, and `pack_level_missing` goes (§4).
   - (b) Remove it now: about 250 files, and the configuration root loses `project` placement.
   - (c) Retire the level altogether, as a separate change.
   - **Recommend (a)**, with (c) recorded as a follow-up.
3. **DC-4, authored-against on `depends_on`.** Charter decides, under a8.
   - (a) Not in S2. S3 designs the grain.
   - (b) A required `authored_against` on each `depends_on` entry.
   - **Recommend (a).** Q8 asks per artefact. (b) would create two version facts with no rule for when they disagree,
     and §15's S4 asks Open Packs only for override versions. The cost is that S3 may change the descriptor again.
4. **DC-8, which copies a replacement must name.** Charter decides.
   - (a) Each copy it directly replaces.
   - (b) Every holder it builds on.
   - (c) Any one holder.
   - **Recommend (a).**
5. **DC-9, checking the authored-against version.** Charter decides.
   - (a) Its form only, a PEP 440 version.
   - (b) Also refuse a label outside the `depends_on` range.
   - **Recommend (a).** Q8: "useful information, not automatic evidence of a defect". S3 surfaces it.
6. **DC-10, the name `LayerOverride`.** Charter decides.
    - (a) Keep the name and drop `level`.
    - (b) Rename it, for example to `Replacement`.
    - **Recommend (a).** It is the smaller consumer change, since a rename touches every effective read. The dispositions
      review weakly preferred (b), because the break happens anyway.
7. **DC-11, presentation order without level.** Charter decides; ADR-0066 d5 is amended.
    - The closure order ties by configured id. Prompt fragments follow the enhancing pack's closure order (dependencies
      first), then the enhancement id. `satisfiedBy`, `overriddenBy` and the graph projection are ordered by URN.
    - **Recommend as stated.**
8. **DC-12, `schema_version`.** Charter decides (§4).
    - (a) Require `"2.0"`. This changes about 660 scenario and test-resource blocks, the example packs and 9 Open Packs
      packs, and retires ADR-0066's legacy slot path.
    - (b) Leave it unchanged. The closed schema refuses the old `overrides` form, and the legacy slot path is a recorded
      follow-up.
    - **Recommend (b).** (a) was the first draft's recommendation and rested on the false premise that the field is
      required.
9. **DC-13, entries that do not count.** Charter decides.
    - (a) Ignored, never refused alone. When a contest stays unsettled, they are named. This covers a settler that no
      longer builds on every contestant, a member not in the contest, and a contest that has ended.
    - (b) Refused, as `NOT_THE_DISTRIBUTION` is today, and symmetrically when a contest ends.
    - **Recommend (a).** It is symmetric. Today a new unrelated holder would make an existing settler refuse while an
      ended contest is ignored. Structural errors (§3 step 2) still refuse.
10. **DC-15, change contests.** Charter decides.
    - Ordered changers do not contest. Unordered changers contest separately from holders and are settled by their own
      entry (§3 step 6). Sibling enhancers of a non-step still do not contest (A14 stands over ADR-0048 d9's text).
    - The alternative is to fold change contests into holder contests, which mixes two different acts.
    - **Recommend as stated.**
11. **DC-16, reusing `pack_sibling_conflict` for invalid entries.** Charter decides; the Architect is informed.
    - (a) Reuse it.
    - (b) Add a code such as `pack_override_invalid`.
    - **Recommend (a).** A detail names the entry, and C-006's "no new refusal" is Charter's choice beyond a1's "no new
      shape" for bare redefinition.

12. **DC-17, the preset entry form.** Charter decides, to carry out DC-7.
    - (a) A third `overrides` form, `{preset, replaces, version}` (§4).
    - (b) `artifact: preset:<id>`, inventing a URN kind for a preset.
    - **Recommend (a).** A preset has no URN, and presets stand apart from artifacts (`Pre(p)`). The form says that only
      the selection is replaced and the floor keeps both copies' must-haves.
13. **DC-18, does agreement need the same authored-against version?** Charter decides, under DC-6.
    - (a) No: the same contest and the same member suffice.
    - (b) Yes: the versions must match too.
    - **Recommend (a).**
      - The Architect's test is the outcome. One closure holds one version of each pack, so the same member is the same
        copy at the same selected version, and the outcome is identical.
      - The authored-against label is each settler's provenance. S3's notice reads each entry's label on its own.
      - (b) would refuse two settlers that put the same copy in force only because they were written against different
        releases of it, which is a refusal by proxy.

## 12. Risks

- **The blast radius of a Breaking composition change.** User-written packs that relied on level or bare redefinition
  are refused after the release. The refusals name packs and remedies, and no consumer has adopted the service yet.
- **DC-5 makes some contests unsettleable.** The remedy text must be right, or authors chase a settlement that cannot
  pass.
- **DC-7 adds an entry for every dependent preset copy.** Packs that today specialise a preset by `parent_pack` or
  dependency are refused until they declare one. No Charter example pack or Open Packs pack does.
- **DC-14 changes marks among unrelated packs** (URN order where levels decided before).
- **Fixture churn.** It is large under DC-3 (b) or DC-12 (a). The recommended calls avoid both.
- **One-time order and fingerprint changes** (closure order, `closureFingerprint`, #823 G4). They are stated.
- **The merge and the compose must agree.** One settlement function serves both, as today.

## 13. Reviews at the plan point

Three reviews were held. The first was the planner's own; the other two were independent and were run by the
dispatcher.

**1. The planner's self-review**, in two passes: a code lens and a dispositions lens.

- **Read:** the cited code at `827475117` and the Wayfinder records at `d01c443`.
- **Limits:** one session and one model reviewed their own design, so it is not independent. No code was run.
- **Findings:** F1 to F14, folded into the first draft (commit `09da03b7e`). The two HIGH findings were F1 (applied
  presets have no stored basis) and F2 (level-ordering sites missing).

**2. Independent code lens**, run by the dispatcher.

- **Read:** the design against Charter at `827475117`, checking claims at file and line.
- **Verdict:** not ready for tasks.
- **Limits:** this session received its findings as the dispatcher relayed them, not its full report. Which model and
  profile ran it, and whether code was executed, were not stated to this session.

**3. Independent dispositions lens**, run by the dispatcher.

- **Read:** the design against the Wayfinder records at `d01c443`, the ADRs and the Keystone page §15.
- **Verdict:** revise before it goes to the Architect.
- **Limits:** the same as the code lens.

**How the independent findings were handled.** Each is folded into this revision.

| Finding | Sev. | Handling |
|---|---|---|
| Code H1: DC-12's premise is false; an unversioned legacy path stays | HIGH | §4 and DC-12 re-derived: recommend (b), with the old `overrides` form refused by the closed schema and the legacy slot path recorded as a pre-S2 follow-up. Costs stated both ways |
| Code M1: missed level sites (`inRuledOrder`, which decides marks; `winningPresets`; `ClosureView.floor`; `closureFingerprint`; `MergedSnapshot` side; `EffectiveReadMapper`; `WireTokenParityTest`; the contract example) | MEDIUM | All added to §7 and §5. The deciding order became DC-14 |
| Code M2a: cycles judged after contests | MEDIUM | An acyclic precondition, with cycles first (§3); a planted fixture |
| Code M2b: integrity and records defined only for the winner | MEDIUM | §3 "Integrity" and "Records": every replacement is judged over `C∖{replacer}`, and the records are defined for the mixed case |
| Code M2c: steps without levels | MEDIUM | §3 "Steps": no step entries; the winner and settled cases defined; DIV-243 kept |
| Code M2d: change contest versus holder contest on one id | MEDIUM | §3 step 6 and DC-15: separate contests, with `(artifact, member)` unique |
| Code M2e: DC-13 asymmetric | MEDIUM | DC-13 re-derived: entries that do not count are ignored and named, never refused alone |
| Code M3: DC-2 facts | MEDIUM | The facts went to the Architect and the Operator, who ruled (b) on 21 December (§11) |
| Code L1: `pack_level` is not inert; the false §10 claim; DC-3 (b) cost | LOW | §4 states its placement purpose. §10 says "no composition rule". DC-3 (b) is about 250 files |
| Code L2: `PackSummaryQuery.java:147` | LOW | Added to S1's list (§10) |
| Code L3: fixture churn; `layer-merge.feature:26-87`; `core-verdicts.json` | LOW | §8 |
| Code N1: docs naming `pack_level_violation` | NIT | §5 and §9 |
| Dispositions M1: provenance of R5, R6 and R8 | MEDIUM | Each R-point is labelled Decided or Relayed (§9); the Wayfinder note asks the Navigator to record the dialog answers |
| Dispositions M2: supersede by clause; ADR-0030 d2 | MEDIUM | §9 supersedes by clause and keeps ADR-0053 d6's id and name uniqueness and ADR-0048 d10's URN identity; ADR-0030 d2 amended |
| Dispositions M3: DC-5's consequence | MEDIUM | DC-5 states the unsettleable case and the remedy text; NFR-004 |
| Dispositions M4: DC-2's write rules; Operator authority | MEDIUM | Stated for the ruling; moot since DC-2 was ruled (b) |
| Dispositions M5: DC-4 (b) pre-empts S3 | MEDIUM | DC-4 re-derived to (a) |
| Dispositions M6: DC-3 (a) purpose; drop `pack_level_missing`; record (c) | MEDIUM | §4 and §9 |
| Dispositions L: DC-7 grounding and its tension | LOW | The tension went to the Architect, who ruled "Require an entry"; §6 reconciles it with ruling B |
| Dispositions L: missing calls | LOW | DC-15 (change contests; A14 stands over ADR-0048 d9's text) and DC-16 (refusal reuse) |
| Dispositions L: DC-6 to the Architect | LOW | DC-6 is marked for the Architect |
| Dispositions NIT: section heading mismatch; a garbled §9 sentence | NIT | The review section is §13 throughout; §9's sentence is rewritten |

Nothing is deferred. After these reviews the Architect and the Operator ruled on DC-2, DC-5, DC-6, DC-7 and DC-14
(§11). DC-6 and DC-7 depart from Charter's recommendations and are carried out as ruled. Charter's own calls remain
for the dispatcher.
