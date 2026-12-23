### Breaking

- Packs compose by dependency, not by level (ADR-0095). The holder that builds on every other holder of an id wins;
  holders none of which builds on all the others are refused `pack_sibling_conflict` unless a pack that builds on all
  of them settles the contest, and a redefinition of an id held by a pack it builds on needs an explicit replacement
  entry. A closure in which a pack replaced another's artifact without depending on it, or redefined an id without an
  entry, is now refused, and a dependency cycle is reported before any contest. Unordered settlers that agree on the
  member pass. `pack_level_violation` is no longer raised and is gone from `CharterRefusalCode`.
- A settlement may displace only an `open` copy (DC-5). A contest whose displaced copy is `extendable` or `locked` along
  the closure is refused `override_not_permitted` even when a counting settlement names the winner, and the refusal
  says that no settlement can displace that copy. A copy with no policy entry is `open`, but the foundation pack's
  `policy.yaml` declares `extendable` kind defaults, and a pack's policy reaches only the copies it and the packs it
  builds on hold (C22). So a contest over such a copy, held by the foundation pack or a pack it builds on, of a kind
  those defaults cover, which a settlement passed before, is now refused unless the copy is marked `open`. To pass,
  keep only one holder of the id in the activation's closure, or have the author of the displaced copy's pack mark it
  `open` in its `policy.yaml`.
- The required floor is the union of the must-have items of every governing preset copy in the closure (DC-2), not the
  items of the copy in force. A dependent's copy of a preset can add must-have items but can no longer drop one an
  upstream copy requires: the upstream items stay required, and a deactivation of one is refused
  `artifact_required` (409), naming that copy's pack. Nothing new is stored and `ActivationConfig` does not change.
  To stop requiring an upstream item, change the upstream pack's preset, or leave the pack that holds it out of the
  closure. The registration notices `floorAdded` and `floorRemoved` follow the same rule: they are now differences of
  the closure's union floor before and after the write, so an item another copy in the closure still requires is
  neither added nor removed, where they were differences of the floor of the copies in force.
- The pack level is retired from the reads. The `PackLevel` schema is removed, and so is the `level` member of
  `LayerOverrideSide`, `PackDoctorReport`'s packs, `ModelRecommendationCatalog`, `VocabularyTerm`,
  `ConsultedAgentProfile`, `EffectivePromptFragment` and every effective artifact read (`EffectiveArtifact`,
  `EffectiveArtifactRead`, `EffectiveAssetRead`, `EffectiveSkillRead`, `EffectiveRoutingCatalogRead`,
  `EffectiveGlossaryContextRead`, `EffectiveGlossaryTermRead`, `EffectiveAgentProfileRead`, `EffectiveContextArtifact`,
  `EffectiveGovernanceEntry`). A version is identified by its `packId`, which leads to the pack. `OfferingPack.level`
  is no longer required and is no longer an enum: it is the pack's own `pack_level` label as its `pack.yaml` writes
  it, an optional display string that decides nothing, absent when the pack declares none. Like `pack_level`, it is
  one line and not blank. A replaced version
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
  Three examples are renamed: `Offering.three-levels` is `Offering.three-packs`, `EffectiveStepPrompt.three-levels`
  is `EffectiveStepPrompt.closure-order`, and `AssetList.built-in` is `AssetList.baseline`, after Charter's example
  pack, now named `baseline`.
- The last level codes are gone: `pack_level_mismatch` from `CharterRefusalCode` and `pack_level_missing` from
  `DiagnosticCode`. A `pack_level` is a label, so it can be neither missing nor mismatched.
- The prompt-slot warning is retired. Every readable pack descriptor is `schema_version` `"2.0"`, so a step prompt's
  slot that holds text is always refused at load (`prompt_slot_not_empty`, a violation of `422 validation_failed` at
  registration). `prompt_slot_not_empty` is gone from `DiagnosticCode`, and `EffectiveStepPrompt` has no
  `diagnostics` member; the `EffectiveStepPrompt.legacy-slot` example is removed.
- The closure digest is `charter-closure/v2`: the configured id of each pack of the activation's closure and those
  packs' files, with no level. Every `governanceFingerprint` derived from it changes once (DC-25).
- A closure that holds a stored pack whose `pack.yaml` predates `schema_version` `"2.0"` (it declares none, or a
  version string below `"2.0"`) answers `pack_unreadable` (`500` on a read), its violation at `/schema_version`, its
  detail naming the remedy: register the pack's 2.0
  release at a newer `pack_version`, or remove the pack; for a pack in a read-only location, re-provision the
  location. A registration goes over such a pack by its raw `pack_id`, `name` and `pack_version` (DC-24). When the
  stored `pack.yaml` declares no `pack_id` that is a ULID, or no `pack_version` that is a PEP 440 version, the replace
  is refused `409 registration_conflict`, naming the remedy: remove the pack, then register it.
  A later `schema_version` is unreadable like any schema fault, and an unquoted `schema_version: 2.0`, a YAML number,
  answers `pack_unreadable` with the remedy to quote it.
- pack-doctor's `--pack <dir>[:<level>][=<id>]` is `--pack <dir>[=<id>]`, and `remediate <dir>[:<level>][=<id>]` is
  `remediate <dir>[=<id>]`: no pack takes a level. A colon is part of the path, so `--pack a:org` names the directory
  `a:org`.
