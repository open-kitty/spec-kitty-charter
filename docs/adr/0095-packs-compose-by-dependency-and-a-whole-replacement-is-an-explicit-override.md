---
title: "ADR-0095: Packs compose by dependency, and a whole replacement is an explicit override"
description: "Accepted. The holder that builds on every other holder of an id wins; replacements and settlements are explicit overrides entries; pack_level is a display label."
doc_status: active
updated: 2026-12-23T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-22'
type: ADR
kind: ADR
related:
  - adr/0048-pack-composition-and-the-named-packs-split
  - adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions
  - adr/0059-switch-gate-cascade-edges-and-activation-rulings
  - adr/0012-pack-mutability-policy
  - adr/0030-removal-is-distinct-from-deactivation
  - adr/0038-one-configuration-root-a-directory-per-domain
  - adr/0066-a-step-enhancement-may-contribute-prompt-fragments
  - adr/0020-offering-and-activations
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0094-the-pack-level-decides-no-write-registration-or-read
  - adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version
  - architecture/composition-and-activation-rules
  - guides/compose-packs
audience:
  - profile: pack-author
    guidance_text: Read this for how a dependent replaces an artifact or a preset of a pack it builds on, how a contest is settled, and why pack_level decides nothing.
  - profile: contract-consumer
    guidance_text: Read this for the removed PackLevel, the optional OfferingPack.level label, the required schema_version 2.0 and the drg-fragment kind.
  - profile: charter-service-contributor
    guidance_text: Read this before you change the compose, the merge, the preset winner, the floor or any order a read answers.
  - profile: core-maintainer
    guidance_text: Read this for what a client generated from this contract no longer reads, and for what Core's descriptor model must accept.
---

<!-- cspell:ignore organisational artefacts behaviour artefact relecently -- verbatim quotations of the rulings, in British English -->

# ADR-0095: Packs compose by dependency, and a whole replacement is an explicit override

## Status

**Accepted**, 2026-12-23, by the Architect, first-hand in the Custodian Lab lander's session, recorded on
[#858](https://github.com/open-kitty/spec-kitty-charter/pull/858#issuecomment-7989284429); he also confirmed that the dispositions below are his (constraint C-009 of the Mission). Proposed 2026-12-22. Mission `composition-without-levels-01MACFJ0`, Keystone step S2. The design is
`kitty-specs/composition-without-levels-01MACFJ0/design.md`; its §3 states the algorithm, §6 the presets and §14 the
retirement of the pack level.

Each ruled point carries its provenance, as the Keystone page §15 does:

- **Decided (Wayfinder):** recorded in Wayfinder at `d01c443`, in the rulings record or the Architect's answers.
- **Decided (in session):** given by the Operator or the Architect to this Mission, relayed by the dispatcher, with a
  Decision Moment under the Mission's `decisions/`.
- **Relayed:** a dialog answer in the Custodian Lab dispatcher session, relayed by the dispatcher, not yet recorded in
  Wayfinder.

### What is ruled

- **R1 (ruling A, Decided, Wayfinder).** "The winner is the holder that builds on every other holder (depends_on ∪
  parent_pack), subject to inherited integrity."
- **R2 (ruling A, Decided, Wayfinder).** "Unordered holders are a contest settled only by an overrides entry from a
  common dependent."
- **R3 (ruling A and D3, Decided, Wayfinder).** "No depth or order tie-breaks." The level decides nothing.
- **R4 (ruling B, Decided, Wayfinder).** "The required-presence floor is the union across the closure." The
  `parent_pack` relaxation of decision `01M6ZCXAJ9MTTF9XJSR89F3NYG` ends.
