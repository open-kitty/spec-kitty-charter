# Research: code grounding for lifecycle provision

*Read-only pass at main `203b78a`, 22 Dec 2026, by an in-session delegate; checked by the runner where cited in plan.md.*

# Code grounding: ADR-0089 (work-package lifecycle reference) + ADR-0050 d8–11 (step transitions)

Read-only pass over `/home/user/spec-kitty-charter` (HEAD is `327a9f68d` "Add scaffold for mission
lifecycle-provision-01MAE74A" on branch `kitty/mission-lifecycle-provision-01MAE74A`, parent `203b78a47` = main).
No `.codegraph/` index, so this pass used grep and file reads. Paths are relative to the repo root unless they start with `/`.
Line counts come from `wc -l`.

Note: `kitty-specs/lifecycle-provision-01MAE74A/spec.md` (untracked) already holds a Mission spec for this work. It
cites ADR-0089 d1–11 and ADR-0050 d8–13, with the Operator ruling Q1: "guards but no actions".

---

## 1. Parsing and validating a mission-type YAML

### Pipeline (load and validate mode)

1. **Classification.** `contracts/packs/file-kinds.yaml` (385) maps `**/*.mission-type.yaml` to schema `mission-type` (l.224–225),
   `*/missions/*/enhancements/*.step-enhancement.yaml` to `step-enhancement` (l.241–242), `**/*.guard.yaml` to `guard` (l.248–249)
   and `**/*.lifecycle.yaml` to `lifecycle` (l.251–252). `node_kinds`/`artifact_kinds` lists name `guard` and `lifecycle` at l.121–122 and l.140–141.
2. **Schema validation.** `service/packs/.../infra/storage/PackSchemas.java` (384) builds a strict 2020-12 registry over
   `classpath:packs/schemas/` (copied from `contracts/packs/schemas` by `service/packs/build.gradle.kts` l.134–136).
   It uses `DisallowUnknownKeywordFactory`, offline loading, and metaschema checks (l.40–115). `validate(kind,file,doc)` is at l.177.
   `declaredProperties(kind)` is at l.~140 (used by `DomainRoundTrip.unknownFields`, l.603–615).
3. **Unknown keys are refused by the schema itself.** `additionalProperties: false` appears at every level of
   `mission-type.schema.json` (Step l.6, Substep l.95, SubstepInput l.143, SubstepDelegation l.171, PathConventions l.205,
   ExpectedInput l.239, ExpectedOutput l.274, RequirementKind l.334, root l.365). It is worded by
   `FilesystemPackStore.schemaReason` (`FilesystemPackStore.java` l.1675–1681, "undeclared key '<p>'") and by
   `Wording.additionalPropertiesDetail` (`Wording.java` l.274–278, "unknown key '<p>'"). The code is
   `PackCodes.ARTIFACT_SCHEMA_ERROR` (`artifact_schema_error`).
4. **Read path.** `YamlSerializationStrategy.readValidated` (`YamlSerializationStrategy.java` 169, l.70–105) runs: parse,
   `PackSchemas.bundled().validate`, then the format's `rules(root,file)` (a `SchemaViolation` list, ADR-0067 d5), then
   `YamlFormat.read`. An `IllegalArgumentException` from the reader becomes a `const` violation. Validate mode uses the
   same path in `FileSystemPackInspector.java` (1456). Schema validation is at l.1185. `MissionTypeChecks.refusal` is
   applied at l.936–941, and the step-link facts come from `missionTypeFactsOf` at l.971.
5. **Format.** `service/packs/.../infra/storage/MissionTypeYaml.java` (254), an enum `YamlFormat<MissionTypeDso>`:
   - `read(Map)` l.48–68. Steps at l.100–118: the last two `Optional.empty()` are prompt and guidelines documents, which companions fill in.
     Substeps at l.120–140.
   - `rules()` l.79–98: a repeated requirement-kind prefix becomes a `uniqueItems` violation. This is the pattern for a rule the schema cannot state.
   - `write()` l.155–174, in schema key order (Javadoc l.18–27). It leaves out empty lists (S16). Step writer l.188–207.
6. **DSO.** `MissionTypeDso.java` (310): record at l.27, `Kind` l.97, `Step` l.129, `Substep` l.208, `Input` l.243,
   `Delegation` l.264, `Artifact` l.287.
7. **Checks beyond the schema.** `MissionTypeChecks.java` (118) works on raw YAML before binding: a step id may stand only once
   across `steps`/`on_demand_steps` (l.69–77), companion paths are derived and must exist (l.79–97), and each named template
   must exist (l.99–117). Refusals are worded `step '<id>' ...` and recorded as `ARTIFACT_SCHEMA_ERROR` (Inspector l.937–938).
8. **Binding to domain.** `MissionTypeBinding.java` (453): `toEntity` l.162–178, `toDso` l.180–206, `step(...)` l.247–263,
   `stepDso` l.410. This is where new step fields would be mapped.

### Domain models

- `service/kernel/.../kernel/domain/kinds/MissionType.java` (7), `Lifecycle.java` (7), `Guard.java` (7) and
  `StepEnhancement.java` (9) are marker types only, never instantiated. `MissionType implements Kind, ScopeSource, GraphAuthored, Overridable`.
  `Lifecycle` and `Guard` implement `Kind` only.
- `service/missions/.../missions/domain/MissionType.java` (482): `CharterArtifact, StepRoles`. RULES are at l.34–58, with
  step ids unique across both lists (l.317). `writtenReferences()` at l.196 returns requirement-kind terms only.
  `templateReferences()` is at l.270 and the Builder at l.323. No lifecycle field.
- `service/missions/.../missions/domain/MissionStep.java` (131): a record with fields id, title, description, role, modelTier,
  prompt, guidelines, expectedInput/OutputArtifacts and substeps (l.36–46). Compact constructor rules are at l.98–119.
  No transitions or moves. Step ids are letter-first slugs, so `end` is currently **accepted** as a step id: no reserved-word rule exists (ADR-0050 d11).
- `service/missions/.../missions/domain/Lifecycle.java` (327). Javadoc l.17–27 still says "run by a mission step as a submachine";
  it also says action points (`on_enter`…) "come with the event registry". RULES are at l.30–60. The reachability check
  ("Every state is reachable from the initial state") is at l.107–111 with `reachableFromInitial()` at l.276.
  `edgesFrom(state)` is at l.211 and `sources(transition)` (with `"*"` expanded) at l.222. `terminalStates()` is at l.198.
- `LifecycleTransition.java` (46): `(TransitionSource from, String to, Optional<String> event, List<GuardEntry> guards)`.
  `LifecycleState.java` (39) and `LifecycleIdentifier.java` (29) also live here, along with `TransitionSource` (One/Many/EveryNonTerminal).
- `GuardEntry.java` (41): `(GuardReference ref, Optional<ConfigValue> config, Optional<Boolean> blocking)` with `blocks()`
  defaulting to true. The Javadoc says "in lifecycles now and in mission types and step enhancements later", so this is the reusable seam.
- `GuardReference.java` (95): `parse("<id>" | "<pack>::guard:<id>")`, `crossPack()`, `spelling()` and `MAX_SPELLING_LENGTH`
  (135, pinned against `lifecycle.schema.json` by `IdentifierBoundsTest` l.97–105). No `LifecycleReference` type exists yet.
- Guard lives in the **packs** domain, not the missions domain: `service/packs/.../packs/domain/Guard.java` (227),
  `GuardImplementation.java` (114, sealed `Builtin | AssetBacked(Optional<pack>, assetId)`, `parse` l.~24–50), `BuiltinGuard.java`
  (45), `GuardIdentifier.java` (29), `GuardLimits.java` (43).
  `Guard.derivedRelationships()` (l.141–147) derives `implemented_by` only for a same-pack asset.

---

## 2. Lifecycle and guard loading and checks

| File | Lines | Role |
|---|---|---|
| `packs/infra/storage/LifecycleYaml.java` | 113 | read l.35, write l.71; guard entry `config` kept as an open tree |
| `packs/infra/storage/LifecycleDso.java` | 130 | DSO (`State`, `Transition(from, fromList, to, event, guard)`, `GuardEntry(ref, config, blocking)`) |
| `packs/infra/storage/LifecycleBinding.java` | 131 | `lifecycles/<id>.lifecycle.yaml`; `toEntity` l.~57–70 calls `GuardReference.parse` (an IAE for a bad ref); `transition()` maps `from` → One/Many/EveryNonTerminal |
| `packs/infra/storage/GuardYaml.java` / `GuardDso.java` / `GuardBinding.java` | 70 / 76 / 93 | `guards/<id>.guard.yaml`; `toEntity` l.63; `config_schema` is an open tree |
| `packs/domain/rules/ReferenceClosure.java` | 276 | the one per-pack closure rule (#355) |
| `packs/domain/rules/ReferenceRules.java` | 47 | the closure as PACK-ruleset rule `UNCLOSED`: one `ARTIFACT_SCHEMA_ERROR` per candidate that does not close (l.~36–46) |
| `packs/infra/storage/ReferenceSubjects.java` | 114 | maps missions-domain `Lifecycle`/`MissionType` to `ReferenceFacts` views (the packs domain cannot name missions: `SLICES_DO_NOT_CROSS`) |
| `packs/domain/ReferenceFacts.java` | 235 | `Subject` = `AssetSubject | GuardSubject | LifecycleView | MissionTypeView`; `TransitionView`, `GuardEntryView(crossPack, guardId, spelling, config)`, `OutputTemplate`, `Placed` |
| `packs/domain/ConfigSchemas.java` | 30 | port: `schemaProblems(schema)`, `valueProblems(schema, value)`; implemented by `EmbeddedSchemas.PORT` (`EmbeddedSchemas.java` 170, l.31–40) |
| `packs/infra/storage/PackAssembly.java` | 456 | builds `Pack`; `referenceFacts()` l.256–267 and `candidates()` l.269–285 feed the closure; `collect()` l.418 drops what does not close |
| `packs/domain/PackCodes.java` | 281 | ReasonCodes; closure faults use `ARTIFACT_SCHEMA_ERROR` (l.37) |

**Structural checks.**
- The schema covers `lifecycle.schema.json` (203): StateId pattern and the YamlWord `not` (l.66–75), `from` as a single
  state, a list or `"*"` (l.80–99), `event` pattern (l.104–112), GuardEntry `{ref, config, blocking}` (l.5–35, ref pattern
  `^([a-z0-9]+(-[a-z0-9]+)*::guard:)?...$`, maxLength 135).
- `Lifecycle` RULES cover: at least one state, unique states, initial state declared and not terminal, at least one
  transition, declared states only, unique `from` list, `"*"` non-empty, no edge out of a terminal, unique
  `(from,to,event)`, unique guard per transition, and reachability.
- `guard.schema.json` (108): `interface: guard/1`, `implemented_by` pattern (built-in list | `[<pack>::]asset:`),
  `config_schema` an object, `limits`, `on_indeterminate`.

**Resolving a guard entry** (`ReferenceClosure`):
- The constructor (l.59–79) indexes the closing assets, then the closing guards by `localId` (first closer wins).
- `unresolved(Guard)` (l.201–225) runs: `config_schema` compiles (`schemas.schemaProblems`), then `implemented_by` →
  `AssetBacked` with a pack is refused (`CROSS_PACK`, l.214–215), otherwise the asset must be held and executable.
- `unresolved(LifecycleView)` (l.227–245): for each transition and each entry:
  - **if `entry.crossPack()`, refuse** with `"... names guard <spelling>, a pack-qualified reference; it is refused until the pack dependency closure resolves it"` (**l.231–232**, text at l.50–51);
  - otherwise the guard must be held (l.234–237), and then `configProblem` applies.
- `configProblem` (l.247–259): a guard with no `config_schema` plus a `config` is refused. Otherwise
  `schemas.valueProblems(config_schema, entry.config())` runs, and its problems join into "does not fit its config_schema".
- The checks cascade: asset → guard → lifecycle. Callers are the load (`PackAssembly` l.130–134), the whole-pack write
  (`ReferenceSubjects.firstRefusal` l.~62–69), the PACK ruleset (`ReferenceRules`) and the per-file write
  (`registration_conflict`). All four are pinned by `service/pack-validation/src/test/.../ClosureSymmetryTest.java`.
- The rule is **per pack**: `ReferenceClosure` sees only one pack's candidates.

**How cross-pack references resolve today (the mechanism to reuse).** Resolution happens at **compose time**, not in `ReferenceClosure`:
- **Written references.** `CharterArtifact.writtenReferences()` (kernel `CharterArtifact.java` l.80) yields
  `PackQualifiedReference`s. `CompositionFactsBuilder.build` (`CompositionFactsBuilder.java` 491, l.~213–214) collects
  them into `PackCompositionFacts.references`. `PackRulesets.REFERENCES` (`PackRulesets.java` 556, l.84–88) runs
  `PackCompositionResolver::referenceFaultsOf` (`PackCompositionResolver.java` 1360, l.624). That calls `referenceFaults`
  (l.572–610), which uses `PackGraph.dependsOnClosure(referringPackId, ...)` (l.582) and `qualifiedReferenceFault`
  (l.718–750). The resulting codes are `REFERENCE_PACK_MISSING` (no pack of that name, or outside `depends_on`),
  `REFERENCE_ARTIFACT_MISSING` and `REFERENCE_UNQUALIFIED` (`Failure` enum l.188–192; kernel `RefusalCode.java` l.118–126).
  `holderOf`/`resolveReference` (l.518–556) answer "which pack does this reference mean".
- **Gap:** the artifact-missing check runs only when `urn.kind().edgeTarget()` and the kind has an artifact kind or is TERM
  (l.741–744). `NodeKind.GUARD` and `NodeKind.LIFECYCLE` are `edgeTarget=false` (`NodeKind.java` 269, l.63, l.68, Javadoc
  l.158–204, "wait for their contract set (#156)"). Also, `PackUnderResolution.holds(urn)` (l.134–138) checks
  `referableArtifacts`, which `CompositionFactsBuilder` fills from `held`. That set holds only kinds that are
  `declarableInGraphs()` or `activatable()` (l.~217), so guards and lifecycles are **not** in it.
  `Urn.parse("lifecycle:x")` works (`Urn.java` l.42–52, `NodeKind.fromToken`).
- **Substep `delegates_to` candidates.** `SubstepDelegationRule.qualifiedCandidates` (called at CompositionFactsBuilder l.~232)
  goes through `PackCompositionResolver.delegationFaultsOf` (l.652) and then `unresolvedDelegations` (l.672–711). That uses the
  same `dependsOnClosure`, and its faults are `PACK_UNREADABLE` with a `SUBSTEP_DELEGATION_UNRESOLVED` violation at the
  mission-type file. A candidate whose pack is outside the closure is left to the reference check.
- **Step-enhancement targets.** `EnhancementCompose.targetFaultsOf` (`EnhancementCompose.java` 371, l.259; rule C37 in the
  Javadoc l.~5–25) checks the target `action:M/s` held by the enhancing pack or its `depends_on` closure, raising
  `pack_reference_pack_missing` or `pack_reference_artifact_missing`.
- **Guard `implemented_by: <pack>::asset:`** is **not** resolved anywhere. It is refused per pack (ReferenceClosure l.213–215)
  and `Guard.derivedRelationships` skips it.

**Where refusal codes live.** There are three places:
- kernel `service/kernel/.../RefusalCode.java` (376), the HTTP refusal tokens;
- `contracts/charter/schemas/CharterRefusalCode.yaml` (1321), the contract enum;
- `service/packs/.../domain/PackCodes.java` (281), the ReasonCodes, one per token.

Hand-kept lists: `web-transport/.../RefusalHandler.java` l.62–63 and l.508–509 (status mapping per code), checked by
`deployable/src/test/.../ReservedRefusalCodesTest.java`. `PackCodesTest` (169) and `PackCodesCoverageTest` (694) pin
the packs codes.

---

## 3. Step enhancements

- **Schema:** `contracts/packs/schemas/step-enhancement.schema.json` (55). The root is closed (l.11). Properties are
  `schema_version`, `id` and `prompt_fragments` only. The description (l.5) says the guard and emit additions are "fields,
  add_guards, add_lifecycle_guards and emits, built under #434; they are not edges and not in this shape yet".
- **Storage:** `StepEnhancementYaml.java` (56; read l.32, write l.42), `StepEnhancementDso.java` (54;
  `(id, schemaVersion, List<Entry(slot,path,body)>)`) and `StepEnhancementBinding.java` (157; `toEntity` l.129, `toDso`
  l.146; `fileName` refuses placing a new file, l.~57–67).
- **Domain:** `packs/domain/StepEnhancement.java` (146), a `CharterArtifact` holding prompt-fragment `Entry`s only, with RULES at l.~19–28.
  It has no target field: the target is the sole `enhances` edge to `action:<type>/<step>` in the graph documents.
- **Pack-level rules:** `StepEnhancementFacts.java` (214), `StepEnhancementFault.java` (63) and `domain/rules/FragmentRules.java`
  (`PROMPT_FRAGMENT_INVALID`), wired in `PackRulesets.CONTENT` (l.48–58). `PackAssembly.stepEnhancementFacts` is at l.333–368.
- **Compose and effective read.** Composition is **prompt only**:
  - `packs/application/EffectivePromptQuery.java` (306) files fragments by slot. `fill()` is at l.229–268; `enhancersOf()` at
    l.270–286 uses `EnhancementCompose.stepEnhancementsOf` (l.195); ordering is at l.56–59.
  - In-force resolution of enhancers is in `ClosureView.java` (1465, l.~542–580, OD-6).
  - Activations call it through `activations/domain/EffectivePrompt.java` (135) and `EffectiveReadService.prompt` (l.918).
  - Nothing composes an enhancement onto the **mission-type** or **step** reads today (`MissionTypeView`/`StepView` carry no enhancement data).
- **Where an enhancement's references are resolved.** Only its target, at compose (`EnhancementCompose.targetFaultsOf`, l.259,
  `REFERENCES` phase `enhancement_targets`) plus the inherited lock (`lockedTargets` l.328).
  - Seam for ADR-0089 d7's last refusal ("judged when the enhancement and its target are composed"): beside `targetFaultsOf`,
    since that rule already has both the enhancement and its target type.
  - Seam for d10 ("resolve in the enhancing pack's closure"): `PackCompositionResolver.referenceFaultsOf` with the enhancing pack as the referrer.

---

## 4. The mission-type reads (contract → controllers → services)

**Generated API.** `service/charter-api` applies `build-logic/src/main/kotlin/charter.contract-api.gradle.kts`, which runs
OpenAPI Generator `spring` with `interfaceOnly`. The api package is `ai.speckitty.charter.api` and models are in `...api.model`
(l.37–75). The input is the split `contracts/charter/openapi.yaml` (328), whose `info.version` is `0.2.0-SNAPSHOT` (l.4).
`client-java` is also generated (`charter.client-java.gradle.kts`; test `client-java/.../MissionTypeEnvelopeTest.java`, 70).

**Paths** (`contracts/charter/openapi.yaml` l.212–217, l.258–263):

| operationId | file (lines) | 200 schema | example |
|---|---|---|---|
| `getPackMissionType` | `paths/packs_packId_artifacts_mission_type_missionTypeId.yaml` (61) | `schemas/Artifact.yaml` (envelope; member `missionType`, l.105–106) | `examples/Artifact.mission-type.yaml` |
| `getPackMissionStep` | `paths/packs_..._steps_stepId.yaml` (60) | `schemas/MissionStep.yaml` | `examples/MissionStep.specify.yaml` |
| `getEffectiveMissionType` | `paths/activations_..._mission_type_missionTypeId.yaml` (62) | `Artifact.yaml` | `examples/Artifact.activation-mission-type.yaml` |
| `getEffectiveMissionStep` | `paths/activations_..._steps_stepId.yaml` (58) | `MissionStep.yaml` | `examples/MissionStep.activation-implement.yaml` |

The skeleton reads (`..._skeletons_skeletonName.yaml`, 60 and 48) are siblings. The tag is `MissionTypes`.

**Components:**
- `schemas/MissionType.yaml` (101): closed, required `id, schemaVersion, title, description, requiresSubstantiveSpec,
  expectedOutputArtifacts, requirementKinds, steps, skeletons`. `steps` is `MissionStepSummary[]` (an x-derived rule).
- `MissionStepSummary.yaml` (34): `id, title, onDemand, _links`.
- `MissionStep.yaml` (116): id, title, description, role, modelTier, onDemand, prompt, guidelines,
  expectedInput/OutputArtifacts, substeps.
- Others: `MissionSubstep*.yaml`, `MissionExpected*.yaml`, `MissionPathConventions.yaml`, `MissionSkeleton*.yaml`.
- There is **no** Lifecycle, Guard or transition component. Each property carries `x-source {path, symbol}` and/or `x-derived`.

**Service (`service/missions-edge`, depends on `:missions`, `:packs`, `:activations`, `:charter-api`; `build.gradle.kts`):**
- `infra/api/MissionTypeController.java` (66): `getPackMissionType` l.45–52, `getPackMissionStep` l.54–58.
- `infra/api/EffectiveMissionTypesController.java` (83): `getEffectiveMissionType` l.50–59, `getEffectiveMissionStep` l.61–.
- `infra/api/MissionBodies.java` (274), the DTO mapper: `missionType(...)` l.69, `step(...)` l.112 and l.125,
  `substep` l.166, `output` l.249, `requirementKind` l.259. Also `MissionLinks.java` (214), `MissionRelation.java` (38) and `MissionJson.java` (45).
- `application/MissionTypeReadService.java` (215): `missionType` l.53, `step` l.91, static `missionTypeOf`.
  `MissionTypeView.java` (46) is `(MissionType type, List<StepEntry>, List<SkeletonEntry>)`. `StepView.java` (60).
- `application/EffectiveMissionTypeReadService.java` (239): `missionType` l.60, `step` l.81, `holding(...)` l.121 and l.136.
  It composes two reads that must agree on one fingerprint (else `stale_input`).
- Ports: `PackMissionTypes.java` (34; `holding`, `revised`) and `ActivationMissionTypes.java` (38; `missionType`, `stepPlace`).
  `MissionTypeHolding.java` (133) is `(type, skeletons, stepFiles, fingerprint, held)`.
- Adapters:
  - `infra/packs/PacksMissionTypes.java` (102) calls `packs/application/MissionTypeHoldingRead.java` (177; `Holding(missionType, skeletons, stepFiles, fingerprint, packName)`, `holding` l.114, `revised` l.131).
    It notes that a pack-scoped read has **no closure**, so cross-pack candidates are not "held" (l.~62–66).
  - `infra/activations/ActivationsMissionTypes.java` (58) calls `activations/application/EffectiveReadService.missionTypeWinner`
    (`EffectiveReadService.java` 1991, l.1539–1559; it returns `EffectiveMissionTypeWinner` (37): packId, artifact,
    fingerprint and held listed winners) and `stepPlace`.
- `activations/infra/api/EffectiveReadMapper.java` (758) handles the effective artifact, context and prompt reads and only
  links to mission types and steps (l.234–255). It does not build the mission-type body.

**Seams for d11 (only obvious ones):**
- `MissionTypeHoldingRead.Holding` and `EffectiveMissionTypeWinner` carry only the mission type. A resolved lifecycle and its
  guards (possibly from `depends_on` packs) would have to travel through these.
- Guard is a packs-domain type while Lifecycle is a missions-domain type. missions-edge may name both (it depends on `:packs`),
  but the missions domain may not (`MISSIONS_DOMAIN_IS_PURE`).
- Activation enhancements in force come from `merged.winners()` of kind `STEP_ENHANCEMENT` (as in EffectivePromptQuery l.246–255).
  Guards and lifecycles are not activatable and are not winners (ArtifactKind l.59, l.64: "in force with its pack").

**Contract scenarios** (`contracts/charter/scenarios/`, run by `service/deployable` Cucumber; step vocabulary in `README.md`):
- `mission-types.feature` (1435): envelope and order (l.200), requirement kinds (l.282), step reads (l.294–381),
  registration refusals naming a field (Outline l.731), substeps (l.1033–1314), model tier (l.1421).
- `effective-mission-types.feature` (988): the effective type, step and skeleton, refusal order (l.451), and step place (A7) (l.572–757).
- `every-operation.feature` (280) lists every operation. `step-enhancements.feature` (463),
  `step-enhancement-compose.feature` (1358), `step-enhancement-slots.feature`, `effective-step-prompt.feature`,
  `registration/closure-faults.feature` (572) and `journeys/journey-07-add-a-mission-type.feature` (128) are related.
- No scenario registers a `*.lifecycle.yaml`. Only `pack-removal.feature` l.746 uses a `*.guard.yaml`.
- `scenarios/switch-gate.yaml` also names `getPackMissionType`.

---

## 5. Round trip and serialisation

- **ADR-0036** sets equality of meaning. **ADR-0070** sets the whole-pack seam. Writers are the `YamlFormat.write` methods
  (`MissionTypeYaml.write` l.155, `LifecycleYaml.write` l.71, `GuardYaml.write` l.53, `StepEnhancementYaml.write` l.42),
  emitted through `YamlDumpEmitter` in schema key order, with empty optional lists left out.
- `WholePackRoundTrip.java` (55) is the interface. `DomainRoundTrip.java` (1065) runs read → domain → write → read back, and
  `unknownFields` (l.603–615) names top-level keys the schema does not declare. `PackRoundTrip.java` (262) and `WholePackStore.java` are also involved.
- **Whole-pack test:** `service/packs/src/test/.../infra/storage/WholePackExamplesRoundTripTest.java` runs the charter-owned
  example packs and reads no open-packs checkout. Expectations are in `service/packs/src/testFixtures/resources/whole-pack/`:
  `known-failures.yaml` (19; `known_failures: []`, self-expiring: a listed file that round-trips fails as UNEXPECTEDLY_GREEN),
  `expected-red.yaml` and `exclusions.yaml`. They are read by `pack-validation/.../roundtrip/WholePackExpectation.java`
  (test `WholePackExpectationTest`). The other gates are `WholePackGateRun`, `WholePackFlowTest` and `DomainRoundTripTest`.
- **open-packs drift test:** `service/pack-validation/build.gradle.kts` l.106–133 (`driftTest`, `-PopenPacksDir`, not part of `check`).
- **Fixture packs with mission types and lifecycles:**
  - `service/packs/src/testFixtures/resources/example-packs/built-in/` holds `missions/software-dev/software-dev.mission-type.yaml`
    (with `steps/*.md`, `templates/`, and `enhancements/plan-risk-notes.step-enhancement.yaml` + `.prompt-fragment.md`),
    `lifecycles/work-package.lifecycle.yaml`, and `guards/{spec-kitty-pre-review,subtasks-ready,traceability-ready}.guard.yaml`.
    The other example packs (`book-facets`, `book-project`, `org-alt`, `org-base`, `org-mandate`, `project`, `tensions`) hold no mission type or lifecycle.
  - `service/packs/src/test/resources/roundtrip-fixtures/mission-type/missions/research/research.mission-type.yaml`.
  - `service/packs/src/test/resources/roundtrip-fixtures/guard-lifecycle/` (`lifecycles/work-package.lifecycle.yaml`, two guards, assets).
  - `service/packs/src/test/resources/digest-baseline/fixture/` (`missions/m/m.mission-type.yaml`, `lifecycles/kappa.lifecycle.yaml`).
  - `service/packs/src/test/resources/schema-fixtures/mission-type/accepted.mission-type.yaml`, the twin base for `MissionTypeSchemaTest`.
  - `service/packs/src/testFixtures/resources/planted/*` (mission-type plants: `duplicate-step-id`, `r32`–`r36`, `requirement-kinds-*`).
  - Sibling `/home/user/open-packs` (c29d6da):
    - lifecycle `packs/foundation/lifecycles/work-package.lifecycle.yaml`;
    - guards `packs/foundation/guards/*.guard.yaml` (5);
    - mission types `packs/foundation/missions/{software-dev,research,plan}`, `packs/qa/missions/qa`,
      `packs/writing/missions/documentation` and `packs/cave-kitty/missions/cave-dev`;
    - step enhancements `packs/spdd/missions/software-dev/enhancements/*.step-enhancement.yaml` (5).

---

## 6. Tests

**Mission types** (`service/packs/src/test/.../infra/storage/` unless stated otherwise):
- `MissionTypeSchemaTest` (266): twin-of-accepted cases. A future key is expected to be refused here (for example
  `transitions` or `submachine` as unknown).
- `MissionTypeBindingTest` (844), `MissionTypeCorpusTest` (356; byte-for-byte writer), `MissionTypeHoldingCorpusTest` (118),
  `MissionTypePlantsTest` (251), `MissionTypeStepsHeldTest` (129), `MissionTypeStoredFilesTest` (161).
- `packs/application/MissionTypeHoldingReadTest` (242), `domain/rules/MissionTypeRulesTest` (270), `domain/MissionStepLinkRuleTest` (135).
- `service/missions/src/test/.../MissionTypeTest` (399) and `IdentifierBoundsTest`.

**Lifecycles and guards:**
- `GuardLifecycleSchemaTest` (396). It refuses `on_enter` on a state (l.131–132) and `gate` keys (l.144, l.149).
- `GuardAndLifecycleLoadTest` (545), `GuardAndLifecycleYamlTest` (159), `domain/GuardTest` (94).
- `service/missions/src/test/.../LifecycleTest` (215; reachability l.156).

**Closure:** `domain/rules/ReferenceClosureTest` (243), `pack-validation/.../ClosureSymmetryTest`, `CommitStoreClosureTest`, `StoreHalfFaultsTest`.

**Step enhancements:** `StepEnhancementYamlTest` (168), `StepEnhancementSurfacesTest` (681) and `StepEnhancementCompositionTest` (278; two-pack spdd shape).

**Effective and pack mission-type reads** (`service/missions-edge/src/test/...`):
- `MissionTypeReadServiceTest` (267), `EffectiveMissionTypeReadServiceTest` (360), `MissionTypeControllerTest` (346),
  `EffectiveMissionTypesControllerTest` (336), `PacksMissionTypesTest` (220), `ActivationsMissionTypesTest` (123), `MissionTypeHoldingTest` (33).
- Activations: `EffectiveReadServiceMissionWinnerTest` (219), `EffectiveReadServiceTest` (1181), `EffectiveReadMapperTest` (1270),
  `EffectiveReadHttpTest` (487), and the budgets `EffectiveReadBudgetTest` / `EffectiveReadOperationBudgetTest`.
  The fixture is `EffectiveReadFixture` (306).

**BDD:** `service/deployable/src/test/.../bdd/` (`EffectiveReadSteps`, `UndefinedStepGuard`, `ContractConformanceTest` (x-source)).

---

## 7. Gates touching these files

- **ArchUnit:** `service/deployable/src/test/.../HexagonalArchitectureTest.java` (2651):
  - `SLICES` is a hand-kept list (l.97);
  - `MISSIONS_DOMAIN_IS_PURE` (l.275; bite fixture `MissionDomainReachesPacks` l.318) and `PACKS_DOMAIN_IS_PURE` (l.247);
  - `SLICES_DO_NOT_CROSS` (l.902–927);
  - `THE_PACKS_LOAD_REACHES_NO_FRAMEWORK` (l.515);
  - the `packs.infra.storage` exemption to name the missions domain (l.~872).

  Also `packs/src/test/.../OneClosureFaultTypeTest`, `PackGraphWalkBoundaryTest` and `ReservedRefusalCodesTest`.
  `build-logic/src/main/kotlin/ModuleDependencyAllowlist.kt` holds the module allowlist.
- **Contract checks** (`contracts/src/test/...`):
  - `identifiers/QualifierParityTest` pins the **count** of `<pack>::` qualifier groups per schema:
    `mission-type.schema.json`: 2, `lifecycle`: 1, `guard`: 1 (l.~52–66). Adding a lifecycle or guard ref pattern changes these.
    `step-enhancement` is not listed.
  - `IdentifierPatternParityTest`;
  - `lint/XSourceCitationsTest` (every `x-source.path` exists; build l.891);
  - `closure/CheckClosedResponseObjectsTest` (closed response schemas; build l.904–918, which also reads `packs/schemas`);
  - `refusal/RefusalExamplesTest`;
  - `lint/ReachableContractFilesTest` (every contract file is reachable);
  - `lint/EffectiveArtifactCopiesParityTest`;
  - `compat/ChangelogFragmentsTest` and `CheckReleaseGateTest`;
  - OpenAPI lint/bundle (vacuum) and the oasdiff compatibility check (`contracts/build.gradle.kts` l.565–640, `checkContractCompatibility`).
- **Packs changelog gate:** `checkPacksChangelog` (`contracts/build.gradle.kts` l.~960–1000): headings, order, `### Breaking`,
  and tag-file identity (`PACKS_CONTRACT_FILES`).
- **Conformance:** `contracts/packs/conformance/classifier-cases.yaml` covers file-kind classification. It needs no change unless placement changes.
- **Docs that reference the schemas or the submachine:**
  - `docs/architecture/diagrams/descriptor-kinds-overview.puml` (131): l.45 "steps (transitions, guards, actions)" and
    l.88 `MissionType ..> Lifecycle : work_package_lifecycle (on a step) [pending ADR-0050 OQ5]`.
  - `docs/architecture/diagrams/descriptor-mission-type-lifecycle.puml` (137): l.27 step `transitions`, l.30 step
    `work_package_lifecycle`, l.83 `on_enter?/on_exit?`, l.110 `Step ..> Lifecycle ... one instance per work package (d18)`.
    The matching `.svg` files sit beside both.
  - `docs/architecture/descriptor-schemas.md` (254; l.136–154 mission type and the diagram).
  - `docs/architecture/pack-schemas/{mission-type,lifecycle,guard}.md` (16 each) and `step-enhancement.md` (59; l.28–31
    name `add_lifecycle_guards` "not in this shape yet"). These are staged by `site/scripts/stage-docs-inputs.mjs`.
  - `docs/architecture/logical-model.md` (788) l.673 already says "the mission type references its work-package lifecycle".
- **Javadoc and descriptions that mention the submachine:**
  - `kernel/.../ArtifactKind.java` l.61 ("a mission step runs as a submachine");
  - `missions/domain/Lifecycle.java` l.17–20;
  - `contracts/packs/schemas/lifecycle.schema.json` l.146 ("A mission step runs it as a submachine").
- **Hand-kept lists (#49):** `HexagonalArchitectureTest.SLICES`, `RefusalHandler` code lists, `MutationFloors.kt`, and
  `every-operation.feature` for operations. The operation list in `docs/api/service-contract.md` names `getPackMissionType`.

---

## 8. Version and changelog mechanics

- **Packs contract.** The version carrier is the top heading of `contracts/packs/CHANGELOG.md`, currently
  `## 0.1.0-SNAPSHOT` (l.17); the previous release is `0.1.0-rc.4` (l.22). Every change to `contracts/packs/**` adds a line to
  the top section in the same PR (l.7–9). While the major is 0 a minor may break. A minor bump over a release holds `### Breaking`,
  and `rc.4` shows the form (`### Breaking` with one bullet per schema, then `### Added`). The release tag is `contract-packs-v<version>`.
- **Charter contract.** The version is `info.version` of `contracts/charter/openapi.yaml` (`0.2.0-SNAPSHOT`, l.4); the previous
  release is `0.2.0-rc.7`. A change does **not** edit `contracts/charter/CHANGELOG.md`. It adds one fragment
  `contracts/charter/changes/YYYY-MM-DD-<slug>.md` with exactly one `###` block (`changes/README.md`, ADR-0047). A breaking change
  uses `### Breaking` and says what a consumer must change. `:contracts:assembleContractChangelog` folds the fragments in at release.
  Six fragments dated 2026-12-21 are pending now.
- **Service** version: `gradle.properties` l.17 `version=0.1.0-SNAPSHOT` (tag `service-v<version>`, ADR-0046).
- **Docs changelog.** Each PR adds one `docs/changelog/YYYY-MM-DD-<slug>.md` with frontmatter (`okf_version`, title, description,
  `doc_status`, `updated`, `type/kind: Changelog`, related, audience) and never edits `docs/changelog/README.md`; the index is
  generated (ADR-0047). The ADR's decision entry already exists:
  `docs/changelog/2026-12-18-the-mission-type-references-its-work-package-lifecycle.md`. ADR-0089 notes the read change is a
  breaking change on the 0.x line (ADR-0022).

---

## 9. Existing mentions (excluding `kitty-ops/`, `.kittify/`)

- **`submachine`:**
  - code and schema: `ArtifactKind.java` l.61, `Lifecycle.java` l.20, `lifecycle.schema.json` l.146;
  - docs: ADRs 0044, 0050, 0053, 0054, 0089, `docs/plans/*` (design notes, work breakdown l.47, l.174, triage files),
    `logical-model.md` l.673, the 2026-12-18 changelog entry, and `docs/_meta/spelling-words.txt` l.267.
- **`work_package_lifecycle`:** docs only.
  - ADRs 0044, 0050, 0053, 0054, 0089;
  - `logical-model.md`;
  - both diagrams (`.puml` and `.svg`);
  - `docs/plans/triage-2026-11-02*.md`;
  - the 2026-12-18 changelog entry;
  - kitty-specs (`lifecycle-provision-01MAE74A/spec.md`, `docsite-upgrade-...-01M6EV09`).

  It has **no code, schema or test hit**.
- **`work_package_moves` / `completes_when`:** docs only (ADRs 0044, 0050, 0053, 0089, the 2026-12-18 changelog, the lifecycle-provision spec).
- **`add_lifecycle_guards`:**
  - `step-enhancement.schema.json` l.5 (description only);
  - `docs/architecture/pack-schemas/step-enhancement.md` l.29;
  - `contracts/charter/CHANGELOG.md` l.3189;
  - ADRs 0066 and 0089;
  - kitty-specs `adr-0066-step-enhancement-service-alignment-01M6ZRYK/*`.
- **`on_enter`:**
  - `Lifecycle.java` Javadoc;
  - `GuardLifecycleSchemaTest` l.131 (asserted refused);
  - ADRs 0050 and 0051, `logical-model.md`, `docs/plans/pack-ecosystem-design-notes.md`, the mission-type-lifecycle diagram.
- **`transitions`** in code and schemas: only lifecycle files. That is `LifecycleYaml.java` l.42 and l.106,
  `lifecycle.schema.json` l.184 and l.199, the lifecycle tests and fixtures, and `GuardLifecycleSchemaTest` l.55.
  `mission-type.schema.json` has no `transitions`. No `"end"` reserved-word handling exists in `service/*/src/main`.

---

## 10. 90-day churn on the key files

`git log --since=90.days --format= --name-only -- <schemas, mission-type/lifecycle/guard/step-enhancement storage,
PackAssembly, ReferenceSubjects, ReferenceClosure, PackCompositionResolver, missions/domain, missions-edge/src/main,
MissionType.yaml, MissionStep.yaml, paths/*mission_type*, EffectiveReadService.java> | sort | uniq -c | sort -rn`:

```
 44 service/activations/.../application/EffectiveReadService.java
 43 service/packs/.../domain/PackCompositionResolver.java
 12 contracts/packs/schemas/mission-type.schema.json
 10 service/missions/.../domain/MissionStep.java
 10 service/missions-edge/.../infra/api/MissionBodies.java
  9 service/missions-edge/.../application/EffectiveMissionTypeReadService.java
  9 contracts/charter/paths/activations_..._mission_type_missionTypeId_steps_stepId.yaml
  8 service/missions/.../domain/MissionType.java
  8 service/missions/.../domain/Lifecycle.java
  8 service/missions-edge/.../infra/api/MissionLinks.java
  8 service/missions-edge/.../application/MissionTypeReadService.java
  8 contracts/packs/schemas/step-enhancement.schema.json
  8 contracts/charter/schemas/MissionStep.yaml
  7 service/packs/.../infra/storage/PackAssembly.java
  7 service/packs/.../infra/storage/MissionTypeBinding.java
  7 service/missions-edge/.../infra/packs/PacksMissionTypes.java
  7 service/missions-edge/.../infra/activations/ActivationsMissionTypes.java
  6 service/packs/.../infra/storage/MissionTypeDso.java
  6 contracts/packs/schemas/guard.schema.json
  5 service/packs/.../infra/storage/MissionTypeYaml.java
  5 contracts/packs/schemas/lifecycle.schema.json
```

`EffectiveReadService` (1991 lines) and `PackCompositionResolver` (1360) are the hot, large files. Expect conflicts there.
`ReferenceClosure.java` does not appear in the top 30.

---

## Obvious seams (noted, not designed)

1. The schema, DSO, YAML and binding change set:
   - `mission-type.schema.json` (root + `$defs/Step`), `MissionTypeDso` (root + `Step`), `MissionTypeYaml.read/write/steps/writeSteps`,
     `MissionTypeBinding.toEntity/toDso/step/stepDso`, `MissionType` (+Builder) and `MissionStep`;
   - `step-enhancement.schema.json`, `StepEnhancementDso`, `StepEnhancementYaml`, `StepEnhancementBinding` and `StepEnhancement`.
2. Per-pack checks that need the lifecycle's states and edges (d7) could follow one of two existing models:
   - the `ReferenceFacts`/`ReferenceClosure` cascade: add the lifecycle to `MissionTypeView` and judge after lifecycles close;
   - `YamlFormat.rules` for schema-inexpressible rules: a duplicate move, an empty `work_packages_in`, or a step `transitions.to`
     that is unknown or `end` as a step id.
3. Cross-pack `lifecycle:` and `guard:` references (d10):
   - Lift the hard refusal at `ReferenceClosure` l.231–232. Its sibling is `implemented_by` at l.214–215.
   - Route the references through `writtenReferences()` and `PackCompositionResolver.referenceFaultsOf`.
   - That path's artifact-missing check skips `NodeKind.GUARD`/`LIFECYCLE` (`edgeTarget=false`), and `held` excludes them
     (`CompositionFactsBuilder` l.~217). Both need attention, or the check needs a dedicated compose check like `unresolvedDelegations`.
4. The reads (d11):
   - `MissionTypeHoldingRead.Holding`, `EffectiveMissionTypeWinner`, `MissionTypeHolding`, `MissionTypeView`/`StepView`,
     `MissionBodies` and the new contract components under `contracts/charter/schemas/`, each with `x-source`;
   - the activation read additionally needs the in-force step enhancements, the same source `EffectivePromptQuery.fill` uses.
