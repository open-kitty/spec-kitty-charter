### Changed

- A whole-pack registration whose content equals the stored pack's is refused `500 pack_unreadable` when the pack's
  version history cannot be read, a dry run included. It answered `unchanged` in `0.2.0-rc.8`: matching content does
  not establish that the pack is registered when its history cannot be read (ADR-0093, amendment of 2026-12-22).
  Nothing is written, and the history is not read as absent. No shape changes.
