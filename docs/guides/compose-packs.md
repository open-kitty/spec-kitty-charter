---
title: Compose packs
description: "Declare depends_on, qualify references, replace an artifact of a pack you build on, settle a contest, register, upgrade and remove packs, and fix each refusal."
doc_status: draft
updated: 2026-12-22T00:00:00Z
type: Guide
kind: How-To
related:
  - adr/0048-pack-composition-and-the-named-packs-split
  - adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions
  - adr/0094-the-pack-level-decides-no-write-registration-or-read
  - adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override
  - adr/0055-cutover-sequencing-the-java-service-first
  - architecture/descriptors
  - architecture/logical-model
  - architecture/resolution-model
  - development/http-status-codes
  - changelog/2026-11-03-pack-composition-depends-on-and-resolver
  - changelog/2026-11-05-open-packs-real-compose
  - adr/0064-graph-documents-are-the-only-source-of-relationships
  - changelog/2026-11-05-edges-only-in-graph-documents
  - changelog/2026-11-07-a-pack-registration
  - conformance/divergence-register
  - guides/service-build
  - guides/enforce-org-presets
  - adr/0092-a-mission-type-declares-its-requirement-kinds
  - changelog/2026-12-20-a-mission-type-declares-its-requirement-kinds
  - adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version
  - changelog/2026-12-21-a-pack-modified-since-registered-says-so
audience:
  - profile: pack-author
    guidance_text: Follow this when your pack builds on another pack, references its artifacts, or meets a composition refusal.
  - profile: governance-lead
    guidance_text: Use the refusal table to read a composition refusal and to review a pack pull request that declares a dependency.
---

# Compose packs

