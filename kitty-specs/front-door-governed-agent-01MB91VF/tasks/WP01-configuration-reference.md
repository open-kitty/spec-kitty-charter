---
work_package_id: WP01
title: Configuration metadata and its reference
dependencies: []
requirement_refs:
- FR-008
- FR-009
- FR-010
- NFR-002
- C-004
planning_base_branch: mission/front-door-governed-agent
merge_target_branch: mission/front-door-governed-agent
branch_strategy: Planning artifacts for this mission were generated on mission/front-door-governed-agent. During /spec-kitty.implement this WP may branch from a dependency-specific base, but completed changes must merge back into mission/front-door-governed-agent unless the human explicitly redirects the landing branch.
base_branch: kitty/mission-front-door-governed-agent-01MB91VF
base_commit: bbc6ec6fa0943f17ca94fae34bfb008acd3db43e
created_at: '2027-01-01T17:00:16.079882+00:00'
subtasks:
- T001
- T002
- T003
- T004
- T005
phase: Phase 1 - Reference
history:
- at: '2027-01-01T17:30:00Z'
  actor: system
  action: Prompt generated via /spec-kitty.tasks
agent_profile: ''
authoritative_surface: docs/guides/configuration-reference.md
create_intent:
- service/deployable/src/main/resources/META-INF/additional-spring-configuration-metadata.json
- service/deployable/src/test/java/ai/speckitty/charter/deployable/ConfigurationReferenceTest.java
- docs/guides/configuration-reference.md
execution_mode: code_change
model: ''
owned_files:
- gradle/libs.versions.toml
- gradle/verification-metadata.xml
- service/packs/build.gradle.kts
- service/deployable/build.gradle.kts
- service/deployable/src/main/resources/META-INF/additional-spring-configuration-metadata.json
- service/deployable/src/test/java/ai/speckitty/charter/deployable/ConfigurationReferenceTest.java
- docs/guides/configuration-reference.md
role: reviewer
tags: []
task_type: implement
tracker_refs: []
---

# Work Package Prompt: WP01 - Configuration metadata and its reference

## Do This First: Load Agent Profile

Load an agent profile for the role below and behave according to its guidance before parsing the rest of this prompt.

- **Role**: `implementer`
- **Profile override**: `` (empty means: select from the role)
- **Agent/tool**: `claude`

---

## IMPORTANT: Review Feedback

- **Has review feedback?**: check `review_ref` in `spec-kitty agent tasks status`.
- **You must address all feedback** before your work is complete.
- **Report progress** with `spec-kitty agent tasks add-history <WPID> --note "..."`.

---

## Review Feedback

*[If this WP was returned from review, the reviewer feedback reference appears in the status event log.]*

---

## Markdown Formatting

Wrap HTML/XML tags in backticks. Use language identifiers in code blocks.

---

## Objectives & Success Criteria

- The build generates `META-INF/spring-configuration-metadata.json` for every `@ConfigurationProperties` record of `:packs` and `:deployable`, and `additional-spring-configuration-metadata.json` declares the keys read another way (FR-008).
- `docs/guides/configuration-reference.md` lists every `charter.*` key with type, default, profile, secret flag, environment-variable form and meaning; secrets show no default; a second table lists the Spring keys the service sets and refuses (FR-009).
- `ConfigurationReferenceTest` fails on a key missing on either side, a type or default that differs, or a secret with a default (FR-010), and names the key.
- The processor enters with its SHA-256 recorded and checked against Central (C-004); the targeted gates pass on Java 25 (NFR-002).

## Context & Constraints

- Spec, plan (IC-01, "Supply chain"), `data-model.md` (the row rules), `research.md` ("Configuration inventory").
- Governance: `NO_FULL_HEAVY_SUITES_IN_MISSION` (named tasks only), `DIRECTIVE_051` (the five controls, evidence in plan.md), `DIRECTIVE_034`/`041`/`056` (one test, shown red, asserting the agreement), `SPEC_KITTY_DOCS_CONVENTIONS` (frontmatter of the new page; audience `governance-lead`, `charter-service-contributor`).
- `service-build.md` "Change a dependency": write verification metadata with an empty `GRADLE_USER_HOME`, review the diff, never hand-edit.
- The keys and their sources are in `research.md`; read the records before writing the page: `StorageProperties`, `CharterProperties`, `ContainerProperties`, `RegistrationProperties`, `GuideFetchProperties`, `PackSourceProperties`, `GuardWiring`, `application.yaml`, `application-container.yaml`.

