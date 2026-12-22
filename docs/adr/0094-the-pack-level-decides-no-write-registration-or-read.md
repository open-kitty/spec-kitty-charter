---
title: "ADR-0094: The pack level no longer decides access"
description: "Accepted. No registration, write, removal or read is refused for a declared level; until S2 a replace keeps its level (DC4) and composition refuses pack_level_violation."
doc_status: active
updated: 2026-12-22T00:00:00Z
decision_status: Accepted; decision 3's level clause (DC4) superseded 2026-12-22 by ADR-0095
decision_date: '2026-12-21'
type: ADR
kind: ADR
related:
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0081-pack-uninstall-and-the-version-order
  - adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version
  - adr/0012-pack-mutability-policy
  - adr/0063-pack-mutability-policy-file
  - adr/0038-one-configuration-root-a-directory-per-domain
  - adr/0022-contract-versions-start-at-0-x
audience:
  - profile: contract-consumer
    guidance_text: Read this for why a pack that declares pack_level built-in is now registered, written, removed and read as any pack, and why the registration result answers no level.
  - profile: charter-service-contributor
    guidance_text: Read this before you add a check that reads a pack's level, or change the storage checks of the create, the replace, the removal or the granular writes.
  - profile: core-maintainer
    guidance_text: Read this for what a client generated from this contract no longer reads, and how the foundation packs are provisioned.
  - profile: pack-author
    guidance_text: Read this for how the foundation packs are registered, and what still protects a pack's artifacts once it can be edited through the service.
---

<!-- cspell:ignore authorised authorisation organisational artefacts behaviour writability -- verbatim quotations of the rulings, in British English -->

# ADR-0094: The pack level no longer decides access

## Status

**Accepted**, 2026-12-21. Mission `built-in-pack-registers-ordinarily-01MACS5A`, Keystone step S1. The design is
`kitty-specs/built-in-pack-registers-ordinarily-01MACS5A/design.md` (§0, §8 and §11). This ADR takes the number 0094;
S2's ADR takes 0095.

### What is ruled

Each ruling is quoted as recorded. "Relayed" means given in question dialogs in the Custodian Lab dispatcher session
and relayed by the dispatcher. Only the rulings' own words are ruled.

- **R1. Retire the level guard.** The Architect's ruling C, 21 December: "C, accepted, implement now. 'Modified since
  registered' is derived on read; restoring the release is allowed; granular writes return activationsAffected; then
  #818's level guard is retired." (Relayed; pasted by the Operator and confirmed first-hand, "Yes, all three".)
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
  Of #818: "the latter's level-based mutability guard was an incumbent fix; do not extend it simply because it
  landed."
- **R6. Preserve the integrity model (Q3, agreed).** "Recover and preserve the established integrity levels."
  "Distinguish downstream composition integrity from storage writability and authorisation." "Treat incumbent
  level-based guards, including those introduced or retained through Charter #818, as transitional implementation
  rather than enduring domain requirements."
- **R7. What waits, and what registration is not.** Ruling C: "Proving the upstream release (#773 digest) waits"
  (dialog Q7, relayed). Q4: "Availability does not imply adoption." Wayfinder's closeout of 14 December, Q8:
  "Registering the foundational pack establishes nothing."
