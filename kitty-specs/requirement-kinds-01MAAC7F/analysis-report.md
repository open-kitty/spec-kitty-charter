---
schema_version: 1
artifact_type: spec-kitty.analysis-report
command: /spec-kitty.analyze
mission_slug: requirement-kinds-01MAAC7F
mission_id: 01MAAC7FGVAXSY4WVA3DVZFJME
generated_at: '2026-12-20T19:55:20.706104+00:00'
analyzer_agent: unknown
input_artifacts:
  spec.md:
    path: .worktrees/requirement-kinds-01MAAC7F-coord/kitty-specs/requirement-kinds-01MAAC7F/spec.md
    sha256: 10a7fe78bf3d4338b64accbb2c9f54968387f78c8cfd5ff97b4d6ddee19a298a
  plan.md:
    path: .worktrees/requirement-kinds-01MAAC7F-coord/kitty-specs/requirement-kinds-01MAAC7F/plan.md
    sha256: 3766aa37e0177b0a1ac601692cf276eef735607b7b53ff74633a5b6beaaef94d
  tasks.md:
    path: .worktrees/requirement-kinds-01MAAC7F-coord/kitty-specs/requirement-kinds-01MAAC7F/tasks.md
    sha256: 42fbe37383a77d58533aefcd17fc2b2ac9536914c46b765723b0bea636f9ec0b
  charter:
    path: .kittify/charter/charter.yaml
    sha256: 78969118cd3893697d6eae119c7306a91003f27d64a8ddfdb4744d92c50e4503
verdict: blocked
issue_counts:
  high: 1
  critical: 0
  medium: 4
  low: 3
  info: 0
findings:
- id: F1
  severity: high
  category: inconsistency
  summary: WP04 plants five refusals (the term plant a refused qualified reference) and tests the bare unresolved term only beside them, but design section 5 and SC-002 require four refused plants plus a planted unresolved bare term that is reported.
- id: F2
  severity: medium
  category: inconsistency
  summary: "plan.md IC-03 and IC-05 keep the pre-correction rule: the term is 'refused when unresolved' and an unresolved term is one of the five planted refusals."
- id: F3
  severity: medium
  category: inconsistency
  summary: contracts/requirement-kinds-contract-fragments.md rule 2 still says an unresolved term is pack_reference_artifact_missing, and WP01 points implementers to this file for copying.
- id: F4
  severity: medium
  category: inconsistency
  summary: quickstart.md step 3 says an unresolved term is refused, and data-model.md says the term must resolve in the closure; both predate the ADR-0053 d7 correction.
- id: F5
  severity: medium
  category: underspecification
  summary: WP04's term-unresolved plant is to be a qualified reference to a dependency, but a plant's single files/ tree has no dependency (that yields pack_reference_pack_missing), and the prescribed glossary and control do not fit.
- id: L1
  severity: low
  category: inconsistency
  summary: spec.md status line says ADR-0092 awaits the Architect's ruling and design.md says it stays Proposed; the ADR is Accepted (2026-12-20).
- id: L2
  severity: low
  category: coverage
  summary: NFR-003, SC-004 and C-001 to C-007 are in no WP's requirement_refs or in tasks.md's coverage line; they are met structurally, not by mapping.
- id: L3
  severity: low
  category: inconsistency
  summary: plan.md's source tree omits docs/conformance/divergences.yaml and the WP01 schema-test files that the WPs own.
---

## Specification Analysis Report

Mission `requirement-kinds-01MAAC7F`. Inputs: spec.md, plan.md, design.md (the Operator-approved source of truth),
tasks.md, tasks/WP01 to WP05, data-model.md, research.md, quickstart.md, contracts/, ADR-0092 (Accepted by the
Architect, 2026-12-20) and `.kittify/charter/charter.md`.

