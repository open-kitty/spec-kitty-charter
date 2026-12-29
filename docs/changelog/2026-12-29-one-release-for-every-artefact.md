---
okf_version: "0.2"
title: One release for every artefact
description: From 0.2.0 on, one tag v<version> publishes the service, both contracts and the clients at the same version.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0103-one-version-and-one-release-for-every-artefact
  - development/contract-consumers
  - guides/service-build
  - guides/run-in-a-container
audience:
  - profile: contract-consumer
    guidance_text: Read this before you move from a release candidate to 0.2.0; the tag to look for changes.
  - profile: charter-service-contributor
    guidance_text: Read this before you change a version or prepare a release.
---

# 2026-12-29 — One release for every artefact

**From `0.2.0` on, one tag `v<version>` publishes everything Charter releases, at one version**
([ADR-0103](/adr/0103-one-version-and-one-release-for-every-artefact/), proposed).

- **Why.** The service, the charter contract and the packs contract each had a version and a tag. A consumer had to look up
  which ones belong together.
- **For a consumer.** Look for `v*` tags. No release follows on `service-v*`, `contract-charter-v*` or
  `contract-packs-v*`; what they published stays. The file names do not change
  ([For contract consumers](/development/contract-consumers/)).
- **The packs contract goes from `0.1.0-rc.8` to `0.2.0`.** The number says nothing about a break in it; its CHANGELOG
  does.
- **More on GitHub Packages.** The service, pack-doctor and both contracts are Maven packages there, beside the Java
  client. They are the release's own files.
- **A container image.** `ghcr.io/open-kitty/spec-kitty-charter/charter-service:<version>` holds the released jar, for
  linux/amd64 and linux/arm64 ([Run the service in a container](/guides/run-in-a-container/)).
- **`GET /info`** reports the same version for the service and both contracts.
- **For a contributor.** The version is set in `contracts/charter/openapi.yaml` and in the top heading of both contract
  CHANGELOGs, together. `gradle.properties` holds none. After a release the build refuses every commit until the next
  `-SNAPSHOT` is open. There is one procedure: [Release a version](/guides/service-build/#release-a-version).
- **Not released yet.** `v0.2.0` is prepared in a pull request of its own.
