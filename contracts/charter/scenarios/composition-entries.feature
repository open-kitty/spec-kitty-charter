# ADR-0095 (design sections 3, 6, 8 and 14.4): the explicit entries of composition by dependency, each refusal of the
# refusal table beside its passing twin, and the behaviour changes of section 8 that no other feature states. Every
# scenario's title names its ADR-0095 decision, and its description the design row. The packs are authored inline and carry no pack_level label: the label orders and
# refuses nothing (DC-20). Other features restate the rows they touch: layer-merge.feature (a replacement, the bare
# redefinition, the unrelated holders, the C21 integrity refusal), composition.feature (the unordered contest, a
# settlement by a holder, a settlement that does not count, agreeing and disagreeing settlers, the preset rows) and
# activation-register.feature and activation-presets.feature (the same-id presets, DC-7).

@contract @composition
Feature: Explicit replacement and settlement entries decide a contested artifact, and every malformed or dangling entry is refused
  A holder that builds on another holder replaces its copy only by naming it in a replacement entry; a contest between
  holders none of which builds on the others is settled only by a pack that builds on all of them and holds no copy.
  An entry that cannot stand whatever another pack does is refused pack_sibling_conflict (DC-16); an entry whose
  standing depends on other packs and that does not count is ignored and named only when the contest stays unsettled
  (DC-13). A cycle is judged before any of this.

  Scenario: A dependency cycle beside a same-id contest is refused as the cycle alone (ADR-0095 decision 1)
    Design section 3's precondition and section 8's row "a cycle beside a same-id contest": a and b depend on each
    other, and c, which builds on neither, holds directive D as a and b do. The cycle is judged first, so the closure
    is refused pack_dependency_cycle and no per-id rule runs: no pack_sibling_conflict is reported beside it.
    Given the pack "a" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: a-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      """
    And the pack "a" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of a
      intent: D of a
      enforcement: required
      """
    And the pack "b" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: b-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      """
    And the pack "b" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of b
      intent: D of b
      enforcement: required
      """
    And the pack "c" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: c-pack
      """
    And the pack "c" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of c
      intent: D of c
      enforcement: required
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "a"}, {"packId": "c"}]}
      """
    Then the response status is 422
    And the problem code is "pack_dependency_cycle"
    And the field at "/detail" contains "a-pack"

  Scenario: A replacement entry declared by a pack that holds no copy is refused, naming the declarer first (ADR-0095 decision 6, DC-16)
    Design section 3 step 2 and the refusal table's DC-16 row: top depends on base and declares that its copy of
    directive D replaces base's, but top holds no copy of D. The entry cannot stand whatever another pack does, so
    the closure is refused pack_sibling_conflict, naming top, then base. The passing twin is the next scenario.
    Given the pack "base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: base-pack
      """
    And the pack "base" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of base
      intent: D of base
      enforcement: required
      """
    And the pack "top" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: top-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "top"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "pack `top-pack` (01M4P01D5TWB5FKZGNNQG3943S) declares that its copy of `directive:D` replaces the copy of pack `base-pack` (01M4P01D5TWB5FKZGNNQG3943R), but it holds no copy of the artifact"
    And the field at "/packs/0/packId" is "top"
    And the field at "/packs/1/packId" is "base"

  Scenario: The twin - the declarer holds its own copy, so its replacement stands and its copy is in force (ADR-0095 decision 2)
    The same packs, but top holds its own D: its replacement entry names the copy it directly replaces, so top's copy
    is in force.
    Given the pack "base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: base-pack
      """
    And the pack "base" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of base
      intent: D of base
      enforcement: required
      """
    And the pack "top" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: top-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "top" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of top
      intent: D of top
      enforcement: required
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "top"}], "selected": {"directive": ["D"]}}
      """
    Then the response status is 201
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items/0/packId" is "top"

  Scenario: A replacement entry naming a pack its declarer does not build on is refused (ADR-0095 decision 6, DC-16)
    Design section 3 step 2 and the refusal table's DC-16 row: other holds D and depends on nothing; it declares that
    its copy replaces base's, but it does not build on base. A pack replaces only a copy of a pack it depends on, so
    the closure that holds both is refused pack_sibling_conflict, naming other, then base. The passing twin is the
    scenario above, where top depends on base.
    Given the pack "base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: base-pack
      """
    And the pack "base" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of base
      intent: D of base
      enforcement: required
      """
    And the pack "other" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: other-pack
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "other" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of other
      intent: D of other
      enforcement: required
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "base"}, {"packId": "other"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field at "/detail" contains "pack `other-pack` (01M4P01D5TWB5FKZGNNQG3943S) declares that its copy of `directive:D` replaces the copy of pack `base-pack` (01M4P01D5TWB5FKZGNNQG3943R), but it does not build on that pack; a pack replaces only a copy of a pack it depends on over depends_on or parent_pack"
    And the field at "/packs/0/packId" is "other"
    And the field at "/packs/1/packId" is "base"

  Scenario: A replacement entry naming a pack built on that holds no copy is refused (ADR-0095 decision 6, DC-16)
    Design section 3 step 2 and the refusal table's DC-16 row: mid depends on base and holds no D; top depends on mid
    and base, holds D and declares that its copy replaces mid's. mid holds no copy, so the closure is refused
    pack_sibling_conflict, naming top, then mid. The entry top needs names base, the holder it directly replaces, as the
    first twin above shows.
    Given the pack "base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: base-pack
      """
    And the pack "base" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of base
      intent: D of base
      enforcement: required
      """
    And the pack "mid" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: mid-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      """
    And the pack "top" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: top-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943S
        version: 1.0.0
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "top" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of top
      intent: D of top
      enforcement: required
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "top"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field at "/detail" contains "pack `top-pack` (01M4P01D5TWB5FKZGNNQG3943T) declares that its copy of `directive:D` replaces the copy of pack `mid-pack` (01M4P01D5TWB5FKZGNNQG3943S), but that pack holds no copy of the artifact"
    And the field at "/packs/0/packId" is "top"
    And the field at "/packs/1/packId" is "mid"

  Scenario: In a chain each holder names the copy it directly replaces; naming one further down changes nothing (ADR-0095 decision 2, DC-8)
    Design section 3 step 1 and DC-8 (a): base, mid and top hold D, mid builds on base and top on mid. mid names
    base's copy, and top names mid's, which it directly replaces, and base's too, which is allowed and changes nothing.
    top's copy is in force. The twin below leaves out top's entry for mid.
    Given the pack "base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: base-pack
      """
    And the pack "base" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of base
      intent: D of base
      enforcement: required
      """
    And the pack "mid" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: mid-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "mid" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of mid
      intent: D of mid
      enforcement: required
      """
    And the pack "top" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: top-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943S
        version: 1.0.0
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "top" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of top
      intent: D of top
      enforcement: required
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "top"}], "selected": {"directive": ["D"]}}
      """
    Then the response status is 201
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items/0/packId" is "top"

  Scenario: The twin - a holder that names only a copy further down is refused as a bare redefinition of the copy it directly replaces (ADR-0095 decision 2)
    The refusal table's bare-redefinition row, in a chain: top names base's copy but not mid's, which it directly
    replaces, so the closure is refused pack_sibling_conflict, naming top, then mid, and the entry to declare.
    Given the pack "base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: base-pack
      """
    And the pack "base" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of base
      intent: D of base
      enforcement: required
      """
    And the pack "mid" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: mid-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "mid" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of mid
      intent: D of mid
      enforcement: required
      """
    And the pack "top" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: top-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the pack "top" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of top
      intent: D of top
      enforcement: required
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "top"}]}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "pack `top-pack` (01M4P01D5TWB5FKZGNNQG3943T) redefines the artifact `directive:D` of pack `mid-pack` (01M4P01D5TWB5FKZGNNQG3943S), a pack it builds on, without a replacement entry; declare an overrides entry {artifact: directive:D, replaces: 01M4P01D5TWB5FKZGNNQG3943S, version: 1.0.0} to replace it"
    And the field at "/packs/0/packId" is "top"
    And the field at "/packs/1/packId" is "mid"

  Scenario: A dependent that names a step without its mission type holds no copy of it, so a bare edge from the step is refused (ADR-0095 decision 2, DC-26)
    A step is part of its mission type, and a pack holds a step only with its mission type (A7 Q1). core holds the
    mission type software-dev and its step implement; proj depends on core and names implement in its steps graph,
    scoping its own tactic from it, but holds no software-dev. proj therefore holds no copy of the step, and the
    compose's refusal of a step copy without its mission type (DC-26, the refusal table's bare-redefinition row for a
    step) is met only by a closure built from facts (CompositionEntriesTest). The edge is proj's bare reference
    to core's step, refused pack_reference_unqualified. The twin below holds and replaces the mission type.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      """
    And the pack "core" with the file "missions/software-dev/software-dev.mission-type.yaml":
      """
      schema_version: "1.0"
      id: software-dev
      title: software-dev
      description: software-dev
      steps:
        - id: implement
          title: implement
          role: implementer
      """
    And the pack "core" with the file "steps.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: mission_type:software-dev
        target: action:software-dev/implement
        relation: requires
      """
    And the pack "proj" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: proj-pack
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
          range: '>=1.0'
      """
    And the pack "proj" with the file "tactics/new.tactic.yaml":
      """
      schema_version: '1.0'
      id: new
      name: new
      steps:
        - title: Only step
      """
    And the pack "proj" with the file "steps.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: action:software-dev/implement
        target: tactic:new
        relation: scope
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "proj"}], "selected": {"mission_type": ["software-dev"]}}
      """
    Then the response status is 422
    And the problem code is "pack_reference_unqualified"
    And the field "detail" of the response body is "pack `proj-pack` (01M4P01D5TWB5FKZGNNQG3943S) writes the bare reference `action:software-dev/implement`, which resolves only in pack `core-pack` (01M4P01D5TWB5FKZGNNQG3943R); a cross-pack reference is written pack-qualified"

  Scenario: The twin - the dependent holds the mission type and replaces it, so its step is in force (ADR-0095 decision 2, DC-26)
    The remedy DC-26's refusal names: proj holds software-dev too and replaces core's with a replacement entry, which
    covers the step. The activation composes, and proj's step and mission type are in force over core's.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      """
    And the pack "core" with the file "missions/software-dev/software-dev.mission-type.yaml":
      """
      schema_version: "1.0"
      id: software-dev
      title: software-dev
      description: software-dev
      steps:
        - id: implement
          title: implement
          role: implementer
      """
    And the pack "core" with the file "steps.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: mission_type:software-dev
        target: action:software-dev/implement
        relation: requires
      """
    And the pack "proj" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: proj-pack
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
          range: '>=1.0'
      overrides:
        - artifact: mission_type:software-dev
          replaces: 01M4P01D5TWB5FKZGNNQG3943R
          version: 1.0.0
      """
    And the pack "proj" with the file "missions/software-dev/software-dev.mission-type.yaml":
      """
      schema_version: "1.0"
      id: software-dev
      title: software-dev
      description: software-dev
      steps:
        - id: implement
          title: implement
          role: implementer
      """
    And the pack "proj" with the file "steps.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:software-dev/implement
        kind: action
        label: implement
      edges:
      - source: mission_type:software-dev
        target: action:software-dev/implement
        relation: requires
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "proj"}], "selected": {"mission_type": ["software-dev"]}}
      """
    Then the response status is 201
    When I GET "/activations/a-1/graph"
    Then the response status is 200
    And the graph holds exactly the layer overrides:
      """
      action:software-dev/implement won by proj over core
      mission_type:software-dev won by proj over core
      """

  Scenario: Of two settlers where one builds on the other, the one that builds on the other decides (ADR-0095 decision 3, a5)
    Design section 3 step 5 (a5) and section 8's row "two settlements from packs where one builds on the other": left
    and right contest SHARE. low builds on both and settles it for left; high builds on low and settles it for right.
    Only the maximal settler decides, so right's copy is in force.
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
      title: SHARE of left
      intent: SHARE of left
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
      title: SHARE of right
      intent: SHARE of right
      enforcement: required
      """
    And the pack "low" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: low-pack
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
    And the pack "high" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 1.0.0
      parent_pack: null
      name: high-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943T
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943S
        version: 1.0.0
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "high"}], "selected": {"directive": ["SHARE"]}}
      """
    Then the response status is 201
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items/0/packId" is "right"

  Scenario: A settlement that does not count beside one that does is ignored, never refused on its own (ADR-0095 decision 3, DC-13)
    Design section 8's row "a settlement entry that does not count beside one that does": left and right contest
    SHARE. aside builds on left alone and settles the contest for right, which does not count, since it does not build
    on every contestant. dist builds on left, right and aside, holds no copy, and settles for left. dist's settlement
    counts and aside's is ignored, so left's copy is in force and nothing is refused.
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
      title: SHARE of left
      intent: SHARE of left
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
      title: SHARE of right
      intent: SHARE of right
      enforcement: required
      """
    And the pack "aside" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: aside-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943S
        version: 1.0.0
      """
    And the pack "dist" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 1.0.0
      parent_pack: null
      name: dist-pack
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943T
        range: '>=1.0'
      overrides:
      - artifact: directive:SHARE
        member: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "dist"}], "selected": {"directive": ["SHARE"]}}
      """
    Then the response status is 201
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items/0/packId" is "left"

  Scenario: A settlement may not displace an extendable contestant copy, and the refusal says no settlement can (ADR-0095 decision 4, DC-5)
    DC-5 and section 8's row "a settlement displacing an extendable or locked contestant copy": left and right contest
    SHARE, and right's own policy makes its copy extendable. dist settles the contest for left, which would displace
    right's copy, so the read is refused 500 override_not_permitted, naming left, the member, then right, whose copy
    may not be displaced, and the remedy does not say to settle from a common dependent (NFR-004). The activation is
    stored past the API. The passing twin is the next scenario, where right's copy is open.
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
      title: SHARE of left
      intent: SHARE of left
      enforcement: required
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      mutability_policy: policy.yaml
      """
    And the pack "right" with the file "policy.yaml":
      """
      schema_version: 1
      artifacts:
        directive:SHARE: extendable
      """
    And the pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: SHARE of right
      intent: SHARE of right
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
      """
    And the stored file of the activation "a-1" holds:
      """
      {"packs":[{"packId":"dist"}],"schemaVersion":2,"selected":{"directive":["SHARE"]}}
      """
    When I GET "/activations/a-1/artifacts"
    Then the response status is 500
    And the problem code is "override_not_permitted"
    And the field at "/detail" contains "a settlement puts the copy of `directive:SHARE` of pack `left-pack` in force over the copy of pack `right-pack`, but the copy of pack `right-pack` is extendable along the closure"
    And the field at "/detail" contains "so no settlement can displace it. Keep only one holder in the activation's closure, or ask the author of pack `right-pack` to open it"
    And the field at "/packs/0/packId" is "left"
    And the field at "/packs/1/packId" is "right"

  Scenario: The twin - a settlement displaces an open contestant copy, and the member's copy is in force (ADR-0095 decision 4, DC-5)
    The same packs, but right's policy leaves its copy open, so the settlement may displace it and left's copy is in
    force.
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
      title: SHARE of left
      intent: SHARE of left
      enforcement: required
      """
    And the pack "right" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: right-pack
      mutability_policy: policy.yaml
      """
    And the pack "right" with the file "policy.yaml":
      """
      schema_version: 1
      artifacts:
        directive:SHARE: open
      """
    And the pack "right" with the file "directives/SHARE.directive.yaml":
      """
      schema_version: '1.0'
      id: SHARE
      title: SHARE of right
      intent: SHARE of right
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
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "dist"}], "selected": {"directive": ["SHARE"]}}
      """
    Then the response status is 201
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items/0/packId" is "left"

  Scenario: An overrides entry with both replaces and member is refused at registration as a schema violation (ADR-0095 decision 6)
    The refusal table's malformed-entry row (design sections 3 and 4): an entry that carries both replaces and member,
    or no version, is refused by the descriptor schema, so the registration answers 422 validation_failed at
    pack.yaml at the entry, and nothing is written. The passing twin, in the same scenario, is the well-formed entry.
    Given registration is switched on
    And the pack "base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: base-pack
      """
    And the pack "base" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of base
      intent: D of base
      enforcement: required
      """
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: top
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        member: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    And the archive "bad" holds the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of top
      intent: D of top
      enforcement: required
      """
    And the archive "good" is a copy of the archive "bad"
    And the archive "good" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: top
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    When I PUT "/packs/top" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations/0/pointer" is "pack.yaml#/overrides/0"
    When I GET "/packs/top"
    Then the response status is 404
    When I PUT "/packs/top" with the archive "good"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"


  Scenario: An overrides entry with no version, the old settlement shape, is refused at registration as a schema violation (ADR-0095 decisions 2 and 6)
    The refusal table's malformed-entry row (design sections 3 and 4): an entry that carries both replaces and member,
    or no version, is refused by the descriptor schema, so the registration answers 422 validation_failed at
    pack.yaml at the entry, and nothing is written. The passing twin, in the same scenario, is the well-formed entry.
    Given registration is switched on
    And the pack "base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: base-pack
      """
    And the pack "base" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of base
      intent: D of base
      enforcement: required
      """
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: top
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        member: 01M4P01D5TWB5FKZGNNQG3943R
      """
    And the archive "bad" holds the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of top
      intent: D of top
      enforcement: required
      """
    And the archive "good" is a copy of the archive "bad"
    And the archive "good" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: top
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        replaces: 01M4P01D5TWB5FKZGNNQG3943R
        version: 1.0.0
      """
    When I PUT "/packs/top" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations/0/pointer" is "pack.yaml#/overrides/0"
    When I GET "/packs/top"
    Then the response status is 404
    When I PUT "/packs/top" with the archive "good"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"

  Scenario: A stored pack whose pack.yaml predates schema_version 2.0 refuses the closures that hold it, naming the remedy, which then works (ADR-0095 decision 9)
    Design section 14.4 (DC-12, DC-24): acme was registered, and its stored pack.yaml is then rewritten behind the
    service's back to the old schema_version "1.0", as a stored pack is after the upgrade. A read of an activation
    whose closure holds acme answers 500 pack_unreadable, and the detail names the remedy. Registering acme's 2.0
    release at a newer pack_version over it is accepted (the replace reads the stored identity raw), and the same read
    then answers 200.
    Given registration is switched on
    And the archive "v1" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: acme
      """
    And the archive "v1" holds the file "directives/A.directive.yaml":
      """
      schema_version: '1.0'
      id: A
      title: A
      intent: A
      enforcement: required
      """
    And the archive "v2" is a copy of the archive "v1"
    And the archive "v2" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.1.0
      parent_pack: null
      name: acme
      """
    When I PUT "/packs/acme" with the archive "v1"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "acme"}], "selected": {"directive": ["A"]}}
      """
    Then the response status is 201
    Given the stored pack "acme" has the file "pack.yaml":
      """
      schema_version: "1.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: acme
      """
    When I GET "/activations/a-1/artifacts"
    Then the response status is 500
    And the problem code is "pack_unreadable"
    And the field at "/detail" contains "pack.yaml of acme declares schema_version 1.0; this service reads 2.0 (ADR-0095). Register this pack's schema_version 2.0 release, at a newer pack_version, or remove the pack."
    When I PUT "/packs/acme" with the archive "v2"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items/0/packId" is "acme"
