# Draft issue for open-kitty/spec-kitty-open-packs: S4, align with Charter's composition without levels

> **Draft, not filed.** The dispatcher files it (charter, "Orchestrating cloud sessions"). Placeholder in Charter's
> records: `open-packs#TBD-s4-retire-pack-level`. Replace `<charter-pr>` and `<charter-tag>` when filing.

**Title:** S4: move every pack to schema_version 2.0, adopt drg-fragment, rename the aggregator, retire the tier rules

## Context

Charter's Keystone step S2 (<charter-pr>, ADR-0095 "Packs compose by dependency, and a whole replacement is an explicit
override") carries out the Architect's rulings A, B, answers 1 and 5, and the Operator's ruling of 21 December 2026:
"A pack is a pack. … The entire pack-level concept is being retired as a driver of domain behaviour." It is one
breaking release of both contracts.

What it changes for Open Packs:

- **The descriptor is `schema_version: "2.0"`, required.** A service of this release refuses every `pack.yaml` that
  declares another version or none (`pack_unreadable`, with the remedy in its detail). None of the 19 packs declares
  2.0 today (9 are unversioned, 10 are `"1.0"`), so Open Packs' `charter-track` against Charter `main` is red from the
  merge of S2 until this issue is released. The pinned release stays green.
- **`org-fragment` is `drg-fragment`.** The file kind and the schema file are renamed
  (`contracts/packs/schemas/drg-fragment.schema.json`); `org-fragment.schema.json` no longer exists.
  `validate_pack_schemas.py:223` reads the schema names from the fetched `file-kinds.yaml`, so its fetch follows the
  rename by itself once the pinned contract moves; nothing in it names the old kind.
- **`pack_level` is an optional free-text display label** (at most 64 characters, one line). Nothing reads it: not
  composition, precedence, placement, registration, access or integrity. The 19 packs' `pack_level` lines may stay as
  labels; nothing in the service requires a change to them. Open Packs' own release script still requires it:
  `scripts/release/registration_index.py:49` refuses a `pack.yaml` with no `pack_level`, and `:123` reads
  `data["pack_level"]` into the index's `level`, which a pack that drops the label would fail.
- **The prompt-slot warning is gone.** Every readable descriptor is 2.0, so a step prompt's slot that holds text is
  always the `prompt_slot_not_empty` violation; the warning under an unversioned descriptor can no longer occur, and
  `prompt_slot_not_empty` is gone from `DiagnosticCode`.
- **Composition is by dependency.** The holder of an artifact id that builds on every other holder (`depends_on` ∪
  `parent_pack`) wins, and names each copy it directly replaces with a replacement entry; holders none of which builds
  on all the others are a contest refused `pack_sibling_conflict` unless a pack that builds on all of them settles it.
  Open Packs holds no shared id, no `overrides` entry and no `parent_pack` (re-verified by full URN at `65469d02`), so
  no outcome changes.

## What to change, in one release

1. Move all 19 `pack.yaml` files to `schema_version: "2.0"`, each at a newer `pack_version` (one version label never
   names two contents, IC-16; a deployment registers the 2.0 release over the stored pack).
2. Bump the pinned contract so the fetched `file-kinds.yaml` names `drg-fragment`; `validate_pack_schemas.py` then
   fetches `drg-fragment.schema.json` with no change of its own. Rename the kind wherever a doc or test names it.
3. Rename the aggregator pack named `built-in` to `general-purpose` (DC-22, the Operator's ruling; Decision Moment
   `01MACX4H4SB403CPXH94TC7Z26`, refined on 22 December, `01MAG3W4CWZK3FY7PE05H5XW1R`). Keep its `pack_id`. Charter's own example pack no longer shares
   the name or the synthetic id: it is `baseline`, `01MAFKF3P1FPM2JN46QW7EB9SE`.
4. Retire the cross-pack house rule "an id re-declared by a pack of another level". The service's bare-redefinition
   refusal (a1) replaces it.
5. Drop the level comparisons and level-based selections in `charter_service_check.py` (`:16-21`, `:430-450`, `:545`).
   `OfferingPack.level` still mirrors the label, but nothing should be selected by it.
6. Rewrite the tier docs so that `pack_level` is a display label and "the foundation packs" are ordinary packs:
   `overview.md`, `contracts/index.md`, the glossary's "Pack tier", `organisations/index.md`, `compose-packs.md`,
   `author-a-charter-pack.md`, `packs/index.md`, `validate-a-pack.md`.
7. Make `pack_level` optional in `scripts/release/registration_index.py` (`:49` requires it, `:123` reads it with
   `data["pack_level"]`): read it with `data.get("pack_level")` and leave `level` out of the index entry when the
   pack declares none, or drop `level` from the index, since nothing should select by it.
8. Retire the warning paths of `prompt_slot_not_empty`, which a 2.0 descriptor never reaches:
   `tests/ci/test_charter_pack_doctor.py:227-238` and `:1399-1427`, `tests/ci/test_charter_service_check.py:247-250`,
   and the "warning under a descriptor with no `schema_version`" sentences of `docs/guides/validate-a-pack.md:355`
   and `:450`. The violation stays.
9. If a pack ever needs to replace an artifact of a pack it builds on, the route is a descriptor entry, registered with
   the whole pack: `overrides: [{artifact, replaces: <pack_id>, version: "<that pack's pack_version>"}]` (or
   `{preset, replaces, version}` for a preset, `{artifact, member, version}` to settle a contest). Later edits of the
   replacing copy stay per artifact. No pack does this today.

## Order (design §14.6)

1. Prepare S4 green against the S2 pull-request head (`charter-track` supports `pull/<n>/head`).
2. Charter merges S2 and tags `<charter-tag>`.
3. Open Packs merges and releases S4 right after the tag; bump `charter.lock` by hand.
4. Charter's release notes name the minimum Open Packs release.
5. Deployments upgrade the service and register the S4 packs, dependencies first.

Open Packs cannot move first: its pinned schema's `schema_version` const is `"1.0"`.

## Evidence already in hand

The interim validation of a scratch 2.0 move (Open Packs `op/operational-readiness-scoping`,
`kitty-ops/research/interim-validation-dev-build-2026-12-22.md`): 19 of 19 packs had 0 pack-doctor violations and
composed and registered against a development build of S2; invalid and planted packs were still refused. That is
corroboration, not qualification.

## Not to do

No compatibility layer, no tier, no release gate. Nothing in Open Packs should read `pack_level` for meaning.
