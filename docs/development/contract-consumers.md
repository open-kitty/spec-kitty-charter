---
okf_version: "0.2"
title: For contract consumers
description: Where the charter and packs contracts are published, which release to pin, how to generate a client, and why core writes declared ids through it.
doc_status: draft
updated: 2026-12-29T00:00:00Z
type: Guide
kind: How-To
related:
  - guides/generate-a-client
  - guides/pin-the-packs-contract
  - guides/check-packs
  - guides/service-build
  - api/compatibility
  - adr/0022-contract-versions-start-at-0-x
  - adr/0103-one-version-and-one-release-for-every-artefact
audience:
  - profile: core-maintainer
    guidance_text: Read this for the release core pins, how core generates its client, and the rule that core writes declared ids, never file slugs.
  - profile: contract-consumer
    guidance_text: Read this to find, pin, verify and generate a client from the published charter contract.
  - profile: pack-author
    guidance_text: Read this for the packs contract your tools validate against, and where pack-doctor comes from.
---

# For contract consumers

This page is for anyone who builds against the charter service from outside this repository: spec-kitty core,
spec-kitty-open-packs, and any other client. It says where the contracts are published, which release to pin, and how
to get from a release to a working client. The contract is canonical here: a consumer generates from it and follows
it; it does not hand-write the shapes
([ADR-0021](/adr/0021-contract-first-seam-generated-client-and-routing-proxy/)).

There are two contracts. From `0.2.0` on, one release `v<version>` publishes both, with the service and the generated
clients, all at one version ([ADR-0103](/adr/0103-one-version-and-one-release-for-every-artefact/)):

| Contract | What it is | Version carrier |
|---|---|---|
| Charter contract | The service's OpenAPI 3.1 API, its scenarios and the activation document schema | `info.version` of `contracts/charter/openapi.yaml` |
| Packs contract | `file-kinds.yaml`, the pack JSON Schemas and the classifier conformance cases | The top heading of `contracts/packs/CHANGELOG.md`, which equals it |

**`v0.2.0` is not released yet.** The releases so far are candidates, each artefact on a line of its own, and stay
published there:

| Artefact | Candidates | Tag |
|---|---|---|
| Charter contract and clients | `0.2.0-rc.1` to `0.2.0-rc.13` | `contract-charter-v<version>` |
| Packs contract | `0.1.0-rc.1` to `0.1.0-rc.8` | `contract-packs-v<version>` |
| Service and pack-doctor | `0.1.0-rc.1` to `0.1.0-rc.13` | `service-v<version>` |

No release follows on those three lines. A tool that looks for the newest `contract-charter-v*`, `contract-packs-v*` or
`service-v*` tag must look for `v*` instead, or it stays on the last candidate without a message. The asset names are the
same on both. A `v*` release also has a `.sha256` for every asset, one `SHA256SUMS` over all of them, and an attestation
of each.

## The service and its contracts are one release

The service of a `v<version>` release is built from the same commit as the contracts beside it. So the contract a
released service serves is one you can download, verify and pin, and `GET /info` reports the same version for the service
and both contracts.

Among the candidates, the notes of a service release name the contracts it bundles. Two tags were never published and
have no assets: `service-v0.1.0-rc.2` and `service-v0.1.0-rc.9`. `service-v0.1.0-rc.3` bundles an unreleased contract,
whose content is that of `0.2.0-rc.3`.

## Where the charter contract is published

The same contract is published in three places. Pin the release; use the other two to look at it or to check what a
running service answers.

