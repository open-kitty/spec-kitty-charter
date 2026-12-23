# PR B of layer-merge-and-effective-reads, contract B (IC-08; WP22, T113): the layer merge as the effective reads
# answer it. Written red first and committed with a WIP tag (decision DM-01M6RN6GC7PJS8BGHMAYM4JSSW); WP25 bound the glue,
# recorded the red assertion failure (every step bound, a wrong status or body) and removed the tag.
# Every When asserts 200 (or the refusal) and a non-empty answer, and every absence is read beside a positive control in
# the same answer. The fixture packs are authored inline, per rule (plan.md, Fixtures).
#
# Scenarios: US3 AS1 (a replacement, with its bare-redefinition and unrelated-holder twins), the A1 union, US6 AS1
# (the #357 settlement), US6 AS2, and the refusal of a replacement the mutability level forbids (500
# override_not_permitted, ADR-0063 D3, C21; #639, operator rulings D2 and Q-B). ADR-0095 (design section 3) restated
# them without levels: the copy in force is the one of the holder that builds on every other holder.
#
# Steps these scenarios add to the vocabulary of README.md (WP25 binds them in EffectiveReadSteps):
# - `When I GET "<path>" with If-None-Match the remembered header "ETag"` sends the `ETag` last remembered with
#   `When I remember the header "ETag"` as `If-None-Match`; `When I follow the link "<relation>" with If-None-Match
#   the remembered header "ETag"` does the same for a followed link.
# - `When I GET "<path>" with the remembered cursor` appends `pageCursor=<value>` (with `?` or `&`) where the value is
#   the field last remembered with `When I remember the field "/pageInfo/nextPageCursor" of the response body`.
# - `Then the field at "<pointer>" is "<text>"` and `... holds exactly the ids:` are the existing steps: an item of the
#   list is read as `<kind>:<artifactId>`, in the answer's order (kind, then id in code-point order).

