@contract @composition
Feature: The compose resolves the configured packs' dependency graph
  One compose is one depends_on closure (ADR-0053 decision 6, as amended; ADR-0095: a pack_level label orders and
  refuses nothing). GET /offering judges
  each configured pack over its own closure (ruling B3-3, #704): it answers the packs whose closure composes in the
  resolver's order, dependencies before the packs that need them, each pack once (FR-019), and every entry carries
  the dependencies its pack.yaml declared, each with the range it declared and the version of the depended-on pack
  the compose resolved for it (FR-020, NFR-002). A closure the resolver cannot serve is never served partially: the
  offering lists it in refusedClosures, naming the pack that broke the graph and why (ADR-0048 decisions 1 and 10,
  ADR-0053 decisions 4, 7, 8 and 9), and serves the other packs. Two packs that cannot compose together but share no
  closure are both served; a closure that holds both, such as an activation naming both, is refused (rulings B3-1
  and B3-5). Every refusal code here has a negative control on the same fixture shape — the happy path that would
  break if the refusal fired wrongly (NFR-005) — so a no-op resolver cannot pass this file.

  Scenario: A shared dependency appears once, before the packs that need it
    The diamond of User Story 1: top depends on left and right, and both depend on apex. Apex is
    answered once, before left and right; the two ranges on apex overlap; every entry carries the
    resolved edges, in the descriptor's declared order.
    Given the pack "apex" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: apex-pack
      pack_level: org
      """
    And the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 2.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0,<2'
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 3.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      """
    And the pack "top" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 4.0.0
      parent_pack: null
      name: top-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=2.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943T
        range: '<4.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {
        "completeness": "complete",
        "packs": [
          {"packId": "apex", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943R", "level": "org", "name": "apex-pack", "version": "1.0.0", "dependsOn": [], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/apex/artifacts"}}},
          {"packId": "left", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943S", "level": "org", "name": "left-pack", "version": "2.0.0", "dependsOn": [{"descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943R", "range": ">=1.0,<2", "version": "1.0.0"}], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/left/artifacts"}}},
          {"packId": "right", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943T", "level": "org", "name": "right-pack", "version": "3.0.0", "dependsOn": [{"descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943R", "range": ">=1.0", "version": "1.0.0"}], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/right/artifacts"}}},
          {"packId": "top", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943V", "level": "org", "name": "top-pack", "version": "4.0.0", "dependsOn": [{"descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943S", "range": ">=2.0", "version": "2.0.0"}, {"descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943T", "range": "<4.0", "version": "3.0.0"}], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/top/artifacts"}}}
        ],
        "refusedClosures": [],
        "_links": {"self": {"href": "/api/v1/offering"}, "kinds": {"href": "/api/v1/offering/kinds"}}
      }
      """

  Scenario: A single pack with one graph shard still loads
    A pack that depends on nothing and holds one graph shard resolves as before (FR-018's
    scenario level; the byte-level ratchet is WP04's). Its pack_level label is answered as written.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      """
    And the pack "core" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: mission_type:software-dev
        kind: mission_type
        label: software-dev
      edges: []
      """
    When I GET "/offering"
    Then the response status is 200
    And the response header "Charter-Source-Fingerprint" appears once
    And the response body is:
      """
      {"completeness": "complete", "packs": [{"packId": "core", "descriptorPackId": "01M4P01D5TWB5FKZGNNQG3943R", "level": "built-in", "name": "core-pack", "version": "1.0.0", "dependsOn": [], "registrationState": "unrecorded", "_links": {"artifacts": {"href": "/api/v1/packs/core/artifacts"}}}], "refusedClosures": [], "_links": {"self": {"href": "/api/v1/offering"}, "kinds": {"href": "/api/v1/offering/kinds"}}}
      """

  Scenario: A dependency cycle refuses the compose naming a pack on it
    Alpha depends on beta and beta depends on alpha. A dependency cycle is refused before any
    contest is judged, since no pack can build on the other; the pack named is the first in the
    stable order that still has outstanding dependencies.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_cycle"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) is on a dependency cycle: `alpha-pack` -> `beta-pack` -> `alpha-pack`"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the field at "/refusedClosures/0/packs/0/name" is "alpha-pack"
    And the field at "/completeness" is "partial"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A dependency no configured pack declares refuses the compose
    Alpha depends on an id no configured pack declares; the refusal names alpha and the missing id.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943X
        range: '>=1.0.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_unknown"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) depends on pack `01M4P01D5TWB5FKZGNNQG3943X`, which no configured pack declares"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the field at "/refusedClosures/0/packs/0/name" is "alpha-pack"
    And the field at "/refusedClosures/0/missingPacks/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943X"
    And the field at "/completeness" is "partial"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A broken compose refuses the composed read, while a pack-scoped read of one artifact still answers
    A broken compose never reaches a composed read (operator ruling of 2026-11-03): the offering and the
    references of an artifact are both refused with the composition code. The pack-scoped read of one artifact by
    id resolves no compose, so an author can inspect a broken pack. The control of the refusal is
    the scenario below: the same descriptor with its dependency configured is served.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943X
        range: '>=1.0.0'
      """
    And the pack "alpha" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_unknown"
    When I GET "/packs/alpha/artifacts/directive/SHARE/references"
    Then the response status is 500
    And the problem code is "pack_dependency_unknown"
    And the field at "/packs/0/name" is "alpha-pack"
    And the field at "/missingPacks/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943X"
    When I GET "/packs/alpha/artifacts/directive/SHARE"
    Then the response status is 200
    And the field "id" of the response body is "SHARE"
    And the field at "/directive/title" is "Share the load"

  Scenario: A declared dependency a configured pack declares resolves
    The negative control of the unknown-dependency and the cycle refusals: the same descriptor with
    the target configured, in range, and one edge instead of two. The dependency comes before the
    pack that needs it even though its pack_id sorts after the dependent's, so the order is the
    resolution's, not the directory listing's. The entry carries the resolved edge: the target's pack_id, the declared
    range and the version that satisfied it.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "beta"
    And the field at "/packs/1/packId" is "alpha"
    And the field at "/packs/1/dependsOn/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/dependsOn/0/range" is ">=1.0.0"
    And the field at "/packs/1/dependsOn/0/version" is "1.0.0"

  Scenario: Two ranges on one pack that share no version refuse the compose
    Left asks apex for <2 and right asks apex for >=2: the compose holds one copy of apex, so no
    version can satisfy both, and that fault comes first: it names both declaring packs and both ranges.
    The held version 1.0.0 is then outside right's range too, and since #556 (FR-006) the one refusal
    names every fault of the phase: the first's code and detail, and a header violation per fault. The
    control is the diamond above, whose two ranges on apex overlap.
    Given the pack "apex" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: apex-pack
      pack_level: org
      """
    And the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '<2'
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=2'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 1 item
    And the field at "/refusedClosures/0/root" is "right"
    And the field at "/refusedClosures/0/code" is "pack_dependency_out_of_range"
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_dependency_out_of_range"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943S) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943T) require pack `apex-pack` (01M4P01D5TWB5FKZGNNQG3943R) in ranges `<2` and `>=2`, which no version satisfies together (2 fault(s); every one is in violations)"
    And the field at "/violations" holds exactly 2 items
    And the field at "/violations/0/code" is "pack_dependency_out_of_range"
    And the field at "/violations/1/code" is "pack_dependency_out_of_range"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943T"
    And the field at "/packs/0/packId" is "right"
    And the field at "/packs/0/name" is "right-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/packId" is "left"
    And the field at "/packs/1/name" is "left-pack"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: A depends_on range that is no PEP 440 specifier refuses the offering as unreadable
    A malformed range answers the same code whichever path reads the pack: the descriptor rules of
    validate mode run on the offering too, so the answer is pack_unreadable (500), never a
    composition code. The control is the scenario above that resolves a declared dependency in range.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: banana
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 500
    And the problem code is "pack_unreadable"
    And the field "detail" of the response body is "pack.yaml of alpha: depends_on[0] range 'banana' is not a PEP 440 version specifier"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: An exact range the held version misses refuses as out-of-range, not unknown
    The target is configured and holds 1.9.0; alpha declares ==2.0.0. The refusal is the range,
    naming alpha, the target and the held version — an unheld version of a configured pack is
    out-of-range, never an unknown dependency.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '==2.0.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.9.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_out_of_range"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) requires pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S) in range `==2.0.0`, but `beta-pack` is at version 1.9.0"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the field at "/refusedClosures/0/packs/0/name" is "alpha-pack"
    And the field at "/refusedClosures/0/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/refusedClosures/0/packs/1/packId" is "beta"
    And the field at "/refusedClosures/0/packs/1/name" is "beta-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A range the held version satisfies resolves
    The negative control of the out-of-range refusal: the same fixture with a range 1.9.0 satisfies,
    and the resolved edge reports the satisfying version.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.9.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.9.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/1/dependsOn/0/range" is ">=1.9.0"
    And the field at "/packs/1/dependsOn/0/version" is "1.9.0"

  Scenario: A parent_pack no configured pack declares refuses the compose
    The parent is refused rather than degraded to a root pack; the refusal names the pack and the
    parent id it declared.
    Given the pack "orphan" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943X
      name: orphan-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "orphan"
    And the field at "/refusedClosures/0/code" is "pack_parent_unresolved"
    And the field at "/refusedClosures/0/detail" is "pack `orphan-pack` (01M4P01D5TWB5FKZGNNQG3943R) names parent_pack `01M4P01D5TWB5FKZGNNQG3943X`, which no configured pack declares"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "orphan"
    And the field at "/refusedClosures/0/packs/0/name" is "orphan-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A parent_pack a configured pack declares resolves, the parent first
    The negative control of the unresolved-parent refusal: the same child with its parent
    configured. The parent is an ordering edge, as a dependency is (the operator ruling of
    2026-11-06): the pack it extends merges before it, whatever the configured order, so child is
    served after root although it is configured before it.
    Given the pack "root" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: root-pack
      pack_level: org
      """
    And the pack "child" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943R
      name: child-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "root"
    And the field at "/packs/1/packId" is "child"

  Scenario: Two packs naming each other as parent_pack refuse the compose as a cycle
    The parent_pack is a cycle edge as a dependency is (the operator ruling of 2026-11-06).
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943S
      name: alpha-pack
      pack_level: org
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943R
      name: beta-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_cycle"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) is on a dependency cycle: `alpha-pack` -> `beta-pack` -> `alpha-pack`"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: A pack naming itself as its parent_pack refuses the compose as a cycle
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943R
      name: alpha-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_dependency_cycle"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) names itself as its parent_pack"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"

  Scenario: A pack labelled org depending on a pack labelled project resolves, for the label orders nothing
    Design section 8 ("a pack depends on a pack configured farther from built-in": accepted) and section 14: the level
    rule of ADR-0048 decision 7 and its pack_level_violation are retired with the level (ADR-0095). house, labelled
    org, depends on team, labelled project: the closure composes, the dependency first, and nothing is refused.
    Given the pack "house" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943W
        range: '>=1.0.0'
      """
    And the pack "team" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943W
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    And the field at "/packs/0/packId" is "team"
    And the field at "/packs/1/packId" is "house"
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "house"}]}
      """
    Then the response status is 201

  Scenario: A pack labelled project depending on a pack labelled org resolves
    The twin of the scenario above, the dependency the other way: the dependency is answered first, whatever the
    labels say.
    Given the pack "house" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      """
    And the pack "team" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943W
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "house"
    And the field at "/packs/1/packId" is "team"

  Scenario: A pack labelled org naming a pack labelled project as its parent_pack resolves
    Design section 8 and section 14: the parent edge is a builds-on edge like depends_on, and no label constrains it
    (ADR-0095). child, labelled org, names team, labelled project, as its parent_pack: the closure composes, the
    parent first.
    Given the pack "child" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943W
      name: child-pack
      pack_level: org
      """
    And the pack "team" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943W
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    And the field at "/packs/0/packId" is "team"
    And the field at "/packs/1/packId" is "child"

  Scenario: Two packs declaring one name refuse the compose
    A name is unique inside a compose (data-model invariant 2), so a pack-qualified reference is
    never ambiguous. The refusal names the second pack in the stable order and both pack ids.
    Given the pack "one" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: shared-house-rules
      pack_level: org
      """
    And the pack "two" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: shared-house-rules
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "one"}, {"packId": "two"}]}
      """
    Then the response status is 422
    And the problem code is "pack_name_conflict"
    And the field "detail" of the response body is "packs `shared-house-rules` (01M4P01D5TWB5FKZGNNQG3943R) and `shared-house-rules` (01M4P01D5TWB5FKZGNNQG3943S) both declare the name `shared-house-rules`"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/0/packId" is "two"
    And the field at "/packs/0/name" is "shared-house-rules"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/1/packId" is "one"
    And the field at "/packs/1/name" is "shared-house-rules"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: Two configured packs declaring one pack_id refuse the compose
    A pack_id appears once in a compose (data-model invariant 2); two configured directories
    declaring the same id is a misconfiguration, and the refusal names the id.
    Given the pack "one" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: one-pack
      pack_level: org
      """
    And the pack "two" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: two-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "one"
    And the field at "/refusedClosures/0/code" is "pack_duplicate_id"
    And the field at "/refusedClosures/0/detail" is "packs `one-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `two-pack` (01M4P01D5TWB5FKZGNNQG3943R) both declare the pack_id 01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "two"
    And the field at "/refusedClosures/0/packs/0/name" is "two-pack"
    And the field at "/refusedClosures/0/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/1/packId" is "one"
    And the field at "/refusedClosures/0/packs/1/name" is "one-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario: Two configured packs with distinct pack_ids resolve
    The negative control of the duplicate-id and the name-conflict refusals: the same two configured
    packs, each declaring its own id and its own name, served in the stable order. A descriptor that
    declares no depends_on is served with dependsOn [] (offering.feature's ordering scenario).
    Given the pack "one" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: one-pack
      pack_level: org
      """
    And the pack "two" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: two-pack
      pack_level: org
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "one"
    And the field at "/packs/1/packId" is "two"

  Scenario: Two siblings changing one artifact, unsettled, refuse the compose
    WP01's contest (FR-012); design section 3 step 6 (DC-15): left and right, neither of which builds on the other,
    each declare an overrides edge on the same
    directive in their graphs (an enhances edge is additive and contests nothing, A14), and no pack of the compose declares an overrides edge settling it. A
    conflict must be a decision, not load order, so the compose is refused (500, like every composition refusal) naming both packs
    and the artifact.
    Given the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the pack "left" with the file "directives/LEFT-FIRST.directive.yaml":
      """
      schema_version: '1.0'
      id: LEFT-FIRST
      title: LEFT-FIRST
      intent: LEFT-FIRST
      enforcement: advisory
      """
    And the pack "left" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:LEFT-FIRST
        kind: directive
        label: LEFT-FIRST
      - urn: directive:software-dev/test-first
        kind: directive
        label: test-first
      edges:
      - source: directive:LEFT-FIRST
        target: directive:software-dev/test-first
        relation: overrides
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the pack "right" with the file "directives/RIGHT-FIRST.directive.yaml":
      """
      schema_version: '1.0'
      id: RIGHT-FIRST
      title: RIGHT-FIRST
      intent: RIGHT-FIRST
      enforcement: advisory
      """
    And the pack "right" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:RIGHT-FIRST
        kind: directive
        label: RIGHT-FIRST
      - urn: directive:software-dev/test-first
        kind: directive
        label: test-first
      edges:
      - source: directive:RIGHT-FIRST
        target: directive:software-dev/test-first
        relation: overrides
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) both change the artifact `directive:software-dev/test-first`, and none builds on the others; no settlement counts for it; declare depends_on between them, or settle the contest from a pack that builds on all of them and holds no copy"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/0/packId" is "right"
    And the field at "/packs/0/name" is "right-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/1/packId" is "left"
    And the field at "/packs/1/name" is "left-pack"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: An overrides edge settling the contest serves the compose
    The negative control of the sibling refusal (User Story 2, scenario 7; design section 3 steps 5 and 6): the same
    two siblings and the same two graphs, with settler, which depends on both and holds no copy, declaring the
    settlement that names the winning member. The compose is served, the members before the settler.
    Given the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the pack "left" with the file "directives/LEFT-FIRST.directive.yaml":
      """
      schema_version: '1.0'
      id: LEFT-FIRST
      title: LEFT-FIRST
      intent: LEFT-FIRST
      enforcement: advisory
      """
    And the pack "left" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:LEFT-FIRST
        kind: directive
        label: LEFT-FIRST
      - urn: directive:software-dev/test-first
        kind: directive
        label: test-first
      edges:
      - source: directive:LEFT-FIRST
        target: directive:software-dev/test-first
        relation: overrides
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the pack "right" with the file "directives/RIGHT-FIRST.directive.yaml":
      """
      schema_version: '1.0'
      id: RIGHT-FIRST
      title: RIGHT-FIRST
      intent: RIGHT-FIRST
      enforcement: advisory
      """
    And the pack "right" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: directive:RIGHT-FIRST
        kind: directive
        label: RIGHT-FIRST
      - urn: directive:software-dev/test-first
        kind: directive
        label: test-first
      edges:
      - source: directive:RIGHT-FIRST
        target: directive:software-dev/test-first
        relation: overrides
      """
    And the pack "settler" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: settler-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:software-dev/test-first
        member: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "left"
    And the field at "/packs/1/packId" is "right"
    And the field at "/packs/2/packId" is "settler"

  Scenario: Two siblings defining one artifact, unsettled, refuse the compose
    Design section 3 steps 3 and 5 and the refusal table's first contest row: left and right, neither of which builds
    on the other, both hold the directive SHARE and contest it (ruling 13); no pack settles it, so the compose is
    refused, naming both packs and the artifact, and the detail says how to resolve it.
    Given the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) both hold the artifact `directive:SHARE`, and none builds on the others; no settlement counts for it; declare depends_on between them, or settle the contest from a pack that builds on all of them and holds no copy"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/0/packId" is "right"
    And the field at "/packs/0/name" is "right-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/1/packId" is "left"
    And the field at "/packs/1/name" is "left-pack"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: A settlement from a pack that does not build on every contestant does not count, and the unsettled refusal names it
    Design section 3 step 5 (DC-13): a settlement counts only when its declarer builds on every contestant. member
    declares a settlement naming left but builds on neither left nor right, and dist, which builds on left, right and
    member, declares none: the contest stays unsettled. member's entry is ignored, never refused on its own, and the
    refusal, which names the contestants, says why it did not count. The counting control is the scenario above that
    settles the contest.
    Given the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "member" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 1.0.0
      parent_pack: null
      name: member-pack
      pack_level: org
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "dist" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: dist-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943V
        range: '>=1.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "dist"
    And the field at "/refusedClosures/0/code" is "pack_sibling_conflict"
    And the field at "/refusedClosures/0/detail" is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) both hold the artifact `directive:SHARE`, and none builds on the others; no settlement counts for it; declare depends_on between them, or settle the contest from a pack that builds on all of them and holds no copy; the settlement naming `01M4P01D5TWB5FKZGNNQG3943R` by pack `member-pack` (01M4P01D5TWB5FKZGNNQG3943V) does not count, because it does not build on every contestant"
    And the field at "/refusedClosures/0/packs" holds exactly 2 items
    And the field at "/refusedClosures/0/packs/0/packId" is "right"
    And the field at "/refusedClosures/0/packs/1/packId" is "left"

  Scenario: A settlement declared by a holder of the artifact is refused, naming the declarer first
    Design section 3 step 2 and the refusal table (DC-16): a holder replaces, it does not settle. left holds SHARE and
    declares a settlement naming itself, so the closure is refused pack_sibling_conflict, naming left, the declarer,
    then the other contestant. The entry is refused whatever another pack does.
    Given the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "pack `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) settles the artifact `directive:SHARE` for pack `01M4P01D5TWB5FKZGNNQG3943R`, but it holds a copy of it: a holder replaces a copy it builds on with a replacement entry, and does not settle (2 fault(s); every one is in violations)"
    And the field at "/packs/0/packId" is "left"
    And the field at "/packs/1/packId" is "right"

  Scenario: Two unordered settlers that name the same member agree, and the closure is served
    Design section 3 step 5 (a5 as refined by DC-6) and section 8: dist and other both build on left and right, hold
    no copy and settle directive:SHARE, and neither builds on the other. They name the same member, left, so they agree
    and left's copy is in force. The disagreeing twin follows.
    Given the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "dist" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: dist-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "other" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943W
      pack_version: 1.0.0
      parent_pack: null
      name: other-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "dist"}, {"packId": "other"}], "selected": {"directive": ["SHARE"]}}
      """
    Then the response status is 201
    When I GET "/activations/both/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:SHARE
      """
    And the field at "/items/0/packId" is "left"

  Scenario: Two unordered settlers that name different members disagree, and the closure is refused naming them first
    Design section 3 step 5 (a5 as refined by DC-6) and the refusal table's disagreeing-settlers row: the same packs,
    but other settles directive:SHARE for right. Neither settler builds on the other, so the contest stays unsettled
    until a pack that builds on both settles it; the refusal names dist and other, then the contestants. The agreeing
    twin is the scenario above.
    Given the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "dist" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: dist-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "other" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943W
      pack_version: 1.0.0
      parent_pack: null
      name: other-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943S
        version: 1.0.0
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "dist"}, {"packId": "other"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) both hold the artifact `directive:SHARE`, and none builds on the others; the settlements of packs `dist-pack` (01M4P01D5TWB5FKZGNNQG3943T) and `other-pack` (01M4P01D5TWB5FKZGNNQG3943W), none of which builds on the others, name different contestants, so the contest stays unsettled until a pack that builds on all of them settles it"
    And the field at "/packs/0/packId" is "dist"
    And the field at "/packs/1/packId" is "other"
    And the field at "/packs/2/packId" is "right"
    And the field at "/packs/3/packId" is "left"

  Scenario: One settler whose two settlements name different members disagrees with itself, and the closure is refused naming it first (ADR-0095 decision 3, DC-27)
    Design section 3 step 5 (a5 as refined by DC-6): dist builds on left and right and declares two settlements of
    directive:SHARE, one naming left and one naming right. One maximal settler naming two members does not agree with
    itself, and no order of its entries picks one: the contest stays unsettled, and the refusal names dist, then the
    contestants. The twin with one settlement is "An overrides edge settling the contest serves the compose".
    Given the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      """
    And the pack "left" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      """
    And the pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "dist" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: dist-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943S
        version: 1.0.0
      """
    When I PUT "/activations/self" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "dist"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) both hold the artifact `directive:SHARE`, and none builds on the others; the settlements of pack `dist-pack` (01M4P01D5TWB5FKZGNNQG3943T) name different contestants (`01M4P01D5TWB5FKZGNNQG3943R` and `01M4P01D5TWB5FKZGNNQG3943S`), so the contest stays unsettled; keep one settlement of the artifact in that pack, or settle it from a pack that builds on it"
    And the field at "/packs/0/packId" is "dist"
    And the field at "/packs/1/packId" is "right"
    And the field at "/packs/2/packId" is "left"

  Scenario: On charter's example packs, the project settles the org contest from a pack that builds on both
    ADR-0070, the canonical settlement (design section 3 step 5, section 8): org-base and org-alt both hold
    styleguide:reasons-canvas-writing and neither builds on the other, so they contest it. project depends on both and
    holds no copy, so its settlement, which names org-base, counts. The compose is served, the members before the
    settler. The control is the next scenario, the same packs with no settling pack.
    Given the example pack "baseline" of the charter
    And the example pack "org-base" of the charter
    And the example pack "org-alt" of the charter
    And the example pack "project" of the charter
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "baseline"
    And the field at "/packs/1/packId" is "org-alt"
    And the field at "/packs/2/packId" is "org-base"
    And the field at "/packs/3/packId" is "project"

  Scenario: On charter's example packs, the org contest without its settling pack refuses the compose
    The control of the scenario above (design section 3 step 5, no counting settler). Without the settling pack,
    nothing settles the contest of org-base and
    org-alt over styleguide:reasons-canvas-writing, and the compose is refused, naming both.
    Given the example pack "baseline" of the charter
    And the example pack "org-base" of the charter
    And the example pack "org-alt" of the charter
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "org-base"}, {"packId": "org-alt"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `org-alt` (01M74H0000000000000000RG2A) and `org-base` (01M6Y9ACNAAD96XPNQS0XWP2FF) both hold the artifact `styleguide:reasons-canvas-writing`, and none builds on the others; no settlement counts for it; declare depends_on between them, or settle the contest from a pack that builds on all of them and holds no copy"
    And the field at "/packs/0/packId" is "org-base"
    And the field at "/packs/1/packId" is "org-alt"

  Scenario: A pack labelled project and a pack labelled org holding one artifact, neither building on the other, contest it
    Design section 8 rows 3 and 4: the retired layer override let the project copy win; now house and team hold
    SHARE, neither builds on the other, and their labels order nothing, so they contest it. Each pack's own closure
    composes, so the offering serves both; an activation naming both is refused 422 pack_sibling_conflict. The passing
    twin is the next scenario, where team builds on house and replaces its copy.
    Given the pack "house" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      """
    And the pack "house" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "team" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      """
    And the pack "team" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "house"}, {"packId": "team"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field at "/detail" contains "both hold the artifact `directive:SHARE`, and none builds on the others"

  Scenario: A pack that builds on another and replaces its artifact with a replacement entry composes, its copy in force
    Design section 3 step 1 (a1) and section 8 row 1: the twin of the scenario above. team depends on house and names
    house's copy of SHARE in a replacement entry, so team's copy is in force. Both packs are served, house first.
    Given the pack "house" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      """
    And the pack "house" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "team" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "team" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    And the field at "/packs/0/packId" is "house"
    And the field at "/packs/1/packId" is "team"
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "team"}], "selected": {"directive": ["SHARE"]}}
      """
    Then the response status is 201
    When I GET "/activations/both/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items/0/packId" is "team"

  Scenario: Two siblings holding one preset id refuse the compose
    Design section 6 and the refusal table's unordered-preset row: left and right, neither of which builds on the
    other, both hold the preset "team": neither would win by anything but load order, so the compose is refused (the
    operator ruling of 2026-11-06), and no entry settles a preset contest (C-007). The pack named first is the second
    contestant in the stable order.
    Given the pack "left" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: left-pack
      pack_level: org
      """
    And the pack "left" with the file "directives/LEFT_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: LEFT_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "left" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The left copy of the team preset.
      activated_directives:
        - id: LEFT_ONLY
          must_have: true
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      pack_level: org
      """
    And the pack "right" with the file "directives/RIGHT_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: RIGHT_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "right" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The right copy of the team preset.
      activated_directives:
        - id: RIGHT_ONLY
          must_have: true
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "left"}, {"packId": "right"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `left-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `right-pack` (01M4P01D5TWB5FKZGNNQG3943S) both hold the preset `team`, and neither builds on the other; declare depends_on between them, or keep one copy"
    And the field at "/packs/0/packId" is "right"
    And the field at "/packs/1/packId" is "left"
    And the response has no "Charter-Source-Fingerprint" header

  Scenario: A child pack may hold a preset id of the parent_pack it extends when it names the parent's copy
    Design section 6 (DC-7): the child extends the parent and names the parent's copy of "team" in a preset
    replacement entry, so its selection applies (the floor keeps both copies' must-have items). Both packs are served,
    the parent first. The twin without the entry follows.
    Given the pack "parent" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: parent-pack
      pack_level: org
      """
    And the pack "parent" with the file "directives/PARENT_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: PARENT_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "parent" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The parent copy of the team preset.
      activated_directives:
        - id: PARENT_ONLY
          must_have: true
      """
    And the pack "child" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943R
      name: child-pack
      pack_level: org
      overrides:
      - preset: team
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "child" with the file "directives/CHILD_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: CHILD_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "child" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The child copy of the team preset.
      activated_directives:
        - id: CHILD_ONLY
          must_have: true
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "parent"
    And the field at "/packs/1/packId" is "child"

  Scenario: A child pack holding a preset id of the parent_pack it extends, without a preset replacement entry, is refused
    Design section 6 (DC-7) and the refusal table's preset row: the same packs, but the child declares no preset
    replacement entry. Dependency order alone does not pick the copy, so the child's closure is refused
    pack_sibling_conflict, naming the child, then the parent, and the entry to declare. The passing twin is the
    scenario above.
    Given the pack "parent" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: parent-pack
      pack_level: org
      """
    And the pack "parent" with the file "directives/PARENT_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: PARENT_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "parent" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The parent copy of the team preset.
      activated_directives:
        - id: PARENT_ONLY
          must_have: true
      """
    And the pack "child" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943R
      name: child-pack
      pack_level: org
      """
    And the pack "child" with the file "directives/CHILD_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: CHILD_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "child" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The child copy of the team preset.
      activated_directives:
        - id: CHILD_ONLY
          must_have: true
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "child"
    And the field at "/refusedClosures/0/code" is "pack_sibling_conflict"
    And the field at "/refusedClosures/0/detail" is "pack `child-pack` (01M4P01D5TWB5FKZGNNQG3943S) redefines the preset `team` of pack `parent-pack` (01M4P01D5TWB5FKZGNNQG3943R), a pack it builds on, without a preset replacement entry; declare an overrides entry {preset: team, replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0} to replace its selection"
    And the field at "/refusedClosures/0/packs/0/packId" is "child"
    And the field at "/refusedClosures/0/packs/1/packId" is "parent"
    And the field at "/packs" holds exactly 1 item
    And the field at "/packs/0/packId" is "parent"

  Scenario: A pack labelled project and a pack labelled org holding one preset id, neither building on the other, contest it
    Design section 8 ("unrelated packs hold one preset id at different levels": refused) and section 6: house and
    team hold the preset "team" and neither builds on the other; their labels order nothing. Each pack's own closure
    composes, so the offering serves both; an activation naming both is refused 422 pack_sibling_conflict.
    Given the pack "house" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      """
    And the pack "house" with the file "directives/HOUSE_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: HOUSE_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "house" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The house copy of the team preset.
      activated_directives:
        - id: HOUSE_ONLY
          must_have: true
      """
    And the pack "team" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: team-pack
      pack_level: project
      """
    And the pack "team" with the file "directives/TEAM_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: TEAM_ONLY
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "team" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The team copy of the team preset.
      activated_directives:
        - id: TEAM_ONLY
          must_have: true
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures" holds exactly 0 items
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "house"}, {"packId": "team"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field at "/detail" contains "both hold the preset `team`, and neither builds on the other"

  Scenario: The compose is the closure of the activated packs, not every available pack
    FR-011: the catalog is the set of available packs and the activated packs are the closure's roots.
    A pack that is neither activated nor depended on is available but is not in the compose: the
    activation's closure read (#360) lists beta, which alpha depends on, then alpha, and not gamma.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "gamma" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: gamma-pack
      pack_level: org
      """
    And the project activates the pack "alpha"
    When I GET "/activations/project/packs"
    Then the response status is 200
    And the field at "/packs/0/packId" is "beta"
    And the field at "/packs/1/packId" is "alpha"
    And the answer holds exactly 2 packs

  Scenario: A bare cross-pack reference is refused naming the holding pack
    SC-004's refusal half (FR-015), on the two-pack fixture shared with the two scenarios below: alpha's
    graph writes the bare reference directive:SHARE, which only beta holds. A reference to another
    pack's artifact must be written pack-qualified, so the compose is refused, naming the holding
    pack, rather than resolving by load order.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: directive:SHARE
        relation: scope
      """
    And the pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}, {"packId": "beta"}]}
      """
    Then the response status is 422
    And the problem code is "pack_reference_unqualified"
    And the field "detail" of the response body is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the bare reference `directive:SHARE`, which resolves only in pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S); a cross-pack reference is written pack-qualified"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/0/name" is "alpha-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/packId" is "beta"
    And the field at "/packs/1/name" is "beta-pack"
    And the response has no "Charter-Source-Fingerprint" header


  Scenario: A pack-qualified reference outside the referring pack's closure is refused naming the missing pack
    SC-004's second refusal (FR-017): the same fixture, with alpha writing beta-pack::directive:SHARE but
    declaring no depends_on. Beta is in the compose, yet not in alpha's own depends_on closure, so
    alpha may not rely on it: the compose is refused, naming beta.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: beta-pack::directive:SHARE
        relation: scope
      """
    And the pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}, {"packId": "beta"}]}
      """
    Then the response status is 422
    And the problem code is "pack_reference_pack_missing"
    And the field "detail" of the response body is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the reference `beta-pack::directive:SHARE`, but pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S) is outside its depends_on closure"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/0/name" is "alpha-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/packId" is "beta"
    And the field at "/packs/1/name" is "beta-pack"
    And the response has no "Charter-Source-Fingerprint" header


  Scenario: Every reference fault of the compose is named in the one refusal
    #556 (FR-006, D1, US5): alpha declares no depends_on and writes three faulty references, a bare one that
    resolves only in beta, one qualified with beta (outside alpha's closure) and one qualified with a pack the
    compose does not hold. The offering is refused once with the first fault's code, and its violations name
    every fault, a header per fault. The negative control is the scenario before: one fault is answered with
    no violations and the plain detail.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: directive:SHARE
        relation: scope
      - source: action:software-dev/implement
        target: beta-pack::directive:SHARE
        relation: scope
      - source: action:software-dev/implement
        target: gone-pack::directive:SHARE
        relation: scope
      """
    And the pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}, {"packId": "beta"}]}
      """
    Then the response status is 422
    And the problem code is "pack_reference_unqualified"
    And the field at "/violations" holds exactly 3 items
    And the field at "/violations/0/code" is "pack_reference_unqualified"
    And the field at "/violations/1/code" is "pack_reference_pack_missing"
    And the field at "/violations/2/code" is "pack_reference_pack_missing"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/1/packId" is "beta"

  Scenario: A pack-qualified reference inside the closure resolves
    SC-004's control (FR-013, FR-017), on the same fixture: alpha now declares depends_on beta, so the
    reference beta-pack::directive:SHARE is inside its closure and the compose is served, beta before alpha.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: beta-pack::directive:SHARE
        relation: scope
      """
    And the pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "beta"
    And the field at "/packs/1/packId" is "alpha"

  Scenario: A pack-qualified reference to an artifact the named pack does not hold is refused naming both packs
    The control is the scenario above (ADR-0048 decision 2). Alpha depends on beta and writes
    beta-pack::directive:SHARE, so beta is inside its closure, but beta holds no directive SHARE: the compose is
    refused, naming alpha, the pack that wrote the reference, then beta, the pack that does not hold it.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "alpha" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: beta-pack::directive:SHARE
        relation: scope
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/refusedClosures/0/root" is "alpha"
    And the field at "/refusedClosures/0/code" is "pack_reference_artifact_missing"
    And the field at "/refusedClosures/0/detail" is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the reference `beta-pack::directive:SHARE`, but pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S) does not hold `directive:SHARE`"
    And the field at "/refusedClosures/0/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/refusedClosures/0/packs/0/packId" is "alpha"
    And the field at "/refusedClosures/0/packs/0/name" is "alpha-pack"
    And the field at "/refusedClosures/0/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/refusedClosures/0/packs/1/packId" is "beta"
    And the field at "/refusedClosures/0/packs/1/name" is "beta-pack"
    And the response header "Charter-Source-Fingerprint" is a sha256 digest

  Scenario Outline: A relationship whose target the compose cannot resolve is refused 422 before anything is written
    The registration judges its own to against the compose of the pack it writes into (FR-017), so an edge
    the next offering read would refuse never lands. That compose is alpha's own closure (ruling B3-1, #704).
    alpha depends on beta and not on gamma: a qualifier naming gamma names no pack of that closure, so the
    refusal names alpha alone; a bare SHARE only beta holds is unqualified, and beta-pack::NOPE names a pack
    of the closure that does not hold it. Each of the three reference codes answers 422 on putPackRelationship
    (the contract's x-refusal operations map) where the reads answer 500, and the packs member names alpha
    first. The refused write changed nothing: the same remembered ETag still registers a target no pack holds,
    which is external.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "gamma" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: gamma-pack
      pack_level: org
      """
    And the pack "alpha" with the file "directives/MINE.directive.yaml":
      """
      schema_version: '1.0'
      id: MINE
      title: Mine
      intent: Mine
      enforcement: required
      """
    And the pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    Then the contract says "<code>" is answered with status 422 by the operation "putPackRelationship"
    And the contract says "<code>" is answered with status 500
    When I GET "/packs/alpha/artifacts/directive/MINE"
    Then the response status is 200
    When I remember the ETag
    When I PUT "/packs/alpha/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:MINE", "to": "<to>", "type": "requires"}
      """
    Then the response status is 422
    And the problem code is "<code>"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/<last>/descriptorPackId" is "<last descriptor>"
    And the field at "/packs/<last>/packId" is "<last pack>"
    And the field at "/packs" holds exactly <count> items
    When I PUT "/packs/alpha/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:MINE", "to": "directive:ELSEWHERE", "type": "requires"}
      """
    Then the response status is 201

    Examples:
      | code                            | to                          | count | last | last pack | last descriptor            |
      | pack_reference_pack_missing     | gamma-pack::directive:SHARE | 1     | 0    | alpha     | 01M4P01D5TWB5FKZGNNQG3943R |
      | pack_reference_unqualified      | directive:SHARE             | 2     | 1    | beta      | 01M4P01D5TWB5FKZGNNQG3943S |
      | pack_reference_artifact_missing | beta-pack::directive:NOPE   | 2     | 1    | beta      | 01M4P01D5TWB5FKZGNNQG3943S |

  Scenario: The references of an artifact are read across packs, each resolved through the compose
    A composed read (operator ruling of 2026-11-03). Alpha depends on beta, and alpha's graph document relates its
    directive USE to beta-pack::SHARE (ADR-0064): the read answers the edge's target as written, under the edge's
    relation, held by beta, resolved to the bare URN, and its artifact link reads beta's directive. The artifact the
    read is asked for must exist, exactly as for the pack-scoped read.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "alpha" with the file "directives/USE.directive.yaml":
      """
      schema_version: '1.0'
      id: USE
      title: Use the shared load
      intent: Use it
      enforcement: required
      """
    And the pack "alpha" with the file "directive.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: directive:USE
        target: beta-pack::directive:SHARE
        relation: suggests
      """
    And the pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    When I GET "/packs/alpha/artifacts/directive/USE/references"
    Then the response status is 200
    And the field at "/items/0/reference" is "beta-pack::directive:SHARE"
    And the field at "/items/0/relation" is "suggests"
    And the field at "/items/0/urn" is "directive:SHARE"
    And the field at "/items/0/holdingPack/packId" is "beta"
    And the field at "/items/0/holdingPack/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/items/0/holdingPack/name" is "beta-pack"
    And the field at "/items/0/_links/artifact/href" is "/api/v1/packs/beta/artifacts/directive/SHARE"
    And following the link "artifact" of every element of "items" answers 200
    When I GET "/packs/alpha/artifacts/directive/NOPE/references"
    Then the response status is 404
    And the problem code is "directive_not_found"

  Scenario: A bare reference is held by the pack that writes it, which shadows another pack's artifact of that id
    FR-014: alpha and beta both hold directive SHARE; alpha depends on beta and replaces beta's copy with a
    replacement entry (design section 3 step 1), and alpha's graph document relates USE to it bare. The read answers alpha as the holding pack, with no refusal, and its artifact link reads alpha's directive.
    alpha's own SHARE is related to beta-pack::SHARE, a qualified reference to another pack's artifact of the same
    id: legal (R2), not a self-loop, and it resolves to beta.
    Given the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: project
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        replaces: 01M4P01D5TWB5FKZGNNQG3943S
        version: 1.0.0
      """
    And the pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Beta's share
      intent: Share it
      enforcement: required
      """
    And the pack "alpha" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Alpha's share
      intent: Share it
      enforcement: required
      """
    And the pack "alpha" with the file "directives/USE.directive.yaml":
      """
      schema_version: '1.0'
      id: USE
      title: Use the shared load
      intent: Use it
      enforcement: required
      """
    And the pack "alpha" with the file "directive.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: directive:SHARE
        target: beta-pack::directive:SHARE
        relation: suggests
      - source: directive:USE
        target: directive:SHARE
        relation: suggests
      """
    When I GET "/packs/alpha/artifacts/directive/USE/references"
    Then the response status is 200
    And the field at "/items/0/reference" is "directive:SHARE"
    And the field at "/items/0/holdingPack/packId" is "alpha"
    And the field at "/items/0/_links/artifact/href" is "/api/v1/packs/alpha/artifacts/directive/SHARE"
    When I GET "/packs/alpha/artifacts/directive/SHARE"
    Then the response status is 200
    And the field at "/directive/title" is "Alpha's share"
    When I GET "/packs/alpha/artifacts/directive/SHARE/references"
    Then the response status is 200
    And the field at "/items/0/reference" is "beta-pack::directive:SHARE"
    And the field at "/items/0/holdingPack/packId" is "beta"

  Scenario: A qualified reference naming a pack absent from the compose refuses the composed read
    The refusal is the compose's, raised when it resolves (FR-017): the references read is refused with the same
    pack_reference_pack_missing as the offering, naming alpha, the pack that wrote the reference. The pack-scoped read
    of the same directive still answers.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the pack "alpha" with the file "directives/USE.directive.yaml":
      """
      schema_version: '1.0'
      id: USE
      title: Use the shared load
      intent: Use it
      enforcement: required
      """
    And the pack "alpha" with the file "directive.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: directive:USE
        target: ghost-pack::directive:SHARE
        relation: suggests
      """
    When I GET "/packs/alpha/artifacts/directive/USE/references"
    Then the response status is 500
    And the problem code is "pack_reference_pack_missing"
    And the field "detail" of the response body is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the reference `ghost-pack::directive:SHARE`, but the compose holds no pack named `ghost-pack`"
    And the field at "/packs/0/name" is "alpha-pack"
    And the response has no "Charter-Source-Fingerprint" header
    When I GET "/packs/alpha/artifacts/directive/USE"
    Then the response status is 200

  Scenario: A bare cross-pack edge from a tactic is refused naming the holding pack
    The same refusal as above (FR-015), from a tactic: alpha's graph document relates its tactic to directive
    SHARE bare, and only beta holds it. A graph edge is the one carrier of a reference (ADR-0064).
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "alpha" with the file "uses-share.tactic.yaml":
      """
      id: uses-share
      schema_version: '1.0'
      name: Uses share
      steps:
        - title: Only step
      """
    And the pack "alpha" with the file "tactic.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: tactic:uses-share
        target: directive:SHARE
        relation: suggests
      """
    When I GET "/offering"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "alpha"}, {"packId": "beta"}]}
      """
    Then the response status is 422
    And the problem code is "pack_reference_unqualified"
    And the field "detail" of the response body is "pack `alpha-pack` (01M4P01D5TWB5FKZGNNQG3943R) writes the bare reference `directive:SHARE`, which resolves only in pack `beta-pack` (01M4P01D5TWB5FKZGNNQG3943S); a cross-pack reference is written pack-qualified"
    And the field at "/packs/0/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943R"
    And the field at "/packs/0/packId" is "alpha"
    And the field at "/packs/0/name" is "alpha-pack"
    And the field at "/packs/1/descriptorPackId" is "01M4P01D5TWB5FKZGNNQG3943S"
    And the field at "/packs/1/packId" is "beta"
    And the field at "/packs/1/name" is "beta-pack"

  Scenario: A pack-qualified edge from a tactic inside the closure resolves
    The control of the scenario above (FR-013, FR-017): the same tactic is related to the directive
    pack-qualified, and alpha declares depends_on beta, so the compose is served, beta before alpha.
    Given the pack "alpha" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: alpha-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the pack "beta" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: beta-pack
      pack_level: org
      """
    And the pack "beta" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: Share the load
      intent: Share it
      enforcement: required
      """
    And the pack "alpha" with the file "uses-share.tactic.yaml":
      """
      id: uses-share
      schema_version: '1.0'
      name: Uses share
      steps:
        - title: Only step
      """
    And the pack "alpha" with the file "tactic.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: tactic:uses-share
        target: beta-pack::directive:SHARE
        relation: suggests
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs/0/packId" is "beta"
    And the field at "/packs/1/packId" is "alpha"

  Scenario: Two packs that define one artifact but share no closure are both served, and only a closure holding both is refused
    #704, rulings B3-1, B3-2, B3-3 and B3-5: u, v1 and v3 are packs, none depends on another, and v1 and v3 both
    define directive:C1. Each closure composes, so the offering serves all three and the references of u's artifact
    answer. An activation naming v1 and v3 proposes a closure that does not compose, so the write is refused 422
    pack_sibling_conflict and nothing is stored. Once w depends on both, w's own closure is the one the offering
    reports, and the others are still served.
    Given the pack "u" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: u-pack
      pack_level: org
      """
    And the pack "u" with the file "directives/U1.directive.yaml":
      """
      schema_version: '1.0'
      id: U1
      title: Unrelated
      intent: Do it
      enforcement: required
      """
    And the pack "v1" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: v1-pack
      pack_level: org
      """
    And the pack "v1" with the file "directives/C1.directive.yaml":
      """
      schema_version: '1.0'
      id: C1
      title: The first C1
      intent: Do it
      enforcement: required
      """
    And the pack "v3" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: v3-pack
      pack_level: org
      """
    And the pack "v3" with the file "directives/C1.directive.yaml":
      """
      schema_version: '1.0'
      id: C1
      title: The second C1
      intent: Do it
      enforcement: required
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs" holds exactly 3 items
    And the field at "/refusedClosures" holds exactly 0 items
    When I GET "/packs/u/artifacts/directive/U1/references"
    Then the response status is 200
    When I GET "/packs/v1/artifacts/directive/C1/references"
    Then the response status is 200
    When I PUT "/activations/both" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "v1"}, {"packId": "v3"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field at "/packs/0/packId" is "v3"
    And the field at "/packs/1/packId" is "v1"
    When I GET "/activations/both"
    Then the response status is 404
    When I PUT "/activations/one" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "v1"}], "selected": {"directive": ["C1"]}}
      """
    Then the response status is 201
    Given the pack "w" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 1.0.0
      parent_pack: null
      name: w-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943T
        range: '>=1.0.0'
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/packs" holds exactly 3 items
    And the field at "/packs/0/packId" is "u"
    And the field at "/packs/1/packId" is "v1"
    And the field at "/packs/2/packId" is "v3"
    And the field at "/refusedClosures" holds exactly 1 item
    And the field at "/refusedClosures/0/root" is "w"
    And the field at "/refusedClosures/0/code" is "pack_sibling_conflict"
    And the field at "/refusedClosures/0/packs/0/packId" is "v3"
    And the field at "/refusedClosures/0/packs/1/packId" is "v1"
    When I GET "/activations/one/artifacts?kind=directive"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:C1
      """

  Scenario: A relationship write is judged over its own pack's closure, never an unrelated sibling's collision
    #704, ruling B3-1: v1 and v3 are unrelated packs that both define directive:C1 and share no closure with u, so the
    relationship u writes between its own directives is registered. w depends on both, so w's own closure holds the
    collision, and the relationship w writes between its own directives is refused 422 pack_sibling_conflict (the
    contract's x-refusal operations map) naming v3 and v1. Nothing is written: the same remembered ETag is still
    current, so the repeated write is judged again rather than answered 412.
    Given the pack "u" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: u-pack
      pack_level: org
      """
    And the pack "u" with the file "directives/U1.directive.yaml":
      """
      schema_version: '1.0'
      id: U1
      title: Unrelated
      intent: Do it
      enforcement: required
      """
    And the pack "u" with the file "directives/U2.directive.yaml":
      """
      schema_version: '1.0'
      id: U2
      title: Unrelated too
      intent: Do it
      enforcement: required
      """
    And the pack "v1" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: v1-pack
      pack_level: org
      """
    And the pack "v1" with the file "directives/C1.directive.yaml":
      """
      schema_version: '1.0'
      id: C1
      title: The first C1
      intent: Do it
      enforcement: required
      """
    And the pack "v3" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: v3-pack
      pack_level: org
      """
    And the pack "v3" with the file "directives/C1.directive.yaml":
      """
      schema_version: '1.0'
      id: C1
      title: The second C1
      intent: Do it
      enforcement: required
      """
    And the pack "w" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 1.0.0
      parent_pack: null
      name: w-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943T
        range: '>=1.0.0'
      """
    And the pack "w" with the file "directives/W1.directive.yaml":
      """
      schema_version: '1.0'
      id: W1
      title: Built on both
      intent: Do it
      enforcement: required
      """
    And the pack "w" with the file "directives/W2.directive.yaml":
      """
      schema_version: '1.0'
      id: W2
      title: Built on both too
      intent: Do it
      enforcement: required
      """
    When I GET "/packs/u/artifacts/directive/U1"
    Then the response status is 200
    When I remember the ETag
    When I PUT "/packs/u/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:U1", "to": "directive:U2", "type": "requires"}
      """
    Then the response status is 201
    When I GET "/packs/w/artifacts/directive/W1"
    Then the response status is 200
    When I remember the ETag
    When I PUT "/packs/w/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:W1", "to": "directive:W2", "type": "requires"}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field at "/packs/0/packId" is "v3"
    And the field at "/packs/1/packId" is "v1"
    When I PUT "/packs/w/relationships" with the remembered ETag and the body:
      """
      {"from": "directive:W1", "to": "directive:W2", "type": "requires"}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
