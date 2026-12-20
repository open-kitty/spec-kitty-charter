# Tasks: Storage integrity and profile inheritance guarantees

Two work packages, one per implementation concern of the plan. They touch different modules and have no dependency.

## WP01 - Pack store guarantees (IC-01)

- [ ] T001 G3: replace `noCommitResidue` in `PackCommitStoreTest` with a whole-writable-root file snapshot; use it in the failing-swap replace, taken-name create and failed create tests
- [ ] T002 G1: `restoreInterruptedSwap` answers `false` and moves nothing with zero aside copies, two aside copies, and a live directory present
- [ ] T003 G1: a listing leaves a dangling linked pack with no aside copy unserved; two aside copies are warned once across two listings
- [ ] T004 G2: after a listing that restored, one that left two copies, and one that hid a stale copy, a second thread takes the pack's write lock at once
- [ ] T005 G4 (re-scoped by F6): the listing reads each pack's declared level, without asserting where a level sits
- [ ] T006 F1: amendment line in ADR-0038 pointing the ten-second-wait text to ADR-0073 D11
- [ ] T007 Show each new assertion bites by breaking its guarded line by hand once; record in the review

## WP02 - Profile inheritance property (IC-02)

- [ ] T008 Fixtures `everyField` and `everyFieldOther` in `Profiles`, and a guard that each declares every row
- [ ] T009 Property: each non-identity field absent in the child is inherited; each identity field is the child's
- [ ] T010 Property: an enhancer's losing replacement of each non-identity field is refused naming the field
- [ ] T011 Show the property bites by breaking a row's shape and a row's copy by hand once; record in the review

## WP03 - Retire the agent profile's `excluding` (D15)

Added 2026-12-20: the Operator accepted Keystone decision D15 ("Accept D15, retire excluding"; relayed by the Root
Dispatcher; Keystone's assessment in Charter PR #822, section 14). Independent of WP01; follows WP02's ProfileField.

- [ ] T012 Packs schema `agent-profile.schema.json` and the packs contract changelog: `excluding` removed, so a pack that authors it is refused as an unknown key (ADR-0036)
- [ ] T013 Contract: `AgentProfile.excluding`, `AgentProfileExcluding`, `AgentProfileFieldValues` removed; examples and scenarios; `### Breaking` fragment (ADR-0022)
- [ ] T014 Domain and storage: `Exclusion`, `AgentProfile.excluding`, the binding, DSO and YAML, the edge DTOs, the D7 refusal path, the round-trip meaning rule
- [ ] T015 Tests: the `excluding` rows and cases go with the field; the schema-version rows stay; a profile that authors `excluding` is refused
- [ ] T016 ADR-0078: decision 7 amended to record the retirement and its acceptance; the 2026-12-20 amendment and the "Remove `excluding`" alternative updated
