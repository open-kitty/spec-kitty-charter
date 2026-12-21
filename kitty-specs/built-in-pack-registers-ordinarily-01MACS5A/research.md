# Research: a built-in pack registers like any other pack

Rows E1 to E13 are evidence, numbered apart from the points R1 to R7 (design §0; R2 and R3 are Charter's readings). Read at Charter `9fbba9043`
and Wayfinder `22d0b7f`.

| # | Decision | Evidence | Alternatives |
|---|---|---|---|
| E1 | Delete `ReadOnlyLevel` and its three calls, with nothing in its place | The rule is one method (`domain/ReadOnlyLevel.java:42-50`). Its only callers: `PackRegistrationService.java:459`, `PackUninstallService.java:138`, `PackMutabilityPolicy.java:341` (`grep ReadOnlyLevel` over `service/*/src/main`). Ruling C: "then #818's level guard is retired"; handover Q2: "do not extend it simply because it landed" | A non-level read-only marker (DC7 (b)); refusing granular writes into a registered built-in pack, #773 option (a)'s second half (DC7 (c)) |
| E2 | The guard is the only write path that read the level to refuse | `grep BUILT_IN` over `service/*/src/main`: the guard, `PackSummaryQuery.java:159`, `StorageRootLocations.java:168` (listing order), `DomainRoundTrip.java:539` (a test seam that places a pack), `PackCompositionResolver.java:1278` (composition rank, S2). No activation class refuses by level | — |
| E3 | Lift the `404` of `getPack` and `getPackDocument` (DC1) | `PackSummaryQuery.stored` (`:157-165`) refuses a built-in pack; `PackDocumentQuery.documentOf` judges through it (`:93`). The reason it gives, "has no registration summary", no longer holds: C answers `registrationState` for any pack. S2's design §10 lists it as D3 behaviour | Keep the `404` (DC1 (b)) |
| E4 | Widen `PackRegistration.level` (DC2) | Inline `enum: [org, project]` (`PackRegistration.yaml:100-110`). `PackRegistrationMapper.java:217` maps with `LevelEnum.fromValue(level.token())`, which throws on `built-in`. `PackLevel.yaml` already holds the three values and is used by every other level member | Keep `getPack` refusing; drop `level` (DC2 (b), (c)) |
| E5 | The new enum value is `### Breaking` | `docs/development/rest-resource-conventions.md:171-173`: "Response schemas are closed ... so adding a response property, a response enum value or a refusal code is a breaking change." `docs/development/contract-consumers.md:145-147` asks consumers to generate tolerantly | Classify it `### Changed` (against the repository's rule) |
| E6 | No refusal code changes | `registration_conflict` stays raised by the case twin (`PackRegistrationService.java:484-492`), the uninstall's location and link (`CommitStorePackWriteStore.java:466-474`), duplicates and author-written graph documents (`docs/development/http-status-codes.md:79`) | — |
| E7 | The storage check stays as three checks with their own codes (R2, DC5) | Registration: `PackCommitStore.requireWritableLocation` (`:482-501`, `422`), called before the identity step (`PackRegistrationService.java:408`). Commit: `DomainRepositoryService.writableRealDirectory` (`:683-699`) with `StorageRootLocations.whyReadOnly` (`:320-335`, `500 pack_unreadable`). Removal: `CommitStorePackWriteStore.requireRemovableEntry` (`:456-475`, `409`). None reads `pack_level` | Unify the codes (DC5 (b), (c)) |
| E8 | Integrity does not depend on the guard | The written pack's own policy is removed before judging (`PackMutabilityPolicy.judgingOf`, `:246-258`; B8, `DM-01M6RAA6Y7NVVGKVKQV05GZYES`). `PackLevel` is absent from the policy, rule and activation-check classes (design §4). The guard raises only `registration_conflict`; locks raise `governance_policy_violation`, `override_not_permitted`, `artifact_locked` | — |
| E9 | Keep the replace's identity clauses (DC4) | `requireSameIdentity` (`PackRegistrationService.java:493-`) refuses a change of level or `pack_id` at every level. S2's design §7 keeps it unchanged (`PackRegistrationService.java:464-467` at `827475117`) | Retire the level clause now (DC4 (b)) |
| E10 | A new ADR, ADR-0094 (DC6); S2's moves to ADR-0095 | It supersedes ADR-0065 D3's first sentence and the operator decision `DM-01M6R1GQYFZ6Q6DFSWNDVTE9X1` (`kitty-specs/layer-merge-and-effective-reads-01M6R0J6/decisions/`), as ADR-0081 and ADR-0093 superseded parts of ADR-0065. `docs/adr/` ends at 0093; no open PR was listed by the REST API at planning time | Notes only (DC6 (b)) |
| E11 | Retire the #818 scenarios by rewriting them as positive controls (DC10) | `pack-write-refusals.feature:208-366`, `registration/pack-uninstall.feature:318-361`, `registration/whole-pack-registration.feature:947-966`, `pack-document.feature:290-305` assert the level refusal. Each already has an org-pack control | Delete them (DC10 (b)) |
| E13 | Fix the linked-out domain on the create and the removal, in S1 (independent code review H1) | `StorageRootLocations.writeRoot()` (`:125-127`) answers `packs` as configured; `requireRemovableEntry` (`CommitStorePackWriteStore.java:460-475`) compares real paths and never consults `whyReadOnly`; `requireWritableLocation` (`PackCommitStore.java:482-501`) passes and `create` (`:787-`) writes outside. Only `commitEdited` (`:366`) and `replaceWhole` (`:680`) call `writableRealDirectory`. Today only the level guard stops `deletePack` of a built-in pack there | Leave it (contradicts ADR-0081 D8 and FR-006) |
| E12 | #773 is met by S1 (DC9) | #773's acceptance criteria: a recorded ruling; a scenario registering `foundation` from an archive into an empty root, then an org pack that depends on it; guides. Charter's example `built-in` pack (`pack_level: built-in`, a policy that locks `DIRECTIVE_001`) and `org-base` (which depends on it) can carry the scenario (ADR-0070) | Keep #773 open for the proof (DC9 (b)) |

## Findings beyond the commission

- **The location check shares the guard's code on the removal.** Both answer `409 registration_conflict`
  (`ReadOnlyLevel.java:47`; `CommitStorePackWriteStore.java:466-474`). The commission expected the location check to
  have "its own refusal code"; it has its own check and detail, and, on the other two paths, its own codes (`422`,
  `500`). Design §3 shows the two checks apart by input and by detail.
- **`PackRegistration.level` excludes `built-in`.** Removing the guard without widening it turns a registration or read
  of a built-in pack into a `500`. So the change is `### Breaking` after all, although lifting the refusal alone is not;
  Keystone §15 already expected a Breaking fragment.
- **`getPackDocument` shares the read refusal**, through `PackSummaryQuery.described`. S2's design §10 names only
  `PackSummaryQuery.java:147`.
- **A preset's `pack` link to a built-in pack dangled** (`PresetMapper.java:55`, `:70` link every pack's presets to
  `getPack`, which answered `404`). It resolves once DC1 lands.
- **The scenario harness cannot pin the commit store's storage refusal**: `ScenarioLocations` overrides no
  `whyReadOnly`, so fixed packs take granular writes. Unit tests pin it.
- **The handover's D3 asks to "retain genuine read-only guarantees".** Charter reads it as the storage check (DC7 (a)),
  which the Architect is asked to confirm.
- **Line numbers have moved since S2's design** (`827475117`): `PackRegistrationService.java:429` is now `:459`, and
  `PackSummaryQuery.java:147` is now `:159`.
- **An untracked `packs/` directory (Open Packs' `qa` and `internal`, dated 2026-12-21 17:01) sat in the main
  checkout** and blocked `mission create` (`WRITE_CHECKOUT_DIRTY`). It was moved aside to the session scratchpad and
  restored afterwards, unchanged; it is not this Mission's and is not committed.
