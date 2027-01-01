---
title: Python package API
description: Historical record of core's retired in-process charter surface, charter.offering.api — its entry points, types, operations and errors.
doc_status: superseded
updated: 2027-01-01T00:00:00Z
type: API
kind: Reference
related:
  - api/compatibility
  - architecture/logical-model
audience:
  - profile: contract-consumer
    guidance_text: "Read this for the in-process surface: symbols, types, operations and errors."
---

# Python package API

**Historical: core's retired in-process surface.** The Java service replaced core's Python charter
([ADR-0008](/adr/0008-rewrite-and-replace-against-bdd-and-openapi-contracts/),
[ADR-0010](/adr/0010-cutover-scope-and-seam-boundary/)). To ask Charter for governance today, use the
[service contract](/api/service-contract/).

This page records what `charter.offering.api` in core (`src/charter/offering/api.py` in
[`open-kitty/spec-kitty`](https://github.com/open-kitty/spec-kitty)) exposed before it was retired. No Python package
of that surface ships from this repository. The types below were transitional shapes, which the DTOs generated from
the OpenAPI contract replaced ([ADR-0004](/adr/0004-public-api-returns-generated-dtos/)). Present tense below
describes the surface as it was.

## Entry point

```python
from charter.offering.api import (
    ArtifactKind, slug_for,
    AssetRepository, AssetManifest,
    AssetResolutionError, AssetNotFoundError, AssetPathEscapeError,
    load, CatalogLoadResult,
    evaluate, RoutingRecommendation,
)
```

`charter.offering.api` is the single, enumerable manifest of the public surface: its
`__all__` lists every public symbol, sorted. Anything not in `__all__` is internal, even when
importable. How far core's runtime uses it today is in [Problem](/context/problem/). The import move made it the
only entry point for core's callers (spec-kitty#6188, epic spec-kitty#6099).

## Artifact kinds

| Symbol | Kind | Purpose |
|---|---|---|
| `ArtifactKind` | `StrEnum` | The artifact-kind taxonomy and its per-kind facts. See [Logical model](/architecture/logical-model/#artifact-kinds). |
| `slug_for(kind: str, identifier: str) -> str` | function | The canonical, filesystem-safe slug for an artifact identity. Pure. Directive ids are lower-cased with `_` turned into `-`; other ids are kept; the result is percent-quoted. |

`ArtifactKind` members: `directive`, `tactic`, `styleguide`, `toolguide`, `paradigm`,
`procedure`, `agent_profile`, `mission_step_contract`, `template`, `asset`, `glossary_pack`,
`anti_pattern`, `skill`. Properties: `plural`, `glob_pattern`, `has_built_in_content_dir`,
`activatable`, `org_requirable`, `selection_overlayable`, `has_layered_repository`,
`effective_when_absent` (`"all"` or `"required"`) and `operator_token`. Class methods:
`from_plural(plural)` and `from_operator_token(token)`; the latter raises
`MissionTypeNotAnArtifactKind` for `mission-type`. Every kind has an operator token; which
tokens the activation commands accept (`CHARTER_KIND_TOKENS`) is in the
[Artifact kinds table](/architecture/logical-model/#artifact-kinds).

## Assets

| Symbol | Kind | Purpose |
|---|---|---|
| `AssetManifest` | frozen Pydantic model, extra keys forbidden | The `*.asset.yaml` sidecar: `id`, `mime`, `path`, optional `title`. |
| `AssetRepository(built_in_dir=None, *, org_dirs=None, project_dir=None)` | class | Resolves asset ids across the built-in, org and project layers; later layers win. |

Operations on `AssetRepository`:

- `get(asset_id) -> AssetManifest | None`, `list_all()`, `get_provenance(asset_id)` — the
  layered-repository reads.
- `source_path(asset_id) -> Path` — the manifest file that declared the id.
- `resolve_path(asset_id) -> Path` — the blob path, anchored at the winning layer's root and
  contained.

Errors (all fail closed, catchable by type):

| Error | Raised when | Attributes |
|---|---|---|
| `AssetResolutionError` | base class of asset failures | — |
| `AssetNotFoundError` | no manifest resolves the id | `asset_id` |
| `AssetPathEscapeError` | the blob path escapes its root by `..` or a symlink | `asset_id`, `blob_path`, `root` |

## Model and task-type routing

| Symbol | Kind | Purpose |
|---|---|---|
| `load(catalog_path: Path \| None = None) -> CatalogLoadResult \| None` | function | Loads and validates the model-to-task-type catalog. Returns `None` when the catalog is missing or invalid as a whole; raises `pydantic.ValidationError` for a malformed entry. |
| `CatalogLoadResult` | frozen dataclass | `catalog` (the validated catalog) and `is_stale`. |
| `evaluate(catalog, task_type, profile, *, recommended_model_tier=None, model_tier_override=None) -> RoutingRecommendation` | function | Pure and deterministic. Never raises on "no match"; returns fewer candidates instead. |
| `RoutingRecommendation` | frozen dataclass | `task_type`, `objective`, `override_mode`, `candidates`, `model_tier`; properties `catalog_candidate` and `profile_candidate`. |

Under the advisory override mode, both the catalog pick and the profile's declared model are
returned with provenance; neither is enforced over the other.

## Gaps in today's surface

The designed package exposes the [logical model](/architecture/logical-model/), but core's
`charter.offering.api` covers only kinds, assets and model routing. These operations exist in core
behind other modules and have no public entry point yet:

| Operation | Where it lives in core today |
|---|---|
| Action-scoped context | `charter.activation` (`spec-kitty charter context --action <name>`) |
| Profile resolution | `charter.activation.profile_resolution`, `AgentProfileRepository` |
| Active charter | `charter.activation` (CLI: `spec-kitty charter` status commands) |
| Pack listing | CLI only today (`spec-kitty charter pack list`) |
| Artifact lookup | `charter.offering` repositories; only `AssetRepository` is public |
| Graph query | `charter.offering.drg` (`DRGGraph`, `NodeKind`, `Relation`) |
| Diagnostics | `AgentProfileRepository.skipped_profiles` (`charter.offering.agent_profiles.repository`) and the CRG merge counts, surfaced by the CLI only (`spec-kitty doctor charter-packs --json`) |

The activation plan and commit (`plan_activation`, `commit_plan` in
`charter.activation.activation_engine`) is the planned write surface; it also has no public
entry point yet.

Adding them to the public surface was part of the import-move precondition, done under epic
spec-kitty#6099 (spec-kitty#6188). Each addition is a minor version; see
[Versioning and compatibility](/api/compatibility/). The reads above are the operations of the
[service contract](/api/service-contract/).
