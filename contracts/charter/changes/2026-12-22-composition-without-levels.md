### Breaking

- Packs compose by dependency, not by level (ADR-0095). The holder that builds on every other holder of an id wins;
  holders none of which builds on all the others are refused `pack_sibling_conflict` unless a pack that builds on all
  of them settles the contest, and a redefinition of an id held by a pack it builds on needs an explicit replacement
  entry. A closure in which a pack replaced another's artifact without depending on it, or redefined an id without an
  entry, is now refused, and a dependency cycle is reported before any contest. Unordered settlers that agree on the
  member pass. `pack_level_violation` is no longer raised and is gone from `CharterRefusalCode`.
- The pack level is retired from the reads. The `PackLevel` schema is removed, and so is the `level` member of
  `LayerOverrideSide`, `PackDoctorReport`'s packs, `ModelRecommendationCatalog`, `VocabularyTerm`,
  `ConsultedAgentProfile`, `EffectivePromptFragment` and every effective artifact read (`EffectiveArtifact`,
  `EffectiveArtifactRead`, `EffectiveAssetRead`, `EffectiveSkillRead`, `EffectiveRoutingCatalogRead`,
  `EffectiveGlossaryContextRead`, `EffectiveGlossaryTermRead`, `EffectiveAgentProfileRead`, `EffectiveContextArtifact`,
  `EffectiveGovernanceEntry`). A version is identified by its `packId`, which leads to the pack. `OfferingPack.level`
  is no longer required and is no longer an enum: it is the pack's own `pack_level` label as its `pack.yaml` writes
  it, an optional display string that decides nothing, absent when the pack declares none. A replaced version
  (`LayerOverrideSide`) names its pack only.
- Orders follow dependencies, not levels. Environment marks (`replacedBy`, `replacementUndetermined`) and
  `conditionallyOverriddenBy` name overriders in dependency order, then by URN (DC-14): an overrider of a pack built
  on comes first, and the overriders of unrelated packs follow the URN. `satisfiedBy`, `overriddenBy`, the overriders
  of an override not applied and the effective graph's `layerOverrides` are listings, ordered by URN or by the replaced
  pack's id. The fragments of a prompt slot follow the enhancing pack's closure order, then the enhancement id
  (ADR-0066 decision 5 as DC-11 amends it). The offering and the activation's pack list order packs no dependency
  relates by pack id.
- Consumers: regenerate your client. `PackLevel` is gone; read a pack by `packId`, and treat `OfferingPack.level` as an
  optional display label with no meaning. A client that ordered or grouped by level orders by dependency instead.
  Two examples are renamed: `Offering.three-levels` is `Offering.three-packs`, and `EffectiveStepPrompt.three-levels`
  is `EffectiveStepPrompt.closure-order`.
- The last level codes are gone: `pack_level_mismatch` from `CharterRefusalCode` and `pack_level_missing` from
  `DiagnosticCode`. A `pack_level` is a label, so it can be neither missing nor mismatched.
- The prompt-slot warning is retired. Every readable pack descriptor is `schema_version` `"2.0"`, so a step prompt's
  slot that holds text is always refused at load (`prompt_slot_not_empty`, a violation of `422 validation_failed` at
  registration). `prompt_slot_not_empty` is gone from `DiagnosticCode`, and `EffectiveStepPrompt` has no
  `diagnostics` member; the `EffectiveStepPrompt.legacy-slot` example is removed.
- The closure digest is `charter-closure/v2`: the configured id of each pack of the activation's closure and those
  packs' files, with no level. Every `governanceFingerprint` derived from it changes once (DC-25).
- A closure that holds a stored pack whose `pack.yaml` is not `schema_version` `"2.0"` answers `pack_unreadable`
  (`500` on a read), its violation at `/schema_version`, its detail naming the remedy: register the pack's 2.0
  release at a newer `pack_version`, or remove the pack; for a pack in a read-only location, re-provision the
  location. A registration goes over such a pack by its raw `pack_id`, `name` and `pack_version` (DC-24).