| ID | Category | Severity | Location(s) | Summary | Recommendation |
|----|----------|----------|-------------|---------|----------------|
| F1 | Inconsistency | HIGH | design.md:242-245; spec.md:152-153 (SC-002); tasks.md:40, 99-102; WP04 L120-122, L241-271, L323-326 | The design lists four refused plants (duplicate prefix, `fr`, unqualified cross-pack term, `[]`) and an unresolved bare term that is *reported, not refused*. SC-002 says the same: "the planted unresolved bare term is reported and not refused". WP04 instead plants five refusals. Its `requirement-kinds-term-unresolved` plant is a refused qualified reference, and the bare case is a test with no plant. WP04's DoD ("each is refused") cannot meet SC-002 as written. | Align WP04 and tasks.md with design section 5: plant the bare unresolved term as a fixture that registers and reports the broken reference. A qualified-missing plant may stay as an extra refusal (it covers US2 scenario 4), named as such. If the Operator prefers WP04's shape, design section 5 and SC-002 need the Operator's amendment first. |
| F2 | Inconsistency | MEDIUM | plan.md:157 (IC-03 purpose), plan.md:194 (IC-05) | The plan still says the term is "refused when unresolved" and lists "an unresolved term" among five planted refusals. This contradicts design section 3 rule 2 (corrected), ADR-0092 decision 5's clarification, FR-006 and US2 scenario 5. | Reword IC-03: refused when unqualified across packs or missing in a named pack, reported when a bare term resolves nowhere. Make IC-05 match F1's resolution. |
| F3 | Inconsistency | MEDIUM | contracts/requirement-kinds-contract-fragments.md:98-101; WP01 L70-71 | The fragments file's rule 2 is the pre-correction wording: "A term no held context resolves is `pack_reference_artifact_missing`". WP01 says the file "holds the same fragments for copying". | Update rule 2 to the corrected design section 3 rule 2 text, or mark the file as superseded by design.md. |
| F4 | Inconsistency | MEDIUM | quickstart.md:15; data-model.md (RequirementKind `term` row) | The quickstart, which is pack-author guidance and the short form WP05 T022 builds on, says "an unresolved term is refused". The data model says the term "must resolve in the closure". | Reword both: a bare unresolved term is reported, an unqualified cross-pack term or a qualified term its pack lacks is refused. |
| F5 | Underspecification | MEDIUM | WP04 L250-253, L264-268, L292-293 | The plant is "a qualified reference to a dependency that does not hold the term (refused `pack_reference_artifact_missing`)". A plant's single `files/` tree holds one pack with no dependency, so such a reference names a pack outside the closure and is refused `pack_reference_pack_missing`. The prescribed `files/glossaries/core.glossary.yaml` (terms as `term:core/<term>`) and the T019 control ("the term added to the glossary") fit a bare term, not a qualified one. | Settle this with F1. Either the plant is the bare, reported case, or it is a qualified reference with its stated code (pack-missing), a matching control, and the cross-pack artifact-missing case proven in `RequirementKindPlantsTest` with a `proven_by` plant, as for the unqualified case. |
| L1 | Inconsistency | LOW | spec.md:5; design.md:6-7 | Stale status: "ADR-0092 awaits the Architect's ruling" and "ADR-0092 stays Proposed". ADR-0092, plan.md:8 and tasks.md:7 record acceptance on 2026-12-20, which meets C-002. | Update the spec's status line. The design's line is historical; add a dated note if the Operator wishes. |
| L2 | Coverage | LOW | tasks.md:133-135; WP frontmatter `requirement_refs` | NFR-003 (one release), SC-004 (no change outside this repository) and C-001 to C-007 are mapped to no WP. They are met structurally: every owned file is in this repository, and C-005 is restated in each WP's rules. | Add a line to tasks.md's coverage block mapping NFR, SC and C to the WPs or rules that keep them. |
| L3 | Inconsistency | LOW | plan.md:80-101 | The source tree omits `docs/conformance/divergences.yaml`, which WP05 needs and notes, and the WP01 test files (`MissionTypeSchemaTest.java`, `accepted.mission-type.yaml`). | Add them for completeness. |

**Checks requested and found consistent**

- *Correction at tasks (ADR-0053 d7).* Spec FR-006, US2 scenarios 4-5 and SC-002, design section 3 rule 2, ADR-0092
  decision 5 (Clarification) and WP02 T010 step 3 and DoD agree: a bare unresolved term is reported, not refused.
  plan.md, the contract fragments, quickstart.md, data-model.md and WP04's plant set do not (F1 to F5).
- *owned_files.* They are disjoint across WP01 to WP05 (no path is owned twice). Every non-`create_intent` path
  exists in the coordination worktree. They match `lanes.json`'s write scopes and the plan's surfaces, except L3.
  WP04 T017 allows one recorded out-of-map edit, for a test that pins the fixture's file count.
