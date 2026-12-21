# Decision Moment `01MABM251HFXPH9D0TXGB7YQA1`

- **Mission:** `pack-modified-since-registered-01MABJMV`
- **Origin flow:** `plan`
- **Slot key:** `plan.design.delete-answer`
- **Input key:** `delete_answer`
- **Status:** `resolved`
- **Created:** `2026-12-21T06:19:14.353107+00:00`
- **Resolved:** `2026-12-21T06:19:16.204247+00:00`
- **Opened by:** `architect-alphonso`
- **Other answer:** `false`

## Question

Design §11 D3: deletePackArtifact and deletePackRelationship answer 200 PackContentRemoved (Breaking, reversing DM-01M6TQ62HXYF362GAFS2BZ3PGF), Prefer: return=representation, or 204 kept?

## Options

- 200 with notices, reverse DM
- Prefer: return=representation
- 204 kept
- Other

## Final answer

200 with notices, reverse DM (Operator, 2026-12-21, relayed by the dispatcher): the per-artifact and relationship DELETEs answer 200 PackContentRemoved, Breaking; this supersedes DM-01M6TQ62HXYF362GAFS2BZ3PGF (ADR-0065 D4 'answers 204'). Whole-pack deletePack stays 204. Releases after rc.7.

## Rationale

_(none)_

## Change log

- `2026-12-21T06:19:14.353107+00:00` - opened
- `2026-12-21T06:19:16.204247+00:00` - resolved (final_answer="200 with notices, reverse DM (Operator, 2026-12-21, relayed by the dispatcher): the per-artifact and relationship DELETEs answer 200 PackContentRemoved, Breaking; this supersedes DM-01M6TQ62HXYF362GAFS2BZ3PGF (ADR-0065 D4 'answers 204'). Whole-pack deletePack stays 204. Releases after rc.7.")