@contract @activations
Feature: The layer merge decides which version of an artifact the effective reads answer
  The activation's closure is merged per artifact (ADR-0059 D3, ADR-0095): the copy of the holder that builds on every
  other holder is in force and replaces the others whole, once each holder names the copies it replaces with a
  replacement entry. Holders none of which builds on the others contest the artifact, and only a settlement from a pack
  that builds on all of them settles it (#357, design section 3). The effective list answers the copy in force with its
  provenance (packId, FR-013). A replacement the replaced copy's mutability level forbids refuses the read (ADR-0063 D3,
  C21).

  Scenario: US3 AS1 - a directive replaced by a pack that builds on its holder is listed once, with the replacer's provenance
    US3 AS1, FR-013; design section 3 step 1 (a1) and section 8 row 1: core holds D and X; proj depends on core, holds
    its own D and names core's copy in a replacement entry. proj builds on every other holder, so its copy of D is in
    force whole (ADR-0059 D3) and D appears once with packId proj. X, which nothing replaces, is the control: it keeps
    core's provenance in the same answer.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      """
    And the pack "core" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D at built-in
      intent: D at built-in
      enforcement: required
      """
    And the pack "core" with the file "directives/X.directive.yaml":
      """
      schema_version: '1.0'
      id: X
      title: X
      intent: X
      enforcement: required
      """
    And the pack "proj" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: proj-pack
      pack_level: project
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
          range: '>=1.0'
      overrides:
        - artifact: directive:D
          replaces: 01M4P01D5TWB5FKZGNNQG3943R
          version: 1.0.0
      """
    And the pack "proj" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D at project
      intent: D at project
      enforcement: required
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "core"}, {"packId": "proj"}], "selected": {"directive": ["D", "X"]}}
      """
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:D
      directive:X
      """
    And the field at "/items/0/packId" is "proj"
    And the field at "/items/0/state" is "active"
    And the field at "/items/0/reason" is "selected"
    And the field at "/items/1/packId" is "core"
    And the field at "/summary/active" is 2

  Scenario: US3 AS1, the bare-redefinition twin - a pack that builds on the holder and redefines its directive without a replacement entry is refused
    Design section 3 step 1 (a1), the refusal table's bare redefinition, and section 8 row 2: the same packs, but proj
    declares no replacement entry. A holder that builds on another holder must name each copy it directly replaces, so
    the activation is refused 422 pack_sibling_conflict, naming proj, the redefining holder, then core, the replaced
    one; the detail names the entry to declare. Nothing is stored. The passing twin is the scenario above.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      """
    And the pack "core" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D at built-in
      intent: D at built-in
      enforcement: required
      """
    And the pack "core" with the file "directives/X.directive.yaml":
      """
      schema_version: '1.0'
      id: X
      title: X
      intent: X
      enforcement: required
      """
    And the pack "proj" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: proj-pack
      pack_level: project
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
          range: '>=1.0'
      """
    And the pack "proj" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D at project
      intent: D at project
      enforcement: required
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "core"}, {"packId": "proj"}], "selected": {"directive": ["D", "X"]}}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "pack `proj-pack` (01M4P01D5TWB5FKZGNNQG3943S) redefines the artifact `directive:D` of pack `core-pack` (01M4P01D5TWB5FKZGNNQG3943R), a pack it builds on, without a replacement entry; declare an overrides entry {artifact: directive:D, replaces: 01M4P01D5TWB5FKZGNNQG3943R, version: 1.0.0} to replace it"
    And the field at "/packs/0/packId" is "proj"
    And the field at "/packs/1/packId" is "core"
    When I GET "/activations/a-1"
    Then the response status is 404

  Scenario: US3 AS1, the unrelated-holder twin - two holders neither of which builds on the other contest the directive, whatever their labels
    Design section 3 steps 3 and 5 (no counting settler) and section 8 rows 3 and 4: proj holds its own D but does not
    depend on core. Neither holder builds on the other, so they contest D; their pack_level labels (built-in and
    project) order nothing. The activation is refused 422 pack_sibling_conflict, naming the contestants, and the detail
    says to declare depends_on between them or to settle the contest from a pack that builds on both. The passing twin
    is the scenario that replaces D.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      """
    And the pack "core" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D at built-in
      intent: D at built-in
      enforcement: required
      """
    And the pack "core" with the file "directives/X.directive.yaml":
      """
      schema_version: '1.0'
      id: X
      title: X
      intent: X
      enforcement: required
      """
    And the pack "proj" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: proj-pack
      pack_level: project
      """
    And the pack "proj" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D at project
      intent: D at project
      enforcement: required
      """
    When I PUT "/activations/a-1" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "core"}, {"packId": "proj"}], "selected": {"directive": ["D", "X"]}}
      """
    Then the response status is 422
    And the problem code is "pack_sibling_conflict"
    And the field "detail" of the response body is "packs `core-pack` (01M4P01D5TWB5FKZGNNQG3943R) and `proj-pack` (01M4P01D5TWB5FKZGNNQG3943S) both hold the artifact `directive:D`, and none builds on the others; no settlement counts for it; declare depends_on between them, or settle the contest from a pack that builds on all of them and holds no copy"
    And the field at "/packs/0/packId" is "proj"
    And the field at "/packs/1/packId" is "core"
    When I GET "/activations/a-1"
    Then the response status is 404

  Scenario: A1 - the requirement of a preset id is the union of every governing copy in the closure
    A1, FR-014, FR-028; design section 6 (DC-2 (b), DC-7): core's governing preset requires D1, and house, which
    depends on core, holds its own copy of the preset id, requiring D2, and names core's copy in a preset replacement
    entry. The replacement replaces the selection only: both D1 and D2 are required and in force with no selection at
    all. D3, which no copy requires, is the control: it is not in force, and the same read says why.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      """
    And the pack "core" with the file "directives/D1.directive.yaml":
      """
      schema_version: '1.0'
      id: D1
      title: D1
      intent: D1
      enforcement: required
      """
    And the pack "core" with the file "directives/D2.directive.yaml":
      """
      schema_version: '1.0'
      id: D2
      title: D2
      intent: D2
      enforcement: required
      """
    And the pack "core" with the file "directives/D3.directive.yaml":
      """
      schema_version: '1.0'
      id: D3
      title: D3
      intent: D3
      enforcement: required
      """
    And the pack "core" with the file "presets/governing.yaml":
      """
      schema_version: '1.0'
      id: governing
      description: The governing preset.
      activated_directives:
        - id: D1
          must_have: true
      """
    And the pack "house" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
          range: '>=1.0'
      overrides:
        - preset: governing
          replaces: 01M4P01D5TWB5FKZGNNQG3943R
          version: 1.0.0
      """
    And the pack "house" with the file "presets/governing.yaml":
      """
      schema_version: '1.0'
      id: governing
      description: The governing preset.
      activated_directives:
        - id: D2
          must_have: true
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "core"}, {"packId": "house"}]}
      """
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:D1
      directive:D2
      """
    And the field at "/items/0/required" is true
    And the field at "/items/0/reason" is "required"
    And the field at "/items/1/required" is true
    And the field at "/items/1/reason" is "required"
    When I GET "/activations/a-1/artifacts?kind=directive&state=inactive"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:D3
      """
    And the field at "/items/0/required" is false
    And the field at "/items/0/reason" is "not_selected"

  Scenario: A1 - the union floor holds in the writes: registering the replacing copy removes no must-have item, and a deny of the earlier copy's item is 409
    A1, FR-014, FR-027, decision 01M6YKZRM7VF19A57E40D59N81; design section 6 (DC-2 (b), DC-7): core's governing preset
    requires D1, and house's copy of the same id, once registered with its preset replacement entry naming core's copy,
    requires D2. The floor is the union (D1 and D2), so the registration reports D2 added and D1 not removed, and a deny
    of D1 is refused as the effective read keeps D1 required: 409 artifact_required naming the pack of the copy house's
    replaced.
    Given registration is switched on
    And the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      """
    And the pack "core" with the file "directives/D1.directive.yaml":
      """
      schema_version: '1.0'
      id: D1
      title: D1
      intent: D1
      enforcement: required
      """
    And the pack "core" with the file "directives/D2.directive.yaml":
      """
      schema_version: '1.0'
      id: D2
      title: D2
      intent: D2
      enforcement: required
      """
    And the pack "core" with the file "presets/governing.yaml":
      """
      schema_version: '1.0'
      id: governing
      description: The governing preset.
      activated_directives:
        - id: D1
          must_have: true
      """
    And the archive "house-v1" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: house-pack
      pack_level: org
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
          range: '>=1.0'
      """
    And the archive "house-v2" is a copy of the archive "house-v1"
    And the archive "house-v2" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.1.0
      parent_pack: null
      name: house-pack
      pack_level: org
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
          range: '>=1.0'
      overrides:
        - preset: governing
          replaces: 01M4P01D5TWB5FKZGNNQG3943R
          version: 1.0.0
      """
    And the archive "house-v2" holds the file "presets/governing.yaml":
      """
      schema_version: '1.0'
      id: governing
      description: The governing preset.
      activated_directives:
        - id: D2
          must_have: true
      """
    When I PUT "/packs/house" with the archive "house-v1"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    When I PUT "/packs/house" with the archive "house-v2"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    And the field at "/result/notices/floorAdded/0/artifactId" is "D2"
    And the field at "/result/notices/floorAdded" holds exactly 1 item(s)
    And the field at "/result/notices/floorRemoved" holds exactly 0 item(s)
    Given the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "core"}, {"packId": "house"}]}
      """
    When I PUT "/activations/a-1/exclusions/directive/D1" with the stored ETag and the body:
      """
      {}
      """
    Then the response status is 409
    And the problem code is "artifact_required"
    And the field at "/requiredBy/0/packId" is "core"
    When I GET "/activations/a-1"
    Then the field at "/revision" is the stored revision

  Scenario: A1 - a parent_pack child's copy of a preset replaces its parent's selection, and the parent's must-have items stay required
    Design section 6 (DC-2 (b), ruling B, DC-7) and section 8's parent_pack row: "aaa-child" extends "zzz-parent" over
    parent_pack, both hold the preset "team", and the child names the parent's copy in a preset replacement entry. The
    floor is the union of every governing copy, so decision 01M6ZCXAJ9MTTF9XJSR89F3NYG's relaxation is gone: CHILD_ONLY
    and PARENT_ONLY are both required and in force with no selection. CHILD_EXTRA, which no copy requires, is the
    control in the same pack: it is inactive with not_selected.
    Given the pack "zzz-parent" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: parent-pack
      pack_level: org
      """
    And the pack "zzz-parent" with the file "directives/PARENT_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: PARENT_ONLY
      title: The parent's directive
      intent: Do the parent's thing
      enforcement: required
      """
    And the pack "zzz-parent" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The parent's copy.
      activated_directives:
        - id: PARENT_ONLY
          must_have: true
      """
    And the pack "aaa-child" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943V
      pack_version: 1.0.0
      parent_pack: 01M4P01D5TWB5FKZGNNQG3943T
      name: child-pack
      pack_level: org
      overrides:
        - preset: team
          replaces: 01M4P01D5TWB5FKZGNNQG3943T
          version: 1.0.0
      """
    And the pack "aaa-child" with the file "directives/CHILD_EXTRA.directive.yaml":
      """
      schema_version: '1.0'
      id: CHILD_EXTRA
      title: The child's other directive
      intent: Do the child's other thing
      enforcement: required
      """
    And the pack "aaa-child" with the file "directives/CHILD_ONLY.directive.yaml":
      """
      schema_version: '1.0'
      id: CHILD_ONLY
      title: The child's directive
      intent: Do the child's thing
      enforcement: required
      """
    And the pack "aaa-child" with the file "presets/team.yaml":
      """
      schema_version: '1.0'
      id: team
      description: The child's copy.
      activated_directives:
        - id: CHILD_ONLY
          must_have: true
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "aaa-child"}]}
      """
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:CHILD_ONLY
      directive:PARENT_ONLY
      """
    And the field at "/items/0/required" is true
    And the field at "/items/1/required" is true
    When I GET "/activations/a-1/artifacts?kind=directive&state=inactive"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:CHILD_EXTRA
      """
    And the field at "/items/0/required" is false
    And the field at "/items/0/reason" is "not_selected"

  Scenario: US6 AS1 - a settlement from a pack that builds on both contestants puts the named member's version in force (#357)
    US6 AS1, #357; design section 3 step 5 (a5): a and b both hold D and neither builds on the other, so they contest
    it. x depends on both, holds no copy and declares overrides: [{artifact: directive:D, member: <b>, version}]. Its
    settlement counts, so b's D is in force and no pack_sibling_conflict is raised. A1, which only a holds, is the
    control: it keeps a's provenance in the same answer.
    Given the pack "a" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: a-pack
      pack_level: org
      """
    And the pack "a" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of a
      intent: D of a
      enforcement: required
      """
    And the pack "a" with the file "directives/A1.directive.yaml":
      """
      schema_version: '1.0'
      id: A1
      title: A1
      intent: A1
      enforcement: required
      """
    And the pack "b" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: b-pack
      pack_level: org
      """
    And the pack "b" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of b
      intent: D of b
      enforcement: required
      """
    And the pack "x" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: x-pack
      pack_level: org
      depends_on:
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
        range: '>=1.0'
      - pack_id: 01M4P01D5TWB5FKZGNNQG3943S
        range: '>=1.0'
      overrides:
      - artifact: directive:D
        member: 01M4P01D5TWB5FKZGNNQG3943S
        version: 1.0.0
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "a"}, {"packId": "b"}, {"packId": "x"}], "selected": {"directive": ["A1", "D"]}}
      """
    When I GET "/activations/a-1/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:A1
      directive:D
      """
    And the field at "/items/0/packId" is "a"
    And the field at "/items/1/packId" is "b"

  Scenario: US6 AS2 - the same conflict without a settlement is refused, and an activation that avoids it still answers
    US6 AS2; design section 3 step 5, no counting settler: the same two contestants with no settling pack. A read of an activation whose closure holds both
    refuses 500 with the composition code pack_sibling_conflict (the read never answers part of a conflict). The
    control is an activation of the pack a alone, whose closure composes: it answers 200 with its directive.
    The conflicting activation is stored past the API, as a pack change after the write would leave it.
    Given the pack "a" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: a-pack
      pack_level: org
      """
    And the pack "a" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of a
      intent: D of a
      enforcement: required
      """
    And the pack "a" with the file "directives/A1.directive.yaml":
      """
      schema_version: '1.0'
      id: A1
      title: A1
      intent: A1
      enforcement: required
      """
    And the pack "b" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: b-pack
      pack_level: org
      """
    And the pack "b" with the file "directives/D.directive.yaml":
      """
      schema_version: '1.0'
      id: D
      title: D of b
      intent: D of b
      enforcement: required
      """
    And the activation "a-2" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "a"}], "selected": {"directive": ["A1"]}}
      """
    And the stored file of the activation "a-1" holds:
      """
      {"packs":[{"packId":"a"},{"packId":"b"}],"schemaVersion":2,"selected":{"directive":["D"]}}
      """
    When I GET "/activations/a-1/artifacts"
    Then the response status is 500
    And the problem code is "pack_sibling_conflict"
    And the field at "/detail" contains "directive:D"
    And the response has no "Charter-Source-Fingerprint" header
    When I GET "/activations/a-1/skipped"
    Then the response status is 500
    And the problem code is "pack_sibling_conflict"
    When I GET "/activations/a-2/artifacts?state=active"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:A1
      """

  Scenario: A replacement the replaced artifact's mutability level forbids is 500 override_not_permitted, and one of an open artifact is served
    FR-011, ADR-0063 D3, C21; design section 3 "Integrity" and the refusal table's override_not_permitted row: core locks
    LK and leaves OP open. proj depends on core and replaces LK with a replacement entry, which a locked artifact does
    not allow along the closure without proj, so the read of an activation over core and proj refuses 500
    override_not_permitted, naming the artifact, both packs and the mutability level. proj-ok depends on core and
    replaces the open OP: the control, an activation over core and proj-ok, answers 200 and lists OP with proj-ok's
    provenance in the same scenario, beside LK, which core's lock keeps in force whatever the activation selects. Both
    refused and served activations are stored past the API.
    Given the pack "core" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943R
      pack_version: 1.0.0
      parent_pack: null
      name: core-pack
      pack_level: built-in
      mutability_policy: policy.yaml
      """
    And the pack "core" with the file "policy.yaml":
      """
      schema_version: 1
      artifacts:
        directive:LK: locked
      """
    And the pack "core" with the file "directives/LK.directive.yaml":
      """
      schema_version: '1.0'
      id: LK
      title: LK
      intent: LK
      enforcement: required
      """
    And the pack "core" with the file "directives/OP.directive.yaml":
      """
      schema_version: '1.0'
      id: OP
      title: OP
      intent: OP
      enforcement: required
      """
    And the pack "proj" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943S
      pack_version: 1.0.0
      parent_pack: null
      name: proj-pack
      pack_level: project
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
          range: '>=1.0'
      overrides:
        - artifact: directive:LK
          replaces: 01M4P01D5TWB5FKZGNNQG3943R
          version: 1.0.0
      """
    And the pack "proj" with the file "directives/LK.directive.yaml":
      """
      schema_version: '1.0'
      id: LK
      title: LK replaced
      intent: LK replaced
      enforcement: required
      """
    And the pack "proj-ok" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M4P01D5TWB5FKZGNNQG3943T
      pack_version: 1.0.0
      parent_pack: null
      name: proj-ok-pack
      pack_level: project
      depends_on:
        - pack_id: 01M4P01D5TWB5FKZGNNQG3943R
          range: '>=1.0'
      overrides:
        - artifact: directive:OP
          replaces: 01M4P01D5TWB5FKZGNNQG3943R
          version: 1.0.0
      """
    And the pack "proj-ok" with the file "directives/OP.directive.yaml":
      """
      schema_version: '1.0'
      id: OP
      title: OP replaced
      intent: OP replaced
      enforcement: required
      """
    And the stored file of the activation "a-1" holds:
      """
      {"packs":[{"packId":"core"},{"packId":"proj"}],"schemaVersion":2,"selected":{"directive":["LK"]}}
      """
    And the stored file of the activation "a-2" holds:
      """
      {"packs":[{"packId":"core"},{"packId":"proj-ok"}],"schemaVersion":2,"selected":{"directive":["OP"]}}
      """
    When I GET "/activations/a-1/artifacts"
    Then the response status is 500
    And the problem code is "override_not_permitted"
    And the field at "/detail" contains "directive:LK"
    And the field at "/detail" contains "proj-pack"
    And the field at "/detail" contains "core-pack"
    And the field at "/detail" contains "locked"
    And the field at "/packs/0/name" is "proj-pack"
    And the field at "/packs/1/name" is "core-pack"
    When I GET "/activations/a-1/skipped"
    Then the response status is 500
    And the problem code is "override_not_permitted"
    When I GET "/activations/a-2/artifacts?kind=directive&state=active"
    Then the response status is 200
    And the field at "/items" holds exactly the ids:
      """
      directive:LK
      directive:OP
      """
    And the field at "/items/0/reason" is "locked"
    And the field at "/items/0/packId" is "core"
    And the field at "/items/1/packId" is "proj-ok"
