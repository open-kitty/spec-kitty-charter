# Decision Moment `01MACXQRYPD79YRV68WE5TB0B9`

- **Mission:** `composition-without-levels-01MACFJ0`
- **Origin flow:** `plan`
- **Slot key:** `plan.descriptor.schema-version`
- **Input key:** `dc12_schema_version`
- **Status:** `resolved`
- **Created:** `2026-12-21T18:27:34.486790+00:00`
- **Resolved:** `2026-12-21T18:27:37.318907+00:00`
- **Opened by:** `cli`
- **Other answer:** `false`

## Question

DC-12: schema_version in this break

## Options

- (a) require 2.0
- (b) unchanged

## Final answer

Operator, 21 Dec, question dialog, relayed by the dispatcher (against the recommendation (b)): "Update the schema, we are going to have a set of RC releases anyway, and the schema hasn't been released as a non RC relecently." schema_version becomes a required "2.0" in this break; stored descriptors and Open Packs move with it; no compatibility layer (RC line). A stored pre-2.0 descriptor is refused with a named remedy, and its 2.0 release registers over it through DC-24.

## Rationale

_(none)_

## Change log

- `2026-12-21T18:27:34.486790+00:00` - opened
- `2026-12-21T18:27:37.318907+00:00` - resolved (final_answer="Operator, 21 Dec, question dialog, relayed by the dispatcher (against the recommendation (b)): "Update the schema, we are going to have a set of RC releases anyway, and the schema hasn't been released as a non RC relecently." schema_version becomes a required "2.0" in this break; stored descriptors and Open Packs move with it; no compatibility layer (RC line). A stored pre-2.0 descriptor is refused with a named remedy, and its 2.0 release registers over it through DC-24.")
