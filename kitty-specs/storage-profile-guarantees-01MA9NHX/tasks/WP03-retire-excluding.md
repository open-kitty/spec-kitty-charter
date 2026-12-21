---
work_package_id: WP03
title: Retire the agent profile's excluding
dependencies:
- WP02
requirement_refs:
- FR-005
- NFR-002
- NFR-004
- C-003
- SC-002
planning_base_branch: main
merge_target_branch: main
branch_strategy: Planning artifacts for this mission were generated on main. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into main unless the human explicitly redirects the landing branch.
subtasks:
- T012
- T013
- T014
- T015
- T016
phase: Phase 2
history:
- at: '2026-12-20T14:00:00Z'
  actor: claude
  action: Added for the Operator's acceptance of Keystone D15 (relayed by the Root Dispatcher)
authoritative_surface: service/profiles/src/main/java/ai/speckitty/charter/profiles/domain/Exclusion.java
create_intent: []
execution_mode: code_change
owned_files:
- service/profiles/src/main/java/ai/speckitty/charter/profiles/domain/Exclusion.java
- service/profiles/src/main/java/ai/speckitty/charter/profiles/domain/AgentProfile.java
- service/profiles/src/test/java/ai/speckitty/charter/profiles/domain/AgentProfileEntityTest.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/AgentProfileBinding.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/AgentProfileDso.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/AgentProfileYaml.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/AgentProfileYamlTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/ProfileEnhancementImpactTest.java
- service/profiles-edge/**
- service/pack-validation/src/main/java/ai/speckitty/charter/packvalidation/roundtrip/MeaningComparator.java
- service/deployable/src/test/java/ai/speckitty/charter/deployable/ProfileCorpusTest.java
- contracts/charter/**
- contracts/packs/**
- docs/adr/0078-agent-profile-selection-performer-and-effective-profile.md
tags: []
tracker_refs: []
---

# WP03: Retire the agent profile's excluding

The Operator accepted Keystone decision D15 on 2026-12-20 ("Accept D15, retire excluding"), relayed by the Root
Dispatcher; the assessment is Charter PR #822, section 14. `excluding` is removed outright from the packs schema, the
contract, the domain and the decision-7 refusal path: no deprecation window and no legacy reader (charter, "Designing
during the rewrite"). A pack that still authors it is refused as an unknown key (ADR-0036); none does on Open Packs
main or v0.2.1 (Keystone). The break ships with a `### Breaking` fragment (ADR-0022).

Consumer check: the only reader found outside Charter is Core's own union resolver
(`src/charter/offering/agent_profiles/repository.py`, `_apply_excluding`), the consumer Keystone names and the engine
Saving Grace deletes. No Core code reads the contract's `AgentProfileExcluding` or `AgentProfileFieldValues`.

Ownership: the changes inside `service/profiles/.../domain/resolution/` (the `ProfileField` row, the decision-7
refusal path and their tests) fall under WP02's surface, which this work package depends on; the rest is listed above.

## Ownership drift (recorded 2026-12-21)

The retirement reached further than its list: the docs that described `excluding` as live (found by its review), the kernel refusal-code javadoc, two tests in other modules, Charter's own example profile and its restamped manifest, and the docs changelog entry. The files this work package changed outside `owned_files`:

- `docs/adr/0036-round-trip-fidelity-is-equality-of-meaning.md`
- `docs/adr/0042-pack-level-files-sanitized-shapes-and-the-derived-manifest.md`
- `docs/architecture/logical-model.md`
- `docs/changelog/2026-12-20-agent-profile-excluding-retired.md`
- `docs/guides/check-packs.md`
- `docs/guides/service-build.md`
- `service/kernel/src/main/java/ai/speckitty/charter/kernel/domain/RefusalCode.java`
- `service/pack-doctor/src/test/java/ai/speckitty/charter/packdoctor/PackDoctorMainTest.java`
- `service/pack-validation/src/test/java/ai/speckitty/charter/packvalidation/roundtrip/MeaningComparatorTest.java`
- `service/packs/src/testFixtures/resources/example-packs/built-in/agent_profiles/java-jenny.agent.yaml`
- `service/packs/src/testFixtures/resources/example-packs/built-in/pack-manifest.yaml`
- the resolution package (`service/profiles/src/{main,test}/java/.../domain/resolution/`, eleven files), WP02's surface, as noted above

The list is left as finalized: ownership serves to keep concurrent lanes apart, this single-branch Mission is merged,
and widening it now would overlap other work packages' lists. This section is the record of the actual footprint.
