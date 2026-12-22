### Changed

- A re-send of the stored content is refused `500 pack_unreadable` when the pack's version history cannot be read, a
  dry run's included, where it answered `unchanged` (Operator decision, 2026-12-22; ADR-0093 decision 2: a history
  that cannot be read is never read as empty). Matching content does not establish the registration while the history
  cannot be read. Nothing is written, and the unreadable history is kept as it is. Every other upload was already
  refused so. No shape changes.
