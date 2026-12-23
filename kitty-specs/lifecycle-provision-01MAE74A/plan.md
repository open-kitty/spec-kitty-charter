# Implementation Plan: Lifecycle provision

**Branch**: `kitty/mission-lifecycle-provision-01MAE74A` | **Date**: 2026-12-22 | **Spec**: [spec.md](spec.md) |
**Research**: [research.md](research.md)

**Planning answers.** The Operator/Architect gave a go on 22 December 2026 (relayed by the Custodian Lab dispatcher). He
ruled Q1 ("Build them, guards but no actions") and Q3 ("Same RC as S1+S2 if ready"). Q2, the terminal-state `outcome`,
waits for his design in Wayfinder (§ "Pending slot"). Every decision implemented here is Accepted: ADR-0089 decisions
1–11 and ADR-0050 decisions 8–13 as amended. The choices this plan makes inside them are listed under "Charter's own
choices" for the plan-point review. They are contract work the ADRs leave to the schema and contract work.

## Summary

The work delivers the following:

- The mission type gains `work_package_lifecycle {lifecycle, add_guards?}`.
- Steps gain `work_package_moves`, `completes_when` and Mission-level `transitions {to, event?, guard?}`.
- Step enhancements gain `add_lifecycle_guards`.
- Charter validates all of these: per pack where everything is in the pack, and at composition where a reference
  crosses packs.
- Lifecycle and guard references may cross packs through `depends_on`.
- The pack and activation mission-type reads serve the resolved definition: the steps with their transitions, moves
  and completion; the lifecycle with its edges expanded and every guard that applies to each edge; and each guard's
  definition and implementation.

The packs contract changes additively. The charter contract's mission-type reads gain members; this is recorded as
`### Breaking` because the closed response schemas change shape for generated clients (ADR-0022, NFR-001).

## Technical Context

**Language/Version**: Java 25 (the service). Contracts: JSON Schema (packs), OpenAPI 3.1 (charter).
**Dependencies**: none new.
**Testing**:
- JUnit: domain, storage and closure tests.
- Planted refusal fixtures.
- Contract scenarios (Cucumber).
- The whole-pack round trip.
- `./gradlew verifyAll` on Java 25.
- Qualification through the running service jar and the generated client.
**Constraints**: spec C-001 to C-006.

## Charter Check

| Rule | How this plan meets it |
|---|---|
| The charter's model is canonical; no old shape | `submachine` is never built; no alias, no reader (C-001) |
| Tests and examples carry only the canonical shape | The built-in example pack's software-dev references its work-package lifecycle; invalid shapes are only planted refusal fixtures |
| Contract versioning (ADR-0022) | Packs: `### Added` in the `0.1.0-SNAPSHOT` section. Charter: a `changes/` fragment with `### Breaking` |
| Proportionate adversarial review at plan point and before merge | An in-session review squad on this plan (contract and domain lenses) and a pre-PR squad, posted as "Adversarial review (in-session subagents)" |
| Whole-pack round trip | The new fields round trip; the example pack is extended |
| No mutation-score criterion | A targeted run on changed domain classes at most, triaged per ADR-0062 |

## Work packages

