# Draft issue for open-kitty/spec-kitty (Core): regenerate the charter client for composition without levels

> **Draft, not filed.** The dispatcher files it in `open-kitty/spec-kitty` (operator, 2026-12-19; #361). Replace
> `<charter-pr>` and `<charter-tag>` when filing. Core's behaviour was not verified in the Charter session that wrote
> this (no local clone of Core); the rc9 facts below are the S2 review's reading of Core.

**Title:** Charter S2: regenerate the client; PackLevel is gone, descriptors are schema_version 2.0

## Context

Charter's Keystone step S2 (<charter-pr>, ADR-0095) retires the pack level as a driver of any behaviour (the Operator's
ruling of 21 December 2026, "A pack is a pack") and makes composition follow dependency: the holder of an artifact id
that builds on every other holder wins, by an explicit replacement entry; unordered holders are a contest that only a
settlement from a pack that builds on all of them settles. Both contracts take one `### Breaking` minor. Nothing in
Core is forced to change its own tiers by this release; Core's `PackTier`, if it drives behaviour, is Core's to retire
under the same ruling.

## Client-breaking contract changes (charter contract)

Regenerate the client from the release `<charter-tag>`. A client generated from an earlier release fails on these:

- **`PackRegistration.level` is removed** (S1, ADR-0094; listed here because a client that has not regenerated since
  S1 meets it with the rest).
- **The `PackLevel` enum is removed**, and so is the `level` member of `LayerOverrideSide`, `PackDoctorReport`'s packs,
  `ModelRecommendationCatalog`, `VocabularyTerm`, `ConsultedAgentProfile`, `EffectivePromptFragment` and every effective
  artifact read. A version is identified by its `packId`.
- **`OfferingPack.level` is a verbatim label, omitted when absent.** It is the pack's own `pack_level` as its
  `pack.yaml` writes it: an optional, free-text display string with no meaning, no longer required and no longer an
  enum. Do not order, group or decide by it.
- **Refusal and diagnostic codes removed:** `pack_level_violation` and `pack_level_mismatch` from `CharterRefusalCode`,
  `pack_level_missing` and `prompt_slot_not_empty` from `DiagnosticCode`; `EffectiveStepPrompt` has no `diagnostics`.
- **Orders:** environment marks and `conditionallyOverriddenBy` name overriders in dependency order, then URN;
  `satisfiedBy`, `overriddenBy` and the graph's `layerOverrides` are listings by URN or replaced pack; the offering and
  the activation's packs order unrelated packs by pack id.
- **Entity tags change once:** the closure digest is `charter-closure/v2` (no level), and the configured-packs
  fingerprint changes once because the listing is by configured id.
- **Added:** `PackRegistrationNotices.packsAwaitingUpgrade`.

## Behaviour changes a client meets without a shape change

- **The required floor is the union of every governing preset copy (DC-2).** The must-have items of every governing
  preset copy in the closure stay required, a replaced copy's included, not only the items of the copy in force. A
  dependent's copy of a preset can add must-have items but no longer drop one an upstream copy requires, so a
  deactivation (or a deny) of such an item that passed before is now refused `409 artifact_required`, naming that
  copy's pack. To stop requiring the item, change the upstream pack's preset, or leave that pack out of the closure.
- **A settlement may displace only an `open` copy (DC-5).** A contest whose displaced copy is `extendable` or `locked`
  along the closure is refused `override_not_permitted` even when a counting settlement names the winner, and the
  refusal says that no settlement can displace it. The foundation pack's `policy.yaml` declares `extendable` kind
  defaults, which reach the copies it and the packs it builds on hold, so a settled contest over such a copy that
  passed before is now refused unless the copy is marked `open`. The remedy is to keep one holder in the closure, or
  to have the displaced copy's author mark it `open`.

## Client-breaking contract changes (packs contract, the descriptor)

- **`schema_version: "2.0"` is required** in `pack.yaml`; a `"1.0"` or unversioned descriptor is refused. Core's rc9
  descriptor model (`charter/offering/packs/pack_descriptor.py:88`, `extra="forbid"`) models no `schema_version` and no
  `depends_on`, so it already cannot read Open Packs' current packs; it must accept the 2.0 shape to read packs the
  service serves.
- **`org-fragment` is `drg-fragment`** (the file kind and `drg-fragment.schema.json`).
- **`overrides` entry forms**, each closed, each naming the other pack by `pack_id` and the `pack_version` of it the
  entry was authored against:
  - replacement `{artifact, replaces, version}`: this pack's own copy wholly replaces the copy of a pack it builds on;
  - preset replacement `{preset, replaces, version}`: the same for a preset's selection (both copies' must-have items
    stay on the floor);
  - settlement `{artifact, member, version}`: which contestant's copy is in force, counted only when the declaring pack
    builds on every contestant and holds no copy.
  The old `{artifact, member}` entry without a `version` is refused.
- **`pack_level`** is an optional free-text label of at most 64 characters on one line; Core may keep reading it, and
  its org loader already tolerates its absence.

## The override route (the Operator's acceptance, 22 December 2026, "Accept as designed")

Adding an override is a descriptor decision made by a **whole-pack write**: the `overrides` entry lives in
`pack.yaml`, which only a whole-pack registration (`PUT /packs/{packId}` or `POST /packs`) changes. Later edits of the
replacing copy stay granular, through the per-artifact writes. **No new endpoint.** A per-artifact write that would
add a same-id copy without the entry is refused as the compose refuses it, `422 pack_sibling_conflict`, when the copy
it would replace is `open`; when an ancestor holds the id `extendable` or `locked`, the mutability gate refuses it
first, `409 governance_policy_violation`. The Operator's acceptance is Decision Moment `01MAG3VH57Y7MPX631T480XX7F`.

## Upgrading stored packs

After the service is upgraded, a stored pack whose `pack.yaml` predates 2.0 refuses the closures that hold it
`pack_unreadable` (`500` on a read), its detail naming the remedy: register its 2.0 release at a newer `pack_version`,
dependencies first, or remove it. A replace goes over such a pack by its raw `pack_id`, `name` and `pack_version`.
**A pre-2.0 replace whose stored `pack.yaml` has no readable `pack_id` (a ULID) or `pack_version` (PEP 440) is refused
`409 registration_conflict`**, naming the remedy "remove the pack, then register it". A pack in a read-only location
is re-provisioned by its operator.

## Ask

1. Regenerate the charter client from `<charter-tag>` and drop any use of `PackLevel` and the removed codes.
2. Make Core's descriptor model accept the 2.0 descriptor and the three `overrides` forms.
3. Adjust any schema fetch of `org-fragment.schema.json` to `drg-fragment.schema.json`.
4. Decide separately, under the same ruling, whether Core's own `PackTier` still drives behaviour.

No compatibility layer is offered on Charter's side; the RC line moves once.
