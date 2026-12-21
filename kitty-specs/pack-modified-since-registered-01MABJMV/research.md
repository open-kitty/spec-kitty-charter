# Research: a pack modified since it was registered says so

Rows E1 to E13 are evidence, numbered apart from the design's ruled points R1 to R5. The decisions were made in the
evaluation (Op `01MABHPG6NFSV28P73QN89GMMH`, at
`.kittify/evidence/01MABHPG6NFSV28P73QN89GMMH/` on `ops/forward-bearings-charter`) and fixed by the Architect's ruling
of 2026-12-21. This file records the evidence each one rests on, read again at `c9d2afee8`.

| # | Decision | Evidence | Alternatives |
|---|---|---|---|
| E1 | Derive the state on read from the history and the stored revision | The history holds at most one revision per label (`PackVersionHistory.requireNotReused` `:58-70`, `appended` `:79-90`). The read answers the revision already (`PackRevisions`). History and stored revision are the same digest (`PackCommitStore.revisionOf` `:908`, used by `replaceWhole` `:664` and `create` `:756`) | A stored flag, a version bump (both rejected by the ruling) |
| E2 | `unrecorded` is stated (tri-state `registrationState`), with `registeredRevision` absent | A built-in pack is never registered (`ReadOnlyLevel.require`, `PackRegistrationService.java:429`). A pack placed as files has no history file (`VersionHistoryStore.read` answers empty for a missing file, `:61-70`) | A boolean that reads `false` for unknown (rejected by the dispositions review, D-M2); omission |
| E3 | A granular write heals the history first, from the canonical form, immediately before the swap, skipped with no writable root | `commitEdited` does not touch the history (`:357-389`). A registration heals (`HistoryWrite.stage` `:591-605`) and so does a pack `DELETE` (`healHistory` `:723-734`). Without the heal, packs placed as files stay `unrecorded` forever. The raw live revision is often unrestorable: a registration drops unheld files and stamps the manifest (`PackRegistrationService.java:316-321`), and the revision covers the manifest and README (`PackFileSet.java:317-327`). Revalidation refuses after staging (`PackCommitStore.java:377`); `writableRoot()` refuses without a root (`:523-528`) | No heal; raw heal with the limit stated (design §11 D2) |
| E4 | Restore at the stored version only | `requireNewer` refuses equal (`:554-566`) at two call sites (`:396`, `:539`). `requireNotReused` would pass the registered pair | Allow older registered content (rejected: ADR-0081 D2's forward order) |
| E5 | Outcome `replaced`, no new enum value | `PackRegistration.outcome` is a closed enum read by generated clients | `restored` (design §4.3) |
| E6 | Granular writes answer the full registration notices | The granular paths already run `ImpactCheck.Write` and compute floor and lock notices (`ClosureImpactCheck.java:166-170`, `:321-330`). Only `namingActivations` is `false`. An artifact `DELETE` removes preset items (ADR-0065 D4), so `floorRemoved` can be non-empty | Only `activationsAffected` (loses the floor change of a removal) |
| E7 | Notice semantics unchanged | `ActivationImpactAdapter.differs` compares the in-force set and each winner's pack, level and policy. A body is "pack content" and names none | Widen to body changes (a separate decision, design §11 D5) |
| E8 | `DELETE`s answer `200 PackContentRemoved` (reverses `DM-01M6TQ62HXYF362GAFS2BZ3PGF`, ADR-0065 D4) | They answer `204` with only an `ETag` today (`packs_packId_artifacts_kind_artifactId.yaml`, `packs_packId_relationships.yaml`). Removals are the writes most likely to change force | `204` kept (fails R3 for removals); `Prefer: return=representation` (silent by default); a header (design §5.3) |
| E9 | Not on the effective reads | `HoldingPack` joins to the pack by `packId`. `ActivationPackList` reuses `OfferingPack` (`ActivationPackList.yaml`) | On every holder (repetition) |
| E10 | A new ADR-0093: Accepted 2026-12-21, R1 to R5 ruled by the Architect, DC1 to DC7 approved by the Operator and kept as open review items, superseding `DM-01M6TQ62HXYF362GAFS2BZ3PGF` (design §8.1) | It changes ADR-0081 D2 and D9 and ADR-0065 D4 and D9, and adds a concept. ADR-0081 itself amended ADR-0065 this way. 0093 is free (open PRs #831 and #820) | Amendments only |
| E11 | Gap 6: records only | `DocumentRules.floorRefusal` refuses only locked and required targets (W25). ADR-0030 d1 makes deactivation the project's choice. Q3's table names only "deactivating locked artefacts" | none |
| E12 | The `ActivationPackList` tag covers the registration states | A registration publishes its history after the swap, and a lost publish is only logged (`PackCommitStore.java:666-668`, `:614-623`). The tag is `closureTag(revision, fingerprint)` (`ActivationService.java:390`) and answers `304` | `getPack`'s `ETag` stays the revision (`If-Match`); the gap is documented |
| E13 | The oldest entry wins for duplicate labels | Duplicates arise only from legacy text that is not PEP 440, or a hand edit (`sameLabel`, `:118-126`) | Refuse as unreadable |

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
- The two independent plan-point reviews (design §14) added E12 and E13 and changed E2, E3 and E8.
