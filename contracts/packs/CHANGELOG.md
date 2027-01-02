# Changelog

All notable changes to the packs contract are recorded here, newest first. The packs contract is
everything under `contracts/packs/` that a reader of packs depends on: `file-kinds.yaml`, the JSON
Schemas under `schemas/` (the pack-document structure schema among them), the classifier
conformance cases under `conformance/` and the interface schemas under `interfaces/` (the executable-asset interfaces and the built-in guards' config schemas). A change to any of those
files adds a line to the top section in the same pull request.

From `0.2.0` on the packs contract has the version of every other artefact of a Charter release
(ADR-0103), tagged `v<version>`: the top heading below equals `info.version` of
`../charter/openapi.yaml`, and the build refuses any other. The version can therefore move when nothing here
changed; the section then says so. Up to `0.1.0-rc.8` it was versioned on its own changes and tagged
`contract-packs-v<version>`.

The rules are those of the charter contract (ADR-0022): an unreleased version carries `-SNAPSHOT`;
while the major is 0 a minor may break and a patch may not, and a minor bump over a release holds a
`### Breaking` subsection that lists each break, or says that nothing here breaks. The release procedure is in
`docs/guides/service-build.md` ("Release a version"), and `docs/guides/pin-the-packs-contract.md` says how a
consumer pins and checks a release.

## 0.4.0-SNAPSHOT

The work after the final `0.3.0`.

### Breaking

- **For packs, nothing.** The number moves with the charter contract, whose new `base` breaks a strict client. A pack that
  conforms to `0.3.0` conforms to `0.4.0`.

### Added

- **An expected input or output may declare `base: project`** (`mission-type.schema.json`, ADR-0106): its `path_pattern`
  then starts at the root of the project. Without it, the pattern starts at the mission's own directory, which the schema
  now says. An executor that does not know `base` refuses the definition or looks in the wrong place, so check yours
  before you use it.

## 0.3.0

Released with every other artefact of Charter as `v0.3.0` (ADR-0103). The packs contract itself did not change.

### Breaking

- **For packs, nothing.** The number moves with the charter contract, whose new `title` breaks a strict client. A pack that
  conforms to `0.2.0` conforms to `0.3.0`.

## 0.2.0

The first final release of the packs contract, tagged `v0.2.0` with every other artefact of Charter (ADR-0103). It
follows the release candidate `0.1.0-rc.8`: the number moves to the one all artefacts share, and there is no final
`0.1.0`. A pack that conforms to `0.1.0-rc.8` conforms to `0.2.0`.

### Breaking

- **For packs, nothing.** For a reader that pins this contract: the release is tagged `v0.2.0`, not
  `contract-packs-v0.2.0`, and `RELEASE.json` names that tag. A reader with a closed lifecycle state schema adds the
  optional `incorporation` below.

### Added

- **A lifecycle state may declare `incorporation: excluded`** (`lifecycle.schema.json` `State`, ADR-0099): the
  contribution of a work package that stands there is not to be incorporated. It is independent of `terminal` and
  `outcome`. A state that a transition carrying `executor_action: land` enters or leaves cannot declare it. Nothing a
  `0.1.0-rc.8` pack declares is refused.

## 0.1.0-rc.8

What changes for a pack author or a reader of packs:

- **A built-in guard declares review independence** (`builtin:review-independent`, #897). The entry's `config` states
  the separation rule (clauses over `role`, `profile` and `tool`) and names the reviewer, implementer and restarting
  events; its config schema is the packs contract's, `interfaces/builtin-review-independent.config.schema.json`.
- **A reader with a closed list of built-in ids adds `review-independent`.**
- **A lifecycle transition that names no event is taken on `next`**, as the schema now says.

The eighth release candidate, cut together with the charter contract release candidate `0.2.0-rc.13` and the service
release candidate `0.1.0-rc.13`, which bundles it. It collects the changes made since `0.1.0-rc.7`. The `### Breaking`
below lists what breaks against `0.1.0-rc.7`, for readers only: nothing a `0.1.0-rc.7` pack declared is refused. A
consumer that moves its pin from that candidate (Open Packs' pin and doc-kitty's vendored snapshot among them) adds
the built-in id in the same change.

### Breaking

- **`builtin:review-independent` joins the closed list of built-in guards** (`guard.schema.json` `implemented_by`;
  ADR-0054, Amendment 2026-12-26). A reader with a closed list of built-in ids must add it: it refuses a pack that
  declares the guard until it does. Nothing a `0.1.0-rc.7` pack declared is refused.

### Added

- **A built-in review-independence guard** (#897): `builtin:review-independent` passes when every actor of the
  subject's recorded transitions whose event the config names as a reviewer event is separated from every actor of
  an implementer event, under a separation rule the config states: clauses over the actor dimensions `role`,
  `profile` and `tool`, each needing at least one to differ. The guard knows no lifecycle words: the config names
  the events, and `since_events` the events that restart the history it reads. Its config schema is the packs
  contract's, `interfaces/builtin-review-independent.config.schema.json`, whose descriptions state the evaluation: a
  guard implemented by it declares no `config_schema` (refused at load), and every entry naming it must state a
  config that fits the published schema and names only events the guarded subject's transitions are taken on (`next`
  always allowed), so a misspelled implementer event cannot let a hand-off pass.
- **A lifecycle transition that names no event is taken on `next`** (ADR-0050 decision 8): the `lifecycle.schema.json`
  `event` description now says so, as the mission type's step transition already did. Nothing changes in what loads.

## 0.1.0-rc.7

What changes for a pack author or a reader of packs:

- **A lifecycle transition may declare the authority taking it requires** (`authority`, a role token), for example
  `authority: operator` on a `cancel` edge. It names a kind, never a holder.
- **A step's `role` is the authority kind its decisions require.** Its shape is unchanged.

The seventh release candidate, cut together with the charter contract release candidate `0.2.0-rc.12` and the service
release candidate `0.1.0-rc.12`, which bundles it. It collects the changes made since `0.1.0-rc.6`, which are additive:
nothing a `0.1.0-rc.6` pack declared is refused, so no `### Breaking` is listed. A consumer that moves its pin from
that candidate (Open Packs' pin and doc-kitty's vendored snapshot among them) gains the field.

### Added

- **A lifecycle transition may declare the authority taking it requires** (`authority`, ADR-0097 decision 2): a role
  token with the constraints of a mission type step's `role` (`lifecycle.schema.json` `RoleToken`, so `generic` is
  refused). It names the kind of authority, never a holder, and a `"*"` or list `from` carries it onto every edge it
  expands to. A step's `role` is the authority kind its decisions require (decision 1); the mission type schema's `role`
  descriptions say so, and its shape is unchanged. Nothing a `0.1.0-rc.6` pack declared is refused.

## 0.1.0-rc.6

What changes for a pack author or a reader of packs:

- **A lifecycle transition may carry actions** (`on_transition`): an executor action from a closed list (first
  `land`), a code asset run to `action/1`, or an event to emit, which must resolve against an event registry of the
  `depends_on` closure.
- **The event registry is a kind** (`event_registries/<id>.event-registry.yaml`). A reader with a closed list of
  kinds adds `event_registry`.
- **A guard or a run may name another pack's asset** (`<pack>::asset:<id>`) in the `depends_on` closure.
- **The guard/1 and action/1 interfaces are published** under `interfaces/`, and are frozen with the rest of the
  packs contract. A guard reads its execution-time input from `parameters`, under the key names its pack's guidance
  publishes.

The sixth release candidate, cut together with the charter contract release candidate `0.2.0-rc.11` and the service
release candidate `0.1.0-rc.11`, which bundles it. It collects the changes made since `0.1.0-rc.5`. The `### Breaking`
below lists what breaks against `0.1.0-rc.5`; a consumer that moves its pin from that candidate (Open Packs' pin and
doc-kitty's vendored snapshot among them) applies them in the same change. No schema narrows what `0.1.0-rc.5`
accepted: a pack registers unchanged unless it holds a file named `*.event-registry.yaml`, which is now read as an
event registry and validated as one.

### Breaking

- **The guard/1 input is the published `interfaces/guard-1.input.schema.json`** (ADR-0054 decision 4, amended and
  accepted 2026-12-25): `interface`, `definition`, `config` and `parameters`, and nothing beside them. The work-package
  id, the repository root and the changed files that decision 4 listed are no longer fixed keys: a guard that needs
  one reads it from `parameters`, and its pack's guidance names the key. A guard asset that reads them as top-level
  keys must move to `parameters`.

- The `event_registry` kind (ADR-0051) joins the closed lists of kinds: `file-kinds.yaml` `node_kinds` and
  `artifact_kinds`, the `pack-manifest` constituent kind enum and `policy.schema.json` (`kind_defaults` and the
  per-artifact key pattern). A reader with a closed list of kinds must add it.

### Added

- **A lifecycle transition may carry `on_transition`** (ADR-0096, ADR-0050 decision 15): an ordered list of actions,
  each exactly one of `executor_action: <id>` (with an optional `config`), `run: {asset, config?}` or `emit`.
  - `executor_action` names an action the executor performs with its own code. Its ids are a closed list in
    `lifecycle.schema.json`, first `land`; an id outside it is refused with the violation `executor_action_undeclared`.
    It is an authored invocation of an execution capability, not a special meaning attached to 'approved' or 'done'; Core remains responsible for safe incorporation and truthful recording of the operation's outcome; a failed operation must not falsely record successful completion.
  - `run` names a code asset with an `executable` block, `asset:<id>` in the lifecycle's pack or `<pack>::asset:<id>`
    in its `depends_on` closure, run by the client to `action/1` behind the trust policy (ADR-0053 decision 17). A
    guard's `implemented_by` may name another pack's asset the same way (ADR-0054 decision 11).
  - `emit` names an event type as `{namespace, type}`, the preferred form, or as the joined identifier, which only the
    registries in force can split (its type part, as the tuple's `type`, starts with a letter). Either form is kept as written; it must resolve to exactly one entry of a registry in
    the lifecycle's pack's `depends_on` closure, or the pack is refused with the violation `event_unresolved`
    (Operator, 25 December 2026).
- **The guard/1 and action/1 interfaces are published** (`interfaces/`; ADR-0054 decision 4 as amended 2026-12-25): the input object has three parts. `definition` is what the resolved definition declares (the guard or the
  asset, the mission type, the lifecycle or step, `from`, `to`, `event`). `config` is the entry's authored
  configuration. `parameters` is the executor-supplied execution-time input, generic key-value pairs whose key names
  the pack's guidance publishes. The guard/1 output schema states the verdict and findings ADR-0054 already decided.
- **An event registry** (ADR-0051): `event_registries/<id>.event-registry.yaml`, schema `event-registry.schema.json`, a
  list of `{namespace, type, name}` entries, with the `files` rule `**/*.event-registry.yaml` that maps a registry to it
  and its classifier case. Not activatable. Two entries of one registry may not join to one identifier. Two registries of
  a compose that claim namespaces equal or nested on a dot boundary are refused with the violation
  `event_namespace_overlap`.

## 0.1.0-rc.5

What changes for a pack author or a reader of packs:

- **Packs compose by dependency, not by level** (ADR-0095). A descriptor is `schema_version: "2.0"`, and every earlier
  descriptor is refused: move each `pack.yaml` to 2.0 and re-register it. `pack_level` is an optional label that
  decides nothing. A pack that replaces or redefines another pack's artifact depends on that pack and names it in an
  `overrides` replacement entry; a settlement names the `version` of its member and displaces only an `open` copy.
- **The file kind `org-fragment` is now `drg-fragment`** (`schemas/drg-fragment.schema.json`).
- **The required floor keeps every upstream must-have item:** a dependent's copy of a preset can add items, not drop
  one.
- **`end` is refused as a step id:** rename a step or on-demand step that uses it.
- **A mission type may reference its work-package lifecycle,** and its steps declare transitions, Work Package moves
  and completion. They are validated per pack and at composition, and the charter contract `0.2.0-rc.9`'s
  mission-type reads serve the definition they make, resolved (ADR-0089 decision 11): a lifecycle and its guards are
  served inside the definition of a mission type that references the lifecycle.

The fifth release candidate, cut together with the charter contract release candidate `0.2.0-rc.9` and the
service release candidate `0.1.0-rc.9`, which bundles it. It collects the changes made since `0.1.0-rc.4`. The
`### Breaking` below lists what breaks against `0.1.0-rc.4`; a consumer that moves its pin from that candidate
(Open Packs' pin and doc-kitty's vendored snapshot among them) applies them in the same change. No release of Open
Packs up to `v0.3.0` reads under it: their descriptors are `schema_version` `1.0`.

### Breaking

- `pack-descriptor.schema.json`: an `overrides` entry is a replacement (`artifact`, `replaces`, `version`), a preset
  replacement (`preset`, `replaces`, `version`) or a settlement (`artifact`, `member`, `version`); the old
  `{artifact, member}` entry is refused (ADR-0095). `schema_version` is required and is `2.0`: every earlier
  descriptor, `"1.0"` or unversioned, is refused, with no reader of the earlier shape. The file kind `org-fragment` is
  now `drg-fragment` (`schemas/drg-fragment.schema.json`). `pack_level` is an optional free-text display label (at
  most 64 characters, one line, not blank) that decides nothing, no longer an enum and no longer required with
  `depends_on`.
  An override's `version` must be a PEP 440 version, or the descriptor is refused. Within one descriptor, an entry
  is unique per artifact and member (a settlement), per artifact and replaced pack (a replacement) and per preset
  and replaced pack (a preset replacement), and one artifact never carries both a replacement and a settlement; the
  earlier rule of one entry per artifact is gone, so one pack may settle two contests of one artifact.
  Every `pack.yaml` moves to `schema_version: "2.0"` and gives each settlement the `version` of its member; Charter's
  own fixtures were moved by `scripts/migrate/s2_descriptor_2_0.py`.
- Composition follows the `depends_on` and `overrides` entries, not `pack_level` (ADR-0095). A pack whose copy of an
  artifact replaces the copy of a pack it does not depend on is now refused (`pack_sibling_conflict`): declare
  `depends_on` on that pack and a replacement entry for the artifact. A pack that holds an id a pack it builds on
  holds needs a replacement entry naming that pack, or it is refused the same way.
- A settlement entry may displace only a copy that is `open` along the closure (DC-5): one whose displaced copy is
  `extendable` or `locked` is refused `override_not_permitted`, and no settlement can pass that contest. A copy with
  no policy entry is `open`; the foundation pack's `policy.yaml` declares `extendable` kind defaults, which reach the
  copies the foundation pack and the packs it builds on hold, so a settlement over such a copy, of a kind those
  defaults cover, is now refused unless that copy is marked `open`. Keep one holder in the closure,
  or have the displaced copy's author open it.
- The required floor is the union of the must-have items of every governing preset copy in the closure (DC-2): a
  preset replacement selects the dependent's copy, but both copies' must-have items stay required, so a dependent's
  copy can add must-have items and can no longer drop one. To stop requiring an upstream item, change the upstream
  pack's preset, or leave that pack out of the closure.
- **`end` is refused as a step id** (`mission-type.schema.json`, ADR-0050 decision 8): it names the end of the
  Mission in a step's `transitions`. A mission type with a step or an on-demand step whose id is `end`, which earlier
  releases accepted, is refused at registration: rename the step.

### Added

The fields below are validated per pack and at composition, and the charter's mission-type reads serve the
definition they make, resolved (ADR-0089 decision 11; see the charter contract's `## 0.2.0-rc.9`).

- **A mission type may reference its work-package lifecycle** (`work_package_lifecycle: {lifecycle, add_guards?}`).
  The reference is the lifecycle's bare id, or `<pack>::lifecycle:<id>` in a pack of the `depends_on` closure.
  `add_guards` adds guards to the lifecycle's edges for this mission type only. Leave the field out for none; Charter
  defines no default lifecycle (ADR-0089 decisions 1, 2, 6 and 10).
- **A step may declare the Work Package moves it performs** (`work_package_moves`) and when it is complete
  (`completes_when: {work_packages_in}`). Both need the mission type's `work_package_lifecycle` (ADR-0089 decisions 4,
  5 and 7). An on-demand step may declare both.
- **A step may declare its Mission-level transitions** (`transitions: [{to, event?, guard?}]`): to a step of the type
  or to `end`, with branches and back-edges and no action. A step without them goes to the next step in the list, the
  last to `end`. An on-demand step declares none, and `end` is refused as a step id (ADR-0050 decisions 8 to 11).
- **A step enhancement may add lifecycle guards** (`add_lifecycle_guards`) to the edges of its target mission type's
  work-package lifecycle, with or without prompt fragments (ADR-0089 decision 6). An enhancement that adds neither is
  refused.
- **A terminal lifecycle state may declare its outcome** (`outcome`): an optional, author-defined identifier of what
  ending in that state means. Only a terminal state declares one; no universal vocabulary applies (ADR-0089 decision
  12, answered by the Architect's ruling of 22 December 2026).
- `lifecycle.schema.json` no longer describes a lifecycle as a step's submachine (ADR-0089).
- **A lifecycle may name a guard of another pack** (`<pack>::guard:<id>`) in a pack of its `depends_on` closure,
  judged when the packs compose (ADR-0089 decision 10); earlier releases refused it at registration. For lifecycle and
  guard files, nothing an earlier release accepted is refused now: a pack registered with them needs no change, and its
  files are served inside the definition of a mission type that references the lifecycle.

## 0.1.0-rc.4

What changes for a pack author or a reader of packs:

- **A mission type may declare its requirement kinds** (`requirement_kinds`): each kind's ID prefix, the glossary
  term that defines it and how its coverage is treated (`gated`, `reported` or `untracked`). Leave it out for none; an
  empty list is refused (ADR-0092).
- **A wrapper skill's `expands_to` is structured:** a `consumer_command` (with an optional `instrument`) or a
  `program`, with optional `arguments`. `target` and `args` are gone, and a pack that writes them is refused.
- **An agent profile no longer takes `excluding`:** a profile that writes it is refused. Remove the key and
  re-register any pack stored with it.

The fourth release candidate, cut together with the charter contract release candidate `0.2.0-rc.7` and the
service release candidate `0.1.0-rc.7`, which bundles it. It collects the changes made since `0.1.0-rc.3`. The
`### Breaking` below lists what breaks against `0.1.0-rc.3`; a consumer that moves its pin from that candidate
(Open Packs' pin and doc-kitty's vendored snapshot among them) applies them in the same change.

### Breaking

- `agent-profile.schema.json`: `excluding` is removed, with no reader of the old shape: a profile that writes it is
  refused as an unknown key (ADR-0036). It was never applied, and an enhancer that declared one was refused; a
  specialization drops an inherited value by declaring the field without it (ADR-0078 decision 6). The Operator accepted
  its retirement on 2026-12-20 (Keystone decision D15; ADR-0078 decision 7 as amended). A pack already stored with `excluding` on an
  agent profile no longer reads, and is re-registered without it; no profile on Open Packs main or in its released
  archives writes it.
- `skill.schema.json`: a wrapper skill's `expands_to` holds exactly one of `consumer_command` (a command of the
  instrument that consumes the skill, with an optional `instrument` naming it) or `program` (any program), and an
  optional `arguments` list of opaque items. `target` (`builtin:<name>` or `cli:spec-kitty <args>`) and `args` are
  removed, with no reader of the old shape: a pack that writes them is refused. The charter describes the invocation
  and does not execute it (#807; the Architect's answers S2 and S3 of 2026-12-19, recorded in Wayfinder). The
  schema's description no longer calls a skill thin or the schema unchanged from core's.

### Added

- `mission-type.schema.json`: an optional `requirement_kinds` list, each kind `{prefix, term, coverage}` (`coverage`:
  `gated`, `reported` or `untracked`); absent means the type has no requirement kinds, an empty list is refused. The ID
  format is stated once, in `README.md`, "Requirement IDs" (ADR-0092). The field is optional, so every existing file
  stays valid.

## 0.1.0-rc.3

The third release candidate, cut together with the charter contract release candidate `0.2.0-rc.4` and the
service release candidate `0.1.0-rc.4`. It collects the changes made since `0.1.0-rc.2`. The `### Breaking`
below lists what breaks against `0.1.0-rc.2`; a consumer that moves its pin from that candidate (doc-kitty's
vendored snapshot among them) applies them in the same change.

### Breaking

- Schema `$id`s move to `urn:org.open-kitty:schema:` (operator decision, 2026-12-15: the spec-kitty.ai domain is
  gone). Every bundled schema's `$id` was `https://schemas.spec-kitty.ai/charter/packs/<kind>.schema.json` and is
  now `urn:org.open-kitty:schema:charter/packs/<kind>.schema.json`; a `$ref` that names another schema by its `$id`
  uses the URN. The service maps the new prefix onto its bundled copies, so nothing is fetched. A consumer that
  resolves or compares schemas by `$id` (doc-kitty's vendored snapshot among them) moves with this release.
- Applicable environments (I-1, mission i1-applicable-environments-01M9N4TN; Architect ruling A1
  (revised), 2026-12-12).
  - **Facets:** a pack may hold `facets.yaml` (`facets.schema.json`, file kind `facets`): facets with an id, a
    required `use` (`applicability` or `value-scoping`), cardinality `one` or `many` and declared values, or `extends`
    of another pack's facet, written `<pack>::<id>`, adding values. A registration that writes a condition on a
    `value-scoping` facet is refused 422 `validation_failed` with violation `applicability_facet_not_applicable_use`.
  - **Language is a facet:** `applies_to_languages` is removed from the tactic, styleguide, toolguide, procedure and
    agent-profile schemas, and a file that carries it no longer validates. All six doctrine kinds take `applicability`,
    a list of at most 64 conditions `{facet, any_of | none_of}` over declared facets, bare or `<pack>::`-qualified,
    each naming one to 256 values.
    A facet's and a value's `title` and a consideration's `text` hold a non-space character, and a facet name
    is at most 129 characters (a 63-character pack, `::`, a 64-character id).
  - **Guidance:** tactics, directives, styleguides, toolguides and procedures take `considerations` (ten optional
    sections, `contraindications` among them); a directive's `explicit_allowances` is a list or
    `{none_declared: {note, ref}}`; an empty `explicit_allowances` list is refused, the member being left out
    for an unspecified state.

- An agent profile's `specialization-context` loses `languages` and `frameworks` (I-1 A2, #712), in
  `agent-profile.schema.json`, and a profile that writes either no longer validates: the languages and frameworks a
  profile pertains to are its `applicability`, on the `language` and `framework` facets, and nothing selected on the
  rest of the context. The other members (`file-patterns`, `domain-keywords`, `writing-style`,
  `complexity-preference`) stay.

- An agent profile's references are patterned (#673; operator rulings of 2026-11-26), in `agent-profile.schema.json`.
  - **Directive codes:** a `directive-references` `code` is the directive's id, written
    `^([a-z0-9]+(-[a-z0-9]+)*::)?(directive:)?[A-Z][A-Z0-9_-]*$`. A short code such as `001` no longer validates.
  - **The other lists:** a `tactic-references`, `toolguide-references` or `styleguide-references` `id`, and a
    `collaboration.operating-procedures` entry, is its kind's id, bare or `<pack>::`-qualified, with the kind optionally
    written out (`<pack>::tactic:<id>`). Another kind written out no longer validates.
  - **The shared definition:** `$defs/ArtifactRef` is replaced by `TacticRef`, `ToolguideRef` and `StyleguideRef`, one
    per list.
  - **Packs stored before:** the service reads a stored pack without the schema. A stored bare short code names no
    artifact and is no fault, so a profile that writes a bare `001` keeps being served as it is, until the pack is
    registered again and the schema refuses the code; a stored qualified one (`foundation::003`) is refused
    `pack_reference_artifact_missing` by the reads that compose its closure, until the pack is registered again
    with the directive's id.
    A stored profile whose entry writes another kind, or names a pack past the pack-id cap, breaks the profile's
    invariant: the reads that build the stored pack's artifacts leave it out, recording an `artifact_schema_error` at
    its file, until the pack is registered again.
  - **Consumer impact:** a pack author, or a tool that writes or validates agent profiles against this schema, rewrites
    each short directive code as the directive's id (`"010"` becomes `DIRECTIVE_010`, `foundation::003` becomes
    `foundation::DIRECTIVE_003`) and stops naming `$defs/ArtifactRef`. spec-kitty-open-packs migrates its content in
    [spec-kitty-open-packs#356](https://github.com/spec-kitty/spec-kitty-open-packs/issues/356).
- The classifier judges a letter-case variant of a file in lower case (#661, operator rulings 2026-11-25 and
  2026-11-26; the cases of #645). Rule globs still match as written, but the rules are also run with the path and
  the globs in lower case, precedence included, and that run decides where it reaches another rule: an
  `exclusions` rule excludes the file whatever takes it as written, unless a `files` rule maps it; a `retired` rule
  refuses its family wherever it stands; and a `files` rule judges its kind over a `payloads`, `exclusions` or other
  `files` rule that takes it as written, so every spelling has its lower-case spelling's kind. Verdicts that change:
  - `core/missions/plan/templates/sub/ReadMe.md`, `core/assets/logos/ReadMe.md`,
    `core/templates/Plan-Field-Declaration.yaml` and `core/missions/plan/templates/Plan-Field-Declaration.yaml` were
    `template` or `asset-payload` payloads, held as bytes; they are excluded under their exclusion, not held.
  - `core/Assets/.DS_Store` was unmodelled (warned `file_not_held`); it is excluded under `*/assets/**/.*`.
    `core/Missions/Mission-Steps/README.md`, `core/Assets/logos/README.md` and
    `core/missions/plan/Templates/README.md` stay excluded, now under their exclusion's glob, no longer under the
    `ignored` rule `**/*.md`.
  - `core/assets/a.Step-Contract.yaml` was an asset payload; it is refused as retired under
    `**/*.step-contract.yaml`. `core/assets/a.Directive.yaml` was an asset payload; it is judged as a directive,
    against its schema.
  - `core/missions/mission-steps/ReadMe.md` and `core/mission-steps/templates/Plan-Field-Declaration.yaml` were
    refused as retired; they are excluded under their exclusion, as their lower-case spellings are.
  - `core/assets/.X.Asset.yaml`, `core/templates/.A.Tactic.yaml`, `core/missions/plan/.A.Tactic.yaml` and
    `core/missions/plan/steps/.X.Prompt.md` were excluded as hidden files; they are judged as their kind.
  - `core/presets/a.Directive.yaml` was a preset; it is a directive. `core/PRESETS/a.guard.yaml` was a guard; it is a
    preset.
  - A file a `files` rule maps under a retired directory spelled in another letter case was read as its kind; it is
    refused as retired, and the pack with it (`core/Mission-Steps/a.tactic.yaml`, `core/Mission_Types/a.directive.yaml`,
    `core/Missions/mission-steps/a.skill.yaml`).
  - `core/Mission_Step_Contract.graph.yaml` was read as a graph shard; it is refused as retired under
    `**/mission_step_contract.graph.yaml`. `core/a.Step-Contract.yaml`, `core/glossaries/x.Glossary-Pack.yaml` and
    `core/Mission-Steps/plan/specify.md` were unmodelled; they are refused as retired under their family's rule.

  Unchanged: a file no rule takes as written that only a `files` or `payloads` rule takes in lower case stays
  unmodelled (`core/toolguides/a.guide.MD`, `core/Missions/plan/steps/.x.prompt.md`, `core/Templates/spec-template.md`),
  and a root case variant keeps the code `case_variant`. Steps 3, 5 and 6 of the header of `conformance/classifier-cases.yaml` and the "Letter case" section
  of `file-kinds.yaml` state the rule. A consumer's classifier must follow (doc-kitty's port, open-packs'
  pack-doctor). The spec-kitty-open-packs content at the pinned `1692a3b` and the charter's example packs hold no
  file whose verdict changes.
- The pack-name part of a reference is a pack id (#582, ADR-0075 decision 2): a kebab slug, lower-case letters and
  digits in hyphen-separated runs, at most 63 characters, the id a pack is registered under.
  - The `<pack>::` qualifier of `graph-shard.schema.json` and `org-fragment.schema.json` (edge `source`, `target` and
    the term-target branch), of `glossary.schema.json` `see_also` and of `mission-type.schema.json` substep
    `candidates` is written `[a-z0-9]+(-[a-z0-9]+)*`. A qualifier with `_`, a leading, trailing or doubled hyphen no
    longer validates. The qualifiers of `guard.schema.json` `implemented_by` and `lifecycle.schema.json` guard `ref`
    were already written so.
  - The charter contract writes no lookahead, and the packs contract follows the same rule for the qualifier, so no
    schema caps it (a decision, though `glossary.schema.json` uses lookahead for its term parts): a
    pack name of more than 63 characters passes the schema, and the service refuses the pack at load.
  - The descriptor `name` (`pack-descriptor.schema.json`) is a pack id: `^[a-z0-9]+(-[a-z0-9]+)*$`, 1 to 63
    characters, where it was `^[a-z0-9][a-z0-9_-]*$` with at most 64. The service already required a source pack's
    `name` to equal its registered pack id (the kebab slug, not the descriptor `pack_id` ULID).
  - The lifecycle guard `ref` (`<pack>::guard:<id>`) is at most 135 characters, where it was 136: a pack id of 63, the
    separator and a guard id of 64.
  - A pack the service stored before this change with such a qualifier, or with a descriptor `name` that is no pack
    id, is refused by the reads that judge it until it is registered again.
  - A consumer rewrites a pack name that is not a pack id. The spec-kitty-open-packs census at `3bedeef` found none:
    24 pack names and 607 qualified references, all pack ids.
- `procedure.schema.json` and `styleguide.schema.json` drop `anti_patterns` and their `$defs` (`AntiPatternEntry`,
  `AntiPattern`) (ADR-0052 decision 16; #154): an anti-pattern is its own file, named by a `rejects` edge. Both roots
  stay closed, so a file that still carries the key is refused `artifact_schema_error`, unknown key `anti_patterns`.
  spec-kitty-open-packs' 60 styleguide and procedure files with inline blocks are refused at its repin until they are
  curated into anti-pattern files (ADR-0052 decision 15).

### Added

- The anti-pattern file (ADR-0052 decision 8, as amended by ADR-0053 decision 30; #154):
  `schemas/anti-pattern.schema.json`, closed, with `schema_version`, `id` (the file stem), `title`, `description`,
  `severity` (`smell`, `severe` or `breaking`, no default) and `bad_example` required and `good_example` optional, and
  the `files` rule `**/*.anti-pattern.yaml` that maps `anti_patterns/<id>.anti-pattern.yaml` to it, with its classifier
  case. No list of kinds changes: `anti_pattern` was already a node, artifact and fragment kind. A file such a rule
  maps was `unmodelled` (warned `file_not_held`) before, and is now judged.

### Changed

- The README and the comments of `file-kinds.yaml` and `conformance/classifier-cases.yaml` say that a root case
  variant (`Pack.yaml`, `Readme.md`, `PROVENANCE.MD`) is refused under the violation code `case_variant`, no longer
  `retired` (#624). The code is the charter contract's (`CharterRefusalCode`), and its change is breaking there. This
  contract's classification is unchanged: a case variant is still refused by name under the root rule whose file it
  differs from (ADR-0073 decision 3), and no conformance case asserts a code.

## 0.1.0-rc.2

The second release candidate, cut together with the charter contract `0.2.0-rc.3` and the service
`0.1.0-rc.2` (operator ruling, 2026-11-20). The changes below break `0.1.0-rc.1`: a consumer pinned to
`contract-packs-v0.1.0-rc.1` breaks when it moves its pin to this release, and must apply the
`### Breaking` entries below in the same change.

### Breaking

- A tension is spelled `tension` (#602, ADR-0045 decision 2): the `Relation` enum of `graph-shard.schema.json` and
  `org-fragment.schema.json` replaces `in_tension_with` with `tension`, so a pack file that writes `in_tension_with`
  no longer validates and the service refuses it at load. Each tension is written once, from the side the pack holds,
  or from the smaller bare URN when it holds both sides or neither; a pack that writes one twice, the other way round
  or from an artifact to itself is refused (`tension_duplicated`, `tension_orientation`, `tension_self`). A consumer
  rewrites every `in_tension_with` edge as `tension` (spec-kitty-open-packs #316).
- The file kinds say what the service holds (#554, open case 6): the `graph-shard` rule narrows from
  `**/*.graph.yaml` to `*/*.graph.yaml`, a shard at the pack root, and the `**/charter.yaml` rule is removed, so no
  pack file kind maps a `charter.yaml`. A shard below the root (`drg/<kind>.graph.yaml`, `graph/a.graph.yaml`) and a
  `charter.yaml` anywhere in a pack are `unmodelled`: warned as `file_not_held`, not held and not judged, where they
  were validated against `graph-shard` and `charter`. A `*.graph.yaml` under `assets/` or `templates/` is now that
  place's payload. The classifier cases `core/graph/a.graph.yaml` and `project/charter.yaml` move from `mapped` to
  `unmodelled`, and `core/a.graph.yaml` is the `graph-shard` case. `schemas/charter.schema.json` stays the schema of a
  project's `charter.yaml`, outside any pack.
- The `routing_catalog` kind (ADR-0080, #108) joins the closed lists of kinds: `file-kinds.yaml` `node_kinds` and
  `artifact_kinds`, the `pack-manifest` constituent kind enum, `policy.schema.json` (`kind_defaults` and the
  per-artifact key pattern) and `preset.schema.json` (`activated_routing_catalogs`). A reader with a closed list of
  kinds must add it. It is no graph kind: `fragment_kinds` and the graph and fragment URN patterns do not list it.

### Added

- The routing catalog (ADR-0080 decision 5): `schemas/routing-catalog.schema.json`, closed at every level, and the
  `files` rule `**/*.routing-catalog.yaml` that maps a catalog to it, with its classifier case.

### Changed

- A file no rule takes (#554, operator ruling Q1): the "Matching" header of `file-kinds.yaml`, `README.md` and the
  classifier cases' `unmodelled` outcome say it is warned as `file_not_held` and not held, as an excluded file is; they
  said it is refused as `unmodelled`. The outcome stays `unmodelled`, a classification and not a verdict, and no case
  changes.
- A mission step may advise a model tier (ADR-0080 decision 12, #108): `mission-type.schema.json`'s step gains an
  optional `model_tier`, one of `low`, `medium`, `high` and `premium`. A step without it is valid as before.

## 0.1.0-rc.1

The first packs contract version, a release candidate (operator ruling R1, 2026-11-16; #559).

### Added

- Role pins (slice G, #42; ADR-0030, ADR-0078 decision 3): `policy.schema.json` gains `role_pins`, a map from a
  role token (`^[a-z][a-z0-9]*(-[a-z0-9]+)*$`, never `generic`, at most 64 characters) to a profile id
  (`^[a-z0-9][a-z0-9_-]*$`, 1 to 64 characters), in authored order. A pin is tighten-only along the closure; a roles
  key (role locks) stays reserved and is refused as undeclared.
- The packs contract as a versioned line of its own, published as a release
  (`contract-packs-v<version>`) with a checksum for every file.
- Classifier conformance cases (`conformance/classifier-cases.yaml`): a pack file path and the
  outcome an implementation of `file-kinds.yaml` must give it (`mapped` with its kind, schema and
  content form, `excluded`, `retired` or `unmodelled`), one case for every rule at least. The
  charter service runs them against its own classifier in CI.
- `packs-contract/RELEASE.json` in the release archive: the version, the tag and the charter commit.

### Changed

- Identifiers on the shared grammar (ADR-0075 decision 2, #552): a role (`agent-profile.schema.json` `role` and
  `alt-roles`, `mission-type.schema.json` step `role`, `procedure.schema.json` step `role`, now also at most 64
  characters, and the `role_pins` keys of `policy.schema.json`), a paradigm `id`, a styleguide `id`, a tactic `id` and each part of a
  step enhancement's `slot` (now `maxLength: 129`; the 64-character cap of each part is the service's) are letter-first kebab slugs, `^[a-z][a-z0-9]*(-[a-z0-9]+)*$`, so a doubled, leading or
  trailing hyphen is invalid where `^[a-z][a-z0-9-]*$` accepted it. No spec-kitty-open-packs id breaks (138 tactic ids among them) (census at
  `openPacksRef` and at open-packs `main`).
- The agent profile's performer (slice G, #512; ADR-0078 decision 4): `agent-profile.schema.json` replaces
  `sentinel` (boolean) with `performer` (`agent` or `human`, optional, no default). The role `operator` is reserved for
  a human-performed profile: a profile whose `role` or `alt-roles` take it and that is not `performer: human` is
  invalid, reported at `/role` or `/alt-roles/<n>`. There is no reader of `sentinel`: a profile that carries it is
  refused as any undeclared key is.
- A mission step's role (slice G, #446; ADR-0068 decision 4, ADR-0078): in `mission-type.schema.json` a step's
  `role` is at most 64 characters and never the reserved `generic`, reported at `/steps/<n>/role`.
- The artifact kind `glossary_pack` is replaced by `glossary` (#106; ADR-0049, ADR-0053): `glossary.schema.json`
  replaces `glossary-pack.schema.json`, and a glossary context lives at `glossaries/<id>.glossary.yaml`. A
  `*.glossary-pack.yaml` file is refused by name as retired. `file-kinds.yaml` gains the node kinds
  `glossary_context` and `term`, the artifact kind `glossary` and the fragment plural `glossaries`; the graph-shard,
  org-fragment, preset (`activated_glossaries`), charter (`selected_glossaries`, `activated_glossaries`),
  pack-manifest, policy and mission-step-contract schemas follow. A term is an edge endpoint only as the target of a
  `vocabulary` edge: the graph-shard and org-fragment edge schemas refuse it as a source and as the target of any
  other relation. The classifier cases map
  `core/glossaries/a.glossary.yaml` and refuse `core/glossary/a.glossary-pack.yaml` as retired. There is no reader
  of the old shape.
- The "Matching" header of `file-kinds.yaml` states the order the sections are consulted in, and
  that a file no rule takes is refused as `unmodelled`; it said such a file was left unclassified.
- Precedence (slice F, #537; ADR-0077): a `retired` rule beats a `files` rule that also matches, unless an
  `exclusions` rule matches too. Step 1 of the classifier cases says so, and the case
  `core/mission_step_contract.graph.yaml` is `retired`, not a graph shard.
- The schemas slice F changes (#537; ADR-0064 decision 13, ADR-0077): `mission-type.schema.json` carries each step's
  `substeps` (`id`, `description`, optional `command`, `inputs`, `delegates_to` and `guidance`), the structure the
  step contract held; `graph-shard.schema.json` and `org-fragment.schema.json` drop the node kind
  `mission_step_contract`, the fragment plural `mission_step_contracts`, the edge field `impacts` and the relations
  `impacts`, `replaces` and `delegates_to`; `charter.schema.json` drops `selected_mission_step_contracts`,
  `activated_mission_step_contracts` and `template_set`; `preset.schema.json` drops
  `activated_mission_step_contracts`; `pack-manifest.schema.json` and `policy.schema.json` drop the kind
  `mission_step_contract`. `file-kinds.yaml` drops the node and artifact kind `mission_step_contract` and its
  `files` rule. There is no reader of the old shapes.

### Removed

- `mission-step-contract.schema.json` (slice F, #514, #537; ADR-0077): a step's substeps are authored in the mission
  type. A `*.step-contract.yaml` file and a `mission_step_contract.graph.yaml` fragment are refused by name as
  retired, wherever they stand; the classifier case `core/step-contracts/a.step-contract.yaml` is `retired`.
