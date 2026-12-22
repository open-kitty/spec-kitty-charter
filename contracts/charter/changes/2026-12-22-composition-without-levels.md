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