- *Design and constraints.* No WP changes Core (C-001). No asset, guard or executable check is added (C-003). No new
  artifact kind is added (C-004). There is one canonical shape, with no default, no older-shape reader and no
  round-trip or parity exclusion, and only the planted fixtures are non-canonical (C-005). The research section rule
  is out of scope (C-006). The schema and contract fragments in WP01 and WP03 match design sections 3 and 4.
- *Terminology.* `coverage` with `gated`, `reported` and `untracked` is used throughout, with no `role` or
  `must_map_to_wp` except as rejected history. `requirement_kinds` is used in the packs file and
  `requirementKinds` on the charter read. The Java accessor `requirementKinds()` is the domain name, which is correct.
- *Known transient red.* `ExamplePackCoverageTest.everySchemaPropertyHasAnExample` is red from WP01 to WP04 on
  exactly the `requirement_kinds` pointers, as tasks.md accepts. This is not a finding.

**Coverage Summary Table:**

| Requirement Key | Has Task? | Task IDs | Notes |
|-----------------|-----------|----------|-------|
| FR-001 declare-requirement-kinds | Yes | WP01 (T001-T002), WP02 (T005-T009) | |
| FR-002 absent-means-none | Yes | WP01, WP02 (T006, T009), WP03 (T012, T014) | |
| FR-003 refuse-empty-declaration | Yes | WP01 (T002), WP04 (T018-T019) | |
| FR-004 unique-prefixes | Yes | WP02 (T006, T007, T009), WP04 (T018-T019) | |
| FR-005 well-formed-prefixes | Yes | WP01 (T002), WP04 (T018-T019) | |
| FR-006 resolved-terms | Yes | WP02 (T010), WP04 (T018-T019) | See F1, F5 |
| FR-007 faithful-round-trip | Yes | WP02 (T009), WP04 (T016-T017, T020) | |
| FR-008 served-on-mission-type-reads | Yes | WP03 (T012, T014) | |
| FR-009 one-id-format | Yes | WP01 (T003) | |
| FR-010 canonical-examples | Yes | WP04 (T016-T017), WP03 (T013) | |
| FR-011 recorded-decision | Yes | WP05 (T021) | ADR-0092 already Accepted |
| FR-012 consumer-adoption-stated | Yes | WP03 (T015), WP05 (T022, T024) | |
| NFR-001 additive-packs-change | Yes | WP01 (T001-T002) | |
| NFR-002 round-trip-fidelity | Yes | WP02 (T009), WP04 (T016-T017, T020) | |
| NFR-003 small-release | Structural | none | L2 |
| NFR-004 refusal-clarity | Yes | WP04 (T019), WP02 (T010 step 4) | |
| SC-001 consumer-derives-kinds | Yes | WP03 | |
| SC-002 refusals-and-round-trip | Partial | WP04 | F1 |
| SC-003 id-format-stated-once | Yes | WP01 (T003), WP05 (risk) | |
| SC-004 no-change-outside-repo | Structural | none | L2 |
| C-001 to C-007 | Structural | WP rules, plan constraints | L2; C-002 met by ADR-0092's acceptance |

**Charter Alignment Issues:** none. Each WP keeps to the canonical model, PROJECT_002 with no exclusions, ADR-0022
classification, targeted-only mutation testing, and the commit trailer.

**Unmapped Tasks:** none. T001 to T024 each map to at least one FR.

**Metrics:**

- Total Requirements: 27 (12 FR, 4 NFR, 7 C, 4 SC)
- Total Tasks: 24 subtasks in 5 work packages
- Coverage: 100% of FRs; 18 of 27 requirements (67%) by explicit mapping, and the other 9 structurally
- Ambiguity Count: 0
- Duplication Count: 0
- Critical Issues Count: 0 (1 HIGH)

## Next Actions

- Resolve F1 before `/spec-kitty.implement` claims WP04. Edit tasks.md T018 and the WP04 prompt so the plant set
  matches design section 5 and SC-002. Fix F5 in the same edit. WP01 to WP03 and WP05 do not depend on F1.
- Fold F2 to F4 in the same pass: plan.md IC-03 and IC-05, the contract fragments' rule 2, quickstart.md step 3,
  and data-model.md's term row.
- Fold L1 to L3. The planning inputs change, so re-run `/spec-kitty.analyze` afterwards (report currency).
