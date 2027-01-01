# Implementation Plan: Front door to a governed agent

**Branch**: `kitty/mission-front-door-governed-agent-01MB91VF` (lands on `mission/front-door-governed-agent`) | **Date**: 2027-01-01 | **Spec**: [spec.md](spec.md)
**Input**: Mission specification from `kitty-specs/front-door-governed-agent-01MB91VF/spec.md`

## Summary

Docs-led Mission with one build change. The configuration reference (#230) gets generated Spring configuration
metadata and a test that holds a new reference page to it; the guides then link that page instead of keeping key
lists. The MCP guide becomes a complete path for someone running the jar (#945), the upgrade route for
`.kittify/charter/charter.md` and the release-page rule are added (#944), the glossary is corrected and rebuilt
(#932), and #234 is narrowed with the registry evidence already in [research.md](research.md).

## Technical Context

**Language/Version**: Java 25 (Temurin 25 for the gates), Gradle wrapper of the repository; Markdown for the docs.
**Primary Dependencies**: Spring Boot 4.1.4 (BOM already in the build). New: `org.springframework.boot:spring-boot-configuration-processor`, version from the BOM, `annotationProcessor` only, on `:packs` and `:deployable`.
**Storage**: N/A.
**Testing**: one JUnit 5 test class in `service/deployable/src/test/java/ai/speckitty/charter/deployable/` beside `ShippedConfigurationTest`, reading the reference page through the same `charter.test.repo-root` argument and the merged `META-INF/spring-configuration-metadata.json` of the test classpath. Docs: `check_docs.py`, markdownlint-cli2, cspell, the site build for the glossary.
**Target Platform**: the docs site and the released jar's documentation; Linux x64 for the walk.
**Project Type**: existing multi-module Gradle project (`service/*`) and the `docs/` tree.
**Performance Goals**: N/A.
**Constraints**: no contract change (C-001); strict dependency verification (C-004); shared services untouched (C-003).
**Scale/Scope**: about 20 `charter.*` keys; 8 guide pages; 1 new page; 1 glossary source file.

## Charter Check

Activation `spec-kitty-charter`, revision `sha256:044eb143…`, fingerprint `sha256:a38958b2…` (software-dev/specify and
plan reads, 2027-01-01). Binding items that shape this plan:

| Item | State | How the plan meets it |
|---|---|---|
| `SPEC_KITTY_DOCS_CONVENTIONS` | active, required | Touched pages keep `doc_status`; `audience` entries resolve under `docs/context/audience/`; the new page declares them. |
| `NO_FULL_HEAVY_SUITES_IN_MISSION` | active, required | Named tasks only: `:packs:compileJava`, `:deployable:test --tests` for the two test classes, the style tasks of the two modules. CI runs the full gate. |
| `DIRECTIVE_051` (plan, implement, review) | active | Evidence below for all five controls; the processor is treated as a build-time hook and justified by #230. |
| `DIRECTIVE_030`, `DIRECTIVE_034`, `DIRECTIVE_041`, `DIRECTIVE_056` | active | One test, written first against the page skeleton; it is shown red by dropping a row; it asserts the observable agreement, not structure for its own sake. |
| `DIRECTIVE_037` living documentation | active | The three guides stop repeating keys and link the page the test holds. |
| `DIRECTIVE_010` specification fidelity | active | Every WP names its FRs; the review traces them. |
| Charter "The charter's model is canonical" | repository rule | No deprecated alias for a key; the page names only canonical forms. |
| Charter "How work lands", issue rules | repository rule | Findings by severity; `Closes #` for delivered issues; #234 narrowed, not closed. |

No conflict found. ADR: none needed; #230's design is stated in the issue, and no decision here changes a contract or
a responsibility (Wayfinder not required).

### Supply chain (DIRECTIVE_051, java-supply-chain toolguide)

| Control | Check | Result |
|---|---|---|
| Registry authenticity | Resolves through the build's configured repositories (ADR-0079: Google's Maven Central mirror, then Central); the coordinates are `org.springframework.boot`, the group of the BOM in use. | Maven Central `repo1.maven.org/maven2/org/springframework/boot/spring-boot-configuration-processor/4.1.4/` |
| Freshness | `Last-Modified` of the jar: 2026-12-17 14:36:58 GMT, the same release as `spring-boot-4.1.4.jar` (14:37:20) already verified in the build; latest release on Central is 4.2.1. | Not suspiciously new; same release train |
| Build-time hook | An annotation processor runs in `javac`. Justified by #230, which names it; it reads the compiled sources and writes one JSON resource. Allowlisted by adding it to `annotationProcessor` of two modules only. | Accepted (Operator confirmed the plan, 2027-01-01) |
| Reproducibility | `gradle/verification-metadata.xml` gets its SHA-256, written with an empty `GRADLE_USER_HOME` and compared with Central's published `.sha256` (`a001a659546b73317af2029fb634a157f13f14f257f108d9abe2cadf9a480458`); the build then runs with another empty cache. | Verified at implement |
| Incident / IoC | The POM declares no dependencies; a `.asc` signature is published. The GitHub Advisory Database lists no advisory for `org.springframework.boot:spring-boot-configuration-processor` (GraphQL `securityVulnerabilities`, MAVEN, queried 2027-01-01: 0). | No signal |

## Project Structure

### Documentation (this mission)

```
kitty-specs/front-door-governed-agent-01MB91VF/
├── spec.md
├── plan.md
├── research.md               # discovery and decisions
├── research/walk-2027-01-01.md
├── data-model.md             # the configuration-key record the page and the test share
├── quickstart.md             # how to check the Mission's outcome
└── tasks/
```

No interfaces: the Mission changes no contract; the page's table layout is defined in `data-model.md`.

### Source Code (repository root)

```
service/packs/build.gradle.kts                              # + annotationProcessor
service/deployable/build.gradle.kts                         # + annotationProcessor, + page as a test input
service/deployable/src/main/resources/META-INF/additional-spring-configuration-metadata.json   # new
service/deployable/src/test/java/ai/speckitty/charter/deployable/ConfigurationReferenceTest.java # new
gradle/libs.versions.toml, gradle/verification-metadata.xml
docs/guides/configuration-reference.md                      # new (kind: Reference)
docs/guides/{connect-an-agent-over-mcp,run-the-service,run-in-a-container,service-build,generate-a-client,README}.md
deploy/compose/compose.yaml
site/.contextive/definitions.yaml, docs/glossary/**
```

**Structure Decision**: existing layout; the new page sits with the guides it replaces lists in.

## Complexity Tracking

None.

## Implementation Concern Map

### IC-01 - Configuration metadata and its reference

- **Purpose**: one reference of every `charter.*` key that the build holds to the code.
- **Relevant requirements**: FR-008, FR-009, FR-010; NFR-002; C-004.
- **Affected surfaces**: `service/packs/build.gradle.kts`, `service/deployable/build.gradle.kts`, `gradle/libs.versions.toml`, `gradle/verification-metadata.xml`, `service/deployable/src/main/resources/META-INF/additional-spring-configuration-metadata.json`, `ConfigurationReferenceTest.java`, `docs/guides/configuration-reference.md`.
- **Sequencing/depends-on**: none.
- **Risks**: the processor may not read record `@param` javadoc (Q1): the test then ignores descriptions. Types in the metadata are Java names (`java.time.Duration`, `java.util.List<java.lang.String>`): the page shows the short form and the test maps by stripping packages, one rule. `@DefaultValue List<String>` gives no default in the metadata: the page shows "empty" for it, and the test reads "empty" as no default. Error Prone and NullAway already run as compiler plugins; a second processor must not disturb them.

### IC-02 - The front door and the MCP path

- **Purpose**: from the README to an agent asking, on one set of pages and one port.
- **Relevant requirements**: FR-001 to FR-007, FR-011, FR-014; NFR-001.
- **Affected surfaces**: `docs/guides/connect-an-agent-over-mcp.md`, `run-the-service.md`, `run-in-a-container.md`, `service-build.md`, `generate-a-client.md`, `README.md`, `deploy/compose/compose.yaml`; the draft `kitty-specs/.../release-page-v0.3.0.md`.
- **Sequencing/depends-on**: IC-01 (the links to the reference page).
- **Risks**: `run-in-a-container.md` and `service-build.md` also hold behaviour the reference does not (refusals, limits): only key lists move. The compose port change must keep `ShippedConfigurationTest` green.

### IC-03 - Glossary

- **Purpose**: the aggregator named `general-purpose`; the terms the README relies on defined.
- **Relevant requirements**: FR-012.
- **Affected surfaces**: `site/.contextive/definitions.yaml`, `docs/glossary/**`, possibly `docs/_meta/spelling-words.txt` and `terminology.yaml`.
- **Sequencing/depends-on**: none.
- **Risks**: the build needs a `read:packages` token for the toolkit; a new term's alias becomes an `avoid` rule across all docs, so no aliases are added. "Mission" may already be covered by "Mission step" / "Mission type": the new entry is the unit of work, with core as its executor.

### IC-04 - Issue settlement

- **Purpose**: #234 narrowed; #944, #945, #230, #932 closed by the PR.
- **Relevant requirements**: FR-013, FR-003.
- **Affected surfaces**: the tracker; the PR body.
- **Sequencing/depends-on**: after the review.
- **Risks**: none.
