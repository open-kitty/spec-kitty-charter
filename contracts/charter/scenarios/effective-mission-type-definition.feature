@contract
Feature: A mission type's read serves its resolved definition, with the lifecycle guards of the enhancements in force
  ADR-0089 decision 11. A mission type references its work-package lifecycle; the read answers the lifecycle resolved
  in the pack that holds it, every guard entry that applies to each edge with its source, the guards named and each
  step's effective transitions. Under an activation, a step enhancement in force adds its lifecycle guards to the edges
  it names; the pack read of the same type adds none. Charter evaluates nothing.

  Background:
    Given the pack "flow-base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000F10B
      pack_version: 1.0.0
      parent_pack: null
      name: flow-base
      """
    And the pack "flow-base" with the file "lifecycles/wp.lifecycle.yaml":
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
        outcome: complete
      - id: dropped
        title: Dropped
        terminal: true
        incorporation: excluded
      transitions:
      - from: planned
        to: doing
        event: claim
      - from: doing
        to: done
        guard:
        - ref: review-ready
      - from: planned
        to: dropped
        event: drop
      """
    And the pack "flow-base" with the file "guards/review-ready.guard.yaml":
      """
      schema_version: '1.0'
      id: review-ready
      title: The work is ready for review
      interface: guard/1
      implemented_by: builtin:implementation-ready
      config_schema:
        type: object
        properties:
          carrier:
            type: string
        additionalProperties: false
      """
    And the pack "flow-base" with the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow of work packages
      work_package_lifecycle:
        lifecycle: wp
        add_guards:
        - transition:
            from: doing
            to: done
          guard:
          - ref: review-ready
            config:
              carrier: notes.yaml
            blocking: false
      steps:
        - id: work
          title: Work
          work_package_moves:
          - transition:
              from: planned
              to: doing
          completes_when:
            work_packages_in: [done]
      """
    And the pack "flow-base" with the file "mission_type.graph.yaml":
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
    And the pack "flow-gate" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000F1GA
      pack_version: 1.0.0
      parent_pack: null
      name: flow-gate
      depends_on:
      - pack_id: 01M6ZRYK00000000000000F10B
        range: '>=1.0'
      """
    And the pack "flow-gate" with the file "missions/flow/enhancements/gate.step-enhancement.yaml":
      """
      schema_version: '1.0'
      id: gate
      add_lifecycle_guards:
      - transition:
          from: planned
          to: doing
        guard:
        - ref: flow-base::guard:review-ready
      """
    And the pack "flow-gate" with the file "step_enhancement.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: step_enhancement:gate
        target: flow-base::action:flow/work
        relation: enhances
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "flow-base"}, {"packId": "flow-gate"}], "selected": {"mission_type": ["flow"], "step_enhancement": ["gate"]}}
      """

  Scenario: The activation read serves the lifecycle with the guards of the type and of the enhancement in force
    When I GET "/activations/a-1/artifacts/mission_type/flow"
    Then the response status is 200
    And the response header "ETag" appears once
    And the field at "/missionType/workPackageLifecycle/ref" is "wp"
    And the field at "/missionType/workPackageLifecycle/pack" is "flow-base"
    And the field at "/missionType/workPackageLifecycle/initial" is "planned"
    And the field at "/missionType/workPackageLifecycle/states/2/outcome" is "complete"
    And the field at "/missionType/workPackageLifecycle/states/3/incorporation" is "excluded"
    And the field at "/missionType/workPackageLifecycle/transitions/0/from" is "planned"
    And the field at "/missionType/workPackageLifecycle/transitions/0/event" is "claim"
    And the field at "/missionType/workPackageLifecycle/transitions/0/guards/0/guard" is "review-ready"
    And the field at "/missionType/workPackageLifecycle/transitions/0/guards/0/pack" is "flow-base"
    And the field at "/missionType/workPackageLifecycle/transitions/0/guards/0/source/kind" is "step_enhancement"
    And the field at "/missionType/workPackageLifecycle/transitions/0/guards/0/source/pack" is "flow-gate"
    And the field at "/missionType/workPackageLifecycle/transitions/0/guards/0/source/id" is "gate"
    And the field at "/missionType/workPackageLifecycle/transitions/1/event" is "next"
    And the field at "/missionType/workPackageLifecycle/transitions/1/guards/0/source/kind" is "lifecycle"
    And the field at "/missionType/workPackageLifecycle/transitions/1/guards/1/source/kind" is "mission_type"
    And the field at "/missionType/workPackageLifecycle/transitions/1/guards/1/config" contains "notes.yaml"
    And the field at "/missionType/guards/0/id" is "review-ready"
    And the field at "/missionType/guards/0/implementedBy" is "builtin:implementation-ready"
    And the field at "/missionType/guards/0/interface" is "guard/1"
    And the field at "/missionType/steps/0/transitions/0/to" is "end"
    And the field at "/missionType/steps/0/workPackageMoves/0/to" is "doing"
    And the field at "/missionType/steps/0/completesWhen/workPackagesIn/0" is "done"

  Scenario: The read's ETag covers a state's incorporation (ADR-0099)
    When I GET "/activations/a-1/artifacts/mission_type/flow"
    Then the response status is 200
    And I remember the header "ETag"
    Given the pack "flow-base" with the file "lifecycles/wp.lifecycle.yaml":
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
        outcome: complete
      - id: dropped
        title: Dropped
        terminal: true
      transitions:
      - from: planned
        to: doing
        event: claim
      - from: doing
        to: done
        guard:
        - ref: review-ready
      - from: planned
        to: dropped
        event: drop
      """
    When I GET "/activations/a-1/artifacts/mission_type/flow" with If-None-Match the remembered header "ETag"
    Then the response status is 200
    And the response header "ETag" differs from the remembered header

  Scenario: The pack read of the same type adds no enhancement's guards
    When I GET "/packs/flow-base/artifacts/mission_type/flow"
    Then the response status is 200
    And the field at "/missionType/workPackageLifecycle/transitions/0/guards" holds exactly 0 items
    And the field at "/missionType/workPackageLifecycle/transitions/1/guards" holds exactly 2 items
    When I GET "/activations/a-1/artifacts/mission_type/flow/steps/work"
    Then the response status is 200
    And the field at "/transitions/0/to" is "end"
    And the field at "/workPackageMoves/0/from" is "planned"

  Scenario: A type that drops its lifecycle under an enhancement in force refuses its reads, never a 304
    The activation was stored while the packs composed; then the winning type stops referencing its lifecycle, so the
    enhancement in force adds lifecycle guards to a type that names none. The read refuses, serves no partial
    definition, and the refusal comes before the tag.
    When I GET "/activations/a-1/artifacts/mission_type/flow"
    Then the response status is 200
    Given the pack "flow-base" with the file "missions/flow/flow.mission-type.yaml":
      """
      schema_version: "1.0"
      id: flow
      title: Flow
      description: A flow that no longer references its lifecycle
      steps:
        - id: work
          title: Work
      """
    When I GET "/activations/a-1/artifacts/mission_type/flow"
    Then the response status is 500
    And the problem code is "pack_unreadable"
    When I GET "/activations/a-1/artifacts/mission_type/flow" with the header "If-None-Match": "*"
    Then the response status is 500
    And the problem code is "pack_unreadable"

  Scenario: A lifecycle guard whose pack falls outside the closure refuses the reads, never a 304
    flow-gate's enhancement names flow-base's guard. Once flow-gate stops depending on flow-base, that pack is outside
    the enhancement's closure: the read refuses with the compose's code, and never answers 304.
    When I GET "/activations/a-1/artifacts/mission_type/flow"
    Then the response status is 200
    Given the pack "flow-gate" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000F1GA
      pack_version: 1.0.0
      parent_pack: null
      name: flow-gate
      """
    When I GET "/activations/a-1/artifacts/mission_type/flow"
    Then the response status is 500
    And the problem code is "pack_reference_pack_missing"
    When I GET "/activations/a-1/artifacts/mission_type/flow" with the header "If-None-Match": "*"
    Then the response status is 500
    And the problem code is "pack_reference_pack_missing"