| WP | What | Depends on | Base |
|---|---|---|---|
| WP01 | **Shape**: the packs schemas, DSO, YAML read/write, binding and domain for the mission-type fields and `add_lifecycle_guards`; the refusals that need no lifecycle; round trip; example pack; ADR-0089 wording follow-ups; packs CHANGELOG | — | main |
| WP02 | **Closure**: same-pack consistency of moves, `completes_when` and `add_guards` against the referenced lifecycle; resolution of step-transition guards and added guards (config against `config_schema`); ADR-0089 decision 7's refusals that need the lifecycle | WP01 | main |
| WP03 | **Across packs**: qualified `<pack>::lifecycle:` and `<pack>::guard:` references resolve through the referring artifact's `depends_on` closure (decision 10). The consistency checks of WP02 run at composition when the lifecycle is in another pack. A lifecycle's own guards resolve in its own pack's closure. The enhancement's `add_lifecycle_guards` is judged when composed with its target (decision 7, last refusal) | WP02 | main |
| WP04 | **The reads** (decision 11), and #821's `EffectiveETag` and `If-None-Match` on the three effective mission reads: contract components, the pack and activation mission-type reads, the step reads, resolution of the definition across the closure, enhancements in force on the activation read; charter changelog fragment | WP03, **S2** | **rebased onto S2** |
| WP05 | **Qualification**: contract scenarios. Three materially different definitions (the control, research and retirement, adapted from Crossroads' probes) registered, activated and read through the running service and the generated client | WP04 | S2 |
| WP06 | **Closeout**: docs (descriptor schemas, pack-schema pages, the two diagrams, logical model), the docs changelog entry, an "Amendment: built" note on ADR-0089 and ADR-0050; pre-PR review | WP05 | S2 |

**Sequencing with S2** (agreed with the Forward Bearings session, 22 Dec):
- S2 lands first.
- WP01–WP03 proceed on main. None of their files reads `PackLevel` (checked).
- Before WP04, the branch rebases onto S2's Mission branch (`kitty/mission-composition-without-levels-01MACFJ0`,
  targeting `feat/keystone-s2-levels-out`), or onto main if S2 has merged.
- S2 rewrites the effective-read schemas and mappers. It also moves fixture packs to descriptor `schema_version` "2.0";
  new fixture packs added after the rebase use 2.0.
- The PR targets main and states its base.

## Charter's own choices (for the plan-point review)

The ADRs leave these to "the schema work" or "the contract work".

1. **Field shapes, as ADR-0089 proposes them.**
   - Root: `work_package_lifecycle: {lifecycle: <ref>, add_guards?: [{transition: {from, to}, guard: [GuardEntry]}]}`.
     `<ref>` is `<id>` or `<pack>::lifecycle:<id>`.
   - On a step: `work_package_moves: [{transition: {from, to}}]` and `completes_when: {work_packages_in: [state, ...]}`.
   - On a step: `transitions: [{to, event?, guard?}]`. `to` matches the step-id grammar, or `end`; `event` uses the
     lifecycle event grammar and refuses YAML words; `guard` is `GuardEntry[]`.
   - On a step enhancement: `add_lifecycle_guards: [{transition: {from, to}, guard: [GuardEntry]}]`.
   - `GuardEntry` is the lifecycle schema's, restated in each schema (each schema is self-contained today).
   - `from` and `to` are single state ids; `"*"` is not a value (decisions 4 and 6).
