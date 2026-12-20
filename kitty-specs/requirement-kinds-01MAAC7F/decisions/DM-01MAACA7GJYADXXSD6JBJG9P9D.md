# Decision Moment `01MAACA7GJYADXXSD6JBJG9P9D`

- **Mission:** `requirement-kinds-01MAAC7F`
- **Origin flow:** `specify`
- **Slot key:** `specify.scope.carrier`
- **Input key:** `requirement_kind_carrier`
- **Status:** `resolved`
- **Created:** `2026-12-20T18:44:35.986369+00:00`
- **Resolved:** `2026-12-20T18:57:49.819463+00:00`
- **Opened by:** `cli`
- **Other answer:** `true`

## Question

Where does the declaration live: (A) a field on the mission-type definition, as ADR-0053 d24 / ADR-0050 d26 already ruled and #164 scopes; (B) an existing asset, template or skeleton; (C) a new artifact kind?

## Options

- A: mission-type field (prior ruling, #164)
- B: asset/template/skeleton
- C: new kind
- Other

## Final answer

Operator, 20 Dec (relayed): A + B if possible. The check/script that determines the presence/identification of the required types can be made into an asset. If these are not sufficient, reverse the recorded ruling and model a new supporting artifact kind for Mission Types (C). A squad assesses the design grounded in existing code; an architect-profile subagent writes the design for the Operator's approval.

## Rationale

_(none)_

## Change log

- `2026-12-20T18:44:35.986369+00:00` - opened
- `2026-12-20T18:57:49.819463+00:00` - resolved (final_answer="Operator, 20 Dec (relayed): A + B if possible. The check/script that determines the presence/identification of the required types can be made into an asset. If these are not sufficient, reverse the recorded ruling and model a new supporting artifact kind for Mission Types (C). A squad assesses the design grounded in existing code; an architect-profile subagent writes the design for the Operator's approval.")
