# Decision Moment `01MACH560RVZKB8N62A42NSR50`

- **Mission:** `composition-without-levels-01MACFJ0`
- **Origin flow:** `plan`
- **Slot key:** `plan.preset.entry`
- **Input key:** `dc7_preset_entry`
- **Status:** `resolved`
- **Created:** `2026-12-21T14:47:42.360642+00:00`
- **Resolved:** `2026-12-21T14:47:44.108422+00:00`
- **Opened by:** `cli`
- **Other answer:** `false`

## Question

DC-7: does a dependent same-id preset copy need an explicit overrides entry?

## Options

- (a) no entry
- (b) require an entry
- (c) refuse same-id preset copies

## Final answer

Architect, 21 Dec, question dialog, relayed by the dispatcher: "Require an entry" (departs from the recommendation (a)). A dependent same-id preset copy needs an explicit overrides entry, as a1 requires for artefacts; dependency order still orders, but alone it does not pick the copy.

## Rationale

_(none)_

## Change log

- `2026-12-21T14:47:42.360642+00:00` - opened
- `2026-12-21T14:47:44.108422+00:00` - resolved (final_answer="Architect, 21 Dec, question dialog, relayed by the dispatcher: "Require an entry" (departs from the recommendation (a)). A dependent same-id preset copy needs an explicit overrides entry, as a1 requires for artefacts; dependency order still orders, but alone it does not pick the copy.")
