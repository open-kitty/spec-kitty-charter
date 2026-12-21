# Design: a built-in pack registers like any other pack

Mission `built-in-pack-registers-ordinarily-01MACS5A`. Keystone step S1: retire #818's `ReadOnlyLevel` together with
ADR-0065 D3.

**Status: a design at the plan point, revised after two independent reviews (§14).** The ruled points are R1, R4, R5,
R6 and R7 (§0); R2 and R3 are Charter's readings, labelled as such. Charter's own design calls are DC1 to DC12; each
goes to the dispatcher, the Architect or the Operator in §11.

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

**Ruled (R1, R4 to R7), and Charter's readings (R2, R3).** Each is quoted as recorded. "Relayed" means given in
question dialogs in the Custodian Lab dispatcher session and relayed by the dispatcher. Wayfinder's record of ruling C
says "The implementation order the message gives is Charter's, and is not Wayfinder's to decide", and treats Charter's
evaluation as evidence. So only ruling C's own words are ruled; the order and the evaluation's sentences are Charter's
reading.

- **R1. Retire the level guard.** The Architect's ruling C, 21 December: "C, accepted, implement now. 'Modified since
  registered' is derived on read; restoring the release is allowed; granular writes return activationsAffected; then
  #818's level guard is retired." (Wayfinder `architect-rulings-2026-12-21-keystone-gaps.md`; relayed, pasted by the
  Operator and confirmed first-hand, "Yes, all three".)
