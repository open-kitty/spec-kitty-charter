# Design: composition without levels

Mission `composition-without-levels-01MACFJ0`: Keystone step S2, which is rulings A and B, answer 1 (a1) and answer 5 (a5),
widened by the Operator's ruling of 21 December 2026 to retire the pack level altogether (§14). It lands as one
breaking change.

**Status: a design at the plan point, revised after three independent reviews (§13).** The Operator's direction of
21 December (R10, §14.7) keeps the S1 to S4 arrangements and pauses further architectural modelling until Saving Grace
lands and Operation Crossroads reports, so this design adds no question beyond S1 to S4. The Architect and the Operator
ruled on DC-2, DC-5, DC-6, DC-7 and DC-14 on 21 December (§11, Decided by dialog). Charter's own calls go to the
dispatcher. The Operator's ruling of the same day ("A pack is a pack … The entire pack-level concept is being retired as
a driver of domain behaviour", §14.1) widens the scope (§14) and is Decided. S1 has landed (#843, ADR-0094; §10), and S2 goes to tasks.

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
  code review.
- **The pack level is retired as a concept (§14).** Nothing reads it for composition, precedence, placement,
  registration, access or integrity. `PackLevel`, the level codes and diagnostics, and level placement all go.
  - Per DC-20 (Decided), the authored `pack_level` stays as an optional, free-text display label, like a pack's
    description. It is passed through, and answered once on `OfferingPack` (DC-23).
  - Stored packs and fixtures keep it. Nothing is refused for its value. Stored descriptors that are not
    `schema_version: "2.0"` (DC-12) are refused with a named remedy, and their 2.0 release registers over them (§14.4).
  - Integrity, dependency, activation and authorisation carry every guarantee (§14.3).
- **Both contracts take a `### Breaking` minor.** The behaviour changes for packs users write: an unrelated project
  pack that replaced an org artifact is now refused, and a dependent that redefines an id now needs an entry.
- **Open Packs** holds no shared id, no `overrides` entry and no `parent_pack` (re-verified by full URN), so no outcome
  changes. In S4 it moves all 19 packs to `schema_version: "2.0"`, adopts `drg-fragment`, renames its `built-in`
  aggregator (DC-22), retires one house rule, and rewrites its tier docs and level checks (§14.6).
