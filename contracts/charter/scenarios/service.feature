@contract
Feature: What the service says about itself
  A client checks that it talks to the right service (ADR-0011): the info operation names the contract
  version the service was built against and a fingerprint of the pack files it answers from. Every
  response of the charter's operations carries the contract version as a header, and the 200 of a
  verified read carries the fingerprint.

  Background:
    Given the pack "built-in" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: mission_type:software-dev
        kind: mission_type
        label: software-dev
      - urn: action:software-dev/plan
        kind: action
        label: plan
      edges: []
      """

  Scenario: The service names its build version and the versions of both contracts
    The service version is the build's own, a semantic version apart from the contract version, which
    names every operation the service serves, and from the packs contract version, which names the pack
    shapes the service reads.
    When I GET "/info"
    Then the response status is 200
    And the field "contractVersion" of the response body is the contract version
    And the field "packsContractVersion" of the response body is the packs contract version
    And the field "serviceVersion" of the response body is a semantic version
    And the field "sourceFingerprint" of the response body is a sha256 digest

  Scenario: The info answer carries the contract version and the source fingerprint it verified
    The fingerprint is set once, by the read, and equals the sourceFingerprint of the body it came with.
    When I GET "/info"
    And I remember the field "sourceFingerprint" of the response body
    Then the response status is 200
    And the response header "Charter-Contract-Version" is the contract version
    And the response header "Charter-Source-Fingerprint" appears once
    And the response header "Charter-Source-Fingerprint" is the remembered "sourceFingerprint"

  Scenario: The info answer links to itself and to the contract document, and says so in a Link header
    The service-desc link (RFC 8631) names the contract the service was built against, in the body
    and, on this answer only, in a Link header (#208).
    When I GET "/info"
    Then the response status is 200
    And the field at "/_links/self/href" is "/api/v1/info"
    And the field at "/_links/service-desc/href" is "/api/v1/openapi.yaml"
    And the response header "Link" appears once
    And the response header "Link" is '</api/v1/openapi.yaml>; rel="service-desc"'
    When I follow the link "service-desc"
    Then the response status is 200
    And the response has no "Link" header

  Scenario: A refusal carries the contract version, not the fingerprint
    The fingerprint is the digest a read verified and set on its 200 answer; no refusal carries one.
    When I GET "/packs/no-such-pack/artifacts"
    Then the response status is 404
    And the problem code is "pack_not_found"
    And the response header "Charter-Contract-Version" is the contract version
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: When the packs cannot be read the refusal carries no fingerprint but still carries the contract version
    No refusal carries the source fingerprint; this one still carries the contract version.
    Given the service fails unexpectedly while it reads the packs
    When I GET "/info"
    Then the response status is 500
    And the problem code is "internal_error"
    And the response header "Charter-Contract-Version" is the contract version
    And the response has no "Charter-Source-Fingerprint" header
    And the response has no "Link" header

  Scenario: The source fingerprint follows the pack files
    When I GET "/info"
    And I remember the field "sourceFingerprint" of the response body
    And I GET "/info"
    Then the field "sourceFingerprint" of the response body is the remembered one
    Given the pack "built-in" with the file "tactic.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges: []
      """
    When I GET "/info"
    Then the field "sourceFingerprint" of the response body differs from the remembered one

  Scenario: The source fingerprint follows a tactic file
    A tactic file is loaded by the tactic reads, so editing it changes the fingerprint; editing a
    file the service does not load does not.
    Given the pack "qa" with the file "rehearse.tactic.yaml":
      """
      id: rehearse
      schema_version: '1.0'
      name: Rehearse
      steps:
        - title: Only step
      """
    When I GET "/info"
    And I remember the field "sourceFingerprint" of the response body
    Given the pack "qa" with the file "notes.yaml":
      """
      a: 1
      """
    When I GET "/info"
    Then the field "sourceFingerprint" of the response body is the remembered one
    Given the pack "qa" with the file "rehearse.tactic.yaml":
      """
      id: rehearse
      schema_version: '1.0'
      name: Rehearse again
      steps:
        - title: Only step
      """
    When I GET "/info"
    Then the field "sourceFingerprint" of the response body differs from the remembered one
