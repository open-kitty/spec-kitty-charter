# The restore of a pack's registered release (ADR-0093, amending ADR-0081 D2; Wayfinder #120 gap 3): a registration at
# the stored pack_version whose content is the revision the service recorded for that version is accepted as replaced,
# with previousVersion equal to version, and the pack reads registered again. The result reports what the restore
# replaced: previousRegistrationState modified and previousRevision, the revision whose granular changes it discarded
# (ruling (b), 2026-12-21). Every other registration at the same version is refused as before. A pack placed as files has its canonical revision recorded before the service's first
# write to it, so uploading its files restores it.
# Mission pack-modified-since-registered-01MABJMV, FR-005 to FR-007, SC-002.

@contract @registration
Feature: The registered release of a modified pack can be restored at its version
  A client whose pack was modified through the service, by a per-artifact or relationship write, sends the release it
  registered again and gets it back, at the same version. Any other content under that version is still refused, so a
  label never names two contents.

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

  Scenario: Sending the registered release again after a per-artifact write restores it at the same version
    When I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    And I GET "/packs/acme"
    And I remember the field "revision" of the response body
    And I PUT "/packs/acme/artifacts/directive/B" with the body:
      """
      {"schemaVersion": "1.0", "title": "B written after the registration", "intent": "An edit through the service", "enforcement": "required"}
      """
    Then the response status is 201
    When I GET "/packs/acme"
    Then the field at "/registrationState" is "modified"
    When I remember the field "/revision" of the response body
    And I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    And the field at "/result/outcome" is "replaced"
    And the field at "/result/version" is "1.1.0"
    And the field at "/result/previousVersion" is "1.1.0"
    And the field at "/result/registrationState" is "registered"
    And the field at "/result/previousRegistrationState" is "modified"
    And the field at "/result/previousRevision" is the remembered "/revision"
    When I GET "/packs/acme"
    Then the response status is 200
    And the field at "/registrationState" is "registered"
    And the field "revision" of the response body is the remembered one
    And the field at "/previousRegistrationState" is absent
    When I GET "/packs/acme/artifacts/directive/B"
    Then the response status is 404

  Scenario: Other content at the stored version is still refused after a per-artifact write
    Given the archive "other" is a copy of the archive "v1"
    And the archive "other" holds the file "directives/A.directive.yaml":
      """
      schema_version: '1.0'
      id: A
      title: A with other content
      intent: The directive the release holds
      enforcement: required
      """
    When I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    And I PUT "/packs/acme/artifacts/directive/B" with the body:
      """
      {"schemaVersion": "1.0", "title": "B written after the registration", "intent": "An edit through the service", "enforcement": "required"}
      """
    Then the response status is 201
    When I PUT "/packs/acme" with the archive "other"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 409
    And the field at "/problem/code" is "pack_version_conflict"
    When I GET "/packs/acme"
    Then the field at "/registrationState" is "modified"
    When I GET "/packs/acme/artifacts/directive/A"
    Then the field at "/directive/title" is "A as registered"

  Scenario: A pack placed as files reads modified after its first write, and uploading its files restores it
    The files of the stored pack are changed on disk to a version the service never recorded, as an operator places a
    pack. The first write through the service records the revision a registration of those files would have.
    Given the archive "placed" is a copy of the archive "v1"
    And the archive "placed" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.5.0
      parent_pack: null
      name: acme
      pack_level: org
      """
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
    Then the field at "/registrationState" is "unrecorded"
    When I PUT "/packs/acme/artifacts/directive/B" with the body:
      """
      {"schemaVersion": "1.0", "title": "B written after the files were placed", "intent": "An edit through the service", "enforcement": "required"}
      """
    Then the response status is 201
    When I GET "/packs/acme"
    Then the field at "/registrationState" is "modified"
    When I remember the field "registeredRevision" of the response body
    And I PUT "/packs/acme" with the archive "placed"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    And the field at "/result/outcome" is "replaced"
    And the field at "/result/version" is "1.5.0"
    And the field at "/result/previousVersion" is "1.5.0"
    And the field at "/result/registrationState" is "registered"
    And the field at "/result/previousRegistrationState" is "modified"
    When I GET "/packs/acme"
    Then the field at "/registrationState" is "registered"
    And the field at "/registeredRevision" is the remembered one
