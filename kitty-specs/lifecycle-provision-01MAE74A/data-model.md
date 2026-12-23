# Data model: the resolved definition on the mission-type reads (WP04)

*Draft for the contract work of ADR-0089 decision 11, written before the rebase onto Keystone S2. The shapes follow
plan.md item 5 as amended by the plan-point review. Property names use the charter contract's camelCase. Every new
schema is closed (`additionalProperties: false`) and carries `x-source` or `x-derived`, as the contract checks
require.*

## What changes on the reads

| Read | Change |
|---|---|
| `getPackMissionType`, `getEffectiveMissionType` (`MissionType` in the `Artifact` envelope) | They gain `workPackageLifecycle` (optional) and `guards` (required, `[]` when the definition names none). Each `steps[]` item (`MissionStepSummary`) gains `transitions` (required for a step of `steps`, absent for an on-demand step), and `workPackageMoves` and `completesWhen` (each optional) |
| `getPackMissionStep`, `getEffectiveMissionStep` (`MissionStep`) | They gain the same three step members as the summary |

The pack read answers the definition as the pack holds it. The activation read answers the layer-merge winner with
the guards of the step enhancements in force added (`source.kind: step_enhancement`). A reference to another pack
resolves through the referring pack's `depends_on` closure among the registered packs. If a reference no longer
resolves at read time, the read refuses with the existing unreadable answer and serves no partial definition.

## New schemas

### `MissionWorkPackageLifecycle` (on `MissionType.workPackageLifecycle`)

| Property | Type | Meaning |
|---|---|---|
| `ref` | string | The reference as authored (`work-package` or `foundation::lifecycle:work-package`) |
| `pack` | string | The name of the pack that holds the lifecycle |
| `id`, `title`, `description?`, `initial` | string | The lifecycle's own fields |
| `states` | `MissionLifecycleState[]` | `{id, title, description?, terminal}`; `terminal` is false when not authored. **Pending slot:** `outcome?`, if the Architect's design adds it |
| `transitions` | `MissionLifecycleTransition[]` | Expanded: one entry per authored `(from, to, event)` with `"*"` (every non-terminal state other than the target) and `from` lists expanded, in authored order |

### `MissionLifecycleTransition`

| Property | Type | Meaning |
|---|---|---|
| `from`, `to` | string | Single states |
| `event` | string | The authored event, or `next` when absent (ADR-0050 decision 8) |
| `guards` | `MissionGuardEntry[]` | Every guard entry that applies to this edge, `[]` when none |

### `MissionGuardEntry`

| Property | Type | Meaning |
|---|---|---|
| `guard` | string | The guard's id |
| `pack` | string | The name of the pack that holds the guard |
| `config` | string, optional | The entry's `config`, as authored, as compact JSON text (keys in authored order): a closed response object admits no open object |
| `blocking` | boolean | `blocking` with its default applied (true) |
| `source` | `MissionGuardSource` | Where the entry comes from |

`MissionGuardSource` is `{kind: lifecycle | mission_type | step_enhancement, pack, id}`:

- `lifecycle`: the lifecycle's own transition guard;
- `mission_type`: the mission type's `add_guards` entry, or a step transition's guard;
- `step_enhancement`: an enhancement's `add_lifecycle_guards` entry, on the activation read only.

The schema states the semantics: every entry applies; any failing blocking entry blocks the transition; the order
carries no meaning. Entries are listed lifecycle first, then the mission type's, then each enhancement's, in the
enhancer order of the prompt read.

### `MissionGuard` (on `MissionType.guards`)

There is one entry per guard the answer names, in the order of first mention.

| Property | Type | Meaning |
|---|---|---|
| `id`, `pack` | string | Identity |
| `title`, `description?` | string | The guard's fields |
| `interface` | string | `guard/1` |
| `implementedBy` | string | As authored: `builtin:<id>` or `[<pack>::]asset:<id>`; `_links` links the asset's read when the asset is in the guard's own pack |
| `configSchema?` | string | As authored, as compact JSON text |
| `limits?` | object | `{timeoutSeconds?, network?}`, as authored |
| `onIndeterminate?` | string | As authored |
| `_links` | `Links` | For an asset-backed guard, a link to the asset read of its asset |

### Step members (on `MissionStepSummary` and `MissionStep`)

| Property | Type | Meaning |
|---|---|---|
| `transitions` | `MissionStepTransition[]` | Required for a step of `steps`. An authored transition is served as authored, with guards in the `MissionGuardEntry` form. A step that authors none carries its one implicit transition `{to: <next step or end>, event: next, guards: [], implicit: true}`. Absent on an on-demand step |
| `workPackageMoves?` | `{from, to}[]` | As authored |
| `completesWhen?` | `{workPackagesIn: string[]}` | As authored |

`MissionStepTransition` is `{to, event, guards, implicit}`.

## Versioning

- Charter contract: one `changes/` fragment with `### Breaking`. The closed response schemas `MissionType`,
  `MissionStepSummary` and `MissionStep` gain required members (`guards`, and `transitions` on steps), so a client
  generated from the previous contract fails to read them.
- Consumers: Core vendors the release it adopts. Core 4.0.0 qualifies on the S1+S2 RC; this joins that RC only if
  ready (Operator, 22 Dec).

## Not in the read

- Actions and action code assets: no actions, by the Operator's ruling of 22 December.
- Emits.
- Terminal outcomes (pending).
- Undertaking-level outcomes and completion.
- Any evaluation of guards or legality.

## As built: tags and refusals (added at the pre-PR review)

- **Tags (#821).** `getEffectiveMissionType`, `-Step` and `-Skeleton` answer an `ETag` from `EffectiveTag` (the read,
  the mission type and the step or skeleton, over the activation's revision and the closure fingerprint) and a `304`
  on a matching `If-None-Match`, compared only once the read's refusals are judged. The pack-scoped mission reads keep
  the pack revision as their `ETag` and take no `If-None-Match` (#487): their body carries content of the packs the
  pack depends on, which the revision does not cover.
- **Where a reference resolves.** Under an activation, among the packs of its composed closure; on a pack-scoped read,
  among the registered packs, each `pack_id` to the first configured pack that declares it, as registration resolves
  it.
- **Refused as `pack_unreadable`, never served in part:** a reference that no longer resolves; an added guard that
  addresses no edge of the lifecycle; an enhancement in force that adds lifecycle guards to a type naming no
  lifecycle. The step read of a step only a replaced version keeps applies no enhancement.