1. **A GitHub release, `v<version>`** (the reference to pin; `contract-charter-v<version>` for a candidate up to
   `0.2.0-rc.13`). Each release attaches these assets at
   `https://github.com/open-kitty/spec-kitty-charter/releases/download/<tag>/`:

   | Asset | Holds |
   |---|---|
   | `charter-openapi.yaml` | The single-file contract: its components kept, every `$ref` pointing inside the file |
   | `charter-openapi.yaml.sha256` | Its SHA-256 |
   | `charter-scenarios.tar.gz` | The contract scenarios, the conformance corpus |
   | `ActivationConfig.schema.json` | The JSON Schema of the activation document |
   | `charter-client-<version>.jar`, `.sha256` | The generated Java client (group `org.open-kitty`, package `org.openkitty.charter.client`, Java 21), from `0.2.0-rc.5` on ([#220](https://github.com/open-kitty/spec-kitty-charter/issues/220)) |
   | `charter-client-<version>-sources.jar`, `.sha256` | Its sources |
   | `openkitty_charter_client-<pep440>-py3-none-any.whl`, `.sha256` | The generated Python client (distribution `openkitty-charter-client`, Python 3.10 or later), at the version's PEP 440 form (`0.2.0rc5`), from `0.2.0-rc.5` on |

   Download and verify it:

   ```bash
   tag=contract-charter-v0.2.0-rc.13   # from 0.2.0 on: v<version>
   base="https://github.com/open-kitty/spec-kitty-charter/releases/download/$tag"
   curl -fsSLO "$base/charter-openapi.yaml"
   curl -fsSLO "$base/charter-openapi.yaml.sha256"
   sha256sum --check charter-openapi.yaml.sha256
   ```

   A checksum served beside its file proves the download is whole, not where it came from. Record the SHA-256 with
   your pin and compare it on every later download.

   **The Java client is also on GitHub Packages**, the Maven registry of this repository, from `0.2.0-rc.5` on, as
   `org.open-kitty:charter-client:<version>` with its sources and a POM that names its five runtime dependencies. The
   registry holds the release's own files: the release's workflow downloads them from the release, checks them against
   their checksums, publishes them and checks them again from the registry (`release-packages.yml`). GitHub Packages
   asks for a token even for a public package: a personal access token (classic) with `read:packages`, or the
   `GITHUB_TOKEN` of a workflow. With Gradle, put your GitHub user name and the token in `~/.gradle/gradle.properties`
   as `charterPackagesUsername` and `charterPackagesPassword` (or in the environment as
   `ORG_GRADLE_PROJECT_charterPackagesUsername` and `ORG_GRADLE_PROJECT_charterPackagesPassword`), and limit the
   repository to the client's group, so no other dependency is looked up there:

   ```kotlin
   repositories {
       mavenCentral()
       maven {
           name = "charterPackages"
           url = uri("https://maven.pkg.github.com/open-kitty/spec-kitty-charter")
           credentials(PasswordCredentials::class)
           content { includeGroup("org.open-kitty") }
       }
   }
   dependencies {
       implementation("org.open-kitty:charter-client:0.2.0-rc.13")
   }
   ```

   **From `0.2.0` on, the other artefacts are there too**, in the group `org.open-kitty.charter`; add
   `includeGroup("org.open-kitty.charter")` for them. They are the release's files and have no dependencies:

   | Coordinates | File of the release |
   |---|---|
   | `org.open-kitty.charter:charter-contract:<version>@yaml` | `charter-openapi.yaml` |
   | `org.open-kitty.charter:charter-contract:<version>:scenarios@tar.gz` | `charter-scenarios.tar.gz` |
   | `org.open-kitty.charter:charter-contract:<version>:activation-schema@json` | `ActivationConfig.schema.json` |
   | `org.open-kitty.charter:packs-contract:<version>@tar.gz` | `packs-contract.tar.gz` |
   | `org.open-kitty.charter:charter-service:<version>` | `spec-kitty-charter-service-<version>.jar` |
   | `org.open-kitty.charter:pack-doctor:<version>` | `pack-doctor-<version>.jar` |

   The service is also a container image ([Run the service in a container](/guides/run-in-a-container/)). The Python
   client is on the release only.

   With Maven, add a `<repository>` with that URL and a `<server>` of the same id in `settings.xml` holding your user
   name and the token. The GitHub release stays the reference to pin: compare the jar's SHA-256 with the release's
   `.sha256` if you pin by checksum.

2. **A running service, `GET /api/v1/openapi.yaml`.** The service answers the contract it was built with
   (`contracts/charter/openapi.yaml`, operation `getOpenApiDocument`). Like every operation it needs a bearer
   token. Its `ETag` is `"sha256:<digest>"`, the SHA-256 of the body, so you can check that a service answers the
   release you pinned without downloading it twice.
3. **The docsite**, which renders the snapshot of `main` as [the API reference](/reference/api/main/), with the raw
   file and its `.sha256` beside it. It shows the next version while it is being built (`info.version` ends in
   `-SNAPSHOT`), so read it, but never pin it.

[Generate your own client](/guides/generate-a-client/#step-1-get-the-contract-and-verify-it) has the commands for each
source.

## Which version to pin

Pin one release by its tag, the newest one your client is built for. The releases are listed at
`https://github.com/open-kitty/spec-kitty-charter/releases`.

- **Only release candidates exist so far** (operator ruling R1, 2026-11-16): `0.2.0-rc.1` to `0.2.0-rc.13`, published
  as GitHub pre-releases, never marked latest. Pin the newest candidate, and move to the final `0.2.0` once it is
  released.
- **The 0.x rules** ([ADR-0022](/adr/0022-contract-versions-start-at-0-x/),
  [Versioning and compatibility](/api/compatibility/)): while the major is 0, a minor may break and a patch may not.
  Each break is listed under `### Breaking` in the contract `CHANGELOG.md`, and a candidate may break the one before
  it. Read every CHANGELOG section between your pin and the new one, `### Breaking` included, before you raise your
  pin, and regenerate your client in the same change.
- **Generate tolerantly.** Under 0.x a minor may bring a new enum value or a new member in a response, and lists it
  under `### Breaking`, since response objects are closed. Generate with the options that tolerate both (below), so
  your client survives the change until you regenerate.
- **The URL prefix `/api/v1`** stays through 0.x and at 1.0.0.

## Generate a client

Follow [Generate your own client](/guides/generate-a-client/): it fetches the pinned release, verifies it, and generates
a Java or a Python client. The pins and options the guide uses; they match this repository's own Java client
(`client-java/`) on everything that affects decoding:

- **Generator:** openapi-generator **7.26.0** (`openapi-generator` in `gradle/libs.versions.toml`), the
  `openapi-generator-cli-7.26.0.jar` from Maven Central, checked against its SHA-1.
- **Java:** `-g java --library okhttp-gson` with
  `enumUnknownDefaultCase=true,disallowAdditionalPropertiesIfNotPresent=false,openApiNullable=false,containerDefaultToNull=true,dateLibrary=java8,hideGenerationTimestamp=true,useJakartaEe=true`,
  the normalizer rule `REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY=true`, over a copy of the contract whose closed
  objects are opened.
- **Python:** `-g python` with `enumUnknownDefaultCase=true,disallowAdditionalPropertiesIfNotPresent=false,hideGenerationTimestamp=true`,
  the normalizer rule `REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY=true` (without it an answer that carries an artifact
  body does not decode), and the enum template that maps an unknown value to `UNKNOWN_DEFAULT_OPEN_API`.

The guide's [options table](/guides/generate-a-client/#the-options-and-why) says why each is set.

## Core writes declared ids through its generated client

Operator ruling, 2026-11-25 (#485): *"Core will be made to write id's through the canonical client."*

- Core calls the service through the client it generates from the published charter contract, as above. It does not
  hand-write requests or translate shapes on the side.
- Core writes the **declared id** of each artifact: `DIRECTIVE_034`, `NO_FULL_HEAVY_SUITES_IN_MISSION`. A file slug,
  `NNN-title-slug` such as `034-test-first-development`, is not an id. The service does not translate it, and an
  activation that names one is refused `422 activation_invalid` with an `unknown_artifact` violation for it.
- The activation write normalizes only two spellings of a declared id: its full URN and a different letter case
  ([ADR-0020](/adr/0020-offering-and-activations/) D4).

So core maps a slug to its id where it reads the slug, from the pack the slug came from, before it calls the service.

## For pack authors: the packs contract and pack-doctor

Pack authors and spec-kitty-open-packs validate against the **packs contract**, not the charter contract.

- **Pin a release** (`v<version>`, or `contract-packs-v<version>` for a candidate up to `0.1.0-rc.8`): `packs-contract.tar.gz`, with `packs-contract.tar.gz.sha256` for the
  archive and `packs-contract.sha256` for each file in it. [Pin the packs contract](/guides/pin-the-packs-contract/)
  has the commands, and how to run the classifier conformance cases against your own reader.
- **Check packs with `pack-doctor`**, the pack checker attached to each release as
  `pack-doctor-<version>.jar` (Java 25, no service needed). It runs the checks a registration runs, in the same codes and words, against the packs
  contract of its own release. [Check packs](/guides/check-packs/) shows how to download, verify and run it.
- **Align to the latest charter.** spec-kitty-open-packs checks its packs with the `pack-doctor` CLI and aligns to the
  latest charter, `main`, without waiting for a release (operator ruling, 2026-11-25, #549). A pack author outside it
  pins a release, as above. When the charter's model changes, open-packs follows it:
  the charter keeps no reader of an old shape beside the new one.

The packs contract a release's `pack-doctor` checks against is that release's own, so one pinned `v<version>` pins both.
