# Decision Moment `01MAACA985TAE02Q1ARKE84QGY`

- **Mission:** `requirement-kinds-01MAAC7F`
- **Origin flow:** `specify`
- **Slot key:** `specify.rules.absent_field`
- **Input key:** `absent_field_meaning`
- **Status:** `resolved`
- **Created:** `2026-12-20T18:44:37.765757+00:00`
- **Resolved:** `2026-12-20T18:57:51.639640+00:00`
- **Opened by:** `cli`
- **Other answer:** `false`

## Question

When a mission type does not declare requirement kinds, what holds: the base four FR/NFR/C/SC (as #164/#826 say), or no requirement kinds at all, with no default (as ADR-0089 d2 rules for lifecycles)?

## Options

- No default: absent means none; software-dev declares its four
- Base four when absent
- Other

## Final answer

No default: absent means none; software-dev declares its four

## Rationale

_(none)_

## Change log

- `2026-12-20T18:44:37.765757+00:00` - opened
- `2026-12-20T18:57:51.639640+00:00` - resolved (final_answer="No default: absent means none; software-dev declares its four")
