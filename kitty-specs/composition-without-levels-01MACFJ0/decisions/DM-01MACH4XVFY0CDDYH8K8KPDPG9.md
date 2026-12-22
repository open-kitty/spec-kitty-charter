# Decision Moment `01MACH4XVFY0CDDYH8K8KPDPG9`

- **Mission:** `composition-without-levels-01MACFJ0`
- **Origin flow:** `plan`
- **Slot key:** `plan.settlement.integrity`
- **Input key:** `dc5_settlement_integrity`
- **Status:** `resolved`
- **Created:** `2026-12-21T14:47:34.000027+00:00`
- **Resolved:** `2026-12-21T14:47:36.547315+00:00`
- **Opened by:** `cli`
- **Other answer:** `false`

## Question

DC-5: may a settlement displace a contestant copy that is not open?

## Options

- (a) only an open copy
- (b) ungated
- (c) gate only locked

## Final answer

Architect, 21 Dec, question dialog, relayed by the dispatcher: "(a) Only an open copy". A settlement may displace only a copy that is open along the closure without the member and the settler; otherwise override_not_permitted. The consequence (extendable is the built-in default, so such contests are unsettleable) and the remedy text stand. DIV-219 retires.

## Rationale

_(none)_

## Change log

- `2026-12-21T14:47:34.000027+00:00` - opened
- `2026-12-21T14:47:36.547315+00:00` - resolved (final_answer="Architect, 21 Dec, question dialog, relayed by the dispatcher: "(a) Only an open copy". A settlement may displace only a copy that is open along the closure without the member and the settler; otherwise override_not_permitted. The consequence (extendable is the built-in default, so such contests are unsettleable) and the remedy text stand. DIV-219 retires.")