- **R8. The Operator's direction and rulings, 21 December, in the Forward Bearings charter session.** The direction:
  "A pack is a pack. We are retiring the semantic distinctions between built-in, organisational, project and personal
  packs. These are historical artefacts of CLI-bundled distribution, not meaningful domain classifications. This is
  not merely the deprecation of the 'built-in' enum value. The entire pack-level concept is being retired as a driver
  of domain behaviour. Provenance, ownership, access, authored integrity, mutability, registration and adoption are
  separate concerns. Precedence follows dependency relationships, subject to authored integrity restrictions."
  (Wayfinder sources: [composing packs](https://github.com/open-kitty/wayfinder/blob/main/docs/architecture/domain/knowledge-establishment-and-guidance.md#composing-packs)
  and [the consolidated handover, D3](https://github.com/open-kitty/wayfinder/blob/main/docs/context/architect-handover-2026-12-21-keystone-consolidated.md#d3--a-pack-is-a-pack).)
  The rulings (Decision Moments `01MACWH200S6QF2XE4BYQ4PCH1`, `01MACWH680M627SW25F2CH7QCS` and
  `01MACWHA7EVQRQP71W16H5ZQXC`):
  1. "Proceed with retiring the obsolete registration restriction. Do not perpetuate or extend special registration
     semantics for foundation packs."
  2. DC2: "Approve removing 'level' from the registration result rather than widening its accepted vocabulary. Record
     the contract change appropriately."
  3. "Refer to registering the foundation packs. They are ordinary packs that we happen to publish and recommend for
     initial provisioning."
  4. "Retain legitimate guarantees through the already established integrity, dependency, activation and
     authorisation mechanisms. Do not replace the historical classification with another tier system."

### What is Charter's

- **R2. The read-only-location check stays (Charter's reading).** Charter's evaluation (Op
  `01MABHPG6NFSV28P73QN89GMMH`, `synthesis.md` §C) says "ADR-0081's read-only-location check is a storage concern and
  stays." The evaluation is evidence. The ruled anchor is R4: "Retain genuine read-only guarantees, not historical
  classification-dependent machinery".
- **R3. The sequence (Charter's order).** Ruling C says "then #818's level guard is retired"; the order in which
  Charter carries it out is Charter's. The commission relays "Then retire #818's ReadOnlyLevel", and the dispatcher
  confirmed "start S1 as a Mission once #835 lands". #835 has landed.

### The design calls

DC1 to DC12 are this Mission's design calls (design §0, §11). Each stays an **open review item** for the pre-merge
review, as ADR-0093's did, whether or not it was answered.

| # | Call | Answer |
|---|---|---|
| DC1 | `getPack` and `getPackDocument` serve every configured pack | The Operator: accepted by "Proceed with S1" |
| DC2 | The registration result loses `level` | The Operator: removed (R8.2) |
| DC3 | One `### Breaking` and one `### Changed` fragment, one release changelog entry | The Operator: accepted by "Proceed with S1" |
| DC4 | Keep ADR-0065 D3's identity clauses: a replace keeps the level and the `pack_id`; one writable root | The Architect: "Accept DC7, DC12, DC4"; a question is raised (decision 3) |
| DC5 | Keep the three storage refusal codes | The Operator: "Accept DC11, DC5, DC8, DC9" |
| DC6 | This ADR, with notes on ADR-0065, ADR-0081 and ADR-0093 | The Operator: accepted by "Proceed with S1" |
| DC7 | The read-only guarantee kept is the storage check only; the Charter-mediated read-only offering stays open, option (d) | The Architect: accepted |
| DC8 | The guides describe registering the foundation packs; the next candidate's qualification covers it | The Operator: accepted, worded per R8.3 |
| DC9 | Close #773, re-pointing its references to Wayfinder's open decisions | The Operator: accepted |
| DC10 | The #818 scenarios rewritten as positive controls; the journeys and the storage-check tests added | The Operator: accepted by "Proceed with S1" |
| DC11 | The Operator acknowledges superseding `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` and rule G1 | The Operator: accepted |
| DC12 | A downstream lock over another pack's artifact does not freeze the source pack's copy | The Architect: accepted |

The Architect's answer is Decision Moment `01MACWGTHN6MZKTJ531GVM9FAM` ("Accept DC7, DC12, DC4", relayed). The
Operator's is Decision Moment `01MACWGY5F0TA3R54GYN1ZJX48` ("Accept DC11, DC5, DC8, DC9", relayed). DC1, DC3, DC6 and
DC10 were presented as recommended with the other S1 calls; the Operator accepted them with "Proceed with S1" (21
December, in the Forward Bearings charter session; relayed by the dispatcher), the message that also gave the DC2
ruling and the wording ruling (R8).

### Supersedes and amends

- **Supersedes, in part,** [ADR-0065](/adr/0065-pack-registration-replaces-the-whole-pack/) D3: its read-only rule
  ("built-in is read-only (`409 registration_conflict`)") and its title's restriction. Its identity clauses stay
  (decision 3).
- **Supersedes** the operator decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` of 2026-11-06 ("org and project only; built-in
  is read-only") and rule G1 of the [composition rules](/architecture/composition-and-activation-rules/), which cites
  it. The Operator acknowledged the supersession (DC11), as ADR-0093 recorded for `DM-01M6TQ62HXYF362GAFS2BZ3PGF`.
- **Amends** [ADR-0081](/adr/0081-pack-uninstall-and-the-version-order/) decision 8: "a built-in pack" leaves its
  `409` list. Its location and link refusal stays, and now also holds for a pack domain linked out (decision 4).

## Context

- **#818 put the level on every write.** ADR-0065 D3 said a pack that declares `pack_level: built-in` is read-only.
  Until 2026-12-20 only the whole-pack registration and the pack removal enforced it; #818 stated it once
  (`ReadOnlyLevel`) and the mutability check applied it to every per-artifact and relationship write. `getPack` and
  `getPackDocument` answered such a pack `404 pack_not_found`, because it had no registration summary.
- **So the foundation packs could only be placed.** Open Packs publishes `built-in` and its six member packs with
  `pack_level: built-in`. A registration of any of them ended `refused 409 registration_conflict`, so the documented
  journey copied them into the configuration root: a second provisioning path that writes Charter's storage from
  outside ([#773](https://github.com/open-kitty/spec-kitty-charter/issues/773)).
- **The rulings retire the guard.** R4 and R8 say the level decides no registration, mutability or access. R5 keeps
  granular writes and asks that a modified pack not pass as the release, which ADR-0093's `registrationState` now
  shows. R6 says the integrity model, not the level, protects a pack's artifacts.
- **The registration result answered a level.** `PackRegistration.level` was a required `[org, project]` member.
  Without a change, a read of a pack that declares `pack_level: built-in` would have failed in the mapper.
- **A storage gap hid behind the guard.** When the whole pack domain is a link out of the configuration root
  (#285; ADR-0038 as amended 2026-10-31), the create and the removal did not consult the read-only rule; only the
  level guard stopped `deletePack` there, and only for such a pack.

## Decision

1. **The level no longer decides access.** No registration, write, removal or read is refused because a pack declares
   a level. `ReadOnlyLevel` and its three calls are deleted: the registration's identity step, the pack removal and
   the mutability check. `getPack` and `getPackDocument` serve every configured pack (DC1). Every pack is registered,
   replaced, written per artifact or relationship, removed and read by the same rules, the foundation packs included.
   Nothing keyed on the level or on another tier takes the guard's place (R8.4). Two level rules remain until S2
   (Open): a replace may not change its declared level (decision 3, DC4), and the composition still refuses
   `pack_level_violation`.
2. **The registration result answers no level (DC2).** `PackRegistration.level` is removed from the contract, the
   mapper and the records that carried it only for it. No replacement member is offered. A consumer that needs the
   level a pack declares reads its descriptor, or `OfferingPack.level`, for as long as those carry it (S2).
3. **ADR-0065 D3's identity clauses stay (DC4).** A new pack takes no configured `pack_id` or name (`409`);
   `<config-root>/packs` is the one writable root; a replace keeps the `pack_id` and the declared level (`422`).
   - **The question DC4 raises.** Keeping "a replace keeps the level" means a pack's declared level still decides a
     refusal: an upload of a stored pack's `pack_id` that declares another `pack_level` is refused
     `422 validation_failed`. It refuses a change of the label at every level, not a class of pack. Under R8 ("The
     entire pack-level concept is being retired as a driver of domain behaviour") it is a level-keyed refusal that S1
     leaves in place. It belongs to S2's level retirement, where the descriptor's `pack_level` is decided, and is
     raised to the coordinator for that reconciliation.
   - *Superseded in part 2026-12-22 by [ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/):* the level half of DC4 is retired. A replace may change its
     `pack_level` label like any authored text; it keeps its `pack_id`. When the stored descriptor predates
     `schema_version: "2.0"`, the replace reads its raw `pack_id`, `name` and `pack_version` (DC-24).
4. **Genuine read-only means the storage check, and only that (DC7 (d)).** The three storage checks refuse a pack in
   a location the service does not own; none reads the level, and they keep their codes (DC5): the create
   `422 validation_failed`, the replace and the granular writes `500 pack_unreadable`, the removal
   `409 registration_conflict`.
   - **The linked-out pack domain.** The create and the removal now consult the read-only rule over the real directory,
     as the replace and the granular writes already did, and so does a replace's dry run: it is refused
     `500 pack_unreadable`, the replace's own answer, where it predicted success. Each dry run answers what its write
     would. This is Charter's correction under ADR-0081 decision 8 ("the service never deletes outside its writable
     root") and ADR-0038's read-only rule: it restores their own guarantee and adds no rule.
5. **Integrity is unchanged.** No integrity class reads the level. A pack's own policy never binds the pack itself
   (B8, `DM-01M6RAA6Y7NVVGKVKQV05GZYES`); its locks protect its artifacts from the packs built on it. The lock
   refusals never came from the guard. Every pack write still requires `offering:publish`.
   - **A downstream lock does not freeze its source (DC12).** A lock a pack declares over an artifact of a pack it
     builds on judges the packs built on the locking pack. A write into the source pack is judged by the source pack's
     own closure, so the lock never judges it. The lock still refuses an override by the locking pack's dependents;
     the notices name the affected activations; the source then reads `modified`.
6. **Legitimate guarantees come from the established mechanisms.** Integrity (the locks and the floor), dependencies
   (`pack_has_dependents`, `pack_dependency_unknown`), activation (an activation names its root packs; registering a
   pack adopts it nowhere, R7) and authorisation (`offering:publish`). A local change shows as `modified`
   (ADR-0093). No tier replaces the level.
7. **The foundation packs are ordinary packs (R8.3).** They are packs Open Packs publishes and recommends for initial
   provisioning, registered in dependency order like any pack. Placing files in the configuration root stays
   supported (ADR-0086); it confers nothing special either.

The contract follows (ADR-0022, 0.x): the removed member is `### Breaking`, and its text says that `0.2.0-rc.7`'s "a
built-in pack changes only by replacing its files" no longer holds; the lifted refusals, the reads and the linked-out
domain are `### Changed`. No refusal code is added or removed. The packs contract is unchanged.

## Open

- **A Charter-mediated read-only offering does not exist (DC7 (d)).** R4 says "An authorised install, replacement or
  retirement of a read-only offering is distinct from ordinary consumer editing." Nothing serves that distinction
  yet. What stays unserved: a foundation pack in the default deployment, which sits in the writable pack domain, can
  be edited through the service by any holder of `offering:publish`; only ADR-0093's `modified` tells a local change
  from the registered release, and only after the fact. A pack domain linked out of the configuration root is
  read-only, but linking it out is direct storage manipulation, which R4 rules out as the way to provide such an
  offering, so it is not recommended here. The lifecycle stays open, recorded in
  [Keystone §15](/plans/engineering-notes/keystone-architectural-coherence-2026-12-20/#15-addendum-the-keystone-rulings-of-20-and-21-december-and-the-follow-up-sequence).
- **The level's remaining uses are S2's.** The default level of a pack that declares none, the identity clause of
  decision 3, storage placement and listing order, composition (the layer merge and `pack_level_violation`),
  `OfferingPack.level` and the effective reads' `level`, the placement diagnostics of `pack-doctor`, and the
  descriptor's `pack_level`. None refuses a pack for the class it declares, but two still refuse by level until S2:
  `pack_level_violation`, which the composition (`PackCompositionResolver`) raises when a pack depends on, or takes as
  parent, a pack further from built-in than its own level, and which refuses such a registration and every composed
  read of a closure that holds one; and decision 3's identity clause, which refuses a replace that changes the declared
  level.
  *Noted 2026-12-22:* S2 retires every one of them ([ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/)). `OfferingPack.level` stays as an optional display label.
- **Proving the upstream release waits (R7).** It is tracked in Wayfinder's
  [open decisions](https://github.com/open-kitty/wayfinder/blob/main/docs/plans/open-decisions.md#provisioning-the-foundation-pack-and-product-composition)
  ("Still open on pack composition"), not in #773.
- **#773's questions 4 and 5.** Whether Charter carries explicitly configured first-start provisioning itself (B6),
  and whether a replacement release that adds must-have items or locks to a stored activation's closure needs
  explicit confirmation beyond the impact report (B6, "never impose"). Listed under Keystone §15, "Still waiting".

## Consequences

### Positive

- The foundation packs enter Charter through its normal registration, in dependency order, so the provisioning path
  that writes storage from outside is no longer the only one.
- `getPack` and `getPackDocument` answer every configured pack, and a preset's `pack` link resolves for every pack.
- The service no longer deletes or creates outside its writable root through a linked-out pack domain.

### Negative

- **Breaking for clients that read `PackRegistration.level`.** A client generated from `0.2.0-rc.7` refuses an answer
  without the required member; regenerate it.
- **A consumer that relied on the `409` to keep a foundation pack unchanged no longer gets it.** The pack's
  `registrationState` shows a local change as `modified`.
- **A pack's own locks, and a downstream lock's source, can be edited through the service** (decision 5). A pack
  built on it still cannot override the locked artifact.
- **The removal of such a pack in a read-only location answers the location's detail**, with the same code.
- **A create or removal in a linked-out pack domain is refused** where it succeeded before for a pack at another
  level.
- **A replace in a linked-out pack domain answers `500 pack_unreadable` where it answered `unchanged` or `412`.** The
  location check runs before the identity, the version rule's `unchanged` answer and the preconditions, so an identical
  re-send and a stale `If-Match` of a pack in such a domain are refused `500 pack_unreadable`, as is their dry run.
  Nothing is staged or written. The order of the location check against the others is not contracted; whether it
  should change is a design question tracked in [#844](https://github.com/open-kitty/spec-kitty-charter/issues/844).

## Alternatives considered

### Widen `PackRegistration.level` to admit `built-in`

The design recommended it; the Operator ruled the removal instead (R8.2). Widening would have kept the level as a
member of the registration's answer while the level is retired as a driver of domain behaviour.

### Keep refusing granular writes into a registered pack that declares `pack_level: built-in` (DC7 (c))

It keeps immutability keyed on the level, which R4 and R8 rule out, and R5 keeps granular modification possible.

### A non-level read-only marker now (DC7 (b))

A marker in place of the level would serve the read-only offering, but its authorisation, its lifecycle and who may
set it are undecided, and R8.4 rules out a tier in place of the classification. It stays open (Open).

### Link the foundation packs out of the configuration root to make them read-only

Direct storage manipulation, which R4 rules out ("do not require reclassification or direct storage manipulation").

## References

- Design: `kitty-specs/built-in-pack-registers-ordinarily-01MACS5A/design.md` (§0 to §5, §8 and §11); Decision
  Moments in that Mission's `decisions/`.
- [ADR-0065](/adr/0065-pack-registration-replaces-the-whole-pack/) D3,
  [ADR-0081](/adr/0081-pack-uninstall-and-the-version-order/) decision 8,
  [ADR-0093](/adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version/) decisions 1 and 7,
  [ADR-0012](/adr/0012-pack-mutability-policy/), [ADR-0063](/adr/0063-pack-mutability-policy-file/),
  [ADR-0038](/adr/0038-one-configuration-root-a-directory-per-domain/),
  [ADR-0022](/adr/0022-contract-versions-start-at-0-x/).
- Wayfinder: [the Architect's rulings A to C of 21 December](https://github.com/open-kitty/wayfinder/blob/main/docs/context/architect-rulings-2026-12-21-keystone-gaps.md);
  [the consolidated handover](https://github.com/open-kitty/wayfinder/blob/main/docs/context/architect-handover-2026-12-21-keystone-consolidated.md)
  (D3, D9, Q2 to Q4); [composing packs](https://github.com/open-kitty/wayfinder/blob/main/docs/architecture/domain/knowledge-establishment-and-guidance.md#composing-packs);
  [open decisions](https://github.com/open-kitty/wayfinder/blob/main/docs/plans/open-decisions.md#provisioning-the-foundation-pack-and-product-composition).
- Charter [#773](https://github.com/open-kitty/spec-kitty-charter/issues/773) and
  [#818](https://github.com/open-kitty/spec-kitty-charter/issues/818).
- `contracts/charter/changes/2026-12-21-the-registration-result-answers-no-level.md` and
  `2026-12-21-the-pack-level-decides-no-write-or-read.md`;
  `contracts/charter/scenarios/registration/foundation-packs-register-ordinarily.feature`.
