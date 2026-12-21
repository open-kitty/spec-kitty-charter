---
title: "ADR-0092: A mission type declares its requirement kinds"
description: "Accepted 2026-12-20. A mission type declares its requirement kinds (prefix, term, coverage) in requirement_kinds; absent means none, and checking a spec stays Core's."
doc_status: active
updated: 2026-12-21T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-20'
type: ADR
kind: ADR
related:
  - adr/0044-mission-types-consolidated-into-one-sanitized-shape
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions
  - adr/0064-graph-documents-are-the-only-source-of-relationships
  - adr/0089-the-mission-type-references-its-work-package-lifecycle
  - adr/0054-guards-are-enforced-checks-implemented-by-executable-assets
  - adr/0022-contract-versions-start-at-0-x
audience:
  - profile: pack-author
    guidance_text: Read this before you declare which requirement IDs a mission type's specifications use.
  - profile: charter-service-contributor
    guidance_text: Read this before you add requirement_kinds to the schemas, the domain, the binding or the mission-type read.
  - profile: core-maintainer
    guidance_text: Read this for what Core reads instead of its built-in kinds, and what stays Core's interpretation.
---

# ADR-0092: A mission type declares its requirement kinds

<!-- cspell:ignore definetly -- verbatim in the Operator's quote -->

## Status

