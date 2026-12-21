# Contract fragments (design §4 and §5, as drafted at the plan point)

These carry out the rulings of 2026-12-21 (DC-2, DC-5, DC-6, DC-7, DC-14) and Charter's recommended calls (design §11). A fragment marked with a DC changes with that call's answer.

## Packs contract: `pack-descriptor.schema.json`

`schema_version` becomes required, with the const `"2.0"` (DC-12, Decided): `"required": ["schema_version", "pack_id",
"name", "pack_version"]`. Its description: "The descriptor shape's version, \"2.0\": overrides entries are replacements,
preset replacements or settlements; pack_level is a free label (ADR-0095). A descriptor of another version, or none, is
refused." A replace over a stored pre-2.0 pack reads only its raw `pack_id`, `name` and `pack_version` (DC-24). `depends_on` is unchanged (DC-4 (a)); S3 decides any further
authored-against versions.

The `overrides` item: the three forms of design §4 (`oneOf` Replacement, Preset replacement and Settlement). The preset
replacement form is `{preset, replaces, version}` (DC-7, DC-17). The new definition:

```json
"VersionLabel": {
  "title": "VersionLabel",
  "type": "string",
  "minLength": 1,
  "description": "A pack_version as written; checked as a PEP 440 version on read."
}
```

Removed:

- the `allOf` that requires `pack_level` when `depends_on` is non-empty;
- "A pack that declares a dependency must also declare pack_level";
- the "Until #358 … Until #357 …" sentences.

`pack_level` becomes an optional free-text label (DC-20, DC-3 (b)), and its conditional requirement with `depends_on`
goes:

```json
"pack_level": {
  "title": "Pack Level",
  "type": "string",
  "minLength": 1,
  "maxLength": 64,
  "pattern": "^[^\\n]*$",
  "description": "An optional, free-text label for display, like a pack's description. It decides nothing: not composition, precedence, placement, registration, access or integrity (ADR-0095). Any single-line text is accepted; built-in, org and project carry no meaning."
}
```

The file kind `org-fragment` becomes `drg-fragment` (DC-21, Decided): `drg-fragment.schema.json`, `file-kinds.yaml`,
the classifier case, and descriptions without "organisation-tier".

## Charter contract

`PackLevel.yaml` is removed, with its `_index.yaml` entry and the `level` member of 16 of the 17 schemas that `$ref`
it. `OfferingPack.level` stays as an optional string (DC-23 (a)):

```yaml
  level:
    type: string
    minLength: 1
    description: >-
      The pack's own pack_level label, as its pack.yaml writes it; absent when it declares none. A display label only:
      it decides nothing (ADR-0095).
```

The closure tag becomes `charter-closure/v2`, over the configured ids and the packs' fingerprints (DC-25). `pack_level_mismatch` (in `CharterRefusalCode`) and `pack_level_missing` (in `DiagnosticCode`) are removed.
`PackRegistration.level` is removed (S1's DC2 as answered); 25 examples lose their `level` members.

`examples/EffectiveGraph.layer-override.yaml` (`:35`, `:38`) loses its `level` members.

`LayerOverrideSide.yaml`:

```yaml
title: LayerOverrideSide
description: >-
  One version of an artifact in a replacement: the configured identifier of the pack that holds it.
type: object
additionalProperties: false
required:
- packId
properties:
  packId:
    type: string
    minLength: 1
    description: The configured identifier of the pack that holds this version.
```

`LayerOverride.yaml`, description: "One version of an artifact that the winner replaced whole: the artifact, the version
in force (winner) and the version it replaced (loser). The winner is the holder that builds on every other holder, and it
replaces each copy below it by an explicit replacement entry (ADR-0095; ADR-0059 D3 for the grain). There is one record
per replaced version. A version a settlement displaced has no record; the winner's provenance shows it."

`CharterRefusalCode.yaml`:

- `pack_level_violation` is removed from the enum, from the compose-refusal list and from `x-refusal`.
- `pack_sibling_conflict` reads: "Two or more holders of an artifact or preset id, or changers of an artifact, that none
  builds on all of, with no counting settlement; a holder that redefines an artifact or a preset of a pack it builds on
  without a replacement entry; a structurally invalid entry (DC-16); or unordered settlers that do not agree on the
  member (ADR-0095)."
- The `artifact_required` floor text: "The requirement is the union of the must-have items of every copy in the closure
  of each governing preset" (DC-2).

`ActivationConfig.yaml` gains no member (DC-2, Decided: every governing copy in the closure binds). Only the
description of `packs` drops "two packs of one level".

## Changelog fragments

`contracts/charter/changes/<date>-composition-without-levels.md`:

```markdown
### Breaking

- Packs compose by dependency, not by level (ADR-0095). The holder that builds on every other holder of an id wins;
  holders none of which builds on all others are refused `pack_sibling_conflict` unless a pack that builds on all of
  them settles it; a redefinition of an id held by a pack it builds on needs an explicit replacement entry. A closure in
  which a pack replaced another's artifact without depending on it, or redefined an id without an entry, is now
  refused, and a dependency cycle is reported before any contest. The pack level is retired as a concept: `PackLevel` is
  removed, the per-artifact reads lose `level`, `OfferingPack.level` is an optional display label, and
  `pack_level_violation`, `pack_level_mismatch` and `pack_level_missing` are gone. Closure reads carry the tag
  `charter-closure/v2`. `LayerOverrideSide.level` is removed.
  `pack_level_violation` is no longer raised. The required floor is the union of every governing preset copy of the
  closure, so a dependent's copy no longer drops its parent's must-have items, and a dependent's copy of a preset
  needs a preset replacement entry. Unordered settlers that agree on the member pass. Environment marks name
  overriders in dependency order, then URN. Consumers: regenerate the client.
```

`contracts/packs/CHANGELOG.md`, under `0.1.0-SNAPSHOT`, `### Breaking`:

- "An `overrides` entry in `pack-descriptor.schema.json` is a replacement (`artifact`, `replaces`, `version`), a preset
  replacement (`preset`, `replaces`, `version`) or a settlement (`artifact`, `member`, `version`); the old
  `{artifact, member}` entry is refused. `schema_version` is required and is `2.0`: every earlier descriptor is
  refused. The file kind `org-fragment` is now `drg-fragment`. `pack_level` is an optional free-text display label
  (at most 64 characters) that decides nothing, no longer required with `depends_on`."

The charter fragment's `### Breaking` entry adds the consequence:

- "After upgrading the service, every stored pack must be re-registered at schema_version 2.0 (at a newer
  pack_version), dependencies first, or re-placed by its operator if it sits in a read-only location, before any
  closure holding it is read. Until then such closures answer pack_unreadable, and the detail names the remedy. Open
  Packs' minimum release for this service is named in the release notes."
