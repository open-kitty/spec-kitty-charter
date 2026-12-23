# A stored pack says whether it is the content the service recorded for its version (ADR-0093 decision 1, Wayfinder
# #120 gap 3): registrationState and registeredRevision, derived on read from the version history (IC-16) and the stored
# revision, on getPack, the registration result, the offering and the activation's packs. Nothing is stored for it.
# Mission pack-modified-since-registered-01MABJMV, FR-001 to FR-004, SC-001.

@contract @registration
Feature: A pack modified since it was registered says so
  A client reads, wherever packs are listed, whether a pack is the content registered for its version, was modified
  since, or is a version the service holds no record of. A modified pack never passes as its release, and a pack the
  service knows nothing about is never read as unmodified.

  Background:
    Given registration is switched on
    And the archive "v1" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.1.0
      parent_pack: null
      name: acme
      pack_level: org
      """
    And the archive "v1" holds the file "directives/A.directive.yaml":
      """
      schema_version: '1.0'
      id: A
      title: A as registered
      intent: The directive the release holds
      enforcement: required
      """

  Scenario: A registered pack reads registered, at the revision it was registered with
    When I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    And the field at "/result/outcome" is "created"
    And the field at "/result/registrationState" is "registered"
    When I GET "/packs/acme"
    Then the response status is 200
    And the field at "/registrationState" is "registered"
    When I remember the header "ETag"
    Then the field at "/registeredRevision" is the remembered header "ETag" without its quotes

  Scenario: Sending the stored content again is unchanged and still reads registered
    When I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    And I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    Then the field at "/result/outcome" is "unchanged"
    And the field at "/result/registrationState" is "registered"

  Scenario: A per-artifact write makes the pack read modified on getPack, the offering and the activation's packs
    The registered revision stays the one the release was registered with, and the activation's packs answer another
    entity tag.
    When I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    And I GET "/packs/acme"
    And I remember the field "registeredRevision" of the response body
    And I remember the field "revision" of the response body
    And I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "acme"}]}
      """
    Then the response status is 201
    When I GET "/activations/a-1/packs"
    Then the response status is 200
    And the field at "/packs/0/registrationState" is "registered"
    And the field at "/packs/0/registeredRevision" is the remembered one
    When I remember the header "ETag"
    And I PUT "/packs/acme/artifacts/directive/B" with the body:
      """
      {"schemaVersion": "1.0", "title": "B written after the registration", "intent": "An edit through the service", "enforcement": "required"}
      """
    Then the response status is 201
    When I GET "/packs/acme"
    Then the field at "/registrationState" is "modified"
    And the field at "/registeredRevision" is the remembered one
    And the field "revision" of the response body differs from the remembered one
    When I GET "/offering"
    Then the field at "/packs/0/packId" is "acme"
    And the field at "/packs/0/registrationState" is "modified"
    And the field at "/packs/0/registeredRevision" is the remembered one
    When I GET "/activations/a-1/packs" with If-None-Match the remembered header "ETag"
    Then the response status is 200
    And the response header "ETag" differs from the remembered header
    And the field at "/packs/0/registrationState" is "modified"
    And the field at "/packs/0/registeredRevision" is the remembered one

  Scenario: Packs placed as files read unrecorded, with no registered revision, whatever label they declare
    The offering lists the packs by configured id (ADR-0095, design section 14.8: no label has a position), so acme
    comes before core although core is labelled built-in.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943C
      pack_version: 4.0.0
      parent_pack: null
      name: core
      pack_level: built-in
      """
    And the pack "qa" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943Q
      pack_version: 1.0.0
      parent_pack: null
      name: qa
      pack_level: org
      """
    When I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    And I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "acme"
    And the field at "/packs/0/registrationState" is "registered"
    And the field at "/packs/1/packId" is "core"
    And the field at "/packs/1/registrationState" is "unrecorded"
    And the field at "/packs/1/registeredRevision" is absent
    And the field at "/packs/2/packId" is "qa"
    And the field at "/packs/2/registrationState" is "unrecorded"
    And the field at "/packs/2/registeredRevision" is absent
    When I GET "/packs/qa"
    Then the response status is 200
    And the field at "/registrationState" is "unrecorded"
    And the field at "/registeredRevision" is absent
    When I GET "/packs/core"
    Then the response status is 200
    And the field at "/packId" is "core"
    And the field at "/registrationState" is "unrecorded"
    And the field at "/registeredRevision" is absent
    And the field at "/level" is absent

  Scenario: A stored pack whose files were given a version the service never recorded reads unrecorded
    The files changed on disk, outside the service: the version they now declare has no record, so the service says it
    does not know, and never reads the pack as unmodified.
    When I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    And the stored pack "acme" has the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.5.0
      parent_pack: null
      name: acme
      pack_level: org
      """
    And I GET "/packs/acme"
    Then the response status is 200
    And the field at "/version" is "1.5.0"
    And the field at "/registrationState" is "unrecorded"
    And the field at "/registeredRevision" is absent