- **The record is a new ADR,** ADR-0095, provisional: its number is chosen when it is written. It separates the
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
ADR-0048 d9's text that "`enhances` … is refused" between siblings stays superseded by A14; it is noted in ADR-0095.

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
     DC-5 (Decided) it also says when no settlement could pass integrity (§3 "Integrity"). A settlement for `m` is
     judged along the closure without `m` and `S*` only, so some settlement for `m` can pass exactly when (a) every
     pack other than `m` that sets a level above `open` on the artifact could settle (it builds on every contestant
     and holds no copy) and (b) no two of those packs build one on the other, so all can be maximal settlers naming
     `m` together (DC-6). No settlement can pass when no contestant admits one (review F2, 23 Dec; final review,
     23 Dec).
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
     - **One settler's own entries** (DC-27, Charter's call): a maximal settler whose counting entries for one contest
       name two or more members disagrees with itself, and is refused as disagreeing settlers are, naming it, then the
       contestants. No file order picks one of its entries.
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
- **A step held without its mission type** (DC-26, Charter's call). A pack `p` that holds `action:M/s` but not `M`,
  while the closure holds `M`, is refused `pack_sibling_conflict` by the compose unless a holder of `M` builds on `p`
  (then `p`'s step is a step of that holder's `M`, as above):
  - when `p` builds on a holder `q` of `M`, its copy is a bare redefinition of `M`: it changes `q`'s `M` without a
    replacement entry, and would never be in force. The refusal names `p`, then each holder of `M` it directly builds
    on, and the remedy: hold `M` and declare `{artifact: M, replaces: pid(q), version: v}`, which keeps the step in
    force;
  - when `p` builds on no holder of `M`, its step is a step of a mission type it does not build on. The refusal names
    `p`, then the maximal holders of `M`.
  - A step whose mission type no pack holds is placed by its holders, as before.
  - A pack read from files holds a step only with its mission type (A7 Q1, `PackCompositionFacts.referable`), so
    registration and pack-doctor never meet this case: a steps graph naming the step alone holds nothing, and a bare
    edge from it is refused `pack_reference_unqualified`. The rule keeps the compose total over any closure it is
    given, so the compose and the merge agree and no copy is dropped unrefused.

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
| One maximal settler whose counting entries for one contest name different members (DC-27) | `pack_sibling_conflict` | the settler, then the contestants |
| A step held without its mission type by a pack that builds on a holder of the mission type, and that no holder of it builds on: a bare redefinition of the mission type (DC-26) | `pack_sibling_conflict` | the step's holder, then each holder of the mission type it directly builds on |
| A step held without its mission type by a pack related to no holder of the mission type (DC-26) | `pack_sibling_conflict` | the step's holder, then the maximal holders of the mission type |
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
  "description": "An explicit override (ADR-0095). A replacement (replaces) says that this pack's own copy of artifact wholly replaces the copy the named pack holds, a pack this pack builds on. A settlement (member) says which contestant's copy is in force in a contest of holders, or of packs that change the artifact, that none builds on all of; it counts only when this pack builds on every contestant and holds no copy. Both name the pack by pack_id and the version label of that pack the entry was authored against.",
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

**`pack_level` becomes an optional, free-text label** (R9 with DC-20; DC-3 Decided: "Free text, optional, ≤64 chars"):

```json
"pack_level": {
  "title": "Pack Level",
  "type": "string",
  "minLength": 1,
  "maxLength": 64,
  "pattern": "^[^\\n]*$",
  "description": "An optional, free-text label for display, like a pack's description. It decides nothing: not composition, precedence, placement, registration, access or integrity (ADR-0095). Any single-line text is accepted; built-in, org and project carry no meaning."
}
```

- The enum goes, and so does the conditional requirement with `depends_on` (`:159-175`), which was semantic.
- Every existing value stays valid. Only typos are no longer caught, and that is harmless because nothing reads the
  field.
- The label is passed through: read, stored, round-tripped and written as authored (`Precedence.java:26` keeps its place
  in the field order).
- Every behavioural reader goes:
  - placement (`StorageRootLocations.java:509-523`);
  - the identity check's level clause (`PackRegistrationService.java:464-467`);
  - `LevelRules`, `OrgFragmentRules`, `PackSetCheck`'s `NO_LEVEL`, and pack-doctor's `--pack <dir>[:<level>]`;
  - `PACK_LEVEL_MISSING` and its violation twin, `PACK_LEVEL_MISMATCH`, and their contract codes `pack_level_missing`
    and `pack_level_mismatch`.
- The planted core verdict `planted/core-verdicts.json:1181-1213` is kept as the record of Core's verdict, its parity
  expectation records the difference, and a divergence entry is added.

**`schema_version` (DC-12, Decided: "Update the schema, we are going to have a set of RC releases anyway, and the
schema hasn't been released as a non RC relecently.").**

- It becomes **required**, with the const `"2.0"`.
- A `"1.0"` or unversioned descriptor is refused, and so are the old `overrides` form and the unversioned ADR-0066
  slot path, which retires.
- Stored descriptors and Open Packs move to `"2.0"` with this release. There is no compatibility layer on the RC line.
- The upgrade path, which must not dead-end (review H1), is §14.4: a clear refusal with a named remedy, and DC-24's
  identity read so that the 2.0 release registers over the old pack.

**Descriptions retired.**

- The top-level description's "Until #358 … Until #357 …" (`:5`) and the `overrides` description (`:86`) are rewritten.
  They say what the entries mean now.
- The `pack_level` description becomes the label text above.

**`org-fragment` becomes `drg-fragment`** (DC-21, Decided: "Rename to 'drg-fragment'"), in the same break.

- What changes: the kind token, `drg-fragment.schema.json`, `file-kinds.yaml:170`, `classifier-cases.yaml:55`, and the
  descriptions, which drop "organisation-tier".
- That is 57 Charter files that name the kind (code, tests, golden files, docs and ADR notes).
- Open Packs adjusts its schema fetch in S4.

**Classification: packs contract, `### Breaking`.**

- **Breaking:**
  - the required `schema_version: "2.0"`, which every existing descriptor fails;
  - the `overrides` item shape (a1);
  - the `drg-fragment` rename;
  - the composition outcomes.
- **Changed:** `pack_level`, now an optional free label. It is folded into the same `### Breaking` entry, since every
  descriptor changes anyway.

## 5. The charter-contract shape

| Schema or page | Change |
|---|---|
| `LayerOverrideSide.yaml` | `level` is removed: `required: [packId]`. The description is "One version of an artifact in a replacement: the configured identifier of the pack that holds it." |
| `LayerOverride.yaml` | Description: "One version of an artifact that an explicit replacement replaced whole (ADR-0059 D3 for the grain, ADR-0095)…". "A later level" and "replaced at two levels" go. Its name is DC-10. |
| `examples/EffectiveGraph.layer-override.yaml:35`, `:38` | The `level` members go |
| `CharterRefusalCode.yaml` | `pack_level_violation` is removed from the enum (`:323`), the compose list (`:246`) and `x-refusal` (`:660`). The `artifact_required` floor text (`:80-85`) is rewritten to §6's floor. `pack_sibling_conflict` and `override_not_permitted` get descriptions without level. |
| `ActivationConfig.yaml` | No new member (DC-2, Decided). The description of `packs` drops "two packs of one level". |
| `PackRegistrationNotices.yaml` (as Mission C leaves it) | `floorAdded` and `floorRemoved` describe §6's floor. The level text goes. |
| `PackLevel.yaml` | Removed, with its `_index.yaml` entry (R9) |
| The `level` member of the 17 schemas that `$ref` it | Under DC-23 (a): on `OfferingPack`, `level` stays as an **optional string** that mirrors the pack's label as authored, absent when none is declared, and described as display-only. On the other 16 schemas (`LayerOverrideSide`, `PackDoctorReport`, `ModelRecommendationCatalog`, `VocabularyTerm`, `ConsultedAgentProfile` and the 11 effective reads) it is removed; each keeps `packId`, which leads to the pack and its label |
| `PackRegistration.level` | Removed. That is S1's DC2 as the Operator answered it; if S1 has landed it, there is nothing left here |
| `CharterRefusalCode` `pack_level_mismatch`, `DiagnosticCode` `pack_level_missing` | Removed, with their texts |
| 25 examples with 46 `level:` members | The members go, except on `OfferingPack` (in the `Offering` and `ActivationPackList` examples), where they stay as labels |
| The `charter-closure/v1` closure tag, documented as "configured id and level" in 18 files (`ActivationSkippedReport.yaml:37-43`, `ActivationTensions.yaml:40`, …) | `charter-closure/v2`, over the configured ids and the packs' fingerprints, with no level (DC-25) |
| `paths/offering.yaml`, `responses/OfferingUnreadable.yaml`, `_shared/schemas/Problem.yaml` | Any `pack_level_violation` example or mention goes. |
| Docs naming `pack_level_violation` | `docs/development/http-status-codes.md`, `docs/api/service-contract.md`, `docs/guides/compose-packs.md`, and the glossary source `site/.contextive/definitions.yaml`, from which `docs/glossary/governance/README.md` is regenerated. `docs/architecture/pack-registration-distribution.md` too, if it names it at implementation time. |

**Classification: charter contract, `### Breaking`.**

- A schema (`PackLevel`) and the `level` member of 16 response schemas are removed, and `OfferingPack.level` becomes an
  optional string. The enum values `pack_level_violation`, `pack_level_mismatch` and `pack_level_missing` go. The
  closure tag becomes `charter-closure/v2`.
- Composition outcomes change: closures that composed now refuse (§8).
- **Consumer note:** "Regenerate your client. `PackLevel` is gone. A pack is identified by `packId`, and
  `OfferingPack.level` is an optional display label with no meaning. Entity tags of closure reads change once
  (`charter-closure/v2`). A replaced version carries no level. `pack_level_violation` is no longer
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
| `LEVEL_VIOLATION`, `levelViolation`, `rank` (`:176`, `:1220`, `:1248`, `:1259-1283`); `RefusalCode.PACK_LEVEL_VIOLATION`; `PackCodes:107`; `RefusalHandler:57`, `:503`; pack-doctor `Problems` | Refuses depending on a pack farther from built-in; still raised after S1 | Retired by S2 |
| `STABLE_ORDER` (`PackCompositionResolver.java:52-54`; C5) (D) | Ties broken by level, then configured id | Configured id only; a one-time change of closure order and fold order |
| `ClosureQueries.closureFingerprint` (`:323-324`) (R) | Digests each pack's level | Drops the level; the tag becomes `charter-closure/v2` (DC-25) |
| `ClosureQueries.winningPresets` (`:477-491`) and `ClosureView.floor` (`:358`) (R) | The last holder in merge order; the per-closure floor | §6 |
| `EdgeIndexRules.forbiddenLayerOverride` (`EdgeIndexRules.java:53-82`) | The level only in the message text (`:69`, `:72`, `:78`, "replaced by a later level", confirmed after S1); overrides come from the level winner | The gate is unchanged (C21); the text is without level; the replacements come from §3 |
| `InForceResolution.inRuledOrder` (`:532-542`, used at `:424`, `:528`, `:635`) (R) | Overriders ordered by winning pack's level, then URN (#439); `EnvironmentMarking.judge` (`:128-131`, `:146`) takes the **first** applicable or undetermined overrider, so the order **decides** which overrider a mark names | Dependency order (an overrider of a pack built on comes first), then URN (DC-14, Decided; amends #439) |
| `EffectiveReadService.outOfForce` (`:1078`, `:1098-1103`) | The same ruled order | DC-14's order |
| `EffectiveSet` `satisfiedBy` and `conditionallyOverriddenBy` (`EffectiveSet.java:157-161`; resolution model L241) (D) | The same ruled order | DC-14's order for `conditionallyOverriddenBy` (it feeds the marks); `satisfiedBy` and `overriddenBy` are listings, by URN |
| `EffectiveReadMapper:537-540` (R) | Maps the level into the read | Follows the contract (§5) |
| `GraphProjection.OVERRIDE_ORDER` (`GraphProjection.java:40-42`) | (artifact, loser level, loser pack) | (artifact, loser pack) |
| `EffectivePromptQuery.ORDER` (`:56-57`; ADR-0066 d5) (D) | Fragments by level, then pack name, then enhancement id | DC-11 |
| `PackSetCheck` (`:47`, `:86`, `:160-167`) (D) | The set check runs only when every pack has a level (`NO_LEVEL`) | The precondition and `NO_LEVEL` go |
| `LayerOverride.Side`; `MergedSnapshot.LayerOverride.Side.level` (`MergedSnapshot.java:113`); `ClosureViewSession.java:809` (R) | Carries the level | Carries the pack only |
| `WireTokenParityTest:257-260` (R) | Pins the level on the wire | Follows the contract |
| `MergedClosure.Winner.level`, `EffectiveHeldWinner`, the effective read `level` members | The winner's level, descriptive | Removed (§14, DC-23) |
| `StorageRootLocations.java:168`, `:509-523`; `PackLocation`; `ConfiguredPack`; `PackRoot`; `PackRegistrationService.java:464-467`; `OrgFragmentRules:37-46`; `LevelRules`; pack-doctor `Arguments` | Storage placement and its checks | Removed: a pack is served by its directory; the listing is ordered by configured id; the identity check keeps `pack_id` only. The label passes through (§14) |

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
| A dependent holds a copy of a step of a mission type a pack it builds on holds, but not the mission type | The nearer level's step copy wins | Refused (bare redefinition of the mission type, DC-26) until it holds the mission type and declares a replacement entry; then its step is in force |
| One settler declares two settlements of one contest naming different members | Its first entry counted (file order) | Refused: it disagrees with itself (DC-27) |
| A dependent holds its own copy of a preset id its dependency holds | Its copy applies (by level, or as a `parent_pack` child) | Its copy applies only with a preset replacement entry; refused without one (DC-7, Decided) |
| Marks naming an overrider where overriders sit at different levels | The nearest-built-in overrider is named | Related packs: unchanged in effect (the overrider of the pack built on is first). Unrelated packs: by URN (DC-14, Decided) |
| A governing preset in the closure that the activation never applied | Its must-haves bind | Unchanged: they bind (DC-2, Decided) |

**Open Packs** (re-verified at `65469d02` by full URN with
`/tmp/claude-0/s/926661446777/scratchpad/s2-tools/op_urns.py`):

- 19 packs and 747 artifact URNs. None is shared, also when case-folded.
- Eight preset ids, all distinct.
- No descriptor `overrides`, no `parent_pack`, and no graph `overrides` edge. Five `enhances` edges.
- `pack_level`: 12 `org` and 7 `built-in`. 10 packs declare `schema_version`.

No Open Packs pack changes outcome. **S4**, after the release, is §14.6's list, filed in `spec-kitty-open-packs` with an
`open-packs#TBD-s4-retire-pack-level` placeholder.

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
- **Descriptor version (DC-12) and rename (DC-21), done by a committed, re-runnable script:**
  - every `pack.yaml` gains or changes to `schema_version: "2.0"`: about 582 blocks in 91 feature files, 91
    test-resource files (8 example packs, 40 planted, 43 others), 71 Java tests that embed a descriptor, and 13
    scripts and fixtures;
  - the `org-fragment` kind becomes `drg-fragment` in 57 files.
  - `pack_level` lines stay as labels (DC-20).
- **Level retirement:** 191 Java test files lose `PackLevel` (1,298 constants) by the same script approach; about 23
  contract examples lose `level`; `client-java/AdditiveMinorTest`, `exercise.py` and `check-packs.md`'s 5 examples
  change.
- A new planted fixture per old shape (an unversioned descriptor, `"1.0"`, an old settlement entry) proves the refusal
  and its remedy text. The replace-over-it test is in WP07.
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

*Amended 2026-12-22 (WP06; WP05 delivered it, its review approved it):* two single-pack plants were added:
`planted/s2-pre-2-0-descriptor` (the old descriptor shape, with its remedy text) and `planted/s2-old-settlement-entry`
(the list's last row). The other eight rows are closures of several packs, and the planted corpus judges single packs
one by one, so a plant of a closure would have no consumer without new test machinery. Each is stated instead as a
contract scenario beside its passing twin, in `composition-entries.feature`, `layer-merge.feature` and
`composition.feature`, with WP02 to WP04's unit tests beside them; `test-classification.md`, "New evidence (T034,
T035)", names each.

## 9. Records

**ADR-0095** (provisional number), "Packs compose by dependency, and a whole replacement is an explicit override".
Status: Proposed, and Accepted by the Architect before the pull request merges (C-009). Like ADR-0093, it separates the ruled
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
- **R10 (the Operator's direction of 21 December 2026, relayed by the dispatcher, Decided).** S2 "eliminates semantic
  pack levels throughout the implementation, contracts, documentation and assurance machinery". It also reassesses
  #823's built-in-first ordering test: "Preserve the guarantee, not the historical ordering" (§14.7, §14.8).
- **R9 (the Operator's ruling of 21 December 2026, given in this session, Decided).** "A pack is a pack. … The entire
  pack-level concept is being retired as a driver of domain behaviour" (quoted in full in §14.1), with the instruction
  to retire pack-level semantics throughout and keep the guarantees through integrity, dependency, activation and
  authorisation. It agrees with Wayfinder D3.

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
- **Decided by dialog later on 21 December:** DC-19, DC-20 and DC-22 (§11).
- **Decided by dialog, later still:** DC-3, DC-12, DC-21 and DC-23 (§11).
- **Open, Charter's:** DC-1, DC-4, DC-8 to DC-11, DC-13, DC-15 to DC-18, DC-24 and DC-25. They are open review items
  until the pre-merge review.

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
- **ADR-0053 d8:** superseded. `pack_level` is an optional label that decides nothing, and nothing reads a configured
  level.
- **ADR-0066's unversioned legacy slot path:** retired by DC-12.
- **ADR-0038 d3:** the configuration root serving a pack "at the `pack_level` its `pack.yaml` declares" is superseded. A
  pack is served by its directory.
- **ADR-0038 line 126** ("built-in first, then by name"): superseded. The listing is ordered by name (§14.8).
- **#823's G4** (`storage-profile-guarantees-01MA9NHX`): the determinism guarantee is kept and its built-in-first
  position is retired, with a dated note (§14.8).
- **S1's ADR-0094, DC4's level half** ("a replace keeps the level"): superseded. The `pack_id` half stands.
- **The level vocabulary in the records** (ADR-0005, 0011, 0037, 0042, 0049, 0050, 0065, 0070, 0075): a dated note
  points to ADR-0095. The text is kept, as records.
- **Decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`:** superseded.

**Amends:**

- ADR-0053 d5 (who settles);
- ADR-0059 decision 3 (the grain stays whole replacement; the mechanism is the explicit entry);
- ADR-0012 d1 and d8, where they say "replaced by a later level", now "replaced by an explicit replacement";
- ADR-0030 d2: "change existing ones within their level" now reads "replace existing ones by an explicit replacement, as
  integrity allows";
- ADR-0066 d5 (fragment order, DC-11);
- the operator ruling of 2026-11-12 on #439 (the overrider order), by DC-14.

ADR-0095 itself carries out the pointer notes #834 left on ADR-0048's 2026-11-18 amendment and on ADR-0053 d6, which
announce that S2 replaces them.

**Rules** (`docs/architecture/composition-and-activation-rules.md`):

- In the notation, `L`, merge order, `lv` and "the level that applies" are removed outright. `<` (builds on),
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
  *Amended 2026-12-22 (WP06):* "Pack Level" and "Distribution pack" are kept with status `deprecated`, each naming
  its replacement, rather than dropped: the docs rule (`docs/_meta/doc-rules.yaml`, the glossary rule) keeps a
  superseded term as deprecated. The generated pages were mirrored by hand, since the glossary generator was not
  reachable; the next site build regenerates them.
- `docs/development/http-status-codes.md` and `docs/api/service-contract.md` (§5).
- The divergence register and `divergences.yaml`:
  - DIV-219 is retired (DC-5);
  - DIV-218 and DIV-225 are reworded;
  - a new entry records the dropped `PACK_LEVEL_MISSING` against Core's verdict.
- `docs/guides/compose-packs.md`: how to replace and how to settle.
- The level vocabulary in the 63 docs files of §14.2 is rewritten. The guides speak of "the foundation packs" as
  ordinary packs, and the 8 diagrams lose their level lanes. The glossary source drops "Pack Level" and rewrites
  "Layer override".
- Changelog fragments: `contracts/charter/changes/<date>-composition-without-levels.md`, the packs CHANGELOG's
  `### Breaking` lines, and a `docs/changelog/` entry.
- The Keystone page §15: S2 is marked delivered at landing.

**Recorded follow-ups** (named here; the dispatcher files them, not this Mission):

- The silent skip of unreadable stored packs in `requireFreePackId` and `requireFreeName` (MEDIUM), only if DC-24 (a)
  is not approved (§14.4).

**Wayfinder, flagged for Cloud Kitty.** A note to the Navigator asking it to:

- record the relayed dialog answers (Q2 to Q6), and the S2 rulings of 21 December (DC-2, DC-5, DC-6, DC-7, DC-14);
- close the composing-packs page's open item "whether ruling B's union reaches presets an activation never applied":
  DC-2 answers it, every governing copy in the closure. That also supersedes the relayed "applied only" half of R5;
- close the open item "whether dependency order also decides preset precedence": dependency order decides, and an
  explicit entry is required (DC-7, §6);
- record answer 5's refinement: unordered settlers that agree pass (DC-6);
- check the DC-7 reconciliation of §6 against ruling B as recorded, and report any contradiction. This design found
  none;
- record the Operator's ruling retiring the pack level (§14.1) and DC-20, which keeps `pack_level` as D3's
  "descriptive label".

## 10. Sequencing and dependencies

```text
C (#835) ──► S1 (retire ReadOnlyLevel + ADR-0065 D3) ──► S2 (this) ──► S3 (Q8 notice) ──► S4 (Open Packs aligns, after release)
                                                         └─ optional, in parallel: D5 relationships Mission, same minor
```

**What S1 landed** (#843, merged; `main` at `7c17cba3d`; ADR-0094, "The pack level decides no write, registration or
read"; #773 closed), and what it leaves to S2:

1. **Gone with S1:**
   - `ReadOnlyLevel` and its wiring (no occurrence remains);
   - `PackSummaryQuery`'s built-in `404`;
   - `PackRegistration.level` (S1's DC2, as the Operator answered it);
   - ADR-0065 D3.
   The built-in pack registers through ordinary registration, so an entry names `built-in` by `pack_id` and a version
   like any pack.
2. **Left to S2 (this design retires each):**
   - S1's **DC4**, the replace-keeps-level check (`PackRegistrationService.requireSameIdentity`, the level clause at the
     top of the method). S2 removes the level half; the `pack_id` half stays and reads the raw `pack_id` under DC-24.
   - **`pack_level_violation`** (`LEVEL_VIOLATION`, ADR-0048 d7) is still raised. S2 retires it (§7).
   - **`EdgeIndexRules.forbiddenLayerOverride`** uses the level for its message text only (`:69`, `:72`, "replaced by a
     later level"). S2 drops the level from the text; the gate is unchanged (§7).
   - `PackLevel` itself: 34 main files and 191 test files (1,298 constants) after S1 (§14.2).
3. **Not folded: #844**, the refusal order on a pack in a read-only or linked-out location.
   - The location check runs before identity, `unchanged` and the preconditions. S2's composition rewrite does not
     touch that order.
   - DC-24's raw identity read acts in the identity step, after the location check, so it leaves #844's order as it
     is.
   - #844 stays a separate design question for after the modelling pause.
4. **Shared wording:** S1's docs speak of "registering the foundation packs", and S2's do too.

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

- **DC-19, the Mission's shape. Operator: "One Mission, separate retirement lane".** S2 is widened with WP07 and WP08,
  delivered as one pull request and one release (`01MACX470KE54X5W63AAP7B7BP`). The lanes are serial (§14.5).
- **DC-20, a stored or authored `pack_level`. Operator: "Leave it migrated as a label, similar to the pack description:
  no impact, but convenient. it can be handy for display purposes."** This departs from Charter's recommendation, which
  was to refuse it.
  - The field is neither refused nor stripped. It stays a free, non-semantic display label.
  - Nothing in composition, precedence, registration, access or integrity may read it (`01MACX4BYA1R58WBFKGNPF9ZV1`).
  - DC-3, DC-12, DC-21 and DC-23 are re-derived under it.
- **DC-3, the label's shape. Operator: "Free text, optional, ≤64 chars"** (`01MACXQJYKTJJPDX34NKV3674C`).
- **DC-12, `schema_version`. Operator: "Update the schema, we are going to have a set of RC releases anyway, and the
  schema hasn't been released as a non RC relecently."** This departs from Charter's recommendation.
  - It is a required `"2.0"`, and stored descriptors and Open Packs move with it.
  - There is no compatibility layer. The upgrade path is §14.4 (`01MACXQRYPD79YRV68WE5TB0B9`).
- **DC-21, the fragment kind. Operator: "Rename to 'drg-fragment'"**, in the same break. This departs from Charter's
  recommendation, and Open Packs adjusts in S4 (`01MACXR3RHQBY1WFCR4MAHPJYP`).
- **DC-23, the label in the charter contract.** It was not answered separately; the dispatcher told the Operator that
  the recommendation stands (relayed). `level` stays only on `OfferingPack`, as an optional display string
  (`01MACXQYD23SPCD9E2VGWG47QM`).
- **DC-22, packs named `built-in`. Operator: "Rename it in the Open Packs follow-up".** Open Packs' aggregator gets a new
  name, which Open Packs proposes, in S4 (§14.6; `01MACX4H4SB403CPXH94TC7Z26`). Charter's example pack keeps its name.
  - *Amended 2026-12-22 (WP06), by the Operator's later ruling, relayed by the dispatcher:* Open Packs' aggregator
    becomes `general-purpose` in S4, and Charter's example pack must use neither that name nor `built-in`, nor the
    synthetic id `01ARWG13C000000000000000FG` it shared with Open Packs' pack. WP05 renamed it `baseline`, with a fresh
    ULID `pack_id`, `01MAFKF3P1FPM2JN46QW7EB9SE` (the runner's choice of name; `baseline` is unused in Open Packs).
    Open Packs keeps its own `pack_id`. Inline scenario packs named `built-in` with the synthetic id stand in for Open
    Packs' pack and stay. ADR-0095 records it (Decision Moment `01MAG3W4CWZK3FY7PE05H5XW1R`).

- **The override route. Operator, 22 December: "Accept as designed"** (question dialog in the dispatcher session,
  relayed; Decision Moment `01MAG3VH57Y7MPX631T480XX7F`). Adding an override is a descriptor decision made by a
  whole-pack write: the `overrides` entry lives in `pack.yaml`, which only a whole-pack registration changes. Later
  edits of the replacing copy stay granular, through the per-artifact writes. No new endpoint. ADR-0095 decision 10.

### Decided by Charter, 23 December 2026 (WP02 reopened by the aggregate review)

Derived by the runner from the Operator's rulings ("A pack is a pack"; precedence follows dependency, subject to
authored integrity; a replacement must be explicit; a bare same-id redefinition is refused; no order breaks a tie).

- **DC-26, a step held without its mission type.** Refused `pack_sibling_conflict` by the compose unless a holder of
  the mission type builds on the holder of the step (§3, Steps). Before, the merge kept the mission type's line and
  dropped such a copy with no refusal and no record. Every caller of the compose (composition, registration,
  pack-doctor) shares the rule; a pack read from files cannot hold such a copy (§3, Steps), so in practice it is met by
  closures built from facts.
  The two sub-cases are a bare redefinition of the mission type (the holder of the step builds on a holder of it; the
  remedy is to hold and replace the mission type) and a step of a mission type its holder does not build on.
- **DC-27, one settler's two settlements of one contest.** Since `(artifact, member)`, not `artifact`, is unique in a
  descriptor (§3 step 6), one pack may declare two settlements of one artifact. When both count in one contest and name
  different members, the settler disagrees with itself, and the contest is refused as disagreeing settlers are (DC-6),
  in `settle`, so the compose, the merge and `ClosureView.versionsWithin` agree. It is not refused on read: the same
  pair is valid when each entry names a contestant of a different contest (holders and changers, DC-15), which only
  the closure shows.

### Calls still open (Charter's, for the dispatcher; none for the Operator)

1. **DC-1, the shape of the explicit entries.** Charter decides.
   - (a) Two forms in the one `overrides` list (§4).
   - (b) Two lists, `overrides` for replacements and `settles` for settlements.
   - (c) One form with a `role` field.
   - **Recommend (a).** The rulings call both "an overrides entry". `replaces` names the loser and `member` the winner,
     so the direction is explicit.
2. **DC-4, authored-against on `depends_on`.** Charter decides, under a8.
   - (a) Not in S2. S3 designs the grain.
   - (b) A required `authored_against` on each `depends_on` entry.
   - **Recommend (a).** Q8 asks per artefact. (b) would create two version facts with no rule for when they disagree,
     and §15's S4 asks Open Packs only for override versions. The cost is that S3 may change the descriptor again.
3. **DC-8, which copies a replacement must name.** Charter decides.
   - (a) Each copy it directly replaces.
   - (b) Every holder it builds on.
   - (c) Any one holder.
   - **Recommend (a).**
4. **DC-9, checking the authored-against version.** Charter decides.
   - (a) Its form only, a PEP 440 version.
   - (b) Also refuse a label outside the `depends_on` range.
   - **Recommend (a).** Q8: "useful information, not automatic evidence of a defect". S3 surfaces it.
5. **DC-10, the name `LayerOverride`.** Charter decides.
    - (a) Keep the name and drop `level`.
    - (b) Rename it, for example to `Replacement`.
    - **Recommend (a).** It is the smaller consumer change, since a rename touches every effective read. The dispositions
      review weakly preferred (b), because the break happens anyway.
6. **DC-11, presentation order without level.** Charter decides; ADR-0066 d5 is amended.
    - The closure order ties by configured id. Prompt fragments follow the enhancing pack's closure order (dependencies
      first), then the enhancement id. `satisfiedBy`, `overriddenBy` and the graph projection are ordered by URN.
    - **Recommend as stated.**
7. **DC-13, entries that do not count.** Charter decides.
    - (a) Ignored, never refused alone. When a contest stays unsettled, they are named. This covers a settler that no
      longer builds on every contestant, a member not in the contest, and a contest that has ended.
    - (b) Refused, as `NOT_THE_DISTRIBUTION` is today, and symmetrically when a contest ends.
    - **Recommend (a).** It is symmetric. Today a new unrelated holder would make an existing settler refuse while an
      ended contest is ignored. Structural errors (§3 step 2) still refuse.
8. **DC-15, change contests.** Charter decides.
    - Ordered changers do not contest. Unordered changers contest separately from holders and are settled by their own
      entry (§3 step 6). Sibling enhancers of a non-step still do not contest (A14 stands over ADR-0048 d9's text).
    - The alternative is to fold change contests into holder contests, which mixes two different acts.
    - **Recommend as stated.**
9. **DC-16, reusing `pack_sibling_conflict` for invalid entries.** Charter decides; the Architect is informed.
    - (a) Reuse it.
    - (b) Add a code such as `pack_override_invalid`.
    - **Recommend (a).** A detail names the entry, and C-006's "no new refusal" is Charter's choice beyond a1's "no new
      shape" for bare redefinition.

10. **DC-17, the preset entry form.** Charter decides, to carry out DC-7.
    - (a) A third `overrides` form, `{preset, replaces, version}` (§4).
    - (b) `artifact: preset:<id>`, inventing a URN kind for a preset.
    - **Recommend (a).** A preset has no URN, and presets stand apart from artifacts (`Pre(p)`). The form says that only
      the selection is replaced and the floor keeps both copies' must-haves.
11. **DC-18, does agreement need the same authored-against version?** Charter decides, under DC-6.
    - (a) No: the same contest and the same member suffice.
    - (b) Yes: the versions must match too.
    - **Recommend (a).**
      - The Architect's test is the outcome. One closure holds one version of each pack, so the same member is the same
        copy at the same selected version, and the outcome is identical.
      - The authored-against label is each settler's provenance. S3's notice reads each entry's label on its own.
      - (b) would refuse two settlers that put the same copy in force only because they were written against different
        releases of it, which is a refusal by proxy.
12. **DC-24, the identity of a stored pack whose descriptor is invalid.** Charter decides; the Architect is informed.
    Under DC-12 it carries every upgrade (§14.4).
    - (a) Read only the raw `pack_id`, `name` and `pack_version` from the YAML tree. This lets a replace go over any
      pre-2.0 descriptor, together with the impact-check rule of §14.4 (a fault caused only by another pack's pre-2.0
      descriptor does not refuse). It closes the silent skip in `requireFreePackId` and `requireFreeName` (a MEDIUM
      defect).
    - (b) Keep the strict read. Every stored pack would then be unreplaceable after the upgrade; this is rejected
      under DC-12.
    - **Recommend (a).** It reads identity, not the old shape's meaning, so it is no legacy reader.
13. **DC-25, the closure tag.** Charter decides.
    - (a) `charter-closure/v2`, with the level out of the digest, documented in the 18 places.
    - (b) Keep `v1` with changed inputs.
    - **Recommend (a).** A tag that names its inputs must change when they do (review M1).

## 12. Risks

- **The blast radius of a Breaking composition change.** User-written packs that relied on level or bare redefinition
  are refused after the release. The refusals name packs and remedies, and no consumer has adopted the service yet.
- **DC-5 makes some contests unsettleable.** The remedy text must be right, or authors chase a settlement that cannot
  pass.
- **DC-7 adds an entry for every dependent preset copy.** Packs that today specialise a preset by `parent_pack` or
  dependency are refused until they declare one. No Charter example pack or Open Packs pack does.
- **DC-14 changes marks among unrelated packs** (URN order where levels decided before).
- **Fixture churn** is large but mechanical, done by committed scripts: every `pack.yaml` (about 760 blocks and files),
  the 57-file kind rename, and 191 Java test files (§8).
- **Every deployment's stored packs are refused until re-registered at 2.0** (DC-12). DC-24 and the impact-check rule
  keep that path open, dependencies first. Read-only locations are re-provisioned by their operator.
- **Core's behaviour is not verified here** (§14.6).
- **One-time order and fingerprint changes** (closure order, `closureFingerprint`, #823 G4). They are stated.
- **The merge and the compose must agree.** One settlement function serves both, as today.

## 13. Reviews at the plan point

Four reviews were held. The first was the planner's own; the other three were independent and were run by the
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

**4. Independent review of the R9 reconciliation**, at `dbf2ebd63`.

- **Read:** one reviewer, run by the dispatcher, read the code and records statically. It ran nothing.
- **Verdict:** revise before approval.
- **Limits:** it was written before DC-20, so each finding was weighed against that ruling. This session received its
  findings as relayed by the dispatcher.
- **What it endorsed:** DC-19 (a), with the serial order and a re-runnable script; the integrity analysis; and the
  inventory, except the readers it added.

| Finding | Sev. | Handling |
|---|---|---|
| H1: refusing stored `pack_level` blocks the upgrade (strict replace read); unreadable packs are skipped by `requireFreePackId`/`requireFreeName` | HIGH | Under DC-20 no pack is refused for its label. After DC-12 (required `"2.0"`, Decided), every stored descriptor is refused, so §14.4 designs the path: a clear refusal with a named remedy; DC-24's raw identity read across every replace gate; the impact-check rule for faults caused by other pre-2.0 packs; dependencies first; read-only locations re-provisioned by their operator. The silent skip is fixed by DC-24 |
| M1: the `charter-closure/v1` digest is documented with the level in 18 places | MEDIUM | `charter-closure/v2` (DC-25, §5, §7) |
| M2: the lanes cannot run in parallel; the replace test is placed in two WPs | MEDIUM | Serial order WP01 → WP02 → WP03/WP04 → WP07 → WP08 → WP05 → WP06; the test is in WP07 (§14.5, plan) |
| M3: read-only-location packs have no remedy under refusal | MEDIUM | Moot: nothing is refused (§14.4) |
| M4: missed readers (`exercise.py`, `Precedence.java:26`, both `ConfigRoot`s, `ReportWriter.java:90`) | MEDIUM | Classified in §14.2: `Precedence` is pass-through; the `ConfigRoot` javadocs are placement; `ReportWriter` and `exercise.py` are display, changed by DC-23 |
| L1/L2: the refusal pointer conflicts; NFR-006's zero count | LOW | The refusal is gone. NFR-006 is rewritten: nothing behavioural reads `pack_level`, and `MutabilityLevel` is out of scope |
| L3: Open Packs' release track goes red once S2 merges; the bump is manual | LOW | Re-derived after DC-12 and DC-21: there is a red window until S4 is released. The review's process is adopted (§14.6) |
| NIT: Core can be partly verified | NIT | The Core row is updated from the review's reading of rc9 (§14.2, §14.6), marked as not checked in this session |

## 14. Retiring the pack level (the Operator's ruling of 21 December 2026)

### 14.1 The ruling

Given in this session (21 December 2026) and relayed by the dispatcher. **Decided.**

> "A pack is a pack. We are retiring the semantic distinctions between built-in, organisational, project and personal
> packs. These are historical artefacts of CLI-bundled distribution, not meaningful domain classifications. This is not
> merely the deprecation of the 'built-in' enum value. The entire pack-level concept is being retired as a driver of
> domain behaviour. Provenance, ownership, access, authored integrity, mutability, registration and adoption are
> separate concerns. Precedence follows dependency relationships, subject to authored integrity restrictions."

The Operator's instruction for S2:

> "Recover and reconcile its existing scope against the complete architectural ruling. Investigate retiring pack-level
> semantics throughout the contract, implementation, stored material, authored pack descriptors and documentation. Do
> not limit the investigation to 'built-in'. Retain legitimate guarantees through the already established integrity,
> dependency, activation and authorisation mechanisms. Do not replace the historical classification with another tier
> system. Coordinate with Open Packs and affected consumers regarding contract evolution. Prefer coherent removal over
> a series of accommodations around obsolete semantics. Determine whether the existing S2 undertaking is sufficient
> before proposing a separate Mission. No unnecessary compatibility machinery."

It agrees with Wayfinder D3 (`architect-handover-2026-12-21-keystone-consolidated.md`, D3, at `22d0b7f`). Designations
"may be descriptive labels", but nothing requires one. D3 also keeps "genuine read-only guarantees", which here are
ADR-0081's read-only storage location, not a level.

The ruling also answered S1's calls in this session:

- S1 retires the registration restriction.
- S1's DC2: `level` is removed from `PackRegistration`, not widened to admit `built-in`.
- The docs speak of "registering the foundation packs", which are ordinary packs.

**DC-20, Decided later the same day (question dialog in the dispatcher session, relayed by the dispatcher; Decision
Moment `01MACX4BYA1R58WBFKGNPF9ZV1`):** "Leave it migrated as a label, similar to the pack description: no impact, but
convenient. it can be handy for display purposes."

- A stored or authored `pack_level` is neither refused nor stripped.
- It stays as a free, non-semantic display label, like a pack's description (its `README.md`, the pack document).
- Nothing in composition, precedence, registration, access or integrity may read it.

So the pack level is retired as a **concept**: no tier, no behaviour, no placement, no `PackLevel` vocabulary. Its
authored field survives as a label, which D3 explicitly allows ("They may be descriptive labels"). §14.2 to §14.6 are
re-derived under that answer.

### 14.2 Inventory

Measured on the mission branch after merging `origin/main` at `9fbba9043` (with ADR-0093 and #840), and on Open Packs
`origin/main` `e193c039`. Rows marked (R) were added by the independent review of `dbf2ebd63` (§13). The last column
gives each row's fate under DC-20.

| Class | Where | Count | Fate under DC-20 |
|---|---|---|---|
| **Composition and precedence** | `LayerMerge`, `PackCompositionResolver` (contests, `settle`, `presetContests`, `STABLE_ORDER`, `LEVEL_VIOLATION`, `rank`), `EdgeIndexRules` text, `InForceResolution.inRuledOrder`, `EffectiveReadService.outOfForce`, `EffectiveSet` orders, `GraphProjection`, `EffectivePromptQuery.ORDER`, `ClosureQueries.winningPresets`, `ActivationImpactAdapter.differs` | 14 classes (§7) | Goes |
| **Closure digest** (R) | `ClosureQueries.closureFingerprint` (`:323-324`) digests each pack's level. The `charter-closure/v1` tag is documented as "configured id and level" in 18 contract and doc files (for example `ActivationSkippedReport.yaml:37-43`, `ActivationTensions.yaml:40`) | 1 class, 18 files | The level goes, and the tag becomes `charter-closure/v2` (DC-25) |
| **Placement and storage** | `StorageRootLocations` (the level from `pack_level` at `:509-523`, org by default; built-in first at `:168`), `PackLocation`, `ConfiguredPack`, `PackRoot`, `DomainRoundTrip:539`, pack-doctor `Arguments` (`--pack <dir>[:<level>]`), pack-doctor `ConfigRoot.java:16`, `:49` and packs `ConfigRoot.java:12`, `:18` (javadoc, R) | 8 classes | Goes. A pack is served by its directory and listed by configured id |
| **Registration and access** | After S1 (#843): only `PackRegistrationService.requireSameIdentity`'s level clause (S1 DC4). `ReadOnlyLevel`, `PackSummaryQuery`'s built-in `404` and `PackRegistration.level` are gone | 1 clause | S2 removes the level clause; the `pack_id` clause reads the raw identity (DC-24) |
| **Mutability and integrity** | Only via `ReadOnlyLevel` (S1); C21 and C22 act by builds-on | 0 after S1 | Nothing reads it. `MutabilityLevel` (open, extendable, locked) is integrity, not a pack level, and is out of scope |
| **Descriptor pass-through** | `PackDescriptor.declaredLevel`, `PackDescriptorReader`, `PackDescriptorDso`, `YamlSerializationStrategy:127`, `Precedence.java:26` (the field order on write, R), `DomainRoundTrip` | 6 classes | **Stays as pass-through**: the label is read, stored, round-tripped and written as authored, typed as a free string (DC-3) |
| **Display** | The `level` member of 17 charter schemas that `$ref` `PackLevel.yaml`, the carriers `MergedClosure.Winner`, `EffectiveHeldWinner`, `EffectiveArtifactRead`, `EffectivePrompt.Fragment`, `MergedSnapshot`, `VocabularyTerm`, `ActivationArtifacts`, `EffectiveProfileRead`, the routing catalogue and their mappers; pack-doctor `ReportWriter.java:90` (R); `scripts/ci/generated-client/exercise.py:147-158`, run by `service.yml:257` (R) | 17 schemas, about 15 classes, 1 CI script | `PackLevel` goes. The label is answered once, on `OfferingPack`, as an optional string; the per-artifact reads drop `level` (DC-23) |
| **Diagnostics** | `PACK_LEVEL_MISSING` (11 uses), `PACK_LEVEL_MISSING_VIOLATION` (3), `PACK_LEVEL_MISMATCH` (8), `ORG_FRAGMENT_MISSING`, `PackSetCheck`'s `NO_LEVEL`, `DiagnosticCode.pack_level_missing`, `planted/core-verdicts.json` plants | 4 codes, 4 classes | Goes. A label can be neither missing nor mismatched |
| **Contract shape** | Charter: `PackLevel.yaml`, its 17 refs and `_index`; `CharterRefusalCode` `pack_level_violation` and `pack_level_mismatch`; `DiagnosticCode` `pack_level_missing`; 25 examples with 46 `level:` members. Packs: `pack_level` (`:45`), its conditional requirement (`:159-175`), the descriptions (`:5`, `:57`, `:86`), and the kind name `org-fragment` | — | `PackLevel` and the 3 codes go. `pack_level` becomes an optional free-string label (DC-3). `schema_version` is a required `"2.0"` (DC-12). The kind becomes `drg-fragment` (DC-21) |
| **Stored material** | Flat configuration root; the version history and activations carry no level; stored `pack.yaml` files declare `pack_level` | every stored pack | No layout or level migration. Pre-2.0 descriptors are refused with a named remedy until their 2.0 release is registered (§14.4) |
| **Authored descriptors** | Charter example packs 8 of 8; 91 test resources; 585 `pack_level:` lines in 91 feature files; 71 Java tests embedding it; 13 scripts; Open Packs 19 of 19 | — | `pack_level` lines stay as labels. Every `pack.yaml` gains `schema_version: "2.0"`, by a committed script (§8) |
| **Tests (code)** | After S1: 191 Java test files name `PackLevel` (1,298 constants), mostly through `ConfiguredPack(id, level)`; `client-java/AdditiveMinorTest` | 191 files | Mechanical change (the constructor and enum go), by a reproducible script (§14.5) |
| **Docs and records** | 63 docs files (15 ADRs), the glossary source, 8 diagrams, and `docs/guides/check-packs.md`'s 5 `--pack …:<level>` examples | 63 files | Rewritten: no tiers. `pack_level` is described as a label |
| **Open Packs readers** | `charter_service_check.py` (`:16-21`, `:430-450`, `:545`); the cross-pack house rule "an id re-declared by a pack of another level"; about 8 docs | 3 scripts, about 8 docs | §14.6 |
| **Core** | rc9: `charter/offering/packs/pack_descriptor.py:88` is `extra="forbid"` and models no `schema_version` and no `depends_on`, so it **already cannot read Open Packs' current packs**; its org loader (`org_pack_loader.py:654-666`) tolerates an absent `pack_level` (the review's reading of Core, not checked in this session: no local clone) | — | §14.6 |

### 14.3 What replaces each role

No new tier is introduced.

| Role | Replaced by | Guarantee lost? |
|---|---|---|
| Precedence, contests, settlement, preset selection, the floor | Dependency and explicit entries (§3, §6), under integrity (C21, DC-5) | No protected guarantee. Unrelated packs no longer win by level, by intent (§8) |
| `LEVEL_VIOLATION` | Nothing. The dependency direction is the author's; cycles are still refused | "A foundation pack never depends on an extension": a tier rule nothing relies on (endorsed by the review) |
| Placement and the built-in sort | The pack's directory, and the configured id for order. Storage writability stays ADR-0081's read-only location (D3's "genuine read-only guarantee") | None |
| A replace keeps the level (S1 DC4) | Its `pack_id` half stays | None: the label may change on a replace, like any authored text |
| The closure digest's level input | Nothing. The pack's own fingerprint already covers its `pack.yaml`, label included | None. The tag version changes (DC-25) |
| Display of a tier | The label, as authored, on `OfferingPack` (DC-23) | None |
| The level diagnostics and `ORG_FRAGMENT_MISSING` | Nothing | Warnings only |
| The Open Packs house rule on re-declaration across levels | The bare-redefinition refusal (a1, §3), which the compose now makes | None (endorsed by the review) |

### 14.4 Stored material and the upgrade path (review H1, under DC-12)

**What is decided.**

- DC-12 ("Update the schema …"): `schema_version` is a required `"2.0"`, with no compatibility layer on this RC line.
- DC-20: `pack_level` is a free label and is never refused for its value.

So a stored descriptor is invalid after the upgrade **only** because it is not `"2.0"`, or because it carries an old
settlement entry. There is no layout migration: the configuration root is flat, and the version history and
activations carry no level and no schema version.

**1. Reads and composition refuse an old descriptor clearly.**

- A closure that holds a stored pack whose `pack.yaml` is not `schema_version: "2.0"` is refused with the existing code,
  `pack_unreadable` (`500` on a read; `422` where a write proposes the closure, as for any unreadable pack). The
  violation is at `/schema_version`, or at `/overrides/<n>` for an old entry.
- The detail names the remedy: "`pack.yaml` of `<pack>` declares schema_version `<value or none>`; this service reads
  `2.0` (ADR-0095). Register this pack's schema_version 2.0 release, at a newer `pack_version`, or remove the pack."
- A closure that does not hold the pack is not judged (C4), so only activations that use it are affected.

**2. Registering the 2.0 release over it works: DC-24, specified exactly.** When a stored pack's `pack.yaml` fails the
descriptor schema, the registration and removal paths read **only** these scalar fields from its raw YAML mapping, with
the parser guards storage already uses for placement, and never the schema-bound descriptor:

- `pack_id`, `name` and `pack_version`;
- each as a string, as written, or absent.

No other field is read, and nothing of the old shape's meaning. So it is no legacy reader. Every gate a replace passes
(`PackRegistrationService.decide`, `:407-440`) is covered:

| Gate | Reads of the stored pack | Under DC-24 |
|---|---|---|
| Writable location (`requireWritableLocation`) | The location only | Unchanged; see 4 below |
| Case twin | Directory names | Unchanged |
| `If-Match` / `If-None-Match` | The stored revision (file digests) | Unchanged: no descriptor read |
| Identity (`requireSameIdentity`, `:493-505`) | The stored `pack_id` | Raw `pack_id`. If it is absent or not a ULID, the replace is refused `409`, naming the remedy "remove the pack, then register it" (ADR-0081 D6 removal reads leniently already, `PackUninstallService:188-200`) |
| Uniqueness (`requireFreePackId`, `requireFreeName`, `:506-543`) | Every **other** stored pack's `pack_id` and `name` | Raw identity for every unreadable other pack. This **fixes the silent skip** (the review's H1, second half): a pack whose descriptor cannot be read still holds its `pack_id` and name. A pack with no readable raw identity holds none, as today, and is named in a log line |
| Version rule (`applyVersionRule`, `requireNewer`, restore, `replacedOf`, `:573-620`) | The stored `pack_version` and the history | Raw `pack_version`. The 2.0 release needs a newer `pack_version` (IC-16: one label never names two contents), or it restores the recorded content of the same version (ADR-0093) |
| Mutability gate over the packs it builds on | The dependencies' policies | Unchanged. A dependency that is itself pre-2.0 refuses the write `pack_unreadable`, naming that dependency, so packs are re-registered dependencies first |
| Inbound references | Other packs' references to this one | An unreadable other pack contributes no references, as today |
| Impact check (`ClosureImpactCheck`, `:294-335`) | The closures holding the pack, before and after | **Before:** a closure that was broken already has no before-view (`viewBefore`, `:722-734`, unchanged). **After:** a fault whose only cause is another stored pack's pre-2.0 descriptor does **not** refuse the write: the closure stays broken for that other pack, and the notices name it. Without this, re-registering a dependency would be refused for a dependent that is still pre-2.0, which is a deadlock |

The order of re-registration is **dependencies first**. That is the order of a pack set's release, so Open Packs'
release order serves it.

**3. The consequence, stated in the Breaking fragment.** After upgrading the service, every stored pack must be
re-registered at `schema_version: "2.0"` (or re-placed, for a read-only location) before any closure holding it is read.
Until then, those closures answer `pack_unreadable` with the remedy.

**4. Packs in a read-only location** (ADR-0081: a built-in location, or a pack domain linked from outside the
configuration root, `StorageRootLocations.java:326-334`) cannot be registered over.

- Their remedy is to **re-provision the location** with the 2.0 release, outside the service.
- D3's "do not require … direct storage manipulation" concerns ordinary registration. A read-only location is
  operator-provisioned by definition, and its operator already places its files directly.
- This applies **only** to read-only locations. Every writable pack's remedy is registration.

**5. No startup migration, no reader of the old shape, no deprecation window.** These are RCs (DC-12).

### 14.5 Sufficiency (DC-19, Decided: "One Mission, separate retirement lane")

S2 is widened with WP07 and WP08, delivered as one pull request and one release (Decision Moment
`01MACX470KE54X5W63AAP7B7BP`). The reasons in favour stand:

- the same classes and fixtures;
- one descriptor change;
- one Open Packs follow-up;
- one client regeneration.

Under DC-12 and DC-21 every `pack.yaml` and every `org-fragment` reference changes, though `pack_level` lines stay.
All of it is done by committed, re-runnable scripts in WP08 (§8).

**Order (review M2).** The lanes are serial, not parallel, because WP02 to WP04 rewrite classes that read the level
until WP07 removes it:

**WP01 → WP02 → WP03 and WP04 → WP07 → WP08 → WP05 → WP06 (records, last).**

The replace-over-an-invalid-descriptor test (DC-24) belongs to WP07.

**Review shape** (endorsed by the review):

- Each work package is a separately reviewable commit.
- WP08's mechanical change is produced by a script committed with it (for example `ConfiguredPack(id, PackLevel.X)` →
  `ConfiguredPack(id)`), which a reviewer can re-run and diff.

### 14.6 Open Packs and Core

**What the Charter release changes for Open Packs (DC-12, DC-21, DC-23):**

- **There is a red window.** A service of this release refuses every current Open Packs pack, because none declares
  `schema_version: "2.0"` (9 are unversioned, 10 are `"1.0"`).
- `validate_pack_schemas.py:223` would fetch an `org-fragment.schema.json` that no longer exists.
- `charter_service_check.py`'s level assertion keeps holding (`OfferingPack.level` mirrors the label), but it never
  runs: the packs are refused first.
- So Open Packs' `charter-track` against Charter `main` goes red from the moment S2 merges until S4 is released. Its
  pinned release stays green.
- **The process** (review L3):
  1. Open Packs prepares S4 green against the S2 pull-request head (`charter-track` supports `pull/<n>/head`).
  2. Charter merges S2 and tags the release.
  3. Open Packs merges and releases S4 right after the tag. The `charter.lock` bump is manual.
  4. Charter's release notes name the minimum Open Packs release.
  5. Deployments upgrade the service and register the S4 packs, dependencies first (§14.4).
- **Order: Charter's tag first, then Open Packs' release.** Open Packs cannot move first: its pinned schema's
  `schema_version` const is `"1.0"`.

**What Open Packs changes in S4 (`open-packs#TBD-s4-retire-pack-level`), in one release:**

- move all 19 `pack.yaml` files to `schema_version: "2.0"`, at a newer `pack_version` each (IC-16; §14.4);
- adopt `drg-fragment` in `validate_pack_schemas.py` and anywhere it names the kind (DC-21);

- retire the cross-pack house rule "an id re-declared by a pack of another level", which the bare-redefinition refusal
  replaces;
- rewrite the tier docs (`overview.md`, `contracts/index.md`, the glossary's "Pack tier", `organisations/index.md`,
  `compose-packs.md`, `author-a-charter-pack.md`, `packs/index.md`, `validate-a-pack.md`), so that `pack_level` is a
  display label and "the foundation packs" are ordinary packs;
- drop the level comparisons and level-based selections in `charter_service_check.py` (S1 already makes every pack
  registrable);
- **rename the aggregator pack named `built-in`** (DC-22, Decided: "Rename it in the Open Packs follow-up", Decision
  Moment `01MACX4H4SB403CPXH94TC7Z26`). Open Packs proposes the new name and keeps the `pack_id`.

**What Open Packs need not change:** the `pack_level` lines in its 19 packs, which stay as labels (DC-20).

**Core:**

- **Reading `pack_level` stays harmless.** The field remains in `pack.yaml` as a label, and Core's org loader already
  tolerates its absence (review NIT).
- **Core's own `PackTier`,** if it drives behaviour, is Core's to retire under the same ruling. Nothing in Charter's
  release forces it.
- **Core must regenerate its client:**
  - the `PackLevel` enum is gone;
  - `OfferingPack.level` becomes an optional string;
  - the per-artifact reads have no `level`;
  - `pack_level_violation`, `pack_level_mismatch` and `pack_level_missing` are gone;
  - the closure tag is `charter-closure/v2`.
- **Core's rc9 descriptor model already cannot read Open Packs' packs** (`extra="forbid"`, no `schema_version` or
  `depends_on`). That is Core's existing gap, not S2's.
- The Core item is filed in `open-kitty/spec-kitty` by the dispatcher.

### 14.7 Assurance machinery (the Operator's direction of 21 December, R10)

Given later on 21 December and relayed by the dispatcher. **Decided.**

> "Proceed with the existing S1–S4 arrangements, ensuring S2 eliminates semantic pack levels throughout the
> implementation, contracts, documentation and assurance machinery. In particular, reassess #823's strengthened
> built-in-first ordering test against its underlying fingerprint determinism guarantee. Preserve the guarantee, not
> the historical ordering. No additional remediation undertaking is commissioned. We are pausing further architectural
> modelling until Saving Grace lands and Operation Crossroads returns its findings."

S2 therefore adds no design question beyond S1 to S4. The calls below are Charter's, and none goes to the Operator.

**Inventory of the assurance machinery that asserts level semantics** (grep-based, on the mission branch):

| Machinery | Where | Count | Fate |
|---|---|---|---|
| Unit tests whose names assert a level outcome | Methods naming a level, `BuiltIn`, `OrgPack`, `ProjectPack` and the like | 146 methods in 76 files | **Composition outcomes** (a project copy over an org copy, same-level contests) are rewritten to the dependency guarantee they protect, in WP02 to WP05. **Placement and level reads** are rewritten to the label pass-through, or retired with the level. **Level diagnostics** are retired with their codes |
| Tests that only construct a level | `ConfiguredPack(id, PackLevel.X)` and the like | 190 files, 1,298 constants | WP08's script, with no assertion change |
| Refusal and code tables | `ReservedRefusalCodesTest`, `PackCodesCoverageTest`, `PlacementCodesCoverageTest`, `PackCodes`, `RefusalHandler` status table | 5 | The retired codes leave the tables. The tests still guard the table's agreement with the contract |
| Architecture rules | `HexagonalArchitectureTest:2159-2172`, which fixes where `PACK_LEVEL_MISSING` and `PACK_LEVEL_MISMATCH` may be named | 2 rules | Retired with the codes |
| Wire and contract parity | `WireTokenParityTest:257-260` (the level on the wire); `scripts/ci/generated-client/exercise.py:147-158`, run by `service.yml:257` | 2 | Rewritten to `OfferingPack.level` as an optional label, and the per-artifact reads with no `level` (DC-23) |
| Golden and corpus parity | `CompositionGoldenTest` with `golden/composition.json` (7 level entries), `GraphFaultParityTest`, `DoctrineValidationParityTest`, `MissionTypeCorpusTest`, `MissionTypeHoldingCorpusTest` | 5 tests | The level entries leave the golden file; the corpora keep `pack_level` lines as labels |
| Core-parity plants | `PlantedParityTest` with `planted/core-verdicts.json` (`PACK_LEVEL_MISSING` at `:1181-1213`) | 1 plant | Kept as Core's recorded verdict; the expectation records Charter's deliberate difference, with a divergence entry |
| Contract scenarios | 9 feature files assert a level in answers; 3 assert a level code | 9 files | Level answers are rewritten to the label on `OfferingPack` or dropped; level-code scenarios are retired |
| CI | `service.yml:319-361` (pack-doctor runs "each at its declared level", comments); `exercise.py` (above) | 2 places | The comments and the call are rewritten; pack-doctor takes no level |
| Divergence register | `docs/conformance/divergences.yaml`, read by `DivergenceRegisterTest`: DIV-218, DIV-219 and DIV-225, plus the level entries | about 4 entries | Reworded or retired (§9) |
| Listing order | `StorageRootLocations.java:168` (built-in first) and ADR-0038 line 126 ("built-in first, then by name"); `StorageRootLocationsTest` (`everyDirectoryIsAPackAtTheLevelItDeclares`, and `:338`'s `containsExactly` with built-in first) | 1 sort, 2 tests | §14.8 |

**The Operator's qualification of the S2 scope** (21 December, relayed by the dispatcher; Decision Moment in
`decisions/`). It is a qualification of S2's scope, not a new commission. It cites PR #823 and Wayfinder's
`knowledge-establishment-and-guidance.md#composing-packs`, and the specimen is recorded in Common Ground under
Structural Ossification:

> "Charter #823 strengthened a listing-order test specifically to verify built-in-first ordering. This protects an
> incumbent structural assumption that Keystone D3 and Q1 explicitly retire. During S2, identify and retire tests,
> fixtures, assertions and contract scenarios that enforce the obsolete semantic pack-level model, including
> built-in-first sorting, level-based precedence and level-specific refusals. Preserve legitimate guarantees, such as
> deterministic fingerprint calculation, through verification of the actual required properties. Do not accommodate
> superseded tests by reproducing the obsolete implementation."

**Named explicitly, beyond the Java tests** (WP08 retires or rewrites each; WP07 replaces #823's test):

- **Contract scenarios** (`contracts/charter/scenarios/*.feature`):
  - the level-refusal scenarios in `errors.feature`, `activation-write-proposed-packs.feature` and
    `composition.feature` (`pack_level_violation`, `pack_level_mismatch`, `pack_level_missing`) are retired;
  - the scenarios whose outcome is level precedence (a later or nearer level wins, a layer override across levels)
    are rewritten to dependency and explicit entries, or to the refused contest. The candidates are `layer-merge.feature`,
    `composition.feature`, `closure-faults.feature`, `effective-graph-and-context.feature`, `effective-glossary.feature`,
    `effective-agent-profile.feature`, `agent-profile-reads.feature`, `profile-selection.feature`,
    `effective-assets-and-skills.feature`, `vocabulary.feature`, `step-enhancement-compose.feature`,
    `step-enhancement-slots.feature`, `activation-deny-satisfied.feature`, `pin-and-verify.feature`,
    `source-trust.feature` and `resolve-and-distribute.feature`, found by wording and each to be confirmed scenario by
    scenario;
  - any scenario that asserts built-in-first order is retired.
- **Fixtures and planted packs that exist only for level semantics:**
  - `planted/org-fragment-missing`, `planted/control-no-pack-level-on-a-bare-path` and
    `planted/control-no-generated-by-and-no-pack-level` are retired;
    *amended 2026-12-22 (WP06): `control-no-generated-by-and-no-pack-level` is kept, not retired.* It is also C8's
    plant (a shard with no `generated_by` is accepted), and with `pack_level` optional it is the plant of "a pack with
    no label is clean" and the evidence of Core's `PACK_LEVEL_MISSING` advisory, which DIV-024 now cites. Its
    expectation loses the `pack_level_missing` finding (WP08, `test-classification.md`);
  - `planted/c9-pack-version-missing-at-the-org-level` is kept for its `pack_version` subject and loses its level
    framing;
  - `load-fixtures/descriptor-pack-level-null`, `descriptor-unknown-level` and `scenario-level-mismatch` are retired,
    since a free label has no null, unknown or mismatch case;
  - `load-fixtures/descriptor-required-keys-before-level` is restated as key order without level.
- **Golden and corpus files:**
  - `golden/composition.json` (the level entries), `golden/registration-before-wp12.json` and `golden/surfaces.json`
    (the level mentions);
  - the mission-type corpora, which keep `pack_level` lines only as labels;
  - the Core-parity plant in `planted/core-verdicts.json` (§14.7 table).
- **#823's test:**
  - `StorageRootLocationsTest`'s level assertion (`everyDirectoryIsAPackAtTheLevelItDeclares`) and `:338`'s positional
    listing are retired, together with the built-in-first sort itself;
  - WP07's property test (§14.8) replaces them, verifying the fingerprint's determinism and sensitivity directly.

### 14.8 #823's built-in-first ordering and the fingerprint determinism guarantee

**What #823 pinned.** Mission `storage-profile-guarantees-01MA9NHX` (#823, merged 2026-12-20) stated G4: "The pack
domain's listing has one deterministic order: built-in packs first, then by name, whatever order the file system lists
entries in" (`spec.md:32`).

- **Why it mattered.** The listing order feeds the configured-packs fingerprint (`FileSystemPackSources.fingerprint`,
  which folds packs in listing order and is used in entity tags) and first-match lookups (`PackSummaryQuery.configuredAs`).
- **How F6 re-scoped it.** #823's own F6 re-scoped it under D3: the test reads each pack's declared level without
  asserting position, a determinism test was tried and dropped, and the built-in-first sort was left for D3's
  reconciliation.
- **What remains.** The sort (`StorageRootLocations.java:168`), and one test that still lists built-in first (`:338`,
  where built-in happens to be first by name too).

**The guarantee it protects** (G4, as #823 re-scoped it): the configured-packs fingerprint and every lookup over the
listing are deterministic.

- The same set of packs with the same content gives the same fingerprint and the same first match, whatever order the
  file system lists the entries in.
- The fingerprint changes when, and only when, the set of packs or a fingerprinted file of one of them changes.

**The change (WP07):**

- **The sort is by configured id only** (code points). The level, or the label, has no position. ADR-0038 line 126 is
  superseded.
- **The configured-packs fingerprint changes once in value**, because the fold order changes. Its inputs are otherwise
  the same, and entity tags derived from it change once. This is stated in the changelog as `### Changed` (Charter's
  call).
- **The label stays as data.** `pack_level` is part of `pack.yaml`'s bytes, so editing it changes that pack's content
  fingerprint, as editing its `README.md` would. That is a content change, rightly seen, and it reads `modified` under
  ADR-0093.
  - The label has no separate input and no position in any digest.
  - The closure digest's explicit per-pack level input goes, and the tag becomes `charter-closure/v2` (DC-25). The
    activation's closure tag therefore depends on the label only through the pack's own content.
  - An activation's tag already changes when any pack file changes, so a display label changes no tag beyond that.

**The new test (WP07, replacing the level-order assertion).** It is a property test over `StorageRootLocations` and
`FileSystemPackSources`, with a test seam that feeds the directory entries in a chosen order. That avoids #823's
finding that the file system lists in a fixed order.

1. **Order independence.** For a set of packs whose `pack_level` labels are drawn from {absent, `built-in`, `org`,
   `project`, free text}, every permutation of the entry order gives:
   - the same `all()`, sorted by configured id;
   - the same `fingerprint()` and `fingerprintOf(...)`.
2. **No label position.** A pack labelled `built-in` and named `zz` lists after `aa`. Relabelling packs without
   changing their names leaves the order unchanged.
3. **Sensitivity.** Changing one fingerprinted file, adding a pack, removing a pack or renaming a pack changes the
   fingerprint. Restoring the content restores it.
4. **Closure tag.** The same property holds for `charter-closure/v2` over a closure: listing order and roots order
   change nothing, and a content change changes it.

**Retired:**

- the built-in-first sort;
- `everyDirectoryIsAPackAtTheLevelItDeclares`, rewritten as "every directory is a pack, served by its name, its label
  passed through";
- `:338`'s positional `containsExactly`, which is restated as order-by-name.

The `storage-profile-guarantees-01MA9NHX` record gets a dated note pointing here: G4's guarantee is kept and its
level position is retired.

### §14.4 addendum (runner, 22 Dec, after WP07 review cycle 1)

- **Raw `pack_version` on replace.** When the stored descriptor is invalid, a replace also refuses (409, remedy "remove the pack, then register it") if the raw `pack_version` is absent or not PEP 440. The version rule has nothing to compare otherwise; the reviewer probed the remedy end to end. This is not a compatibility reader: it reads identity only.
- **The impact-check exception is narrow.** For the impact check, a closure is composed with a stored pre-2.0 pack treated as absent. Only the fault caused by that absence (the missing dependency) is excused and named in `packsAwaitingUpgrade`; any other fault the write causes refuses as usual. A pre-2.0 pack's own `depends_on` is never read raw. `packsAwaitingUpgrade` names every stored pack whose closure the write could not be judged for because its descriptor predates 2.0.
- **Only a pack that builds on the absent pack is excused (review C1, 23 Dec).** What a readable pack declares about a pre-2.0 pack (an edge to it, an `overrides` entry naming it, a reference qualified with its name) is left out only when that pack's own builds-on closure, as declared, reaches a pre-2.0 pack. The walk ends at a pre-2.0 pack, whose `depends_on` is never read, so what lies beyond it is unknowable: a pack whose closure reaches any pre-2.0 pack, directly, through a readable pack or through another pre-2.0 pack, may build on every pre-2.0 pack, and what it declares about each is left out (review F1, 23 Dec). A pack whose closure reaches no pre-2.0 pack keeps the entry and is refused as the compose refuses it; the written pack keeps everything, since it builds on no pre-2.0 pack.
- **Removal beside a pre-2.0 pack (review C2, 23 Dec; the runner's decision, for the Architect to confirm).** When a removal is judged, another stored pack whose descriptor predates 2.0 contributes no dependents: its closure is refused on every read until its 2.0 release is registered, and that registration judges its `depends_on` again. Nothing of its old shape is read. Any other unreadable pack still fails the removal closed. Without this, two pre-2.0 packs would block each other's removal, the remedy their refusal names.
- **What predates 2.0 (review C4, 23 Dec).** A descriptor predates 2.0 when it declares no `schema_version`, or a version string below `"2.0"` (`"1.0"`, `"1.2"`). A later version is unreadable like any schema fault and is not excused; an unquoted `schema_version: 2.0`, a YAML number, is refused `pack_unreadable` with the remedy to quote it.
