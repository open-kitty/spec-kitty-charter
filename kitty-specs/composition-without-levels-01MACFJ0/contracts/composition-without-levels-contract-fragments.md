# Contract fragments (design §4 and §5, as drafted at the plan point)

These carry out the rulings of 2026-12-21 (DC-2, DC-5, DC-6, DC-7, DC-14) and Charter's recommended calls (design §11). A fragment marked with a DC changes with that call's answer.

## Packs contract: `pack-descriptor.schema.json`

`schema_version` is unchanged (DC-12 (b)). An old `overrides` entry (`{artifact, member}`, with no `version`) is
refused by the closed schema, versioned or not. `depends_on` is unchanged (DC-4 (a)); S3 decides any further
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

`pack_level`'s description becomes: "An optional label of where storage places the pack (built-in, org or project):
the configuration root serves the pack at this level (org when absent), and a replace keeps it. It decides nothing in
composition: not precedence, not who may depend on whom (ADR-0094)." The `pack_level_missing` sentence goes.

## Charter contract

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
replaces each copy below it by an explicit replacement entry (ADR-0094; ADR-0059 D3 for the grain). There is one record
per replaced version. A version a settlement displaced has no record; the winner's provenance shows it."

`CharterRefusalCode.yaml`:

- `pack_level_violation` is removed from the enum, from the compose-refusal list and from `x-refusal`.
- `pack_sibling_conflict` reads: "Two or more holders of an artifact or preset id, or changers of an artifact, that none
  builds on all of, with no counting settlement; a holder that redefines an artifact or a preset of a pack it builds on
  without a replacement entry; a structurally invalid entry (DC-16); or unordered settlers that do not agree on the
  member (ADR-0094)."
- The `artifact_required` floor text: "The requirement is the union of the must-have items of every copy in the closure
  of each governing preset" (DC-2).

`ActivationConfig.yaml` gains no member (DC-2, Decided: every governing copy in the closure binds). Only the
description of `packs` drops "two packs of one level".

## Changelog fragments

`contracts/charter/changes/<date>-composition-without-levels.md`:

```markdown
### Breaking

- Packs compose by dependency, not by level (ADR-0094). The holder that builds on every other holder of an id wins;
  holders none of which builds on all others are refused `pack_sibling_conflict` unless a pack that builds on all of
  them settles it; a redefinition of an id held by a pack it builds on needs an explicit replacement entry. A closure in
  which a pack replaced another's artifact without depending on it, or redefined an id without an entry, is now
  refused, and a dependency cycle is reported before any contest. `LayerOverrideSide.level` is removed.
  `pack_level_violation` is no longer raised. The required floor is the union of every governing preset copy of the
  closure, so a dependent's copy no longer drops its parent's must-have items, and a dependent's copy of a preset
  needs a preset replacement entry. Unordered settlers that agree on the member pass. Environment marks name
  overriders in dependency order, then URN. Consumers: regenerate the client.
```

`contracts/packs/CHANGELOG.md`, under `0.1.0-SNAPSHOT`, `### Breaking`:

- "An `overrides` entry in `pack-descriptor.schema.json` is a replacement (`artifact`, `replaces`, `version`), a preset
  replacement (`preset`, `replaces`, `version`) or a settlement (`artifact`, `member`, `version`); the old
  `{artifact, member}` entry is refused. `pack_level` is no
  longer required with `depends_on`; it is a placement label, and `pack_level_missing` is no longer reported."
