# The event registry read of a pack (ADR-0051 decision 4; the Operator's ruling of 24 December 2026, "Read route only"):
# GET /packs/{packId}/artifacts/event_registry/{artifactId} reads one registry in the Artifact envelope. A registry is
# registered only within its whole pack. The 401, 403 and 500 answers are asserted in every-operation.feature and
# unexpected-failure.feature, and the 404 of a malformed pack or registry id also in read-refusals.feature.

@contract @artifacts
Feature: A pack's event registry is read as its file declares it, and no two registries of a compose overlap
  A client reads one event registry of a pack: its title, its description and its entries, each a namespace, a type and
  a name, in authored order. The read answers the pack revision as its ETag. The pack is judged first: an unknown pack
  is 404 pack_not_found, then a registry the pack does not hold is 404 artifact_not_found. A namespace is claimed by one
  registry in a compose: two registries that claim namespaces equal or nested on a dot boundary are refused, named in
  the violation event_namespace_overlap, at registration and when an activation composes them (ADR-0051 decisions 6
  and 7).

  Scenario: baseline's review registry is read whole, its entries in authored order
    Given the example pack "baseline" of the charter
    When I GET "/packs/baseline/artifacts/event_registry/review"
    Then the response status is 200
    And the response header "ETag" appears once
    And the response body is:
      """
      {
        "completeness": "complete",
        "kind": "event_registry",
        "id": "review",
        "packId": "baseline",
        "_links": {"self": {"href": "/api/v1/packs/baseline/artifacts/event_registry/review"}},
        "eventRegistry": {
          "title": "Review events",
          "description": "The events a review cluster subscribes to.",
          "entries": [
            {"namespace": "org.example.review", "type": "requested.v1", "name": "Review requested"},
            {"namespace": "org.example.review", "type": "landed.v1", "name": "Work landed"}
          ]
        }
      }
      """

  Scenario: getPackEventRegistry of a pack no configured pack answers to is 404 pack_not_found
    Given the example pack "baseline" of the charter
    When I GET "/packs/nope/artifacts/event_registry/review"
    Then the response status is 404
    And the problem code is "pack_not_found"

  Scenario: getPackEventRegistry of a registry the pack does not hold is 404 artifact_not_found
    Given the example pack "baseline" of the charter
    When I GET "/packs/baseline/artifacts/event_registry/billing"
    Then the response status is 404
    And the problem code is "artifact_not_found"

  Scenario Outline: getPackEventRegistry of an id off the kebab-case grammar is 400
    Given the example pack "baseline" of the charter
    When I GET "<path>"
    Then the response status is 400

    Examples:
      | path                                              |
      | /packs/baseline/artifacts/event_registry/Review   |
      | /packs/baseline/artifacts/event_registry/re--view |

  @registration
  Scenario Outline: A registration whose two registries claim <case> is refused with event_namespace_overlap, and stores nothing
    Given registration is switched on
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EV1B
      pack_version: 1.0.0
      parent_pack: null
      name: ev-bad
      """
    And the archive "bad" holds the file "event_registries/one.event-registry.yaml":
      """
      schema_version: '1.0'
      id: one
      title: One
      entries:
      - namespace: com.acme
        type: review.requested.v1
        name: Review requested
      """
    And the archive "bad" holds the file "event_registries/two.event-registry.yaml":
      """
      schema_version: '1.0'
      id: two
      title: Two
      entries:
      - namespace: <namespace>
        type: requested.v1
        name: Requested
      """
    When I PUT "/packs/ev-bad" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations/0/code" is "event_namespace_overlap"
    And the field at "/problem/violations/0/pointer" is "event_registries/two.event-registry.yaml"
    When I GET "/packs/ev-bad"
    Then the response status is 404

    Examples:
      | case                                 | namespace       |
      | a namespace nested on a dot boundary | com.acme.review |
      | the same namespace                   | com.acme        |

  @registration
  Scenario: A registration whose two registries claim namespaces that share only a prefix is accepted
    Given registration is switched on
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EV1B
      pack_version: 1.0.0
      parent_pack: null
      name: ev-bad
      """
    And the archive "bad" holds the file "event_registries/one.event-registry.yaml":
      """
      schema_version: '1.0'
      id: one
      title: One
      entries:
      - namespace: com.acme
        type: review.requested.v1
        name: Review requested
      """
    And the archive "bad" holds the file "event_registries/two.event-registry.yaml":
      """
      schema_version: '1.0'
      id: two
      title: Two
      entries:
      - namespace: com.acmecorp
        type: requested.v1
        name: Requested
      """
    When I PUT "/packs/ev-bad" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    And the field at "/result/outcome" is "created"

  @registration
  Scenario: A registration of a registry whose entries join to one identifier is refused, and stores nothing
    Given registration is switched on
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EV1B
      pack_version: 1.0.0
      parent_pack: null
      name: ev-bad
      """
    And the archive "bad" holds the file "event_registries/one.event-registry.yaml":
      """
      schema_version: '1.0'
      id: one
      title: One
      entries:
      - namespace: com.acme
        type: review.requested.v1
        name: Review requested
      - namespace: com.acme.review
        type: requested.v1
        name: Requested
      """
    When I PUT "/packs/ev-bad" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations/0/code" is "artifact_schema_error"
    And the field at "/problem/violations/0/pointer" is "event_registries/one.event-registry.yaml"
    When I GET "/packs/ev-bad"
    Then the response status is 404

  Scenario: An activation over two packs that do not depend on each other, whose registries overlap, is refused
    Neither pack's own registration sees the other, so the compose of the activation is where the claim is judged. The
    write proposed those packs (#722), so it answers 422 validation_failed, naming both registries, as a registration
    of one that claims the other's namespace would.
    Given the pack "ev-one" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EV10
      pack_version: 1.0.0
      parent_pack: null
      name: ev-one
      """
    And the pack "ev-one" with the file "event_registries/one.event-registry.yaml":
      """
      schema_version: '1.0'
      id: one
      title: One
      entries:
      - namespace: com.acme
        type: review.requested.v1
        name: Review requested
      """
    And the pack "ev-two" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000EV20
      pack_version: 1.0.0
      parent_pack: null
      name: ev-two
      """
    And the pack "ev-two" with the file "event_registries/two.event-registry.yaml":
      """
      schema_version: '1.0'
      id: two
      title: Two
      entries:
      - namespace: com.acme.review
        type: requested.v1
        name: Requested
      """
    When I PUT "/activations/a-ev" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "ev-one"}, {"packId": "ev-two"}], "selected": {}}
      """
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field at "/violations/0/code" is "event_namespace_overlap"
    And the field at "/detail" contains "com.acme.review"
    And the field at "/detail" contains "ev-one"