This page is for a pack author whose pack builds on another pack, and for whoever reviews that pack. It covers
declaring the dependency, writing references across packs, seeing how they resolve, replacing an artifact of a pack
you build on, settling a contest between packs that do not build on each other, reading a refusal, and changing a
registered pack: registering it whole, upgrading it to `schema_version: "2.0"`, removing an artifact or an edge, and
what the strict check refuses. The concepts are in the [logical model](/architecture/logical-model/#charter-packs);
the decisions are [ADR-0048](/adr/0048-pack-composition-and-the-named-packs-split/),
[ADR-0053](/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions/) and [ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/).

The offering judges each configured pack over its own [compose](/glossary/charter/#compose): the
[closure](/glossary/charter/#closure) of `depends_on` and `parent_pack` rooted at that pack, dependencies first. It
serves the packs whose closure composes and lists each pack whose closure does not in `refusedClosures`, with the
refusal, the packs it names and the packs that are missing. `completeness` is then `partial`. Two packs that cannot compose together but share no closure are both served. Packs that
no dependency relates are ordered by configured id.

A pack is a pack: no pack has a level that decides what it may build on, which copy wins, or where it is stored. A
pack's `pack_level`, if it declares one, is a free-text label for display, like its description, and nothing reads it.
The packs Open Packs publishes as the foundation are ordinary packs.

## Migrating an existing pack

A pack's `pack.yaml` declares `schema_version: "2.0"` ([ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/)). A descriptor that declares another version, or none, is
unreadable (`pack_unreadable`), with a detail naming the remedy; see
[Upgrade a stored pack to schema_version 2.0](#upgrade-a-stored-pack-to-schema_version-20). A pack that breaks any of
these is unreadable too:

- `pack_id`, `parent_pack`, `depends_on[].pack_id`, `overrides[].replaces` and `overrides[].member` are ULIDs;
- `name` is a pack id, `^[a-z0-9]+(-[a-z0-9]+)*$` and at most 63 characters, because the name is the qualifier of a
  cross-pack reference, and a source registration requires it to equal the pack id it registers;
- every `overrides` entry takes one of its three forms, each with a `version` (see
  [Replace an artifact of a pack you build on](#replace-an-artifact-of-a-pack-you-build-on)); the old
  `{artifact, member}` entry without a `version` is refused.

A **pack that references another pack's artifact bare is refused** (`pack_reference_unqualified`). To migrate:

1. Add `depends_on` on the pack that holds the artifact, with a range, for example on Charter's example pack
   `baseline`: `{pack_id: 01MAFKF3P1FPM2JN46QW7EB9SE, range: ">=1.0"}`.
2. Qualify each such edge end: `baseline::directive:DIRECTIVE_001`. See
   [Reference another pack's artifact](#reference-another-packs-artifact).

The packs in spec-kitty-open-packs are migrated, and `OpenPacksComposeTest` composes the real ones at the pin.

## Declare a dependency

In `pack.yaml`:

```yaml
schema_version: "2.0"
depends_on:
  - pack_id: 01MAFKF3P1FPM2JN46QW7EB9SE   # the descriptor pack_id of the pack you build on
    range: ">=1.2,<2"
```

- `pack_id` is the dependency's descriptor ULID, not its configured id and not its name.
- `range` is a [PEP 440 specifier set](/glossary/charter/#pep-440-range) against the dependency's `pack_version`,
  the grammar `requires_core` uses. Examples: `>=1.2,<2` (from 1.2 up to, not including, 2),
  `~=1.4` (1.4 or later in 1.x), `==1.3.*` (any 1.3 release), `>=2.0`.
- Two dependents may declare ranges on one pack. A shared dependency loads once, so the ranges must share at least
  one version. Ranges that only touch, such as `<2` and `>=2`, share none.
- A range does not exclude prereleases unless it names one: `>=1.0` admits `1.1a1`. This deliberately departs from the
  default of `packaging`, so a pack at a prerelease version can satisfy a range written for its release line.
- `parent_pack` is an ordering and a cycle edge, as `depends_on` is: the pack a child extends merges before it, and a
  `parent_pack` cycle, a pack that names itself included, is `pack_dependency_cycle`. It adds no `depends_on` entry and no
  version range.

A pack may build on any pack, whatever label either declares. Only a cycle is refused, and a cycle is reported before
any other composition refusal.

## Reference another pack's artifact

A reference across packs is an end of a graph edge. Edges are written only in a pack's graph documents: the root
`*.graph.yaml` shards, or `drg/fragment.yaml`. No artifact field carries a reference
([ADR-0064](/adr/0064-graph-documents-are-the-only-source-of-relationships/)). Either end of an edge (`source` or
`target`) is written `<pack-name>::<kind>:<id>`. The `<pack-name>` is the `name` in the other pack's `pack.yaml`,
whatever its directory is called.

```yaml
edges:
  - source: directive:ORG_001
    target: baseline::directive:DIRECTIVE_001
    relation: requires
```

- A bare reference resolves in this order. If your own pack holds the artifact, it is yours, even when another pack
  holds the same id (your pack shadows it). Else, if another pack holds it, the reference is refused as unqualified
  (`pack_reference_unqualified`). Else no pack holds it and nothing is refused, as for a kind the service does not serve.
- The qualified pack must be in **your pack's own** `depends_on` closure, not merely in the compose, and it must
  hold that artifact.
- The pack is provenance, not identity. The artifact's own URN stays bare, and the edge records the qualifier you
  wrote.
- A bare reference to the artifact's own id, or one qualified with the pack that writes it, is a self-loop, and the
  pack is refused as unreadable (`pack_unreadable`). A reference to the same id qualified with another pack, such as a
  dependent pack's `SHARE` writing `base-pack::SHARE`, is legal: it names a different artifact.
- When you register a relationship, its `to` may be qualified and its `from` may not: `from` is an artifact of the
  pack you register into. The registration resolves the whole compose, so it is refused with the composition code
  (500) when another configured pack is broken.
- Resolving a qualified edge end across packs is part of a served read, such as an artifact's references.

## See how references resolve

`GET /packs/{packId}/artifacts/{kind}/{artifactId}/references` (`listArtifactReferences`) lists the edges in this
pack's graph documents whose source is the artifact, each with its relation, then the artifact's derived relations
(today only a guard's `implemented_by`). Each item gives:

- the reference as written, bare or qualified, and its relation;
- the `holdingPack` that holds what it names (`packId`, `descriptorPackId`, `name`), and the bare `urn` it resolves to;
- an `artifact` link to the pack-scoped read of the target.

This is where you see shadowing: a bare reference to an id both your pack and another pack hold shows your pack as
holder, and a qualified one shows the pack it names. A reference no pack holds has no `holdingPack` and no link.

It is a composed read. It resolves the compose and refuses with the same composition code as `GET /offering` when
the compose is broken, while the pack-scoped read of the artifact itself still answers. The pack, the kind and the
artifact are judged as for the artifact read (404).

## Declare a mission type's requirement kinds

A mission type declares the kinds of requirement ID its Missions' specifications use, in `requirement_kinds` in its
`missions/<id>/<id>.mission-type.yaml` ([ADR-0092](/adr/0092-a-mission-type-declares-its-requirement-kinds/)). Each
kind has a `prefix`, the glossary `term` that defines it, and a `coverage`, listed in the order you want them read.
This is the declaration the foundation pack's software-dev type is to carry, with its own glossary holding these
terms (ADR-0092, Consequences); a pack that does not hold them writes each one `<pack-name>::term:<context>/<term>`:

```yaml
requirement_kinds:
  - { prefix: FR,  term: term:spec-kitty-core/functional-requirement,     coverage: gated }
  - { prefix: NFR, term: term:spec-kitty-core/non-functional-requirement, coverage: untracked }
  - { prefix: C,   term: term:spec-kitty-core/constraint,                 coverage: untracked }
  - { prefix: SC,  term: term:spec-kitty-core/success-criterion,          coverage: reported }
```

- `coverage` says what coverage of the kind's IDs means. `gated`: every ID of the kind must map to planned work, or
  planning does not finalize. `reported`: coverage is reported and never blocks. `untracked`: the kind is declared and
  citable, and its coverage is neither checked nor reported.
- Omit the field when the type's Missions use no requirement IDs. Absent means the type has no kinds, never a default
  set. An empty list is refused.
- A prefix is one to eight upper-case letters. A repeated prefix is refused, reported as `uniqueItems` at
  `/requirement_kinds/<n>/prefix`.
- A kind's `term` is judged as a reference, by the rule [above](#reference-another-packs-artifact) (ADR-0053 decision
  7). It mints no edge. A bare `term:<context>/<term>` your own pack holds is yours. A term only another pack holds
  is written `<pack-name>::term:<context>/<term>`: left bare, it is refused `pack_reference_unqualified`. A qualified
  term whose pack does not hold it is refused `pack_reference_artifact_missing`, or `pack_reference_pack_missing`
  when that pack is outside your `depends_on` closure. A bare term that no glossary holds is accepted, not refused; it has no holder.
- The format of a requirement ID is the packs contract's, stated in one place: "Requirement IDs" in the
  [packs contract README](https://github.com/open-kitty/spec-kitty-charter/blob/main/contracts/packs/README.md#requirement-ids).

A consumer reads the kinds from `requirementKinds` on the mission-type reads, in the order the file lists them. An
empty list means the type has no requirement kinds; it is never a cue to fall back to a built-in set. Whether a kind
gates planning or is reported comes from its `coverage`, not from the mission type's id.

## Replace an artifact of a pack you build on

When your pack holds an artifact id that a pack it builds on also holds, your copy is the one in force, whole, but only
when you say so. Declare a replacement entry in `pack.yaml` naming the artifact, the pack whose copy you replace, by
its `pack_id`, and the `pack_version` of that pack you wrote against:

```yaml
overrides:
  - artifact: styleguide:reasons-canvas-writing
    replaces: 01ARZ3NDEKTSV4RRFFQ69G5FAV   # the pack_id of the pack you build on whose copy you replace
    version: "1.0.0"                       # that pack's pack_version you authored against
```

- **The holder that builds on every other holder wins** (`depends_on` ∪ `parent_pack`). Nothing else decides: not the
  order packs are listed in, not a label.
- **Name each copy you replace directly.** In a chain `A < B < C` that all hold the id, `B` names `A` and `C` names
  `B`. Naming one further down as well changes nothing. A holder that builds on another holder of the id without an
  entry for it is refused `pack_sibling_conflict` (a bare redefinition): the detail names your pack, then the other,
  and says to declare the entry.
- **The replaced copy must be `open`.** If the author of the copy you replace made it `extendable` or `locked` along the
  closure without your pack, the closure is refused `override_not_permitted` (C21). `extendable` is the default of many
  foundation artifacts; enhance it instead, or ask its author to open it.
- **A mission type's entry covers its steps.** There is no entry for a step. Your winning mission type keeps the
  unique steps of the versions it replaced: a step you do not hold is the copy of the holder of that step, among the
  packs you build on, that builds on every other such holder (rule C17).
- **The `version` is provenance.** It is checked for its form only, a PEP 440 version, and kept as written; a later
  version of the replaced pack does not rewrite it.
- **The entry is a whole-pack decision.** `pack.yaml` changes only by a registration of the whole pack, so you add,
  change or drop an `overrides` entry by registering the pack (see [Register a pack](#register-a-pack)). A per-artifact
  write that would add a copy of an id a pack you build on holds, with no entry for it, is refused as the compose
  refuses it, `422 pack_sibling_conflict`; when that pack holds the id `extendable` or `locked`, the mutability gate
  refuses it first, `409 governance_policy_violation`. Once the entry is registered, edit your copy with the per-artifact writes as
  usual (the Operator's acceptance, 22 December 2026, recorded in ADR-0095).

A replacement is refused `pack_sibling_conflict`, naming your pack first, when your pack holds no copy of the artifact,
or when `replaces` names a pack you do not build on or one that holds no copy.

## Settle a contest

Packs that hold one artifact id, none of which builds on all the others, are a **contest**, refused
`pack_sibling_conflict` unless it is settled. A pack that defines an artifact and one that enhances it do not contest,
and neither do two enhancers. The first remedy is usually a `depends_on` between them, which turns the contest into a
replacement. Otherwise a pack that builds on every contestant, and holds no copy itself, settles it with a settlement
entry naming the contestant whose copy is in force:

```yaml
overrides:
  - artifact: styleguide:reasons-canvas-writing
    member: 01ARZ3NDEKTSV4RRFFQ69G5FAV   # the pack_id of the contestant whose copy is in force
    version: "1.0.0"                     # that pack's pack_version you authored against
```

- **Of two settlers, the one that builds on the other decides.** Settlers that do not build on each other pass when
  they name the same member, and are refused when they disagree, until a pack that builds on all of them settles it.
- **An entry that does not count is ignored**, never refused on its own: one from a pack that does not build on every
  contestant, or one naming a pack that is not a contestant. When the contest stays unsettled, the refusal names those
  entries and why they did not count.
- **A displaced copy must be `open`.** A settlement may displace a contestant's copy only when it is `open` along the
  closure without the member and the settler. Otherwise the closure is refused `override_not_permitted`, and the
  detail says that no settlement can displace it: keep only one holder in the activation's closure, or ask the author
  to open it.
- **A holder does not settle.** A settlement declared by a pack that holds the artifact is refused
  `pack_sibling_conflict`; declare a replacement instead.
- Packs that change one artifact with graph `overrides` edges contest the same way, apart from its holders, and are
  settled by the same entry form.

## Presets

A preset id held by two packs follows the same order. The copy whose selection applies is that of the holder that
builds on every other holder, and that holder names each copy it directly replaces with a preset replacement entry:

```yaml
overrides:
  - preset: default
    replaces: 01ARZ3NDEKTSV4RRFFQ69G5FAV   # the pack_id of the pack you build on whose copy you replace
    version: "1.0.0"
```

Without the entry the closure is refused `pack_sibling_conflict`. The entry replaces the selection only: the must-have
items of every governing copy in the closure, the replaced one included, stay on the floor. Two packs that hold one
preset id and do not build on each other are refused, and no entry settles them.

## Read a refusal

A composition refusal is not retryable. Its status depends on who proposed the closure
([ADR-0056](/adr/0056-a-refusal-code-may-declare-a-status-per-operation/);
[HTTP status codes](/development/http-status-codes/)):

- **500** on a read, and on a write over stored packs it did not change (the offering, the composed reads, an
  activation write that keeps its packs): the configured packs do not compose, not the request. The exception is
  `pack_sibling_conflict`, which an activation create or replace always answers `422`, a replace that keeps its packs
  included (ruling B3-5, #704).
- **422**, with the same code, before anything is written, where the request proposed the closure: a whole-pack
  registration, a per-artifact or relationship write or removal ([What a registration is refused
  for](#what-a-registration-is-refused-for)), and an activation create or replace that names other packs. Registering a
  relationship answers its `to` that the compose cannot resolve this way too (`pack_reference_pack_missing`,
  `pack_reference_unqualified` or `pack_reference_artifact_missing`).

Each refusal carries a detail in words and a `packs`
member, a list of `{descriptorPackId, packId, name}` that names the packs involved, the violating pack first.
`descriptorPackId` is the `pack_id` its `pack.yaml` declares and `packId` the identifier it is configured under, the one
the pack-scoped paths take.

A broken compose refuses the reads over it, such as the walk that follows references, and the offering lists it in
`refusedClosures`. A pack-scoped
read of one artifact by id still answers, so you can inspect a broken pack.

A pack the service cannot read is a different refusal, `pack_unreadable` (also 500). When an artifact file or a graph
file of a pack is invalid, `GET /offering` lists that pack, and each pack that builds on it, in `refusedClosures` and
serves the others. When its `pack.yaml` is missing or invalid, malformed `depends_on` ranges, `requires_core` or
`pack_version` included, the whole offering is refused, the same verdict validate mode gives. A pack-scoped read of an
artifact that is readable still answers. See
[Complete and partial answers](/architecture/complete-and-partial-answers/).

| Code | Cause | Fix |
|---|---|---|
| `pack_dependency_cycle` | `depends_on` and `parent_pack` edges lead from a pack back to itself, or a pack names itself as its parent. The detail names a pack on the cycle and the cycle path. It is judged first: a closure with a cycle reports nothing else. | Remove an edge to break the cycle; a shared base belongs in a pack both depend on. |
| `pack_dependency_unknown` | A `depends_on[].pack_id` names no configured pack. `missingPacks` holds that id. | Correct the ULID, or configure the dependency's pack. |
| `pack_dependency_out_of_range` | The held version misses the range, or two ranges on one dependency share no version. A malformed range is not this code: it makes `pack.yaml` unreadable (`pack_unreadable`). | Widen the range, update the held pack, or align the dependents' ranges. |
| `pack_parent_unresolved` | `parent_pack` names no configured pack. `missingPacks` holds that id. | Correct the ULID, configure the parent pack, or set `parent_pack: null`. |
| `pack_duplicate_id` | Two packs declare the same descriptor `pack_id`. | Give each pack its own ULID; a copied `pack.yaml` is the usual cause. |
| `pack_name_conflict` | Two packs declare the same `name`. | Rename one. Names are the qualifier of references and are unique without exception. |
| `pack_sibling_conflict` | Holders (or changers) of one artifact id none of which builds on all the others, with no counting settlement; settlers that disagree; a holder that redefines a copy of a pack it builds on without a replacement entry; a replacement or settlement entry that cannot stand; or two packs that hold one preset id unordered, or a dependent's preset copy without a preset replacement entry. The detail names the packs and says which. | Declare `depends_on` between the contestants, a [replacement entry](#replace-an-artifact-of-a-pack-you-build-on), or a [settlement](#settle-a-contest) from a pack that builds on all of them. |
| `pack_reference_unqualified` | A bare edge end names an artifact only another pack holds. | Write it `<pack-name>::<urn>` and depend on that pack. |
| `pack_reference_pack_missing` | A qualified reference names a pack outside the referring pack's own `depends_on` closure. | Add a `depends_on` on that pack, or correct the name. |
| `pack_reference_artifact_missing` | A qualified reference names a pack in the closure, but that pack holds no such artifact. Also: a preset item or a `policy.yaml` lock names an artifact the closure holds only under another case (`directive_001` for `DIRECTIVE_001`); ids are matched exactly, so it would govern nothing (operator ruling of 2026-11-06). | Correct the URN or the id to the declared spelling, or reference the pack that holds it. |

## Register a pack

A whole pack is registered in one request, and the service then holds exactly that pack, less the files it reports as
not held. An artifact, an edge, a preset item or a file the upload does not carry is gone. This differs from core, which merges per artifact
([DIV-601](/conformance/divergence-register/#div-601-a-registration-replaces-the-stored-pack)). The per-artifact and
per-relationship writes stay for a small change.

Registration is off by default (`charter.registration.enabled`). While it is off, every registration and both removals
(`DELETE` of an artifact and of a relationship) answer `503 pack_source_unavailable`. Every pack, the foundation
packs included, is registered, written per artifact or relationship, removed and read by the same rules below
([ADR-0094](/adr/0094-the-pack-level-decides-no-write-registration-or-read/)). The
location still does: a pack the service does not own, because its entry is a link or its directory lies outside the
configuration root, is read-only through the service on every write (see [Removing a pack](#removing-a-pack)). A
replace keeps the stored pack's `pack_id`: an upload that declares another is refused `422 validation_failed`. Its
`pack_level` label may change, like any authored text ([ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/)). The operator settings are in
[Building the service](/guides/service-build/#registering-packs).

1. **Send the pack.** Either `PUT /packs/{packId}` with the pack directory as one archive (gzip tar or zip, at most
   32 MiB), or `POST /packs` with a source: an allowlisted https archive, a git repository and ref, or a path under a
   configured root. An oversized body is `413` and a wrong media type or magic bytes is `415`, both before a
   registration exists. The service answers `202` with a status and a `Location`.
2. **Poll the status.** `GET /pack-registrations/{registrationId}` shows `pending`, `running`, `succeeded` or `refused`.
   A refused registration answers `200` here, with its problem in the body. A succeeded one carries the pack, its
   `outcome` (`created`, `replaced` or `unchanged`) and its `notices`. The status is kept for one hour, at most 1,000
   entries, and a restart forgets it (`404 registration_not_found`). Send the pack again: the version rule makes that
   safe.
3. **Read the pack.** `GET /packs/{packId}` answers the stored pack, with its revision as the `ETag`.

Rules of the request:

- `If-Match` with a pack revision is optional. Without it the last writer wins on the whole pack. A stale one is `412`
  at once, before any registration exists. `If-None-Match: *` makes the request create-only.
- A source registration records its source in the status. `source.url` keeps no query, no fragment and no user
  information. For a git source, `source.commit` is the commit the ref resolved to.
- For `POST`, the `name` in the pack's `pack.yaml` must equal the target `packId`. For `PUT` it need not.
- A git ref that is a branch needs a commit, or `If-Match`, or `If-None-Match: *`, else `428`. A tag, a commit id and a
  branch with a commit need none of them.
- A file that is not pack content is not held and not refused: a file an `exclusions` rule of `file-kinds.yaml` names
  (a `README.md` beside a mission type, `plan-field-declaration.yaml`, a hidden file under `assets/`), and a Markdown file
  that no rule models (an author's `docs/notes.md`), and any other file nothing models (`notes.txt`, #554). The service
  removes it before it commits, and reports it in the answer's `diagnostics` as a `file_not_held` warning whose `detail`
  names the file and the reason (`no pack file kind models this file` for a file nothing models).
- The pack document is `README.md` at the pack root. The retired `pack.md`, `PROVENANCE.md` and `org-charter.yaml`, and a
  root file that differs from a rule's file only in letter case (`Readme.md`), are refused by name with violation code
  `retired`. A `pack.yaml` that declares `active_charter` is refused as unreadable: one `pack_unreadable` violation at
  `pack`, whose detail names the undeclared key; the pack's other faults show only once the key is removed. To require artifacts of an
  organization's projects, see [Enforce presets on an organization's projects](/guides/enforce-org-presets/).
- The notices list the must-have items the write added to or took off the required floor, and the artifacts it put under
  or released from a lock. They name activatable kinds only. An entry of another kind (a template, an asset, a guard, a
  lifecycle) is left out and logged at WARN with its URN. Issue
  [#417](https://github.com/open-kitty/spec-kitty-charter/issues/417) tracks widening the kinds.

Limits of the queue. Two registrations run and eight wait. A ninth waiter is refused `503` with `Retry-After`. The
90 second deadline of a registration counts the time it waits in the queue, not only its run. A registration takes its
slot only after the service has read the whole body, so a slow upload holds no slot while it arrives and cannot make other
callers get `503`; the queue and the `If-Match` are judged again then. At most ten uploads may be open at once: the
eleventh is `503` with `Retry-After`, and a finished upload frees its place. The service refuses before it reads the body
when the declared length is over 32 MiB (`413`), ten uploads are open or the queue is full (`503` with `Retry-After`),
the `If-Match` is stale (`412`) or the volumes lack room for it and for what the uploads already open will write
(`503 pack_storage_full`). A registration needs about three times its archive in free space: the
archive, the tree it expands to and the copy made beside the pack, each at most 32 MiB.

## The version rule

A replacement moves the version forward ([ADR-0081](/adr/0081-pack-uninstall-and-the-version-order/) decision 2).
`pack_version` is a PEP 440 version, and versions order by PEP 440 public-version precedence.

- Sending the content that is stored (the same revision) ends `succeeded` as `unchanged`, whatever the version says.
- Otherwise the replacement's `pack_version` must be newer than the stored one. An older or equal version is refused
  `409 pack_version_conflict`, and the detail names both versions. A local segment (`+local`) does not order: `1.0+a`
  to `1.0+b` with other content is refused.
- One same-version upload is accepted: the content the history recorded for the stored version (its
  `registeredRevision`). It **restores** the pack: every other check of a replacement runs, and the job ends `replaced`
  with `previousVersion` equal to `version` ([ADR-0093](/adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version/)).
- A restore over a `modified` pack **discards the changes** the per-artifact and relationship writes made, and they
  cannot be recovered from the service: the history keeps only the first revision recorded for a version. A change of
  bodies only names no activation, so its notices can be empty, but the result says what it replaced:
  `previousRegistrationState` is `modified`, and `previousRevision` names the revision whose changes were discarded.
  `If-Match` is optional, so a sync or a CI job that re-sends the registered archive still discards a hotfix; check
  `previousRegistrationState` in its result to find out. To protect the changes, read the pack's `registrationState` before you send, or send `If-Match` with the
  revision you last read: the service compares it with the stored pack's current revision, so after a granular write
  a stale one is refused `412`.
- A replace reports the version it moved from as `previousVersion`, and the revision and `registrationState` of the
  pack it replaced as `previousRevision` and `previousRegistrationState`.
- The service keeps every `(pack_version, revision)` a pack name was registered with, in a history beside the packs.
  A version the history holds with other content is refused `409 pack_version_conflict`, whether or not it is the
  stored one. Labels match by PEP 440 equality, so `1.1` and `1.1.0` are one label.
- An older version is judged after the `If-Match` and `If-None-Match` preconditions, so a stale precondition answers
  `412` first. The label rules (the same version, or one the history holds, with other content) run before them.
- The label rule runs before the `If-Match` precondition. After a per-artifact `PUT` moved the revision, a re-send of
  the registered archive is a restore, and a re-send of other content with the same `pack_version` answers
  `409 pack_version_conflict`, not `412`. The `412` race needs a new version.
- When the service records a lost history entry, the entry carries the time of the repair, not of the lost
  registration. It records only a `pack_version` the history does not hold at all.
- A version history that cannot be read is never read as empty. Every upload that passes the earlier checks (the
  location, the pack identity and validation, which keep their own refusals) is refused `500 pack_unreadable`, a dry
  run included. A re-send of the stored content is no exception: matching content does not establish that the pack
  is registered when its history cannot be read. Nothing is written; the stored pack and its history stay as they
  are.
- The location is judged first, before the pack identity, the `unchanged` answer and the preconditions. A replace of
  a pack in a pack domain linked out of the configuration root, which is read-only through the service (ADR-0094), is
  refused `500 pack_unreadable`, also when it re-sends the stored pack or sends a stale `If-Match`: it answers neither
  `unchanged` nor `412`. Nothing is written. Whether that order should change is open
  ([#844](https://github.com/open-kitty/spec-kitty-charter/issues/844)).

To go back to older content, publish it under a newer version, or remove the pack and register the older version.
The history still holds that version, so the older version is accepted only with the very content it was registered
with.

## Upgrade a stored pack to schema_version 2.0

After the service is upgraded, a stored pack whose `pack.yaml` does not declare `schema_version: "2.0"` (an older or
unversioned descriptor, or an old `overrides` entry with no `version`) refuses every closure that holds it
`pack_unreadable` (`500` on a read, `422` where a write proposes the closure), with the violation at `/schema_version`
and a detail that names the remedy: "`pack.yaml` of `<pack>` declares schema_version `<value or none>`; this service
reads 2.0 (ADR-0095). Register this pack's schema_version 2.0 release, at a newer pack_version, or remove the pack." A
closure that does not hold the pack is not judged.

- **Register its 2.0 release over it.** `PUT /packs/{packId}` or `POST /packs` with the pack's 2.0 descriptor at a newer
  `pack_version`. The service reads only the stored pack's raw `pack_id`, `name` and `pack_version` to judge the
  replace, nothing else of the old descriptor. When the stored `pack.yaml` has no `pack_id` that is a ULID, or no
  `pack_version` that is a PEP 440 version, the replace is refused `409 registration_conflict`, naming the remedy:
  remove the pack, then register it.
- **Dependencies first.** A pack whose dependency is still pre-2.0 is refused `pack_unreadable`, naming that dependency,
  so register the packs in dependency order, as a pack set's release orders them. A write is not refused only because
  another stored pack that depends on it is still pre-2.0: the result's notices name such packs in
  `packsAwaitingUpgrade`, and their closures stay refused until they are upgraded too.
- **A read-only location** (a built-in location, or a pack domain linked out of the configuration root) cannot be
  registered over. Re-provision the location with the 2.0 release, outside the service.

There is no migration at start-up and no reader of the old shape.

## Whether a pack is the content registered for its version

`getPack`, the registration result, the offering and an activation's packs read answer `registrationState` and
`registeredRevision` for each pack ([ADR-0093](/adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version/)):

- `registered`: the stored revision is the one the service first recorded for the pack's `pack_version`;
- `modified`: it differs, after a per-artifact or relationship write, or an edit of the files on disk;
- `unrecorded`: the service holds no record of the version, as for a pack placed as files and never registered or
  written through the service. `registeredRevision` is then absent.

The state records what the service observed, not that the pack is an upstream release. Before its first write into a
pack whose version it has no record of, the service records the revision a registration of the pack's files would
store. A pack placed as files therefore reads `modified` after its first edit through the service, and uploading its
original files restores it. Registering the release archive of a pack placed in the form a registration stores (an Open
Packs release archive unpacked into the pack domain) answers `unchanged` and records that revision too, so the pack
then reads `registered`; a dry run records nothing. When the history cannot be read, the re-send is refused
`500 pack_unreadable` instead. Without a writable root, the service records nothing and the pack
stays `unrecorded`.

## Removing a pack

`DELETE /packs/{packId}` removes a registered pack whole (ADR-0081). Send the pack's `ETag` in
`If-Match`, or `*`.

- It is refused `409 pack_has_dependents` while another pack declares `depends_on` or `parent_pack` on it, a stored
  activation names it in its `packs`, or another pack's artifact refers to one of its artifacts. The refusal names
  every dependent; remove or change them first.
- An activation names its root packs, so any activation whose closure holds the pack names it or a pack that depends
  on it, and those dependents refuse the delete first.
- A pack in a read-only location, or a linked pack, cannot be removed (`409 registration_conflict`), whatever label it
  declares. A pack domain linked out of the configuration root is a read-only location (ADR-0094).
- A pack whose own `pack.yaml` no longer reads can still be removed; it is judged by its configured name. Any other
  pack that cannot be read refuses the delete `500 pack_unreadable`, since it might depend on the pack.
- The version history survives the delete, and the delete first records the pack's version in it if it held none. A
  re-install may take any version the history does not hold with other content.

## Dry runs

Add `?dryRun=true` to `DELETE /packs/{packId}`, `PUT /packs/{packId}` or `POST /packs` to see what the write would do
without making it. The same checks run under the same locks, and nothing is written or audited.

- The delete answers `200` with a `PackImpact`: `deleted`, or `refused` with the refusal the delete would answer.
- A registration's job ends `succeeded` with the outcome it would have had and `dryRun: true`, or `refused` with the
  same problem.

## What a registration is refused for

A registration, and every per-artifact write and removal, is judged over every closure the pack joins, as it will be
after the write. PR A is strict: the write is refused `422`, and nothing is written, when a closure no longer composes
(one of the [ten composition codes](#read-a-refusal)) or breaks a relation rule (`override_not_permitted`,
`enhances_cycle`, `conflicting_relations`, `self_override`, `override_cycle`). The detail names the packs. Core warns
here ([DIV-604](/conformance/divergence-register/#div-604-the-impact-check-is-strict-and-an-unreadable-pack-is-repaired-by-a-whole-pack-replace)).
The refusal is not repaired for you: the repair writes of [#404](https://github.com/open-kitty/spec-kitty-charter/issues/404)
are not applied.

- **A stored dependent that cannot be read** makes every registration of its ancestor fail `pack_unreadable`. Fix the
  dependent, or remove it.
- **A stored pack that cannot be read** is repaired by a whole-pack registration. A per-artifact write into it, or into a
  pack whose dependency is missing, is refused even when the write would repair it. The service salvages the
  stored pack for the diff. It reads the pack file by file: an artifact file counts by the id it declares and by the id
  its path names, and each readable entry of a graph file is an edge. An artifact the upload leaves out is a `REMOVE`
  through the gate and the check of inbound references. A dropped edge is a `RELATIONSHIP` write on its source. A stored
  artifact that does not bind counts as a `REPLACE`. When the set of stored artifacts cannot be determined at all, for
  example when the directory cannot be listed, the registration is refused `pack_unreadable`: the pack is never taken as
  empty.
- **The mutability policy** applies as for any write. Removing an artifact is a `REMOVE`, and each edge the write adds or
  drops is a `RELATIONSHIP` write on its source. An edge from a locked artifact of an ancestor pack is refused `409
  governance_policy_violation`.
- At start-up the service logs a WARN for each stored pack that its strict check would now refuse.

## Remove from a pack

Two `DELETE`s remove one thing from a pack without sending the pack again. Both are synchronous and need `If-Match`: a
quoted pack revision or `*`. Without it the answer is `428`, with a stale revision `412`. Both answer `200` with a
`PackContentRemoved` body and the new revision as the `ETag`, and both are strict as above (`422`). The body's
`notices` say what the removal changed: the must-have items and locks it removed and the stored activations whose
in-force set it changes, judged as a registration's notices are. A removal never refuses or changes an activation.
Its `_links` holds only `artifacts`, since what it removed is gone. The per-artifact and relationship writes answer the
same `notices`; a change of an artifact's body alone names no activation.

`DELETE /packs/{packId}/artifacts/{kind}/{artifactId}` removes the artifact, its companion files, its registered edges
and the preset items of the pack that name it. A preset key left with no item is deleted, because every preset list
needs an item. It refuses with:

- `404` by code, when the pack or the artifact is not there;
- `409 artifact_referenced`, while another artifact or pack refers to it. Another pack's preset item and a descriptor
  `overrides` entry count;
- `409 governance_policy_violation`, when an ancestor of the pack holds and locks the id;
- `409 registration_conflict`, when a graph document the author wrote names the artifact's node or an edge from it.

The artifact `DELETE` never rewrites an author's graph file. It does re-serialize a preset file when it removes a preset
item, so comments and formatting in that file are lost.

`DELETE /packs/{packId}/relationships?from=<ref>&to=<ref>` removes one registered edge, in either orientation. It
removes only from `registered.graph.yaml`, the file `PUT /packs/{packId}/relationships` writes.

- `404 relationship_not_found` when no graph document and no derived relation joins the pair.
- `409 relationship_not_registered` when an author wrote the edge into a source shard or `drg/fragment.yaml`, when a
  component derives it, or when the pair is held both there and in the registered file. Register the whole pack to
  change it.
- `409 governance_policy_violation` when the edge's source is a locked artifact of an ancestor. A whole-pack replace is
  refused for dropping that edge, and so is the `DELETE`.
- A reference that names a pack matches only an edge end that names the same pack. With the edges `A` to `base::X` and
  `A` to `other::X`, a `DELETE` naming `base::X` removes that one. A reference that names no pack matches by its URN.
  A reference that names a pack does not match an edge end written without one.

Known gaps:

- `pack-manifest.yaml` is not updated by a per-artifact write or a `DELETE`. Its hashes go stale, and after a `DELETE` it
  still lists the removed file. Reads do not verify the manifest. A round trip and validate mode report it.
- A `DELETE` is judged on the facts overlay. The edited tree is not read again.
- A per-artifact `PUT` with `If-Match: *` satisfies the `428` requirement.

## A cascading deactivate (A13)

A cascading deactivate of `t` removes `t` and what its walk reached, unless something else that is active keeps it.
The service does not remember the selections before the select. So a select of `t` followed by a deactivate of `t`
does not always restore the earlier set: an artifact that was selected before, and that the walk reached, is removed.
Decision `DM-01M6RA8XSM9CZZX1ADX6G80T3X`; see also `depth` in the [activation changelog](/changelog/2026-11-07-a0-kind-model/).

## Ship a routing catalog

A routing catalog says which models suit which task types
([ADR-0080](/adr/0080-the-routing-catalog-kind-and-the-model-recommendation/)). It is the artifact kind
`routing_catalog`, one file per catalog at `routing_catalogs/<id>.routing-catalog.yaml` in the pack, listed in the
pack's manifest like any other artifact. It declares its task types, its models (each with a fit per task type and a
cost tier), a routing policy (an objective, weights and per-task-type tier caps) and its sources.

- **Replacement.** A catalog is replaced by its id, as any artifact: a pack that builds on the pack holding
  `default` replaces it whole with a replacement entry. A catalog its pack's `policy.yaml` marks `locked` cannot be
  replaced by a pack that builds on it; one marked `open` can.
- **One in force.** An activation selects the catalog it uses (`"selected": {"routing_catalog": ["default"]}`), or a
  preset lists it in `activated_routing_catalogs`. The recommendation reads exactly one catalog in force: none is
  `409 routing_catalog_not_in_force`, and two are `409 routing_catalog_conflict`, naming both.
- **A step's tier.** A mission step may declare `model_tier` (`low`, `medium`, `high` or `premium`), the tier of
  model it advises. A request's `modelTier` overrides it.
- **Advice only.** `getModelRecommendation` ranks the catalog's models for a task type and flags each against the
  tiers in play; it never hides a model and never enforces a choice. The client picks.

## See also

- [HTTP status codes](/development/http-status-codes/): the 422 a relationship registration answers, and the statuses of registration and removal.
- [Building the service](/guides/service-build/#registering-packs): the operator settings for registration and its sources.
- [Divergence register](/conformance/divergence-register/#registration-div-601699-adr-0065): where registration differs from core.
- [Changelog: pack registration](/changelog/2026-11-07-a-pack-registration/).
- [Descriptors](/architecture/descriptors/#packyaml--pack-descriptor): the `pack.yaml` fields.
- [Enforce presets on an organization's projects](/guides/enforce-org-presets/): a governing preset and `policy.yaml`, in
  place of the retired `org-charter.yaml`.
- [Resolution model](/architecture/resolution-model/): where the compose sits in the pipeline.
- [Changelog: pack composition](/changelog/2026-11-03-pack-composition-depends-on-and-resolver/).
