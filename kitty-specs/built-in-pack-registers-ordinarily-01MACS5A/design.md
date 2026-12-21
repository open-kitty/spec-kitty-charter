# Design: the pack level decides no write, registration or read

Mission `built-in-pack-registers-ordinarily-01MACS5A`. Keystone step S1: retire #818's `ReadOnlyLevel` together with
ADR-0065 D3, and the level of the registration result.

**Status: decided at the plan point.** Two independent reviews were folded in (§14). The Architect and the Operator
answered the design calls on 2026-12-21, and the Operator ruled further in the Forward Bearings charter session (§0,
§11; Decision Moments in `decisions/`). Four of Charter's calls, for the dispatcher, are recorded as recommended and
stay open review items. One question is raised against DC4 (§5.1).

**Wording.** Following the Operator's ruling (R8.3), these records say "the foundation packs" for the ordinary packs
that are published and recommended for initial provisioning, or "a pack". They say "a pack that declares
`pack_level: built-in`" only where they describe the code being removed. The Mission's slug and friendly name were
fixed at creation and predate the ruling.

**Grounded in:**

- Charter `origin/main` at `9fbba9043`, which includes Keystone C (#835, ADR-0093) and the sync retirement (#840).
  Line numbers are at that commit.
- Wayfinder `origin/main` at `22d0b7f`: `docs/context/architect-rulings-2026-12-21-keystone-gaps.md`,
  `docs/context/architect-handover-2026-12-21-keystone-consolidated.md` (D3, "A pack is a pack"; D9),
  `docs/context/architect-disposition-2026-12-20-keystone-q1-q4.md`,
  `docs/context/architect-answers-2026-12-21-keystone-reconciliation.md`,
  `docs/architecture/domain/knowledge-establishment-and-guidance.md` ("Composing packs") and
  `docs/plans/open-decisions.md`.
- Charter's evaluation, Op `01MABHPG6NFSV28P73QN89GMMH`, `synthesis.md` (gap 3, §C, Sequencing).
- The Keystone plan, `docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md` §15 (#834).
- The S2 design, branch `kitty/mission-composition-without-levels-01MACFJ0`, `design.md` §7 and §10, read only.
- Issue #773 and its comment of 2026-12-19 (Op `01MA89ESXGH5H07ZSPCVXYYF3A`); #818 (closed).

## 0. What is ruled, and what is Charter's

**Ruled (R1, R4 to R8), and Charter's readings (R2, R3).** Each is quoted as recorded. "Relayed" means given in
question dialogs in the Custodian Lab dispatcher session and relayed by the dispatcher. Wayfinder's record of ruling C
says "The implementation order the message gives is Charter's, and is not Wayfinder's to decide", and treats Charter's
evaluation as evidence. So only the rulings' own words are ruled.

- **R1. Retire the level guard.** The Architect's ruling C, 21 December: "C, accepted, implement now. 'Modified since
  registered' is derived on read; restoring the release is allowed; granular writes return activationsAffected; then
  #818's level guard is retired." (Wayfinder `architect-rulings-2026-12-21-keystone-gaps.md`; relayed, pasted by the
  Operator and confirmed first-hand, "Yes, all three".)
- **R2. The read-only-location check stays (Charter's reading, anchored on R4).** Charter's evaluation §C says:
  "ADR-0081's read-only-location check is a storage concern and stays." The evaluation is evidence; the ruled anchor
  is the handover's D3: "Retain genuine read-only guarantees, not historical classification-dependent machinery".
- **R3. The sequence (Charter's order, relayed).** Ruling C says "then #818's level guard is retired". The order in
  which Charter carries it out is Charter's. The commission relays "Then retire #818's ReadOnlyLevel" from the question
  dialogs, and the dispatcher's confirmation "start S1 as a Mission once #835 lands". #835 has landed.
- **R4. A pack is a pack (Keystone D3, Decided).** The consolidated handover of 21 December: the designations "may be
  descriptive labels, but must not intrinsically determine authority, ownership, access, registration, mutability,
  precedence or governance resolution." "An authorised install, replacement or retirement of a read-only offering is
  distinct from ordinary consumer editing. Register conforming published offerings through normal supported Charter
  capabilities; do not require reclassification or direct storage manipulation." "Retain genuine read-only guarantees,
  not historical classification-dependent machinery. Reconcile Charter ADR-0065 D3, #773 and #818. No general
  permissions framework, provisioning service or extra storage-guard layer is implied."
- **R5. Granular writes stay; a modification must not pass as the release (Q2, agreed 20 December).** "Whole-pack
  registration is the default means of registering, installing and distributing packs." "Granular modification ...
  must remain possible." "A locally modified pack should not misrepresent itself as an unchanged upstream release."
  The handover adds, of #818: "the latter's level-based mutability guard was an incumbent fix; do not extend it simply
  because it landed."
- **R6. Preserve the integrity model (Q3, agreed).** "Recover and preserve the established integrity levels."
  "Distinguish downstream composition integrity from storage writability and authorisation" (§8 item 4). "Treat
  incumbent level-based guards, including those introduced or retained through Charter #818, as transitional
  implementation rather than enduring domain requirements" (§8 item 6).
- **R7. What waits, and what registration is not.** Ruling C: "Proving the upstream release (#773 digest) waits"
  (dialog Q7, relayed). Q4: "Availability does not imply adoption." Wayfinder's closeout of 14 December, Q8:
  "Registering the foundational pack establishes nothing."
- **R8. The Operator's direction and rulings, 21 December, in the Forward Bearings charter session.** Direction: "A
  pack is a pack. We are retiring the semantic distinctions between built-in, organisational, project and personal
  packs. These are historical artefacts of CLI-bundled distribution, not meaningful domain classifications. This is not
  merely the deprecation of the 'built-in' enum value. The entire pack-level concept is being retired as a driver of
  domain behaviour. Provenance, ownership, access, authored integrity, mutability, registration and adoption are
  separate concerns. Precedence follows dependency relationships, subject to authored integrity restrictions."
  (Wayfinder sources: `docs/architecture/domain/knowledge-establishment-and-guidance.md#composing-packs` and
  `docs/context/architect-handover-2026-12-21-keystone-consolidated.md#d3--a-pack-is-a-pack`.) Rulings:
  1. "Proceed with retiring the obsolete registration restriction. Do not perpetuate or extend special registration
     semantics for foundation packs."
  2. DC2: "Approve removing 'level' from the registration result rather than widening its accepted vocabulary. Record
     the contract change appropriately."
  3. Documentation: "Refer to registering the foundation packs. They are ordinary packs that we happen to publish and
     recommend for initial provisioning."
  4. "Retain legitimate guarantees through the already established integrity, dependency, activation and
     authorisation mechanisms. Do not replace the historical classification with another tier system."

**Charter's design calls (DC1 to DC12)** and their answers (§11). Decided calls stay open review items for the
pre-merge review, as ADR-0093's were.

| # | Call | Decides | Answer |
|---|---|---|---|
| DC1 | `getPack` and `getPackDocument` serve every configured pack | Operator | **Decided:** accepted ("Proceed with S1") |
| DC2 | The registration result loses `level` | Operator | **Decided:** removed (R8.2) |
| DC3 | One `### Breaking` and one `### Changed` fragment, one release changelog entry | Operator | **Decided:** accepted ("Proceed with S1") |
| DC4 | Keep ADR-0065 D3's identity clauses: a replace keeps the level and the `pack_id`; one writable root | Architect | **Decided:** accepted; a question raised (§5.1) |
| DC5 | Keep the three storage refusal codes | Operator | **Decided:** accepted |
| DC6 | ADR-0094 records the retirement; notes on ADR-0065, ADR-0081, ADR-0093 | Operator | **Decided:** accepted ("Proceed with S1") |
| DC7 | The read-only guarantee kept is the storage check only; the Charter-mediated read-only offering stays open | Architect | **Decided:** accepted, option (d) |
| DC8 | The guides describe registering the foundation packs; the next candidate's qualification covers it | Operator | **Decided:** accepted, worded per R8.3 |
| DC9 | Close #773, re-pointing its references to Wayfinder's open decisions | Operator | **Decided:** accepted |
| DC10 | Rewrite the #818 scenarios as positive controls; add the journeys and the storage-check tests | Operator | **Decided:** accepted ("Proceed with S1") |
| DC11 | The Operator acknowledges superseding `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1 | Operator | **Decided:** accepted |
| DC12 | A downstream lock over another pack's artifact does not freeze the source pack's copy (§4) | Architect | **Decided:** accepted |

## 1. Decision summary

- **The guard goes, whole.** `ReadOnlyLevel` (`domain/ReadOnlyLevel.java:15-51`) and its three calls are deleted:
  the registration's identity step (`PackRegistrationService.java:458-459`), the uninstall
  (`PackUninstallService.java:137-138`) and the mutability check's `writableRootOf` (`PackMutabilityPolicy.java:341`).
  `MutabilityCheck` loses its level case (javadoc `:8-17`, `:130`). Nothing keyed on the level or on another tier
  takes its place (R1, R4, R8.4; FR-008).
- **The reads go with it (DC1).** `PackSummaryQuery.stored` refuses a pack that declares `pack_level: built-in` with
  `404 pack_not_found` (`PackSummaryQuery.java:157-165`); `getPack` and `getPackDocument` judge through it. The
  refusal is deleted.
- **The registration result answers no level (DC2, R8.2).** `PackRegistration.level`, a required inline
  `[org, project]` enum (`contracts/charter/schemas/PackRegistration.yaml:11-19`, `:100-110`), is removed from the
  schema, the mapper (`PackRegistrationMapper.java:113`, `:179`, `:217`) and the records that carried it only for it
  (`PackSummaryQuery.Summary.level`, `RegistrationOutcome.level`). Without the removal, the mapper's
  `LevelEnum.fromValue` would throw on such a pack: a `500` on `getPack`, and on the registration job's read after
  the commit (`PackRegistrationMapper.java:96-113`).
- **The storage check stays, and S1 closes its gap (R2, §3).** Three storage checks refuse a pack in a location the
  service does not own; none reads the level, and they keep their codes (DC5). The create and the removal do not honour
  the read-only rule of a pack domain linked out of the configuration root (#285); today only the level guard stops
  `deletePack` of a pack that declares `pack_level: built-in` there. S1 makes both honour it.
- **Integrity is untouched (R6, R8.4).** No integrity class reads `PackLevel`. Locks bind the packs built on a pack,
  never the pack itself (B8). A downstream lock does not freeze its source (DC12, §4).
- **After S1, every pack is registered, replaced, written per artifact, removed and read by the same rules** (§2), the
  foundation packs included. A local modification shows as `modified` (ADR-0093).
- **Contract (§6).** No refusal code is added or removed. Lifting the refusals is `### Changed`; removing
  `PackRegistration.level` is `### Breaking`, whose text also says that rc.7's "a built-in pack changes only by
  replacing its files" no longer holds.
- **Records (§8).** ADR-0094 supersedes ADR-0065 D3's read-only rule, the operator decision
  `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1 (with the Operator's acknowledgement, DC11), and amends ADR-0081 D8.
- **S2 (§10).** S1 delivers what S2's design §10 asks of it; the Operator's direction widens S2's scope.

## 2. Every place the level guard acts, and what happens without it

### 2.1 The rule and its wiring

| Site | Today | After S1 |
|---|---|---|
| `domain/ReadOnlyLevel.java:15-51` | `require(level, write)` throws `409 registration_conflict`, "A built-in pack is read-only; only org and project packs are {registered, removed, changed}." for a pack that declares `pack_level: built-in` | Deleted |
| `domain/MutabilityCheck.java:8-17`, `:130` | Javadoc: `Live` writes into such a pack are refused whole | Javadoc without the level case |
| `application/PackMutabilityPolicy.java:48-52`, `:212`, `:329-343` | Class javadoc; the empty-writes comment; `writableRootOf` calls `ReadOnlyLevel.require(configured.level(), CHANGED)` | The call and its javadoc go; `writableRootOf` keeps `404 pack_not_found` |

### 2.2 Each path

| Path (operations) | Where the guard acts | Without it | Other checks that still run |
|---|---|---|---|
| **Whole-pack registration** (`registerPackFromArchive`, `registerPackFromSource`) | `PackRegistrationService.checkIdentity`, `:457-459`, on the staged pack's declared level | The pack is created or replaced by the same checks as any pack | `requireWritableLocation` (`:408`), the case twin, `pack_id` and name uniqueness, `requireSameIdentity` (`:493-`; DC4), the version order and restore, the preconditions, the mutability gate over the packs it builds on, inbound references, the impact check |
| **Granular writes** (`registerPack{Directive,Paradigm,Styleguide,Toolguide}`, `putPack{...}`, `putPackRelationship`, `deletePackRelationship`, `deletePackArtifact`: 11 operations) | `PackMutabilityPolicy.liveJudging` → `writableRootOf`, `:263`, `:341` | Written as any pack; ADR-0093's heal records the baseline, then it reads `modified` | The levels of the packs it builds on (its own policy never binds it, B8), the impact check and its notices, the commit's read-only gate (§3), `If-Match` |
| **Pack removal** (`deletePack`) | `PackUninstallService.judgeAndRemove`, `:137-138`, before the location check | Removed as any pack | `requireRemovable` (`:139`; §3, with the fix of §3.3), `If-Match`, dependents, the strict compose |
| **Pack read** (`getPack`) | `PackSummaryQuery.stored`, `:157-165` | `200 PackRegistration` with `registrationState`, without `level` | `404` for an unknown identifier; `500 pack_unreadable`; the verified read |
| **Pack document read** (`getPackDocument`) | Through `PackSummaryQuery.described` → `stored` (`PackDocumentQuery.java:93`) | `200`, or `404 pack_document_not_found` | As today |

**Reads that never refused such a pack:** the offering, the activation's packs read, the artifact and preset reads of a
pack and the effective reads. `grep BUILT_IN` over `service/*/src/main` finds only the guard, `PackSummaryQuery:159`,
storage ordering (`StorageRootLocations.java:168`), a round-trip seam (`DomainRoundTrip.java:539`) and composition
(`PackCompositionResolver.java:1278`).

**A dangling link is fixed on the way.** The preset reads link `pack` to `/packs/{packId}` for every pack
(`PresetMapper.java:55`, `:70`), so such a pack's presets linked to a `404`. After DC1 the link resolves.

**The level's other uses, which S1 leaves to S2** (none refuses a write, registration or read by class, except the
one in §5.1):

- The default: a pack whose `pack.yaml` declares no level is an org pack, on upload
  (`PackRegistrationService.java:274-276`) and in storage (`StorageRootLocations.java:512-523`).
- `requireSameIdentity` (`PackRegistrationService.java:493-`): a replace that changes `pack_level` is refused `422`
  (DC4; §5.1).
- Storage placement and listing order (`StorageRootLocations.java:509-523`, `:168`).
- Composition: the layer merge, `pack_level_violation` and the orders of S2's design §7.
- `OfferingPack.level` and the effective reads' `level` members (`PackLevel.yaml`).
- Placement diagnostics of `pack-doctor` and `PackCheck` (`LevelRules`, `OrgFragmentRules`).
- The descriptor's `pack_level` (`pack-descriptor.schema.json`).

### 2.3 Every pack after S1

| Act | Rules |
|---|---|
| Registered (create) | `offering:publish`; the dependencies it names must be held (`pack_dependency_unknown`), so the registering party orders registrations (#773, unchanged) |
| Replaced | The version order and the restore; the `pack_id` kept; the declared level kept (DC4, §5.1) |
| Written per artifact or relationship | Locks of the packs it builds on; its own policy does not bind it (B8); the notices; then `modified` |
| Removed | Dependents, compose, location |
| Read through `getPack` and its document | `registrationState`: `unrecorded` until registered or first written, then `registered` or `modified` |

**Registration is not adoption (R7).** Registering a pack adds it to no activation: an activation names its root packs
(ruling B3-4, #704; `ActivationConfig.packs`, `minItems: 1`). An activation that already names the pack's id starts
resolving it once it is registered, by its own choice, as for any pack.

## 3. What stays: the read-only location (R2), and the gap S1 closes

### 3.1 Where the foundation packs sit

- **By default they sit in the writable pack domain**, `<config-root>/packs` (`ConfigRoot.java:12`, `:18`;
  `run-the-service.md:182-189`). No storage check applies there. So in the qualified deployment every refusal S1
  lifts is visible to a user: the foundation packs become writable and removable through the service.
- **The only read-only mechanism is a link** out of the configuration root: a pack entry linked to a directory outside
  it, or the whole pack domain linked out (#285; ADR-0038 as amended 2026-10-31). No guide documents it as a way to
  deploy a read-only offering, and this design does not recommend it (DC7).

### 3.2 The three storage checks

None reads the level.

| Path | Check | Refuses | Code | Detail |
|---|---|---|---|---|
| Whole-pack registration | `WholePackWriteStore.requireWritableLocation`, `PackCommitStore.java:482-501`, called at `PackRegistrationService.java:408`, before the identity step | The entry `<writable root>/<packId>` is a link, dangling, not a plain directory, or does not resolve to itself | `422 validation_failed` | "The pack directory ... is not a plain directory of the pack domain; ..." (`:523-527`) |
| Granular writes, and the whole-pack replace | `DomainRepositoryService.writableRealDirectory`, `:683-699`, through `Locations.whyReadOnly` (`StorageRootLocations.java:320-335`); called by `commitEdited` (`PackCommitStore.java:366`) and `replaceWhole` (`:680`) | A pack whose real directory is outside the configuration root (ADR-0038 as amended, #287) | `500 pack_unreadable` | "pack ... is linked from outside the configuration root; it is read-only through the service" |
| Pack removal | `PackRemovalStore.requireRemovable` → `CommitStorePackWriteStore.requireRemovableEntry`, `:456-475` (ADR-0081 D8, P9) | A pack not directly under the writable root, or a linked pack | `409 registration_conflict` | "... is in a read-only location; ..." / "... is a link; ..." |

### 3.3 The gap: a pack domain linked out (code review H1)

- `StorageRootLocations.writeRoot()` (`:125-127`) answers the `packs` path as configured. When `packs` is a link to a
  directory outside the configuration root, `whyReadOnly` calls every pack in it read-only, but:
  - `requireRemovableEntry` compares real paths (`sameDirectory`), so a pack in the linked-out domain counts as under
    the root, and it never consults `whyReadOnly`;
  - `requireWritableLocation` passes, and `create` (`PackCommitStore.java:787-`) writes into the outside directory.
- Only `commitEdited` and `replaceWhole` call `writableRealDirectory`, which refuses.
- **Today** only the level guard stops `deletePack` there, and only for a pack that declares `pack_level: built-in`.
  Any other pack there is already removable, and a new pack creatable, against ADR-0081 D8's "the service never
  deletes outside its writable root" (`docs/adr/0081-pack-uninstall-and-the-version-order.md:150-151`) and ADR-0038's
  read-only rule.

**The fix, in S1 (WP01).** The removal (`requireRemovableEntry`, and `removeWhole` before its rename) and the create
(`requireWritableLocation`, or `create` before its move) consult `Locations.whyReadOnly` over the real directory, as
`writableRealDirectory` does for the commit and the replace. Each path keeps its code: the removal
`409 registration_conflict` with a "read-only location" detail, the create `422 validation_failed` (DC5). It restores
ADR-0081's and ADR-0038's own guarantee, so it is Charter's correction under them, not a new rule. Unit tests cover the
domain-link case on the create, the replace, the removal and the granular writes, at every declared level.

### 3.4 The two checks are distinct, and only the level one goes

- The level guard reads `pack_level` from `pack.yaml`; the storage checks read the filesystem. Neither reads the
  other's input.
- On the removal they share `registration_conflict` and differ in detail. Today the level guard runs first
  (`PackUninstallService.java:138`, then `:139`); after S1 such a pack in a read-only location answers the location's
  detail. `pack-uninstall.feature:301` pins the location answer for an org pack; S1 adds the same for a pack that
  declared the other level.
- On the granular writes the guard ran before the commit; the storage check runs in it (`409` becomes
  `500 pack_unreadable` for such a linked pack).
- **Scenario harness note.** The scenarios' fixed packs (`ScenarioLocations`) override no `whyReadOnly`, so a granular
  write into a fixed pack is not refused there. The `500` path and the domain-link fix are pinned by unit tests
  (beside `StorageRootLocationsTest:341` and `LinkedPackCommitTest`).

**The three codes differ for one storage fact.** That predates S1 and stays (DC5, decided); recorded under "Not done".

## 4. Integrity: nothing relied on the level guard (R6, R8.4)

- **The model.** ADR-0012 decisions 2, 3 and 8, ADR-0030, ADR-0063: they protect a pack's artifacts **from the packs
  built on it**.
- **A pack's own policy never binds the pack (B8),** decision `DM-01M6RAA6Y7NVVGKVKQV05GZYES`: "A pack's own policy
  does not bind the pack itself; it protects its artifacts from other packs." `PackMutabilityPolicy.judgingOf` removes
  the written pack's own policy (`:246-258`) at every level. The level guard was a second, level-keyed refusal on top.
- **No integrity class reads the level.** `PackLevel` appears in 0 of `MutabilityPolicySource`, `PerPackPolicy`,
  `ScopedPolicies`, `EdgeIndexRules`, `MutabilityLevel`, `PolicyYaml`, `InForceStates`, `EnhancementCompose`,
  `RelationRules`, `PackRulesets`, `RefusalHandler`, and the activation checks `DocumentRules` and
  `ActivationExclusionService`. Where `LayerMerge`, `ClosureView`, `InForceResolution` and `EffectiveSet` read it,
  they order composition (S2), not locks.
- **The lock refusals never came from the guard.** `governance_policy_violation`, `override_not_permitted`,
  `artifact_locked` and `artifact_required` are raised by policy code; `ReadOnlyLevel` raises only
  `registration_conflict`.
- **A pack's own locks.** Charter's example pack `built-in` locks `DIRECTIVE_001` and the fallback profile
  (`example-packs/built-in/policy.yaml:21-24`). After S1 a granular write into that pack may change them, as for any
  pack. The pack itself changes and reads `modified`; a pack built on it still cannot override the locked artifact.
  WP02 pins both halves.
- **A downstream lock over another pack's artifact (DC12, accepted by the Architect).** A pack may lock the artifacts
  of the packs it builds on, "as an enterprise pack enforces a built-in practice" (`PackMutabilityPolicy.java:54-56`;
  A15, C22). That lock judges the packs built on the locking pack. A write into the source pack is judged only by the
  source pack's own closure, so the lock never judges it. Today the level guard froze a source that declares
  `pack_level: built-in`; after S1 its copy may change under the lock. The lock still refuses overrides by its
  dependents; the notices name the affected activations; the source reads `modified`. WP02 pins it with a test.
- **Authorisation is unchanged.** Every pack write requires `offering:publish` whatever the level.

## 5. ADR-0065 D3, exactly, and what replaces it

**D3 today** (`docs/adr/0065-pack-registration-replaces-the-whole-pack.md:209-222`), "Only org and project packs are
writable":

> The `pack_level` of the staged pack must be `org` or `project`; built-in is read-only (`409 registration_conflict`).
> On a replace the level and the `pack_id` must equal the stored pack's (`422`). For a new pack, no configured pack may
> hold its `pack_id` or its name (`409`). The shared `<config-root>/packs` directory is the one writable root.

It carries a clarification of 2026-12-20 (`:49-69`, #818) and a note of 2026-12-21 (`:214-218`, "retires ... in step
S1"). Its source is the operator decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` of 2026-11-06 ("org and project only;
built-in is read-only"), cited by rule G1 (`docs/architecture/composition-and-activation-rules.md:567-571`, `:1622`).
D3 says nothing about the reads; the `404` of `getPack` and `getPackDocument` follows from its "read-only"
(`PackSummaryQuery.java:162`; `packs_packId.yaml:282-284`).

**What replaces it.**

- **Superseded:** the first sentence and the title's restriction. The level decides no write, registration or read
  (R4, R8). A local modification shows as `modified` (ADR-0093), which meets Q2's "must not misrepresent itself".
- **Kept, restated:** a new pack takes no configured `pack_id` or name (`409`); `<config-root>/packs` is the one
  writable root; a replace keeps the `pack_id` and the declared level (`422`, DC4).
- **Superseded with it:** `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1, on R1, R4 and R8, acknowledged by the Operator
  (DC11).
- **Not changed:** ADR-0081 D8's location and link refusal. D8 loses only "a built-in pack" from its `409` list
  (`:150`).

### 5.1 The question DC4 raises

DC4 keeps the clause "a replace keeps the level", accepted by the Architect. **Keeping it means a pack's declared level
still decides a refusal:** an upload of a stored pack's `pack_id` that declares another `pack_level` is refused
`422 validation_failed` (`requireSameIdentity`, `PackRegistrationService.java:493-498`). It refuses a change of the
label at every level, not a class of pack, and S2's design §7 keeps it (as `PackRegistrationService.java:464-467` at
`827475117`). Under the Operator's direction (R8: "The entire pack-level concept is being retired as a driver of
domain behaviour"), it is a level-keyed refusal that S1 leaves in place. S1 does not change it on its own: it belongs
to S2's level retirement, where the descriptor's `pack_level` and placement are decided together. It is raised to the
coordinator for the S2 reconciliation.

## 6. Contract impact

### 6.1 Classification (ADR-0022, 0.x)

| Change | Class | Why |
|---|---|---|
| 14 writes no longer refuse a pack for its level: the 11 granular writes, `deletePack`, `registerPackFromArchive`, `registerPackFromSource` | Changed | A refusal is lifted with no shape change |
| `getPack`, `getPackDocument` answer every configured pack | Changed | A refusal is lifted |
| `PackRegistration.level` is removed (required member) | **Breaking** | A removed response member. A client that reads it loses it; a client generated from rc.7 with strict required members refuses an answer without it, so regenerate |
| A pack domain linked out of the configuration root is refused on `deletePack` and on a create (§3.3) | Changed | A refusal with existing codes, on a deployment the records already called read-only |
| Refusal codes | None | `registration_conflict` stays raised (duplicates, case twins, author-written graph documents, the uninstall's location and link) |
| Prose: the write paths' `409` descriptions, `packs_packId.yaml:38-41`, `:170`, `:230`, `:282-284`, `packs_packId_doc.yaml:30`, `responses/PackDocumentNotFound.yaml`, `CharterRefusalCode.yaml:41-43`, `OfferingPack.yaml:88` | Changed | Folded into the fragments |

`0.2.0-SNAPSHOT` already holds Breaking fragments (ADR-0093's `DELETE`s), so the next candidate is a breaking minor.

### 6.2 Fragments

- `contracts/charter/changes/<date>-the-registration-result-answers-no-level.md`, `### Breaking` (WP01): the removed
  member, and the sentence that rc.7's "a built-in pack changes only by replacing its files" no longer holds. Text in
  this Mission's `contracts/`.
- `contracts/charter/changes/<date>-the-pack-level-decides-no-write-or-read.md`, `### Changed` (WP02): the lifted
  refusals, the reads and the linked-out domain.
- `docs/changelog/<date>-the-pack-level-decides-no-write-registration-or-read.md` (WP03): the release note, which says
  the 2026-12-20 entry's rule no longer holds.

### 6.3 Scenarios, examples and tests (DC10)

| File | Today | After S1 | WP |
|---|---|---|---|
| `pack-write-refusals.feature:10` (header), `:208-259`, `:260-331`, `:332-366` | Granular writes into `core`, which declares `pack_level: built-in`, are `409 registration_conflict` | Positive controls: the same writes into `core` are done as into `qa`; the header line goes | 01 |
| `registration/pack-uninstall.feature:318-361` | A stored pack that declares `pack_level: built-in` is neither removed nor changed | It is removed and written; a pack in a fixed location is refused by the location check, whatever its level | 01 |
| `registration/whole-pack-registration.feature:947-966` | Such a pack is refused `409` | It is `created`; `getPack` answers without `level`. `:213-240` (a level change on replace is `422`) is unchanged (DC4) | 01 |
| `registration/whole-pack-registration.feature:71` | `/result/level` is `org` | The step goes; `/result/level` is absent | 01 |
| `pack-document.feature:290-305` | Such a pack has no document read: `404` | Its document is read | 02 |
| `registration/registration-state.feature:88-121` | `unrecorded` on the offering only | Adds `getPack`: `unrecorded` | 02 |
| New `registration/foundation-packs-register-ordinarily.feature` | — | The #773 journey: charter's example pack `built-in` (standing in for a foundation pack, ADR-0070) from an archive into an empty root, then `org-base`; a granular write, `modified`; the restore; its own lock does not bind it while `org-base`'s dependents cannot override it; removal refused while `org-base` depends on it, then done. The placed-pack journey: placed, `unrecorded`; a granular write, `modified` (the heal, `PackCommitStore.java:366`, `:383`, `:770-774`); the same files uploaded, `registered` | 02 |

**Examples.** `PackRegistration.stored.yaml`, `PackRegistration.modified.yaml`, `PackRegistrationStatus.succeeded.yaml`,
`.dry-run.yaml` and `.restored.yaml` drop `level` (WP01). No example is added. `ExampleCoverageTest` registers a copy of
the example pack `built-in` to produce `pack_storage_full` and `registration_timed_out` (`:71-74`); both still refuse
for their own reasons, before the identity step.

**The switch gate.** `switch-gate.yaml` holds an operation `ready` only while a scenario asserts each status it declares
(`SwitchGate.java:29-48`). A textual scan finds another `409` assertion for each of the 12 operations whose `409` the
rewritten scenarios stop asserting (for example `directives.feature:87`, `relationships.feature:112`,
`pack-write-refusals.feature:194`, `activation-ruling-changes.feature:476`, `pack-uninstall.feature:311`). WP01 confirms
it with the gate's report.

**Unit tests.**

- `PackMutabilityPolicyTest.java:388-414`: deleted with the rule; its control stays as "a write into a pack is judged
  by the policies of the packs it builds on, whatever its level".
- `PackRegistrationServiceTest.java:540-546`: becomes "a pack is created whatever level it declares".
- `PackSummaryQueryTest.java:42-50`, `PackDocumentQueryTest.java:88-95`: become reads of such a pack.
- `PackRegistrationMapper` tests: no `level` in the body.
- New: the storage checks at every declared level (§3.2) and the domain-link fix on the create, the replace, the
  removal and the granular writes (§3.3).
- New: the downstream lock (DC12, §4).

## 7. Charter changes, at the design level

| Concern | Change | WP |
|---|---|---|
| The rule | Delete `ReadOnlyLevel` | 01 |
| Registration | Delete the call and its comment in `checkIdentity` | 01 |
| Uninstall | Delete the call; the class javadoc says "a removable pack" (`PackUninstallService.java:22-27`) | 01 |
| Mutability check | Delete the call in `writableRootOf`; rewrite `PackMutabilityPolicy`'s and `MutabilityCheck`'s javadoc | 01 |
| Storage | The domain-link fix in `CommitStorePackWriteStore` and `PackCommitStore` (§3.3) | 01 |
| Contract | Remove `PackRegistration.level`; the write paths' prose; the five examples | 01 |
| Mapper and records | `PackRegistrationMapper` maps no level; `RegistrationOutcome.level` goes if nothing else reads it | 01 |
| Reads | `PackSummaryQuery.stored` keeps only the configured lookup; `Summary.level` goes; the read javadocs and prose | 02 |

No pack file or packs-contract schema changes, so the whole-pack round trip is untouched (NFR-003). Mutation testing,
if run, is targeted at `PackSummaryQuery`, `PackUninstallService`, `PackMutabilityPolicy` and
`CommitStorePackWriteStore` (ADR-0062).

## 8. Records

### 8.1 ADR-0094 (DC6)

**ADR-0094, "The pack level decides no write, registration or read".** S1 lands before S2, so S1 takes ADR-0094 and
S2's ADR moves to ADR-0095. The number is confirmed against `main` and the open PRs when the ADR is written. Contents:

- **Status: Accepted.** The ruled points R1 and R4 to R8 quoted, the Operator's direction (R8) verbatim with its
  Wayfinder sources; R2 and R3 labelled as Charter's readings; DC1 to DC12 with their answers, as open review items.
- **Decision:** the level decides no write, registration or read; the registration result answers no level;
  ADR-0065 D3's read-only rule is superseded and its identity clauses kept (DC4, with §5.1's question); the storage
  check stays and now also holds for a linked-out pack domain; integrity unchanged, with DC12 stated; legitimate
  guarantees come from integrity, dependencies, activation and authorisation, with no tier in place of the level.
- **Open:** a Charter-mediated read-only offering does not exist; today only ADR-0093's `modified` distinguishes a
  hotfix (DC7 (d)). The level's remaining uses are S2's.
- **Supersedes:** ADR-0065 D3 (in part), `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1, acknowledged by the Operator
  (DC11), as ADR-0093 recorded for `DM-01M6TQ62HXYF362GAFS2BZ3PGF`.
- **Amends:** ADR-0081 D8.
- **Relates:** ADR-0093, ADR-0012, ADR-0063, #773, #818.

### 8.2 Notes on other records

- **ADR-0065:** `decision_status` and a dated note: D3's first sentence is superseded by ADR-0094; the earlier notes
  stay as written. D3 gets an inline note.
- **ADR-0081:** `decision_status` and a note on D8.
- **ADR-0093:** a note on decision 7 (done by ADR-0094); decision 1's "Proving that is #773" re-pointed to Wayfinder's
  open-decisions entry for the proof of the upstream release (DC9).
- **#818:** no ADR of its own. Its records (ADR-0065's clarification of 2026-12-20,
  `docs/changelog/2026-12-20-a-built-in-pack-is-read-only-on-every-write.md`, rc.7's `### Breaking` item at
  `contracts/charter/CHANGELOG.md:52-64` and the note at `:38`) are history, not edited; the new fragment and entry say
  the rule no longer holds.
- **The rules page:** G1 (`composition-and-activation-rules.md:567-571`) and its row at `:1622` marked superseded.
- **The Keystone plan §15:** a dated line that S1 is done (ADR-0094). Under "Still waiting": "#773" becomes a pointer to
  Wayfinder's open-decisions entry for the proof; added: the Charter-mediated read-only offering lifecycle (DC7 (d));
  #773's questions 4 (first-start provisioning) and 5 (confirmation of a replacement that adds must-haves or locks,
  B6).
- **Wayfinder:** Charter writes nothing there. A note for the dispatcher goes in the PR description (WP03).

### 8.3 Docs (DC8, R8.3)

- `docs/guides/run-the-service.md:182-189` ("A built-in pack is placed, not registered") and `:470-472`: rewritten to
  describe registering the foundation packs, ordinary packs published and recommended for initial provisioning, in
  dependency order; placing files stays supported (ADR-0086). No special registration semantics.
- `docs/guides/compose-packs.md:253-262`, `:376`, `:435`, `:449`: the level rule goes; the location rule stays.
- `docs/development/http-status-codes.md:79`: the level clauses of `registration_conflict` go.
- `docs/adr/0038-one-configuration-root-a-directory-per-domain.md:73`: checked, no change needed.

### 8.4 Issues

- **#773:** closed at landing (DC9), with evidence: ADR-0094, the journey scenario (the example pack stands in for
  `foundation`, ADR-0070) and the guides. Its questions 4 and 5 go to Keystone §15 and "Not done".
- **#818:** closed; referred to. Nothing is filed.

## 9. Consequences for Open Packs, Core and the release

- **Open Packs.** Nothing to do to ship S1: its packs that declare `pack_level: built-in` can now be registered, in
  dependency order. Retiring the descriptor's `pack_level` is S2's, coordinated with Open Packs.
- **Core.** Nothing until it reads the service; a client generated from this contract has no `PackRegistration.level`.
- **Release.** After rc.7, in the same candidate as ADR-0093. The Operator cuts it.
- **Not addressed here:** #773's questions 4 and 5. Listed in Keystone §15 and "Not done".
- **Unserved, stated plainly:** no Charter-mediated read-only offering exists. A foundation pack in the default
  deployment can be edited through the service; only ADR-0093's `modified` tells a hotfix from the release (DC7).

## 10. The S2 dependency

| S2 needs (its design §10) | S1 provides |
|---|---|
| No write path refuses by level: `ReadOnlyLevel` and its wiring gone | Deleted (§2.1). Lines moved: `:341`, `:459`, `:138` at `9fbba9043` |
| `PackSummaryQuery.java:147` goes with S1 | Deleted (`:159` now); `getPackDocument` too |
| ADR-0065 D3 superseded; a pack that declares `pack_level: built-in` registers ordinarily | ADR-0094; registration and the version history work for every pack |
| `PackLevel` left as a placement label | Kept for placement, identity (DC4, §5.1) and, until S2, composition |

**The Operator's direction widens S2.** "The entire pack-level concept is being retired as a driver of domain
behaviour" (R8). S1 removes the level from the registration result; the level's remaining uses (§2.2's list:
composition, placement, the descriptor, `OfferingPack.level`, the effective reads' `level`, `requireSameIdentity`,
the placement diagnostics) are for S2's reconciliation, which the coordinator owns. **For S2 to note:** ADR-0095; the
moved lines; the new scenario file; DC4's question (§5.1).

## 11. Design calls: the answers

**The Architect** (2026-12-21, question dialogs, relayed by the dispatcher; Decision Moment
`01MACWGTHN6MZKTJ531GVM9FAM`): "Accept DC7, DC12, DC4".

- **DC7 (d).** For S1 the read-only guarantee kept is the storage check (§3). The Charter-mediated read-only offering
  lifecycle ("An authorised install, replacement or retirement of a read-only offering is distinct from ordinary
  consumer editing") is recorded as open in ADR-0094, Keystone §15 and the Wayfinder note. Unserved: no such offering
  exists; only `modified` distinguishes a hotfix. Options not taken: (a) alone; (b) a non-level marker now; (c) refuse
  granular writes into a registered pack that declares `pack_level: built-in`.
- **DC12 (a).** A downstream lock does not freeze its source pack (§4), as B8 means for every pack; pinned by a test.
- **DC4 (a).** Keep the identity clauses, with the question of §5.1.

**The Operator** (2026-12-21, question dialogs, relayed by the dispatcher; Decision Moment
`01MACWGY5F0TA3R54GYN1ZJX48`): "Accept DC11, DC5, DC8, DC9".

- **DC11 (a).** The supersession of `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and G1 is acknowledged.
- **DC5 (a).** The three storage codes stay, also for the domain-link fix; the inconsistency goes under "Not done".
- **DC8 (a).** The guides describe registering the foundation packs (worded per R8.3); placing files stays supported;
  the next candidate's qualification covers the registration path (answer 2 of 2026-12-21: "ordinary registration,
  once qualified, meets it in direction"; handover D9: "qualify within the existing governed journey where
  practicable").
- **DC9 (a).** #773 closes at landing, with the re-pointing of §8.2.

**The Operator** (2026-12-21, in the Forward Bearings charter session; Decision Moments
`01MACWH200S6QF2XE4BYQ4PCH1` (direction, rulings 1 and 4), `01MACWH680M627SW25F2CH7QCS` (DC2) and
`01MACWHA7EVQRQP71W16H5ZQXC` (documentation)):

- **DC2.** "Approve removing 'level' from the registration result rather than widening its accepted vocabulary.
  Record the contract change appropriately." `PackRegistration.level` is removed (`### Breaking`). The widening the
  design recommended is not taken.

**Accepted by the Operator's "Proceed with S1"** (2026-12-21, in the Forward Bearings charter session; relayed by the
dispatcher). The dispatcher had presented every S1 call, these four as recommended below; the same message gave the
DC2 ruling and the wording ruling. They stay open review items:

- **DC1 (a).** `getPack` and `getPackDocument` serve every configured pack (D3 names "access").
- **DC3 (a).** One `### Breaking` and one `### Changed` fragment, one release changelog entry.
- **DC6 (a).** ADR-0094 with the notes of §8.2.
- **DC10 (a).** The scenarios, journeys and tests of §6.3.

## 12. Risks

- **A consumer relied on the `409` to keep a foundation pack unchanged.** It now changes. The Breaking text says so;
  `registrationState` shows it; Core does not call the service yet.
- **A consumer read `PackRegistration.level`.** It is gone; no replacement is offered, by R8.
- **A pack's own locks, and a downstream lock's source, can be edited** (§4). The read shows `modified`.
- **The removal of such a pack in a read-only location changes its detail** (same code).
- **Scenario fixed packs are writable by granular writes**, so unit tests pin the `500` and the domain-link fix.
- **The domain-link fix** refuses a create or removal that succeeds today for other packs in a linked-out domain; it
  restores ADR-0081 D8 and ADR-0038.
- **The qualified deployment.** The foundation packs sit in the writable domain by default (§3.1).
- **ADR numbers.** S1 takes ADR-0094; S2's moves to ADR-0095.

## 13. Work packages

`tasks.md` and `tasks/` hold them. In outline:

| WP | Scope | Depends on |
|---|---|---|
| WP01 | The writes: `ReadOnlyLevel` and its calls; the domain-link fix and its tests; `PackRegistration.level` removed (schema, mapper, outcome, examples); the write prose; the `### Breaking` fragment; the write scenarios; the switch-gate report | none |
| WP02 | The reads and the journeys: `PackSummaryQuery.stored` and `Summary.level`; the read prose; the `### Changed` fragment; `pack-document.feature`, `registration-state.feature`; `foundation-packs-register-ordinarily.feature`; the downstream-lock test | WP01 |
| WP03 | Records and docs: ADR-0094; notes on ADR-0065, ADR-0081, ADR-0093; G1; the guides; the status-code reference; the changelog entry; Keystone §15; the Wayfinder note in the PR description | WP01, WP02 |

## 14. Adversarial review at the plan point

### How it was arranged

Three reviews, in this order:

1. **The author's self-review** (planning agent, architect-alphonso). The agent had no tool to start subagents. It
   re-read the evidence twice, one pass per lens (code; dispositions), and folded K1 to K5 and D1 to D7. It is not
   independent: one agent produced and assessed the design, in one session.
2. **An independent code-lens review**, arranged by the coordinating session, against the code at `9fbba9043`.
   Verdict: proceed once H1 is resolved.
3. **An independent dispositions-lens review**, arranged by the coordinating session, against ruling C, Wayfinder's
   record, the handover's D3 and D9, Q2 to Q4, the answers of 2026-12-21, ADR-0093's precedent, #773 and Keystone §15.
   Verdict: faithful and well scoped; fold H1 and M1 to M3.

After the reviews the Architect and the Operator answered §11, and the Operator ruled DC2 the other way from the
recommendation (R8.2); the design was revised to the rulings, not reviewed again.

**Limitations.** This agent saw the independent reviews' findings as relayed, not their transcripts. All three reviews
are the same model family. Nothing was run: no build, test, scenario or switch-gate report; CH1 was re-read in the
code (`StorageRootLocations.java:125-127`; `writableRealDirectory`'s callers `PackCommitStore.java:366`, `:680`), not
reproduced. The revision for R8 (removing `level`, the wording) had no review; the analyze step (`analysis-report.md`)
is its only check before implementation. The REST API listed no open pull request.

### Findings and how each was handled

**Independent code lens.**

| # | Sev. | Finding | Handling |
|---|---|---|---|
| CH1 | HIGH | A pack domain linked out (#285): the removal and the create never consult `whyReadOnly`; after S1 the service would delete outside its writable root | Fixed in S1: §3.3, WP01 with unit tests; FR-006, SC-003 |
| CM1 | MEDIUM | The foundation packs sit in the writable domain by default; linking out is undocumented | Fixed: §3.1, §12 |
| CM2 | MEDIUM | §4 missed a downstream lock over another pack's artifact | Fixed: §4; WP02 test; DC12, accepted |
| CL1 | LOW | The placed-pack journey was not in WP02 | Fixed: §6.3, WP02 |
| CL2 | LOW | Without DC2 the `500` shows on the registration job's read too | Fixed: §1; moot after R8.2 |
| CL3 | LOW | ADR-0038:73 needs no change | Fixed: §8.3 |
| CN1 | NIT | A missing level defaults to org | Fixed: §2.2 |

**Independent dispositions lens.**

| # | Sev. | Finding | Handling |
|---|---|---|---|
| DH1 | HIGH | DC7 advised linking a read-only offering out: direct storage manipulation, which D3 rules out | Fixed: advice removed; DC7 (d), accepted |
| DM1 | MEDIUM | The order and the evaluation's sentence are Charter's, not ruled | Fixed: R2, R3 relabelled |
| DM2 | MEDIUM | Superseding an operator decision needs the Operator's acknowledgement | Fixed: DC11, accepted |
| DM3 | MEDIUM | Closing #773 leaves dangling references and untracked questions | Fixed: §8.2, §8.4, §9 |
| DM4 | MEDIUM | DC2 had one consistent option | Superseded: the Operator ruled the removal (R8.2) |
| DL1 | LOW | DC8 should cite answer 2 and D9 | Fixed: §11 |
| DL2 | LOW | The example pack stands in for `foundation` | Fixed: §6.3, §8.4 |
| DL3 | LOW | S1 takes ADR-0094, S2 ADR-0095 | Fixed: §8.1, §12 |
| DN1 | NIT | The records section is §8 | Noted |
| DN2 | NIT | The Breaking fragment repeated the Changed fragment | Fixed: `contracts/` |

**The author's self-review.**

| # | Sev. | Finding | Handling |
|---|---|---|---|
| K1 | MEDIUM | Rewriting the #818 scenarios removes `409` assertions the switch gate counts | Checked by a scan (§6.3); WP01 confirms with the report |
| K2 | LOW | The placement diagnostics read the level | Fixed: §2.2 |
| K3 | LOW | Counts and lines | Fixed |
| K4 | LOW | The activation checks were missing from the integrity list | Fixed: §4 |
| K5 | NIT | S2's lines moved | Noted: §10 |
| D1 | MEDIUM | DC7 understated the "read-only offering" sentence | Superseded by DH1 |
| D2 | MEDIUM | "Non-breaking" against the enum rule | Superseded by R8.2: a removed member is Breaking |
| D3–D7 | LOW, NIT | R2's basis; adoption; #773's questions; "access"; R3's provenance | Fixed |

No HIGH remains open. Nothing is deferred except DC5's inconsistency ("Not done", decided by the Operator).
