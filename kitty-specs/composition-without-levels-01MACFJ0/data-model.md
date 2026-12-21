# Data model

All of these are derived on every compose and never stored, except the descriptor entries and, under DC-2 (a), an
activation's applied presets.

## Descriptor (`pack.yaml`, packs contract)

| Member | Type | Rule |
|---|---|---|
| `schema_version` | const `"2.0"` | An older value is refused (DC-12) |
| `depends_on[]` | `{pack_id, range, authored_against}` | `authored_against` is a version label, under DC-4 (b). `pack_level` is no longer required beside it |
| `overrides[]` (replacement) | `{artifact, replaces, version}` | The declaring pack holds `artifact` and builds on `replaces`, which holds it. `(artifact, replaces)` is unique in the descriptor |
| `overrides[]` (settlement) | `{artifact, member, version}` | The declaring pack holds no copy of `artifact`. At most one per artifact, and never beside a replacement on the same artifact |
| `pack_level` | optional label | Where storage places the pack. It decides nothing (DC-3 (a)) |

## Derived per artifact id `u` in a closure `C`

| Entity | Definition |
|---|---|
| holders `H(u)` | The packs of `C` that hold `u` (referable artifacts, as today). A step is decided by its mission type |
| `a < b` | `b` builds on `a`: `a` is in `b`'s transitive `depends_on` ∪ `parent_pack` reach within `C` |
| contestants `T(u)` | The maximal holders, `{h ∈ H | ¬∃h' ∈ H. h < h'}` |
| winner | The single member of `T(u)` when `|T| = 1` |
| directly replaced copies of `h` | `{q ∈ H | q < h ∧ ¬∃r ∈ H. q < r < h}`. Each needs a replacement entry from `h` |
| valid settlers `S(u)` | The declarers of a settlement on `u` naming a member of `T`, each building on every member of `T` |
| deciding settler | The single maximal member of `S(u)` (a5); otherwise the closure is refused |
| replaced version (`LayerOverride`) | `{artifact, winner: {packId}, loser: {packId}}`, one per copy the winner replaces |

## Presets

| Entity | Definition |
|---|---|
| applied copy of preset `π` | The copy of the holder that builds on every other holder of `π`. Two unordered holders are refused |
| applied presets `applied(D)` | The ids activation `D` records (DC-2 (a)) |
| floor `Req₀(D, C)` | `⋃ {must(c) | c a copy in C of π, π ∈ applied(D), gov(c)}` |
| `Req(D, C)` | `Req₀ ∩ H(C)`. The rest is reported as `requiredNotHeld` |

## Invariants

- No answer depends on pack level, listing order or closure order. The closure order only names packs in refusals
  and orders lists.
- A copy wins only as the winner or as the member of the deciding settlement. Every other copy is replaced or displaced,
  and each displacement passes the integrity gate.
- A dependent's copy of a preset never removes a must-have item that a copy below it requires.
