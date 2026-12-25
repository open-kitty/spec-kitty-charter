@contract
Feature: A lifecycle edge declares the authority it requires, and an activation names where its holders are found
  ADR-0097 decisions 2 and 3. A lifecycle transition may declare authority, a role token naming the kind of authority
  taking it requires; the resolved mission-type read serves it on every edge the transition expands to, and its ETag
  covers it. An activation may name its authoritySource, an identifier of where the holders and their delegations are
  found; the activation reads serve it and its revision covers it. Charter holds no holder and never contacts the
  source: the executor resolves, verifies and records (ADR-0097 decision 5).

  Background:
    Given the pack "auth-base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AA10
      pack_version: 1.0.0
      parent_pack: null
      name: auth-base
      """
    And the pack "auth-base" with the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: approved
        title: Approved
      - id: done
        title: Done
        terminal: true
      - id: canceled
        title: Canceled
        terminal: true
      transitions:
      - from: planned
        to: approved
        event: approve
      - from: approved
        to: done
        event: land
        authority: release-manager
        on_transition:
        - executor_action: land
      - from: '*'
        to: canceled
        event: cancel
        authority: operator
      """
    And the pack "auth-base" with the file "missions/auth/auth.mission-type.yaml":
      """
      schema_version: "1.0"
      id: auth
      title: Auth
      description: A flow whose landing and cancellation need an authority
      work_package_lifecycle:
        lifecycle: wp
      steps:
        - id: work
          title: Work
          role: implementer
      """
    And the pack "auth-base" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:auth/work
        kind: action
        label: work
      edges:
      - source: mission_type:auth
        target: action:auth/work
        relation: requires
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "auth-base"}], "selected": {"mission_type": ["auth"]}}
      """

  Scenario: The pack read serves each edge's authority, and none on an edge that declares none
    When I GET "/packs/auth-base/artifacts/mission_type/auth"
    Then the response status is 200
    And the field at "/missionType/workPackageLifecycle/transitions/0/from" is "planned"
    And the field at "/missionType/workPackageLifecycle/transitions/0/to" is "approved"
    And the response body has no field at "/missionType/workPackageLifecycle/transitions/0/authority"
    And the field at "/missionType/workPackageLifecycle/transitions/1/to" is "done"
    And the field at "/missionType/workPackageLifecycle/transitions/1/authority" is "release-manager"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/0/executorAction" is "land"

  Scenario: A step's role, the authority kind its decisions require, is served by the step read
    ADR-0097 decision 1: the role keeps its shape and gains a meaning; nothing is added for steps.
    When I GET "/packs/auth-base/artifacts/mission_type/auth/steps/work"
    Then the response status is 200
    And the field at "/role" is "implementer"

  Scenario: A "*" transition carries its authority onto every edge it expands to
    When I GET "/activations/a-1/artifacts/mission_type/auth"
    Then the response status is 200
    And the field at "/missionType/workPackageLifecycle/transitions/2/from" is "planned"
    And the field at "/missionType/workPackageLifecycle/transitions/2/to" is "canceled"
    And the field at "/missionType/workPackageLifecycle/transitions/2/authority" is "operator"
    And the field at "/missionType/workPackageLifecycle/transitions/3/from" is "approved"
    And the field at "/missionType/workPackageLifecycle/transitions/3/to" is "canceled"
    And the field at "/missionType/workPackageLifecycle/transitions/3/authority" is "operator"

  Scenario: The read's ETag covers the authority: a changed authority answers a new tag
    When I GET "/activations/a-1/artifacts/mission_type/auth"
    Then the response status is 200
    And I remember the header "ETag"
    Given the pack "auth-base" with the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: approved
        title: Approved
      - id: done
        title: Done
        terminal: true
      - id: canceled
        title: Canceled
        terminal: true
      transitions:
      - from: planned
        to: approved
        event: approve
      - from: approved
        to: done
        event: land
        authority: maintainer
        on_transition:
        - executor_action: land
      - from: '*'
        to: canceled
        event: cancel
        authority: operator
      """
    When I GET "/activations/a-1/artifacts/mission_type/auth" with If-None-Match the remembered header "ETag"
    Then the response status is 200
    And the response header "ETag" differs from the remembered header
    And the field at "/missionType/workPackageLifecycle/transitions/1/authority" is "maintainer"

  @registration
  Scenario Outline: A registration refuses an authority that is not a role token, and stores nothing
    Given registration is switched on
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AA2B
      pack_version: 1.0.0
      parent_pack: null
      name: auth-bad
      """
    And the archive "bad" holds the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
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
        authority: <authority>
      """
    When I PUT "/packs/auth-bad" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/violations/0/code" is "artifact_schema_error"
    And the field at "/problem/violations/0/detail" contains "authority"
    When I GET "/packs/auth-bad"
    Then the response status is 404

    Examples:
      | authority |
      | generic   |
      | Operator  |

  Scenario: An activation names its authority source, and its reads serve it
    When I PUT "/activations/a-2" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "auth-base"}], "selected": {"mission_type": ["auth"]},
       "authoritySource": {"uri": "https://directory.example/governance"}}
      """
    Then the response status is 201
    And the field at "/config/authoritySource/uri" is "https://directory.example/governance"
    When I GET "/activations/a-2"
    Then the response status is 200
    And the field at "/config/authoritySource/uri" is "https://directory.example/governance"

  Scenario: The revision covers the authority source, and an activation that names none serves no member
    When I GET "/activations/a-1"
    Then the response status is 200
    And the response body has no field at "/config/authoritySource"
    When I remember the ETag
    And I remember the header "ETag"
    And I PUT "/activations/a-1" with the remembered ETag and the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "auth-base"}], "selected": {"mission_type": ["auth"]},
       "authoritySource": {"uri": "urn:example:governance-register"}}
      """
    Then the response status is 200
    And the field at "/config/authoritySource/uri" is "urn:example:governance-register"
    And the response header "ETag" differs from the remembered header

  Scenario Outline: A write whose authority source is malformed is refused, and stores nothing
    When I PUT "/activations/a-3" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "auth-base"}], "authoritySource": <source>}
      """
    Then the response status is 422
    And the problem code is "activation_invalid"
    And the field at "/violations/0/pointer" starts with "/authoritySource"
    When I GET "/activations/a-3"
    Then the response status is 404

    Examples:
      | source                                       |
      | {}                                           |
      | {"uri": ""}                                  |
      | {"uri": "not a uri"}                         |
      | {"uri": "https://x.example", "token": "abc"} |
