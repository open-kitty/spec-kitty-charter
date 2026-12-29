### Breaking

- **A consultation says why it lists an item, and names what it lists beside its items** (issues #782 and #783). A
  generated client must regenerate: three closed response schemas gain a member. No member changes or goes away, and
  which items are listed, their order, their standing and their `appliesThrough` stay as they were.
  - `EffectiveContextArtifact` (the items of `getEffectiveActionContext` and `getEffectiveConsultationContext`) gains
    `reachedBy`: each `requires` or `suggests` relationship the read followed to the item, with its source and the
    `when` and `reason` its author wrote. The new schema is `ReachingRelationship`. A `when` is served as authored and
    never evaluated. A `suggests` relationship is followed only as far as `depth` allows, and one the read did not
    follow is not listed. Absent when none was followed.
  - `UnadoptedRequirement` gains the required `reachedBy`, the same relationships beside `requiredBy`, so a requirement
    its author limits to one case no longer reads as one for all, and the required `title`.
  - `ArtifactStanding` gains `title`, the title the pack listing gives, for every artifact the closure holds: an
    artifact in `consulted` or `notListed.items` can be judged worth reading without a second request.
  - The entity tag of every effective read moves once, so a tag kept from an earlier candidate never matches.
  - `consultation-context.feature` pins the three.
