# The foundation packs register as ordinary packs (Mission built-in-pack-registers-ordinarily-01MACS5A, ADR-0094; #773).
# A pack is a pack: the level a pack declares decides no registration, write, removal or read. The foundation packs are
# ordinary packs that are published and recommended for initial provisioning; Charter's example pack `built-in` (it
# declares pack_level built-in) stands in for Open Packs' `foundation` pack here, and `org-base`, which depends on it,
# for a pack built on it (ADR-0070). Both are registered through the filesystem source, the same whole-pack registration
# an archive upload runs.
#
# Steps this file adds to the vocabulary (listed in scenarios/README.md): Given the example pack "<name>" of the charter
# is placed in the pack domain. Everything else is the existing vocabulary.

@contract @registration
Feature: The foundation packs are registered, written, restored, read and removed as any pack
  An operator registers the foundation pack set into an empty service, then a pack built on it. A granular write into
  the foundation pack is done and the pack reads modified wherever packs are listed; sending its release again restores
  it. Its own locks do not bind it, while a pack built on it still cannot override what it locks. It is removed once no
  pack depends on it. A foundation pack placed as files reads unrecorded until the service first writes into it or
  registers its files.

  Background:
    Given registration is switched on

  Scenario: The foundation pack set is registered into an empty root, read, written, and restored by its release
    Given the example pack "built-in" is registered from the filesystem source
    Then the field at "/result/outcome" is "created"
    And the field at "/result/registrationState" is "registered"
    And the field at "/result/level" is absent
    Given the example pack "org-base" is registered from the filesystem source
    Then the field at "/result/outcome" is "created"
    When I GET "/packs/built-in"
    Then the response status is 200
    And the field at "/registrationState" is "registered"
    And the field at "/level" is absent
    When I remember the field "registeredRevision" of the response body
    And I GET "/packs/built-in/doc" accepting "application/json"
    Then the response status is 200
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "org-base"}]}
      """
    Then the response status is 201
    When I PUT "/packs/built-in/artifacts/directive/DIRECTIVE_001" with If-Match "*" and the body:
      """
      {"schemaVersion": "1.0", "title": "Architectural Integrity Standard", "intent": "Reworded by a local hotfix", "enforcement": "required"}
      """
    Then the response status is 200
    And the field at "/directive/intent" is "Reworded by a local hotfix"
    When I GET "/packs/built-in"
    Then the field at "/registrationState" is "modified"
    And the field at "/registeredRevision" is the remembered one
    When I remember the field "/revision" of the response body
    And I GET "/offering"
    Then the field at "/packs/0/packId" is "built-in"
    And the field at "/packs/0/registrationState" is "modified"
    When I GET "/activations/a-1/packs"
    Then the response status is 200
    And the field at "/packs/0/packId" is "built-in"
    And the field at "/packs/0/registrationState" is "modified"
    And the field at "/packs/1/packId" is "org-base"
    And the field at "/packs/1/registrationState" is "registered"
    Given the example pack "built-in" is registered from the filesystem source
    Then the field at "/result/outcome" is "replaced"
    And the field at "/result/version" is "1.0.0"
    And the field at "/result/previousVersion" is "1.0.0"
    And the field at "/result/registrationState" is "registered"
    And the field at "/result/previousRegistrationState" is "modified"
    And the field at "/result/previousRevision" is the remembered "/revision"
    When I GET "/packs/built-in"
    Then the field at "/registrationState" is "registered"
    And the field at "/registeredRevision" is the remembered one
    When I GET "/packs/built-in/artifacts/directive/DIRECTIVE_001"
    Then the field at "/directive/intent" contains "separation of concerns"

  # The integrity pair (ADR-0012, ADR-0063; B8): a pack's own policy does not bind the pack itself, it protects its
  # artifacts from the packs built on it.
  Scenario: The foundation pack's own lock does not bind it, while a pack built on it still cannot override the locked directive
    Given the example pack "built-in" is registered from the filesystem source
    And the example pack "org-base" is registered from the filesystem source
    When I PUT "/packs/org-base/artifacts/directive/DIRECTIVE_001" with the body:
      """
      {"schemaVersion": "1.0", "title": "Architectural Integrity Standard", "intent": "An override", "enforcement": "required"}
      """
    Then the response status is 409
    And the problem code is "governance_policy_violation"
    When I PUT "/packs/built-in/artifacts/directive/DIRECTIVE_001" with If-Match "*" and the body:
      """
      {"schemaVersion": "1.0", "title": "Architectural Integrity Standard", "intent": "Reworded by its own pack", "enforcement": "required"}
      """
    Then the response status is 200
    When I PUT "/packs/org-base/artifacts/directive/DIRECTIVE_001" with the body:
      """
      {"schemaVersion": "1.0", "title": "Architectural Integrity Standard", "intent": "An override", "enforcement": "required"}
      """
    Then the response status is 409
    And the problem code is "governance_policy_violation"

  Scenario: The foundation pack is not removed while a pack depends on it, and is removed once none does
    Given the example pack "built-in" is registered from the filesystem source
    And the example pack "org-base" is registered from the filesystem source
    When I DELETE "/packs/built-in" with the header "If-Match": "*"
    Then the response status is 409
    And the problem code is "pack_has_dependents"
    When I GET "/packs/built-in"
    Then the response status is 200
    When I DELETE "/packs/org-base" with the header "If-Match": "*"
    Then the response status is 204
    When I DELETE "/packs/built-in" with the header "If-Match": "*"
    Then the response status is 204
    When I GET "/packs/built-in"
    Then the response status is 404
    And the problem code is "pack_not_found"

  # The placed pack (ADR-0093): the service records the baseline a registration of the pack's files would have before
  # its first write, so the write reads modified and uploading the same files restores the pack.
  Scenario: A foundation pack placed as files reads unrecorded, a first write makes it modified, and its files restore it
    Given the example pack "built-in" of the charter is placed in the pack domain
    When I GET "/packs/built-in"
    Then the response status is 200
    And the field at "/registrationState" is "unrecorded"
    And the field at "/registeredRevision" is absent
    When I GET "/packs/built-in/doc" accepting "text/markdown"
    Then the response status is 200
    When I PUT "/packs/built-in/artifacts/directive/DIRECTIVE_001" with If-Match "*" and the body:
      """
      {"schemaVersion": "1.0", "title": "Architectural Integrity Standard", "intent": "Reworded on a placed pack", "enforcement": "required"}
      """
    Then the response status is 200
    When I GET "/packs/built-in"
    Then the field at "/registrationState" is "modified"
    When I remember the field "/revision" of the response body
    Given the example pack "built-in" is registered from the filesystem source
    Then the field at "/result/outcome" is "replaced"
    And the field at "/result/previousVersion" is "1.0.0"
    And the field at "/result/previousRegistrationState" is "modified"
    And the field at "/result/previousRevision" is the remembered "/revision"
    When I GET "/packs/built-in"
    Then the field at "/registrationState" is "registered"
