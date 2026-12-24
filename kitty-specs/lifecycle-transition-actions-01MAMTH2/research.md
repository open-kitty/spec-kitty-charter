# Research: code grounding and discovery (read-only, before the plan)

Grounding was a read-only pass over `main` at `4e39b45`, by an in-session Explore subagent, checked by the runner
against the files it cites. Paths are relative to the repository root.

## Where a lifecycle transition field travels

| Layer | Files | Note |
|---|---|---|
| Schema | `contracts/packs/schemas/lifecycle.schema.json` | `Transition` closed: `from`, `to`, `event`, `guard`; `GuardEntry` is the template for an action entry; `YamlWord` guards ids |
| Domain (`:missions`, depends on `:kernel` only) | `missions/domain/LifecycleTransition.java`, `GuardEntry.java`, `Lifecycle.java` (`RULES`, `sources(t)` expands `*`) | Javadoc already says action points come with the event registry |
| Storage | `packs/infra/storage/LifecycleDso.java`, `LifecycleYaml.java` (read, rules, write), `LifecycleBinding.java` | `guardEntries` shared with `MissionTypeYaml`, `StepEnhancementYaml` |
| Same-pack closure | `ReferenceSubjects.java`, `ReferenceFacts.java`, `rules/ReferenceClosure.java` (guard ref, config, `implemented_by` asset and `executable` checks), `ReferenceRules.java` | Findings become `artifact_schema_error` |
| Across packs | `CompositionFactsBuilder.java`, `LifecycleFacts.java`, `LifecycleCompose.java`, `rules/PackRulesets.java` | A cross-pack guard asset is refused today (ADR-0054 d11) |
| Write path | `CommitStorePackWriteStore.java` (`REFERENCE_KINDS`, `mayBreakReferences`) | A registry must join both so removing one is judged |
| pack-doctor | reuses `:pack-validation`/`:packs` | New rules reach it; a new top-level code needs `Problems.java` |
| Resolved read | `missions-edge/application/ResolvedDefinition.java` (`ResolvedTransition`, `transitions()`), `infra/packs/PacksMissionTypes.java`, `packs/application/DefinitionScope.java` (LIFECYCLE and GUARD only) | Asset and registry lookups added here |
| API | `missions-edge/infra/api/MissionBodies.java` | builds `MissionLifecycleTransition` |
| Contract | `contracts/charter/schemas/MissionLifecycleTransition.yaml` (required `from,to,event,guards`), `MissionGuardSource.yaml` | every property has `x-source`, checked by `XSourceCitationsTest` |
| ETag | pack read: pack revision; activation read: `activations/domain/EffectiveTag.java` (closure fingerprint) | covers actions by construction; a test pins it |
| Scenarios | `effective-mission-type-definition.feature`, `lifecycle-edge-missing.feature`; generic steps in `deployable/.../bdd/` | |

## The closed list pattern

`guard.schema.json` holds the `builtin:` list as a pattern; `packs/domain/BuiltinGuard.java` duplicates it;
`GuardLifecycleSchemaTest` pins the two equal. `executor_action` copies this: a schema `enum` and a Java enum with a
parity test.

A violation-only code (inside `pack_unreadable`/`validation_failed`) is added in `PackCodes.java` (and `CONTENT`), the
prose list in `CharterRefusalCode.yaml`, and `PackCodesCoverageTest` (a failing fixture and a passing twin); goldens may
move. ADR-0096 calls `executor_action_undeclared` a violation, so it takes this path, not a new `RefusalCode`.

## A new kind (event registry)

Guard is the template: not activatable, no per-kind route, not served on the artifact read. Kernel `ArtifactKind`,
`NodeKind` (a node kind no edge targets, ADR-0051 d4), `KindTypes`, a marker in `kernel/domain/kinds/`, `KindRef`;
storage `*Dso/*Yaml/*Binding` registered in `KindBindings`, `YamlFormats`; exhaustive switches in `ArtifactDtos`,
`PresetMapper`, `CommitStorePackWriteStore`; contracts `file-kinds.yaml`, `pack-manifest.schema.json`,
`conformance/classifier-cases.yaml`, `TaxonomyKind.yaml`, `KindTaxonomy.model.yaml`, a new schema bundled by
`packs/build.gradle.kts`; and about fifteen tests that enumerate kinds (listed in the WP prompt).

## Invariants that must survive

- Whole-pack round trip over `example-packs/` (ADR-0070, ADR-0036); `MeaningComparator.OPEN_MAPS` gains the new
  open `config` objects, and `GuardLifecycleSchemaTest`'s open-object assertion moves with it.
- `ExamplePackCoverageTest`: every schema property has an example in `baseline`, every kind a file. So each WP that
  adds schema properties extends `baseline` (its manifest hashes regenerated).
- ArchUnit: `PACKS_DOMAIN_IS_PURE`, `MISSIONS_DOMAIN_IS_PURE`, `STORAGE_RETURNS_DOMAIN`.
- Contract versioning: charter `changes/` fragment (`### Breaking`), packs `CHANGELOG.md` under `0.1.0-SNAPSHOT`.

## Discovery

**Similar surfaces.**

- Mission-level step transitions (`MissionStepTransition`) have the same shape question; out of scope (C-003, ADR-0096 d1).
- `on_enter`/`on_exit` on states and steps: out of scope (C-003).
- Step-enhancement emits (#434's remaining part): out of scope (ADR-0096 d7); #434 keeps them, Refs only.
- The `guard/1` input (#879), which ADR-0096's `action/1` reuses: `action/1` takes "the same input object", so it
  inherits #879's gap; recorded on #879, not fixed here.

**Tracked issues.**

| Issue | Disposition |
|---|---|
| #434 | Refs: this delivers lifecycle `on_transition` only; enhancement emits and `on_enter`/`on_exit` remain |
| #157 | Refs: `run` stays behind it; nothing built |
| #879 | Refs: `action/1` input inherits it |
| #882 | Refs: `action.per` stays unbuilt |
| #838, #880, #881, #883, #884 | Related, not touched |

No other open issue asks for actions or an event registry (searched `on_transition`, `executor action`, `event
registry`, `emit`).
