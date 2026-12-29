@contract @registration
Feature: A step prompt's slots are well formed, unique, not nested and empty
  A base prompt declares its slots as paired HTML comment markers (ADR-0066, issue #424): well formed, unique, not
  nested and empty. A malformed declaration is prompt_slot_malformed. Text between paired markers is
  prompt_slot_not_empty. Every descriptor declares schema_version "2.0" (ADR-0095, DC-12), so there is no version
  gate: the unversioned descriptor that admitted slot text with a warning is no longer read at all, and its
  scenarios are retired. A refusal is a violation of
  the pack at the prompt file, so a registration answers 422 validation_failed with the pack-relative file as the
  pointer, and a read of a closure holding such a pack answers 500 pack_unreadable naming the file. Both codes are
  raised as violation codes (the amended definition of raised in CharterRefusalCode).

  Every fixture is one pack with a software-dev mission type whose step plan declares the slot spdd:reasons-block, in
  the archive "slots". Each refusal sits beside
  its passing twin, which differs in the one fault: a registration that refused for another reason could not pass the
  twin.

  Background:
    Given registration is switched on
    And the archive "slots" holds the file "pack.yaml":
      """
      pack_id: 01M6ZRYK0000000000000000S1
      pack_version: 1.0.0
      parent_pack: null
      name: slots
      pack_level: org
      schema_version: "2.0"
      """
    And the archive "slots" holds the file "missions/software-dev/software-dev.mission-type.yaml":
      """
      schema_version: "1.0"
      id: software-dev
      title: Software development
      description: Build software
      steps:
        - id: plan
          title: Plan
          role: planner
          prompt_path: steps/plan.prompt.md
      """
    And the archive "slots" holds the file "software-dev.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: mission_type:software-dev
        target: action:software-dev/plan
        relation: requires
      """
    And the archive "slots" holds the file "missions/software-dev/steps/plan.prompt.md":
      """
      # Plan

      <!-- spdd:reasons-block:start --><!-- spdd:reasons-block:end -->
      """

  # FR-007: a malformed declaration is refused.
  Scenario: A slot opened and never closed is refused, beside the pack with paired markers
    Given the archive "bad" is a copy of the archive "slots"
    And the archive "bad" holds the file "missions/software-dev/steps/plan.prompt.md":
      """
      # Plan

      <!-- spdd:reasons-block:start -->
      """
    When I PUT "/packs/slots" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations" holds exactly 1 item(s)
    And the field at "/problem/violations/0/code" is "prompt_slot_malformed"
    And the field at "/problem/violations/0/pointer" is "missions/software-dev/steps/plan.prompt.md"
    When I PUT "/packs/slots" with the archive "slots"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"

  Scenario: A slot declared twice is refused, beside the pack that declares it once
    Given the archive "bad" is a copy of the archive "slots"
    And the archive "bad" holds the file "missions/software-dev/steps/plan.prompt.md":
      """
      # Plan

      <!-- spdd:reasons-block:start --><!-- spdd:reasons-block:end -->
      <!-- spdd:reasons-block:start --><!-- spdd:reasons-block:end -->
      """
    When I PUT "/packs/slots" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations/0/code" is "prompt_slot_malformed"
    And the field at "/problem/violations/0/pointer" is "missions/software-dev/steps/plan.prompt.md"
    When I PUT "/packs/slots" with the archive "slots"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"

  # FR-007: a slot does not open inside another.
  Scenario: Nested slots are refused, beside the pack whose slots stand apart
    Given the archive "bad" is a copy of the archive "slots"
    And the archive "bad" holds the file "missions/software-dev/steps/plan.prompt.md":
      """
      # Plan

      <!-- spdd:outer-block:start -->
      <!-- spdd:inner-block:start --><!-- spdd:inner-block:end -->
      <!-- spdd:outer-block:end -->
      """
    When I PUT "/packs/slots" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations/0/code" is "prompt_slot_malformed"
    And the field at "/problem/violations/0/pointer" is "missions/software-dev/steps/plan.prompt.md"
    When I PUT "/packs/slots" with the archive "slots"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"

  # FR-007: text between paired markers is a refusal; schema_version "2.0" is the only descriptor version (DC-12).
  Scenario: Text in a slot is refused, beside the pack whose slot is empty
    Given the archive "bad" is a copy of the archive "slots"
    And the archive "bad" holds the file "missions/software-dev/steps/plan.prompt.md":
      """
      # Plan

      <!-- spdd:reasons-block:start -->
      Legacy guidance that belongs to an enhancement now.
      <!-- spdd:reasons-block:end -->
      """
    When I PUT "/packs/slots" with the archive "bad"
    And I poll the registration until it ends
    Then the field at "/state" is "refused"
    And the field at "/problem/status" is 422
    And the field at "/problem/code" is "validation_failed"
    And the field at "/problem/violations" holds exactly 1 item(s)
    And the field at "/problem/violations/0/code" is "prompt_slot_not_empty"
    And the field at "/problem/violations/0/pointer" is "missions/software-dev/steps/plan.prompt.md"
    When I PUT "/packs/slots" with the archive "slots"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"

  # OD-7: the member is present, and empty, when the load found nothing to warn about.
  Scenario: A registration with nothing to warn about lists no diagnostics
    When I PUT "/packs/slots" with the archive "slots"
    And I poll the registration until it ends
    Then the field at "/state" is "succeeded"
    And the field at "/result/diagnostics" holds exactly 0 item(s)

  # FR-007, the composing read: no read answers a prompt code as the top-level code, it is 500 pack_unreadable.
  Scenario: A closure holding a pack with a malformed slot is unreadable and names the prompt file
    Given the pack "slots" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK0000000000000000S1
      pack_version: 1.0.0
      parent_pack: null
      name: slots
      pack_level: org
      """
    And the pack "slots" with the file "missions/software-dev/software-dev.mission-type.yaml":
      """
      schema_version: "1.0"
      id: software-dev
      title: Software development
      description: Build software
      steps:
        - id: plan
          title: Plan
          role: planner
          prompt_path: steps/plan.prompt.md
      """
    And the pack "slots" with the file "software-dev.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: mission_type:software-dev
        target: action:software-dev/plan
        relation: requires
      """
    And the pack "slots" with the file "missions/software-dev/steps/plan.prompt.md":
      """
      # Plan

      <!-- spdd:reasons-block:start -->
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/completeness" is "partial"
    And the field at "/refusedClosures/0/code" is "pack_unreadable"
    And the field at "/refusedClosures/0/detail" contains "missions/software-dev/steps/plan.prompt.md"
  # The twin of the scenario above.
  Scenario: A closure holding the same pack with paired markers reads
    Given the pack "slots" with the file "pack.yaml":
      """
      schema_version: "2.0"
      pack_id: 01M6ZRYK0000000000000000S1
      pack_version: 1.0.0
      parent_pack: null
      name: slots
      pack_level: org
      """
    And the pack "slots" with the file "missions/software-dev/software-dev.mission-type.yaml":
      """
      schema_version: "1.0"
      id: software-dev
      title: Software development
      description: Build software
      steps:
        - id: plan
          title: Plan
          role: planner
          prompt_path: steps/plan.prompt.md
      """
    And the pack "slots" with the file "software-dev.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: mission_type:software-dev
        target: action:software-dev/plan
        relation: requires
      """
    And the pack "slots" with the file "missions/software-dev/steps/plan.prompt.md":
      """
      # Plan

      <!-- spdd:reasons-block:start --><!-- spdd:reasons-block:end -->
      """
    When I GET "/offering"
    Then the response status is 200
  # FR-007, text in a slot on a read.
  Scenario: A closure holding a pack with text in a slot is unreadable and names the prompt file
    Given the pack "slots" with the file "pack.yaml":
      """
      pack_id: 01M6ZRYK0000000000000000S1
      pack_version: 1.0.0
      parent_pack: null
      name: slots
      pack_level: org
      schema_version: "2.0"
      """
    And the pack "slots" with the file "missions/software-dev/software-dev.mission-type.yaml":
      """
      schema_version: "1.0"
      id: software-dev
      title: Software development
      description: Build software
      steps:
        - id: plan
          title: Plan
          role: planner
          prompt_path: steps/plan.prompt.md
      """
    And the pack "slots" with the file "software-dev.graph.yaml":
      """
      schema_version: '1.0'
      generated_at: STATIC
      nodes: []
      edges:
      - source: mission_type:software-dev
        target: action:software-dev/plan
        relation: requires
      """
    And the pack "slots" with the file "missions/software-dev/steps/plan.prompt.md":
      """
      # Plan

      <!-- spdd:reasons-block:start -->
      Legacy guidance that belongs to an enhancement now.
      <!-- spdd:reasons-block:end -->
      """
    When I GET "/offering"
    Then the response status is 200
    And the field at "/completeness" is "partial"
    And the field at "/refusedClosures/0/code" is "pack_unreadable"
    And the field at "/refusedClosures/0/detail" contains "missions/software-dev/steps/plan.prompt.md"
