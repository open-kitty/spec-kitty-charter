### Changed

- `MissionGuard.configSchema` and `MissionGuardEntry.config` say where a built-in guard's config schema comes from: a
  guard implemented by `builtin:review-independent` declares no `configSchema`, and its entries' `config` is checked
  against the packs contract's published `interfaces/builtin-review-independent.config.schema.json` (#897; ADR-0054,
  Amendment 2026-12-26). No shape changes.
