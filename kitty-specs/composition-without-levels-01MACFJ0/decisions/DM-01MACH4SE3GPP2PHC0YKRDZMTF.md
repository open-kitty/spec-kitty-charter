# Decision Moment `01MACH4SE3GPP2PHC0YKRDZMTF`

- **Mission:** `composition-without-levels-01MACFJ0`
- **Origin flow:** `plan`
- **Slot key:** `plan.floor.reach`
- **Input key:** `dc2_floor_reach`
- **Status:** `resolved`
- **Created:** `2026-12-21T14:47:29.475709+00:00`
- **Resolved:** `2026-12-21T14:47:31.944326+00:00`
- **Opened by:** `cli`
- **Other answer:** `false`

## Question

DC-2: which presets does the required floor cover?

## Options

- (a) only presets the activation applied
- (b) every governing copy in the closure
- (c) root packs presets

## Final answer

Architect and Operator, 21 Dec, question dialog in the Custodian Lab dispatcher session, relayed by the dispatcher: "(b) Every governing copy in closure". The floor is the union of every governing preset copy in the closure; nothing new is stored; today binding is kept. Supersedes the relayed "applied only" half of R5. No ActivationConfig.presets, no ADR-0020 ruling 3 reversal.

## Rationale

_(none)_

## Change log

- `2026-12-21T14:47:29.475709+00:00` - opened
- `2026-12-21T14:47:31.944326+00:00` - resolved (final_answer="Architect and Operator, 21 Dec, question dialog in the Custodian Lab dispatcher session, relayed by the dispatcher: "(b) Every governing copy in closure". The floor is the union of every governing preset copy in the closure; nothing new is stored; today binding is kept. Supersedes the relayed "applied only" half of R5. No ActivationConfig.presets, no ADR-0020 ruling 3 reversal.")
