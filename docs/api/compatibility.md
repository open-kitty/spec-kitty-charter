---
title: Versioning and compatibility
description: How the charter service contract is versioned and what a consumer can rely on across releases, and the rules core's retired in-process surface followed.
doc_status: draft
updated: 2027-01-01T00:00:00Z
type: API
kind: Reference
related:
  - api/python-package
  - api/service-contract
  - architecture/contract-and-dtos
audience:
  - profile: contract-consumer
    guidance_text: Read this to learn which changes are minor, which are major, and which release to pin.
---

# Versioning and compatibility

How the charter service contract is versioned and what a consumer can rely on across releases, and the rules core's in-process surface followed before it was retired. The rules derive from the `charter.offering.api` docstring in core (`src/charter/offering/api.py`), core ADR [`2026-10-03-1`](https://github.com/open-kitty/spec-kitty/blob/main/docs/adr/4.x/2026-10-03-1-charter-read-write-service-strangler.md) (the staged Java service strangler) and [Contract and DTOs](/architecture/contract-and-dtos/). No Python package ships from this repository ([ADR-0008](/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts/), [ADR-0010](/adr/0010-cutover-scope-and-seam-boundary/)).

> **Partly built.** The service contract is released, from `v0.2.0` on as a final release, and its build checks that response schemas are closed and runs the breaking-change check. Every service release bundles a released contract, and from `v0.2.0` on one release publishes all artefacts at one version ([ADR-0103](/adr/0103-one-version-and-one-release-for-every-artefact/)); where to get it and what to pin: [For contract consumers](/development/contract-consumers/). The Python surface below was core's and is retired. See the [API overview](/api/).

## Core's retired in-process surface

Core versioned this surface, not this repository. The Java service replaced it
([ADR-0008](/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts/)). The rules were:

- The public surface was `__all__` of `charter.offering.api`. A symbol outside it carried no compatibility promise.
- Adding a symbol was a **minor** release. Removing or renaming a symbol, changing a signature incompatibly, or
  changing an `ArtifactKind` fact was a **major** release.
- Core enforced the surface's shape (importable, sorted, every symbol tagged public in its disposition census).

## Service contract

- The contract has its own `info.version` and `CHANGELOG.md`. An unreleased version carries a
  `-SNAPSHOT` suffix.
- Response schemas are **closed** (`additionalProperties: false`), so any response change is a
  new schema version and a new contract release.
- The contract is published as `0.y.z` while it iterates with core's generated client, and
  1.0.0 is minted once the operator judges it stable ([ADR-0022](/adr/0022-contract-versions-start-at-0-x/)).
- A breaking-change check compares the contract with its last released version of the same
  line: from 1.0.0 the same major version, and while the major is 0 the same `0.y`. A breaking
  change needs a new line and a core-side migration of its generated DTOs:
  - while the major is 0, a minor bump (`0.y` to `0.(y+1)`) may break, and a patch may not;
  - from 1.0.0, a major bump may break, and a minor or a patch may not.
- A bump that may break needs a `### Breaking` subsection in the contract `CHANGELOG.md` that
  lists each break. The build then shows what the new version breaks against the previous
  release, for information only. How the released version is found:
  [the released baseline](https://github.com/open-kitty/spec-kitty-charter/blob/main/contracts/lint/README.md#the-released-baseline).
- The core pins one contract release. Raising the pin regenerates its DTOs in the same change,
  and the release's conformance corpus must pass against every implementation still
  answering.
- The URL prefix `/api/v1` stays through 0.x and at 1.0.0; it names the API generation that
  1.0.0 stabilizes, not the release number. After 1.0.0 it changes only with a major version.

## Between the two surfaces

While both answered, they exposed one [logical model](/architecture/logical-model/), and a difference between them for
the same inputs was a defect in one of them. Where the service answers differently from core on purpose, the
[divergence register](/conformance/divergence-register/) records it.