- **R5 (ruling B's refinement, dialog Q5 and Q6, Relayed).** "Dependency order; applied only." Its "applied only"
  half is superseded by DC-2 (below); its "Dependency order" half stands, with DC-7's entry.
- **R6 (answer 1, a1).** Decided (Wayfinder): "A whole replacement must be an explicit override naming its target and
  authored-against version", which the Wayfinder text continues "refused or surfaced". Relayed (dialog Q2): "refused",
  "with the same compose refusal as a5", "no new shape".
- **R7 (answer 5, a5, Decided, Wayfinder).** "The settlers are themselves a contest: the one that builds on the other
  wins; if unordered, the composition is refused and surfaced until a common dependent settles it. No new rule."
  Refined by DC-6: unordered settlers that agree pass.
- **R8 (dialog Q3, Relayed).** The stable id of a named pack is the ULID `pack_id`.
- **R9 (the Operator's ruling of 21 December 2026, Decided, in session; `01MACWV1E4YM7F1YW4ZVJEM7HB`).** "A pack is a
  pack. We are retiring the semantic distinctions between built-in, organisational, project and personal packs. These
  are historical artefacts of CLI-bundled distribution, not meaningful domain classifications. This is not merely the
  deprecation of the 'built-in' enum value. The entire pack-level concept is being retired as a driver of domain
  behaviour. Provenance, ownership, access, authored integrity, mutability, registration and adoption are separate
  concerns. Precedence follows dependency relationships, subject to authored integrity restrictions." It agrees with
  Wayfinder D3.
- **R10 (the Operator's direction of 21 December 2026, Decided, in session; `01MACXG3JH8B5DJJ2WR6ZQ0DD6`).** S2
  "eliminates semantic pack levels throughout the implementation, contracts, documentation and assurance machinery",
  and of #823's built-in-first ordering test: "Preserve the guarantee, not the historical ordering." The Operator's
  qualification of the same day (`01MACYRAQSM3Z497ZFJR4N56GK`): "Do not accommodate superseded tests by reproducing
  the obsolete implementation."

**Decided by dialog** (21 December 2026, question dialogs in the dispatcher session, relayed by the dispatcher; each
has a Decision Moment):

| Call | Who | Answer |
|---|---|---|
| DC-2, the floor's reach | Architect and Operator | "(b) Every governing copy in closure" (`01MACH4SE3GPP2PHC0YKRDZMTF`). It supersedes R5's "applied only"; ADR-0020 ruling 3 stands |
| DC-5, settlement integrity | Architect | "(a) Only an 'open' copy" (`01MACH4XVFY0CDDYH8K8KPDPG9`). DIV-219 retires |
| DC-6, agreeing settlers | Architect | "Accept when they agree" (`01MACH51Z8X8V7A4QRN40Q0X0C`) |
| DC-7, presets under a1 | Architect | "Require an entry" (`01MACH560RVZKB8N62A42NSR50`) |
| DC-14, the overrider order of the marks | Operator | "(b) Dependency order, then URN" (`01MACH59EWS0MZETE2197MHWS3`). It amends the ruling of 2026-11-12 on #439 |
| DC-19, the Mission's shape | Operator | "One Mission, separate retirement lane" (`01MACX470KE54X5W63AAP7B7BP`) |
| DC-20, an authored `pack_level` | Operator | "Leave it migrated as a label, similar to the pack description: no impact, but convenient. it can be handy for display purposes." (`01MACX4BYA1R58WBFKGNPF9ZV1`) |
| DC-3, the label's shape | Operator | "Free text, optional, ≤64 chars" (`01MACXQJYKTJJPDX34NKV3674C`) |
| DC-12, `schema_version` | Operator | "Update the schema, we are going to have a set of RC releases anyway, and the schema hasn't been released as a non RC relecently." (`01MACXQRYPD79YRV68WE5TB0B9`) |
| DC-21, the fragment kind | Operator | "Rename to '`drg-fragment`'" (`01MACXR3RHQBY1WFCR4MAHPJYP`) |
| DC-22, packs named `built-in` | Operator | "Rename it in the Open Packs follow-up" (`01MACX4H4SB403CPXH94TC7Z26`). By a later Operator ruling (22 December, relayed), Open Packs' aggregator becomes `general-purpose` in S4, so Charter's example pack, which shared the name and a synthetic id, is renamed `baseline` with its own `pack_id`, `01MAFKF3P1FPM2JN46QW7EB9SE` (`01MAG3W4CWZK3FY7PE05H5XW1R`) |
| DC-23, the label in the charter contract | Operator (relayed: the recommendation stands) | `level` stays only on `OfferingPack`, as an optional display string (`01MACXQYD23SPCD9E2VGWG47QM`) |

**The Operator's acceptance of the override route** (22 December 2026, question dialog in the dispatcher session,
relayed by the dispatcher: "Accept as designed"; Decision Moment `01MAG3VH57Y7MPX631T480XX7F`). Adding an override is a descriptor decision, made by a whole-pack
write: the `overrides` entry lives in `pack.yaml`, which only a whole-pack registration changes. Later edits of the
replacing copy stay granular, through the per-artifact writes. No new endpoint is added.

**The Architect's dispositions on the pull request** (23 December 2026, question dialogs in the dispatcher session,
relayed by the dispatcher). They rule DC-24, DC-26 and DC-27 and the two migration calls, and confirm DC-7:

- **DC-26 and DC-27.** "Accept DC-26 and DC-27 as described. DC-26 must preserve dependency-based composition. Do not
  introduce a general requirement that steps and Mission Types be co-located, or extend what registration permits.
  DC-27: contradictory settlements must be refused without inventing an implicit precedence or selecting an arbitrary
  winner." And: "The successful Charter review and CI establish evidence for the Charter implementation. They do not
  establish interoperability with Core. Qualify the compatible composition through the existing consumer journey once
  the relevant service and client are available. No additional release prerequisite or assurance mechanism is
  required."
- **DC-24.** "Accepted. Reading the minimum identity metadata from previously registered packs is legitimate migration
  behaviour, not the compatibility machinery we ruled out. Charter may recover pack_id, name and pack_version to
  preserve registration identity, uniqueness, version rules, history and pinning. Pre-2.0 packs remain unavailable for
  composition and are reported as awaiting upgrade. The Operator decides whether and when to upgrade, re-register or
  retire them. Do not interpret, translate or execute their obsolete content. Do not introduce a legacy composition
  path or compatibility layer. Operations requiring an unavailable pack must not silently proceed with an incomplete
  composition."
- **Removal beside a pre-2.0 pack, and faults excused past one** (decision 9). "Accepted in principle. The intention is
  to allow the Operator to upgrade, re-register or retire existing packs incrementally, without requiring legacy
  composition support or an atomic ecosystem-wide migration. Conditions: Do not interpret obsolete dependency
  declarations. Defer only validation that genuinely depends on unavailable legacy information. Continue to enforce all
  independently verifiable constraints. Revalidate affected dependency closures as packs are upgraded. Allow unaffected
  compositions to remain operational. Do not serve an incomplete composition as valid or complete." These rules
  concern registration and removal tolerance only: no read serves a closure that holds a pre-2.0 pack.
- **The preset diamond (DC-7).** "Refusal is the intended behaviour for competing preset declarations. Distinguish
  multiple dependency paths to the same originating declaration from independently supplied declarations competing for
  the same identity. The former is not a conflict. The latter must not be resolved through implicit precedence,
  traversal order or content equality. Retain DC-7. Do not introduce additional settlement machinery without a
  demonstrated consumer need. The diagnostic should identify the competing declarations so the author can resolve the
  conflict."

### What is Charter's

Charter's own design calls (design §11) are **open review items** for the pre-merge review, whether or not the
dispatcher approved them:

| # | Call | Charter's answer |
|---|---|---|
| DC-0 | The authored-against form, and preset settlement | A version label (dialog Q4, relayed); settling a preset contest waits for a journey |
| DC-1 | The shape of the explicit entries | Three forms in the one `overrides` list |
| DC-4 | Authored-against on `depends_on` | Not in S2; S3 designs the grain |
| DC-8 | Which copies a replacement names | Each copy it directly replaces; naming one further down changes nothing |
| DC-9 | Checking the authored-against version | Its form only, a PEP 440 version |
| DC-10 | The name `LayerOverride` | Kept; its sides lose `level` |
| DC-11 | Presentation order without level | Closure order ties by configured id; prompt fragments follow the enhancing pack's closure order, then the enhancement id; listings by URN |
| DC-13 | Entries that do not count | Ignored, never refused alone; named when the contest stays unsettled |
| DC-15 | Change contests | Unordered changers contest apart from holders, settled by their own entry; ordered changers do not contest |
| DC-16 | Refusal codes for invalid entries | `pack_sibling_conflict`, reused |
| DC-17 | The preset entry form | `{preset, replaces, version}` |
| DC-18 | Agreement and the authored-against version | The same contest and the same member suffice |
| DC-24 | Identity of a stored pack whose descriptor is invalid | The raw `pack_id`, `name` and `pack_version`, and nothing else |
| DC-25 | The closure tag | `charter-closure/v2`, with no level |
| DC-26 | A step held without its mission type | Refused `pack_sibling_conflict` unless a holder of the mission type builds on its holder |
| DC-27 | One settler's two settlements of one contest | It disagrees with itself; refused as disagreeing settlers |

## Context

- **Composition was decided by level.** Packs merged built-in, then org, then project; the level that applied won
  an id; two holders at one level contested and only the derived distribution pack could settle them; a pack could
  build only on packs at its own level or one nearer built-in (`pack_level_violation`). A project pack that redefined
  an org pack's artifact won without depending on it or saying so.
- **The rulings retire that.** Ruling A puts precedence on dependency (R1 to R3); answer 1 asks that a whole
  replacement be explicit (R6); answer 5 settles settlers by dependency (R7); ruling B makes the floor closure-wide
  (R4). The Operator's ruling R9 retires the pack level as a driver of any domain behaviour, and R10 asks that the
  assurance machinery stop asserting it.
- **ADR-0094 (S1) already took the level out of registration, writes, removal and reads**, and left to S2 the
  replace-keeps-level clause and `pack_level_violation`.
- **The descriptor changes once.** The `overrides` entries change shape, so the descriptor's version changes, and
  DC-12 makes it required. DC-21's rename goes in the same break.

## Decision

1. **The winner is the holder that builds on every other holder** of an id, over `depends_on` ∪ `parent_pack`
   (`<`). The per-id rules run only over an acyclic closure: a cycle is refused `pack_dependency_cycle` before any
   contest is judged.
2. **A whole replacement is an explicit entry** `{artifact, replaces, version}`. Every holder names each copy it
   directly replaces (DC-8), by the replaced pack's `pack_id` and the `pack_version` it was authored against. A holder
   that builds on another holder of the id without such an entry is refused `pack_sibling_conflict` (a bare
   redefinition). For a mission type the entry covers its steps; a step has no entry of its own. A pack that holds a
   step of a mission type but not the mission type is refused the same way unless a holder of the mission type builds
   on it: when it builds on a holder, it redefines that mission type bare; when it builds on none, it holds a step of a
   mission type it does not build on (DC-26). A pack read from files holds a step only with its mission type, so this
   keeps the compose total rather than changing what registration accepts.
3. **Unordered holders are a contest.** A settlement `{artifact, member, version}` counts only when its pack builds on
   every contestant and holds no copy. Of two counting settlers, the one that builds on the other decides (a5);
   unordered settlers that name the same member pass, and settlers that disagree are refused (DC-6). One settler whose
   settlements of one contest name different members disagrees with itself and is refused likewise (DC-27). Entries
   that do not count are ignored and named if the contest stays unsettled (DC-13), with one exception: a settlement by
   a pack that holds a copy of the artifact is refused, not ignored (decision 6), since a holder replaces and does not
   settle. Unordered changers of one id
   (graph `overrides` edges) contest apart from holders and are settled the same way (DC-15).
4. **Integrity gates every replacement and every displacement.** A replaced copy must be `open` along the closure
   without its replacer (C21); a copy a settlement displaces must be `open` along the closure without the member and
   the settlers (DC-5), otherwise `override_not_permitted`, whose detail says when no settlement can pass.
5. **Presets follow the same order.** The copy whose selection applies is that of the holder that builds on every
   other holder, and that holder names each copy it directly replaces with `{preset, replaces, version}` (DC-7).
   Unordered holders of a preset id are refused; no entry settles them. The floor is the union of the must-have items
   of every governing preset copy in the closure, a replaced copy's included (DC-2).
6. **Invalid entries are refused with the same code** (DC-16): a replacement by a non-holder, one naming a pack not
   built on or not holding the id, and a settlement by a holder are `pack_sibling_conflict`, naming the declaring pack
   first. A malformed entry is a schema violation.
7. **The pack level decides nothing (R9, DC-20).** Nothing reads `pack_level` for composition, precedence,
   placement, registration, access or integrity. `PackLevel` and its contract schema, `pack_level_violation`,
   `pack_level_mismatch`, `pack_level_missing`, `org_fragment_missing`, level placement and the built-in-first listing
   go. `pack_level` stays as an optional free-text label of at most 64 characters on one line (DC-3), passed through
   as authored and answered once, on `OfferingPack.level`, omitted when the pack declares none (DC-23). No other tier
   takes its place.
8. **Orders follow dependencies, never a level.** The closure order breaks ties by configured id; the environment
   marks name overriders in dependency order, then by URN (DC-14); prompt fragments follow the enhancing pack's
   closure order, then the enhancement id (DC-11); listings are by URN. The pack listing is ordered by configured id,
   and its fingerprint stays deterministic over the listing order (R10, design §14.8). The closure tag becomes
   `charter-closure/v2` (DC-25).
9. **The descriptor is `schema_version: "2.0"`, required (DC-12), and `org-fragment` is `drg-fragment` (DC-21).** A
   stored pack whose `pack.yaml` predates 2.0 (it declares no `schema_version`, or a version string below `"2.0"`)
   refuses the closures that hold it `pack_unreadable`, naming the remedy:
   register the pack's 2.0 release at a newer `pack_version`, remove it, or re-provision a read-only location. A
   replace goes over such a pack by its raw `pack_id`, `name` and `pack_version` (DC-24); when those cannot be read,
   it is refused `409 registration_conflict`, naming the remedy "remove the pack, then register it". There is no
   reader of the old shape and no deprecation window.
10. **The override route (the Operator's acceptance).** A pack adds, changes or drops an `overrides` entry by a
    whole-pack registration of its new `pack.yaml`. A per-artifact write that would make its pack redefine an id without
    an entry, or leave a contest unsettled, is refused as the compose refuses it (`422 pack_sibling_conflict`); one
    that writes a copy of an id an ancestor holds `extendable` or `locked` is refused first by the mutability gate
    (`409 governance_policy_violation`). Once the entry is registered, the replacing
    copy is edited through the per-artifact writes. No endpoint is added.

Both contracts take a `### Breaking` minor (ADR-0022, 0.x). The charter contract loses `PackLevel`, the `level` member
of 16 schemas, four codes (`pack_level_violation` and `pack_level_mismatch` from `CharterRefusalCode`,
`pack_level_missing` and `prompt_slot_not_empty` from `DiagnosticCode`) and `EffectiveStepPrompt.diagnostics`, and
`OfferingPack.level` becomes an optional string; the packs
contract requires `schema_version: "2.0"`, changes the `overrides` item and renames the fragment kind.

### Supersedes and amends

**Supersedes, by clause:**

- [ADR-0048](/adr/0048-pack-composition-and-the-named-packs-split/) decision 5's "it sets no load order"
  (`parent_pack` builds on, for precedence); decision 7, the level rule, whole; decision 10's "an id must be unique
  across every pack in a compose" (its "URNs stay global and unqualified" and "which pack holds an artifact is
  provenance, not identity" stand); and the Amendment 2026-11-18, the derived distribution pack and its level clause.
- [ADR-0053](/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions/) decision 6's "one `depends_on`
  closure at one level" and "across levels the layer merge applies" (its "pack ids and pack names are unique across a
  compose without exception" stands); decision 8, whole.
- [ADR-0038](/adr/0038-one-configuration-root-a-directory-per-domain/) decision 3's serving "at the `pack_level` its
  `pack.yaml` declares" (a pack is served by its directory), and its "built-in first, then by name" listing (by
  configured id).
- [ADR-0066](/adr/0066-a-step-enhancement-may-contribute-prompt-fragments/)'s unversioned slot path: every readable
  descriptor is 2.0, so a slot that holds text is always refused, and its warning retires.
- [ADR-0094](/adr/0094-the-pack-level-decides-no-write-registration-or-read/) DC4's level half ("a replace keeps the
  level"); the `pack_id` half stands.
- Decision `01M6ZCXAJ9MTTF9XJSR89F3NYG` (a replaced preset copy requires nothing).
- G4 of `storage-profile-guarantees-01MA9NHX` (#823): its determinism guarantee is kept and its built-in-first
  position is retired.

**Amends:**

- ADR-0048 decision 9: "the distribution pack may settle it" reads "a pack that builds on every contestant", and
  ordered changers no longer conflict. ADR-0053 decision 5: who settles.
- [ADR-0059](/adr/0059-switch-gate-cascade-edges-and-activation-rulings/) decision 3: the grain stays whole
  replacement; the mechanism is the explicit entry.
- [ADR-0012](/adr/0012-pack-mutability-policy/) decisions 1 and 8: "replaced by a later level" reads "replaced by an
  explicit replacement".
- [ADR-0030](/adr/0030-removal-is-distinct-from-deactivation/) decision 2: "change existing ones within their level"
  reads "replace existing ones by an explicit replacement, as integrity allows".
- ADR-0066 decision 5: the fragment order (DC-11).
- The operator ruling of 2026-11-12 on #439: the overrider order (DC-14).

The level vocabulary of ADR-0005, 0011, 0037, 0042, 0049, 0050, 0065, 0070 and 0075 is kept as written, as records,
each with a dated note pointing here.

## Consequences

- **Packs users wrote can be refused after the release.** A pack that replaced another's artifact without depending
  on it is now a refused contest; a dependent that redefines an id needs a replacement entry; a dependent's same-id
  preset copy needs a preset replacement entry; a contest whose displaced copy is `extendable` (the default) or
  `locked` cannot be settled. Each refusal names the packs and the fix.
- **Unordered settlers that agree now pass**, and a pack may depend on any pack, whatever its label.
- **Every stored pack must be re-registered at `schema_version: "2.0"`**, dependencies first, before a closure that
  holds it composes. The impact check does not refuse a write only because another stored pack predates 2.0; it names
  such packs in `packsAwaitingUpgrade`.
- **One-time changes.** The closure order and the configured-packs fingerprint change once; every
  `governanceFingerprint` changes once (`charter-closure/v2`); marks among unrelated overriders follow the URN.
- **Consumers regenerate their client.** Open Packs moves its 19 packs to 2.0, adopts `drg-fragment`, renames its
  aggregator and retires its tier rules and docs in S4; Core regenerates its client and accepts the 2.0 descriptor.
- **The record-keeping.** The composition rules, the resolution and logical models, the descriptor page, the guides,
  the glossary and the divergence register state the dependency model; the older records keep their text with a
  dated note.

## Open

- The Architect's acceptance of this ADR (C-009).
- Charter's design calls above, as open review items for the pre-merge review, except DC-24, DC-26 and DC-27,
  which the Architect ruled on 23 December.
- Qualifying the compatible composition through the consumer journey with Core, once the service and client are
  available (the Architect, 23 December).
- Wayfinder is to record the relayed dialog answers (Q2 to Q6), DC-2, DC-5, DC-6, DC-7, DC-14, R9 and DC-20, and to
  check DC-7's reconciliation with ruling B as recorded (design §6, §9).
- Whether other relationships carry an authored-against version is S3's design (DC-4).

## References

- Mission `composition-without-levels-01MACFJ0`: `spec.md`, `design.md`, `decisions/`.
- Wayfinder, [composing packs](https://github.com/open-kitty/wayfinder/blob/main/docs/architecture/domain/knowledge-establishment-and-guidance.md#composing-packs)
  and [the consolidated handover, D3](https://github.com/open-kitty/wayfinder/blob/main/docs/context/architect-handover-2026-12-21-keystone-consolidated.md#d3--a-pack-is-a-pack).
- [Composition and activation rules](/architecture/composition-and-activation-rules/);
  [Compose packs](/guides/compose-packs/).
