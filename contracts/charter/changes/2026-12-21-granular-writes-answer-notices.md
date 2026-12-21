### Added

- The granular writes answer the notices a registration answers (`PackRegistrationNotices`: the floor, lock and
  affected-activation changes), judged by the same rule (ADR-0093), so a body-only change names no activation:
  - `Artifact.notices`, only in the answer of `registerPack{Directive,Paradigm,Styleguide,Toolguide}` and
    `putPack{Directive,Paradigm,Styleguide,Toolguide}`, and always there;
  - `RelationshipRegistered.notices`, required;
  - `PackContentRemoved.notices`, the answer of `deletePackArtifact` and `deletePackRelationship` (see Breaking).

  A client generated from this contract refuses a `RelationshipRegistered` answer without `notices`, so it needs a
  service of this release or later. `pack-write-notices.feature` pins the notices of each write family.
