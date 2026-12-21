# Contract fragments (design §4 and §5, as drafted at the plan point)

These assume design §11's recommendations. A fragment marked with a DC changes with that call's answer.

## Packs contract: `pack-descriptor.schema.json`

`schema_version` (DC-12):

```json
"schema_version": {
  "const": "2.0",
  "title": "Schema Version",
  "type": "string",
  "description": "The descriptor shape's version, \"2.0\": overrides entries are replacements or settlements, each naming a pack and the version it was authored against, and depends_on needs no pack_level (ADR-0094). It also switches on ADR-0066's empty-prompt-slot check. A descriptor of another version is refused."
}
```

The `depends_on` item gains `authored_against` (DC-4 (b)):

```json
"authored_against": {
  "$ref": "#/$defs/VersionLabel",
  "title": "Authored Against",
  "description": "The pack_version of the depended-on pack that this pack was authored against (Q8). Kept as written; the selected version and the range are separate facts."
}
```

with `"required": ["pack_id", "range", "authored_against"]`.

The `overrides` item: the two forms of design §4 (`oneOf` Replacement and Settlement). The new definition:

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

`pack_level`'s description becomes: "An optional label of where storage places the pack (built-in, org or project). It
decides nothing in composition: not precedence, not who may depend on whom (ADR-0094)."

## Charter contract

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
replaces each copy below it by an explicit replacement entry (ADR-0094; ADR-0059 D3 for the grain). There is one record
per replaced version. A version a settlement displaced has no record; the winner's provenance shows it."

`CharterRefusalCode.yaml`:

- `pack_level_violation` is removed from the enum, from the compose-refusal list and from `x-refusal`.
- `pack_sibling_conflict` reads: "Two or more holders of an artifact or preset id that none builds on all of, with no
  valid settlement; a holder that redefines an artifact of a pack it builds on without a replacement entry; an invalid
  replacement or settlement entry; or two settlers that neither builds on the other (ADR-0094)."
- The `artifact_required` floor text: "The requirement is the union of the must-have items of every copy in the closure
  of each preset the activation applied."

`ActivationConfig.yaml` (DC-2 (a)):

```yaml
  presets:
    type: array
    uniqueItems: true
    items:
      type: string
      minLength: 1
    description: >-
      The presets the activation applied, by id; their copies' must-have items are its required floor (ADR-0094).
      Applying a preset adds its id; a create or replace may set the list. Absent means none applied. Canonical form:
      deduplicated and sorted by code point; an empty list is left out.
```

## Changelog fragments

`contracts/charter/changes/<date>-composition-without-levels.md`:

```markdown
### Breaking

- Packs compose by dependency, not by level (ADR-0094). The holder that builds on every other holder of an id wins;
  holders none of which builds on all others are refused `pack_sibling_conflict` unless a pack that builds on all of
  them settles it; a redefinition of an id held by a pack it builds on needs an explicit replacement entry. A closure in
  which a pack replaced another's artifact without depending on it, or redefined an id without an entry, is now
  refused. `LayerOverrideSide.level` is removed. `pack_level_violation` is no longer raised. The required floor is the
  union of every copy of the presets an activation applied, recorded in `ActivationConfig.presets`; a preset not
  applied requires nothing. Consumers: regenerate the client; re-apply the presets an activation relies on.
```

`contracts/packs/CHANGELOG.md`, under `0.1.0-SNAPSHOT`, `### Breaking`:

- "`pack-descriptor.schema.json` is version `2.0`. An `overrides` entry is a replacement (`artifact`, `replaces`,
  `version`) or a settlement (`artifact`, `member`, `version`). Each `depends_on` entry carries `authored_against`.
  `pack_level` is no longer required with `depends_on`. A 1.0 descriptor is refused."
