### Changed

- The effective agent profile (`getEffectiveAgentProfile`) answers the profile's own `schemaVersion`: a
  specialization no longer inherits it from its ancestors, and an enhancer written at another schema version is no
  longer refused with `profile_enhancement_drops_field` (ADR-0078, amendment of 2026-12-20).
