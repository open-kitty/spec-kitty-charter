# Tasks: Applicable authority

The work packages are tracked here and in the pull request (as for `lifecycle-transition-actions-01MAMTH2`).

## WP01: `authority` on lifecycle transitions

- [ ] T001 `lifecycle.schema.json`: `Transition.authority`, referring to a shared role token definition
- [ ] T002 Load and expansion: `LifecycleDso`, `LifecycleYaml`, `LifecycleBinding`, the missions domain `LifecycleTransition`
- [ ] T003 Resolved read: `PacksMissionTypes` to `MissionLifecycleTransition.authority`; the contract schema
- [ ] T004 Tests: schema, load, expansion over `"*"` and list `from`, the resolved read and its ETag, pack-doctor parity
- [ ] T005 Scenario: `lifecycle-transition-actions.feature` or a new `applicable-authority.feature`

## WP02: `authoritySource` on the activation

- [ ] T006 `ActivationConfig.schema.json` and `ActivationConfig.yaml`: `authoritySource: {uri}`
- [ ] T007 Domain and storage: `ActivationDocument`, `DocumentRules`, `ActivationFileCodec`, `ActivationMapper`
- [ ] T008 Tests: round trip, revision unchanged when absent, invalid values refused
- [ ] T009 Scenario: the activation reads serve it

## WP03: Qualification, docs, closeout

- [ ] T010 Qualification through the running service and the generated client
- [ ] T011 Changelog fragments (charter, Breaking) and the packs changelog (Added)
- [ ] T012 Docs: the schema pages, the service-contract rows, ADR-0097's built amendment
- [ ] T013 Closeout: the issue matrix and `closeout.md`
