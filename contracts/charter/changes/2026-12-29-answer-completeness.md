### Breaking

- **An answer says how complete it is** (issues #841 and #777, ADR-0101, proposed). A generated client must regenerate.
  - `completeness`, `complete` or `partial`, is a new required member of the answers that are put together from several
    parts: the offering, the pack item read and, under an activation, the lists, contexts, graph, reports, selections,
    the step prompt, the model recommendation, the agent profile and the mission type. Check it on each of them.
  - `GET /offering` no longer answers `500 pack_unreadable` when the content of a pack is invalid. It answers `200`,
    `partial`, serves the other packs, and lists the pack and each pack that builds on it in `refusedClosures`. A
    `pack.yaml` that cannot be read still refuses the whole offering.
  - Guidance under an activation is unchanged: it is refused when a pack it builds on cannot be read, and every answer
    that is served is `complete`. A later version may answer `partial`.
  - `getPackArtifact` serves the item's `node` when only `drg/fragment.yaml` cannot be read. It is `partial` when a
    graph shard cannot be read, with the reason in `diagnostics` as before.
  - `missingPacks` names the `pack_id` that `pack_dependency_unknown` or `pack_parent_unresolved` is about. It is a
    required member of a refused closure, empty for another reason, and an optional member of a problem.
  - A `pack_unreadable` refusal of a composition names the unreadable pack in `packs`.
