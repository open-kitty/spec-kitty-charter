---
okf_version: "0.2"
title: A built-in pack is read-only on every write
description: The per-artifact and relationship writes and both DELETEs refuse a built-in pack, as ADR-0065 D3 decides, through the mutability check every pack write consults.
doc_status: active
updated: 2026-12-20T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0012-pack-mutability-policy
  - guides/compose-packs
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you add a pack write; the built-in level is judged by the mutability check it consults.
  - profile: pack-author
    guidance_text: Read this for why a write into a built-in pack is refused 409 registration_conflict.
---

# 2026-12-20 — A built-in pack is read-only on every write

**ADR-0065 D3 says a built-in pack is read-only, but only the whole-pack registration and the pack `DELETE` enforced
it.** A built-in pack placed as files under the configuration root took per-artifact edits, relationship writes and
both `DELETE`s, as the comment of 2026-12-19 on
[#773](https://github.com/open-kitty/spec-kitty-charter/issues/773) found.

- **The cause.** The rule was written into the registration's identity step, before the mutability check became the
  seam every pack write consults (#556), and never moved there. The check judged only the levels of the packs below the
  written one, not the written pack's own level.
- **The fix.** The rule is stated once (`ReadOnlyLevel`) and the mutability check judges it for every write into a
  stored pack: `registerPack` and `putPack` of a directive, a paradigm, a styleguide or a toolguide,
  `putPackRelationship`, `deletePackRelationship` and `deletePackArtifact` now answer `409 registration_conflict` and
  write nothing, once their own validation, existence and precondition checks pass; those refusals (a missing or stale
  `If-Match`, an unknown artifact or edge, a duplicate id on a `POST`, `artifact_referenced`,
  `relationship_not_registered`, the `422`s of a relationship write) answer as before. The registration and the
  pack `DELETE` call the same rule; their answers are unchanged.
- **The contract.** The code and the status were already declared on each operation; the `409` descriptions now name
  the case. No shape changes, and writes into org and project packs are unchanged. The contract fragment files it
  under `### Breaking`: a consumer that changed a built-in pack piecemeal stops doing so.
- **Not decided here.** Whether D3 itself changes is the Architect's question on #773. The ADR gains a dated note
  ([ADR-0065](/adr/0065-pack-registration-replaces-the-whole-pack/), note of 2026-12-20), and
  [Compose packs](/guides/compose-packs/) states the rule for every write.
