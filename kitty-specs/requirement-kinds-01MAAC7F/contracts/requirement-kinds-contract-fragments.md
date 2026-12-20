# Contract fragments (from the approved design, §3–§4)

## The packs-contract shape

Add to `contracts/packs/schemas/mission-type.schema.json`, under `properties` (beside `requires_substantive_spec`):

```json
"requirement_kinds": {
  "title": "Requirement Kinds",
  "description": "The kinds of requirement ID a Mission of this type declares in its specification, in authored order. Absent means the type has none, never 'use a default'; an empty list is refused: omit the field. Each prefix appears once (a domain rule). The ID format is the packs contract's (README, 'Requirement IDs').",
  "type": "array",
  "minItems": 1,
  "items": { "$ref": "#/$defs/RequirementKind" }
}
```

And under `$defs`:

```json
"RequirementKind": {
  "title": "RequirementKind",
  "description": "One kind of requirement ID: its prefix, the glossary term that defines it, and what coverage of its IDs means.",
  "type": "object",
  "additionalProperties": false,
  "properties": {
    "prefix": {
      "title": "Prefix",
      "type": "string",
      "pattern": "^[A-Z]{1,8}$",
      "description": "The kind's prefix in an ID, upper case, unique within the mission type."
    },
    "term": {
      "title": "Term",
      "type": "string",
      "pattern": "^(?!.*\\n)([a-z0-9]+(-[a-z0-9]+)*::)?term:(?=[a-z0-9-]{1,64}/)[a-z][a-z0-9]*(-[a-z0-9]+)*/(?=[a-z0-9-]{1,64}$)[a-z][a-z0-9]*(-[a-z0-9]+)*$",
      "description": "The glossary term that defines the kind: term:<context>/<term>, or <pack>::term:<context>/<term> for a term another pack holds."
    },
    "coverage": {
      "title": "Coverage",
      "enum": ["gated", "reported", "untracked"],
      "description": "gated: every ID of the kind must map to planned work, or planning does not finalize. reported: its coverage is reported, never blocks. untracked: declared and citable; its coverage is neither checked nor reported."
    }
  },
  "required": ["prefix", "term", "coverage"]
}
```

The term pattern is the one `glossary.schema.json` uses for `see_also` (its line 88).

**`coverage`:**

| Value | Meaning | Today in Core |
|---|---|---|
| `gated` | Every declared ID must map to planned work; an unmapped one blocks finalization. | FR (software-dev); DR, AR, QR (research): `mission_finalize_validation.py:81-83, :720` |
| `reported` | Coverage is reported and never blocks. | SC: the `success_criteria_coverage` diagnostic |
| `untracked` | Declared and citable only. | NFR, C |

**Examples.** Software-dev:

```yaml
requirement_kinds:
  - { prefix: FR,  term: term:spec-kitty-core/functional-requirement,     coverage: gated }
  - { prefix: NFR, term: term:spec-kitty-core/non-functional-requirement, coverage: untracked }
  - { prefix: C,   term: term:spec-kitty-core/constraint,                 coverage: untracked }
  - { prefix: SC,  term: term:spec-kitty-core/success-criterion,          coverage: reported }
```

Research:

```yaml
requirement_kinds:
  - { prefix: DR, term: term:spec-kitty-core/data-collection-requirement, coverage: gated }
  - { prefix: AR, term: term:spec-kitty-core/analysis-requirement,        coverage: gated }
  - { prefix: QR, term: term:spec-kitty-core/quality-requirement,         coverage: gated }
```

**What research uses today.** Open Packs' `research-spec-template.md` declares IDs only under "Research Requirements":
DR-, AR- and QR-. Its "Success Criteria" are unnumbered bullets, so research uses no SC, and no FR, NFR or C. Core
admits all seven kinds for research (`grammar.py:80-83` adds DR, AR and QR to the base four), but only DR, AR and QR are
gated or required at finalize (`mission_finalize_validation.py:81-83`) and in the substantive check
(`_substantive.py:203-237`). The research declaration is therefore DR, AR and QR only. Decision 3 in §11 confirms it.

