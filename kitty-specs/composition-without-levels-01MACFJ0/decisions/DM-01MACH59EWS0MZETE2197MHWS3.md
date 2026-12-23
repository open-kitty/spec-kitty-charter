# Decision Moment `01MACH59EWS0MZETE2197MHWS3`

- **Mission:** `composition-without-levels-01MACFJ0`
- **Origin flow:** `plan`
- **Slot key:** `plan.overrider.order`
- **Input key:** `dc14_overrider_order`
- **Status:** `resolved`
- **Created:** `2026-12-21T14:47:45.884215+00:00`
- **Resolved:** `2026-12-21T14:47:47.852107+00:00`
- **Opened by:** `cli`
- **Other answer:** `false`

## Question

DC-14: the overrider order that decides environment marks (#439)

## Options

- (a) URN only
- (b) dependency order, then URN
- (c) dependents first, then URN

## Final answer

Operator, 21 Dec, question dialog, relayed by the dispatcher: "(b) Dependency order, then URN". The overriders that decide environment marks are ordered by dependency (an overrider of a pack built on first), then URN. Amends the operator ruling of 2026-11-12 on #439.

## Rationale

_(none)_

## Change log

- `2026-12-21T14:47:45.884215+00:00` - opened
- `2026-12-21T14:47:47.852107+00:00` - resolved (final_answer="Operator, 21 Dec, question dialog, relayed by the dispatcher: "(b) Dependency order, then URN". The overriders that decide environment marks are ordered by dependency (an overrider of a pack built on first), then URN. Amends the operator ruling of 2026-11-12 on #439.")
