# Research: a pack modified since it was registered says so

The decisions were made in the evaluation (Op `01MABHPG6NFSV28P73QN89GMMH`, at
`.kittify/evidence/01MABHPG6NFSV28P73QN89GMMH/` on `ops/forward-bearings-charter`) and fixed by the Architect's ruling
of 2026-12-21. This file records the evidence each one rests on, read again at `c9d2afee8`.

| # | Decision | Evidence | Alternatives |
|---|---|---|---|
| R1 | Derive the state on read from the history and the stored revision | The history holds at most one revision per label (`PackVersionHistory.requireNotReused` `:58-70`, `appended` `:79-90`). The read answers the revision already (`PackRevisions`). History and stored revision are the same digest (`PackCommitStore.revisionOf` `:908`, used by `replaceWhole` `:664` and `create` `:756`) | A stored flag, a version bump (both rejected by the ruling) |
| R2 | Unrecorded is not modified, with `registeredRevision` absent | A built-in pack is never registered (`ReadOnlyLevel.require`, `PackRegistrationService.java:429`). A pack placed as files has no history file (`VersionHistoryStore.read` answers empty for a missing file, `:61-70`) | A tri-state enum (design §11 D2) |
| R3 | A granular write heals the history first | `commitEdited` does not touch the history (`:357-389`). A registration heals (`HistoryWrite.stage` `:591-605`) and so does a pack `DELETE` (`healHistory` `:723-734`). Without the heal, packs placed as files stay `false` forever | No heal (design §10) |
| R4 | Restore at the stored version only | `requireNewer` refuses equal (`:554-566`) at two call sites (`:396`, `:539`). `requireNotReused` would pass the registered pair | Allow older registered content (rejected: ADR-0081 D2's forward order) |
| R5 | Outcome `replaced`, no new enum value | `PackRegistration.outcome` is a closed enum read by generated clients | `restored` (design §4.3) |
| R6 | Granular writes answer the full registration notices | The granular paths already run `ImpactCheck.Write` and compute floor and lock notices (`ClosureImpactCheck.java:166-170`, `:321-330`). Only `namingActivations` is `false`. An artifact `DELETE` removes preset items (ADR-0065 D4), so `floorRemoved` can be non-empty | Only `activationsAffected` (loses the floor change of a removal) |
| R7 | Notice semantics unchanged | `ActivationImpactAdapter.differs` compares the in-force set and each winner's pack, level and policy. A body is "pack content" and names none | Widen to body changes (a separate decision, design §11 D5) |
| R8 | `DELETE`s answer `200 PackContentRemoved` | They answer `204` with only an `ETag` today (`packs_packId_artifacts_kind_artifactId.yaml`, `packs_packId_relationships.yaml`). Removals are the writes most likely to change force | `204` kept; a header (design §10) |
| R9 | Not on the effective reads | `HoldingPack` joins to the pack by `packId`. `ActivationPackList` reuses `OfferingPack` (`ActivationPackList.yaml`) | On every holder (repetition) |
| R10 | A new ADR-0093 | It changes ADR-0081 D2 and D9 and ADR-0065 D4 and D9, and adds a concept. ADR-0081 itself amended ADR-0065 this way. 0093 is free (open PRs #831 and #820) | Amendments only |
| R11 | Gap 6: records only | `DocumentRules.floorRefusal` refuses only locked and required targets (W25). ADR-0030 d1 makes deactivation the project's choice. Q3's table names only "deactivating locked artefacts" | none |

## Findings beyond the evaluation

- `requireNewer` has a second call site, after the preconditions (`PackRegistrationService.java:396`). The restore
  must skip both.
- The restore changes ADR-0081 **D2** ("the same version included, is refused") as well as D9, and the `DELETE`
  answers change ADR-0065 **D4**. The ruling named only D9.
- `ClosureImpactCheckActivationsAffectedTest:107` pins today's "a per-artifact write does not ask the activations
  slice". It changes with the model.
- The activation's packs read maps `OfferingPack` from `ClosureSnapshot.PackEntry` in the activations slice
  (`ActivationMapper.java:434`), not from `OfferingEntry`. The state must cross the `PacksAvailability` port.
- The previous Mission's artifacts (`requirement-kinds-01MAAC7F`) and ADR-0092 are on PR #831's branch, not on
  `origin/main` as the commission said. They were read there as the model for this Mission's files.
