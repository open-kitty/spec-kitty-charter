### Breaking

- **An item can carry its title, and both lists can be searched by title (issue #928).** `EffectiveArtifact` and
  `EffectiveContextArtifact` gain an optional `title`, so a strict client must regenerate.
  - `include=title` serves the title of each item on `listEffectiveArtifacts`, `getEffectiveActionContext` and
    `getEffectiveConsultationContext`. Without it, the answers are as before.
  - `listEffectiveArtifacts` and `listPackArtifacts` take `title`, which keeps the artifacts whose title holds every word
    asked, upper and lower case alike. A page cursor of the effective list belongs to its `title` too.
  - `effective-include.feature` and `artifacts.feature` gain scenarios for both.
