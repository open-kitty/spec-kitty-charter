### Breaking

- **How an item stands under an activation is read at `/meta`** (issue #796, ADR-0100, proposed). A generated client must
  regenerate.
  - `getEffectiveArtifact` is retired. Use the new `getEffectiveArtifactMeta`,
    `GET /activations/{activationId}/artifacts/{kind}/{artifactId}/meta`. The old address answers only for the kinds with
    an effective read of their own: `agent_profile`, `mission_type`, `asset`, `skill`, `glossary`, `routing_catalog`.
  - The new read takes `env`, but not `include` or `depth`. `EffectiveArtifactRead` loses `body`, `considerations` and
    `explicitAllowances`. Read the content through the answer's `artifact` link.
  - Items link the new relation `meta`. An item of another kind than those six no longer links `effective-artifact`:
    follow `meta` for its state, or `artifact` for its content.
  - An item of the effective list can be read when it links `meta`; an item of the asset list links `effective-artifact`
    instead. An `anti_pattern` and a `step_enhancement` link neither, as before. A client that shows a name as a link
    only when `effective-artifact` is present tests `meta`.
  - A token with `activation:read` alone can no longer read the content of a single tactic, directive, styleguide,
    paradigm, toolguide or procedure: `artifact` needs `offering:read`. `include=body` on the effective list and the
    context reads still needs `activation:read` only.
  - Pack Composer reads the retired address for every kind. It must follow `meta` for the state and `artifact` for the
    content.
  - `effective-source` and `effective-target` of a tension lead to `/meta`.
  - An asset has no standing, so its `/meta` is `404 kind_not_found` and it links no `meta`.