2. **Mission-level transition rules: only what the ADRs decide.** Refused:
   - a `to` that is neither a step id of the type nor `end` (decision 8: "a step id of the same type, or the reserved
     terminal `end`");
   - `end` as a step id, in either list (decision 11);
   - `transitions` on an on-demand step (decision 11: on-demand steps "declare no `transitions`").

   Not refused, because no decision asks for it (plan review, HIGH 1 and MEDIUM 3):
   - two transitions of one step on one event (a guard-selected branch, decision 10);
   - a transition into an on-demand step;
   - unreachable steps (decision 12 of ADR-0089 declines a liveness rule for lifecycles).
3. **On-demand steps** may declare `work_package_moves` (an on-demand step is an activity, decision 4) and
   `completes_when`. They may not declare `transitions`.
4. **Where consistency is judged.**
   - When the lifecycle and guards are in the referring pack: per pack, in the closure (`ReferenceClosure` cascade:
     asset → guard → lifecycle → mission type).
   - When a reference is qualified: at composition, through the `depends_on` closure.
   - **One violation code for one fault, wherever it is judged** (review LOW 10): `artifact_schema_error` with the
     same detail text per fault. Cross-pack *resolution* failures keep ADR-0053 decision 7's `pack_reference_*` codes.
   - Within one source (the lifecycle's own entries on a transition, the mission type's `add_guards` for one edge, one
     enhancement's `add_lifecycle_guards` for one edge), a guard stands once; a repeat is refused, mirroring the
     lifecycle rule (review MEDIUM 4). Entries from different sources may name the same guard.
   - A guard's `implemented_by: <pack>::asset:` **stays refused**. Decision 10 lets guard *references* cross packs,
     not a guard's asset (ADR-0054 decision 11: the asset is pinned by the guard's pack).
5. **The read representation (decision 11: "embedding or linking is the contract work's choice").** Embed.
   - `MissionType` gains `workPackageLifecycle` (absent when the type has none). It holds:
     - `ref`: as authored;
     - `pack`: the holder;
     - the lifecycle's `id`, `title`, `description` and `initial`;
     - `states`;
     - `transitions`: **expanded**, one entry per authored `(from, to, event)` with `"*"` (every non-terminal state
       other than the target) and lists expanded. Each carries `guards`. A guard entry is
       `{guard, pack, config?, blocking, source}`, where `source` is the discriminated object
       `{kind: lifecycle | missionType | stepEnhancement, pack, id}` (review NIT 12).
   - The schema states the semantics of `guards`: every entry applies, and any failing blocking entry blocks the
     transition. The order carries no meaning (review MEDIUM 4). Entries are listed lifecycle first, then the mission
     type's, then enhancements' in EffectivePromptQuery's enhancer order (review LOW 9).
   - `MissionType` gains `guards`: the distinct guard definitions the answer names. Each is
     `{id, pack, title, description?, interface, implementedBy: {builtin} | {asset, pack}, configSchema?, limits?,
     onIndeterminate?}`, with an asset-backed guard's `_links` to its asset read (review LOW 8).
   - `MissionStepSummary` and `MissionStep` gain `transitions`, `workPackageMoves` and `completesWhen`.
     - **Every step of `steps` carries its effective transitions.** An authored one is served as authored, with guards
       in the entry form. A step that authors none carries its one implicit transition (`next` to the following step,
       or to `end`) with `implicit: true` (review MEDIUM 6).
     - On-demand steps carry none.
     - The summary carries all of this so that one mission-type read is the whole definition (SC-003).
   - Provenance: the existing fingerprint and pack revision; nothing new (decision 11's last paragraph).
6. **Resolution across packs on the reads.**
   - Both reads resolve a qualified lifecycle or guard through the referring pack's `depends_on` closure among the
     registered packs.
   - This does **not** decide whether a reference brings the lifecycle or guard into force. That question stays open
     (decision 10's last sentence; review MEDIUM 7).
   - **Dependents** (review MEDIUM 5): removing or replacing a depended-on pack is refused while another pack's
     lifecycle or guard reference names it.
     - *Found in WP03:* the existing check already covers this, and nothing is added.
       - A qualified lifecycle or guard reference resolves only within the writer's `depends_on` closure.
       - The removal dependents check (`RemovalDependents`, kind `depends_on`) refuses removing a pack that another
         pack's `depends_on` names.
       - A transitively referenced pack is protected through the chain of direct dependents.
   - If a reference nevertheless no longer resolves at read time, the read refuses with the existing unreadable-pack
     answer and does not serve a partial definition.
7. **The outcome slot.** See below. Nothing is built.

## Revision identity on the effective mission reads (#821, added 22 Dec)

The Operator, on #821, 22 Dec 2026, relayed by the dispatcher: "(b) Add the ETag in this RC".

- **What to build.** `getEffectiveMissionType`, `getEffectiveMissionStep` and `getEffectiveMissionSkeleton` carry
  `EffectiveETag` and accept `If-None-Match` (304 when the tag matches), like the other effective reads. It is built at
  the source, as #821 and #796 intend: the existing recipe, not a lifecycle-only mechanism.
- **What the recipe covers.** The recipe already digests the activation's revision, the packs of its closure and the
  read's query. The resolved definition depends on those packs and on the step enhancements in force. Activating or
  deactivating an enhancement moves the activation's revision, so the tag moves with it.
- **Changes.**
  - The query part names the mission type, step or skeleton.
  - `EffectiveETag`'s list of covered reads names the three.
  - Contract scenarios move the revision without moving the source fingerprint (a preset applied; an enhancement
    selected or deactivated) and check that the tag changes, and that `If-None-Match` answers 304 when nothing moved.
- **Coordination.** The tag is computed in the effective-read path that S2's WP04 reworks, so this is built after
  S2's read-side work packages, in WP04. `Charter-Source-Fingerprint` stays as it is.
- **Recipe version.** No bump: no existing read answers another body for the same inputs. The three reads are newly
  covered.

## Terminal-state outcome: built (was a pending slot)

The Architect ruled on 22 December 2026, and the Operator confirmed it first-hand: "Lifecycle definitions may declare
optional, author-defined terminal outcome identifiers. No universal outcome vocabulary is mandated." See the Wayfinder
record `docs/context/architect-ruling-2026-12-22-lifecycle-outcomes-and-executable-capabilities.md` at `a2c93a2`.

It is built as Option A of the description sent to the Architect:

- `State.outcome`, only on a terminal state (a `LifecycleYaml` rule, and a domain guard);
- spelling checked in the state-id token grammar, with no YAML 1.1 word;
- round-tripped;
- the built-in example declares `complete` and `abandoned`;
- carried unchanged on the read (WP04).

ADR-0089 decision 12 is recorded as answered in its 2026-12-22 amendment.

## Landing in two changes (Operator's integration ruling, 22 Dec)

The Operator ruled that contributions land into main as each becomes coherent and safe, with no integration branch.
WP01 to WP03 (the packs contract, storage, per-pack closure and composition) need nothing from Keystone S2: they merge
cleanly into main, and `PackGraph.dependsOnClosure` is already there. WP04 (the reads and #821's tag) has no semantic
dependency on S2 either, but it is built on S2's lanes because both rework the effective read service and the
mission-type scenarios. So the dispatcher chose (22 Dec):

1. #845 lands WP01 to WP03 and their docs after its review pass, once the interim Charter RC (current main) is merged or
   tagged. Its release notes say the fields are authorable and validated but not yet served.
2. WP04, then WP05's qualification and WP06's review of the reads, land as a second change after S2, rebased onto main.

## Risks

| Risk | Mitigation |
|---|---|
| S2 conflicts in `EffectiveReadService`, the effective schemas and fixtures | WP04 starts only after rebasing onto S2; WP01–03 avoid those files |
| The guard and lifecycle kinds are `edgeTarget=false` and not "held" at composition (research §2) | WP03 adds a dedicated composition check, like `unresolvedDelegations`, instead of widening `NodeKind` semantics |
| Hand-kept gates (`QualifierParityTest`, `RefusalHandler`, `CheckClosedResponseObjectsTest`, x-source) | Each is updated deliberately, as the change requires |
| Scope creep into executor semantics | C-002, C-004, C-005; the reads serve, nothing evaluates |

## Implementation notes (WP01 to WP03)

- **On-demand steps get their own schema definition** (`OnDemandStep`): the step's fields without `transitions`.
  - So the schema refuses an on-demand step's `transitions` as an unknown key, and no rule is needed.
  - `ExamplePackCoverageTest` showed the need: with a shared definition, the coverage gate would ask for an example the
    rules refuse.
  - A parity test pins the definition as equal to `Step` minus `transitions`.
- **Cascades name the cause first.** A mission type can fail to close only because a lifecycle or guard it names is
  held but does not close. In that case, its reason ends "which does not close", and a write refuses with the cause
  (`ReferenceClosure.Finding#cascades`).
- **ClosureSymmetryTest row 7 is removed.** Under ADR-0089 decision 10, "a lifecycle naming another pack's guard" is no
  longer a per-pack closure fault: the composition resolves it (`LifecycleCompose`; `LifecycleComposeTest`). Its
  load-test twin is changed to "left to the composition". This is a deliberate change of asserted behaviour, made by the
  accepted decision, not a test made green.
- **One new REFERENCES-walk phase** (`lifecycle_bindings`) reads each member's facts once. `ReferencesWalkTest` and
  `FacetRulesTest`, which pin reads per phase, now count it.

## Recorded here

- The field name `add_lifecycle_guards` is decided by this Mission, as ADR-0066's annotation left it to #434.
- This is recorded in the ADR-0089 "built" amendment (WP06; review LOW 11).
- The restated `GuardEntry`, `StateEdge` and `AddedGuards` definitions are pinned equal across the schemas by a parity
  test (review NIT 13).

## Not done here

Decision 11's "each action's code asset" (no actions, by the Operator's ruling); emits and action points, step-enhancement `add_guards`, terminal outcomes (pending), undertaking outcomes and
completion, conditions over Work Package states, Open Packs authoring (#470), Core.
