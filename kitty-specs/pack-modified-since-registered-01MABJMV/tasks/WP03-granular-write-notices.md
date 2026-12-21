---
work_package_id: WP03
title: Notices on the granular writes
dependencies: []
requirement_refs:
- FR-008
- FR-009
- NFR-003
- NFR-004
- SC-003
planning_base_branch: feat/pack-modified-since-registered
merge_target_branch: feat/pack-modified-since-registered
branch_strategy: Planning artifacts for this mission were generated on feat/pack-modified-since-registered. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into feat/pack-modified-since-registered unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-pack-modified-since-registered-01MABJMV
base_commit: 467774913bcba95e8697eeb288759a441045da83
created_at: '2026-12-21T06:26:44.841353+00:00'
subtasks:
- T012
- T013
- T014
- T015
- T016
- T017
phase: Phase 1 - Notices
agent: claude
history:
- at: '2026-12-21T06:40:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: java-jenny
authoritative_surface: service/packs/src/main/java/ai/speckitty/charter/packs/
create_intent:
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/PackNoticesMapper.java
- contracts/charter/schemas/PackContentRemoved.yaml
- contracts/charter/examples/Artifact.directive-written.yaml
- contracts/charter/examples/PackContentRemoved.directive.yaml
- contracts/charter/scenarios/pack-write-notices.feature
- contracts/charter/changes/2026-12-21-granular-writes-answer-notices.md
- contracts/charter/changes/2026-12-21-granular-removals-answer-notices.md
execution_mode: code_change
model: ''
owned_files:
- service/packs/src/main/java/ai/speckitty/charter/packs/application/ClosureImpactCheck.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/ActivationImpact.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/PackWriteStore.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/DirectiveRegistrationService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/ParadigmRegistrationService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/StyleguideRegistrationService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/ToolguideRegistrationService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/RelationshipRegistrationService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/ArtifactRemovalService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/application/RelationshipRemovalService.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/storage/CommitStorePackWriteStore.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/DirectiveController.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/ParadigmController.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/StyleguideController.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/ToolguideController.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/RelationshipController.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/PackRemovalController.java
- service/packs/src/main/java/ai/speckitty/charter/packs/infra/api/PackNoticesMapper.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/ClosureImpactCheckActivationsAffectedTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/PerArtifactImpactTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/DirectiveRegistrationServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/ParadigmRegistrationServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/StyleguideRegistrationServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/ToolguideRegistrationServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/RelationshipRegistrationServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/ArtifactRemovalServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/application/RelationshipRemovalServiceTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/api/DirectiveControllerTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/api/ParadigmControllerTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/api/StyleguideControllerTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/api/ToolguideControllerTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/api/RelationshipControllerTest.java
- service/packs/src/test/java/ai/speckitty/charter/packs/infra/api/PackRemovalControllerTest.java
- contracts/charter/schemas/Artifact.yaml
- contracts/charter/schemas/RelationshipRegistered.yaml
- contracts/charter/schemas/PackContentRemoved.yaml
- contracts/charter/schemas/PackRegistrationNotices.yaml
- contracts/charter/schemas/_index.yaml
- contracts/charter/paths/packs_packId_artifacts_kind_artifactId.yaml
- contracts/charter/paths/packs_packId_relationships.yaml
- contracts/charter/examples/Artifact.directive-written.yaml
- contracts/charter/examples/PackContentRemoved.directive.yaml
- contracts/charter/examples/RelationshipRegistered.requires.yaml
- contracts/charter/examples/RelationshipRegistered.tension.yaml
- contracts/charter/scenarios/pack-write-notices.feature
- contracts/charter/scenarios/registration/pack-uninstall.feature
- contracts/charter/scenarios/mission-types.feature
- contracts/charter/scenarios/pack-removal.feature
- contracts/charter/scenarios/pack-write-refusals.feature
- contracts/charter/changes/2026-12-21-granular-writes-answer-notices.md
- contracts/charter/changes/2026-12-21-granular-removals-answer-notices.md
role: implementer
tags: []
task_type: implement
---

# Work Package Prompt: WP03: Notices on the granular writes

## ⚡ Do This First: Load Agent Profile

Use the `/spk-charter-profile-load` skill to load the agent profile specified in the frontmatter, and behave
according to its guidance before parsing the rest of this prompt.

- **Profile**: `java-jenny`
- **Role**: `implementer`
- **Agent/tool**: `claude`

If no profile is specified, run `spec-kitty agent profile list` and select the best match for this work package's
`task_type` and `authoritative_surface`.

---

## Objective

The granular writes answer the registration's `PackRegistrationNotices`: floor, locks and `activationsAffected`,
judged by the same rule. The writes are:

- `registerPack` and `putPack` of a directive, paradigm, styleguide or toolguide;
- `putPackRelationship`;
- `deletePackArtifact` and `deletePackRelationship`.

The two `DELETE`s answer `200 PackContentRemoved` in place of `204`. That is Breaking, and supersedes
`DM-01M6TQ62HXYF362GAFS2BZ3PGF`. `deletePack` stays `204`.

## Context

