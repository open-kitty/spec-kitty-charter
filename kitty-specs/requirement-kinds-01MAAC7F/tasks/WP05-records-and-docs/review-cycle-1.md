---
affected_files: []
cycle_number: 1
mission_slug: requirement-kinds-01MAAC7F
reproduction_command:
reviewed_at: '2026-12-20T20:07:59Z'
reviewer_agent: claude
wp_id: WP05
---

# WP05 review (reviewer-renata): changes requested

REASONS outcome: approved scope, but two MEDIUM accuracy defects in the records must be fixed before approval.
Docs checks (frontmatter, related, freshness, links, terms, adr, changelog, orphans) pass in lane-e;
`DivergenceRegisterTest` passes (`./gradlew :packs:test --tests '*DivergenceRegisterTest*'`).

## MEDIUM

**Issue 1 (MEDIUM): the changelog headline overclaims.**
`docs/changelog/2026-12-20-a-mission-type-declares-its-requirement-kinds.md:26-27` says "so the kinds no longer live
in Core keyed by the type's id". They still do: Core keys them by id until its flip, which this mission does not do
(ADR-0092 Consequences; design section 8, "Core is not changed by this Mission"), and DIV-506, added in the same
commit, records exactly that as `open`. Fix: state what is true now, e.g. "so the kinds can move out of Core, which
keys them by the type's id until it adopts the field".

**Issue 2 (MEDIUM): DIV-506's Core evidence paths do not resolve.**
`docs/conformance/divergences.yaml:2120` and `docs/conformance/divergence-register.md:836` (and the `core`/Core text at
`divergences.yaml:2101-2104`, `divergence-register.md:830`) cite `requirement_mapping/grammar.py` and
`cli/commands/agent/mission_finalize_validation.py`. The register header (`divergences.yaml:26`) says core paths are
relative to core's `src/charter/` unless they start with a repository name; at `75477148` neither
`src/charter/requirement_mapping/` nor the repository-root path exists. The files are
`src/specify_cli/requirement_mapping/grammar.py` and
`src/specify_cli/cli/commands/agent/mission_finalize_validation.py` (verified with `git show 75477148:<path>`; the line
ranges 68-89, 81-83 and 720 are right). Precedent: `divergences.yaml:1890` writes `core: src/specify_cli/...`. Fix:
write the full `src/specify_cli/...` paths on both files and drop the hedge "paths as the mission design gives them".

## LOW (fold)

**Issue 3 (LOW): ADR-0044 `decision_status` lost a separator.**
`docs/adr/0044-mission-types-consolidated-into-one-sanitized-shape.md:6` reads "2026-11-13 (ADR-0077) 2026-12-17
(ADR-0089, ...) and 2026-12-20 (ADR-0092)": the "and" was replaced, not moved. Fix: "2026-11-13 (ADR-0077),
2026-12-17 (ADR-0089, accepted 2026-12-18) and 2026-12-20 (ADR-0092)".

**Issue 4 (LOW): the guide's example does not say whose pack it is.**
`docs/guides/compose-packs.md:151-157` shows bare `term:spec-kitty-core/...` terms with no context. The guide's
readers write org and project packs; by the rule stated four bullets later, those bare terms would be refused
`pack_reference_unqualified` in their pack. Fix: introduce it as the foundation pack's software-dev type, whose
glossary holds these terms (and, optionally, say a pack that does not hold them writes `<pack>::term:...`).

**Issue 5 (LOW): DIV-506 cites the wrong design section for the 4.0.0 target.**
`divergence-register.md:834` and `divergences.yaml:2117` say "(design section 8)"; the 4.0.0 target is in design
section 9 (item 3) and ADR-0092's Consequences, not section 8 (which lists what adoption needs). Fix: cite section 9 or
ADR-0092.

## NIT (fold)

**Issue 6 (NIT): "It does not read `requirement_kinds`"** (`divergence-register.md:830`, `divergences.yaml:2104`).
Core does have a `load_requirement_kinds` reading a separate `requirement-kinds.yaml` (dead, test-only; design section
8 item 7). Say "does not read a mission type's `requirement_kinds` field" so the line is unambiguous.

## Checked and fine

- ADR-0044 amendment note and decision-3 annotation state ADR-0092 decisions 1 to 3 and no more; they follow the
  file's amendment pattern ("The original text stands, and decision 3 is annotated"). `related` and `updated` bumped.
- ADR-0064 decision 11 row matches ADR-0092 decision 6 verbatim; the dated note's rationale comes from design
  section 5 (approved). `decision_status`, `related`, `updated` bumped.
- compose-packs term rule matches ADR-0092 decision 5 and its Clarification: unqualified cross-pack refused
  (`pack_reference_unqualified`); qualified but not held refused (`pack_reference_artifact_missing` /
  `pack_reference_pack_missing` outside the closure); bare and unresolved reported, not refused. The ID format is
  linked to the packs README "Requirement IDs" (WP01 must land that heading for `#requirement-ids` to resolve), not
  restated. Example is the canonical shape; no default set, no `must_map_to_wp`.
- DIV-506 id is free, on both files, with every schema field. Status `open` is right by the header: the service
  behavior lands in this same pull request, so the difference stands when the entry lands; `proposed` is for an
  operation not yet built.
- Changelog: no model named; consumer note (empty means none, gating from `coverage`, generated client needs this
  release) present (FR-012).
- Lane commit 01bdb1cc ends with `Co-Authored-By: Claude <noreply@anthropic.com>`, no model name. The ADR-0092 change in
  the range (6d16394e) came from the mission branch via merge, not from WP05.