**Accepted**, 2026-12-20, by the Architect ("Accept ADR-0092", given in a question dialog in the Custodian Lab
dispatcher session and relayed by the dispatcher). Mission `requirement-kinds-01MAAC7F`, for issue
[#826](https://github.com/open-kitty/spec-kitty-charter/issues/826) and
[open-packs#443](https://github.com/open-kitty/open-packs/issues/443). The design
(`kitty-specs/requirement-kinds-01MAAC7F/design.md`), including all eight of its §11 decisions, was approved by the
Operator on 2026-12-20 ("Approve design + §11"), relayed by the Custodian Lab dispatcher.

It **carries out** [ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/) decision 26 and
[ADR-0053](/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions/) decision 24, which put requirement
kinds into the mission-type schema. It **amends**
[ADR-0044](/adr/0044-mission-types-consolidated-into-one-sanitized-shape/) decision 3 (a new top-level field in the
closed shape) and adds a row to [ADR-0064](/adr/0064-graph-documents-are-the-only-source-of-relationships/)
decision 11's table. Those records gain their amendment notes when this one is implemented, not before. It
**supersedes** the `must_map_to_wp` field of the
[#164](https://github.com/open-kitty/spec-kitty-charter/issues/164) re-scope; #826 supersedes #164.

## Context

- **The kinds are type-blind knowledge in Core today.** Core's grammar admits FR, NFR, C and SC for every mission
  type and adds DR, AR and QR for research (`_kinds_for("research")`). Which kinds block finalization, which are
  reported and which are only citable is spread across its finalize validation, its guards and its substantive-spec
  check, and those readers disagree: two of them gate FR only, even for research.
- **The intended architecture puts the kinds in the definition.** Wayfinder's ADR-0007 §1 gives Core "operational
  interpretation, execution and coordination", not authored definitions. INV-01 keeps names of kinds of work out of
  coordination: they "belong to whoever defines … a Mission Type". INV-02: what applies where a Mission Type is used
  comes "from that Mission Type, which Charter holds and offers".
- **The schema has no place for them.** ADR-0044 makes `mission-type.schema.json` closed at every level, so the field
  is a decision-record change. ADR-0050 d26 and ADR-0053 d24 ruled on 2026-11-02 that the kinds go there; nothing has
  been built.
- **Core has a dead second model.** `requirement_kinds.py` and `load_requirement_kinds` read a separate
  `requirement-kinds.yaml` with a `must_map_to_wp` boolean whose defaults contradict Core's own finalize. Only tests
  call it.
- **What the per-kind behaviors reduce to.** Every behavior Core has is a prefix plus one of three treatments of
  coverage: gated (FR; DR, AR and QR), reported (SC) or untracked (NFR, C).

## Decision

1. **A mission type declares its requirement kinds in a new optional top-level field, `requirement_kinds`**, beside
   `requires_substantive_spec`: a list of kinds in authored order. This amends ADR-0044 decision 3's closed shape.
2. **A kind has exactly three members, all required: `prefix`, `term` and `coverage`.** No other per-kind field is
   added.
   - `prefix`: upper case, `^[A-Z]{1,8}$`, the kind's prefix in an ID.
   - `term`: the glossary term that defines the kind, `term:<context>/<term>`, or `<pack>::term:<context>/<term>` for
     a term another pack holds (the `see_also` pattern).
   - `coverage`: the kind's role, one of:
     - `gated`: every ID of the kind must map to planned work, or planning does not finalize;
     - `reported`: coverage is reported and never blocks;
     - `untracked`: declared and citable; coverage is neither checked nor reported.

   `coverage` is used in place of `role`, which already names an actor role on steps.
3. **Absent means the mission type has no requirement kinds.** It does not mean a default set: Charter defines none
   (the wording of [ADR-0089](/adr/0089-the-mission-type-references-its-work-package-lifecycle/) decision 2). A
   client's built-in set is an interim arrangement of that client, not a contract default. An empty list is refused:
   a type with no kinds omits the field.
4. **There is one requirement ID format, stated once,** in a "Requirement IDs" section of the packs contract README:
   `[<mission-slug>#]<PREFIX>-<digits>[<suffix>]`, the same for every kind and every mission type. The schema
   constrains only the prefix. How a client recognizes IDs in a document is the client's.

   *Note 2026-12-20 (the decision stands as accepted): the Keystone × Clockwork architectural handover (Operator and
   K4::Navigator, 2026-12-20; candidate direction, reconciliation pending) lists a "universal ID grammar" under
   "reconsider contextual prescription" (its §5). The Operator ruled for this Mission "Proceed; flag for
   reconciliation", relayed by the Custodian Lab dispatcher. The Keystone × Clockwork reconciliation will review this
   decision's universal ID format against that section.*
5. **Two domain rules hold beyond the schema.**
   - *Unique prefix.* A repeated prefix is refused like a schema error, reported as `uniqueItems` at
     `/requirement_kinds/<n>/prefix` (the [ADR-0067](/adr/0067-paradigms-and-styleguides-state-named-principles/)
     precedent). Upper case only makes uniqueness sound for case-insensitive matching.
   - *The term resolves as a reference* (ADR-0053 decision 7). A bare `term:` resolves in the type's own pack; a term
     another pack holds must be qualified, or it is refused `pack_reference_unqualified`; a term no held context
     resolves is `pack_reference_artifact_missing`.

     *Clarification 2026-12-20 (the decision is unchanged: the term follows the existing reference rule): that rule
     refuses a bare term that resolves only in another pack (`pack_reference_unqualified`) and a qualified term whose
     pack does not hold it (`pack_reference_artifact_missing`, or `pack_reference_pack_missing` outside the closure);
     a bare term that resolves nowhere is accepted, never refused (`TermReferencesTest`). The wording above overstated
     it. The Architect confirmed this on 2026-12-20 ("Accept: follow the existing rule",
     given in a question dialog in the Custodian Lab dispatcher session and relayed by the dispatcher); no new checker
     is added. For the record: the question put to the Architect called the existing rule "reported". A requirement-kind
     term mints no edge, so it follows the agent-profile variant of that rule: an unresolved bare term is accepted, not
     refused, and has no holder; no read reports it, as `see_also` is reported through its edge. This note states what
     the implemented rule does (`RequirementKindTermReferencesTest`).*
6. **ADR-0064 decision 11's table gains a row:** "mission-type requirement-kind `term`: the kind's defining
   vocabulary; judged as a reference (`writtenReferences`), mints no edge". It is plain data judged as a reference, as
   an agent profile's references are since the amendment of 2026-11-26. No `vocabulary` relation is derived from it.
7. **Checking a specification against the declaration stays Core's interpretation.** Core parses IDs, maps them to
   planned work, gates or reports coverage, and checks a substantive spec (one substantive ID per `gated` kind when
   `requires_substantive_spec`). Charter establishes, validates and serves the declaration. An executable check held
   by a pack asset is deferred until a trust decision for pack code
   ([#157](https://github.com/open-kitty/spec-kitty-charter/issues/157)), an asset runner
   ([open-kitty/spec-kitty#8379](https://github.com/open-kitty/spec-kitty/issues/8379), which absorbed charter #340) and a place to attach a guard to a mission
   type under ADR-0089 all exist.
8. **The research document-structure rule is not kind content.** The required sections and labels of a research spec
   go to [open-packs#412](https://github.com/open-kitty/open-packs/issues/412). Until then they are Core's one
   remaining `research` keying.

The charter contract follows: `MissionType` gains a required member `requirementKinds`, a possibly empty list of a new
`RequirementKind` (`prefix`, `term`, `coverage`); empty means none. The effective read answers the layer-merge
winner's list whole.

## Consequences

### Positive

- Kinds are named where the Mission Type is defined, and Core can drop its type-keyed kinds and its dead second
  model.
- One declaration resolves the disagreement between Core's readers: the gated set is the union of `gated` kinds.
- A pack can define a mission type with its own kinds and no Core change.

### Contracts and adopters

- Both contracts change additively (ADR-0022):
  - packs contract: a `### Added` line; the field is optional, so every existing file stays valid;
  - charter contract: a `### Added` fragment, following the rc.5 `packsContractVersion` precedent, with a consumer
    note: a client generated from this contract refuses a `MissionType` answer without `requirementKinds`, so it needs
    a service of this release or later, and it reads an empty list as "no requirement kinds", never as a cue to fall
    back to a built-in set.
- "Absent means none" breaks Core's interim behavior, not either contract, which never stated a default.
- Open Packs must declare kinds: software-dev declares FR gated, NFR and C untracked and SC reported; research
  declares DR, AR and QR, all gated; documentation, qa and cave-dev are Open Packs' choice; plan declares nothing. The
  foundation glossary gains the defining terms, and `requirement-id` becomes generic.
- Core's adoption is Core's work and is not done by this mission. It goes into Core's 4.0 release work, sequenced
  after Operation Saving Grace and not inside it ("This definetly should go into 4.0, just not block Saving Grace. Note that Saving Grace is not the 4.0 release work in itself. It is a large part of it, but not the entire release.", Operator, 2026-12-20, relayed).

### Delivery order

1. One Charter release, cut together: packs contract `0.1.0-rc.4`, charter contract `0.2.0-rc.7`, service
   `0.1.0-rc.7`. The service is needed because its closed packs schema would refuse a pack that declares kinds.
2. Open Packs declarations, after it bumps its `charter.lock` pin to the rc.7 service and pins packs contract
   `0.1.0-rc.4`. Core's reader before its flip ignores the new key. Steps 1 and 2 make the declaration available; neither is Core's adoption.
3. Core's adoption (its flip), a separate undertaking in Core's 4.0 release work, after Saving Grace ("This
   definetly should go into 4.0, just not block Saving Grace", Operator, 2026-12-20, relayed; quoted in full above).
   Saving Grace does not wait for it.

*Note 2026-12-21: step 2 no longer ends with Charter bumping `openPacksRef`. The Operator retired Charter's governance
sync of Open Packs, and `openPacksRef` with it
([ADR-0070](/adr/0070-charter-tests-own-example-packs-not-open-packs-content/), amendment of 2026-12-21, accepted by
the Architect the same day). The order is: the Charter release; then Open Packs declares
([open-packs#443](https://github.com/open-kitty/open-packs/issues/443), merged as
[open-packs#450](https://github.com/open-kitty/open-packs/pull/450)); then Core adopts
([spec-kitty#8389](https://github.com/open-kitty/spec-kitty/issues/8389)).*

### Risks

- **Order dependency.** If Open Packs declares before a service that reads the field is deployed, Charter refuses
  those packs. Step 1 ships first.
- **Behavior change at the flip.** Types that declare less than Core admits today refuse or skip IDs they used to
  accept: after the flip an FR or SC ID in a research spec is an undeclared kind. Open Packs should check existing
  missions before Core flips.
- **`gated` assumes planned work exists.** ADR-0089's lifecycle is not built, so Charter cannot check that a type with
  gated kinds divides its work into Work Packages.
- **INV-01 is not fully met** while the research section rule stays type-keyed (decision 8).

## Alternatives considered

### B, executable: an asset holds the check

Rejected for now (decision 7). It needs an asset runner (core #2599; core #8379, which absorbed charter #340), a trust decision for pack code (#157), a
place to attach a guard to a mission type (ADR-0089, not built) and a sandbox. ADR-0054 decision 7 makes asset guards
fail closed and refuses them from untrusted packs, so adopting B now would block research missions or put pack code on
Core's path before the trust decision. It also inverts the responsibilities: a pack script would duplicate Core's
parser, and the two would disagree.

### B, data: a declared check on a template or asset

Templates and assets are opaque bytes with no schema
([ADR-0040](/adr/0040-content-form-and-payload-kinds/) decision 3), so the check would live on the referring kind as
more fields that no consumer needs.

### C: a new supporting artifact kind

No evidence calls for it: every per-kind behavior reduces to a prefix and a coverage value. A separate file is what
the #164 re-scope dropped, and Core's dead `requirement-kinds.yaml` seam shows it going wrong.

### A `must_map_to_wp` boolean

It cannot tell `reported` (SC) from `untracked` (NFR, C), which Core treats differently, and it names one mechanism,
Work Packages, which ADR-0089 makes optional per type. `coverage` states the intent and leaves the mechanism to Core.

### Absent means the base four (FR, NFR, C, SC)

Refused by the design's answer to Q2. A default set is the type-blind knowledge INV-01 excludes.

## Open questions

None for this record. The kinds of documentation, qa and cave-dev are Open Packs' to declare, and the research
section rule is open-packs#412's.

## References

- Design: `kitty-specs/requirement-kinds-01MAAC7F/design.md` (§10 and §11).
- Charter [#826](https://github.com/open-kitty/spec-kitty-charter/issues/826),
  [#164](https://github.com/open-kitty/spec-kitty-charter/issues/164),
  [#157](https://github.com/open-kitty/spec-kitty-charter/issues/157),
  [#340](https://github.com/open-kitty/spec-kitty-charter/issues/340) (absorbed by
  [open-kitty/spec-kitty#8379](https://github.com/open-kitty/spec-kitty/issues/8379)).
- Open Packs [#443](https://github.com/open-kitty/open-packs/issues/443) and
  [#412](https://github.com/open-kitty/open-packs/issues/412).
- Core #5956 (requirement kinds D1 to D5) and #2599 (asset runner).
- Wayfinder
  [ADR-0007](https://github.com/open-kitty/wayfinder/blob/main/docs/adr/0007-core-executes-work-and-consumes-established-governance.md),
  §1; invariants INV-01 and INV-02.
- [ADR-0044](/adr/0044-mission-types-consolidated-into-one-sanitized-shape/),
  [ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/),
  [ADR-0053](/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions/),
  [ADR-0054](/adr/0054-guards-are-enforced-checks-implemented-by-executable-assets/),
  [ADR-0064](/adr/0064-graph-documents-are-the-only-source-of-relationships/),
  [ADR-0089](/adr/0089-the-mission-type-references-its-work-package-lifecycle/),
  [ADR-0022](/adr/0022-contract-versions-start-at-0-x/).
