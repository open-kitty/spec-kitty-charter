# Data model

## RequirementKind (new value object, `missions/domain`)

| Member | Type | Rule |
|---|---|---|
| `prefix` | string | `^[A-Z]{1,8}$`; unique within its mission type |
| `term` | term reference | `term:<context>/<term>`, optionally `<pack>::`-qualified; judged as a written reference (ADR-0053 d7): an unqualified cross-pack term or a qualified one its pack does not hold is refused; a bare term that resolves nowhere is accepted, with no holder |
| `coverage` | `Coverage` | `GATED`: every ID must map to planned work. `REPORTED`: coverage is reported only. `UNTRACKED`: declared and citable only |

## MissionType (changed)

- `requirementKinds(): List<RequirementKind>`, in authored order, empty when the file omits the field.
- Invariants:
  - prefixes are unique; a repeat is refused at `/requirement_kinds/<n>/prefix`;
  - a present list is non-empty (schema `minItems: 1`).
- `writtenReferences()` includes each kind's `term`. No derived edge.

## Wire shapes

- **Packs file:** `requirement_kinds: [{prefix, term, coverage}]`, optional.
- **Charter read:** `requirementKinds: [{prefix, term, coverage}]`, required, `[]` when none.

Exact fragments: [contracts/](contracts/) and design §3–§4.