**README section "Requirement IDs"** (new, in `contracts/packs/README.md`):

> A requirement ID names one requirement a Mission's specification declares. Its form is
> `[<mission-slug>#]<PREFIX>-<digits>[<suffix>]`: an optional qualifier naming the Mission that owns the ID, a prefix
> the mission type declares in `requirement_kinds`, a hyphen, one or more digits, and an optional single lower-case
> letter for a sub-requirement. The digits are kept as written, so width is part of the ID (`FR-001` is not `FR-1`). A
> qualified ID cites another Mission's requirement and is never counted as this Mission's own. A mission type that
> declares no kinds has no requirement IDs. The format is the same for every kind and every mission type; how a client
> recognises IDs in a document is the client's.

**Domain rules** (not expressible in JSON Schema):

1. **Unique prefix.** A repeated prefix is refused like a schema error, reported as `uniqueItems` at
   `/requirement_kinds/<n>/prefix` (the ADR-0067 precedent for principle names). The upper-case-only pattern makes
   uniqueness sound for Core's case-insensitive matching.
2. **Term resolution.** A bare `term:` resolves in the mission type's own pack. A bare term that resolves only in another
   pack is refused `pack_reference_unqualified`; a qualified term whose pack does not hold it is refused
   `pack_reference_artifact_missing` (or `pack_reference_pack_missing` outside the closure); a bare term that resolves
   nowhere is accepted, never refused; it has no holder. This is the rule `see_also` and agent-profile references already follow (ADR-0053
   decision 7).

## The charter-contract shape

`contracts/charter/schemas/MissionType.yaml` gains a **required** member, listed after `expectedOutputArtifacts`:

```yaml
  requirementKinds:
    type: array
    description: >-
      The requirement kinds the mission type declares, in stored order; empty when it declares none, which means its
      Missions have no requirement IDs, never a default set.
    items:
      $ref: RequirementKind.yaml
    x-source:
      path: service/missions/src/main/java/ai/speckitty/charter/missions/domain/MissionType.java
      symbol: MissionType.requirementKinds
```

A new `contracts/charter/schemas/RequirementKind.yaml`:

```yaml
title: RequirementKind
description: One requirement kind a mission type declares (mission-type.schema.json, RequirementKind).
type: object
additionalProperties: false
required: [prefix, term, coverage]
properties:
  prefix:
    type: string
    pattern: '^[A-Z]{1,8}$'
    description: The kind's prefix in a requirement ID, unique within the mission type.
  term:
    type: string
    description: The glossary term that defines the kind, as the file writes it (term:<context>/<term>, optionally pack-qualified).
  coverage:
    type: string
    enum: [gated, reported, untracked]
    description: What coverage of the kind's IDs means (mission-type.schema.json, RequirementKind.coverage).
x-source:
  path: service/missions/src/main/java/ai/speckitty/charter/missions/domain/RequirementKind.java
  symbol: RequirementKind
```

The effective read (`getEffectiveMissionType`) answers the layer-merge winner's list, whole, as for every other member.

**Changelog classification (ADR-0022).**

- Charter contract: a fragment under `contracts/charter/changes/`, `### Added`. This follows the rc.5 precedent, where
  `packsContractVersion` was a new required response member. Its consumer note: "A client generated from this
  contract refuses a MissionType answer without `requirementKinds`, so it needs a service of this release or later.
  Read an empty list as 'no requirement kinds', never as a cue to fall back to a built-in set."
- Packs contract: a line under `### Added` in `contracts/packs/CHANGELOG.md` `0.1.0-SNAPSHOT`. The field is optional,
  so every existing file stays valid (the `model_tier` and ADR-0067 precedents).
- "Absent means none" breaks Core's interim behaviour, not either contract, which never stated a default.

