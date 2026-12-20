---
schema_version: 1
artifact_type: spec-kitty.analysis-report
command: /spec-kitty.analyze
mission_slug: requirement-kinds-01MAAC7F
mission_id: 01MAAC7FGVAXSY4WVA3DVZFJME
generated_at: '2026-12-20T19:57:07.042051+00:00'
analyzer_agent: unknown
input_artifacts:
  spec.md:
    path: .worktrees/requirement-kinds-01MAAC7F-coord/kitty-specs/requirement-kinds-01MAAC7F/spec.md
    sha256: 5c202eba9cd2bd66526a0f097be620d03510bf21e49f6898035828ef01f01282
  plan.md:
    path: .worktrees/requirement-kinds-01MAAC7F-coord/kitty-specs/requirement-kinds-01MAAC7F/plan.md
    sha256: a9c61a1644c660344cf450367d1156a9ca2ad6380b66609a08a29dae43c3e167
  tasks.md:
    path: .worktrees/requirement-kinds-01MAAC7F-coord/kitty-specs/requirement-kinds-01MAAC7F/tasks.md
    sha256: 09f32f1aad37945fa555b7a543344e671a1758ee3bdb68e96057787cfdede6cb
  charter:
    path: .kittify/charter/charter.yaml
    sha256: 78969118cd3893697d6eae119c7306a91003f27d64a8ddfdb4744d92c50e4503
verdict: ready
issue_counts:
  critical: 0
  medium: 0
  low: 3
  high: 0
  info: 0
findings:
- id: L4
  severity: low
  category: inconsistency
  summary: tasks.md WP04 subtask list (line 106) still reads 'T018 Five planted refusals'; the index row and the WP04 prompt now say four refusals plus one reported bare term.
- id: L5
  severity: low
  category: inconsistency
  summary: plan.md source tree places accepted.mission-type.yaml under service/packs/src/testFixtures/...; the file WP01 owns is service/packs/src/test/resources/schema-fixtures/mission-type/accepted.mission-type.yaml.
- id: L6
  severity: low
  category: underspecification
  summary: WP05 T022 has compose-packs.md say 'each term must resolve' and names only the unqualified refusal; it does not say a bare term that resolves nowhere is reported, not refused.
---

## Specification Analysis Report (re-run after the fold commit 8d6cfa700)

Mission `requirement-kinds-01MAAC7F`. Inputs: spec.md, plan.md, design.md (the Operator-approved source of truth),
tasks.md, tasks/WP01 to WP05, data-model.md, research.md, quickstart.md, contracts/, ADR-0092 (Accepted) and
`.kittify/charter/charter.md`.

All findings of the previous report (F1 to F5, L1 to L3) are resolved:

- **F1 and F5.** WP04, tasks.md T018 and T019, the DoD and plan IC-05 now plant four refusals (duplicate prefix,
  `fr`, `[]`, and the expected.json-only unqualified cross-pack plant) and `requirement-kinds-term-unresolved`. That
  plant is a bare `term:core/no-such-term` its own glossary lacks; it registers and is reported, with a control. This
  matches design section 5 and SC-002, and NFR-004's "planted refusal fixtures" are now the four refusals. The
  fallback (prove the outcome in `RequirementKindPlantsTest` via `proven_by`) does not invent an outcome.
- **F2 to F4.** plan IC-03, the contract fragments' rule 2, quickstart step 3 and data-model's `term` row now state
  the ADR-0053 d7 rule, consistent with spec FR-006, US2 scenarios 4-5, design section 3 rule 2, ADR-0092's decision 5
  clarification and WP02 T010.
- **L1 to L3.** The spec and design status lines record ADR-0092 as Accepted. tasks.md names NFR-003, SC-004 and
  C-001 to C-007 as met by arrangement. The plan's source tree lists divergences.yaml and WP01's files (see L5 for one
  path).

