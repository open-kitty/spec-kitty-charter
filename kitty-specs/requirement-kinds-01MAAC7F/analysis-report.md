---
schema_version: 1
artifact_type: spec-kitty.analysis-report
command: /spec-kitty.analyze
mission_slug: requirement-kinds-01MAAC7F
mission_id: 01MAAC7FGVAXSY4WVA3DVZFJME
generated_at: '2026-12-20T20:37:48.564120+00:00'
analyzer_agent: unknown
input_artifacts:
  spec.md:
    path: .worktrees/requirement-kinds-01MAAC7F-coord/kitty-specs/requirement-kinds-01MAAC7F/spec.md
    sha256: 87e6bfa31785f69e8ea9be90d2982dab44ef58d5df2592685edcd4955b7ce04b
  plan.md:
    path: .worktrees/requirement-kinds-01MAAC7F-coord/kitty-specs/requirement-kinds-01MAAC7F/plan.md
    sha256: 38ab9440dc7ad87d64ae31848de6d43c59515a72e1306bb1e12b30b0aacca812
  tasks.md:
    path: .worktrees/requirement-kinds-01MAAC7F-coord/kitty-specs/requirement-kinds-01MAAC7F/tasks.md
    sha256: fe002887a02c957a54990a331a66de77f377858a5ab0a4882c0a6acce67a2d3d
  charter:
    path: .kittify/charter/charter.yaml
    sha256: 78969118cd3893697d6eae119c7306a91003f27d64a8ddfdb4744d92c50e4503
verdict: ready
issue_counts:
  critical: 0
  high: 0
  low: 0
  medium: 2
  info: 0
findings:
- id: M1
  severity: medium
  category: inconsistency
  summary: WP02 prompt (T010 step 3, DoD, Reviewer Guidance) still says an unresolved bare term is 'reported' and tells the implementer to pin that, contradicting the spec, design, ADR-0092 and WP04 (accepted, no holder, nothing reports it); WP02 awaits re-claim.
- id: M2
  severity: medium
  category: inconsistency
  summary: WP04 T018 and tasks.md still call the bare-term plant 'reported' (tasks.md:41, :100; WP04 L242, L279) and T018's plant bullet asks for a 'report finding' and an 'accepted plant with a report' right after saying nothing reports it.
---

## Specification Analysis Report (re-run at fa5fc6074)

Mission `requirement-kinds-01MAAC7F`. This run covers the planning artifacts only: spec.md, plan.md, design.md (the
Operator-approved source of truth), tasks.md, tasks/WP01 to WP05, data-model.md, quickstart.md, contracts/, ADR-0092
and `.kittify/charter/charter.md`. Implementation evidence in the lanes, and review-cycle files, are out of scope.

Changes checked since the last report:

- **1c44dbba9.** Spec (US2 scenario 5, FR-006, SC-002), design section 3 rule 2 and section 5, plan IC-03 and IC-05,
  data-model, quickstart, the contract fragments, WP04's Objective and Context, and ADR-0092's Clarification now say
  the same thing: an unresolved bare kind term is accepted, not refused, and has no holder. The Clarification records
  that the question put to the Architect said "reported".
- **77630f4e1.** NFR-004 states that reference refusals carry no file or pointer. This is consistent with WP04 T019
  and the DoD ("pointer where the refusal kind carries one") and with WP02 T010 step 4.
