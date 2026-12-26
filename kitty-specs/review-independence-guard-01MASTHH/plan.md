# Implementation Plan: review independence guard

**Mission**: `review-independence-guard-01MASTHH` | **Spec**: [spec.md](spec.md) | **Issue**: #897

## Technical Context

- Java 25 service (`service/packs`), JSON Schema 2020-12 contracts under `contracts/packs/`, OpenAPI contract
  under `contracts/charter/`. Gate: `./gradlew verifyAll`.
- Built-ins: a closed list in `guard.schema.json` (`implemented_by` pattern) and `BuiltinGuard`; a client
  implements them in its own process (ADR-0054 decision 6).
- Entry config is checked against the guard's `config_schema` by `ReferenceClosure.configProblem`, at load and at
  composition, through the `ConfigSchemas` port (`EmbeddedSchemas`). An absent config is validated as `{}`.

## Design

1. **Contract-owned config schema.** `contracts/packs/interfaces/builtin-review-independent.config.schema.json`,
   self-contained (no `$ref`, RE2-safe patterns), so it compiles under the same rules as a pack `config_schema`.
   Its descriptions carry the evaluation (spec US2). Fields: `separation` (non-empty list of non-empty, unique
   clauses over `role`, `profile`, `tool`), `reviewer_events`, `implementer_events` (non-empty unique event
   tokens, the lifecycle `event` pattern), `since_events` (optional).
2. **Effective config schema.** `BuiltinGuard` gains `REVIEW_INDEPENDENT` and a resource path to its contract
   config schema (empty for the other six). The storage edge loads it from the classpath; the domain asks for
   the effective schema: the guard's own `config_schema`, or its built-in's contract schema. `configProblem` uses
   it, so load and composition share one path (FR-003).
3. **Refusal.** A guard implemented by a built-in that has a contract config schema and declares its own
   `config_schema` is refused at load (FR-004) by the schema (`if`/`then`); `ConfigSchemas.effectiveConfigSchema` also
   prefers the built-in's contract schema, so no path can substitute an authored one.
4. **Bundling.** `service/packs/build.gradle.kts` bundles `interfaces/builtin-*.config.schema.json` beside the
   pack schemas, so the service applies the published file itself.
5. **Served definition.** `MissionGuard.configSchema` stays as authored (absent for this guard); its description
   and `MissionGuardEntry.config`'s say that a built-in's config is checked against the packs contract's
   published schema. Charter contract `changes/` fragment.
6. **Docs.** ADR-0054 amendment (accepted by the Operator, 26 Dec 2026); packs CHANGELOG, README files table, pin guide wording on
   `interfaces/`.
7. **Event names (Operator, 26 Dec, on the Lander's review).** Every event the config names must be one the guarded
   subject's transitions are taken on (`next` always allowed), checked beside the config fit: at load for a subject in
   the pack (`ReferenceClosure`), at composition for another pack's lifecycle (`LifecycleCompose`). The lifecycle and
   step-guard views carry their events; the composition's guard facts (`GuardFacts`) carry the contract built-in, so
   both paths word a refusal alike.

## Plan-point adversarial review (in-session subagents)

Two subagents read the first design and the code first-hand: an opposed reviewer and a contract-compatibility
reviewer. Their findings and handling:

| Finding | Severity | Handling |
|---|---|---|
| Fixed "claim/implement/review cycle" semantics hard-code the foundation lifecycle | HIGH | Operator ruled: events in config (spec ruling 2) |
| The transition's actor is not the reviewer on the lander's `complete` edge (verified: `review-approved` sits on `approve` and `complete`) | HIGH | Reviewers are the actors of `reviewer_events` in the window |
| A hand-off passes when the implementer takes no recorded transition | HIGH | Partly inherent: the guard sees recorded transitions only. Stated in the contract; the window covers every implementer event, not one slot. Put to the Operator with the events question |
| "Current review cycle" lets the first implementer review a fix | HIGH | Window is the whole history unless `since_events` names a boundary |
| `role` ambiguous; dimension list against Wayfinder Q3 | MEDIUM | Operator ruled `role`, `profile`, `tool` only; each dimension defined as the executor records it on the actor |
| Banning `config_schema` needs a special case | MEDIUM | Kept, through one effective-schema path rather than a branch per caller |
| Rule repeated per edge | MEDIUM | Not changed: the issue asks for `config`, and the guard file has no config. Open Packs' concern |
| `on_indeterminate: pass` turns no evidence into a pass | MEDIUM/LOW | Operator ruled: author's choice; ADR states the risk |
| Closed-list widening needs `### Breaking` | MEDIUM | FR-008 |
| Service does not bundle `interfaces/` | MEDIUM | Design 4 |
| Charter contract descriptions change in meaning | MEDIUM | Design 5, FR-005 |
| Cross-pack entry path | LOW | Test through composition |
| Name `review-independent` vs `actors-separated` | LOW | Kept: the issue and the Operator name it review independence; the config already allows any edge |

## Compatibility review

- **Packs contract** (`0.1.0-SNAPSHOT`, toward `0.1.0-rc.8`): every pack that loads under `0.1.0-rc.7` still
  loads. The new refusal applies only to a guard naming the new id. A reader with a closed list of built-in ids
  (Core, doc-kitty's snapshot) refuses a pack that declares the guard until it adds the id: recorded under
  `### Breaking`, as `event_registry` was. A candidate is never the previous release for the Breaking rule, and
  no released contract is broken.
- **Charter contract**: no shape change; two descriptions change meaning for this built-in only. Fragment under
  `contracts/charter/changes/`.
- **Consumers**: Open Packs pins `contract-packs-v0.1.0-rc.7`; it adopts the guard after a release and a pin bump
  (#531). Core keeps `REVIEW_NOT_INDEPENDENT` until a definition declares the guard.

## Work packages

One unit of work (called WP01 above), done on the Mission branch as a single change set, with no `tasks/` work-package
files. The Mission record closes at the plan, deliberately: Spec Kitty rc9's runtime holds this Mission at
`not_started` with `discovery` next (`spec-kitty next`), because it did not record the spec and plan committed here.
Advancing it would replay steps already done, and its preflight asks for `spec-kitty charter synthesize`, a charter
regeneration, which is on hold. The work's record is this plan, the spec, the commits and pull request #898.
