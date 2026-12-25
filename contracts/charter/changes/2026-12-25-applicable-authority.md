### Breaking

- **A lifecycle edge serves the authority it requires, and an activation names where its holders are found**
  (ADR-0097 decisions 2 and 3; #864). A generated client must regenerate: two closed response schemas gain a member.
  - `MissionLifecycleTransition` gains `authority`, the role token naming the kind of authority taking the edge
    requires (never the reserved `generic`, the pattern of `MissionStep.role`). It is absent when the lifecycle declares
    none, and a `"*"` or list `from` carries it onto every edge it expands to. The resolved mission-type read's `ETag` covers it. It names a kind, never a holder.
  - `ActivationConfig` gains `authoritySource` (`ActivationAuthoritySource`): `{uri}`, an identifier of where the
    holders of authority kinds and their delegations are found. Its `uri` matches a scheme, a colon and no whitespace
    (as ECMA-262 counts whitespace, which the pattern spells out), and has at most 2048 characters. A write with a `uri`
    that does not match, no `uri`, or another member is refused `422 activation_invalid` at `/authoritySource`. It is
    served by `getActivation` (`listActivations`, whose entries carry no document member, does not serve it), and the
    revision and `ETag` cover it. An activation that names none keeps its revision. Charter never fetches, resolves or
    checks the source, and holds no holder, identity or delegation.
  - What the executor does with them (ADR-0097 decision 5, Keystone D7) is stated in the two schemas' descriptions:
    - it resolves an edge's authority, and a step's `role` as the authority the step's decisions require, only
      against the source, never through profile selection or a guard;
    - with no source named, it proceeds and records the decision as asserted;
    - when the source answers, an actor who does not hold the authority is refused;
    - when a named source is unavailable, it reports this and refuses the decisions that require an authority.

    Cancelling an undertaking always requires the `operator` authority.
  - `MissionStep.role`'s description says it is also the authority kind the step's decisions require (decision 1).
  - `applicable-authority.feature` pins the reads, the ETags, the revision and the refusals.