- **R2. The read-only-location check stays (Charter's reading, anchored on R4).** Charter's evaluation §C says:
  "Then: #818's `ReadOnlyLevel` can be retired. ADR-0081's read-only-location check is a storage concern and stays."
  The evaluation is evidence, not a ruling, and ruling C does not repeat that sentence. The ruled anchor is the
  handover's D3: "Retain genuine read-only guarantees, not historical classification-dependent machinery" (R4).
- **R3. The sequence (Charter's order, relayed).** Ruling C itself says "then #818's level guard is retired", after
  the derived state, the restore and the notices. The order in which Charter carries it out is Charter's (Wayfinder's
  record, above). The commission relays "Then retire #818's ReadOnlyLevel" from the question dialogs, and the
  dispatcher's confirmation "start S1 as a Mission once #835 lands" (the dispatcher's, not the Architect's). #835 has
  landed.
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

**Charter's design calls (DC1 to DC12).** They are not part of any ruling. §11 puts each to the party that decides it,
with options and a recommendation. Until answered they are proposals; once answered they stay open review items for
the pre-merge review, as ADR-0093's were.

| # | Call | Decides |
|---|---|---|
| DC1 | `getPack` and `getPackDocument` serve a built-in pack (the `404` is ADR-0065 D3 behaviour and goes) | Dispatcher |
| DC2 | `PackRegistration.level` admits `built-in` (`$ref: PackLevel.yaml`), a `### Breaking` response enum change; it follows from R4 ("access") and S2 §10 | Dispatcher |
| DC3 | Two contract fragments (`### Breaking` and `### Changed`) and one release changelog entry | Dispatcher |
| DC4 | Keep ADR-0065 D3's identity clauses: a replace keeps the level and the `pack_id`; one writable root | Architect |
| DC5 | Keep the three storage refusal codes as they are (no unification in S1) | Operator |
| DC6 | A new ADR, ADR-0094, records the retirement; ADR-0065 D3 and ADR-0081 D8 get notes | Dispatcher |
| DC7 | The "genuine read-only guarantee" D3 keeps is the storage check only; the Charter-mediated read-only offering stays open | Architect |
| DC8 | The guides document registration of a built-in pack; placement stays supported; the next candidate's qualification covers the registration path | Operator |
| DC9 | Close #773 with this Mission's evidence, re-pointing its references to Wayfinder's open decisions | Operator |
| DC10 | Rewrite the #818 scenarios as positive controls; add the #773 journey, the placed-pack journey and the storage-check tests | Dispatcher |
| DC11 | Supersede the operator decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1: the Operator acknowledges it | Operator |
| DC12 | A lock held downstream over a built-in artifact no longer freezes the built-in pack's own copy (§4) | Architect |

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
  mapper (`PackRegistrationMapper.java:217`, `LevelEnum.fromValue`) would throw on a built-in pack: a `500` on
  `getPack`, and on the registration job's read after the commit (`PackRegistrationMapper.java:96-113`), when the pack is
  already stored.
- **The storage check stays, and S1 closes its gap (R2, §3).** Three storage checks refuse a pack in a location the
  service does not own; none reads the level, and they keep their codes and details (DC5). The create and the removal
  do not consult the read-only rule of a pack domain linked from outside the configuration root (#285), so today only
  the level guard stops `deletePack` of a built-in pack there. S1 makes both consult it, as the commit and the
  replace already do, which restores ADR-0081 D8's "never deletes outside its writable root".
- **Integrity is untouched (R6).** No integrity class reads `PackLevel`. Locks bind the packs built on a pack, never the
  pack itself (B8), at every level (§4).
- **Built-in packs, after S1:** registered, replaced, written per artifact, removed and read like any pack (§2). The
  replace keeps the level and the `pack_id` (DC4). A local modification shows as `modified` (ADR-0093).
- **Contract (§6).** No refusal code is added or removed. Lifting the refusals is `### Changed`; the new response enum
  value is `### Breaking`, whose text also says that rc.7's "a built-in pack changes only by replacing its files" no
  longer holds.
- **Records (§8).** A new ADR, ADR-0094, supersedes ADR-0065 D3's read-only rule and the operator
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

- The default: a pack whose `pack.yaml` declares no level is an org pack, on upload (`PackRegistrationService.java:274-276`)
  and in storage (`StorageRootLocations.java:512-523`). Nothing defaults to built-in.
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

## 3. What stays: the read-only location (R2), and the gap S1 closes

### 3.1 Where built-in packs sit

- **By default a built-in pack sits in the writable pack domain**, `<config-root>/packs` (`ConfigRoot.java:12`, `:18`:
  "A built-in pack is provisioned by copying it into `packs/`"; `run-the-service.md:182-189`). No storage check applies
  to it there. So in the qualified deployment every refusal S1 lifts is visible to a user: the built-in packs become
  writable and removable through the service.
- **The only read-only mechanism is a link** out of the configuration root: a pack entry linked to a directory outside
  it, or the whole pack domain linked out (#285; ADR-0038 as amended 2026-10-31). No guide documents it as a way to
  deploy a read-only offering, and this design does not recommend it (DC7).

### 3.2 The three storage checks

The storage owns a fact about a pack's **directory**: whether the service owns it. Three checks judge it. None reads
the level.

| Path | Check | Refuses | Code | Detail |
|---|---|---|---|---|
| Whole-pack registration | `WholePackWriteStore.requireWritableLocation`, `PackCommitStore.java:482-501`, called at `PackRegistrationService.java:408`, **before** the identity step | The entry `<writable root>/<packId>` is a link, dangling, not a plain directory, or does not resolve to itself | `422 validation_failed` | "The pack directory ... is not a plain directory of the pack domain; a pack is stored at `<config-root>/packs/<packId>`." (`:523-527`) |
| Granular writes, and the whole-pack replace | `DomainRepositoryService.writableRealDirectory`, `:683-699`, through `Locations.whyReadOnly` (`StorageRootLocations.java:320-335`); called by `commitEdited` (`PackCommitStore.java:366`) and `replaceWhole` (`:680`) | A pack whose real directory is outside the configuration root (ADR-0038 as amended 2026-10-31, #287) | `500 pack_unreadable` | "pack ... is linked from outside the configuration root; it is read-only through the service" |
| Pack removal | `PackRemovalStore.requireRemovable` → `CommitStorePackWriteStore.requireRemovableEntry`, `:456-475` (ADR-0081 D8, P9) | A pack not directly under the writable root, or a linked pack | `409 registration_conflict` | "... is in a read-only location; only a pack the service stores is removed." / "... is a link; remove the link to remove it." |

### 3.3 The gap: a pack domain linked out (code review H1)

- `StorageRootLocations.writeRoot()` (`:125-127`) answers the `packs` path as configured. When `packs` is itself a link
  to a directory outside the configuration root, `whyReadOnly` calls every pack in it read-only, but:
  - `requireRemovableEntry` compares real paths (`sameDirectory`), so a pack in the linked-out domain counts as
    "under the root", and it never consults `whyReadOnly`;
  - `requireWritableLocation` passes too, and `create` (`PackCommitStore.java:787-`) writes into the outside
    directory.
- Only `commitEdited` and `replaceWhole` call `writableRealDirectory`, which refuses.
- **Today** the level guard alone stops `deletePack` of a built-in pack there. An org pack there is already removable,
  and a new pack already creatable, against ADR-0081 D8's "the service never deletes outside its writable root"
  (`docs/adr/0081-pack-uninstall-and-the-version-order.md:150-151`) and ADR-0038's read-only rule.
- **After S1, without a fix,** the service would also delete a built-in pack outside its writable root.

**The fix, in S1 (WP01).** The removal (`requireRemovableEntry`, and `removeWhole` before its rename) and the create
(`requireWritableLocation`, or `create` before its move) consult `Locations.whyReadOnly` over the real directory, as
`writableRealDirectory` does for the commit and the replace. The answers keep each path's code: the removal
`409 registration_conflict` with a "read-only location" detail, the create `422 validation_failed` like the other
location faults of `requireWritableLocation` (DC5). It restores ADR-0081's and ADR-0038's own guarantee, so it is
Charter's correction under them, not a new rule. Unit tests cover the domain-link case on the create, the replace,
the removal and the granular writes, at the built-in and the org level.

### 3.4 The two checks are distinct, and only the level one goes

- The level guard reads `pack_level` from the pack's `pack.yaml`; the storage checks read the filesystem (links, real
  paths, the writable root). Neither reads the other's input.
- On the removal they share one code, `registration_conflict`, and differ in detail. Today the level guard runs first
  (`PackUninstallService.java:138`, then `:139`), so a built-in pack in a read-only location answers the level's
  detail. After S1 it answers the location's. The scenario `pack-uninstall.feature:301` ("A pack in a fixed, read-only
  location is not removed") pins the location answer for an org pack; S1 adds the same for a built-in one (WP01).
- On the granular writes the guard ran in the mutability check, before the commit; the storage check runs in the
  commit. A built-in pack linked from outside the root answered `409` and will answer `500 pack_unreadable`.
- **Scenario harness note.** The contract scenarios' fixed packs (`ScenarioLocations`) override no `whyReadOnly`, so a
  granular write into a fixed pack is not refused there. The `500` path and the domain-link fix are pinned by unit
  tests (beside `StorageRootLocationsTest:341` and `LinkedPackCommitTest`), not by scenarios.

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
- **A lock held downstream over a built-in artifact (code review M2; DC12).** A pack may lock the artifacts of the
  packs it builds on, "as an enterprise pack enforces a built-in practice" (`PackMutabilityPolicy.java:54-56`; A15,
  rule C22). That lock judges the packs built on the locking pack. A write **into** the built-in pack is judged only by
  the built-in pack's own closure, without its own policy (`judgingOf`, `:246-258`), so the org lock never judges it.
  Today the level guard keeps the built-in pack unchanged, so the locked copy cannot move. After S1 the built-in
  pack's copy may change under the org lock: the org lock still refuses any override by its dependents, but the
  content it protects can be edited at its source. ADR-0093's notices name the activations affected, and the built-in
  pack reads `modified`. This is what B8 already means for an org or project pack that another pack locks; S1 makes it
  hold for built-in packs too. WP02 pins the behaviour with a test, and §11 DC12 puts it to the Architect, since it is
  Q3's concern.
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
| New `registration/built-in-pack-registration.feature` | — | The #773 journey: the example `built-in` pack (standing in for Open Packs' `foundation`) from an archive into an empty root, then `org-base`; a granular write makes it `modified`; the restore; its own lock does not bind it, `org-base` still cannot override it; removal refused while `org-base` depends on it, then done. The placed-pack journey: a built-in pack placed as files reads `unrecorded`; a granular write makes it `modified` (the heal, `PackCommitStore.java:366`, `:383`, `:770-774`); uploading the same files restores it, `registered` | 02 |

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
  detail (§3.2); and, after the fix, a pack in a linked-out domain on the create, the replace, the removal and the
  granular writes (§3.3).
- New: a write into the built-in pack is not judged by an org pack's lock over a built-in artifact, while the org
  pack's dependents still cannot override it (§4, DC12).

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

**ADR-0094**, "A built-in pack is registered, written and read like any pack". S1 lands before S2, so S1 takes
ADR-0094 and S2's ADR moves to ADR-0095 (the dispatcher notes it in S2's design). The number is confirmed against
`main` and the open PRs when the ADR is written. Contents:

- **Status: Accepted**, with the ruled points quoted, R2 and R3 labelled as Charter's readings (§0), and DC1 to DC12
  listed as open review items with the answers of §11.
- **Decision:** the level decides no write and no read; ADR-0065 D3's read-only rule is superseded and its identity
  clauses kept (DC4); the storage check stays and now also holds for a linked-out pack domain (§3.3); integrity
  unchanged, with the downstream-lock consequence stated (§4, DC12).
- **Open:** a Charter-mediated read-only offering (an authorised install, replacement and retirement distinct from
  ordinary editing, handover D3) does not exist; today only ADR-0093's `modified` distinguishes a hotfix. It stays
  open (DC7 (d)).
- **Supersedes:** ADR-0065 D3 (in part), the operator decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1, with the
  Operator's acknowledgement (DC11), as ADR-0093 recorded for `DM-01M6TQ62HXYF362GAFS2BZ3PGF`.
- **Amends:** ADR-0081 D8 (drops "a built-in pack" from its `409` list).
- **Relates:** ADR-0093 (why it is now safe: the modification shows on read, the restore is allowed and the result
  reports `previousRegistrationState` and `previousRevision`), ADR-0012, ADR-0063, #773, #818.

### 8.2 Notes on other records

- **ADR-0065:** `decision_status` and a dated note under Status: D3's first sentence is superseded by ADR-0094; the
  clarification of 2026-12-20 and the note of 2026-12-21 stay as written. D3 gets an inline note.
- **ADR-0081:** `decision_status` and a note on D8.
- **ADR-0093:** a note on decision 7 ("Out of scope: retiring #818's level guard"): done by ADR-0094. Decision 1's
  "Proving that is #773" is re-pointed to Wayfinder's open-decisions entry (proving the upstream release, which waits)
  when #773 closes (DC9).
- **#818:** it has no ADR of its own. Its records are ADR-0065's clarification of 2026-12-20, the changelog entry
  `docs/changelog/2026-12-20-a-built-in-pack-is-read-only-on-every-write.md` and rc.7's `### Breaking` item
  (`contracts/charter/CHANGELOG.md:52-64`, and the migration note at `:38`). They are history and are not edited; the
  new fragment and changelog entry say the rule no longer holds.
- **The rules page:** G1 (`composition-and-activation-rules.md:567-571`) is marked superseded, and its row at `:1622`.
- **The Keystone plan §15:** a dated line under "Sequence" that S1 is done, pointing to ADR-0094. Under "Still
  waiting": "#773" becomes a pointer to Wayfinder's open-decisions entry for the proof of the upstream release; and
  two entries are added: the Charter-mediated read-only offering lifecycle (DC7 (d)), and #773's questions 4
  (first-start provisioning) and 5 (whether a replacement that adds must-haves or locks needs confirmation, B6).
- **Wayfinder:** Charter writes nothing there. A draft note for the dispatcher, under this Mission's `research/`: the
  reconciliation of ADR-0065 D3, #773 and #818 is done, and the read-only offering lifecycle stays open.

### 8.3 Docs

- `docs/guides/run-the-service.md:182-189` ("A built-in pack is placed, not registered") and `:470-472` (the
  troubleshooting entry): rewritten per DC8.
- `docs/guides/compose-packs.md:253-262`, `:376`, `:435`, `:449`: the level rule goes; the location rule stays.
- `docs/development/http-status-codes.md:79`: the built-in clauses of `registration_conflict` go.
- `docs/adr/0038-one-configuration-root-a-directory-per-domain.md:73` ("every registered pack: built-in, org and
  project"): checked, no change needed; it now reads true.

### 8.4 Issues

- **#773:** its acceptance criteria are a recorded ruling, a scenario that registers `foundation` into an empty root
  and then an org pack, and guides that say how a foundational offering is provisioned. S1 delivers all three (DC9).
  The scenario uses charter's example `built-in` pack, which stands in for Open Packs' `foundation` (ADR-0070: charter
  tests its own example packs). Its questions 4 and 5 go to Keystone §15 "Still waiting" and to the PR's "Not done".
- **#818:** closed; referred to.
- Nothing is filed.

## 9. Consequences for Open Packs, Core and the release

- **Open Packs.** Nothing to do. Its seven built-in packs (`foundation`, `writing`, `testing`, `refactoring`,
  `architecture`, `planning-analysis`, `built-in`) can now be registered, in dependency order.
- **Core.** Nothing until it reads the service. A client generated from this contract reads `built-in` in
  `PackRegistration.level`.
- **Release.** After rc.7, in the same candidate as ADR-0093. The Operator cuts it.
- **Not addressed here** (#773's comment of 2026-12-19, questions 4 and 5): first-start provisioning, and whether a
  replacement release that adds must-have items or locks to a stored activation's closure needs confirmation (B6,
  "never impose"). The notices of ADR-0093 report such a change; neither question is ruled, and neither is S1's. Both
  are listed in Keystone §15 "Still waiting" and under the PR's "Not done".
- **Unserved, stated plainly:** no Charter-mediated read-only offering exists. A released built-in pack in the default
  deployment can be edited through the service; only ADR-0093's `modified` tells a hotfix from the release (DC7).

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

**For the Architect** (readings of the rulings, Q3's concerns):

- **DC7. What "Retain genuine read-only guarantees" keeps, and the read-only offering.** The handover's D3 also says:
  "An authorised install, replacement or retirement of a read-only offering is distinct from ordinary consumer
  editing. Register conforming published offerings through normal supported Charter capabilities; do not require
  reclassification or direct storage manipulation." Charter has no such offering today: the only read-only mechanism
  is a link out of the configuration root, which is direct storage manipulation, and which S1's fix (§3.3) now also
  enforces on the create.
  - (a) The guarantee kept is the storage check of §3, a location the service does not own. Nothing new is added.
  - (b) Add a non-level marker on a registered offering now (a flag recorded with the registration, or a separate
    scope) that refuses granular writes while whole replacement and removal stay allowed. A new guard and a contract
    shape; Q2 keeps granular writes; D3 adds "No general permissions framework, provisioning service or extra
    storage-guard layer is implied".
  - (c) Keep refusing granular writes into a registered built-in pack only. Rejected: the level guard again (R1, R4).
  - (d) (a) for S1, and record the Charter-mediated read-only offering lifecycle as **open**: in ADR-0094, in Keystone
    §15 "Still waiting" and in the Wayfinder note. State plainly what is unserved: no Charter-mediated read-only
    offering exists, and only ADR-0093's `modified` distinguishes a hotfix. *(Recommended.)* It retires the level
    guard as ruled, invents no guard, and leaves the lifecycle to a commission.
- **DC12. A lock held downstream over a built-in artifact (§4).** After S1 the built-in pack's copy of an artifact an
  org pack locks may change at its source; the org lock still refuses overrides by the org pack's dependents.
  - (a) Accept it as B8's meaning for every pack, with notices and `modified` as the signal, pinned by a WP02 test.
    *(Recommended.)* It is what already holds for an org pack another pack locks; a refusal would be a new rule.
  - (b) Make a downstream lock also judge writes into the packs it locks over. A change to the lock model (ADR-0012,
    ADR-0063, decision A15) outside S1's ruling.
- **DC4. ADR-0065 D3's identity clauses.**
  - (a) Keep them: a replace keeps the level and the `pack_id` (`422`). *(Recommended.)* It refuses a *change* of the
    level at every level, not a class of pack; S2 keeps it (§10).
  - (b) Retire the level clause now: a replace may change `pack_level`.

**For the Operator** (contract, records, release and issues):

- **DC11. The superseded operator decision.** ADR-0094 supersedes the Operator's Decision Moment
  `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` (2026-11-06, "org and project only; built-in is read-only") and rule G1, on R1 and R4.
  - (a) The Operator acknowledges the supersession, recorded in ADR-0094 and a Decision Moment, as for
    `DM-01M6TQ62HXYF362GAFS2BZ3PGF` in ADR-0093. *(Recommended; required by that precedent.)*
- **DC5. The three storage codes (§3.2).** One storage fact answers `422`, `500` or `409` by path.
  - (a) Keep them in S1, including for the domain-link fix, and record the inconsistency under "Not done".
    *(Recommended.)* Changing codes is a Breaking change outside the retirement.
  - (b) Unify them in S1 on one code: Breaking on two paths.
  - (c) Unify in a later contract minor.
- **DC8. The guides and qualification.** The answers of 2026-12-21 (answer 2) read ADR-0007 condition 4 with D9:
  "ordinary registration, once qualified, meets it in direction"; the handover's D9: "qualify within the existing
  governed journey where practicable".
  - (a) `run-the-service.md` documents registering the built-in packs, in dependency order; placing files stays
    supported (ADR-0086); and the next candidate's qualification covers the registration path. *(Recommended.)*
  - (b) Make registration the only documented path now, and requalify in this Mission.
- **DC9. #773.**
  - (a) Close #773 at landing, with this Mission's evidence. Re-point ADR-0093 decision 1 and Keystone §15 from #773 to
    Wayfinder's open-decisions entry for the proof; list #773's questions 4 and 5 in §15 "Still waiting" and under
    "Not done". *(Recommended.)*
  - (b) Keep #773 open, narrowed to the proof.

**For the dispatcher** (Charter's calls, for approval):

- **DC1. The reads (§2.2).** (a) `getPack` and `getPackDocument` serve a built-in pack. *(Recommended;* D3 lists
  "access" among what a designation must not determine.) (b) Keep the `404`: rejected, it keeps the level deciding
  access.
- **DC2. `PackRegistration.level`.** It follows from R4 and DC1: once a built-in pack is read and registered, the
  answer must name its level. (a) `$ref: PackLevel.yaml`, a `### Breaking` fragment. *(Recommended; the only option
  consistent with the rulings.)* Keeping the `404` instead would leave the level deciding access; dropping `level`
  contradicts S2 §10, which keeps it as a placement label.
- **DC3. Fragments (§6.2).** (a) One `### Breaking` (the enum value and the rc.7 sentence) and one `### Changed` (the
  lifted refusals and the reads), plus one release changelog entry. *(Recommended.)* (b) One `### Breaking` fragment
  for everything.
- **DC6. The record (§8.1).** (a) ADR-0094, with notes on ADR-0065, ADR-0081 and ADR-0093, and the Operator's
  acknowledgement of DC11. *(Recommended.)* (b) Notes only.
- **DC10. Scenarios and tests (§6.3).** (a) Rewrite the #818 scenarios as positive controls; add
  `built-in-pack-registration.feature` (the #773 journey, the placed-pack journey, the integrity pair); unit-test the
  storage checks, including the domain link. *(Recommended.)* (b) Delete the #818 scenarios and add only the journey.

| Call | Decides | Recommended |
|---|---|---|
| DC1 | Dispatcher | (a) |
| DC2 | Dispatcher | (a) |
| DC3 | Dispatcher | (a) |
| DC4 | Architect | (a) |
| DC5 | Operator | (a) |
| DC6 | Dispatcher | (a), with DC11 |
| DC7 | Architect | (d) |
| DC8 | Operator | (a) |
| DC9 | Operator | (a), with the re-pointing |
| DC10 | Dispatcher | (a) |
| DC11 | Operator | (a) |
| DC12 | Architect | (a) |

## 12. Risks

- **A consumer relied on the `409` to keep a built-in pack unchanged.** It now changes. Mitigation: the Breaking text
  says so; `registrationState` shows it; Core does not call the service yet.
- **A built-in pack's own locks can be edited in place** (§4). It is the same for every pack (B8); the read shows
  `modified`. If the Architect answers DC7 (b), this changes.
- **The removal of a built-in pack in a read-only location changes its detail** from the level's to the location's
  (same code). A client that parsed the detail is outside the contract.
- **Scenario fixed packs are writable by granular writes** (`ScenarioLocations`), so no scenario can pin the `500`
  storage refusal. Unit tests pin it (§3).
- **The ADR number.** S1 takes ADR-0094; S2's ADR moves to ADR-0095 (§8.1).
- **The domain-link fix** (§3.3) refuses a create or removal that succeeds today for an org pack in a linked-out
  domain. That setup contradicts ADR-0081 D8 and ADR-0038 already; the fix restores them, and the new tests name it.
- **The qualified deployment.** Built-in packs sit in the writable domain by default (§3.1), so every lifted refusal is
  visible there.

## 13. Work-package outline (no tasks.md yet)

| WP | Scope | Requirements | Depends on |
|---|---|---|---|
| WP01 | The writes: delete `ReadOnlyLevel` and its three calls and javadoc; **the domain-link fix (§3.3) on the create and the removal, with unit tests on the create, the replace, the removal and the granular writes**; `PackRegistration.level` → `PackLevel`; the write paths' prose; `PackRegistration.built-in.yaml`; the `### Breaking` fragment; the unit tests of §6.3 for the writes; the storage-check tests at the built-in level; the rewritten `pack-write-refusals.feature`, `pack-uninstall.feature` and `whole-pack-registration.feature`; the switch-gate report | FR-001, FR-002, FR-003, FR-005, FR-006, FR-007, FR-008, FR-009 | none |
| WP02 | The reads and the journeys: `PackSummaryQuery.stored`, the read javadocs and prose; the `### Changed` fragment; `pack-document.feature`, `registration-state.feature`; the new `built-in-pack-registration.feature` (the #773 journey, `modified`, the restore, the integrity pair, the removal, and the placed-pack journey: placed, `unrecorded`, a write, `modified`, the same files uploaded, `registered`); a test of the downstream lock over a built-in artifact (DC12) | FR-004, FR-007, FR-009 | WP01 (the enum) |
| WP03 | Records and docs: ADR-0094 (with the open read-only offering); the notes on ADR-0065, ADR-0081 and ADR-0093 (with the #773 re-pointing); G1; the guides; the status-code reference; the release changelog entry; the Keystone §15 lines; the draft Wayfinder note | FR-010, FR-011 | WP01, WP02 (wording) |

They land as one PR into `feat/keystone-s1-retire-level-guard`, which the Operator merges to `main`.

## 14. Adversarial review at the plan point

### How it was arranged

Three reviews, in this order:

1. **The author's self-review** (planning agent, architect-alphonso). The agent had no tool to start subagents. After
   drafting it re-read the evidence twice, one pass per lens (code; dispositions), and folded findings K1 to K5 and
   D1 to D7. It is not independent: the same agent produced and assessed the design in one session, anchored on its
   draft.
2. **An independent code-lens review**, arranged by the coordinating session. It checked the design's claims against
   the code at `9fbba9043`, citing file and line: the storage checks on every path, the pack domain's write root, the
   lock scope of the mutability check, the heal and the mapper. Verdict: proceed once H1 is resolved.
3. **An independent dispositions-lens review**, arranged by the coordinating session. It checked the design against
   ruling C and Wayfinder's record of it, the consolidated handover's D3 and D9, Q2 to Q4, the answers of 2026-12-21,
   ADR-0093's precedent, #773 and Keystone §15. Verdict: faithful and well scoped; fold H1 and M1 to M3.

**Limitations.**

- This agent saw the two independent reviews' findings as the coordinator relayed them, not their transcripts. How
  each was run, and whether either ran code, is not known here; their findings cite file and line, not executions.
- All three reviews are the same model family.
- Nothing has been run: no build, unit test, scenario or switch-gate report. The code review's H1 was re-read in the
  code by this agent (`StorageRootLocations.java:125-127`; `writableRealDirectory`'s only callers are
  `PackCommitStore.java:366` and `:680`, besides `DomainRepositoryService`), not reproduced. The fix and the switch
  gate's coverage are to be proven by WP01's tests and report.
- The REST API listed no open pull request; the ADR number is confirmed when written.

### Findings and how each was handled

**Independent code lens.**

| # | Sev. | Finding | Handling |
|---|---|---|---|
| CH1 | HIGH | A pack domain linked out of the configuration root (#285): the removal and the create never consult `whyReadOnly`, so after S1 the service would delete a built-in pack outside its writable root; today only the level guard stops it | Fixed in S1: §3.3 designs the fix (the create and the removal consult `whyReadOnly`), WP01 carries it with unit tests on the create, the replace, the removal and the granular writes; FR-006 and SC-003 now cover it; §1, §8.1, §12 and the Changed fragment corrected |
| CM1 | MEDIUM | Built-in packs sit in the writable domain by default, so no storage check applies and every lifted refusal is visible; linking out is undocumented | Fixed: §3.1; §12; spec edge case |
| CM2 | MEDIUM | §4 missed a downstream lock over a built-in artifact: a write into the built-in pack is not judged by it, so its content can change under the org lock | Fixed: §4 states it; WP02 pins it with a test; DC12 for the Architect |
| CL1 | LOW | The placed-pack journey was not in WP02 | Fixed: §6.3, §13, spec US2 scenario 5 |
| CL2 | LOW | Without DC2 the `500` also shows on the registration job's read after the commit | Fixed: §1 |
| CL3 | LOW | ADR-0038:73 needs no change and should be listed | Fixed: §8.3 |
| CN1 | NIT | The upload and the storage default a missing level to org | Fixed: §2.2 |

**Independent dispositions lens.**

| # | Sev. | Finding | Handling |
|---|---|---|---|
| DH1 | HIGH | DC7 (a) advised deploying a read-only offering by linking it out, which is direct storage manipulation that D3 rules out, and which the CH1 fix now refuses on the create | Fixed: the advice is removed (§3.1, §11 DC7); option (d) added and recommended: (a) for S1, and the Charter-mediated read-only offering lifecycle recorded as open in ADR-0094, Keystone §15 and the Wayfinder note; what is unserved is stated (§9, spec Assumptions) |
| DM1 | MEDIUM | The R/DC split: the order and the evaluation's sentence are Charter's, not ruled | Fixed: §0 relabels R2 and R3 as Charter's readings; R2 anchored on D3's "Retain genuine read-only guarantees"; spec and plan follow |
| DM2 | MEDIUM | Superseding the operator decision `DM-01M6R1GQ…` and G1 needs the Operator's acknowledgement, as for `DM-01M6TQ62…` in ADR-0093 | Fixed: DC11 for the Operator; §8.1 |
| DM3 | MEDIUM | Closing #773 leaves ADR-0093 decision 1 and Keystone §15 pointing at it, and its questions 4 and 5 untracked | Fixed: DC9 (a) re-points both to Wayfinder's open-decisions entry; questions 4 and 5 go to §15 "Still waiting" and "Not done" (§8.2, §8.4, §9) |
| DM4 | MEDIUM | DC2 has only one consistent option | Fixed: DC2 is a consequence of R4 and DC1, for the dispatcher |
| DL1 | LOW | DC8 should cite answer 2 and the handover's D9, and commit the next qualification to the registration path | Fixed: DC8 (a) |
| DL2 | LOW | The journey uses the example `built-in` pack in place of `foundation` | Fixed: §6.3, §8.4 |
| DL3 | LOW | S1 lands first, so it takes ADR-0094 and S2 moves to 0095 | Fixed: §8.1, §12, plan; the note in S2's design is the coordinator's |
| DN1 | NIT | The commission's records reference is §8, not §9 | Noted: this design's records are §8 |
| DN2 | NIT | The Breaking fragment repeated the lifted refusals of the Changed fragment | Fixed: `contracts/`, the Breaking fragment now carries only the enum value and the rc.7 note |

**The author's self-review** (kept as folded before the independent reviews).

| # | Sev. | Finding | Handling |
|---|---|---|---|
| K1 | MEDIUM | Rewriting the #818 scenarios removes `409` assertions the switch gate counts | Checked by a textual scan (§6.3); WP01 confirms with the gate's report |
| K2 | LOW | The placement diagnostics read the level and were not listed | Fixed: §2.2 |
| K3 | LOW | Counts and lines (14 writes; `judgingOf` `:246-258`; the case twin `:484-492`) | Fixed |
| K4 | LOW | The activation checks were missing from the "reads no `PackLevel`" list | Fixed: §4, NFR-002 |
| K5 | NIT | S2's line numbers have moved | Noted: §10 |
| D1 | MEDIUM | DC7 understated the handover's "read-only offering" sentence | Fixed, and superseded by DH1 |
| D2 | MEDIUM | The commission's "non-breaking" against the enum rule | Resolved: `### Changed` and `### Breaking` (§6.1) |
| D3 | LOW | R2's basis | Superseded by DM1 |
| D4 | LOW | Registration is not adoption | Fixed: §2.3 |
| D5 | LOW | #773's open questions | Fixed, and extended by DM3 |
| D6, D7 | NIT | DC1 cites "access"; R3's provenance | Fixed |

No HIGH remains open: CH1 is designed into WP01, and DH1 is removed from the design. Nothing is deferred. Every open
choice is in §11.
