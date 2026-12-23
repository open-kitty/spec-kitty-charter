# Decision Moment `01MAG3VH57Y7MPX631T480XX7F`

- **Mission:** `composition-without-levels-01MACFJ0`
- **Origin flow:** `plan`
- **Slot key:** `plan.override.route`
- **Input key:** `override_route_acceptance`
- **Status:** `resolved`
- **Created:** `2026-12-23T00:12:12.327921+00:00`
- **Resolved:** `2026-12-23T00:12:28.930737+00:00`
- **Opened by:** `cli`
- **Other answer:** `false`

## Question

The override route: adding an overrides entry, and whether a new endpoint is needed

## Options

- Accept as designed: a descriptor decision made by a whole-pack write; later edits of the copy stay granular; no new endpoint
- Other

## Final answer

Operator, 22 Dec, question dialog in the dispatcher session, relayed by the dispatcher: "Accept as designed". Adding an override is a descriptor decision made by a whole-pack write (the overrides entry lives in pack.yaml, which only a whole-pack registration changes); later edits of the replacing copy stay granular, through the per-artifact writes; no new endpoint. Recorded in ADR-0095.

## Rationale

_(none)_

## Change log

- `2026-12-23T00:12:12.327921+00:00` - opened
- `2026-12-23T00:12:28.930737+00:00` - resolved (final_answer="Operator, 22 Dec, question dialog in the dispatcher session, relayed by the dispatcher: "Accept as designed". Adding an override is a descriptor decision made by a whole-pack write (the overrides entry lives in pack.yaml, which only a whole-pack registration changes); later edits of the replacing copy stay granular, through the per-artifact writes; no new endpoint. Recorded in ADR-0095.")
