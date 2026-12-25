# Implementation Plan: Applicable authority

**Branch**: `kitty/mission-applicable-authority-01MAQ8MY`, landing on `feat/applicable-authority` | **Date**: 2026-12-25 |
**Spec**: [spec.md](spec.md) | **Decision**: [ADR-0097](../../docs/adr/0097-a-definition-declares-the-authority-a-decision-requires-and-an-activation-may-name-its-source.md) (Accepted)

## Summary

Two additive members, each declared, validated, stored and served, and nothing evaluated:

- `authority` on a lifecycle `Transition`, served on `MissionLifecycleTransition`. It follows ADR-0096's `on_transition`
  path through the lifecycle load, the per-pack facts and the resolved read.
- `authoritySource` on the activation document, served by the activation reads. It follows the activation
  `environment` member's path: canonical schema, contract schema, domain document, file codec and mapper.

## Technical context

- Java 25, Spring, Gradle (`./gradlew verifyAll`), generated DTOs (`charter-api`), the generated Java client.
- **Packs:**
  - `contracts/packs/schemas/lifecycle.schema.json` (`Transition`, closed);
  - `service/packs/.../infra/storage/Lifecycle{Dso,Yaml,Binding}.java`;
  - the missions domain `LifecycleTransition`;
  - `PacksMissionTypes`, and `MissionBodies` and `MissionJson` for the response.
- **Activations:**
  - `contracts/offering/schemas/ActivationConfig.schema.json` and `contracts/charter/schemas/ActivationConfig.yaml`;
  - the activations domain `ActivationDocument` and `DocumentRules`;
  - `ActivationFileCodec` and `ActivationMapper`.

## Choices made inside ADR-0097

- **The role pattern is kept equal, not shared.** Packs schemas are self-contained (no cross-file `$ref`), so the
  lifecycle schema has its own `RoleToken` definition, and a test pins it equal to `mission-type.schema.json`'s step
  `role`.
- **The `uri` is an absolute URI** (a pattern for a scheme, a colon and no whitespace, at most 2048 characters; not `format: uri`, which the generator would bind to `java.net.URI`). Nothing checks that it is reachable.
- **No new refusal code** (ADR-0097, considered options).
- **No change to steps.** A step's `role` is already served (`MissionStep.role`).

## Work packages

| WP | Scope | Depends on |
|---|---|---|
| WP01 | `authority` on lifecycle transitions: packs schema, load, expansion, per-pack checks, the resolved read, the contract member, unit and contract tests, a scenario | none |
| WP02 | `authoritySource` on the activation: canonical and contract schemas, domain document, codec, revision, the reads, tests, a scenario | none |
| WP03 | Qualification through the running service and the generated client; changelog fragments; docs; ADR-0097's built amendment; closeout | WP01, WP02 |

## Risks

- **Fingerprint stability:** an activation without `authoritySource` must keep its revision. This is checked by a test
  on a stored document from before the change.
- **Generated client:** the new optional response members must regenerate cleanly; checked by the client build in
  `verifyAll`.
