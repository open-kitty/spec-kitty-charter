### Changed

- A whole-pack registration whose content equals the stored pack's now ends `refused`, with the problem
  `500 pack_unreadable`, when the pack's version history cannot be read, a dry run included. In `0.2.0-rc.8` (service
  `0.1.0-rc.8`) it ended as an `unchanged` success whose status read then answered `500 pack_unreadable`. Matching
  content does not establish that the pack is registered when its history cannot be read (ADR-0093, amendment of
  2026-12-22). Nothing is written, and the history is not read as absent. No shapes change.
