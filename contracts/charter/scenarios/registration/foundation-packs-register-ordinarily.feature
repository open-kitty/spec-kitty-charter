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
  it. Its own locks do not bind it, while a pack built on it still cannot override what it locks, and a lock an org pack
  declares over one of its directives does not stop a write into it. It is removed once no pack depends on it. A
  foundation pack placed as files reads unrecorded until the service first writes into it or registers its files.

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

  # The downstream lock (ADR-0094, DC12, accepted by the Architect): a lock an org pack declares over an artifact of the
  # foundation pack judges the packs built on the org pack, never the foundation pack: a pack built on the org pack
  # cannot override the directive, while a write into the foundation pack is done under the lock, the foundation pack
  # reads modified, and the notices name the activation whose in-force set the write changes. The locked directive is
  # one the foundation pack gains first, so that no reference refuses its removal.
  Scenario: An org pack's lock over a foundation directive does not stop a write into the foundation pack, whose notices name the activation
    Given the example pack "built-in" is registered from the filesystem source
    When I POST "/packs/built-in/artifacts/directive" as JSON with the body:
      """
      {"id": "PRACTICE", "schemaVersion": "1.0", "title": "The practice", "intent": "A foundation practice", "enforcement": "required"}
      """
    Then the response status is 201
    Given the archive "enterprise" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943E
      pack_version: 1.0.0
      parent_pack: null
      name: enterprise
      pack_level: org
      mutability_policy: policy.yaml
      depends_on:
        - pack_id: 01ARWG13C000000000000000FG
          range: '>=1.0,<2'
      """
    And the archive "enterprise" holds the file "policy.yaml":
      """
      schema_version: 1
      artifacts:
        directive:PRACTICE: locked
      """
    When I PUT "/packs/enterprise" with the archive "enterprise"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    Given the archive "team" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: team
      pack_level: project
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943E
          range: '>=1.0,<2'
      """
    And the archive "team" holds the file "directives/PRACTICE.directive.yaml":
      """
      schema_version: '1.0'
      id: PRACTICE
      title: The practice
      intent: The team's override
      enforcement: required
      """
    When I PUT "/packs/team" with the archive "team"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/code" is "governance_policy_violation"
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "enterprise"}], "selected": {"directive": ["PRACTICE"]}}
      """
    Then the response status is 201
    When I PUT "/packs/built-in/artifacts/directive/PRACTICE" with If-Match "*" and the body:
      """
      {"schemaVersion": "1.0", "title": "The practice", "intent": "Reworded under the lock", "enforcement": "required"}
      """
    Then the response status is 200
    And the field at "/directive/intent" is "Reworded under the lock"
    When I GET "/packs/built-in"
    Then the response status is 200
    And the field at "/registrationState" is "modified"
    When I DELETE "/packs/built-in/artifacts/directive/PRACTICE" with the header "If-Match": "*"
    Then the response status is 200
    And the field at "/notices/activationsAffected" holds exactly the ids:
      """
      a-1
      """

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
