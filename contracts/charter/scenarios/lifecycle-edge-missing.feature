@contract
Feature: A write that would put in force lifecycle guards for an edge the winning lifecycle lacks is refused
  ADR-0089 decision 6, ruled at write (Architect, 23 December 2026). A step enhancement's add_lifecycle_guards entry
  names an edge of the work-package lifecycle of its mission type. Composition already judges each held enhancement
  against the version of the type its target pack holds. When another pack replaces that type, the version in force
  is another one, and the lifecycle it references may lack the edge: the guards would then apply to nothing. A write
  that would put such an enhancement in force is refused 422 lifecycle_edge_missing, naming the enhancement and its
  pack, the edge and the version in force (its pack and pack_version):
  - on an activation write, before the document is stored;
  - at registration and on the impact-checked pack writes, once per stored activation whose closure the write joins and
    leaves so, that activation named in the detail (the gate the registration runs; a registration is pinned here).
  The reads are unchanged and never raise the code: a stored activation in that state is read as before, and its
  mission-type reads refuse its definition with 500 pack_unreadable, as they did.

  Background:
    Given the pack "edge-base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EB0A
      pack_version: 1.0.0
      parent_pack: null
      name: edge-base
      """
    And the pack "edge-base" with the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: doing
        title: Doing
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: doing
        event: claim
      - from: doing
        to: done
      - from: planned
        to: done
        event: skip
      """
    And the pack "edge-base" with the file "lifecycles/short.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: short
      title: Short work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: done
      """
    And the pack "edge-base" with the file "guards/review-ready.guard.yaml":
      """
      schema_version: '1.0'
      id: review-ready
      title: The work is ready for review
      interface: guard/1
      implemented_by: builtin:implementation-ready
      """
    And the pack "edge-base" with the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow of work packages
      work_package_lifecycle:
        lifecycle: wp
      steps:
        - id: work
          title: Work
      """
    And the pack "edge-base" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:flow/work
        kind: action
        label: work
      edges:
      - source: mission_type:flow
        target: action:flow/work
        relation: requires
      """
    And the pack "edge-gate" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EB1A
      pack_version: 1.0.0
      parent_pack: null
      name: edge-gate
      depends_on:
      - pack_id: 01M6ZRYK00000000000000EB0A
        range: '>=1.0'
      """
    And the pack "edge-gate" with the file "missions/flow/enhancements/claim.step-enhancement.yaml":
      """
      schema_version: '1.0'
      id: claim
      add_lifecycle_guards:
      - transition:
          from: planned
          to: doing
        guard:
        - ref: edge-base::guard:review-ready
      """
    And the pack "edge-gate" with the file "missions/flow/enhancements/finish.step-enhancement.yaml":
      """
      schema_version: '1.0'
      id: finish
      add_lifecycle_guards:
      - transition:
          from: planned
          to: done
        guard:
        - ref: edge-base::guard:review-ready
      """
    And the pack "edge-gate" with the file "step_enhancement.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: step_enhancement:claim
        target: edge-base::action:flow/work
        relation: enhances
      - source: step_enhancement:finish
        target: edge-base::action:flow/work
        relation: enhances
      """
    And the pack "edge-proj" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EB2A
      pack_version: 2.1.0
      parent_pack: null
      name: edge-proj
      depends_on:
      - pack_id: 01M6ZRYK00000000000000EB0A
        range: '>=1.0'
      overrides:
      - artifact: mission_type:flow
        replaces: 01M6ZRYK00000000000000EB0A
        version: 1.0.0
      """
    And the pack "edge-proj" with the file "lifecycles/direct.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: direct
      title: Straight to done
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: done
      """
    And the pack "edge-proj" with the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow without a doing state
      work_package_lifecycle:
        lifecycle: direct
      steps:
        - id: work
          title: Work
      """
    And the pack "edge-proj" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:flow/work
        kind: action
        label: work
      edges:
      - source: mission_type:flow
        target: action:flow/work
        relation: requires
      """

  Scenario: An activation write that would put in force guards for an edge the winning lifecycle lacks is refused 422, and nothing is stored
    edge-proj replaces flow with a version whose lifecycle has no edge from planned to doing. claim fits edge-base's
    version, which composition judges it against, but not the version in force.
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "edge-base"}, {"packId": "edge-gate"}, {"packId": "edge-proj"}], "selected": {"mission_type": ["flow"], "step_enhancement": ["claim"]}}
      """
    Then the response status is 422
    And the problem code is "lifecycle_edge_missing"
    And the field at "/detail" contains "step_enhancement:claim"
    And the field at "/detail" contains "edge-gate"
    And the field at "/detail" contains "planned -> doing"
    And the field at "/detail" contains "edge-proj 2.1.0"
    And the field at "/packs/0/packId" is "edge-gate"
    And the field at "/packs/1/packId" is "edge-proj"
    When I GET "/activations/a-1"
    Then the response status is 404

  Scenario: A selection that would put the enhancement in force is refused 422, and the stored document is unchanged
    Given the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "edge-base"}, {"packId": "edge-gate"}, {"packId": "edge-proj"}], "selected": {"mission_type": ["flow"]}}
      """
    When I remember the stored file of the activation "a-1"
    And I PUT "/activations/a-1/selections/step_enhancement/claim" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 422
    And the problem code is "lifecycle_edge_missing"
    And the stored file of the activation "a-1" is the remembered one

  Scenario: The twins: an enhancement whose edge the version in force has, or the same one without the replacement, is stored
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "edge-base"}, {"packId": "edge-gate"}, {"packId": "edge-proj"}], "selected": {"mission_type": ["flow"], "step_enhancement": ["finish"]}}
      """
    Then the response status is 201
    When I PUT "/activations/a-2" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "edge-base"}, {"packId": "edge-gate"}], "selected": {"mission_type": ["flow"], "step_enhancement": ["claim"]}}
      """
    Then the response status is 201

  Scenario: The twins: a winning version that names its lifecycle in another pack, and a type not in force, are stored
    edge-proj's version references edge-base's lifecycle wp, which has the edge, so the write is stored; the same
    reference to edge-base's short, which lacks it, is refused. Once flow is not in force, claim is not in force either
    (an enhancer stands only on a target in force), so the write is not refused.
    Given the pack "edge-proj" with the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow on edge-base's lifecycle
      work_package_lifecycle:
        lifecycle: edge-base::lifecycle:wp
      steps:
        - id: work
          title: Work
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "edge-base"}, {"packId": "edge-gate"}, {"packId": "edge-proj"}], "selected": {"mission_type": ["flow"], "step_enhancement": ["claim"]}}
      """
    Then the response status is 201
    Given the pack "edge-proj" with the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow on edge-base's lifecycle without the edge
      work_package_lifecycle:
        lifecycle: edge-base::lifecycle:short
      steps:
        - id: work
          title: Work
      """
    When I PUT "/activations/a-3" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "edge-base"}, {"packId": "edge-gate"}, {"packId": "edge-proj"}], "selected": {"mission_type": ["flow"], "step_enhancement": ["claim"]}}
      """
    Then the response status is 422
    And the problem code is "lifecycle_edge_missing"
    And the field at "/detail" contains "edge-base::lifecycle:short"
    And the field at "/detail" contains "planned -> doing"
    And the field at "/packs/0/packId" is "edge-gate"
    And the field at "/packs/1/packId" is "edge-proj"
    Given the pack "edge-proj" with the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow without a doing state
      work_package_lifecycle:
        lifecycle: direct
      steps:
        - id: work
          title: Work
      """
    When I PUT "/activations/a-2" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "edge-base"}, {"packId": "edge-gate"}, {"packId": "edge-proj"}], "selected": {"step_enhancement": ["claim"]}}
      """
    Then the response status is 201

  Scenario: The reads are unchanged: a stored activation in that state is read, and never answers lifecycle_edge_missing
    Given the stored file of the activation "a-1" holds:
      """
      {"packs":[{"packId":"edge-base"},{"packId":"edge-gate"},{"packId":"edge-proj"}],"schemaVersion":2,"selected":{"mission_type":["flow"],"step_enhancement":["claim"]}}
      """
    When I GET "/activations/a-1/artifacts"
    Then the response status is 200
    When I GET "/activations/a-1/artifacts/mission_type/flow"
    Then the response status is 500
    And the problem code is "pack_unreadable"

  Scenario: Guards added to a type whose version in force references no lifecycle are refused 422
    Given the pack "edge-proj" with the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow without a lifecycle
      steps:
        - id: work
          title: Work
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "edge-base"}, {"packId": "edge-gate"}, {"packId": "edge-proj"}], "selected": {"mission_type": ["flow"], "step_enhancement": ["finish"]}}
      """
    Then the response status is 422
    And the problem code is "lifecycle_edge_missing"
    And the field at "/detail" contains "step_enhancement:finish"
    And the field at "/detail" contains "no work_package_lifecycle"
    And the field at "/detail" contains "but the version of mission type flow"
    And the field at "/detail" contains "edge-proj 2.1.0"
    And the field at "/packs/0/packId" is "edge-gate"
    And the field at "/packs/1/packId" is "edge-proj"

  # At registration (the gate of C38, extended): edge-late is registered while the stored activation a-1, whose
  # closure it joins, puts claim in force. The version in force becomes edge-late's, whose lifecycle lacks the edge, so
  # the registration is refused and nothing is stored.
  Scenario: A registration that would leave a stored activation's enhancement guarding an edge the lifecycle lacks is refused 422
    Given registration is switched on
    And the stored file of the activation "a-1" holds:
      """
      {"packs":[{"packId":"edge-base"},{"packId":"edge-gate"},{"packId":"edge-late"}],"schemaVersion":2,"selected":{"mission_type":["flow"],"step_enhancement":["claim"]}}
      """
    And the archive "edge-late" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EB3A
      pack_version: 1.4.0
      parent_pack: null
      name: edge-late
      depends_on:
      - pack_id: 01M6ZRYK00000000000000EB0A
        range: '>=1.0'
      overrides:
      - artifact: mission_type:flow
        replaces: 01M6ZRYK00000000000000EB0A
        version: 1.0.0
      """
    And the archive "edge-late" holds the file "lifecycles/direct.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: direct
      title: Straight to done
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: done
      """
    And the archive "edge-late" holds the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow without a doing state
      work_package_lifecycle:
        lifecycle: direct
      steps:
        - id: work
          title: Work
      """
    And the archive "edge-late" holds the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:flow/work
        kind: action
        label: work
      edges:
      - source: mission_type:flow
        target: action:flow/work
        relation: requires
      """
    When I PUT "/packs/edge-late" with the archive "edge-late"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "lifecycle_edge_missing"
    And the field at "/problem/detail" contains "a-1"
    And the field at "/problem/detail" contains "step_enhancement:claim"
    And the field at "/problem/detail" contains "planned -> doing"
    And the field at "/problem/detail" contains "edge-late 1.4.0"
    And the field at "/problem/packs/0/packId" is "edge-gate"
    And the field at "/problem/packs/1/packId" is "edge-late"
    When I GET "/packs/edge-late"
    Then the response status is 404

  Scenario: The twin: the same registration, while the stored activation puts only finish in force, is accepted
    Given registration is switched on
    And the stored file of the activation "a-1" holds:
      """
      {"packs":[{"packId":"edge-base"},{"packId":"edge-gate"},{"packId":"edge-late"}],"schemaVersion":2,"selected":{"mission_type":["flow"],"step_enhancement":["finish"]}}
      """
    And the archive "edge-late" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EB3A
      pack_version: 1.4.0
      parent_pack: null
      name: edge-late
      depends_on:
      - pack_id: 01M6ZRYK00000000000000EB0A
        range: '>=1.0'
      overrides:
      - artifact: mission_type:flow
        replaces: 01M6ZRYK00000000000000EB0A
        version: 1.0.0
      """
    And the archive "edge-late" holds the file "lifecycles/direct.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: direct
      title: Straight to done
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: done
      """
    And the archive "edge-late" holds the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow without a doing state
      work_package_lifecycle:
        lifecycle: direct
      steps:
        - id: work
          title: Work
      """
    And the archive "edge-late" holds the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:flow/work
        kind: action
        label: work
      edges:
      - source: mission_type:flow
        target: action:flow/work
        relation: requires
      """
    When I PUT "/packs/edge-late" with the archive "edge-late"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
