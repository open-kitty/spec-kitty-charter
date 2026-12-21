# Design: requirement kinds declared by the mission type

Mission `requirement-kinds-01MAAC7F` (charter #826, superseding #164; open-packs #443).

**Approved by the Operator on 2026-12-20, as drafted, including all eight decisions of §11** ("Approve design + §11",
given in a question dialog in the Custodian Lab dispatcher session and relayed by the dispatcher). The Architect
accepted ADR-0092 on 2026-12-20 (relayed).
Grounded in Charter `kitty/mission-requirement-kinds-01MAAC7F`, Core `75477148` (read only), Open Packs `7965ea64`
and Wayfinder `afaa9a3`.

## 1. Decision summary

- A mission type declares its requirement kinds in a new optional top-level field, `requirement_kinds` (carrier A).
  Each kind has exactly three members: `prefix`, `term` and `coverage`.
- `coverage` is the role (Q3), with three values: `gated`, `reported` and `untracked`. These are the three behaviours
  Core shows today. No other per-kind field is added.
- Absent means the type has no requirement kinds. Charter defines no default (Q2), and an empty list is refused.
- The ID format is stated once, in the packs contract README (Q4). The schema constrains only the prefix.
- Executable B (an asset-held check) is deferred. Checking a spec against the declaration stays Core's interpretation.
  C (a new supporting kind) is not needed.
- The research document-structure rule and Core's disagreeing readers are out of scope. Core keeps its interim
  `research` keying for that one rule until open-packs#412.
- Delivery is one small additive Charter release, then the Open Packs declarations, then Core's flip. Core adopts it in
  its 4.0 release work, sequenced after Saving Grace and not inside it ("This definetly should go into 4.0, just not block Saving Grace. Note that Saving Grace is not the 4.0 release work in itself. It is a large part of it, but not the entire release.", Operator, 2026-12-20, relayed).
- The decision is recorded in ADR-0092, which amends ADR-0044 and carries out ADR-0050 d26 and ADR-0053 d24.

## 2. The model

A requirement kind is **definition content of a Mission Type**. It says which kinds of requirement ID a Mission of the
type declares in its specification, and what each kind means for coverage.

- **Open Packs authors it**, in the mission-type file.
- **Charter establishes, validates and serves it**: it refuses an invalid declaration, resolves its terms, and serves
  it on the mission-type read.
- **Core interprets it**: it parses IDs, maps them to planned work, gates or reports coverage, and checks the
  substantive spec.

Grounds:

- Wayfinder ADR-0007 §1: Core's responsibility is "operational interpretation, execution and coordination". Authored
  definitions, and their establishment, are not Core's.
- ADR-0006 §1: "A component owns its technical contract. A domain responsibility owns the semantic meaning". Core owns
  its parser; the meaning of a kind is the definition's.
- INV-01: coordination holds no names of kinds of work; "Such names belong to whoever defines … a Mission Type".
  `_kinds_for("research")` is exactly such a name.
- INV-02: where a Mission Type is used, what applies "come[s] from that Mission Type, which Charter holds and offers".
- ADR-0050 d26 and ADR-0053 d24 (ruled 2026-11-02) put the kinds into the mission-type schema. This design carries
  them out.

```mermaid
flowchart LR
  OP["Open Packs<br/>authors requirement_kinds<br/>in *.mission-type.yaml"] -->|packs contract| CH["Charter<br/>validates, resolves terms,<br/>round-trips, serves"]
  CH -->|"MissionType read:<br/>requirementKinds"| CO["Core<br/>parses IDs, maps to work,<br/>gates / reports coverage"]
  OP -. "pack YAML, read directly<br/>(today's path)" .-> CO
```

## 3. The packs-contract shape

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
2. **Term resolution.** A bare `term:` resolves in the type's own pack. A bare term that resolves only in another pack is refused
   `pack_reference_unqualified`; a qualified term whose pack does not hold it is refused `pack_reference_artifact_missing`
   (or `pack_reference_pack_missing` when the pack is outside the closure); a bare term that resolves nowhere is accepted,
   never refused, and has no holder (no read reports it: the term mints no edge, as for an agent profile's references). This is the rule `see_also` and agent-profile references already follow
   (ADR-0053 decision 7, as amended 2026-11-03; `TermReferencesTest`). *Corrected 2026-12-20 at tasks: the first
   wording said an unresolved bare term was refused; the compose accepts it (no holder; no read reports it), and this design follows the existing rule
   rather than adding one.*

## 4. The charter-contract shape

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

## 5. Charter changes, at the design level

- **Domain.** Add a value object `RequirementKind(prefix, term, coverage)` in `missions/domain`, with `Coverage` as an
  enum. `MissionType` gets `List<RequirementKind> requirementKinds()`, empty when absent, and guards prefix
  uniqueness at construction (`KEY_RULES`-style, as for expected-artifact keys).
- **Reader, writer and binding.** `MissionTypeYaml`, `MissionTypeDso` and `MissionTypeBinding` read and write
  `requirement_kinds`. The writer omits the field when the list is empty, so absent round-trips as absent.
  `MissionBodies` (missions-edge) answers `requirementKinds`.
- **Round trip (PROJECT_002).** The field is compared like every other member, with no exclusion. The whole-pack round
  trip over the example packs covers it once the examples declare it.
- **Term validation.** `MissionType` overrides `writtenReferences()` to return its kinds' terms. The compose's
  reference check then judges them by the rules in §3, and no new checker is needed.
- **ADR-0064 decision 11 table: one new row.**
  - *Recommended: plain data judged as a reference.* The row reads: "mission-type requirement-kind `term`: the kind's
    defining vocabulary; judged as a reference (`writtenReferences`), mints no edge". This is the agent-profile
    precedent (amendment 2026-11-26).
  - *Rejected: a derived `vocabulary` relation*, as `see_also` has. No consumer needs the edge: Core does not read the
    URN (§8, item 8). Deriving it would also make the activation cascade carry glossary contexts behind every mission
    type, a behaviour change with nothing that asks for it.
- **Example packs and fixtures, in the canonical shape only.**
  - `example-packs/built-in/missions/software-dev` declares FR, NFR, C and SC.
  - Its glossary `spec-kitty-core.glossary.yaml` gains `functional-requirement`, `non-functional-requirement` and
    `constraint`, and its `requirement-id` definition becomes generic: it names no kinds and points to the mission
    type's declaration.
  - The round-trip research fixture declares DR, AR and QR.
  - `contracts/charter/examples/Artifact.mission-type.yaml` and the `mission-types.feature` and
    `effective-mission-types.feature` scenarios carry `requirementKinds`, one of them `[]`.
  - Planted refusals under `testFixtures/resources/planted/`: a duplicate prefix, a malformed prefix (`fr`), an
    unqualified cross-pack term, and an empty list, all refused; and an unresolved bare term, which is accepted, not
    refused, and has no holder (§3 rule 2). These are the only non-canonical shapes, as
    error-handling tests.
- `packs/qa` is synced from Open Packs; its declaration arrives with an `openPacksRef` bump.

## 6. Alternatives considered

**B as executable code (an asset holds the check).** Rejected for now. It needs four things that do not exist:

1. an asset runner (core #2599; core #8379, which absorbed charter #340);
2. a trust decision for pack code (charter #157; wayfinder#106, still an open question at `afaa9a3`);
3. a place to attach a guard to a mission type (ADR-0089, accepted but not built);
4. a sandbox.

ADR-0054 d7 makes asset guards fail closed and refuses them from untrusted packs. Adopting B now would either block
research missions or put pack code on Core's path ahead of the trust decision. B also has the responsibilities the wrong
way round: checking a spec against the declaration is interpretation (ADR-0007 §1). A pack script would duplicate
Core's parser, and the two would disagree, as Core's own readers already do.

**B as data (a declared check on a template or asset).** Templates and assets are opaque bytes with no schema (ADR-0040
d3), so a declared check would live on the referring kind: more fields on A, which no consumer needs.

**C (a new supporting artifact kind).** No evidence calls for it. Every per-kind behaviour Core has reduces to a prefix
plus a coverage value. A separate file is what the #164 re-scope dropped, and what Core's dead `requirement-kinds.yaml`
seam shows going wrong (§8, item 7).

**A `must_map_to_wp` boolean.** Rejected, for two reasons. It cannot tell `reported` (SC) from `untracked` (NFR, C), and
Core treats those differently. It also names one mechanism, Work Packages, which ADR-0089 makes optional per type.
`coverage` states the intent and leaves the mechanism to Core.

**Absent means the base four.** Refused by Q2. A default would also be exactly the kind of type-blind knowledge INV-01
excludes.

## 7. Out of scope, and where each item goes

| Item | Where it goes |
|---|---|
| The research document-structure rule: the "Research Question & Scope" section, `**Scope**:`, the "Primary Research Question" and "In Scope" labels, and the "Research Requirements" section diffed against the template (`_substantive.py:203-237`) | open-packs#412. Later, possibly a spec-structure declaration modelled on Core's `plan-field-declaration.yaml`, which Core interprets. Until then it is Core's one remaining `research` keying. |
| Core's disagreeing readers (FR-only at `runtime_bridge_guards.py:317` and `tasks_map_requirements.py:384`, even for research) | Core's call. The declaration states intent; adopting the gated set (§8, item 4) resolves the disagreement. |
| The four declared shapes (table cell, heading, list item, bold lead) | Core's parser. They describe recognition, not the definition. |
| NFR "measurable threshold", SC "technology-agnostic", delivery labels | Template guidance in Open Packs. Core does not enforce them. |

## 8. What Core's adoption needs

**Core is not changed by this Mission.** At `75477148`, Core's adoption needs the following:

1. `requirement_mapping/grammar.py:68-89`: the closed `Kind` literal and `_kinds_for` become the declared prefixes.
   The regex builder stays Core's, parameterised by those prefixes.
2. `requirement_mapping/__init__.py:517-525`: `_KIND_TO_BUCKET` is keyed by `coverage`. Bucket names are Core's
   presentation.
3. `cli/commands/agent/mission_finalize_validation.py:81-83, :720`: the gated set is the union of `gated` kinds, and the
   success-criteria report covers `reported` kinds.
4. `runtime/next/runtime_bridge_guards.py:317` and `cli/commands/agent/tasks_map_requirements.py:384`: use the gated
   set. `tasks_map_requirements.py:85`'s hint text, which hard-codes "FR, NFR, C or SC", names the declared prefixes.
5. `missions/_substantive.py:954`: the kind part becomes "at least one substantive declaration per `gated` kind", when
   `requires_substantive_spec`. That reproduces FR for software-dev and DR, AR and QR for research. The research
   section rule stays Core's interim (§7).
6. Absent is none: a type with no kinds skips requirement mapping, including the missing-refs check, and never falls
   back to a built-in set.
7. Retire the dead second model: `charter/offering/missions/requirement_kinds.py` (its `_DEFAULT_KINDS` sets
   `must_map_to_wp` True for NFR and SC, against finalize), `charter/activation/manifest_loader.py:360-410`
   (`load_requirement_kinds`), `charter/activation/org_requirement_kinds.py`, their test
   `tests/charter/activation/test_load_requirement_kinds.py`, and the `dead_symbol_allowlist.yaml` entries. Only tests
   call this code. It contradicts Q2, Q3 and the #164 re-scope, and it is deleted, not kept as a second reader.
8. The source: `runtime/next/mission_definition.py` adds `requirement_kinds` to `MissionDefinition` (Core reads pack
   YAML directly). After the cutover, it reads `requirementKinds` through the generated client. Core needs the prefix
   and coverage, not the term URN.

## 9. Delivery sequence and timing

1. **The Charter release.** This is the smallest release: packs contract `0.1.0-rc.4`, charter contract `0.2.0-rc.7` and
   service `0.1.0-rc.7`, cut together. The service release is needed because its closed packs schema would refuse an
   Open Packs pack that declares kinds. Nothing else gates the release, so it can ship within days of approval. Note
   that packs `0.1.0-SNAPSHOT` already carries #807's `### Breaking` skill change, which rc.4 releases too.
2. **Open Packs declarations**, after it bumps its `charter.lock` pin to the rc.7 service and pins packs contract
   `0.1.0-rc.4`:

   | Type (pack) | Declares |
   |---|---|
   | software-dev (foundation) | FR gated, NFR untracked, C untracked, SC reported |
   | research (foundation) | DR, AR and QR, all gated |
   | documentation (writing) | Open Packs' choice. Its template uses FR and SC; the terms are qualified `foundation::term:…` |
   | qa (qa), cave-dev (cave-kitty) | Open Packs' choice. With no declaration, Core skips requirement mapping for them after the flip. |
   | plan (foundation) | Nothing |

   The foundation glossary gains six terms: `functional-requirement`, `non-functional-requirement`, `constraint`,
   `data-collection-requirement`, `analysis-requirement` and `quality-requirement`. `success-criterion` exists already.
   `requirement-id` becomes generic. Core's reader before its flip is unaffected: `mission_definition.py:294-308` reads
   named keys and ignores the new one.
3. **Core's flip** (§8), in Core's 4.0 release work after Saving Grace ("This definetly should go into 4.0, just not block Saving Grace. Note that Saving Grace is not the 4.0 release work in itself. It is a large part of it, but not the entire release.", Operator, 2026-12-20, relayed). Until Core flips, it keeps its interim
   keying. (Charter bumps `openPacksRef` after step 2.)

## 10. Records

- **ADR-0092: "A mission type declares its requirement kinds".** Its decisions, in brief:
  1. Top-level `requirement_kinds`, amending ADR-0044's closed shape.
  2. A kind is `prefix`, `term` and `coverage`, all required. `coverage` is the role, with the values `gated`,
     `reported` and `untracked`.
  3. Absent means none, with no default (the ADR-0089 d2 wording). An empty list is refused.
  4. One ID format, stated once in the packs README.
  5. Unique prefix, and term resolution as a reference.
  6. The ADR-0064 d11 row.
  7. Checking a spec stays Core's interpretation, and executable B is deferred until #157, core #8379 (formerly #340) and an ADR-0089
     attachment exist.
  8. The research section rule is not kind content.

  The ADR carries out ADR-0050 d26 and ADR-0053 d24, and supersedes the #164 re-scope's `must_map_to_wp`. ADR-0044
  and ADR-0064 get amendment notes.
- **Changelog fragments:**
  - `contracts/charter/changes/<date>-requirement-kinds.md` (`### Added`, with the consumer note in §4);
  - a `### Added` line in `contracts/packs/CHANGELOG.md`;
  - a `docs/changelog/` entry for the release.
- **Docs:**
  - `contracts/packs/README.md`: the "Requirement IDs" section, and `requirement_kinds` where the mission-type schema
    is described;
  - `docs/guides/compose-packs.md`: a bullet on declaring kinds;
  - `docs/conformance/divergence-register.md`: one entry, "Core keys kinds by type id until its flip".

## 11. Decisions for the Operator

1. **`coverage` with `gated | reported | untracked`** as the role, in place of `role` or `must_map_to_wp`. `role`
   already means an actor role on steps (`mission-type.schema.json:27-35`).
2. **B deferred**, both executable and data, with no asset or guard now.
3. **Research declares DR, AR and QR only**, as its template does. After Core's flip, an FR or SC ID in a research spec
   is an undeclared kind (Core admits one today).
4. **The research section rule is out of scope** (open-packs#412). Core keeps that one `research` keying.
5. **ADR-0064 d11: the term is plain data judged as a reference, with no derived `vocabulary` edge.**
6. **No extra substantive-spec field.** Core derives "one substantive ID per `gated` kind".
7. **`requirementKinds` is a required, possibly empty member on the charter read, classed as Added** (the rc.5
   precedent), with the consumer note.
8. **The kinds for documentation, qa and cave-dev are Open Packs' choice**, not set by this design.

## 12. Risks and open questions

- **`gated` assumes planned work exists.** ADR-0089's lifecycle is not built, so Charter cannot cross-check that a type
  with gated kinds divides its work into Work Packages. This is noted, not solved.
- **Behaviour change at the flip.** Types that declare less than Core admits today (research, possibly documentation,
  qa and plan) will refuse or skip IDs they used to accept. Open Packs should check existing missions before Core
  flips.
- **The research section rule remains type-keyed** until #412, so INV-01 is not fully met by this Mission.
- **Order dependency.** If Open Packs declares before a service that reads the field is deployed, Charter refuses
  those packs. Step 1 must ship first.