## Branch Strategy

- **Strategy**: {{branch_strategy}}
- **Planning base branch**: {{planning_base_branch}}
- **Merge target branch**: {{merge_target_branch}}

> These fields are filled at finalization (with Spec Kitty: `spec-kitty agent mission finalize-tasks`).
> Do NOT change them by hand.

Start this work package with `spec-kitty agent action implement WP01 --agent <name> --mission front-door-governed-agent-01MB91VF`.

## Subtasks & Detailed Guidance

### Subtask T001 - Add the processor

- **Steps**: add `spring-boot-configuration-processor = { module = "org.springframework.boot:spring-boot-configuration-processor" }` to `gradle/libs.versions.toml` (version from the BOM, as the starters); add `annotationProcessor(catalog.lib("spring-boot-configuration-processor"))` to `service/packs/build.gradle.kts` and `service/deployable/build.gradle.kts`. Write verification metadata with `GRADLE_USER_HOME="$(mktemp -d)" ./gradlew --write-verification-metadata sha256 :packs:compileJava :deployable:compileJava`; compare the recorded SHA-256 with `a001a659546b73317af2029fb634a157f13f14f257f108d9abe2cadf9a480458`.
- **Files**: `gradle/libs.versions.toml`, `gradle/verification-metadata.xml`, the two build files.
- **Validation**: `build/classes/java/main/META-INF/spring-configuration-metadata.json` exists in both modules.

### Subtask T002 - Additional metadata

- **Steps**: declare `charter.token` (String, no default), `charter.scoped-tokens` (String, default empty), `charter.insecure-no-token` (String, no default), `charter.api.base-path` (String, `/api/v1`), `charter.container.secrets-dir` (String, `/run/secrets`) with descriptions, in `service/deployable/src/main/resources/META-INF/additional-spring-configuration-metadata.json`.

### Subtask T003 - The test, red first

- **Steps**: `ConfigurationReferenceTest` reads the page through `charter.test.repo-root`, parses the "Service keys" table (key, type, default, profile, secret, env var, meaning), loads every `META-INF/spring-configuration-metadata.json` from the test classpath (`ClassLoader#getResources`) and compares per `data-model.md`. Run it against a page with a missing row and see it fail naming the key.

### Subtask T004 - The page

- **Steps**: write `docs/guides/configuration-reference.md` (kind `Reference`, `doc_status: active`), the two tables, where a key can be set (property, env var, command line, container secrets file), and the rules about the token (at least 32 characters; never from the command line or system properties).

### Subtask T005 - Test input

- **Steps**: add the page to the test task's declared inputs in `service/deployable/build.gradle.kts` (`files.from(...)` of `ShippedConfigurationArguments`), so a page change reruns the test.

## Test Strategy (required)

- `ConfigurationReferenceTest` in `service/deployable/src/test/java/ai/speckitty/charter/deployable/`. Proof authority: the committed page and the committed sources.
- Commands (Java 25): `./gradlew :packs:compileJava :deployable:compileJava`, `./gradlew :deployable:test --tests '*ConfigurationReferenceTest' --tests '*ShippedConfigurationTest'`, `./gradlew :packs:spotlessCheck :deployable:spotlessCheck :deployable:checkstyleTest`, and `verifyAll`'s dependency verification through those tasks.

## Risks & Mitigations

- Error Prone or NullAway may react to the processor's generated output: it writes only a resource, so none expected; check the compile.
- `@DefaultValue List<String>` yields no default: the page writes `empty`, the test treats it as none.

## Review Guidance

- Trace FR-008 to FR-010; read the verification-metadata diff (only the processor's entries).
- Confirm the test goes red for a removed row and for a secret with a default.
