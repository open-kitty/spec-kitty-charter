# The project-wide list of the activation document (ADR-0098, #783). consultation-context.feature holds the
# project-wide part itself and what the two context reads answer about an item.

@contract @activations
Feature: An activation names the adopted artifacts that hold for all its work
  projectWide names, per kind, artifacts the activation adopts that hold for all its work. It lists and does not adopt:
  a named artifact in force is a root of the project-wide part of both context reads, whatever its authored scope. An
  entry a write adds must be in force; one that leaves force later stays, has no effect and is reported.

  Background:
    Given registration is switched on
    And the pack "main" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3945B
      pack_version: 1.0.0
      parent_pack: null
      name: main-pack
      pack_level: org
      """
    And the pack "main" with the file "missions/software-dev/software-dev.mission-type.yaml":
      """
      schema_version: "1.0"
      id: software-dev
      title: software-dev
      description: software-dev
      steps:
        - id: implement
          title: implement
          role: implementer
        - id: review
          title: review
          role: reviewer
      """
    And the pack "main" with the file "directives/DECISIONS.directive.yaml":
      """
      schema_version: '1.0'
      id: DECISIONS
      title: Record decisions
      intent: Record consequential decisions.
      enforcement: required
      """
    And the pack "main" with the file "directives/GENERAL.directive.yaml":
      """
      schema_version: '1.0'
      id: GENERAL
      title: General
      intent: Holds for everything, unscoped.
      enforcement: advisory
      """
    And the pack "main" with the file "procedures/landing.procedure.yaml":
      """
      schema_version: '1.0'
      id: landing
      title: Landing a contribution
      description: The way this project lands a contribution.
      entry_condition: A contribution is ready.
      exit_condition: The contribution is merged.
      steps:
        - title: Land it
      """
    And the pack "main" with the file "procedures/landing-v2.procedure.yaml":
      """
      schema_version: '1.0'
      id: landing-v2
      title: Landing a contribution, second version
      description: The newer way this project lands a contribution.
      entry_condition: A contribution is ready.
      exit_condition: The contribution is merged.
      steps:
        - title: Land it
      """
    And the pack "main" with the file "tactics/check-ci.tactic.yaml":
      """
      schema_version: '1.0'
      id: check-ci
      name: Check the build
      steps:
        - title: Read the result
      """
    And the pack "main" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The directives of the team.
      activated_directives:
        - id: GENERAL
      """
    And the pack "main" with the file "edges.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      - urn: action:software-dev/review
        kind: action
        label: review
      edges:
      - source: mission_type:software-dev
        target: action:software-dev/implement
        relation: requires
      - source: mission_type:software-dev
        target: action:software-dev/review
        relation: requires
      - source: action:software-dev/implement
        target: directive:DECISIONS
        relation: scope
      - source: action:software-dev/implement
        target: tactic:check-ci
        relation: scope
      - source: procedure:landing
        target: tactic:check-ci
        relation: requires
        when: when the contribution has a build
      - source: procedure:landing-v2
        target: procedure:landing
        relation: overrides
      """
    And the activation "plain" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "main"}], "selected": {
        "mission_type": ["software-dev"], "directive": ["DECISIONS", "GENERAL"],
        "procedure": ["landing"], "tactic": ["check-ci"]}}
      """
    And the activation "named" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "main"}], "projectWide": {
        "directive": ["DECISIONS"], "procedure": ["landing"]}, "selected": {
        "mission_type": ["software-dev"], "directive": ["DECISIONS", "GENERAL"],
        "procedure": ["landing"], "tactic": ["check-ci"]}}
      """

  Scenario: A step-scoped directive and a procedure the activation names are listed to an actor who states nothing
    Both activations adopt the same artifacts. Without the list, the consultation names one of them. With it, the named
    two are listed project-wide in their own right, and the tactic the procedure requires comes with its condition.
    When I GET "/activations/plain/context"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 1 item
    And the context lists "directive:GENERAL" as "listed / project"
    And the field at "/notListed/inForceElsewhere" is 2
    And the response body has no field at "/skipped/projectWideNotInForce"
    When I GET "/activations/named/context?consult=directive:DECISIONS"
    Then the response status is 200
    And the field at "/artifacts" holds exactly 4 items
    And the field at "/artifacts/0/artifactId" is "DECISIONS"
    And the field at "/artifacts/0/appliesThrough" is "project"
    And the field at "/artifacts/0/listedInOwnRight" is true
    And the field at "/artifacts/0/enforcement" is "required"
    And the context lists "procedure:landing" as "listed / project"
    And the field at "/artifacts/3/artifactId" is "check-ci"
    And the field at "/artifacts/3/listedInOwnRight" is false
    And the field at "/artifacts/3/reachedBy/0/source" is "procedure:landing"
    And the field at "/artifacts/3/reachedBy/0/when" is "when the contribution has a build"
    And the field at "/consulted/0/standing" is "applicable"
    And the response body has no field at "/consulted/0/scopedBy"
    And the field at "/notListed/inForceElsewhere" is 0
    And the response body has no field at "/skipped/projectWideNotInForce"

  Scenario Outline: On the step <step>, the named directive is listed once: <expected>
    What holds for all the work holds for a step that does not scope it. The step that does lists it first.
    When I GET "/activations/named/mission-types/software-dev/actions/<step>/context"
    Then the response status is 200
    And the context lists "directive:DECISIONS" as "<expected>"
    And the context lists "procedure:landing" as "listed / project"
    Examples:
      | step      | expected         |
      | implement | listed / action  |
      | review    | listed / project |

  Scenario Outline: A write that adds an entry <case> is refused, and stores nothing
    When I PUT "/activations/new" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "main"}], "selected": {"directive": ["GENERAL"]},
       "projectWide": {"directive": ["GENERAL", "<id>"]}}
      """
    Then the response status is 422
    And the problem code is "activation_invalid"
    And the field at "/violations" holds exactly 1 item
    And the field at "/violations/0/pointer" is "/projectWide/directive/1"
    And the field at "/violations/0/code" is "<code>"
    When I GET "/activations/new"
    Then the response status is 404
    Examples:
      | case                            | id        | code             |
      | the activation does not adopt   | DECISIONS | not_in_force     |
      | its packs do not hold           | NOWHERE   | unknown_artifact |

  Scenario: An entry whose artifact leaves force stays, is reported, and lists again once it is back
    The unselect is accepted. The read does not fail: it answers as if the entry were absent, and says so. What the read
    served is written back without a refusal.
    When I DELETE "/activations/named/selections/directive/DECISIONS" with the stored ETag
    Then the response status is 200
    When I GET "/activations/named/context"
    Then the response status is 200
    And the context lists "directive:DECISIONS" as "absent"
    And the context lists "procedure:landing" as "listed / project"
    And the field at "/skipped/projectWideNotInForce" holds exactly 1 item
    And the field at "/skipped/projectWideNotInForce/0/kind" is "directive"
    And the field at "/skipped/projectWideNotInForce/0/artifactId" is "DECISIONS"
    When I GET "/activations/named"
    And I remember the ETag
    And I PUT "/activations/named" with the remembered ETag and the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "main"}], "projectWide": {
        "directive": ["DECISIONS"], "procedure": ["landing"]}, "selected": {
        "mission_type": ["software-dev"], "directive": ["GENERAL"],
        "procedure": ["landing"], "tactic": ["check-ci"]}}
      """
    Then the response status is 200
    When I GET "/activations/named"
    And I remember the ETag
    And I PUT "/activations/named/selections/directive/DECISIONS" with the remembered ETag and the body:
      """
      {}
      """
    Then the response status is 200
    When I GET "/activations/named/context"
    Then the context lists "directive:DECISIONS" as "listed / project"
    And the response body has no field at "/skipped/projectWideNotInForce"

  Scenario: An artifact that overrides a named one does not take over its entry: name it instead
    The select is accepted. The overridden procedure is out of force, so its entry has no effect and is reported, and the
    procedure that overrides it is in force and not listed. Naming that one lists it.
    When I PUT "/activations/named/selections/procedure/landing-v2" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 200
    When I GET "/activations/named/context"
    Then the context lists "procedure:landing" as "absent"
    And the context lists "procedure:landing-v2" as "absent"
    And the field at "/skipped/projectWideNotInForce" holds exactly 1 item
    And the field at "/skipped/projectWideNotInForce/0/artifactId" is "landing"
    And the field at "/skipped/overridden/0/artifactId" is "landing"
    And the field at "/skipped/overridden/0/overriddenBy/0/artifactId" is "landing-v2"
    When I PUT "/activations/new" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "main"}], "projectWide": {"procedure": ["landing"]},
       "selected": {"procedure": ["landing", "landing-v2"]}}
      """
    Then the response status is 422
    And the field at "/violations/0/code" is "not_in_force"
    And the field at "/violations/0/detail" contains "overridden by procedure:landing-v2"
    When I PUT "/activations/new" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "main"}], "projectWide": {"procedure": ["landing-v2"]},
       "selected": {"procedure": ["landing", "landing-v2"]}}
      """
    Then the response status is 201
    When I GET "/activations/new/context"
    Then the context lists "procedure:landing-v2" as "listed / project"

  Scenario: A preset that replaces the directives keeps the project-wide list
    When I PUT "/activations/named/presets/team" with the stored ETag and the body:
      """
      {"replace": true}
      """
    Then the response status is 200
    When I GET "/activations/named"
    Then the field at "/config/selected/directive" holds exactly the ids:
      """
      GENERAL
      """
    And the field at "/config/projectWide/directive/0" is "DECISIONS"
    And the field at "/config/projectWide/procedure/0" is "landing"

  Scenario: Absent and empty are one document
    When I GET "/activations/plain"
    Then the response status is 200
    And the response body has no field at "/config/projectWide"
    When I remember the field "revision" of the response body
    And I remember the ETag
    And I PUT "/activations/plain" with the remembered ETag and the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "main"}], "projectWide": {"directive": []}, "selected": {
        "mission_type": ["software-dev"], "directive": ["DECISIONS", "GENERAL"],
        "procedure": ["landing"], "tactic": ["check-ci"]}}
      """
    Then the response status is 200
    And the response body has no field at "/config/projectWide"
    And the field "revision" of the response body is the remembered one