| ID | Category | Severity | Location(s) | Summary | Recommendation |
|----|----------|----------|-------------|---------|----------------|
| L4 | Inconsistency | LOW | tasks.md:106 | The WP04 subtask list still reads "T018 Five planted refusals". | Reword it to "Five plants (four refusals, one reported bare term)". |
| L5 | Inconsistency | LOW | plan.md source tree (the new accepted.mission-type.yaml line) | The path says `src/testFixtures/.../schema-fixtures/...`; the file is `service/packs/src/test/resources/schema-fixtures/mission-type/accepted.mission-type.yaml` (WP01 owned_files). | Correct the path. |
| L6 | Underspecification | LOW | WP05 L133 (T022) | The guide bullet says "each `term` must resolve" and names only the unqualified refusal. A pack author could read an unresolved bare term as refused. | Add that a bare term no glossary holds registers and is reported (as quickstart step 3 now says). |

**Checks requested and found consistent**

- *The correction (ADR-0053 d7).* Spec, design, ADR-0092, plan, contract fragments, quickstart, data-model, WP02 and
  WP04 agree. Only WP05's guide bullet is incomplete (L6).
- *owned_files.* They are disjoint across WP01 to WP05, unchanged by the fold. Every file not marked for creation
  exists, and they match `lanes.json`. WP04's `term-unresolved/files/glossaries/core.glossary.yaml` is still needed:
  it is the context that lacks the term.
- *Design and constraints.* No Core change, no executable check, no new artifact kind, and one canonical shape. Only
  the plants are non-canonical, and nothing is excluded from round-trip or parity checks. The WP01 and WP03 fragments
  match design sections 3 and 4.
- *Terminology.* `coverage` with `gated`, `reported` and `untracked`; `requirement_kinds` in the packs file;
  `requirementKinds` on the read.
- *Known transient red.* `ExamplePackCoverageTest` is red from WP01 until WP04, as tasks.md accepts. Not a finding.

**Coverage Summary Table:**

| Requirement Key | Has Task? | Task IDs | Notes |
|-----------------|-----------|----------|-------|
| FR-001 declare-requirement-kinds | Yes | WP01 (T001-T002), WP02 (T005-T009) | |
| FR-002 absent-means-none | Yes | WP01, WP02 (T006, T009), WP03 (T012, T014) | |
| FR-003 refuse-empty-declaration | Yes | WP01 (T002), WP04 (T018-T019) | |
| FR-004 unique-prefixes | Yes | WP02 (T006, T007, T009), WP04 (T018-T019) | |
| FR-005 well-formed-prefixes | Yes | WP01 (T002), WP04 (T018-T019) | |
| FR-006 resolved-terms | Yes | WP02 (T010), WP04 (T018-T019) | |
| FR-007 faithful-round-trip | Yes | WP02 (T009), WP04 (T016-T017, T020) | |
| FR-008 served-on-mission-type-reads | Yes | WP03 (T012, T014) | |
| FR-009 one-id-format | Yes | WP01 (T003) | |
| FR-010 canonical-examples | Yes | WP04 (T016-T017), WP03 (T013) | |
| FR-011 recorded-decision | Yes | WP05 (T021) | |
| FR-012 consumer-adoption-stated | Yes | WP03 (T015), WP05 (T022, T024) | |
| NFR-001 additive-packs-change | Yes | WP01 | |
| NFR-002 round-trip-fidelity | Yes | WP02, WP04 | |
| NFR-003 small-release | By arrangement | tasks.md "Dependencies and lanes" | |
| NFR-004 refusal-clarity | Yes | WP04 (T019), WP02 (T010) | |
| SC-001 consumer-derives-kinds | Yes | WP03 | |
| SC-002 refusals-and-round-trip | Yes | WP04 | |
| SC-003 id-format-stated-once | Yes | WP01 (T003) | |
| SC-004 no-change-outside-repo | By arrangement | tasks.md | |
| C-001 to C-007 | By arrangement | WP rules, plan constraints | |

**Charter Alignment Issues:** none.

**Unmapped Tasks:** none.

**Metrics:**

- Total Requirements: 27 (12 FR, 4 NFR, 7 C, 4 SC)
- Total Tasks: 24 subtasks in 5 work packages
- Coverage: 100% (18 of 27 by explicit WP mapping; 9 named as met by arrangement)
- Ambiguity Count: 0
- Duplication Count: 0
- Critical Issues Count: 0

## Next Actions

- The verdict is ready: implementation may proceed.
- Folding L4 to L6 is a one-line edit each. L6 can instead be folded when WP05 is implemented. Editing tasks.md or
  plan.md makes this report stale, so re-run `/spec-kitty.analyze` after any such edit.
