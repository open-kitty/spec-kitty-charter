# Data model

All of these are derived on every compose and never stored, except the descriptor entries and, under DC-2 (a), an
activation's applied presets.

## Descriptor (`pack.yaml`, packs contract)

| Member | Type | Rule |
|---|---|---|
| `schema_version` | unchanged | DC-12 (b): the closed schema itself refuses the old `overrides` form |
| `depends_on[]` | `{pack_id, range}` | Unchanged (DC-4 (a)). `pack_level` is no longer required beside it |
| `overrides[]` (replacement) | `{artifact, replaces, version}` | The declaring pack holds `artifact` and builds on `replaces`, which holds it. `(artifact, replaces)` is unique in the descriptor |
| `overrides[]` (settlement) | `{artifact, member, version}` | The declaring pack holds no copy of `artifact`. `(artifact, member)` is unique, so one pack may settle a holder contest and a change contest of one id; never beside a replacement on the same artifact |
| `pack_level` | optional label | Where storage places the pack; a replace keeps it. It decides nothing in composition (DC-3 (a)); `pack_level_missing` is gone |

## Derived per artifact id `u` in an acyclic closure `C`

| Entity | Definition |
|---|---|
| holders `H(u)` | The packs of `C` that hold `u` (referable artifacts, as today). A step is decided by its mission type |
| `a < b` | `b` builds on `a`: `a` is in `b`'s transitive `depends_on` ∪ `parent_pack` reach within `C` |
| contestants `T(u)` | The maximal holders, `{h ∈ H | ¬∃h' ∈ H. h < h'}` |
| winner | The single member of `T(u)` when `|T| = 1` |
| directly replaced copies of `h` | `{q ∈ H | q < h ∧ ¬∃r ∈ H. q < r < h}`. Each needs a replacement entry from `h` |
| maximal changers `Tc(u)` | The packs whose artifacts `overrides`-edge `u` that no other such pack builds on; a separate contest when `|Tc| ≥ 2` |
| counting settlers `S(u)` | The declarers of a settlement on `u` naming a member of `T` (or `Tc`), each building on every member of it. Other settlements are ignored, and named only if the contest stays unsettled |
| deciding settler | The single maximal member of `S(u)` (a5); otherwise the closure is refused |
| replaced version (`LayerOverride`) | `{artifact, winner: {packId}, loser: {packId}}`, one per copy not in force that a replacement entry replaced; the winner side names the copy in force. A copy displaced by a settlement has none |
| step `action:M/s` | Follows `M`: from `M`'s winner or settled member when it holds `s`, else from the maximal holder of `s` below it, else none |

## Presets

| Entity | Definition |
|---|---|
| applied copy of preset `π` | The copy of the holder that builds on every other holder of `π`. Two unordered holders are refused |
| floor `Req₀(C)` (DC-2 (b), recommended) | `⋃ {must(c) | c a copy in C of a preset, gov(c)}`: every governing copy, no level |
| floor `Req₀(D, C)` (DC-2 (a)) | `⋃ {must(c) | c a copy in C of π, π ∈ applied(D), gov(c)}`, with `applied(D)` stored on the activation |
| `Req` | `Req₀ ∩ H(C)`. The rest is reported as `requiredNotHeld` |

## Invariants

- No answer depends on pack level, listing order or closure order. The closure order only names packs in refusals
  and orders lists.
- A copy wins only as the winner or as the member of the deciding settlement. Every other copy is replaced or displaced,
  and each displacement passes the integrity gate.
- A dependent's copy of a preset never removes a must-have item that a copy below it requires.
