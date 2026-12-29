### Breaking

- **A consultation says why it lists an item, and under which condition** (issues #782 and #783). A generated client
  must regenerate. Which items are listed, their order, their standing and their `appliesThrough` stay as they were.
  - `EffectiveContextArtifact` (the items of `getEffectiveActionContext` and `getEffectiveConsultationContext`) gains the
    required `listedInOwnRight`: true when a part of the read starts from the item (the stated step or mission type scopes
    it, it is project-wide, or it is an ancestor of the stated profile), whichever part listed it first.
  - `EffectiveContextArtifact` gains `reachedBy`: each `requires` or `suggests` relationship the read followed to the
    item, with its source and the `when` and `reason` its author wrote. The new schema is `ReachingRelationship`. A
    `when` is served as authored and never evaluated, and it limits the item only when `listedInOwnRight` is false.
    Conditions do not carry down a chain of requirements: follow `source` back. A `suggests` relationship is followed
    only as far as `depth` allows. Absent when none was followed.
  - `UnadoptedRequirement.requiredBy` changes from an array of URN strings to an array of `ReachingRelationship`, so a
    requirement its author limits to one case no longer reads as one for all. A client that read a URN reads `source`.
  - `ArtifactStanding` gains `title`, the title the pack listing gives, for every artifact the closure holds: an
    artifact in `consulted` or `notListed.items` can be judged worth reading without a second request.
  - The entity tag of every effective read moves once, so a tag kept from an earlier candidate never matches.
  - `consultation-context.feature` pins them.
