# Data model

All of these are derived on every compose and never stored, except the descriptor entries. Nothing about applied
presets is stored (DC-2).

## Descriptor (`pack.yaml`, packs contract)

| Member | Type | Rule |
|---|---|---|
| `schema_version` | required const `"2.0"` | DC-12: earlier or absent versions are refused with a remedy (design §14.4) |
| `depends_on[]` | `{pack_id, range}` | Unchanged (DC-4 (a)) |
| `overrides[]` (replacement) | `{artifact, replaces, version}` | The declaring pack holds `artifact` and builds on `replaces`, which holds it. `(artifact, replaces)` is unique in the descriptor |
| `overrides[]` (preset replacement) | `{preset, replaces, version}` | The declaring pack holds a copy of preset `preset` and builds on `replaces`, which holds one. `(preset, replaces)` is unique (DC-7, DC-17) |
| `overrides[]` (settlement) | `{artifact, member, version}` | The declaring pack holds no copy of `artifact`. `(artifact, member)` is unique, so one pack may settle a holder contest and a change contest of one id; never beside a replacement on the same artifact |
| `pack_level` | optional free-text label (1 to 64 characters, single line) | DC-20 and DC-3 (Decided): display only, like the description; passed through; read by nothing behavioural |

## Configured pack

`ConfiguredPack(id)`: the configured identifier only. There is no configured level. The authored label travels with
the descriptor and is answered on `OfferingPack.level` (DC-23). Storage serves a pack by its directory, and
lists packs by configured id.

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
| deciding settlement | The entry of the single maximal member of `S(u)` (a5); or, when `S(u)` has several maximal members, their common member if they **agree**; otherwise the closure is refused (DC-6) |
| agree | Two settlements agree when they settle the same contest (the same `u`, and the same kind: holders or changers) and name the same `member`. Their `version` labels need not match (DC-18) |
| replaced version (`LayerOverride`) | `{artifact, winner: {packId}, loser: {packId}}`, one per copy not in force that a replacement entry replaced; the winner side names the copy in force. A copy displaced by a settlement has none |
| step `action:M/s` | Follows `M`: from `M`'s winner or settled member when it holds `s`, else from the maximal holder of `s` below it, else none |

## Presets

| Entity | Definition |
|---|---|
| applied copy of preset `π` | The copy of the holder that builds on every other holder of `π`, which must name each copy it directly replaces with a preset replacement entry. Two unordered holders are refused (DC-7) |
| floor `Req₀(C)` (DC-2, Decided) | `⋃ {must(c) | c a copy in C of a preset, gov(c)}`: every governing copy, with no level, per closure |
| `Req` | `Req₀ ∩ H(C)`. The rest is reported as `requiredNotHeld` |

## Invariants

- No answer depends on pack level, listing order or closure order. The closure order only names packs in refusals
  and orders lists.
- A copy wins only as the winner or as the member of the deciding (or agreeing) settlement. Every other copy is replaced or displaced,
  and each displacement passes the integrity gate.
- A dependent's copy of a preset never removes a must-have item that a copy below it requires, and it applies only
  with an explicit entry.

## Stored identity of an invalid descriptor (DC-24)

When a stored `pack.yaml` fails the schema, the registration and removal paths read only the raw `pack_id`, `name`
and `pack_version` scalars, each a string as written or absent. They serve the identity, uniqueness and version gates
of a replace (design §14.4), and nothing else.
