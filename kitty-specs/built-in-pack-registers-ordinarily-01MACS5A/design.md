# Design: a built-in pack registers like any other pack

Mission `built-in-pack-registers-ordinarily-01MACS5A`. Keystone step S1: retire #818's `ReadOnlyLevel` together with
ADR-0065 D3.

**Status: a design at the plan point.** The ruled points are R1 to R7 (§0). Charter's own design calls are DC1 to
DC10; each goes to the dispatcher, the Architect or the Operator in §11. The plan-point review is §14.

**Grounded in:**

- Charter `origin/main` at `9fbba9043`, which includes Keystone C (#835, ADR-0093) and the sync retirement (#840).
  Line numbers are at that commit.
- Wayfinder `origin/main` at `22d0b7f`: `docs/context/architect-rulings-2026-12-21-keystone-gaps.md`,
  `docs/context/architect-handover-2026-12-21-keystone-consolidated.md`,
  `docs/context/architect-disposition-2026-12-20-keystone-q1-q4.md` and `docs/plans/open-decisions.md`.
- Charter's evaluation, Op `01MABHPG6NFSV28P73QN89GMMH`, `synthesis.md` (gap 3, §C, Sequencing).
- The Keystone plan, `docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md` §15 (#834).
- The S2 design, branch `kitty/mission-composition-without-levels-01MACFJ0`, `design.md` §7 and §10, read only.
- Issue #773 and its comment of 2026-12-19 (Op `01MA89ESXGH5H07ZSPCVXYYF3A`); #818 (closed).

## 0. What is ruled, and what is Charter's

**Ruled (R1 to R7).** Each is quoted as recorded. "Relayed" means given in question dialogs in the Custodian Lab
dispatcher session and relayed by the dispatcher.

- **R1. Retire the level guard.** The Architect's ruling C, 21 December: "C, accepted, implement now. 'Modified since
  registered' is derived on read; restoring the release is allowed; granular writes return activationsAffected; then
  #818's level guard is retired." (Wayfinder `architect-rulings-2026-12-21-keystone-gaps.md`; relayed, pasted by the
  Operator and confirmed first-hand, "Yes, all three".)
- **R2. The read-only-location check stays.** Ruling C accepts Charter's evaluation §C, which says: "Then: #818's
  `ReadOnlyLevel` can be retired. ADR-0081's read-only-location check is a storage concern and stays." The ruling's
  own text does not repeat that sentence; it is ruled by the acceptance of §C ("C, accepted"), and Keystone §15 carries
  it as S1's scope.
- **R3. The sequence.** The Architect's ruling C, as sequenced in the question dialogs: "Then retire #818's
  ReadOnlyLevel" (relayed, as quoted in this Mission's commission). The dispatcher confirmed "start S1 as a Mission once #835 lands" (the dispatcher's
  confirmation, not the Architect's). #835 has landed.
- **R4. A pack is a pack (Keystone D3, Decided).** The consolidated handover of 21 December: the designations "may be
  descriptive labels, but must not intrinsically determine authority, ownership, access, registration, mutability,
  precedence or governance resolution." "Register conforming published offerings through normal supported Charter
  capabilities; do not require reclassification or direct storage manipulation." "Retain genuine read-only guarantees,
  not historical classification-dependent machinery. Reconcile Charter ADR-0065 D3, #773 and #818. No general
  permissions framework, provisioning service or extra storage-guard layer is implied."
- **R5. Granular writes stay; a modification must not pass as the release (Q2, agreed 20 December).** "Whole-pack
  registration is the default means of registering, installing and distributing packs." "Granular modification ...
  must remain possible." "A locally modified pack should not misrepresent itself as an unchanged upstream release."
  The handover adds, of #818: "the latter's level-based mutability guard was an incumbent fix; do not extend it simply
  because it landed."
- **R6. Preserve the integrity model (Q3, agreed).** "Recover and preserve the established integrity levels." The
  required reconciliation: "Distinguish downstream composition integrity from storage writability and authorisation"
  (§8 item 4) and "Treat incumbent level-based guards, including those introduced or retained through Charter #818, as
  transitional implementation rather than enduring domain requirements" (§8 item 6).
- **R7. What waits, and what registration is not.** Ruling C: "Proving the upstream release (#773 digest) waits"
  (dialog Q7, relayed). Q4: "Availability does not imply adoption." Wayfinder's closeout of 14 December, Q8:
  "Registering the foundational pack establishes nothing."

**Charter's design calls (DC1 to DC10).** They are not part of any ruling. §11 puts each to the party that decides it,
with options and a recommendation. Until answered they are proposals; once answered they stay open review items for
the pre-merge review, as ADR-0093's were.

| # | Call | Decides |
|---|---|---|
| DC1 | `getPack` and `getPackDocument` serve a built-in pack (the `404` is ADR-0065 D3 behaviour and goes) | Dispatcher |
| DC2 | `PackRegistration.level` admits `built-in` (`$ref: PackLevel.yaml`), a `### Breaking` response enum change | Operator |
| DC3 | Two contract fragments (`### Breaking` and `### Changed`) and one release changelog entry | Dispatcher |
| DC4 | Keep ADR-0065 D3's identity clauses: a replace keeps the level and the `pack_id`; one writable root | Architect |
| DC5 | Keep the three storage refusal codes as they are (no unification in S1) | Operator |
| DC6 | A new ADR (provisionally ADR-0094) records the retirement; ADR-0065 D3 and ADR-0081 D8 get notes | Dispatcher |
| DC7 | No new read-only marker: the "genuine read-only guarantee" D3 keeps is the storage check | Architect |
| DC8 | The guides document registration of a built-in pack; placement stays supported and stays the qualified path until requalified | Operator |
| DC9 | Close #773 with this Mission's evidence; the proof that waits lives in Keystone §15 | Operator |
| DC10 | Rewrite the #818 scenarios as positive controls; add the #773 journey and the storage-check scenarios | Dispatcher |

## 1. Decision summary

- **The guard goes, whole.** `ReadOnlyLevel` (`domain/ReadOnlyLevel.java:15-51`) and its three calls are deleted:
  the registration's identity step (`PackRegistrationService.java:458-459`), the uninstall
  (`PackUninstallService.java:137-138`) and the mutability check's `writableRootOf` (`PackMutabilityPolicy.java:341`).
  `MutabilityCheck` loses its level case (javadoc `:8-17`, `:130`). No rule keyed on the level takes its place
  (R1, R4, R5; FR-008).
- **The reads go with it (DC1).** `PackSummaryQuery.stored` refuses a built-in pack `404 pack_not_found`
  (`PackSummaryQuery.java:157-165`); `getPack` and `getPackDocument` both judge through it. The refusal is deleted, so
  both answer a built-in pack as any pack, with `registrationState` (ADR-0093).
- **The level is answered (DC2).** `PackRegistration.level` is an inline `[org, project]` enum
  (`contracts/charter/schemas/PackRegistration.yaml:100-110`); it becomes `$ref: PackLevel.yaml`. Without this, the
  mapper (`PackRegistrationMapper.java:217`, `LevelEnum.fromValue`) would throw on a built-in pack, a `500`.
- **The storage check stays (R2).** Three storage checks refuse a pack in a location the service does not own. None
  reads the level. They keep their codes and details (§3; DC5).
- **Integrity is untouched (R6).** No integrity class reads `PackLevel`. Locks bind the packs built on a pack, never the
  pack itself (B8), at every level (§4).
- **Built-in packs, after S1:** registered, replaced, written per artifact, removed and read like any pack (§2). The
  replace keeps the level and the `pack_id` (DC4). A local modification shows as `modified` (ADR-0093).
- **Contract (§6).** No refusal code is added or removed. Lifting the refusals is `### Changed`; the new response enum
  value is `### Breaking`, whose text also says that rc.7's "a built-in pack changes only by replacing its files" no
  longer holds.
- **Records (§8).** A new ADR (provisionally ADR-0094) supersedes ADR-0065 D3's read-only rule and the operator
  decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1`, and amends ADR-0081 D8. ADR-0093 decision 7 gets a cross-reference.
- **S2 (§10).** S1 delivers the three things S2's design §10 asks of it.

## 2. Every place the level guard acts, and what happens without it

### 2.1 The rule and its wiring

| Site | Today | After S1 |
|---|---|---|
| `domain/ReadOnlyLevel.java:15-51` | The rule, stated once: `require(level, write)` throws `409 registration_conflict`, "A built-in pack is read-only; only org and project packs are {registered, removed, changed}." | Deleted |
| `domain/MutabilityCheck.java:8-17`, `:130` | Javadoc: `Live` writes into a built-in pack are refused whole; `judge` throws `registration_conflict` | Javadoc without the level case |
| `application/PackMutabilityPolicy.java:48-52`, `:212`, `:329-343` | Class javadoc; the empty-writes comment; `writableRootOf` calls `ReadOnlyLevel.require(configured.level(), CHANGED)` before the closure is composed | The call and its javadoc go; `writableRootOf` keeps `404 pack_not_found` for an unconfigured pack |

### 2.2 Each path

| Path (operations) | Where the guard acts | Without it | Other checks that still run |
|---|---|---|---|
| **Whole-pack registration** (`registerPackFromArchive` `PUT /packs/{packId}`, `registerPackFromSource` `POST /packs`) | `PackRegistrationService.checkIdentity`, `:457-459`, on the **staged** pack's declared level, first in the identity step | A pack declaring `built-in` is created or replaced as any pack | `requireWritableLocation` (`:408`, before the identity step), the case twin, `pack_id` and name uniqueness, **a replace keeps the level and the `pack_id`** (`requireSameIdentity`, `:493-`; DC4), the version order and restore (ADR-0081 D2, ADR-0093), the preconditions, the mutability gate over the packs it builds on, inbound references, the impact check and its notices |
| **Granular writes** (`registerPack{Directive,Paradigm,Styleguide,Toolguide}`, `putPack{...}`, `putPackRelationship`, `deletePackRelationship`, `deletePackArtifact`: 11 operations) | The mutability check every pack write consults: `PackMutabilityPolicy.liveJudging` → `writableRootOf`, `:263`, `:341` | A built-in pack is written as any pack. ADR-0093's heal records its baseline before the first write, so it then reads `modified` | The mutability levels of the packs it builds on (its own policy never binds it, B8), the impact check and its notices (ADR-0093 decision 6), the commit store's read-only gate (§3), `If-Match` |
| **Pack removal** (`deletePack`, `DELETE /packs/{packId}`) | `PackUninstallService.judgeAndRemove`, `:137-138`, before the location check | A built-in pack is removed as any pack | `requireRemovable` (`:139`, the location check, §3), `If-Match` (`412`), dependents (`409 pack_has_dependents`), the strict compose |
| **Pack read** (`getPack`) | `PackSummaryQuery.stored`, `:157-165`: `404 pack_not_found`, "is a built-in pack: it is read-only and has no registration summary" | `200 PackRegistration`, `level: built-in`, with `registrationState` | `404` for an unknown identifier; `500 pack_unreadable`; the verified read (`stale_input`) |
| **Pack document read** (`getPackDocument`) | Through `PackSummaryQuery.described` → `stored` (`PackDocumentQuery.java:93`) | `200` with the README, or `404 pack_document_not_found` when it holds none | As today |

**The writes that did not consult the guard, and still answer a built-in pack as any pack:** the offering
(`getOffering`), the activation's packs read (`listActivationPacks`), the artifact and preset reads of a pack, the
effective reads. They never refused a built-in pack: C's design §2.3 already answers `unrecorded` for it on the offering
and the activation's packs read. No activation path reads the level to refuse (`grep BUILT_IN` over `service/*/src/main`
finds only the guard, `PackSummaryQuery:159`, storage ordering `StorageRootLocations.java:168`, the round-trip seam
`DomainRoundTrip.java:539` and composition's `PackCompositionResolver.java:1278`).

**A dangling link is fixed on the way.** The preset reads link `pack` to `/packs/{packId}` for every pack
(`PresetMapper.java:55`, `:70`), so a built-in pack's presets linked to a read that answered `404`. After DC1 the link
resolves.

**Not a level guard, and kept.** Three other uses of the level are not write or read refusals of a class of pack:

- `requireSameIdentity` (`PackRegistrationService.java:493-`): a replace that changes `pack_level` is refused `422`.
  It refuses a change of the level, at every level, as it refuses a change of `pack_id` (DC4).
- Storage placement: the level is read from `pack.yaml` (`StorageRootLocations.java:509-523`) and orders the listing
  (`:168`). S2's design §7 keeps both.
- Composition: the layer merge, `pack_level_violation` and the orders of S2's design §7. They are S2's.
- Placement diagnostics of `pack-doctor` and `PackCheck` (`pack-validation/.../placement/LevelRules.java`,
  `OrgFragmentRules.java`): a missing or mismatched `pack_level`, and an org pack without `drg/fragment.yaml`. The
  service's write paths do not run them; S2's design §7 keeps them.

### 2.3 Built-in packs after S1

| Act | Allowed? | As any pack, with |
|---|---|---|
| Registered (create) | Yes | `offering:publish`; the dependencies it names must be held (`pack_dependency_unknown`), so the registering party orders registrations (#773, unchanged) |
| Replaced | Yes | The version order and the restore; the level and the `pack_id` kept (DC4) |
| Written per artifact or relationship | Yes | Locks of the packs it builds on; its own policy does not bind it (B8); the notices; then `modified` |
| Removed | Yes | Dependents, compose, location |
| Read through `getPack` and its document | Yes | `registrationState`: `unrecorded` until registered or first written, then `registered` or `modified` |

**Registration is not adoption (R7).** Registering a built-in pack adds it to no activation: an activation names its
root packs (ruling B3-4, #704; `ActivationConfig.packs`, `minItems: 1`). An activation that already names the pack's
id starts resolving it once it is registered, by its own choice, as for any pack (#773 comment of 2026-12-19).

## 3. What stays: the read-only location (R2)

The storage owns a fact about a pack's **directory**: whether the service owns it. Three checks judge it, one per write
path. None reads the level, and none changes.

| Path | Check | Refuses | Code | Detail |
|---|---|---|---|---|
| Whole-pack registration | `WholePackWriteStore.requireWritableLocation`, `PackCommitStore.java:482-501`, called at `PackRegistrationService.java:408`, **before** the identity step | The entry `<writable root>/<packId>` is a link, dangling, not a plain directory, or does not resolve to itself | `422 validation_failed` | "The pack directory ... is not a plain directory of the pack domain; a pack is stored at `<config-root>/packs/<packId>`." (`:523-527`) |
| Granular writes and the commit | `DomainRepositoryService.writableRealDirectory`, `:683-699`, through `Locations.whyReadOnly` (`StorageRootLocations.java:320-335`) | A pack whose real directory is outside the configuration root (ADR-0038 as amended 2026-10-31, #287) | `500 pack_unreadable` | "pack ... is linked from outside the configuration root; it is read-only through the service" |
| Pack removal | `PackRemovalStore.requireRemovable` → `CommitStorePackWriteStore.requireRemovableEntry`, `:438-475` (ADR-0081 D8, P9) | A pack not directly under the writable root, or a linked pack | `409 registration_conflict` | "... is in a read-only location; only a pack the service stores is removed." / "... is a link; remove the link to remove it." |

**The two checks are distinct, and only the level one goes.**

- The level guard reads `pack_level` from the pack's `pack.yaml`; the storage checks read the filesystem (links, real
  paths, the writable root). Neither reads the other's input.
- On the removal they share one code, `registration_conflict`, and differ in detail. Today the level guard runs first
  (`PackUninstallService.java:138`, then `:139`), so a built-in pack in a read-only location answers the level's
  detail. After S1 it answers the location's. The scenario `pack-uninstall.feature:301` ("A pack in a fixed, read-only
  location is not removed") already pins the location answer for an org pack; S1 adds the same for a built-in one
  (WP01).
- On the granular writes, the guard ran in the mutability check, before the commit; the storage check runs in the
  commit. A built-in pack linked from outside the root answered `409` and will answer `500 pack_unreadable`.
- **Scenario harness note.** The contract scenarios' fixed packs (`ScenarioLocations`) override no `whyReadOnly`, so a
  granular write into a fixed pack is not refused there. The `500` path is pinned by unit tests at the built-in level
  (beside `StorageRootLocationsTest:341` and `LinkedPackCommitTest`), not by a scenario (WP01).

**The three codes differ for one storage fact.** That predates S1 and is outside the guard (DC5, §11).

## 4. Integrity: nothing relied on the level guard (R6)

- **The model.** ADR-0012 decisions 2, 3 and 8 (a level per artifact, tighten never loosen, "the level binds every
  later pack"), ADR-0030 (removal by a derived pack), ADR-0063 (the policy file, the highest level along the closure).
  They protect a pack's artifacts **from the packs built on it**.
- **The pack's own policy never binds the pack (B8),** decision `DM-01M6RAA6Y7NVVGKVKQV05GZYES`: "A pack's own policy
  does not bind the pack itself; it protects its artifacts from other packs." `PackMutabilityPolicy.judgingOf` removes
  the written pack's own policy (`:246-258`), for every level. The level guard was a second, level-keyed refusal on top
  of that, not part of it.
- **No integrity class reads the level.** `PackLevel` appears in 0 of `MutabilityPolicySource`, `PerPackPolicy`,
  `ScopedPolicies`, `EdgeIndexRules`, `MutabilityLevel`, `PolicyYaml`, `InForceStates`, `EnhancementCompose`,
  `RelationRules`, `PackRulesets`, `RefusalHandler`, and the activation checks `DocumentRules` (the floor and lock refusals) and `ActivationExclusionService`. Where `LayerMerge`, `ClosureView`, `InForceResolution` and
  `EffectiveSet` read it, they order composition (S2), not locks. "The levels" in `MutabilityPolicySource.java:19` are
  mutability levels.
- **The lock refusals never came from the guard.** `governance_policy_violation` (the write gate) and
  `override_not_permitted`, `artifact_locked` and `artifact_required` (composition and activation) are raised by
  policy code; `ReadOnlyLevel` raises only `registration_conflict`.
- **What changes for a built-in pack's own locks.** Charter's example `built-in` pack locks `DIRECTIVE_001` and the
  fallback profile (`example-packs/built-in/policy.yaml:21-24`). After S1 a granular write into the built-in pack may
  change them, as a write into an org pack may change its own locked artifacts today. This is not a consumer adopting
  the pack while overriding its protected guidance (Q3): the pack itself changes, its read says `modified`, and a
  whole replacement reports lost locks in its notices (ADR-0093 decision 6). A pack built on it still cannot override
  the locked artifact. WP02 pins both halves on the example packs.
- **Authorisation is unchanged.** Every pack write requires `offering:publish` whatever the level (the `security` of
  each write path). Who may change a stored pack is a separate concern (Q3's responsibility boundary).

## 5. ADR-0065 D3, exactly, and what replaces it

**D3 today** (`docs/adr/0065-pack-registration-replaces-the-whole-pack.md:209-222`), "Only org and project packs are
writable":

> The `pack_level` of the staged pack must be `org` or `project`; built-in is read-only (`409 registration_conflict`).
> On a replace the level and the `pack_id` must equal the stored pack's (`422`). For a new pack, no configured pack may
> hold its `pack_id` or its name (`409`). The shared `<config-root>/packs` directory is the one writable root.

It carries a clarification of 2026-12-20 (`:49-69`: #818 extended the rule to every write) and a note of 2026-12-21
(`:214-218`: it "retires together with `ReadOnlyLevel` once a modified pack shows on read, in step S1"). Its source is
the operator's decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` of 2026-11-06 ("At which levels may a pack be registered or
deleted?" — "org and project only; built-in is read-only"), cited by rule G1
(`docs/architecture/composition-and-activation-rules.md:567-571`, `:1622`).

**D3 says nothing about the reads.** The `404` of `getPack` and `getPackDocument` for a built-in pack follows from its
"read-only": the summary "has no registration summary" (`PackSummaryQuery.java:162`), and the contract says
"PackRegistration.level is org or project" (`packs_packId.yaml:282-284`). S2's design §10 lists it as D3 behaviour.

**What replaces it.**

- **Superseded:** the first sentence ("must be `org` or `project`; built-in is read-only") and the title's restriction.
  The level decides no write and no read (R4). Every write into a pack is judged by the same checks at every level; a
  local modification shows as `modified` (ADR-0093), which is how Q2's "must not misrepresent itself" is met (R1, R5).
- **Kept, restated:** a replace keeps the level and the `pack_id` (`422`); a new pack takes no configured `pack_id` or
  name (`409`); `<config-root>/packs` is the one writable root (DC4).
- **Superseded with it:** the operator decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1. The authority is R1 and R4:
  the Architect ruled the guard retired and the level out of registration and mutability.
- **Not changed:** ADR-0081 D8's location and link refusal (R2). D8 loses only "a built-in pack" from its `409` list
  (`docs/adr/0081-pack-uninstall-and-the-version-order.md:150`).

## 6. Contract impact

### 6.1 Classification (ADR-0022, 0.x)

| Change | Class | Why |
|---|---|---|
| 14 writes accept a built-in pack: the 11 granular writes, `deletePack`, and the two registrations (`registerPackFromArchive`, `registerPackFromSource`), whose refused job no longer ends `409` for the level | Changed | A refusal is lifted with no shape change, as ADR-0093's restore was classified |
| `getPack`, `getPackDocument` answer `200` for a built-in pack, not `404 pack_not_found` | Changed | The same: a refusal is lifted |
| `PackRegistration.level` admits `built-in` | **Breaking** | Response schemas are closed, so "adding a response enum value ... is a breaking change" (`docs/development/rest-resource-conventions.md:171-173`). A client generated from rc.7 with a strict enum fails on `built-in` |
| Refusal codes | None | `registration_conflict` stays raised: duplicates, case twins, a graph document the author wrote, the uninstall's location and link (`CharterRefusalCode.yaml:481-484`). No code is removed, so no generated client's code enum changes |
| Prose: the write paths' `409` descriptions, `packs_packId.yaml:38-41`, `:170`, `:230`, `:282-284`, `packs_packId_doc.yaml:30`, `responses/PackDocumentNotFound.yaml`, `CharterRefusalCode.yaml:41-43`, `PackRegistration.yaml:105-106`, `OfferingPack.yaml:88` | Changed | Folded into the fragments |

**The commission's "non-breaking".** Lifting the refusal is non-breaking, as the commission says. The new enum value
is breaking under the repository's own rule, and Keystone §15 already expected "the `### Breaking` fragment". Both
hold: two fragments (DC3). `0.2.0-SNAPSHOT` already holds Breaking fragments (ADR-0093's `DELETE`s), so the next
candidate is a breaking minor anyway.

### 6.2 Fragments

- `contracts/charter/changes/<date>-a-built-in-pack-is-registered-like-any-pack.md`, `### Breaking` (WP01): the enum
  value, and the sentence that rc.7's "a built-in pack changes only by replacing its files" no longer holds. What a
  consumer changes: regenerate, read `built-in` in `PackRegistration.level`, and stop relying on `409` to keep a
  built-in pack unchanged; read `registrationState` instead. Text in `contracts/` of this Mission.
- `contracts/charter/changes/<date>-built-in-pack-writes-and-reads.md`, `### Changed` (WP02): the lifted refusals and
  the reads.
- `docs/changelog/<date>-a-built-in-pack-registers-like-any-pack.md` (WP03): the release note, which states that the
  2026-12-20 entry's rule no longer holds.

### 6.3 Scenarios and examples (DC10)

Fixture churn, all in `contracts/charter/scenarios/`:

| File | Today | After S1 | WP |
|---|---|---|---|
| `pack-write-refusals.feature:10` (header), `:208-259` (Outline, 8 writes), `:260-331`, `:332-366` | Granular writes into the built-in `core` are `409 registration_conflict` | Rewritten as positive controls: the same writes into `core` are done as into `qa`; the header line goes. About 120 lines | 01 |
| `registration/pack-uninstall.feature:318-361` | A stored pack declaring `built-in` is neither removed nor changed piecemeal | Rewritten: it is removed and written; plus a built-in pack in a fixed location is refused by the location check (detail "read-only location") | 01 |
| `registration/whole-pack-registration.feature:947-966` | A pack declaring `built-in` is refused `409` | Rewritten: it is `created`, and `getPack` reads `level: built-in`. `:213-240` (an `org` upload over a stored built-in pack is `422`) is unchanged | 01 |
| `pack-document.feature:290-305` | A built-in pack has no document read: `404` | Rewritten: its document is read | 02 |
| `registration/registration-state.feature:88-121` | Built-in `unrecorded` on the offering only | Adds `getPack` of the built-in pack: `unrecorded` | 02 |
| New `registration/built-in-pack-registration.feature` | — | The #773 journey: the example `built-in` pack from an archive into an empty root, then `org-base`; a granular write makes it `modified`; the restore; its own lock does not bind it, `org-base` still cannot override it; removal refused while `org-base` depends on it, then done | 02 |

**Examples.** No example asserts the level refusal. WP01 adds `PackRegistration.built-in.yaml` (a built-in pack's
read) so the new enum value has a canonical example. `ExampleCoverageTest` registers a copy of the built-in example
pack to produce `pack_storage_full` and `registration_timed_out` (`ExampleCoverageTest.java:71-74`); both still refuse
for their own reasons, before the identity step.

**The switch gate.** `switch-gate.yaml` holds an operation `ready` only while a scenario asserts each status it
declares (`SwitchGate.java:29-48`). The rewritten scenarios stop asserting `409` on the granular writes and
`deletePack` through the built-in pack. A scan of the scenarios at `9fbba9043` finds another `409` assertion for each
of the 12 operations (for example `directives.feature:87`, `relationships.feature:112`, `pack-write-refusals.feature:194`
for the three `putPack...` outline rows, `activation-ruling-changes.feature:476`, `pack-uninstall.feature:311`). The scan
is textual; WP01 confirms it with the gate's report (`service/deployable/build/reports/switch-gate/switch-gate.md`).

**Unit tests that change with the model.**

- `PackMutabilityPolicyTest.java:388-414`: deleted with the rule. Its positive control stays as a test that a write
  into a built-in pack is judged by the policies of the packs it builds on, as for an org pack.
- `PackRegistrationServiceTest.java:540-546`: becomes "a built-in pack is created as an org pack is".
- `PackSummaryQueryTest.java:42-50`, `PackDocumentQueryTest.java:88-95`: become reads of a built-in pack.
- New: the storage checks refuse a built-in pack in a read-only location, on all three paths, with today's code and
  detail (§3).

## 7. Charter changes, at the design level

| Concern | Change | WP |
|---|---|---|
| The rule | Delete `ReadOnlyLevel` | 01 |
| Registration | Delete the call and its comment in `checkIdentity` | 01 |
| Uninstall | Delete the call and its comment; the class javadoc says "a removable pack" without "org or project" (`PackUninstallService.java:22-27`) | 01 |
| Mutability check | Delete the call in `writableRootOf`; rewrite `PackMutabilityPolicy`'s and `MutabilityCheck`'s javadoc | 01 |
| Contract | `PackRegistration.level` → `$ref: PackLevel.yaml`; the write paths' `409` prose | 01 |
| Mapper | None beyond regeneration: `LevelEnum.fromValue(level.token())` then accepts `built-in` | 01 |
| Reads | `PackSummaryQuery.stored` keeps only the configured lookup; the javadocs of `PackSummaryQuery` and `PackDocumentQuery`; the read prose | 02 |

No pack file or packs-contract schema changes, so the whole-pack round trip is untouched (NFR-003). Mutation testing,
if run, is targeted at `PackSummaryQuery`, `PackUninstallService` and `PackMutabilityPolicy` (ADR-0062).

## 8. Records

### 8.1 A new ADR (DC6)

Provisionally **ADR-0094**, "A built-in pack is registered, written and read like any pack". Its number is chosen when
it is written, against `main` and the open PRs. S2's design also names a provisional ADR-0094; whichever is written
first takes it. Contents:

- **Status: Accepted**, with R1 to R7 ruled (each quoted and labelled as in §0) and DC1 to DC10 listed as open review
  items with the answers of §11.
- **Decision:** the level decides no write and no read; ADR-0065 D3's read-only rule is superseded and its identity
  clauses kept (DC4); the storage check stays (R2); no new read-only marker (DC7); integrity unchanged (§4).
- **Supersedes:** ADR-0065 D3 (in part), the operator decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1`, rule G1.
- **Amends:** ADR-0081 D8 (drops "a built-in pack" from its `409` list).
- **Relates:** ADR-0093 (why it is now safe: the modification shows on read, the restore is allowed and the result
  reports `previousRegistrationState` and `previousRevision`), ADR-0012, ADR-0063, #773, #818.

### 8.2 Notes on other records

- **ADR-0065:** `decision_status` and a dated note under Status: D3's first sentence is superseded by ADR-0094; the
  clarification of 2026-12-20 and the note of 2026-12-21 stay as written. D3 gets an inline note.
- **ADR-0081:** `decision_status` and a note on D8.
- **ADR-0093:** a note on decision 7 ("Out of scope: retiring #818's level guard"): done by ADR-0094.
- **#818:** it has no ADR of its own. Its records are ADR-0065's clarification of 2026-12-20, the changelog entry
  `docs/changelog/2026-12-20-a-built-in-pack-is-read-only-on-every-write.md` and rc.7's `### Breaking` item
  (`contracts/charter/CHANGELOG.md:52-64`, and the migration note at `:38`). They are history and are not edited; the
  new fragment and changelog entry say the rule no longer holds.
- **The rules page:** G1 (`composition-and-activation-rules.md:567-571`) is marked superseded, and its row at `:1622`.
- **The Keystone plan §15:** a dated line under "Sequence" that S1 is done, pointing to ADR-0094. Nothing else changes.
- **Wayfinder:** nothing here. The open decisions say "the reconciliation of Charter ADR-0065 D3, #773 and #818 is
  Charter's"; the dispatcher may tell Wayfinder it is done.

### 8.3 Docs

- `docs/guides/run-the-service.md:182-189` ("A built-in pack is placed, not registered") and `:470-472` (the
  troubleshooting entry): rewritten per DC8.
- `docs/guides/compose-packs.md:253-262`, `:376`, `:435`, `:449`: the level rule goes; the location rule stays.
- `docs/development/http-status-codes.md:79`: the built-in clauses of `registration_conflict` go.

### 8.4 Issues

- **#773:** its acceptance criteria are a recorded ruling, a scenario that registers `foundation` into an empty root
  and then an org pack, and guides that say how a foundational offering is provisioned. S1 delivers all three (DC9).
- **#818:** closed; referred to.
- Nothing is filed.

## 9. Consequences for Open Packs, Core and the release

- **Open Packs.** Nothing to do. Its seven built-in packs (`foundation`, `writing`, `testing`, `refactoring`,
  `architecture`, `planning-analysis`, `built-in`) can now be registered, in dependency order.
- **Core.** Nothing until it reads the service. A client generated from this contract reads `built-in` in
  `PackRegistration.level`.
- **Release.** After rc.7, in the same candidate as ADR-0093. The Operator cuts it.
- **Not addressed here** (#773's comment of 2026-12-19): whether a replacement release that adds must-have items or
  locks to a stored activation's closure needs confirmation (B6, "never impose"), and first-start provisioning. The
  notices of ADR-0093 report such a change; neither question is ruled, and neither is S1's.

## 10. The S2 dependency

S2's design §10 ("What S2 relies on from S1"), checked item by item:

| S2 needs | S1 provides |
|---|---|
| 1. No write path refuses by level: `ReadOnlyLevel` and its wiring gone (`PackMutabilityPolicy.java:335-343`, `PackRegistrationService.java:429`, `PackUninstallService.java:138`, `MutabilityCheck`'s level case) | All deleted (§2.1, §7). S2 cites lines at `827475117`; at `9fbba9043` they are `:341`, `:459` and `:138` |
| 1. `PackSummaryQuery.java:147` (`PACK_NOT_FOUND` for a built-in pack) goes with S1 | Deleted (DC1); it is `:159` at `9fbba9043`. `getPackDocument`, which shares it, goes too |
| 2. ADR-0065 D3 superseded; the built-in pack registers through ordinary registration, so an entry names `built-in` by `pack_id` and a version | ADR-0094 (§8.1); registration and the version history work for a built-in pack as for any pack |
| 3. `PackLevel` left as a placement label | Kept: storage placement, the replace's identity check (DC4) and, until S2, composition read it. S2's §7 keeps `PackRegistrationService.java:464-467` (the identity check at `827475117`) unchanged, so DC4 agrees with S2 |

**For S2 to note:** the ADR number (§8.1); the moved line numbers; the new scenario file
(`built-in-pack-registration.feature`), whose built-in and `org-base` packs S2's composition changes may touch.

## 11. Design calls for the dispatcher, the Architect and the Operator

Each call has options and a recommendation. Ruled points (§0) are not reopened here.

**For the Architect** (readings of the rulings):

- **DC7. What "Retain genuine read-only guarantees" keeps.** The handover's D3 also says: "An authorised install,
  replacement or retirement of a read-only offering is distinct from ordinary consumer editing." That sentence can be
  read as foreseeing offerings that refuse ordinary editing, by something other than their level. Charter has no such
  marker today; only the storage location is read-only.
  - (a) For S1, the storage check of §3 is the read-only guarantee kept: a location the service does not own. Nothing
    new is added. A released offering that must not be edited is deployed read-only (linked from outside the
    configuration root), and an edit through the service shows as `modified` (ADR-0093). *(Recommended.)* It is
    genuine (a filesystem fact), not classification-dependent, and D3 adds "No general permissions framework,
    provisioning service or extra storage-guard layer is implied". A non-level marker can be commissioned later if a
    journey needs one.
  - (b) Add a non-level marker on a registered offering now (for example a flag recorded with the registration, or a
    separate scope) that refuses granular writes into it, while whole replacement and removal stay allowed. It carries
    #773 option (a)'s immutability half without the level, but it is a new guard, needs a contract shape, and Q2 keeps
    granular writes.
  - (c) Keep refusing granular writes into a *registered* built-in pack only. Rejected: it is the level guard again
    (R1, R4).
- **DC4. ADR-0065 D3's identity clauses.**
  - (a) Keep them: a replace keeps the level and the `pack_id` (`422`). *(Recommended.)* It refuses a *change* of the
    level at every level, not a class of pack; S2 keeps it (§10); retiring it now would be a second behaviour change
    with no ruling or journey asking for it.
  - (b) Retire the level clause now: a replace may change `pack_level`. Revisit when S2 or later decides `PackLevel`'s
    fate.

**For the Operator** (contract, release and issues):

- **DC2. `PackRegistration.level` and the Breaking entry.**
  - (a) `$ref: PackLevel.yaml`, a `### Breaking` fragment. *(Recommended.)* One canonical level enum; the reads need it.
  - (b) Keep `getPack` refusing a built-in pack, so the enum need not change. Rejected: it keeps D3 behaviour that S2
    needs gone, and leaves the preset `pack` links dangling (§2.2).
  - (c) Drop `level` from `PackRegistration`. A larger Breaking change, and S2 keeps the level as a placement label.
- **DC5. The three storage codes (§3).** One storage fact answers `422`, `500` or `409` by path.
  - (a) Keep them in S1, and record the inconsistency under "Not done" in the PR. *(Recommended.)* R2 says the check
    stays; changing codes is a Breaking change outside the guard's retirement, and no consumer has asked.
  - (b) Unify them in S1 on one code (`registration_conflict`, `409`): Breaking on two paths.
  - (c) Unify in a later contract minor, on the Operator's word.
- **DC8. The guides.**
  - (a) `run-the-service.md` documents registering the built-in packs, in dependency order, as available; placing
    files stays supported (ADR-0086, the deployer decides how the service runs) and stays the qualified path until a
    requalification. *(Recommended.)* The guide was requalified on rc.7, and the new journey is not yet qualified.
  - (b) Make registration the documented path now, and requalify in this Mission.
- **DC9. #773.**
  - (a) Close #773 at landing, with this Mission's evidence. The proof of the upstream release that waits (dialog Q7)
    is tracked in Keystone §15's "Still waiting" and Wayfinder's open decisions. *(Recommended.)* Its acceptance
    criteria are met, and issue rules file nothing new for a waiting ruling.
  - (b) Keep #773 open, narrowed to the proof.

**For the dispatcher** (Charter's calls, for approval):

- **DC1. The reads (§2.2).** (a) `getPack` and `getPackDocument` serve a built-in pack. *(Recommended;* D3 lists
  "access" among what a designation must not determine, so this follows R4 closely.) (b) Keep the `404`. Rejected with
  DC2 (b).
- **DC3. Fragments (§6.2).** (a) One `### Breaking` (the enum, the rc.7 sentence) and one `### Changed` (the lifted
  refusals), plus one release changelog entry. *(Recommended.)* (b) One `### Breaking` fragment for everything.
- **DC6. The record (§8.1).** (a) A new ADR, provisionally ADR-0094, with notes on ADR-0065, ADR-0081 and ADR-0093.
  *(Recommended:* it supersedes an operator decision and a decision of an accepted ADR, as ADR-0081 and ADR-0093
  did.) (b) Notes on ADR-0065 and ADR-0081 only.
- **DC10. Scenarios (§6.3).** (a) Rewrite the #818 scenarios as positive controls and add
  `built-in-pack-registration.feature` with the #773 journey and the integrity pair. *(Recommended:* tests carry the
  canonical behaviour, C-004.) (b) Delete the #818 scenarios and add only the journey.

## 12. Risks

- **A consumer relied on the `409` to keep a built-in pack unchanged.** It now changes. Mitigation: the Breaking text
  says so; `registrationState` shows it; Core does not call the service yet.
- **A built-in pack's own locks can be edited in place** (§4). It is the same for every pack (B8); the read shows
  `modified`. If the Architect answers DC7 (b), this changes.
- **The removal of a built-in pack in a read-only location changes its detail** from the level's to the location's
  (same code). A client that parsed the detail is outside the contract.
- **Scenario fixed packs are writable by granular writes** (`ScenarioLocations`), so no scenario can pin the `500`
  storage refusal. Unit tests pin it (§3).
- **The ADR number** collides with S2's provisional one (§8.1).

## 13. Work-package outline (no tasks.md yet)

| WP | Scope | Requirements | Depends on |
|---|---|---|---|
| WP01 | The writes: delete `ReadOnlyLevel` and its three calls and javadoc; `PackRegistration.level` → `PackLevel`; the write paths' prose; `PackRegistration.built-in.yaml`; the `### Breaking` fragment; the unit tests of §6.3 for the writes; the storage-check tests at the built-in level; the rewritten `pack-write-refusals.feature`, `pack-uninstall.feature` and `whole-pack-registration.feature` scenarios | FR-001, FR-002, FR-003, FR-005, FR-006, FR-007, FR-008, FR-009 | none |
| WP02 | The reads and the journey: `PackSummaryQuery.stored`, the read javadocs and prose; the `### Changed` fragment; `pack-document.feature`, `registration-state.feature`; the new `built-in-pack-registration.feature` (the #773 journey, `modified`, the restore, the integrity pair, the removal) | FR-004, FR-007, FR-009 | WP01 (the enum) |
| WP03 | Records and docs: ADR-0094; the notes on ADR-0065, ADR-0081 and ADR-0093; G1; the guides; the status-code reference; the release changelog entry; the Keystone §15 line | FR-010, FR-011 | WP01, WP02 (wording) |

They land as one PR into `feat/keystone-s1-retire-level-guard`, which the Operator merges to `main`.

## 14. Adversarial review at the plan point

### How it was arranged

- **A self-review in two passes.** This planning agent had no tool to start subagents, so it could not run in-session
  reviewers. It re-read the evidence twice after drafting, once per lens, and folded the findings below:
  - **a code lens:** every file and line the design cites, re-read at `9fbba9043`; the callers of the guard; the
    storage checks; the integrity classes; the switch gate; the tests and scenarios that pin the guard;
  - **a dispositions lens:** the design against ruling C, the consolidated handover's D3, Q2 to Q4 as relayed, the
    evaluation, Keystone §15, S2's design §10, #773 and its comment, and the charter's model, issue and review rules.
- **Independent reviews** are to be run afterwards by the coordinating session; their findings will be folded here.

**Limitations.**

- It is a self-review: the same agent produced and assessed the design, in one session, anchored on its draft. It is
  not independent in any sense the charter describes; it is recorded as what it is.
- Nothing was run: no build, no unit test, no scenario and no switch-gate report. The behavioural claims (the `500`
  without DC2, the switch gate's coverage, the storage answers for a built-in pack) rest on reading code and a textual
  scan, and are to be proven by WP01 and WP02.
- The list of open pull requests came back empty from the REST API; the ADR number stays provisional (§8.1).
- The Architect's sequencing words and the dispatcher's confirmation (R3) are known only as the commission relays them.

### Findings and how each was handled

**Code lens.**

| # | Sev. | Finding | Handling |
|---|---|---|---|
| K1 | MEDIUM | Rewriting the #818 scenarios removes `409` assertions on 12 operations; the switch gate holds an operation `ready` only while each declared status is asserted | Checked: a textual scan finds another `409` assertion for each (§6.3). WP01 must confirm it with the gate's report |
| K2 | LOW | The placement diagnostics (`LevelRules`, `OrgFragmentRules`) read the level and were not listed | Fixed: §2.2, "Not a level guard, and kept" |
| K3 | LOW | Counts and lines: 14 writes, not 13 (11 granular, `deletePack`, 2 registrations); `judgingOf` is `:246-258`; the case twin is `:484-492` | Fixed: §4, §6.1, research E6, spec SC-001 |
| K4 | LOW | The activation checks (`DocumentRules`, `ActivationExclusionService`) were missing from the "reads no `PackLevel`" list | Checked (they do not read it) and added: §4, NFR-002 |
| K5 | NIT | S2's design cites lines at `827475117` that have moved | Noted: §10 |

**Dispositions lens.**

| # | Sev. | Finding | Handling |
|---|---|---|---|
| D1 | MEDIUM | DC7 understated the handover's "An authorised install, replacement or retirement of a read-only offering is distinct from ordinary consumer editing", which can be read as foreseeing a non-level read-only offering | Fixed: DC7 quotes it and puts the reading to the Architect with three options; the recommendation (a) keeps S1 to the storage check, with a later commission possible |
| D2 | MEDIUM | The commission calls the change non-breaking, but the new response enum value is breaking by the repository's rule | Resolved: lifting the refusal is `### Changed`, the enum value `### Breaking` (§6.1, DC2, DC3); Keystone §15 expected a Breaking fragment |
| D3 | LOW | R2 (the location check stays) rests on the acceptance of the evaluation §C, not on the ruling's own words | Fixed: stated in R2 |
| D4 | LOW | Q4 and the closeout's Q8 (registration is not adoption) were not shown to hold | Fixed: §2.3, with ruling B3-4 |
| D5 | LOW | #773's open questions (confirming a replacement that adds must-haves or locks; first-start provisioning) were not dispositioned | Fixed: §9, "Not addressed here" |
| D6 | NIT | DC1 follows D3's "access" closely | Fixed: DC1 cites it |
| D7 | NIT | R3's quotation comes from the commission's relay, not a Wayfinder record | Fixed: R3 says so |

No HIGH was found. Nothing is deferred. Every open choice is in §11.
