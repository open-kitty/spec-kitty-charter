# Mission Specification: Composition without levels

**Mission Branch**: `kitty/mission-composition-without-levels-01MACFJ0` (target `feat/keystone-s2-levels-out`)
**Created**: 2026-12-21
**Status**: Design at the plan point. Revised after two independent reviews. DC-2, DC-5, DC-6, DC-7 and DC-14 were ruled by the Architect and the Operator on 2026-12-21 (dialog, relayed). The Operator's ruling of the same day retires the pack level as a concept (design §14, Decided), which widens this Mission (DC-19, Decided). The authored `pack_level` stays as a non-semantic display label (DC-20, Decided). DC-3, DC-12, DC-21 and DC-23 were decided later; Charter's remaining calls are open review items. S1 has landed (#843), and S2 goes to tasks.
**Input**: Keystone step S2 (Operation Keystone, `docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md`
§15): the Architect's rulings A and B (with the refinement "Dependency order; applied only"), answer 1 (a1) and answer 5
(a5) of 21 December 2026, given in question dialogs in the Custodian Lab dispatcher session and relayed by the
dispatcher; recorded in Wayfinder (`docs/context/architect-rulings-2026-12-21-keystone-gaps.md`,
`docs/context/architect-answers-2026-12-21-keystone-reconciliation.md`, Wayfinder `d01c443`). Intake: Decision Moment
`01MACFJVH95BW2YHD5BZTJCPCB` (the commission is the confirmed intent; discovery minimized).

## Intent Summary

- **Primary actor:** a pack author who builds a pack on other packs, and the operator who activates packs. Charter's
  consumers (Core through the generated client, Open Packs through the packs contract) read the result.
- **Trigger:** two or more packs of an activation's closure hold the same artifact id or the same preset id.
- **Outcome:** which copy is in force follows only what the packs declare about each other: the copy of the pack that
  builds on every other holder wins; a whole replacement is an explicit `overrides` entry naming what it replaces and
  the version it was written against; unordered holders are refused until a pack that builds on all of them settles
  the contest. A preset's selection follows the same order, with an explicit entry for a dependent's copy, and its
  required floor is the union of every governing preset copy in the closure (DC-2, DC-7, Decided).
- **Rule that always holds:** a pack is a pack. Nothing reads a pack level for composition, precedence, placement,
  registration, access or integrity. The authored `pack_level` is a free display label, like a pack's description
  (DC-20). No tie is broken by depth, distance, listing order, closure order,
  location or registration date.
- **Boundary:** this Mission changes how packs compose and the shapes that carry it. It does not retire #818's
  `ReadOnlyLevel` (S1), add the upstream-revision notice (S3), prove an upstream release (#773) or change the
  one-relationship-per-pair rule (D5).

**The Operator's qualification of this scope** (21 December, relayed by the dispatcher): "Charter #823 strengthened a
listing-order test specifically to verify built-in-first ordering. This protects an incumbent structural assumption that
Keystone D3 and Q1 explicitly retire. During S2, identify and retire tests, fixtures, assertions and contract scenarios
that enforce the obsolete semantic pack-level model, including built-in-first sorting, level-based precedence and
level-specific refusals. Preserve legitimate guarantees, such as deterministic fingerprint calculation, through
verification of the actual required properties. Do not accommodate superseded tests by reproducing the obsolete
implementation." FR-027 and FR-028 carry it, and design §14.7 names what it covers.

## Domain Language

| Term | Meaning | Avoid |
|---|---|---|
| holder | A pack of the closure that holds a copy of an artifact id (or of a preset id) | "layer", "level" as a rank |
| builds on | Reaches over `depends_on` and `parent_pack`, transitively (`PackGraph.buildsOn`) | "is above", "is nearer the project" |
| winner | The holder that builds on every other holder of the id | "the level that applies" |
| contest | Two or more holders of an id none of which builds on every other; its contestants are the holders no other holder builds on | "sibling conflict" (kept only as the refusal code's token) |
| replacement | An `overrides` entry by which a holder's own copy wholly replaces the copy of a pack it builds on, naming that pack and the authored-against version | "layer override" as a mechanism; "bare redefinition" (that is what is refused) |
| settlement | An `overrides` entry by which a pack that builds on every contestant names the contestant whose copy is in force | "distribution pack" (no longer a derived role) |
| settler | The pack that declares a settlement | |
| authored-against version | The `pack_version` label of the named pack that the entry was written against | "pinned version", "selected version" (separate facts, Q8) |
| floor | The must-have items of every governing preset copy in the closure (DC-2), plus the locked set (rules C31, C32) | |
| agree | Two settlements agree when they settle the same contest and name the same member (DC-6; the authored-against version need not match, DC-18) | |

## User Scenarios & Testing *(mandatory)*

### User Story 1: a dependent replaces an artifact of a pack it builds on, explicitly (Priority: P1)

A pack author's `acme` pack depends on `foundation` and holds its own `directive:DIRECTIVE_010`. It declares an
`overrides` entry that replaces foundation's copy and names the foundation version it was written against. Its copy is in
force wherever the two packs are placed.

**Why this priority**: today a dependent at the same level is refused (it is a contestant and cannot settle its own
contest), and the winner across levels is chosen by level. Ruling A and a1 make dependency and explicit intent decide.

**Independent Test**: register `foundation` and `acme`, activate `acme`; the effective read answers acme's copy, the
replaced copy is listed as replaced by acme, and swapping which pack is "org" and which "project" changes nothing.

**Acceptance Scenarios**:

1. **Given** `acme` depends on `foundation`, both hold `directive:DIRECTIVE_010`, and `acme` declares
   `{artifact: directive:DIRECTIVE_010, replaces: <foundation pack_id>, version: "1.2.0"}`, **When** an activation of
   `acme` is read, **Then** acme's copy is in force and foundation's is replaced.
2. **Given** the same packs **without** the `overrides` entry, **When** the closure composes, **Then** it is refused
   `pack_sibling_conflict`, naming both packs, saying that acme redefines an artifact of a pack it builds on without a
   replacement entry.
3. **Given** foundation declares the directive `extendable`, **When** acme's replacement composes, **Then** it is refused
   `override_not_permitted`, as an open-only replacement is today (C21).
4. **Given** acme's entry names a pack acme does not build on, or a pack that does not hold the artifact, **When** the
   closure composes, **Then** it is refused `pack_sibling_conflict`, naming acme and the entry's target.

### User Story 2: unordered holders are a contest that only a common dependent settles (Priority: P1)

Two packs that neither depends on the other hold one id. Charter refuses the closure until a pack that builds on both
names the copy in force. When two such packs settle it, the one that builds on the other decides; if neither does, the
closure is refused until a pack that builds on both settles it.

**Why this priority**: it is ruling A's contest rule and a5. Without it, removing levels would make unrelated packs win
by order.

**Independent Test**: planted closures for each settlement case are composed and give the stated winner or refusal, in
any listing order.

**Acceptance Scenarios**:

1. **Given** `beta` and `gamma` both hold `tactic:t` and neither builds on the other, **When** a closure holds both and no
   entry settles it, **Then** it is refused `pack_sibling_conflict`, naming both, and the detail says to declare
   `depends_on` or settle it from a pack that builds on both.
2. **Given** `dist` depends on both and declares `{artifact: tactic:t, member: <beta pack_id>, version: "2.0.0"}`,
   **When** read, **Then** beta's copy is in force.
3. **Given** `dist-a` and `dist-b` both settle it and `dist-b` depends on `dist-a`, **When** read, **Then** dist-b's
   choice is in force.
4. **Given** `dist-a` and `dist-b` both settle it, neither builds on the other, and they name different members,
   **When** composed, **Then** it is refused `pack_sibling_conflict`, naming both settlers, until a pack that builds on
   both settles it.
4a. **Given** `dist-a` and `dist-b` both settle it, neither builds on the other, and both name beta (with different
   authored-against versions), **When** read, **Then** beta's copy is in force (DC-6: they agree).
5. **Given** a pack that builds on only `beta` declares a settlement naming beta and no other settlement exists,
   **When** composed, **Then** the entry does not count and the closure is refused `pack_sibling_conflict` as unsettled,
   naming that entry and why it did not count (design DC-13). Beside a counting settlement, it is ignored.

### User Story 3: a preset's selection follows dependency, and its floor is a union of copies (Priority: P1)

A dependent pack holds its own copy of a preset its dependency holds. Applying the preset uses the dependent's
selection. The must-have items of every copy of that preset in the closure stay required, so the dependent cannot drop
an upstream must-have. Every governing preset of the closure binds, applied or not (DC-2).

**Why this priority**: ruling B and its refinement. Today a `parent_pack` child's copy drops its parent's must-haves
(decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`), which ruling B ends, and the floor counts every governing preset of the closure.

**Independent Test**: apply a preset held by a dependency and a dependent; read the floor; deny an item only the
dependency's copy requires and see it refused.

**Acceptance Scenarios**:

1. **Given** `base` and `child` (which depends on `base`) both hold preset `p`, and `child` declares
   `{preset: p, replaces: <base pack_id>, version: "1.0.0"}`, **When** the activation applies `p`, **Then** the
   selection added is child's copy's.
1a. **Given** the same packs without that entry, **When** composed, **Then** it is refused `pack_sibling_conflict`,
   naming `child` and then `base` (DC-7).
2. **Given** the same, with `base`'s copy requiring `directive:D` and `child`'s not, **When** the activation denies `D`,
   **Then** the write is refused `409 artifact_required`.
3. **Given** two packs that neither builds on the other hold preset `p`, **When** composed, **Then** it is refused
   `pack_sibling_conflict` naming both, and no `overrides` entry can settle it.
4. **Given** a governing preset of the closure the activation did not apply, **When** the activation denies one of its
   must-have items, **Then** the write is refused `409 artifact_required` (DC-2: every governing copy binds).

### User Story 4: a project pack that replaced an org artifact without depending on it learns how to fix it (Priority: P2)

Today a pack placed at the project level replaces an org pack's `open` artifact even when it does not depend on it. After
this Mission the two packs are unordered holders and the closure is refused. The refusal tells the author what to
declare.

**Why this priority**: it is the one behaviour change for packs users write today; it must be stated, not silent.

**Independent Test**: the Breaking changelog fragment names it, and the planted fixture is refused with a detail that
names both packs and says to declare `depends_on` and a replacement entry.

**Acceptance Scenarios**:

1. **Given** project pack `p` and org pack `o`, unrelated, both holding `styleguide:s`, **When** an activation of both is
   composed, **Then** it is refused `pack_sibling_conflict` (before this Mission `p` won).
2. **Given** `p` now depends on `o` and declares a replacement entry, **When** composed, **Then** `p`'s copy wins.

### User Story 5: there is no pack level (Priority: P1)

A client generated from the charter contract has no `PackLevel` enum and meets no level refusal or diagnostic. It finds
a pack's authored label, if any, on `OfferingPack.level` only (DC-23). A pack author may write any `pack_level` label,
or none; it changes nothing (DC-20). Every descriptor declares `schema_version: "2.0"` (DC-12).

**Why this priority**: the contracts must state the model; a consumer adapts to the release it adopts (D1).

**Independent Test**: the contract's `LayerOverrideSide` has no `level`; `CharterRefusalCode` has no
`pack_level_violation`; a descriptor with `depends_on` and no `pack_level` validates; the changelog fragments say what a
consumer and a pack author must change.

**Acceptance Scenarios**:

1. **Given** a descriptor with `depends_on` and no `pack_level`, **When** validated, **Then** it is valid.
1a. **Given** two closures identical except that one pack's `pack_level` reads `built-in` in one and `my favourite` in
   the other, **When** both are composed and read, **Then** every answer is the same except `OfferingPack.level`.
1b. **Given** a stored pack whose `pack.yaml` is not `schema_version: "2.0"`, **When** a closure holding it is read,
   **Then** it is refused `pack_unreadable` at `/schema_version`, with a detail naming the remedy (register its 2.0
   release at a newer `pack_version`, or remove it). **When** its 2.0 release is registered, dependencies first,
   **Then** it replaces the stored pack, and the label it declares is kept as written.
2. **Given** a pack that depends on a pack configured farther from built-in, **When** composed, **Then** it is not
   refused (no level rule).

### Edge Cases

- **Chains.** `A ← B ← C` all hold `u`, each replacing the copy directly below it. `C` names `B` only; naming `A` as well
  is allowed and changes nothing.
- **Diamond.** `C` builds on `A` and `B`, which are unordered and both hold `u`. `C`'s own copy wins only with a
  replacement entry naming each of `A` and `B`; without `C` holding `u`, `C` may settle the `A`/`B` contest instead.
- **A holder that also settles.** A pack that holds `u` and declares a settlement on `u` is refused: a holder replaces,
  it does not settle.
- **Steps.** A step `action:M/s` shares its mission type's winner, replacement and settlement (today's Q5 rule, now
  keyed on dependency).
- **An entry that does not count** (its contest ended, its member is no contestant, or its declarer no longer builds on
  every contestant after another pack changed). It is ignored, never refused alone; it is named only when the contest
  stays unsettled (DC-13).
- **A dependency cycle** beside a same-id contest. The cycle is refused first; no per-id rule runs over a cyclic closure.
- **A step a replacing mission type does not hold.** It stays in force from the copy below, as a step of the winning
  mission type (DIV-243); entries name the mission type, never a step.
- **`parent_pack`.** A builds-on edge exactly like `depends_on` for precedence (ADR-0048 d5 superseded).
- **A preset id applied but no longer held** by any pack of the closure. It requires nothing and is reported, as an id
  with no holder is today.
- **Listing order.** Every answer is the same for any order of the configured packs and of the activation's roots.

## Requirements *(mandatory)*

### Functional Requirements

| ID | Title | User Story | Priority | Status | Delivery | No-op passable? |
|----|-------|------------|----------|--------|----------|-----------------|
| FR-001 | Winner by dependency | As a pack author, I want the copy of the holder that builds on every other holder of an id to be in force, whatever level each pack is placed at, so that precedence follows what I declare (ruling A). | High | Open | build | no |
| FR-002 | Contest of unordered holders | As an operator, I want a closure in which two or more holders of an id do not all sit below one of them refused `pack_sibling_conflict`, naming the contestants, unless it is settled, so that no unrelated pack wins by order. The same holds, as a separate contest, for unordered packs whose artifacts both `overrides`-edge one target. These rules run only over an acyclic closure; a cycle is refused first. | High | Open | build | no |
| FR-003 | Only a common dependent settles | As an operator, I want a contest settled only by a settlement entry from a pack that builds on every contestant and holds no copy, naming a contestant. Any other settlement entry does not count: it is ignored, and named in the refusal when the contest stays unsettled. A settlement declared by a holder is refused. | High | Open | build | no |
| FR-004 | Settling between settlers | As an operator, I want two or more counting settlements of one contest decided by the settler that builds on every other settler; when several settlers are unordered, the closure passes if they agree (same contest, same member) and is refused, naming the disagreeing settlers, if they do not, until a pack that builds on all of them settles it (a5, refined by DC-6). | High | Open | build | no |
| FR-005 | Explicit replacement | As a pack author, I want to replace an artifact of a pack I build on only by an `overrides` entry that names the artifact, the replaced pack by `pack_id` and the version label I wrote it against, so that a whole replacement is always intended and traceable (a1, Q8). | High | Open | build | no |
| FR-006 | Bare redefinition refused | As an operator, I want a holder that builds on another holder of the same id without a replacement entry naming it refused with the same compose refusal as an unsettled contest (`pack_sibling_conflict`), naming both packs, so that no copy wins silently (a1). | High | Open | build | no |
| FR-007 | Inherited integrity | As an organisation that locks content, I want every replacement judged by the existing gate (only an `open` artifact along the closure without the replacing pack may be replaced, C21), and a settlement allowed to displace only an `open` copy (DC-5, Decided), with a refusal that says when no settlement can pass, so that composition never loosens a protection. | High | Open | build | no |
| FR-008 | No level ordering | As a consumer, I want no answer ordered or decided by pack level: not the winner, contests, settlements, presets, the closure order's ties, the overrider order that decides marks (dependency order, then URN: DC-14, Decided), the `satisfiedBy` order, the graph projection's order, the prompt-fragment order or the closure fingerprint. Check: no level remains to order or decide by (NFR-006), and the order-independence runs (NFR-003) give identical answers. | High | Open | build | no |
| FR-009 | Level rule retired | As a pack author, I want to depend on any pack, wherever it is placed, and to declare `depends_on` without `pack_level`; `pack_level_violation` no longer exists. | High | Open | build | no |
| FR-010 | Replacements without level | As a consumer, I want each replaced version in the contract named by its pack only, with no level, so that nothing in an answer reads as precedence by level. | Medium | Open | build | no |
| FR-011 | Preset selection by dependency and entry | As an operator, I want a preset's applied selection to be the copy of the holder that builds on every other holder, that holder to need an explicit preset replacement entry for each copy it directly replaces (refused `pack_sibling_conflict` without one), and two unordered holders of a preset id refused with no settlement available (B, refinement "Dependency order"; DC-7). | High | Open | build | no |
| FR-012 | Union floor | As an organisation, I want the required floor to be the union of the must-have items of every governing preset copy in the closure, with nothing new stored, so that a dependent's copy never drops an upstream must-have and today's binding is kept (B; DC-2, Decided). | High | Open | build | no |
| FR-013 | Withdrawn | Withdrawn on 2026-12-21: DC-2 ruled the floor closure-wide, so nothing about applied presets is stored. | — | Withdrawn | — | — |
| FR-014 | Faithful round trip | As the operator, I want every new descriptor member to survive the whole-pack round trip unchanged, with nothing excluded from the comparison, and the example packs to carry both entry forms. | High | Open | build | no |
| FR-015 | Reused refusals only | As a consumer, I want every new refusal to use an existing code (`pack_sibling_conflict`, `override_not_permitted`), with no new code and no new refusal shape, and `pack_level_violation` removed. | Medium | Open | build | no |
| FR-016 | Records replaced | As the Architect, I want a new ADR recording the rulings (R-points) apart from Charter's design calls (DC-points), superseding ADR-0048 d5, d7, d10 and its 2026-11-18 amendment, ADR-0053 d6 (with ADR-0059 decision 3's grain), and replacing rules C5, C10, C14 to C18, C21, C29, C31 and C34 and the resolution model's level text. Check: the ADR exists and every listed record carries a supersession note. | High | Open | build | no |
| FR-017 | Stale texts retired | As a reader, I want the "Until #358 / #357" texts in the descriptor schema, the generated glossary entry "Overrides edge" and DIV-219 rewritten or retired with the new rule. Check: none of those texts remains. | Medium | Open | build | no |
| FR-018 | Breaking change stated | As a consumer and a pack author, I want `### Breaking` fragments for both contracts that say what changes and what to do, including that a project pack which replaced an org artifact without depending on it is now refused. | High | Open | build | no |
| FR-020 | No tier in the contract | As a consumer, I want the `PackLevel` enum, the `level` member of the per-artifact reads, and `pack_level_violation`, `pack_level_mismatch` and `pack_level_missing` removed, and a pack's authored label answered only on `OfferingPack.level` as an optional string (DC-23). | High | Open | build | no |
| FR-021 | The descriptor version and label | As a pack author, I want `schema_version: "2.0"` required (DC-12), `pack_level` an optional free-text label of at most 64 characters with no requirement beside `depends_on` (DC-3), and the fragment kind named `drg-fragment` (DC-21). | High | Open | build | no |
| FR-022 | No level in storage | As an operator, I want a pack served by its directory alone, listed by configured id, with no level read from `pack.yaml`, a replace that keeps only the `pack_id`, and the label passed through as authored. | High | Open | build | no |
| FR-023 | Level checks retired | As a pack author, I want the level diagnostics and refusals (`PACK_LEVEL_MISSING` and its violation twin, `PACK_LEVEL_MISMATCH`, `ORG_FRAGMENT_MISSING`, the set check's `NO_LEVEL`) retired, and pack-doctor's `--pack <dir>[:<level>]` to take no level. | Medium | Open | build | no |
| FR-024 | A clear upgrade path | As an operator, I want a stored pre-2.0 descriptor refused `pack_unreadable` with a named remedy, its 2.0 release registrable over it through every replace gate (DC-24: raw `pack_id`, `name` and `pack_version` only; a fault caused only by another pack's pre-2.0 descriptor does not refuse), uniqueness to hold over unreadable packs, and read-only locations re-provisioned by their operator (design §14.4). | High | Open | build | no |
| FR-025 | Level-free records | As a reader, I want the docs, guides, glossary and diagrams free of tier vocabulary, the guides speaking of the foundation packs as ordinary packs, `pack_level` described as a label, and the upgrade's remedy stated in the Breaking fragment. | Medium | Open | build | no |
| FR-026 | Closure tag | As a consumer, I want the closure tag to become `charter-closure/v2`, with no level among its inputs (DC-25). | Medium | Open | build | no |
| FR-027 | Level-free assurance | As the operator, I want every test, gate, fixture, CI check and parity check that asserts a level semantic rewritten to the guarantee it protects or retired (R10; design §14.7). Check: no assertion depends on a pack's level or label. | High | Open | build | no |
| FR-028 | Fingerprint determinism without level order | As a consumer of entity tags, I want the configured-packs fingerprint and listing to stay deterministic whatever the file system's order, to change exactly when the packs or their files change, and to give no label a position (#823 G4, preserved; design §14.8). | High | Open | build | no |
| FR-019 | Notices follow the floor | As an operator, I want the registration and granular-write notices (`PackRegistrationNotices`) to judge the floor by FR-012's rule and say so, with no level in their text. | Medium | Open | build | no |

### Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Open Packs unaffected by the rules | Re-checked by full URN at the release candidate: 0 Open Packs packs are refused by the new composition rules (shared ids, contests, presets). Descriptor-shape changes Open Packs must make (S4) are listed in the plan, not counted here. | Compatibility | High | Open |
| NFR-002 | Round-trip fidelity | The whole-pack round trip reports 0 differences for every example pack, each new member compared. | Reliability | High | Open |
| NFR-003 | Order independence | For 100% of the composition scenarios this Mission adds or changes, reversing the configured packs' order and the roots' order gives byte-identical answers. | Reliability | High | Open |
| NFR-004 | Refusal clarity | 100% of the planted refusal fixtures are refused with their stated code, naming the packs the detail names, and with a detail that gives a remedy that can succeed: what to declare, or, where integrity makes a contest unsettleable (DC-5), that no settlement can pass and what to change instead. | Usability | Medium | Open |
| NFR-005 | One break | The packs contract and the charter contract each change in exactly one minor, released together with the service; the descriptor shape changes once, composition and level retirement together. | Delivery | High | Open |
| NFR-006 | Level inert | After the change, 0 behavioural readers of `pack_level` remain: it is read only by the descriptor pass-through (reader, DSO, writer, round trip) and the `OfferingPack` mapping, and `PackLevel` has 0 occurrences in main code. `MutabilityLevel` is integrity, not a pack level, and is out of scope. | Reliability | High | Open |

### Constraints

| ID | Title | Constraint | Category | Priority | Status |
|----|-------|------------|----------|----------|--------|
| C-001 | After S1 and C | Implementation starts after S1 (retiring #818's `ReadOnlyLevel` with ADR-0065 D3) and Mission C (#835) have merged; design §10 says what S2 relies on from each. | Delivery | High | Open |
| C-002 | One breaking change | A, B, a1 and a5 land together, so the descriptor breaks once. | Delivery | High | Open |
| C-003 | No tie-breaks | No depth, distance, closure-order, listing-order, location, level or registration-date tie-break (ruling A). | Technical | High | Open |
| C-004 | Canonical model | No legacy reader of the old descriptor shape and no deprecation window; tests and examples carry only the new shape, except refusal fixtures. | Technical | High | Open |
| C-005 | Out of scope | S1, Mission C, the S3 upstream-revision notice, #773's digest and the D5 relationships Mission are not done here. Open Packs' and Core's own changes are theirs (design §14.6). | Business | High | Open |
| C-010 | No new tier | No classification replaces the level; guarantees stay with integrity, dependency, activation and authorisation (R9). | Technical | High | Open |
| C-006 | No new refusal | No new refusal code or shape (a1: "the same compose refusal as a5"). | Technical | High | Open |
| C-007 | No preset settlement | No `overrides` settlement of a preset contest unless a journey needs it (Charter's call). | Technical | Medium | Open |
| C-008 | No Core changes | Core is not changed; it adopts the release through the generated client. | Business | High | Open |
| C-009 | Rulings first | Implementation starts only after the dispatcher approves Charter's calls in design §11 (the Architect's and Operator's calls were ruled on 2026-12-21, and are recorded as Decision Moments). ADR-0095 is written in WP06 and Accepted by the Architect before the pull request merges. | Governance | High | Open |

### Key Entities

- **Pack descriptor** (`pack.yaml`): `schema_version: "2.0"` required; `pack_level` an optional free label; `overrides`
  entries take three forms (replacement, preset replacement, settlement), each naming a pack by `pack_id` and an
  authored-against version.
- **Holder, winner, contest, settler**: derived, never stored (domain language above).
- **Replaced version** (`LayerOverride` in the contract): the artifact, the winning pack and the replaced pack, with no
  level.
- **Preset replacement entry**: `{preset, replaces, version}`, required for a dependent's same-id preset copy (DC-7).

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: For every composition scenario, the answer follows from dependency and the explicit entries alone: no pack
  level exists to permute, and reversing the packs' and roots' order changes no answer.
  — [build] · no-op passable: no
- **SC-002**: Every planted closure of User Stories 1, 2 and 4 gives its stated winner or refusal, and every planted
  invalid entry is refused with an existing code. — [build] · no-op passable: no
- **SC-003**: A dependent's copy of a preset never removes an item from the floor that a copy it builds on requires, in
  100% of the floor scenarios. — [build] · no-op passable: no
- **SC-004**: The published contracts carry no tier: no `PackLevel` enum, no level code, and `pack_level` and
  `OfferingPack.level` are free labels that change no answer (US5 scenario 1a). — [build] · no-op passable: no
- **SC-005**: 0 Open Packs packs are refused by the new composition rules at release (NFR-001). — [ratchet] · no-op
  passable: yes (positive control: the planted bare-redefinition fixture is refused in the same run)

## Assumptions

- S1 and Mission C (#835) merge before implementation starts (C-001); the design assumes their shapes.
- Open Packs stays free of shared ids, `overrides` and `parent_pack` until the release (verified at `65469d02`: 747
  artifact URNs, none shared, also case-folded; preset ids distinct; no `overrides`, no `parent_pack`, no graph
  `overrides` edge). It is re-verified by full URN before landing.
- The open calls in design §11 (DC-3, DC-12 and DC-23 the Operator's; the rest the dispatcher's) are answered before
  tasks are generated.
- Open Packs moves all 19 packs to `schema_version: "2.0"` in S4, released right after Charter's tag, with the
  `drg-fragment` rename, the aggregator rename (DC-22), the house-rule retirement and its docs. Until S4 is released, a
  service of this release refuses Open Packs' packs (design §14.6). Core's use of the level is not verified here.
- The rulings' provenance is as design §9 labels it. R5, R6's "same compose refusal … no new shape", R8 and the
  2026-12-21 rulings on DC-2, DC-5, DC-6, DC-7 and DC-14 are relayed dialog answers, not yet recorded in Wayfinder.
  DC-2 supersedes R5's "applied only".
