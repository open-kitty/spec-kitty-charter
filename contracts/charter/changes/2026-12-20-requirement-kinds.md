### Added

- `MissionType` (`getPackMissionType`, `getEffectiveMissionType`) answers `requirementKinds`, required and possibly
  empty: the requirement kinds the mission type declares, each `{prefix, term, coverage}` (`RequirementKind`), in
  stored order; the effective read answers the layer-merge winner's list whole (ADR-0092). A client generated from
  this contract refuses a MissionType answer without `requirementKinds`, so it needs a service of this release or
  later. Read an empty list as "no requirement kinds", never as a cue to fall back to a built-in set. The `coverage`
  value set (`gated`, `reported`, `untracked`) may widen while the contract is 0.x: refuse or skip a kind whose
  coverage you do not know, never crash on it. Read the member through `getEffectiveMissionType`, the literal read
  that answers it: #796 is still open, and a generated client that builds `getEffectiveArtifact` with
  `kind=mission_type` reaches the same URL and fails to decode the mission-type envelope, this member included.
- The scenarios check it: `scenarios/mission-types.feature` reads software-dev's four declared kinds whole in
  authored order and documentation's empty list, and `scenarios/effective-mission-types.feature` reads the
  layer-merge winner's list whole under an activation, never merged with the replaced version's, and `[]` for a
  winner that declares none.
