# The granular writes answer the registration's notices (ADR-0093, FR-008 of Mission
# pack-modified-since-registered-01MABJMV; Wayfinder #120 gap 3, the Architect's R3). A per-artifact write, a relationship
# write and the two DELETEs answer what the write changed of the floor, the locks and the activations in force, judged by
# the rule a whole-pack registration's notices follow: a body-only change names no activation. The DELETEs answer 200
# with a PackContentRemoved body in place of 204 (Breaking; it reverses decision DM-01M6TQ62HXYF362GAFS2BZ3PGF).
#
# State: bound by WP03 of that Mission. Every step is the existing vocabulary.

@contract @registration
Feature: A granular write says what it changed in force
  One activation, a-1, is rooted at the org pack qa and selects D2 and D3. qa's governing preset team requires D1, so D1
  is on the floor and in force for a-1. Each write family answers its notices: the per-artifact write in
  Artifact.notices, the relationship write in RelationshipRegistered.notices, and the two DELETEs in
  PackContentRemoved.notices.

  Background:
    Given registration is switched on
    And the org pack "qa" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: qa
      pack_level: org
      """
    And the org pack "qa" with the file "directives/D1.directive.yaml":
      """
      schema_version: '1.0'
      id: D1
      title: D1
      intent: The directive the floor requires
      enforcement: required
      """
    And the org pack "qa" with the file "directives/D2.directive.yaml":
      """
      schema_version: '1.0'
      id: D2
      title: D2
      intent: A selected directive
      enforcement: required
      """
    And the org pack "qa" with the file "directives/D3.directive.yaml":
      """
      schema_version: '1.0'
      id: D3
      title: D3
      intent: Another selected directive
      enforcement: required
      """
    And the org pack "qa" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: A governing preset
      activated_directives:
        - id: D1
          must_have: true
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "qa"}], "selected": {"directive": ["D2", "D3"]}}
      """

  # bound by: WP03 (FR-008: an artifact DELETE names the activation whose in-force set it changes)
  Scenario: An artifact DELETE of a directive in force names the activation, and answers 200 with the pack's revision
    When I DELETE "/packs/qa/artifacts/directive/D3" with the header "If-Match": "*"
    Then the response status is 200
    And the response header "ETag" appears once
    And the field at "/notices/activationsAffected" holds exactly the ids:
      """
      a-1
      """
    And the field at "/notices/floorRemoved" holds exactly 0 item(s)
    And the field at "/notices/floorAdded" holds exactly 0 item(s)
    And the field at "/notices/locksAdded" holds exactly 0 item(s)
    And the field at "/notices/locksRemoved" holds exactly 0 item(s)
    And the field at "/_links/artifacts/href" is "/api/v1/packs/qa/artifacts"
    When I GET "/packs/qa"
    Then the response header "ETag" is the quoted field "/revision"

  # bound by: WP03 (FR-008, the Operator's D6: a body-only change names no activation, as for a registration)
  Scenario: A PUT that changes only a directive's body names no activation
    When I PUT "/packs/qa/artifacts/directive/D2" with If-Match "*" and the body:
      """
      {"schemaVersion": "1.0", "title": "D2", "intent": "A selected directive, reworded", "enforcement": "required"}
      """
    Then the response status is 200
    And the field at "/directive/intent" is "A selected directive, reworded"
    And the field at "/notices/activationsAffected" holds exactly 0 item(s)
    And the field at "/notices/floorAdded" holds exactly 0 item(s)
    And the field at "/notices/floorRemoved" holds exactly 0 item(s)
    And the field at "/notices/locksAdded" holds exactly 0 item(s)
    And the field at "/notices/locksRemoved" holds exactly 0 item(s)

  # bound by: WP03 (FR-008: the control of the body-only PUT; a write that puts a selected directive back in force names
  # a-1)
  Scenario: A POST of a directive the activation still selects puts it back in force and names the activation
    When I DELETE "/packs/qa/artifacts/directive/D3" with the header "If-Match": "*"
    Then the response status is 200
    When I POST "/packs/qa/artifacts/directive" as JSON with the body:
      """
      {"id": "D3", "schemaVersion": "1.0", "title": "D3", "intent": "Registered anew", "enforcement": "required"}
      """
    Then the response status is 201
    And the field at "/notices/activationsAffected" holds exactly the ids:
      """
      a-1
      """
    And the field at "/notices/floorAdded" holds exactly 0 item(s)
    And the field at "/notices/floorRemoved" holds exactly 0 item(s)

  # bound by: WP03 (FR-008: the relationship write and its DELETE answer their notices, empty when nothing in force changes)
  Scenario: A relationship PUT and its DELETE that change nothing in force answer empty lists
    When I PUT "/packs/qa/relationships" with If-Match "*" and the body:
      """
      {"from": "directive:D2", "to": "directive:D3", "type": "suggests"}
      """
    Then the response status is 201
    And the field at "/notices/activationsAffected" holds exactly 0 item(s)
    And the field at "/notices/floorAdded" holds exactly 0 item(s)
    And the field at "/notices/floorRemoved" holds exactly 0 item(s)
    And the field at "/notices/locksAdded" holds exactly 0 item(s)
    And the field at "/notices/locksRemoved" holds exactly 0 item(s)
    When I DELETE "/packs/qa/relationships?from=directive:D2&to=directive:D3" with the header "If-Match": "*"
    Then the response status is 200
    And the response header "ETag" appears once
    And the field at "/notices/activationsAffected" holds exactly 0 item(s)
    And the field at "/notices/floorAdded" holds exactly 0 item(s)
    And the field at "/notices/floorRemoved" holds exactly 0 item(s)
    And the field at "/notices/locksAdded" holds exactly 0 item(s)
    And the field at "/notices/locksRemoved" holds exactly 0 item(s)
    And the field at "/_links/artifacts/href" is "/api/v1/packs/qa/artifacts"

  # bound by: WP03 (FR-008: an artifact DELETE drops the preset items that name it, so a must-have item leaves the floor)
  Scenario: An artifact DELETE that removes a must-have preset item answers it in floorRemoved
    When I DELETE "/packs/qa/artifacts/directive/D1" with the header "If-Match": "*"
    Then the response status is 200
    And the field at "/notices/floorRemoved" holds exactly 1 item(s)
    And the field at "/notices/floorRemoved/0/kind" is "directive"
    And the field at "/notices/floorRemoved/0/artifactId" is "D1"
    And the field at "/notices/floorAdded" holds exactly 0 item(s)
    And the field at "/notices/activationsAffected" holds exactly the ids:
      """
      a-1
      """
