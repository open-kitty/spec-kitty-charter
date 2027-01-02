---
title: Charter descriptor files
description: Every charter descriptor file — pack, manifest, graph fragment, pack document, preset and each artifact kind — with its purpose, key fields, file naming, location and CRG links.
doc_status: draft
updated: 2027-01-02T00:00:00Z
type: Architecture
kind: Reference
related:
  - architecture/logical-model
  - architecture/descriptor-schemas
  - architecture/resolution-model
  - adr/0012-pack-mutability-policy
  - adr/0048-pack-composition-and-the-named-packs-split
  - adr/0049-glossary-contexts-and-terms
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions
  - guides/compose-packs
  - adr/0052-procedures-tightened-and-anti-patterns-as-authored-artifacts
  - adr/0064-graph-documents-are-the-only-source-of-relationships
audience:
  - profile: pack-author
    guidance_text: Read this to find the file, fields and naming of each descriptor you author.
---

# Descriptors

A **descriptor** is a YAML file that declares one charter component. This page lists each
descriptor kind. The structural authority is the set of JSON Schemas in
[`contracts/packs/schemas/`](https://github.com/open-kitty/spec-kitty-charter/tree/main/contracts/packs/schemas),
canonical here, first imported from core's models ([ADR-0017](/adr/0017-pack-schemas-imported-as-canonical-json-schema/));
this page explains them and does not restate them. Where this page and a schema disagree about structure, the schema
wins. Core ([`open-kitty/spec-kitty`](https://github.com/open-kitty/spec-kitty)) stays the oracle for
governance content, and every deliberate difference is in the
[Divergence register](/conformance/divergence-register/). The concepts behind the files are in
[Logical model](/architecture/logical-model/); entity diagrams are in
[Descriptor schemas](/architecture/descriptor-schemas/), and the authored files and how they
nest are drawn in the pack write model below.
"Required" lists the fields the schema requires; "key fields" adds the ones most descriptors carry.

![Pack write model](diagrams/pack-write-model.svg)

> **Decided design:** the diagram draws the decided design of [ADR-0048](/adr/0048-pack-composition-and-the-named-packs-split/) to [ADR-0052](/adr/0052-procedures-tightened-and-anti-patterns-as-authored-artifacts/), and the code does not do all of it yet. Yellow «pending» classes and `[pending ADR-00xx OQn]` marks show open questions that no ruling has settled. Today's schemas are in `contracts/packs/schemas/`, with a page each under [Pack schemas](/architecture/pack-schemas/). [What the labels mean](/#status).

## Where descriptors live

The `built-in` root and the other `packs/` paths are paths in core, `open-kitty/spec-kitty`. The charter service
keeps every pack it serves in its own configuration root, `<charter.config-root>/packs/<pack>/`, one directory per pack,
whatever label its `pack.yaml` declares ([ADR-0038](/adr/0038-one-configuration-root-a-directory-per-domain/),
[ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/)); inside a pack the layout below holds. The table is where core finds its packs, by core's tiers, which the
service does not have: the service reads a pack's graph from its `*.graph.yaml` shards and its `drg/fragment.yaml`,
whichever it ships.

| Core tier | Root | Per-kind directory | Graph |
|---|---|---|---|
| `built-in` | `packs/built-in/` | `<plural>/` (for example `directives/`, `agent_profiles/`) | one `<kind>.graph.yaml` shard per node kind that has built-in nodes, at the pack root |
| `org` | the configured pack path | `<plural>/` | one `drg/fragment.yaml` |
| `project` | `.kittify/charter-packs/` | `directive/`, `tactic/`, `styleguide/`, `procedure/` (singular); every other kind plural | project fragment |

Where core configures each: `built-in` ships with Spec Kitty (source home moving to
`open-kitty/open-packs`, core ADR [`2026-08-16-2`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/3.x/2026-08-16-2-open-packs-is-source-of-truth-for-built-in-doctrine.md)) and uses sharded graph files plus a generated
`pack-manifest.yaml`; `org` packs are listed under `charter_packs.org.packs` in
`.kittify/config.yaml` (core's `packs/internal/` is an org pack that never ships to
consumers); the `project` pack sits under `.kittify/charter-packs/`.

The singular project directories for four kinds are a deliberate asymmetry, declared once in
core's `PROJECT_KIND_DIRS`. Core's built-in step contracts live under
core's `packs/built-in/missions/built_in_step_contracts/` (the kind is retired in the service, [ADR-0077](/adr/0077-kind-taxonomy-and-step-authority/)), and `template`
and `anti_pattern` have no built-in content directory of their own. "Content directory" means
the directory of a kind's layered repository; for example `packs/built-in/templates/` exists
but is not a content directory in this sense. Per-kind facts are in the
[Artifact kinds table](/architecture/logical-model/#artifact-kinds).

## Pack-level descriptors

### `pack.yaml` — pack descriptor

Authored, never machine-rewritten. Identifies the pack, its dependencies and its explicit overrides. It declares
`schema_version: "2.0"`; a descriptor of another version, or none, is refused with a named remedy ({A}, DC-12).

| Field | Meaning |
|---|---|
| `schema_version` | required, the const `"2.0"` |
| `pack_id` | ULID (26 characters, `^[0-9A-HJKMNP-TV-Z]{26}$`), the pack's stable identity; `parent_pack`, `depends_on[].pack_id`, `overrides[].replaces` and `overrides[].member` take the same shape |
| `pack_version` | a PEP 440 version of the pack content; required (open question 13; DIV-004) |
| `name` | human handle and the `<name>::` qualifier of a cross-pack reference, so it is a pack id: `^[a-z0-9]+(-[a-z0-9]+)*$`, at most 63 characters, lower-case letters and digits in hyphen-separated runs (#582) |
| `parent_pack` | parent pack, or `null` for a root pack; the pack builds on it, as on a dependency, for precedence and order |
| `pack_level` | optional; a free-text display label of at most 64 characters on one line, like the pack's description. It decides nothing: not composition, precedence, placement, registration, access or integrity; `built-in`, `org` and `project` carry no meaning. It is passed through as written and answered as `OfferingPack.level` (DC-3, DC-20, DC-23) |
| `requires_core` | optional; a PEP 440 range of supported core versions; a malformed value refuses the pack with `pack_unreadable` |
| `pack_drg` | optional; path to the graph fragment, usually `drg/fragment.yaml` |
| `depends_on` | optional; the packs this pack builds on, each a closed item `{pack_id, range}` where `pack_id` is a ULID and `range` is a PEP 440 specifier set ([ADR-0048](/adr/0048-pack-composition-and-the-named-packs-split/), [ADR-0053](/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions/) decision 4). A pack may depend on any pack; only a cycle is refused. The offering read resolves the compose and refuses a broken one; each refusal is in the table of [Compose packs](/guides/compose-packs/#read-a-refusal) |
| `overrides` | optional; the explicit overrides this pack declares ([ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/)), each a closed item of one of three forms, each with the `version` (a PEP 440 version) of the named pack it was authored against: a **replacement** `{artifact, replaces, version}`, this pack's own copy of `artifact` wholly replacing the copy of `replaces`, a pack it builds on; a **preset replacement** `{preset, replaces, version}`, the same for a preset's selection (both copies' must-have items stay on the floor); a **settlement** `{artifact, member, version}`, which contestant's copy is in force in a contest none of the holders builds on all of, counted only when this pack builds on every contestant and holds no copy. `(artifact, replaces)`, `(preset, replaces)` and `(artifact, member)` are each unique, and an artifact never carries both a replacement and a settlement; a second entry refuses the descriptor. How each is judged: [Compose packs](/guides/compose-packs/#replace-an-artifact-of-a-pack-you-build-on) |
| `fallback_profile` | optional; the profile-id (`^[a-z0-9][a-z0-9_-]*$`, 1 to 64 characters) of the agent profile the pack declares as its fallback, never `null` ([ADR-0068](/adr/0068-a-pack-declares-its-fallback-profile/)). A pack of the declaring pack's closure holds it, locked along the closure, with `role: generic` and no alt-roles; a breach refuses with `fallback_profile_unknown`, `fallback_profile_not_locked` or `fallback_profile_not_role_neutral` |

> **Accepted, partly built:** [ADR-0048](/adr/0048-pack-composition-and-the-named-packs-split/) adds `depends_on:
> [{pack_id, range}]` so packs compose into a graph, adds a ULID pattern
> to `pack_id` and `parent_pack`. The schema accepts `depends_on` and `overrides` now, and the dependency resolver is
> built: the offering read resolves one compose, dependencies first, and refuses a broken one instead of serving part
> of it ([Compose packs](/guides/compose-packs/) has the refusal table). The offering response exposes what a compose
> resolved: each pack's configured `packId`, its `descriptorPackId`, and its declared dependencies with the version
> that satisfied each. The pack pin of an activation waits for the reserved activation reads (#125, #359). The
> [pack write model](/architecture/descriptor-schemas/#pack-write-model) and the [configuration diagram](/architecture/descriptor-schemas/#pack-crg-and-charter-configuration) draw the decided shape.

**Planned** (provisional, [ADR-0012](/adr/0012-pack-mutability-policy/)): `pack.yaml` also
points to the pack's mutability policy file at the pack root, so a reader finds every
concern file from the main pack file, and a pack that has a policy file declares the minimum
core version that understands it. Older CLIs then refuse the pack instead of ignoring its
locks. Field names are fixed when the schema lands.

An explicit `null` is refused ("must be a string") for `schema_version`, `pack_id`, `pack_version`, `name` and
`pack_level`. `parent_pack`, `requires_core` and `pack_drg` accept `null`, as
well as a string. Only the fields the schema marks optional may be left out. The schema is
closed ([ADR-0036](/adr/0036-round-trip-fidelity-is-equality-of-meaning/) decision 3): a key it
does not declare, a retired core field such as `accompanies_doctrine_pack` included, is a schema
violation, and the pack is refused as `pack_unreadable`, naming the key. `pack_unknown_key` is
retired and never raised; DIV-005 and DIV-006 are closed (#195). `active_charter` is no longer a key (#431): a
`pack.yaml` that still declares it is refused as an unknown key, `pack_unreadable`.

CRG: none directly; it scopes the nodes the pack contributes.

### `pack-manifest.yaml` — generated pack manifest

Machine-written beside `pack.yaml` and never hand-edited. Lists the pack's `constituents`,
each with `id`, `kind`, `path`, `content_hash` and `provenance_path`. Core regenerates it with
`spec-kitty charter pack regenerate-graph`.

### `<kind>.graph.yaml` — graph shard

One shard per node kind the pack has nodes of, at the pack root (`directive.graph.yaml`,
`action.graph.yaml`, `mission_type.graph.yaml`, …).

| Field | Meaning |
|---|---|
| `schema_version` | `"1.0"` |
| `generated_at` | required provenance of the shard |
| `generated_by` | optional here, though core requires it (DIV-009) |
| `nodes[]` | `urn` (`<kind>:<id>`), `kind` (a `NodeKind`), `label` |
| `edges[]` | `source`, `target` (both URNs), `relation`, optional `when`, `reason`; `impacts` (a number from -1 to 1) on, and only on, an `impacts` edge |

The `impacts` edge field is current state; [ADR-0028](/adr/0028-impacts-is-a-value-list-and-tension-is-a-relationship/)
replaces the relation with `tension` and moves `impacts` onto the artifact as a per-value list.
The schema change is not yet decided.

Unknown keys refuse the document, with the refusal `drg_schema_error`. So does an endpoint
that is not a URN: there are no bare ids (DIV-007).

### `drg/fragment.yaml` — graph fragment

The single graph file of a pack that does not ship `*.graph.yaml` shards. Its file kind is `drg-fragment` (it was
`org-fragment`, DC-21).

| Field | Meaning |
|---|---|
| `nodes[]` | `id`, `kind` (the plural form, for example `directives`), `title`, `body_path` to the descriptor file, relative to the pack root and never leaving it (#254) |
| `edges[]` | `source` and `target` (URNs), `relation`, optional `when` and `reason`; `impacts` on an `impacts` edge |

A fragment has no header fields: core overwrites `pack_name`, `source_kind`, `source_ref`,
`layer_index` and `provenance_marker` from the operator's configuration, so a fragment that
carries one is refused as an unknown key (DIV-008). A pack need not ship one: no pack is required to by a level
(`org_fragment_missing` is retired). The `kind` of a fragment node has one name per concept:
the plural of an artifact kind (`anti_patterns`, `assets` and so on),
or `mission_types` or `actions`. `mission_steps` and `mission_type` are refused (DIV-011).

Edges in a fragment land in the same merged graph cascade reads.

### Parse failures and the first line of a finding

The adapter reads each file as a YAML event stream before it builds the document. A file that
is not valid YAML is refused with a code that follows the file's kind: a graph shard or
fragment with `drg_schema_error`, `pack.yaml` with `pack_unreadable`. The finding's first line
says what was wrong, but only a graph shard or fragment finding carries the first line in its
detail. A `pack.yaml` finding says only that `pack.yaml` of the pack is not valid YAML. Some
first lines are fixed by the adapter:

- "a mapping key is not a string";
- "the document is nested too deeply" (the cap is 200 nested collections, counted over the
  event stream before the document is composed);
- "the document contains itself" (an anchor that refers to its own collection);
- "a value is not a string, a number, a boolean or null" (a tag or type the schema cannot hold).

Other first lines are still the YAML library's own wording, for example "Non scalar key is
detected but it is not configured to be allowed.", and the raw exception text for tags such as
`!!seq`, `!!set [a]` and `!!int abc`. Treat that wording as unstable and read the file and
place, not the sentence.

A number that is not finite (`.nan`, `.inf`, `1e400`) is refused wherever the schema asks for a
number, and reported as `NaN`, `Infinity` or `-Infinity`, not as written in the file, so `.inf` and `1e400`
both read `Infinity`; a free-form place accepts it. The
`impacts` strength keeps the domain's own text, for example `'impacts' Infinity is outside [-1, 1]`.

### `README.md` — pack document

The pack's one documentation file, at the pack root (#451; [ADR-0042](/adr/0042-pack-level-files-sanitized-shapes-and-the-derived-manifest/)
decision 8 as amended 2026-11-11). Schema: the Markdown structure schema `pack-document`.

| Part | Meaning |
|---|---|
| frontmatter | optional YAML |
| H1 | optional title; independent of `pack.yaml`'s `name` |
| preamble, H2 sections | free Markdown; a `## Provenance` section takes what `PROVENANCE.md` held |

The service holds it as the pack's `PackDocument` and serves it at `GET /packs/{packId}/doc`, as `text/markdown` (the
file) or JSON (`title`, `body`). A carriage return, a byte order mark or an ambiguous heading refuses it; it is never
normalized. A `README.md` deeper in the pack is not the document. Other Markdown that no rule models is excluded: not
held, not refused.

### Retired pack-level files

`pack.md`, `PROVENANCE.md` and `org-charter.yaml` at the pack root are refused by name, with violation code `retired`
and a reason that says where the content moved (#451, #431). So is a root file that differs from one of them, or from
`README.md`, only in letter case. Org enforcement that `org-charter.yaml` held is a governing preset plus
`policy.yaml`: see [Require presets on an organization's projects](/guides/enforce-org-presets/).

### `presets/<id>.yaml` — activation preset

A named set of activations a pack ships. Schema: `preset`, closed
([ADR-0042](/adr/0042-pack-level-files-sanitized-shapes-and-the-derived-manifest/)).

| Field | Meaning |
|---|---|
| `schema_version`, `id`, `description` | required; `id` is the file stem |
| `activated_<plural>` | per-kind list of items `{id}` or `{id, must_have: true}`, `activated_mission_types` included; a list holds at least one item |

A preset with at least one must-have item is a governing preset: its must-have items are the required floor of every
project whose closure holds the pack. `activated_kinds` is refused (amendment 2026-11-07).

Open Packs' `general-purpose` pack ships `default` (its Mission Types and the default routing catalog) and `minimal` (curated directives and
tactics for `software-dev`).

## Artifact descriptors

Each artifact descriptor is one file named `<name>.<suffix>`, placed in the kind's directory.
Its `id` becomes the node URN `<kind>:<id>`; its relations to other artifacts live only in the
graph (shards or fragment), never in the descriptor
([ADR-0064](/adr/0064-graph-documents-are-the-only-source-of-relationships/)). A few fields name
other artifacts as data, not as relations: an agent profile's `*-references`, a skill's `enhances`
and `overrides`. Six kinds (tactic, directive, styleguide, toolguide, procedure and agent profile) may also state where they
apply in an `applicability` list of conditions `{facet, any_of | none_of}` over the facets a pack declares in
`facets.yaml` ([Pack schema: Facets](/architecture/pack-schemas/facets/)); language is one such facet, and no kind carries
a separate language field. A schema is closed, so a file that still carries a removed field, such as
`references`, `procedures` or `directive_refs`, is refused as an unknown field.

### Directive — `*.directive.yaml`

A binding rule. Schema: `directive.schema.yaml`.

- **Required:** `id`, `schema_version`, `title`, `intent`, `enforcement`.
- **Key fields:** `scope`, `integrity_rules`, `validation_criteria`,
  `explicit_allowances` (a list, or `{none_declared: {note, ref}}`), `applicability`, `considerations`. Its steps are procedure artifacts, which it `requires` through graph
  edges.
- **Naming:** `NNN-<slug>.directive.yaml` for numbered built-ins (id `DIRECTIVE_NNN`); ids
  match `^[A-Z][A-Z0-9_-]*$`.
- **CRG:** `directive:<ID>`; typically `requires` or `suggests` tactics.

### Tactic — `*.tactic.yaml`

A reusable technique as ordered steps. Schema: `tactic.schema.yaml`.

- **Required:** `id`, `schema_version`, `name`, `steps`.
- **Key fields:** `purpose`, `failure_modes`, `applicability`, `considerations`, `notes`. Neither the tactic
  nor its steps carry `references`.
- **Naming:** `<kebab-id>.tactic.yaml`; built-ins may sit in topic subdirectories.
- **CRG:** `tactic:<id>`; target of directive and action edges.

### Styleguide — `*.styleguide.yaml`

Conventions for a kind of work. Schema: `styleguide.schema.yaml`.

- **Required:** `id`, `schema_version`, `title`, `scope`, `principles`.
- **Principles:** at least one `{name, description}` item, in authored order
  ([ADR-0067](/adr/0067-paradigms-and-styleguides-state-named-principles/)); a name is 1 to 64
  characters, a description 1 to 255, neither blank, and a name is unique within the list,
  ignoring case and surrounding white space.
- **Key fields:** `patterns`, `tooling`, `quality_test`, `applicability`,
  `considerations`, `structural_lint_config`. A styleguide carries no anti-pattern: an anti-pattern is its own file,
  and a `rejects` graph edge names it. A citation that names no pack artifact lives
  in the text, as "(source: …)" or a closing "Sources: …" in the last principle.
- **CRG:** `styleguide:<id>`.

### Toolguide — `*.toolguide.yaml`

How to use one tool. Schema: `toolguide.schema.json`; the guide's shape is
[ADR-0043](/adr/0043-sanitized-artifact-shapes-procedures-and-toolguide-guides/) decision 4.

- **Required:** `id` (`^[a-z][a-z0-9]*(-[a-z0-9]+)*$`), `schema_version`, `tool`, `title`,
  `guide_path`, `summary`.
- **Key fields:** `commands`, `applicability`, `considerations`, `last_updated`. A citation that names no
  pack artifact lives in the guide's text.
- `guide_path` is `<id>.guide.md`, the toolguide's guide beside the descriptor. The guide is a
  structured Markdown companion (schema `toolguide-guide.schema.json`): no frontmatter, an H1
  equal to `title` (derived from it), no text before the first H2, a non-blank `## Overview`, then
  the fixed blocks `## When to use`, `## Setup`, `## Usage`, `## Cautions`, `## Known limitations`
  and `## References` in that order, with freeform H2 sections between `## Usage` and
  `## Cautions`. Over HTTP a registration sends the guide's Markdown as `guide` or names it with
  `guideUri`, never a path.
- **CRG:** `toolguide:<id>`.

### Paradigm — `*.paradigm.yaml`

A way of thinking about the work. Schema: `paradigm.schema.yaml`.

- **Required:** `schema_version`, `id`, `name`, `summary`.
- **Key fields:** `principles`, optional: when present, at least one `{name, description}` item,
  in authored order, under the same rules as a styleguide's
  ([ADR-0067](/adr/0067-paradigms-and-styleguides-state-named-principles/)). The directives it
  `requires` are graph edges.
- **CRG:** `paradigm:<id>`; some built-in paradigm nodes are re-kinded as `anti_pattern`.

### Procedure — `*.procedure.yaml`

A multi-step operating procedure with entry and exit conditions. Schema:
`procedure.schema.json`, the sanitized shape of
[ADR-0043](/adr/0043-sanitized-artifact-shapes-procedures-and-toolguide-guides/) decision 2.

- **Required:** `schema_version` (`"1.0"`), `id` (the file stem), `title`, `description`,
  `entry_condition`, `exit_condition`, `steps` (at least one).
- **Steps:** `{title, description?, role?, on_success?, on_failure?}`; `role` is an open role
  token such as `operator`, absent when any role may act.
- **Key fields:** `notes`, `applicability`, `considerations`. An optional list holds at least one entry when
  present. A procedure carries no anti-pattern: an anti-pattern is its own file, and a `rejects`
  graph edge names it.
- **CRG:** `procedure:<id>`.

> **Built:** [ADR-0052](/adr/0052-procedures-tightened-and-anti-patterns-as-authored-artifacts/) drops the inline
> `anti_patterns` of a procedure and a styleguide in favor of authored anti-pattern files
> (`anti_patterns/<id>.anti-pattern.yaml`) that a `rejects` graph edge targets. The file kind is built, an
> `anti_pattern` node with no file is refused, and the inline field is gone: both schemas are closed, so a file that
> still carries `anti_patterns` is refused `artifact_schema_error` as an unknown key. The
> [Charter kinds diagram](/architecture/descriptor-schemas/#charter-kinds) draws this shape.

### Agent profile — `*.agent.yaml`

An agent's identity and specialization. Schema: `agent-profile.schema.yaml`. Field names are
kebab-case.

- **Required:** `profile-id`, `name`, `role`, `purpose`, `specialization`.
- **Key fields:** `description`, `schema-version`, `alt-roles`, `capabilities`,
  `routing-priority`, `max-concurrent-tasks`, `collaboration`, `mode-defaults`,
  `initialization-declaration`, `specialization-context`, `directive-references`,
  `tactic-references`, `toolguide-references`, `styleguide-references`,
  `self-review-protocol`, `model`, `effort`, `applicability`.
- **CRG:** `agent_profile:<id>`. Lineage is a `specializes_from` edge in the graph, never a
  profile field. A runtime handoff is a substep's `delegates_to` data, not an edge: the `delegates_to` relation is
  retired ([ADR-0077](/adr/0077-kind-taxonomy-and-step-authority/)).
- **Roles:** `role` is the primary role and `alt-roles` an optional list of further roles, each
  a lowercase token of letters, digits and hyphens, starting with a letter, at most 64
  characters; alt-roles are distinct, never repeat `role` and are never `generic`. A step that
  asks for a role finds a primary fit, which outranks any alt-role fit
  ([ADR-0069](/adr/0069-a-profile-has-one-primary-role-and-optional-alt-roles/)). The retired
  `roles` list is no key of the schema.
- **Fallback:** `generic` is reserved for the fallback profile a pack names in `fallback_profile`
  in `pack.yaml`; it fits no role and is served only when no profile fits
  ([ADR-0068](/adr/0068-a-pack-declares-its-fallback-profile/)).
- **Selection:** `routing-priority` is the specificity level
  ([ADR-0032](/adr/0032-steps-name-roles-and-profile-selection-order/)).

### Mission step contract — retired

A `*.step-contract.yaml` file and a `mission_step_contract.graph.yaml` fragment are refused by name as retired file
kinds ([ADR-0077](/adr/0077-kind-taxonomy-and-step-authority/) decision 3). Their content, the structural sub-steps of one mission step and what each delegates to, is
authored as the step's `substeps` in its mission-type file (see the mission type below).

### Glossary context — `glossaries/<id>.glossary.yaml`

One ubiquitous-language bounded context and its terms, the artifact of the kind `glossary`
([ADR-0049](/adr/0049-glossary-contexts-and-terms/)). Schema: `glossary.schema.json`; the
[Glossary context](/architecture/pack-schemas/glossary/) page gives the full shape and its rules.

- **Fields:** `schema_version` (`"1.0"`), `id` (the file stem), `name`, `description`, optional `tags` and
  `applies_to`, and `terms[]`. Each term has `id`, `name`, `definition`, `status` (`draft`, `active` or
  `deprecated`) and optional `examples`, `aliases`, `avoid` and `see_also`.
- **CRG:** `glossary_context:<id>`. A term is an item of its context, addressed as `term:<context-id>/<term-id>`;
  a `vocabulary` edge may target it, but no graph document declares it as a node. Each `see_also` entry, bare or
  `<pack>::` qualified, derives a `vocabulary` edge from the context to the term it names.
- **Retired:** the old file is refused by name, by the rule `**/*.glossary-pack.yaml`, wherever it lies in the pack
  (`glossary_packs/` included); there is no reader of the old shape. `glossary_pack:<id>` is not a node kind any more. The [skill and glossary diagram](/architecture/descriptor-schemas/#pack-skill-and-glossary-context) draws the built shape.

### Pack skill — `*.skill.yaml` plus body

A shared, parameterized entry point (core ADR [`2026-09-27-1`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/3.x/2026-09-27-1-pack-skills-share-commands-through-charter-packs.md)). Schema: `skill.schema.yaml`.

- **Required:** `schema_version` (`"1.0"`), `id`, `title`, `description`, `form`.
- **Key fields:** `triggers`, `body_path` (prompt form, for example `<id>.skill.md`),
  `expands_to` (exactly one of `consumer_command`, with an optional `instrument`, or `program`; and `arguments[]`:
  a described invocation the charter does not execute), `parameters[]`,
  `invocation`, `tools`, `version`, `maintainers`, `enhances`, `overrides`.
- **Naming:** id is lowercase ASCII, `[a-z0-9]` segments joined by single `-`, at most 64
  characters. A consumer's projection, not the charter's: core renders it as `<skill_namespace>-<id>/SKILL.md`.
- **CRG:** `skill:<id>`.

### Asset — `*.asset.yaml` sidecar

Describes one blob. Model: `AssetManifest` (frozen, extra keys forbidden).

- **Fields:** `id`, `mime`, `path` (relative to the pack's `assets/` directory, contained),
  optional `title`.
- **Naming:** `<blob-file-name>.asset.yaml` beside the blob.
- **CRG:** `asset:<id>`.

### Mission type — `missions/<id>/<id>.mission-type.yaml`

One file per mission type, holding its steps as sub-items. Schema: `mission-type.schema.json`,
closed at every level, the sanitized shape of
[ADR-0044](/adr/0044-mission-types-consolidated-into-one-sanitized-shape/) decision 3. A mission
type is an artifact kind (`mission_type`, DIV-501); a mission step is not.

- **Required:** `schema_version` (`"1.0"`), `id` (`^[a-z][a-z0-9]*(-[a-z0-9]+)*$`, the file
  stem), `title`, `description`, `steps` (at least one).
- **Key fields:** `content` (standing context for every step's agent),
  `requires_substantive_spec` (only `true`; absent means not required), `path_conventions`
  (directories of the project: `workspace`, `tests`, `deliverables`, `documentation`, `data`),
  `expected_output_artifacts` (the mission's postconditions), `on_demand_steps`, `work_package_lifecycle`.
  An optional list holds at least one entry when present.
- **Steps:** `steps` is the one run order; `on_demand_steps` are invoked by a command, outside
  the sequence, and keep their authored order. Step ids are unique across both lists. A step is
  `{id, title, description?, role?, prompt_path?, guidelines_path?, expected_input_artifacts?,
  expected_output_artifacts?, substeps?, model_tier?, transitions?, work_package_moves?, completes_when?}`.
  `description` is a one-line summary of at most 160
  characters; `role` is a role token, never a profile
  ([ADR-0032](/adr/0032-steps-name-roles-and-profile-selection-order/)). An authored `action_sequence` or
  `template_set` is refused as an unknown field by its name ([ADR-0077](/adr/0077-kind-taxonomy-and-step-authority/) decision 7).
- **Substeps:** `substeps` is a flat, ordered list, one level deep ([ADR-0077](/adr/0077-kind-taxonomy-and-step-authority/) decision 2). A substep is
  `{id, description, command?, inputs?, delegates_to?, guidance?}`: `id` a letter-first kebab slug unique within the
  step (`duplicate_step_id`), an input `{flag, source, optional?}` with `optional` only `true`, and `delegates_to`
  `{kind, candidates}`, where `kind` is a guidance kind, never `agent_profile` (a mission type names roles, not
  profiles: ADR-0032 decision 1), and each candidate is written
  `[<pack>::]<id>`, once. Each candidate resolves to an artifact of `kind` (`substep_delegation_unresolved`) and the
  step's action has a `scope` edge to it (`substep_delegation_unscoped`).
- **Transitions:** a step may declare `transitions: [{to, event?, guard?}]`, all of its outgoing transitions
  ([ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/) decisions 8 to 11). `to` is a step id
  of the type or the reserved `end`, which is refused as a step id; `guard` takes ADR-0054's entry shape
  `{ref, config?, blocking?}`, each guard once. A step without transitions goes to the next step, and the last to
  `end`. An on-demand step declares none. No action is declared.
- **Work-package lifecycle:** `work_package_lifecycle: {lifecycle, add_guards?}` references the lifecycle a Work
  Package of the Mission moves through, by its bare id or as `<pack>::lifecycle:<id>`
  ([ADR-0089](/adr/0089-the-mission-type-references-its-work-package-lifecycle/) decisions 1, 6 and 10). Absent means no
  lifecycle; there is no default. `add_guards` entries `{transition: {from, to}, guard}` add guards to edges of that
  lifecycle. A step, on-demand ones included, may declare the moves it performs, `work_package_moves:
  [{transition: {from, to}}]`, and when it is done, `completes_when: {work_packages_in: [states]}`. Each must fit the
  lifecycle: its states declared, and an edge between the two states of a move or an added guard. A step enhancement
  may add guards to an edge with `add_lifecycle_guards`. The fit is judged in the pack, or at composition when the
  lifecycle is another pack's, and an enhancement is judged against the version of the type in force at write
  (`lifecycle_edge_missing`).
- **Expected artifacts:** a step's inputs are its preconditions and its outputs its
  postconditions. An input is `{artifact_key, path_pattern, base?, blocking?}`; an output adds
  `artifact_class` (`input`, `output`, `evidence`, `workflow` or `runtime`) and `template_path`
  (relative to the mission-type file, for example `templates/spec-template.md`). `artifact_key`
  is an opaque dotted key, unique within one list; `path_pattern` is a glob that starts at
  the mission's own directory, or at the project's root with `base: project`
  ([ADR-0106](/adr/0106-an-expected-artefact-declares-where-its-path-starts/)), and never a pack file; `blocking` is only `true`.
- **Guidance:** neither the type nor a step carries `references`. The type's recipe ingredients
  are the graph's `scope` edges from `mission_type:<id>`; a step's action-scoped guidance is the
  graph edges from its `action:<id>/<step>` node.
- **Companions:** `prompt_path` is `steps/<id>.prompt.md` and `guidelines_path` is
  `steps/<id>.guidelines.md`, both derived from the step id: whether a step has one is authored,
  any other value is refused. Both are Markdown companions (schemas `mission-step-prompt` and
  `mission-step-guidelines`). A prompt's frontmatter holds only `description`, the prompt's
  detailed description; guidelines have no frontmatter.
- **Templates:** files under `missions/<id>/templates/` are template payloads, held as bytes,
  with the id `<id>/<path>`.
- **Placement:** a `*.mission-type.yaml` anywhere but `missions/<id>/<id>.mission-type.yaml` is
  refused by the load and in validate mode.
- **Retired:** `mission_types/<t>.yaml`, `mission.yaml`, `mission-runtime.yaml`,
  `governance-profile.yaml`, `expected-artifacts.yaml`, `actions/<a>/index.yaml`,
  `mission-steps/**` and `command-templates/*` are refused by name (DIV-502).
- **CRG:** `mission_type:<id>`. The graph keeps `action:<id>/<step>` as a step's node
  ([ADR-0064](/adr/0064-graph-documents-are-the-only-source-of-relationships/) decision 12). Every step and
  on-demand step has an authored `mission_type:<id> requires action:<id>/<step>` edge, and no such edge names an action
  that is no step of the type (`mission_step_unlinked`, [ADR-0077](/adr/0077-kind-taxonomy-and-step-authority/) decision 4).

> **Decided, partly built:** [ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/) makes
> the mission type a declared state machine (explicit transitions, guards, `emit` actions) and adds the `lifecycle`
> kind, and a `guard` kind implemented by executable assets ([ADR-0054](/adr/0054-guards-are-enforced-checks-implemented-by-executable-assets/); the proposed `gate` kind was not taken).
> The transitions with guards, both kinds and ADR-0089's lifecycle reference are built. The actions are not, nor a step
> enhancement's guards on Mission-level transitions and its emits (#434). With
> [ADR-0048](/adr/0048-pack-composition-and-the-named-packs-split/) it renames `missions/` to `mission_types/` and
> moves the step contracts into the type's bundle (since retired: a step's substeps are in the step, [ADR-0077](/adr/0077-kind-taxonomy-and-step-authority/)). This section describes the shape the service reads today; the [mission type lifecycle diagram](/architecture/descriptor-schemas/#mission-type) draws the decided shape.

### Anti-pattern and template

- **Anti-pattern** has no descriptor file. It is a node re-kinded as `anti_pattern` inside
  another kind's graph shard, the target of `rejects` edges.
- **Template** has no descriptor pattern. A file under a pack's `templates/` is a template
  whose id is its path there; a file under `missions/<type>/templates/` is one whose id is
  `<type>/<path>`. Both are held as bytes and linked with `instantiates` edges.

> **Decided, not built yet:** [ADR-0052](/adr/0052-procedures-tightened-and-anti-patterns-as-authored-artifacts/)
> makes an anti-pattern an authored file with a `smell`, `severe` or `breaking` severity, which a `rejects`
> graph edge targets. Its exact shape and layout still await a ruling; the [Charter kinds diagram](/architecture/descriptor-schemas/#charter-kinds) marks them pending.

## Project-side configuration

These are not pack descriptors but are inputs to resolution:

| File | Holds |
|---|---|
| `.kittify/config.yaml` | `charter_packs.org.packs` (registered org packs), `charter_packs.project.skill_namespace`, and the active charter keys for an unmigrated project |
| `.kittify/charter/charter.yaml` | the charter bundle, including the active charter for a migrated project |
| `.kittify/charter/charter.md` | display companion of the charter |
| `.kittify/skills-manifest.json` | ownership of rendered pack skills |
