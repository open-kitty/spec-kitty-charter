@contract
Feature: A lifecycle transition's actions are served on every edge of the resolved definition
  ADR-0096 decisions 1 to 5 (ADR-0050 decision 15, ADR-0053 decision 17). A lifecycle transition may carry
  on_transition, an ordered list of actions: an executor_action from the contract's closed list (first land), or a run
  of a pack code asset with an executable block. The resolved mission-type read serves them, in order, on every edge the
  transition expands to, each with its source; every other edge serves an empty list. A run links its asset's read. The
  read's ETag covers the actions. Charter performs nothing: the executor does.

  Background:
    Given the pack "act-base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC10
      pack_version: 1.0.0
      parent_pack: null
      name: act-base
      """
    And the pack "act-base" with the file "assets/notify.py.asset.yaml":
      """
      id: notify
      mime: text/x-python
      path: notify.py
      title: Notify the reviewers
      executable:
        runtime: python
        entry: notify.py
      """
    And the pack "act-base" with the file "assets/notify.py":
      """
      print("notified")
      """
    And the pack "act-base" with the file "event_registries/flow.event-registry.yaml":
      """
      schema_version: '1.0'
      id: flow
      title: Flow events
      entries:
      - namespace: com.acme.flow
        type: landed.v1
        name: Landed
      - namespace: com.acme.flow
        type: canceled.v1
        name: Canceled
      """
    And the pack "act-base" with the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: approved
        title: Approved
      - id: done
        title: Done
        terminal: true
      - id: canceled
        title: Canceled
        terminal: true
      transitions:
      - from: planned
        to: approved
        event: approve
      - from: approved
        to: done
        event: land
        on_transition:
        - executor_action: land
          config:
            strategy: squash
        - run:
            asset: asset:notify
        - emit: com.acme.flow.landed.v1
      - from: '*'
        to: canceled
        event: cancel
        on_transition:
        - run:
            asset: asset:notify
            config:
              reason: canceled
        - emit:
            namespace: com.acme.flow
            type: canceled.v1
      """
    And the pack "act-base" with the file "missions/act/act.mission-type.yaml":
      """
      schema_version: "1.0"
      id: act
      title: Act
      description: A flow whose landing is the executor's action
      work_package_lifecycle:
        lifecycle: wp
      steps:
        - id: work
          title: Work
      """
    And the pack "act-base" with the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:act/work
        kind: action
        label: work
      edges:
      - source: mission_type:act
        target: action:act/work
        relation: requires
      """
    And the activation "a-1" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "act-base"}], "selected": {"mission_type": ["act"]}}
      """

  Scenario: The pack read serves approved -> done's land and run, in order, and no action on another edge
    When I GET "/packs/act-base/artifacts/mission_type/act"
    Then the response status is 200
    And the field at "/missionType/workPackageLifecycle/transitions/0/from" is "planned"
    And the field at "/missionType/workPackageLifecycle/transitions/0/actions" holds exactly 0 items
    And the field at "/missionType/workPackageLifecycle/transitions/1/from" is "approved"
    And the field at "/missionType/workPackageLifecycle/transitions/1/to" is "done"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions" holds exactly 3 items
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/0/kind" is "executor_action"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/0/executorAction" is "land"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/0/config" contains "squash"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/0/source/kind" is "lifecycle"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/0/source/pack" is "act-base"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/0/source/id" is "wp"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/1/kind" is "run"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/1/asset/pack" is "act-base"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/1/asset/id" is "notify"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/1/_links/artifact/href" contains "/packs/act-base/artifacts/asset/notify"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/2/kind" is "emit"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/2/event/namespace" is "com.acme.flow"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/2/event/type" is "landed.v1"

  Scenario: An emit written as the tuple is served as written, and one written joined is served as its registry entry
    The joined identifier com.acme.flow.landed.v1 is split by the entry it resolves to, never by its spelling
    (Operator, 25 December 2026); the file keeps the form its author wrote.
    When I GET "/activations/a-1/artifacts/mission_type/act"
    Then the response status is 200
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/2/event/namespace" is "com.acme.flow"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/2/event/type" is "landed.v1"
    And the field at "/missionType/workPackageLifecycle/transitions/2/actions/1/kind" is "emit"
    And the field at "/missionType/workPackageLifecycle/transitions/2/actions/1/event/namespace" is "com.acme.flow"
    And the field at "/missionType/workPackageLifecycle/transitions/2/actions/1/event/type" is "canceled.v1"

  Scenario: A run and a guard are linked only while the pack they name holds the copy of the asset in force
    act-over replaces act-base's notify with a copy no lifecycle was judged against, so the effective read of the id
    answers that copy: the action and the guard still name act-base's asset, and link nothing. act-base also runs two
    assets of act-lib, a dependency whose configured id differs from its name; act-over replaces one of them.
    Given the pack "lib-dir" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC50
      pack_version: 1.0.0
      parent_pack: null
      name: act-lib
      """
    And the pack "lib-dir" with the file "assets/kept.py.asset.yaml":
      """
      id: kept
      mime: text/x-python
      path: kept.py
      executable:
        runtime: python
        entry: kept.py
      """
    And the pack "lib-dir" with the file "assets/kept.py":
      """
      print("kept")
      """
    And the pack "lib-dir" with the file "assets/swept.py.asset.yaml":
      """
      id: swept
      mime: text/x-python
      path: swept.py
      executable:
        runtime: python
        entry: swept.py
      """
    And the pack "lib-dir" with the file "assets/swept.py":
      """
      print("swept")
      """
    And the pack "act-base" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC10
      pack_version: 1.0.0
      parent_pack: null
      name: act-base
      depends_on:
        - pack_id: 01M6ZRYK00000000000000AC50
          range: '>=1.0'
      """
    And the pack "act-base" with the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: approved
        title: Approved
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: approved
        event: approve
      - from: approved
        to: done
        event: land
        on_transition:
        - executor_action: land
        - run:
            asset: asset:notify
        - run:
            asset: act-lib::asset:kept
        - run:
            asset: act-lib::asset:swept
      """
    Given the pack "act-base" with the file "guards/notified.guard.yaml":
      """
      schema_version: '1.0'
      id: notified
      title: The reviewers are notified
      interface: guard/1
      implemented_by: asset:notify
      """
    And the pack "act-base" with the file "missions/act/act.mission-type.yaml":
      """
      schema_version: "1.0"
      id: act
      title: Act
      description: A flow whose landing is the executor's action
      work_package_lifecycle:
        lifecycle: wp
        add_guards:
          - transition: {from: approved, to: done}
            guard:
              - ref: notified
      steps:
        - id: work
          title: Work
      """
    And the pack "act-over" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC40
      pack_version: 1.0.0
      parent_pack: null
      name: act-over
      depends_on:
        - pack_id: 01M6ZRYK00000000000000AC10
          range: '>=1.0'
        - pack_id: 01M6ZRYK00000000000000AC50
          range: '>=1.0'
      overrides:
        - artifact: asset:notify
          replaces: 01M6ZRYK00000000000000AC10
          version: 1.0.0
        - artifact: asset:swept
          replaces: 01M6ZRYK00000000000000AC50
          version: 1.0.0
      """
    And the pack "act-over" with the file "assets/swept.py.asset.yaml":
      """
      id: swept
      mime: text/x-python
      path: swept.py
      """
    And the pack "act-over" with the file "assets/swept.py":
      """
      print("replaced")
      """
    And the pack "act-over" with the file "assets/notify.py.asset.yaml":
      """
      id: notify
      mime: text/x-python
      path: notify.py
      """
    And the pack "act-over" with the file "assets/notify.py":
      """
      print("replaced")
      """
    And the activation "a-2" holds:
      """
      {"schemaVersion": 2, "packs": [{"packId": "act-base"}, {"packId": "act-over"}], "selected": {"mission_type": ["act"]}}
      """
    When I GET "/activations/a-1/artifacts/mission_type/act"
    Then the field at "/missionType/workPackageLifecycle/transitions/1/actions/1/_links/effective-artifact/href" ends with "/activations/a-1/artifacts/asset/notify"
    And the field at "/missionType/guards/0/_links/effective-artifact/href" ends with "/activations/a-1/artifacts/asset/notify"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/2/_links/effective-artifact/href" ends with "/activations/a-1/artifacts/asset/kept"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/3/_links/effective-artifact/href" ends with "/activations/a-1/artifacts/asset/swept"
    When I GET "/activations/a-2/artifacts/mission_type/act"
    Then the response status is 200
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/1/asset/pack" is "act-base"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/1/_links/effective-artifact" is absent
    And the field at "/missionType/guards/0/id" is "notified"
    And the field at "/missionType/guards/0/_links/effective-artifact" is absent
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/2/_links/effective-artifact/href" ends with "/activations/a-2/artifacts/asset/kept"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/3/asset/pack" is "act-lib"
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/3/_links/effective-artifact" is absent

  Scenario: A "*" transition carries its action onto every edge it expands to
    When I GET "/activations/a-1/artifacts/mission_type/act"
    Then the response status is 200
    And the field at "/missionType/workPackageLifecycle/transitions/2/from" is "planned"
    And the field at "/missionType/workPackageLifecycle/transitions/2/to" is "canceled"
    And the field at "/missionType/workPackageLifecycle/transitions/2/actions/0/kind" is "run"
    And the field at "/missionType/workPackageLifecycle/transitions/2/actions/0/config" contains "canceled"
    And the field at "/missionType/workPackageLifecycle/transitions/3/from" is "approved"
    And the field at "/missionType/workPackageLifecycle/transitions/3/to" is "canceled"
    And the field at "/missionType/workPackageLifecycle/transitions/3/actions/0/kind" is "run"

  Scenario: The read's ETag covers the actions: unchanged it answers 304, a changed action answers a new tag
    When I GET "/activations/a-1/artifacts/mission_type/act"
    Then the response status is 200
    And I remember the header "ETag"
    When I GET "/activations/a-1/artifacts/mission_type/act" with If-None-Match the remembered header "ETag"
    Then the response status is 304
    Given the pack "act-base" with the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: approved
        title: Approved
      - id: done
        title: Done
        terminal: true
      - id: canceled
        title: Canceled
        terminal: true
      transitions:
      - from: planned
        to: approved
        event: approve
      - from: approved
        to: done
        event: land
        on_transition:
        - executor_action: land
          config:
            strategy: rebase
        - run:
            asset: asset:notify
      - from: '*'
        to: canceled
        event: cancel
        on_transition:
        - run:
            asset: asset:notify
            config:
              reason: canceled
      """
    When I GET "/activations/a-1/artifacts/mission_type/act" with If-None-Match the remembered header "ETag"
    Then the response status is 200
    And the response header "ETag" differs from the remembered header
    And the field at "/missionType/workPackageLifecycle/transitions/1/actions/0/config" contains "rebase"

  @registration
  Scenario: A registration refuses a landing into a state that excludes incorporation, and stores nothing (ADR-0099)
    Given registration is switched on
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC9B
      pack_version: 1.0.0
      parent_pack: null
      name: act-bad
      """
    And the archive "bad" holds the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
        incorporation: excluded
      transitions:
      - from: planned
        to: done
        on_transition:
        - executor_action: land
      """
    When I PUT "/packs/act-bad" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/violations/0/code" is "artifact_schema_error"
    And the field at "/problem/violations/0/detail" contains "excludes incorporation"
    When I GET "/packs/act-bad"
    Then the response status is 404

  @registration
  Scenario Outline: A registration refuses <case>, and stores nothing
    Given registration is switched on
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC2B
      pack_version: 1.0.0
      parent_pack: null
      name: act-bad
      """
    And the archive "bad" holds the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: done
        on_transition:
        - <action>
      """
    When I PUT "/packs/act-bad" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/violations/0/code" is "<code>"
    And the field at "/problem/violations/0/detail" contains "<detail>"
    When I GET "/packs/act-bad"
    Then the response status is 404

    Examples:
      | case                                          | action                          | code                       | detail                   |
      | an executor action the contract does not list | executor_action: deploy         | executor_action_undeclared | executor_action          |
      | a run of an asset the pack does not hold      | {run: {asset: 'asset:missing'}} | artifact_schema_error      | runs asset:missing       |

  @registration
  Scenario: A registration refuses a guard and a run that name an asset a dependency does not hold, and stores nothing
    Given registration is switched on
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC5B
      pack_version: 1.0.0
      parent_pack: null
      name: act-miss
      depends_on:
        - pack_id: 01M6ZRYK00000000000000AC10
          range: '>=1.0'
      """
    And the archive "bad" holds the file "guards/checked.guard.yaml":
      """
      schema_version: '1.0'
      id: checked
      title: Checked
      interface: guard/1
      implemented_by: act-base::asset:missing
      """
    And the archive "bad" holds the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: done
        on_transition:
        - run:
            asset: act-base::asset:missing
      """
    When I PUT "/packs/act-miss" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "pack_reference_artifact_missing"
    And the field at "/problem/violations" holds exactly 2 item(s)
    And the field at "/problem/violations/0/detail" contains "guard 'checked' implemented_by"
    And the field at "/problem/violations/1/detail" contains "transition planned -> done run"
    When I GET "/packs/act-miss"
    Then the response status is 404

  @registration
  Scenario: A registration refuses a run or a move that does not fit a dependency's asset or lifecycle
    Given registration is switched on
    And the pack "act-base" with the file "assets/plain.py.asset.yaml":
      """
      id: plain
      mime: text/x-python
      path: plain.py
      """
    And the pack "act-base" with the file "assets/plain.py":
      """
      print("plain")
      """
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC6B
      pack_version: 1.0.0
      parent_pack: null
      name: act-plain
      depends_on:
        - pack_id: 01M6ZRYK00000000000000AC10
          range: '>=1.0'
      """
    And the archive "bad" holds the file "lifecycles/uses.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: uses
      title: Uses another pack's asset
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: done
        on_transition:
        - run:
            asset: act-base::asset:plain
      """
    When I PUT "/packs/act-plain" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations/0/code" is "artifact_schema_error"
    And the field at "/problem/violations/0/pointer" is "lifecycles/uses.lifecycle.yaml"
    When I GET "/packs/act-plain"
    Then the response status is 404
    Given the archive "drift" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC8B
      pack_version: 1.0.0
      parent_pack: null
      name: act-drift
      depends_on:
        - pack_id: 01M6ZRYK00000000000000AC10
          range: '>=1.0'
      """
    And the archive "drift" holds the file "missions/drift/drift.mission-type.yaml":
      """
      schema_version: "1.0"
      id: drift
      title: Drift
      description: A step moving over an edge the dependency's lifecycle lacks
      work_package_lifecycle:
        lifecycle: act-base::lifecycle:wp
      steps:
        - id: go
          title: Go
          work_package_moves:
          - transition: {from: planned, to: done}
      """
    And the archive "drift" holds the file "mission_type.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes:
      - urn: action:drift/go
        kind: action
        label: go
      edges:
      - source: mission_type:drift
        target: action:drift/go
        relation: requires
      """
    When I PUT "/packs/act-drift" with the archive "drift"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations/0/code" is "artifact_schema_error"
    And the field at "/problem/violations/0/detail" contains "planned -> done"

  Scenario: An activation that proposes such a run is refused 422, and one that already stores it reads 500
    Given the pack "act-base" with the file "assets/plain.py.asset.yaml":
      """
      id: plain
      mime: text/x-python
      path: plain.py
      """
    And the pack "act-base" with the file "assets/plain.py":
      """
      print("plain")
      """
    And the pack "act-plain" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC7B
      pack_version: 1.0.0
      parent_pack: null
      name: act-plain
      depends_on:
        - pack_id: 01M6ZRYK00000000000000AC10
          range: '>=1.0'
      """
    And the pack "act-plain" with the file "lifecycles/uses.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: uses
      title: Uses another pack's asset
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: done
        on_transition:
        - run:
            asset: act-base::asset:plain
      """
    When I PUT "/activations/a-3" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "act-base"}, {"packId": "act-plain"}], "selected": {"mission_type": ["act"]}}
      """
    Then the response status is 422
    And the problem code is "validation_failed"
    And the field at "/violations/0/code" is "artifact_schema_error"
    Given the stored file of the activation "a-3" holds:
      """
      {"packs":[{"packId":"act-base"},{"packId":"act-plain"}],"schemaVersion":2,"selected":{"mission_type":["act"]}}
      """
    When I GET "/activations/a-3/artifacts/mission_type/act"
    Then the response status is 500
    And the problem code is "pack_unreadable"
    When I PUT "/activations/a-3" with the body:
      """
      {"schemaVersion": 2, "packs": [{"packId": "act-base"}, {"packId": "act-plain"}], "selected": {"mission_type": ["act"]}}
      """
    Then the response status is 500
    And the problem code is "pack_unreadable"

  @registration
  Scenario: A registration refuses an emit no registry of its closure lists, as a fault of the composed closure
    The emit is resolved by the compose, through the pack's depends_on closure (ADR-0051 decision 9). The registration
    proposed it, so it answers 422 validation_failed, with the violation event_unresolved at the lifecycle's file.
    Nothing is stored.
    Given registration is switched on
    And the archive "bad" holds the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK00000000000000AC3B
      pack_version: 1.0.0
      parent_pack: null
      name: act-emit
      """
    And the archive "bad" holds the file "lifecycles/wp.lifecycle.yaml":
      """
      schema_version: '1.0'
      id: wp
      title: Work package
      initial: planned
      states:
      - id: planned
        title: Planned
      - id: done
        title: Done
        terminal: true
      transitions:
      - from: planned
        to: done
        on_transition:
        - emit: com.acme.none.v1
      """
    When I PUT "/packs/act-emit" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations/0/code" is "event_unresolved"
    And the field at "/problem/violations/0/pointer" is "lifecycles/wp.lifecycle.yaml"
    When I GET "/packs/act-emit"
    Then the response status is 404
