# Code review: WP04, the reads (pre-PR squad, 23 Dec)

Three in-session subagents read `1aa8102f8..2737898ed` read-only, each through one lens: the resolution and read wiring;
the contract and HTTP semantics; and docs against code, with test coverage. None ran a build. Each finding is below with
what was done, by severity; duplicates across lenses are merged.

## HIGH

- **The scenarios contradicted #821.** Three steps of `effective-mission-types.feature` still asserted "no ETag" on the
  effective mission reads. Earlier runs did not catch it, because S2's base was red there.
  - Fixed: they assert the tag.
  - New scenarios cover:
    - a `304` on the type and step reads with their own tags;
    - a `304` on the skeleton read under `*`;
    - a `404` under `If-None-Match: *` for an unknown step or skeleton, so a refusal comes before the tag;
    - the pack reads answering `200` to their own tag.
- **Cross-pack resolution was catalog-wide, not closure-aware.** `DefinitionScope` mapped each `depends_on` `pack_id`
  to the first configured pack that declares it. Under an activation, that could be a version the activation did not
  compose, and the effective tag would not cover it.
  - Fixed: under an activation, a reference resolves among the packs of the activation's composed closure. That closure
    admits one pack per `pack_id` and per name, which also settles the duplicate-name finding below. The closure is
    passed from the session to the holding read.
  - The pack-scoped read keeps the registered packs, first by `pack_id`, which is how registration resolves a pack
    (`ClosureRoots`).
- **The step-place read applied the winner's enhancements to a replaced version's type.** That could turn a valid step
  read into `pack_unreadable`.
  - Fixed: that read applies no enhancement, since the step body serves no lifecycle.
- **The activation path had no tests.** Fixed:
  - `effective-mission-type-definition.feature` reads a type whose lifecycle, added guards and enhancement in force
    reach the wire. It checks the source kinds, the guard's pack and source, the config as JSON text, the implicit step
    transition, the moves and the completion, and that the pack read adds no enhancement's guards.
  - `DefinitionScopeTest` covers:
    - a qualified reference inside and outside the writer's closure;
    - resolution under an activation's closure against resolution among the registered packs;
    - an unreadable unrelated pack;
    - reuse of a loaded pack.

## MEDIUM

- **Every mission-type read read every configured pack's descriptor.**
  - Folded: under an activation, only the closure's packs are candidates.
  - Folded: a pack the read already loaded is not loaded again.
  - Folded: an unrelated pack whose descriptor cannot be read is no candidate, so it no longer refuses every read.
  - Left: the pack-scoped read still lists the registered packs, as registration does on every write. Caching it is
    not this change.
- **Duplicate pack names could collapse scope members.**
  - Settled by the closure fix: composition refuses a duplicate name in a closure.
- **The charter change fragment omitted two behaviours.** Fixed:
  - The fragment now names `MissionGuardLimits`.
  - It lists the refusal cases: an added guard that addresses no edge, and an enhancement on a type without a
    lifecycle.
  - It gives the entry order (stable, carries no meaning).
  - A `### Fixed` fragment records that the pack-scoped mission reads no longer answer `304`.
- **`EffectiveETag.yaml` did not list the mission reads or their query.** Fixed. Its stale "today v4" now reads v5.
- **Thin ETag tests.** Folded through the new scenarios above.

## LOW

- **"Canonical JSON text" was inaccurate**: it is compact JSON, keys in authored order. The schemas, the ADR and the
  data model now say so.
- **`stepSummary` answered `transitions: []` where the step read answered none.** Fixed: both use one rule, absent
  or present.
- **The data model said nothing of the tag rules or the refusals.** Fixed: "As built: tags and refusals".
- **A skeleton read computes the definition it does not serve.** Left: the order of refusals is unchanged, and a
  definition that does not resolve refuses the type's reads alike. Noted for a later change.
- **A missing descriptor of an enhancing pack hid its cause.** Left: it cannot happen under an activation, whose
  closure holds the pack.

## Open, for the Architect

- **Under a layer merge, an enhancement written for one version of a mission type meets the winning version.** When
  the winner's lifecycle lacks the edge the enhancement names, the activation's read refuses `pack_unreadable` until the
  packs agree. Composition judges `add_lifecycle_guards` against the targeted pack's version, not the winning one.
- **The question:** should composition judge it against the winner, so the activation write refuses instead? The ADR
  amendment and the fragment state the behaviour, and nothing is decided here.

## NIT

- Folded: the ADR's `updated` date and wording.
