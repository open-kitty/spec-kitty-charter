@contract @offering
Feature: The offering lists the configured packs in force
  A client reads which Charter Packs the service answers from (ADR-0020 D1, FR-002): GET /offering
  judges each configured pack over its own depends_on and parent_pack closure (ruling B3-3, #704). It
  answers in packs each pack whose closure composes, with its id, the pack_level label, the name and
  the version its pack.yaml gives, and the link to its artifacts, and in refusedClosures each pack whose
  closure does not, or holds a pack whose content cannot be read, with that closure's refusal; the answer is then
  partial (ADR-0101). The order is the merge order, as the contract states it:
  dependencies and parent_pack parents before the packs that need them, and the packs no dependency relates by
  configured id in code-point order, so a-zeta comes before alpha. The label is a free display label, answered as
  the pack.yaml authors it and absent when it declares none; it orders nothing (ADR-0095, design sections 14.3
  and 14.8, DC-20, DC-23).
  Merging is not applied yet (#10, #11): the offering lists the packs, not a merged result. The
  answer is one read verified against the source fingerprint, and carries it; a configured pack
  whose pack.yaml cannot be read refuses the whole answer with pack_unreadable, and inputs that change while
  it is read refuse it with stale_input.

  Scenario: The packs are ordered by configured id in code-point order, whatever their labels
    Design section 14.8 (the built-in-first order is retired): the packs are configured out of order, and their
    labels run against the id order, so charlie, the last by id, is labelled built-in and a-zeta, the first, project.
    Neither the configured order, an order by label, nor an order that ignores the hyphen is the answer. Each label is
    answered as authored.
    Given the pack "charlie" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000CHAR11E
      pack_version: 1.0.0
      parent_pack: null
      name: charlie-pack
      pack_level: built-in
      """
    And the pack "c-kilo" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000K110
      pack_version: 1.0.0
      parent_pack: null
      name: kilo-pack
      pack_level: built-in
      """
    And the pack "bravo" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C000000000000BRAV0
      pack_version: 1.0.0
      parent_pack: null
      name: bravo-pack
      pack_level: org
      """
    And the pack "b-zulu" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000MEGA
      pack_version: 1.0.0
      parent_pack: null
      name: zulu-pack
      pack_level: org
      """
    And the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C000000000000A1PHA
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: project
      """
    And the pack "a-zeta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000ZETA
      pack_version: 1.0.0
      parent_pack: null
      name: zeta-pack
      pack_level: project
      """
    When I GET "/offering"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response has no "Link" header
    And the response body is:
      """
      {
        "completeness": "complete",
        "packs": [
          {"packId": "a-zeta", "descriptorPackId": "01ARWG13C0000000000000ZETA", "level": "project", "name": "zeta-pack", "version": "1.0.0", "dependsOn": [], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/a-zeta/artifacts"}}},
          {"packId": "alpha", "descriptorPackId": "01ARWG13C000000000000A1PHA", "level": "project", "name": "alpha-pack", "version": "1.0.0", "dependsOn": [], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/alpha/artifacts"}}},
          {"packId": "b-zulu", "descriptorPackId": "01ARWG13C0000000000000MEGA", "level": "org", "name": "zulu-pack", "version": "1.0.0", "dependsOn": [], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/b-zulu/artifacts"}}},
          {"packId": "bravo", "descriptorPackId": "01ARWG13C000000000000BRAV0", "level": "org", "name": "bravo-pack", "version": "1.0.0", "dependsOn": [], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/bravo/artifacts"}}},
          {"packId": "c-kilo", "descriptorPackId": "01ARWG13C0000000000000K110", "level": "built-in", "name": "kilo-pack", "version": "1.0.0", "dependsOn": [], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/c-kilo/artifacts"}}},
          {"packId": "charlie", "descriptorPackId": "01ARWG13C0000000000CHAR11E", "level": "built-in", "name": "charlie-pack", "version": "1.0.0", "dependsOn": [], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/charlie/artifacts"}}}
        ],
        "refusedClosures": [],
        "_links": {"self": {"href": "/api/v1/offering"}, "kinds": {"href": "/api/v1/offering/kinds"}}
      }
      """

  Scenario: The pack_level label is answered as authored, free text included
    DC-3 and DC-23: the label is optional free text of at most 64 characters, passed through as the pack.yaml writes
    it; no configured level replaces it.
    Given the pack "local" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C00000000000010CA1
      pack_version: 1.0.0
      parent_pack: null
      name: local-pack
      pack_level: Team handbook
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "local"
    And the field at "/packs/0/level" is "Team handbook"

  Scenario: A pack whose pack.yaml declares no label is listed with no level
    DC-23: OfferingPack.level is optional; a pack without a pack_level label answers none, and is listed all the
    same.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000C0RE
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "core"
    And the field at "/packs/0/level" is absent
    And the field at "/packs/0/name" is "core-pack"
    And the field at "/packs/0/version" is "1.0.0"

  Scenario: Without configured packs the offering is empty
    When I GET "/offering"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {"completeness": "complete", "packs": [], "refusedClosures": [], "_links": {"self": {"href": "/api/v1/offering"}, "kinds": {"href": "/api/v1/offering/kinds"}}}
      """

  Scenario: The artifacts link of every pack answers its artifacts
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000C0RE
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      """
    And the pack "qa" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa-pack
      pack_level: org
      """
    And the pack "qa" with the file "tactics/rehearse.tactic.yaml":
      """
      schema_version: '1.0'
      id: rehearse
      name: Rehearse
      steps:
        - title: Only step
      """
    When I GET "/offering"
    Then the response status is 200
    And following the link "artifacts" of every element of "packs" answers 200

  Scenario: A pack whose pack.yaml is invalid refuses the offering with pack_unreadable
    The file is there but is not a pack descriptor: the offering cannot name the pack, so it
    answers nothing rather than a partial list.
    Given the pack "qa" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa-pack
      pack_level: org
      """
    And the pack "broken" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C00000000000BR0KEN
      pack_version: [unclosed
      """
    When I GET "/offering"
    Then the response status is 500
    And the problem code is "pack_unreadable"
    And the response has no "Charter-Source-Fingerprint" header
    And the response has no "Link" header

  Scenario: A configured pack without pack.yaml refuses the offering with pack_unreadable
    Operator ruling of 2026-10-31: a configured pack without a readable pack.yaml is not a readable
    canonical pack, so the offering cannot name it and answers nothing rather than a partial list.
    Given the pack "qa" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa-pack
      pack_level: org
      """
    And the pack "bare" with the file "tactics/rehearse.tactic.yaml":
      """
      schema_version: '1.0'
      id: rehearse
      name: Rehearse
      steps:
        - title: Only step
      """
    When I GET "/offering"
    Then the response status is 500
    And the problem code is "pack_unreadable"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: A configured pack whose directory is missing refuses the offering with pack_unreadable
    Given the pack "qa" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa-pack
      pack_level: org
      """
    And the pack "gone" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000G0NE
      pack_version: 1.0.0
      parent_pack: null
      name: gone-pack
      pack_level: org
      """
    And the directory of the pack "gone" is missing
    When I GET "/offering"
    Then the response status is 500
    And the problem code is "pack_unreadable"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: One unreadable file refuses its pack and the pack that builds on it, and the offering serves the others
    ADR-0101 (#841): the offering answers with the packs it can read and says that it is partial. An asset sidecar whose
    payload is missing makes docs unreadable. handbook depends on docs, so what handbook offers cannot be known either;
    its refusal names docs as the pack to fix. qa builds on neither and is served. A read scoped to docs judges only the
    artifact it names.
    Given the pack "qa" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa-pack
      pack_level: org
      """
    And the pack "handbook" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000HAND
      pack_version: 1.0.0
      parent_pack: null
      name: handbook-pack
      pack_level: org
      depends_on:
      - pack_id: 01ARWG13C0000000000000D0C5
        range: '>=1.0.0'
      """
    And the pack "docs" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000D0C5
      pack_version: 1.0.0
      parent_pack: null
      name: docs-pack
      pack_level: org
      """
    And the pack "docs" with the file "tactics/rehearse.tactic.yaml":
      """
      schema_version: '1.0'
      id: rehearse
      name: Rehearse
      steps:
        - title: Only step
      """
    And the pack "docs" with the file "assets/notes.md.asset.yaml":
      """
      id: notes
      mime: text/markdown
      path: notes.md
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/completeness" is "partial"
    And the field at "/refusedClosures/0/code" is "pack_unreadable"
    And the field at "/refusedClosures/0/detail" is "the file assets/notes.md.asset.yaml of docs cannot be read: payload assets/notes.md does not exist"
    And the field at "/refusedClosures/0/packs/0/packId" is "docs"
    And the field "packId" of the elements of "packs" is, in order:
      """
      qa
      """
    And the field "root" of the elements of "refusedClosures" is, in order:
      """
      docs
      handbook
      """
    And the field at "/refusedClosures/1/code" is "pack_unreadable"
    And the field at "/refusedClosures/1/packs/0/packId" is "docs"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest
    When I GET "/packs/docs/artifacts/tactic/rehearse"
    Then the response status is 200

  Scenario: A configured pack holding an agent profile that fails its schema is refused in the offering
    PR-CHARTER-SHARING-001 (#374): a team pack carrying an unsound profile is not reported healthy. The
    profile's role is not a lowercase role name, so the file fails the agent-profile schema, and the
    offering names the pack and the file instead of answering the pack as sound.
    Given the pack "team" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C00000000000000TEM
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: org
      """
    And the pack "team" with the file "agent_profiles/reviewer.agent.yaml":
      """
      profile-id: reviewer
      name: Reviewer
      role: Reviewer
      purpose: Review the work
      specialization:
        primary-focus: review
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/completeness" is "partial"
    And the field at "/refusedClosures/0/code" is "pack_unreadable"
    And the field at "/refusedClosures/0/detail" is "the file agent_profiles/reviewer.agent.yaml of team cannot be read: 'role' does not match its pattern"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A configured pack holding an asset whose path leaves assets/ is refused in the offering
    PR-CHARTER-SHARING-004 (#374): a shared asset that reaches outside its pack is not accepted as sound.
    The sidecar's path climbs out of assets/ and out of the pack to a file that does
    exist, so a check that only looks on disk would accept it. The load path names the escape, whether or not a
    file is at the target (#382, ADR-0040 decision 6 as amended), and the offering refuses the pack.
    Given the file "outside.yaml" outside every pack:
      """
      charter: outside the pack
      """
    And the pack "docs" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000D0C5
      pack_version: 1.0.0
      parent_pack: null
      name: docs-pack
      pack_level: org
      """
    And the pack "docs" with the file "assets/notes.md.asset.yaml":
      """
      id: notes
      mime: text/markdown
      path: ../../../outside.yaml
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/completeness" is "partial"
    And the field at "/refusedClosures/0/code" is "pack_unreadable"
    And the field at "/refusedClosures/0/detail" is "the file assets/notes.md.asset.yaml of docs cannot be read: asset path '../../../outside.yaml' escapes the pack's assets/ root"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A configured pack whose fragment names a body_path outside the pack is refused in the offering
    #254: a fragment node's body_path is relative to the pack root. One that leaves it is a fault of the fragment, so
    the graph document cannot be read and the offering refuses the pack, as for any graph document it cannot read.
    Given the pack "docs" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000D0C5
      pack_version: 1.0.0
      parent_pack: null
      name: docs-pack
      pack_level: org
      pack_drg: drg/fragment.yaml
      """
    And the pack "docs" with the file "drg/fragment.yaml":
      """
      nodes:
      - id: D1
        kind: directives
        title: D1
        body_path: /etc/passwd
      edges: []
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/completeness" is "partial"
    And the field at "/refusedClosures/0/code" is "pack_unreadable"
    # A composing read names the graph document and the reason, and lists registration's violations (#617, #628).
    And the field at "/refusedClosures/0/detail" is "a graph document of docs cannot be read: docs/drg/fragment.yaml: node D1 body_path '/etc/passwd' escapes the pack root"
    And the field at "/refusedClosures/0/violations" holds exactly 1 item
    And the field at "/refusedClosures/0/violations/0/pointer" is "drg/fragment.yaml#/nodes/0"
    And the field at "/refusedClosures/0/violations/0/code" is "drg_schema_error"
    And the field at "/refusedClosures/0/violations/0/detail" is "drg/fragment.yaml: node D1 body_path '/etc/passwd' escapes the pack root"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A composing read over a pack with an unknown relation names the graph document, the reason and its violation
    #617: spec-kitty-open-packs' foundation pack carried in_tension_with edges, a relation charter does not know since
    #602. The offering lists the pack in refusedClosures as pack_unreadable, which names the graph document and the
    reason, and lists the violation a registration of the same pack lists (the pack-relative file as the pointer, the
    code and the reason), so the author can see what to fix. The example pack baseline composes beside it (ADR-0070).
    Given the example pack "baseline" of the charter
    And the pack "foundation" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000F0ND
      pack_version: 1.0.0
      parent_pack: null
      name: foundation-pack
      pack_level: org
      """
    And the pack "foundation" with the file "directives/A.directive.yaml":
      """
      schema_version: '1.0'
      id: A
      title: A
      intent: A
      enforcement: required
      """
    And the pack "foundation" with the file "directive.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: directive:A
        target: directive:A
        relation: in_tension_with
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/completeness" is "partial"
    And the field at "/refusedClosures/0/code" is "pack_unreadable"
    And the field at "/refusedClosures/0/detail" is "a graph document of foundation cannot be read: foundation/directive.graph.yaml: unknown relation 'in_tension_with'"
    And the field at "/refusedClosures/0/violations" holds exactly 1 item
    And the field at "/refusedClosures/0/violations/0/pointer" is "directive.graph.yaml#/edges/0/relation"
    And the field at "/refusedClosures/0/violations/0/code" is "drg_schema_error"
    And the field at "/refusedClosures/0/violations/0/detail" is "directive.graph.yaml: unknown relation 'in_tension_with'"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: An offering whose inputs change while it is answered is refused with stale_input
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C0000000000000C0RE
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      """
    And the pack "core" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges: []
      """
    And a pack file changes while the next read is answered
    When I GET "/offering"
    Then the response status is 500
    And the response body is:
      """
      {"title": "Stale input", "status": 500, "code": "stale_input", "detail": "The inputs changed while the offering was read; read it again."}
      """
    And the response has no "Charter-Source-Fingerprint" header
    When I GET "/offering"
    Then the response status is 200

  Scenario: The offering needs a token
    When I GET "/offering" without a token
    Then the response status is 401
    And the response has no "Charter-Source-Fingerprint" header

  # R18 (#112): the kind taxonomy is the model's, so it is the same whatever packs are configured.
  Scenario: The kind taxonomy lists every kind and every relation, each relation with the kinds it may connect
    The kinds are the model's node kinds in their order, guard, lifecycle and event_registry among them and no retired kind, with
    glossary_context, whose artifact kind is glossary, and term, only ever the target of a vocabulary edge, which has
    no plural and stands for no artifact kind (#106); the
    relations are the relation types in their order, tension among them, and none of the retired impacts, replaces
    or delegates_to. Every relation names at least one pair of kinds it may connect. The
    answer reads no pack file, so it carries no fingerprint, and its ETag is the digest of the body it serves.
    When I GET "/offering/kinds"
    Then the response status is 200
    And the response has no "Charter-Source-Fingerprint" header
    And the response header "Charter-Contract-Version" is the contract version
    And the response header "ETag" is the quoted sha256 digest of the response body
    And the field "kind" of the elements of "kinds" is, in order:
      """
      directive
      tactic
      styleguide
      toolguide
      paradigm
      procedure
      agent_profile
      glossary_context
      term
      skill
      anti_pattern
      asset
      template
      action
      mission_type
      guard
      lifecycle
      step_enhancement
      routing_catalog
      event_registry
      """
    And the field "relation" of the elements of "relations" is, in order:
      """
      requires
      suggests
      applies
      scope
      vocabulary
      instantiates
      refines
      specializes_from
      enhances
      overrides
      reconciles_tension
      rejects
      tension
      implemented_by
      """
    And every element of "relations" has a non-empty "endpoints"
    And the field at "/relations/12/heldAs" is "tension"
    And the field at "/relations/12/directed" is false
    And the field at "/relations/0/heldAs" is "relationship"
    And the field at "/relations/13/derived" is true
    And the field at "/relations/13/endpoints/0/source" is "guard"
    And the field at "/kinds/13/artifact" is false
    And the field at "/kinds/15/declarableInGraphs" is false
    And the field at "/kinds/15/edgeTarget" is false
    And the field at "/kinds/13/declarableInGraphs" is true
    And the field at "/kinds/13/edgeTarget" is true
    And the field at "/kinds/13/artifactKind" is absent
    And the field at "/kinds/13/plural" is "actions"
    And the field at "/kinds/14/artifactKind" is "mission_type"
    And the field at "/kinds/7/artifactKind" is "glossary"
    And the field at "/kinds/7/plural" is "glossaries"
    And the field at "/kinds/8/artifact" is false
    And the field at "/kinds/8/declarableInGraphs" is false
    And the field at "/kinds/8/edgeTarget" is true
    And the field at "/kinds/8/plural" is absent
    And the field at "/kinds/8/artifactKind" is absent
    And the field at "/kinds/0/_links/artifacts/href" is "/api/v1/packs/{packId}/artifacts?kind=directive"
    And the field at "/kinds/0/_links/artifacts/templated" is true
    And the field at "/kinds/13/_links/artifacts" is absent
    And the field at "/kinds/8/_links/artifacts" is absent
    And the field at "/kinds/18/artifactKind" is "routing_catalog"
    And the field at "/kinds/18/activatable" is true
    And the field at "/kinds/18/declarableInGraphs" is false
    And the field at "/kinds/18/edgeTarget" is false
    And the field at "/kinds/18/_links/artifacts/href" is "/api/v1/packs/{packId}/artifacts?kind=routing_catalog"
    And the field at "/_links/self/href" is "/api/v1/offering/kinds"

  Scenario: A kind's artifacts template, expanded with a configured pack, answers that pack's artifacts of the kind
    Given the pack "qa" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01ARWG13C000000000000000QA
      pack_version: 1.0.0
      parent_pack: null
      name: qa
      pack_level: org
      """
    And the pack "qa" with the file "tactics/rehearse.tactic.yaml":
      """
      schema_version: '1.0'
      id: rehearse
      name: Rehearse
      steps:
        - title: Only step
      """
    When I GET "/offering"
    And I follow the link "kinds"
    Then the response status is 200
    When I follow the templated link "artifacts" of the element 1 of "kinds" with:
      | packId | qa |
    Then the response status is 200
    And the field at "/items/0/id" is "rehearse"
    And the field at "/_links/self/href" is "/api/v1/packs/qa/artifacts?kind=tactic"

  Scenario: The kind taxonomy answers 304 to an If-None-Match that matches its ETag, and sends the ETag again
    When I GET "/offering/kinds"
    Then the response status is 200
    When I remember the header "ETag"
    And I GET "/offering/kinds" with If-None-Match the remembered header "ETag"
    Then the response status is 304
    And the response header "ETag" is the remembered header
    And the response body is empty
    And the response has no "Charter-Source-Fingerprint" header
    And the response header "Charter-Contract-Version" is the contract version
