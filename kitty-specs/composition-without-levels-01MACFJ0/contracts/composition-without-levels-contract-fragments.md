# Contract fragments (design §4 and §5, as drafted at the plan point)

These assume design §11's recommendations (revised after the independent reviews). A fragment marked with a DC changes with that call's answer.

## Packs contract: `pack-descriptor.schema.json`

`schema_version` is unchanged (DC-12 (b)). An old `overrides` entry (`{artifact, member}`, with no `version`) is
refused by the closed schema, versioned or not. `depends_on` is unchanged (DC-4 (a)); S3 decides any further
authored-against versions.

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
  builds on all of, with no counting settlement; a holder that redefines an artifact of a pack it builds on without a
  replacement entry; a structurally invalid replacement or settlement entry (DC-16); or two settlers that neither
  builds on the other (ADR-0094)."
- The `artifact_required` floor text: "The requirement is the union of the must-have items of every copy in the closure
  of each governing preset" (DC-2 (b)); under (a), "of each preset the activation applied".

`ActivationConfig.yaml`, **only if DC-2 (a) is chosen** (the recommendation is (b), which changes nothing here):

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
  refused, and a dependency cycle is reported before any contest. `LayerOverrideSide.level` is removed.
  `pack_level_violation` is no longer raised. The required floor is the union of every governing preset copy of the
  closure, so a dependent's copy no longer drops its parent's must-have items. Consumers: regenerate the client.
```

`contracts/packs/CHANGELOG.md`, under `0.1.0-SNAPSHOT`, `### Breaking`:

- "An `overrides` entry in `pack-descriptor.schema.json` is a replacement (`artifact`, `replaces`, `version`) or a
  settlement (`artifact`, `member`, `version`); the old `{artifact, member}` entry is refused. `pack_level` is no
  longer required with `depends_on`; it is a placement label, and `pack_level_missing` is no longer reported."