- **Spec:** FR-008, FR-009; NFR-003; SC-003.
- **Design:** §5 (the evidence, the design, the contract shape and the alternatives), §6.1 to §6.4 for WP03's
  fragments, examples and scenarios, and §7 row "Notices".
- **The Operator's answers:** one full notices shape (D4); the registration's notice rule, so a body-only change names
  no activation (D6); "200 with notices, reverse DM" (D3). The change releases after rc.7, so the Breaking fragment
  must say plainly what a consumer changes.
- You share no file with WP01 or WP02, and can run beside them.

## Subtasks

### T012: the impact check names activations for a write

- `ClosureImpactCheck.judge(Write)` passes `namingActivations = true` (`:168`).
- Update the `ActivationImpact` javadoc: "a registration" becomes "a write".
- `ClosureImpactCheckActivationsAffectedTest.aPerArtifactWriteDoesNot...` (`:107`) changes with the model: a write
  now asks the slice. Rename it, and assert the answer.
- `PerArtifactImpactTest`'s listing bound must hold (NFR-003).

### T013: the write store returns the notices

- `PackWriteStore.commit` returns the revision together with the `Notices` that
  `CommitStorePackWriteStore.requireClosuresCompose` computes; today they are discarded.
- The removal services already call `impact.judge`. They keep its `noticesOrRefuse` result.

### T014: the services

- The directive, paradigm, styleguide, toolguide and relationship registration services, and the artifact and
  relationship removal services, carry the notices in their results.
- After the commit, each calls `ImpactCheck.committed(packId, notices)`, as a registration does.

### T015: the controllers

- A new `PackNoticesMapper` maps `ImpactCheck.Notices` to the generated `PackRegistrationNotices`. It mirrors
  `PackRegistrationMapper`'s notices mapping; that file belongs to WP01, so do not edit it.
- The four artifact controllers set `Artifact.notices` on their write answers only.
- `RelationshipController` sets `RelationshipRegistered.notices`.
- The `DELETE`s answer `200` with `PackContentRemoved` (`notices`, `_links.artifacts`) and keep the `ETag`
  (`PackRemovalController`, `RelationshipController`).

### T016: the contract

- `Artifact.yaml`: optional `notices`, "only in the answer of a per-artifact write, and always there".
- `RelationshipRegistered.yaml`: `notices`, required.
- New `PackContentRemoved.yaml` (design §5.3); add it to `_index.yaml`.
- `PackRegistrationNotices.yaml`: the description names every carrier: the registration result, `PackImpact`,
  `Artifact`, `RelationshipRegistered` and `PackContentRemoved`.
- The paths: `packs_packId_artifacts_kind_artifactId.yaml` and `packs_packId_relationships.yaml` change their
  `DELETE` from `204` to `200 PackContentRemoved`, keep the `ETag` header, and update the description text that says
  "answers 204".
- Examples: `Artifact.directive-written.yaml` and `PackContentRemoved.directive.yaml` are new, and
  `RelationshipRegistered.*.yaml` gain `notices`. Point the write operations' examples at the written variant; the
  item reads keep `Artifact.directive.yaml`.

### T017: the scenarios and the fragments

- `pack-write-notices.feature`, with one activation over the pack:
  - an artifact `DELETE` of an in-force directive names it;
  - a body-only `PUT` names none;
  - a relationship `PUT` that changes nothing in force answers empty lists;
  - an artifact `DELETE` that removes a preset item answers `floorRemoved`.
- Move every `204` expectation of the two `DELETE`s to `200`: about 33 steps, in at least `pack-uninstall.feature`,
  `mission-types.feature`, `pack-removal.feature` and `pack-write-refusals.feature`. Grep for more:
  `grep -rn -A3 'DELETE "/packs/[^/"]*/\(artifacts\|relationships\)' contracts/charter/scenarios`. A further file is
  a small out-of-map edit, recorded with a one-line rationale. `deletePack` steps stay `204`.
- The fragments: the WP03 `### Added` (with the `RelationshipRegistered.notices` consumer note) and the
  `### Breaking`, as drafted.

## Branch Strategy

- **Planning branch:** `feat/pack-modified-since-registered`. **Final merge target:**
  `feat/pack-modified-since-registered`. The branch then goes to `main` in one PR, which the Operator merges.
- **Where to work:** the execution worktree is allocated per computed lane from `lanes.json`. Run `spec-kitty agent
  action implement <WP> --agent claude` and work where it puts you.
- **Commits:** every commit ends with `Co-Authored-By: Claude <noreply@anthropic.com>` and names no model. Never push
  to `main`.

## Definition of Done

- `./gradlew verifyAll` passes on Java 25 for the modules you touched, or the narrowest set that covers them. Report
  the exact commands.
- No test is weakened or excluded to pass. Tests and examples carry only the canonical shape, except refusal tests.
- Each new behaviour has a test, written first where that gives useful feedback. Report the actual sequence.
- Every finding is handled when the work lands (charter, "How work lands").
- No `deletePackArtifact` or `deletePackRelationship` answer is `204` any more, and `deletePack` is unchanged.

## Risks and reviewer guidance

- **Breaking for hand-written clients that test `204`.** The fragment says what to change.
- **Glue.** If new step glue is needed, add it in a new steps class of your own.
