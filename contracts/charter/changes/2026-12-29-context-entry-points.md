### Added

- **A step's guidance can be asked as an agent profile, and a step links to it** (issue #784, ADR-0102). Additive: a
  request to `getEffectiveActionContext` without the new parameter gets the same answer as before, with one exception,
  the third point below.
  - `getEffectiveActionContext` takes the optional `agentProfile`, with the meaning, validation and refusals it has on
    `getEffectiveConsultationContext`: an unknown profile is `404 artifact_not_found`, an empty value is `400`. The stated
    profile is answered in the new optional member `EffectiveActionContext.agentProfile`, and its items carry
    `appliesThrough: profile`. A stated profile gives the answer another entity tag.
  - For a mission type in force, the two reads list the same artifacts, enhancements and tensions for the same step,
    profile, `env`, `include` and `depth`. For one not in force each keeps its answer: `getEffectiveActionContext` lists
    nothing, and the consultation still lists what the profile reaches and what is project-wide. Read
    `skipped.missionTypeNotInForce` on both.
  - A glossary term that a listed artifact names through `vocabulary` is now listed by `getEffectiveActionContext` as its
    glossary context, as the consultation already did. It was left out before, so the two could differ without a profile.
    A relationship to the glossary context itself is answered as before.
  - `getEffectiveMissionStep` links `effective-context`, the guidance for the step, as a template over the optional
    query parameters. A client goes from an activation to a step's guidance by links alone.
  - The `effective-context` template on an activation and on a consultation names every query parameter:
    `{?agentProfile,env*,include*,depth}` in place of `{?depth}`. On a consultation that walked a step, the link repeats
    the `agentProfile`, `env`, `include` and `depth` of the request, so it leads to the same guidance.
  - `consultation-context.feature` pins them.
