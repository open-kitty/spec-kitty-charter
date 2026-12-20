# Implementation Plan: Storage integrity and profile inheritance guarantees

**Branch**: `kitty/mission-storage-profile-guarantees-01MA9NHX` | **Date**: 2026-12-20 |
**Spec**: `kitty-specs/storage-profile-guarantees-01MA9NHX/spec.md` | **Research**: `research.md` beside it

## Summary

Five guarantees (G1-G5 in the spec), each confirmed against Accepted ADRs, get behavioral tests at the level a
consumer meets them. Production code changes only if a test exposes a defect. Two work packages, one per module,
independent of each other.

## Technical Context

- Java 25, Gradle (`./gradlew verifyAll`), JUnit 5 and AssertJ, as the modules already use.
- Modules: `service/packs` (storage: `PackCommitStore`, `StorageRootLocations`, `PackWriteLocks`) and
  `service/profiles` (`ProfileField`, `ProfileInheritance`, `ProfileEnhancementMerge`).
- No contract, schema, API or dependency change. No new module.

## Charter Check

- PROJECT_002 failures: none touched (no model, contract or pack change).
- "Tests carry only the canonical shape": the fixtures build canonical `AgentProfile`s and canonical example packs.
- "No PIT in mission work" (the charter as of 2026-12-13; #817 amended it on 2026-12-20): no PIT run is planned
  (spec F3, C-002).
- Test first: the tests guard existing behavior, so each is shown to bite by breaking the guarded line by hand once,
  then restoring it; the WP review records this.
- Gates before merge: `verifyAll` on Java 25, style checks, docs checks.

## Project Structure

### Documentation (this mission)

```text
kitty-specs/storage-profile-guarantees-01MA9NHX/
├── spec.md
├── research.md
├── plan.md
└── tasks/   (WP01, WP02)
```

### Source Code (repository root)

```text
service/packs/src/test/java/ai/speckitty/charter/packs/infra/storage/
├── InterruptedCommitRepairTest.java   (G1, G2: extended)
├── PackCommitStoreTest.java           (G1 primitive, G3: extended; residue helper fixed)
└── StorageRootLocationsTest.java      (G4: extended)
service/profiles/src/test/java/ai/speckitty/charter/profiles/domain/resolution/
├── ProfileFieldInheritancePropertyTest.java  (G5: new)
└── Profiles.java                              (G5: fixtures of every field)
docs/adr/0038-one-configuration-root-a-directory-per-domain.md  (F1: amendment pointer)
```

## Complexity Tracking

None: tests and one ADR note.

## Implementation Concern Map

### IC-01 — Pack store guarantees (WP01: G1, G2, G3, G4; F1, F2)

- G1: `restoreInterruptedSwap` answers `false` and moves nothing for zero and two aside copies and for a live
  directory present; a listing leaves a pack with zero copies (a dangling link into the domain) unserved; two copies
  are warned once across two listings.
- G2: after a listing that restored a pack, after one that left two copies, and after one that hid a stale copy, a
  second thread takes the pack's lock with `tryLock` and succeeds (bounded by the 30 s hang cap).
- G3: replace the `noCommitResidue` helper with a whole-writable-root file snapshot (paths and bytes, hidden entries
  and `.history/` included). Use it in the failing-swap replace test, the taken-name create test and the failed
  create test; add a create refused after its history was staged where none exists.
- G4 (re-scoped by F6): a listing reads each pack's declared level; no test asserts where a pack of a given level
  sits.
- F1: an amendment line in ADR-0038 pointing the ten-second-wait text to ADR-0073 D11.

### IC-02 — Profile inheritance property (WP02: G5)

- Fixtures: `everyField(id, pack)` and `everyFieldOther(id, pack)` declaring every row with disjoint values, beside
  `minimal`.
- Property rows, one per `ProfileField.values()` entry, with the accessor named by `javaField` as oracle:
  inheritance of each non-identity field; identity fields never inherited; a losing replacement refused naming the
  field (`specialization` included: an enhancer leaving out the base's is refused).
- A guard row asserts each fixture declares every field, so a fixture gap cannot make a row pass vacuously.