- **fa5fc6074.** L4 (the tasks.md WP04 list line) and L5 (the plan's `accepted.mission-type.yaml` path) are fixed.
- **Known and queued, not a finding.** Earlier L6: WP05's `compose-packs.md` and changelog wording still says
  "reported". WP05's lane is approved, and the wording is queued for the closeout docs pass.

| ID | Category | Severity | Location(s) | Summary | Recommendation |
|----|----------|----------|-------------|---------|----------------|
| M1 | Inconsistency | MEDIUM | tasks/WP02-domain-and-storage.md:262-267 (T010 step 3), :285 (DoD), :305 (Reviewer Guidance) | The prompt still says "a bare term that no held context resolves is reported, not refused". It asks for a case where "the broken reference is reported as for `see_also`", and asks the reviewer to check it is "pinned as reported". This contradicts FR-006, US2 scenario 5, design section 3 rule 2 and ADR-0092's Clarification ("accepted ... has no holder; no read reports it"). WP02 awaits re-claim, so the next implementer and reviewer read the stale instruction. | Reword T010 step 3, the DoD bullet and the Reviewer Guidance to "accepted, not refused, with no holder; nothing reports it (the term mints no edge)". |
| M2 | Inconsistency | MEDIUM | tasks.md:41 (T019 row), tasks.md:100 (WP04 goal); tasks/WP04-canonical-examples-and-refusals.md:242 (T018 title), :266-270, :279 | tasks.md still says "the bare term reported" and "an unresolved bare term reported". WP04's T018 title and Files line say "reported bare term". The T018 plant bullet says "nothing reports it", then quotes the see_also test's "reported", then asks for "the report finding, if validate mode emits one" and covers "an accepted plant with a report". The objective, context, T019 and DoD all say accepted with no holder. | Make the T018 title, bullet and Files line, the tasks.md T019 row and the WP04 goal say "accepted, no holder". Drop the "report finding" and "with a report" phrasing, and cite the agent-profile variant rather than the see_also quote. |

**Checks requested and found consistent**

- *The correction.* Spec, design, ADR-0092, plan, data-model, quickstart and the contract fragments agree. WP02 (M1)
  and parts of WP04 and tasks.md (M2) lag. WP05 is known and queued.
- *owned_files.* They are disjoint across WP01 to WP05. The frontmatter changes since the last run only add lane
  metadata (base_branch, base_commit, created_at) and the reviewer profile on WP01, WP02 and WP05. owned_files and
  create_intent are unchanged in content.
- *Design and constraints.* No Core change, no executable check, no new artifact kind, and the canonical model only.
  The refusal plants are the only non-canonical shapes, and nothing is excluded from round-trip or parity checks.
- *Terminology.* `coverage` with `gated`, `reported` and `untracked`; `requirement_kinds` in the packs file;
  `requirementKinds` on the read. The coverage value `reported` is unaffected. M1 and M2 concern only the old
  "reported" wording for an unresolved term.
- *Known transient red.* `ExamplePackCoverageTest` is red from WP01 until WP04, as tasks.md accepts.

**Coverage Summary Table:**

| Requirement Key | Has Task? | Task IDs | Notes |
|-----------------|-----------|----------|-------|
| FR-001 to FR-005 | Yes | WP01, WP02, WP04 | |
| FR-006 resolved-terms | Yes | WP02 (T010), WP04 (T018-T019) | M1, M2 wording |
| FR-007 to FR-010 | Yes | WP02, WP03, WP04, WP01 | |
| FR-011, FR-012 | Yes | WP05, WP03 | |
| NFR-001, NFR-002, NFR-004 | Yes | WP01, WP02, WP04 | |
| NFR-003 | By arrangement | tasks.md | |
| SC-001 to SC-003 | Yes | WP03, WP04, WP01 | |
| SC-004 | By arrangement | tasks.md | |
| C-001 to C-007 | By arrangement | WP rules, plan constraints | |

**Charter Alignment Issues:** none.

**Unmapped Tasks:** none.

**Metrics:**

- Total Requirements: 27 (12 FR, 4 NFR, 7 C, 4 SC)
- Total Tasks: 24 subtasks in 5 work packages
- Coverage: 100% (18 of 27 explicit, 9 by arrangement)
- Ambiguity Count: 0
- Duplication Count: 0
- Critical Issues Count: 0

## Next Actions

- The verdict is ready. Fold M1 before WP02 is re-claimed and M2 before WP04 is claimed; each is a wording edit to
  the prompt. Editing tasks.md makes this report stale, so re-run `/spec-kitty.analyze` afterwards.
