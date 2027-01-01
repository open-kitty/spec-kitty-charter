### Breaking

- **An expected artifact may say that its path starts at the project's root** (ADR-0106). A generated client must
  regenerate: the closed schemas `MissionExpectedArtifact` and `MissionExpectedInput` gain the optional `base`, with the
  one value `project`. Absent, `pathPattern` starts at the mission's own directory. Spec Kitty core's
  client of `0.3` refuses any `0.4` service. `mission-types.feature` and `effective-mission-types.feature` pin the field.
