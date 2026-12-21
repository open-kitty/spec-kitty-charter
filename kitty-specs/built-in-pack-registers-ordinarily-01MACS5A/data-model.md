# Data model: the pack level decides no write, registration or read

Nothing new is persisted, and no pack file changes. The version history and the registration state of ADR-0093 are
unchanged in shape; they now apply to every pack through every read and write.

## Removed

| Element | Where | Why |
|---|---|---|
| `ReadOnlyLevel` (with `ReadOnlyLevel.Write`) | `packs.domain` | The level guard (#818, ADR-0065 D3), retired by ruling C |
| The level case of `MutabilityCheck` | its javadoc and the `@throws` of `judge` | No `Live` write is refused by level |
| The level branch of `PackSummaryQuery.stored` | `packs.application` | No read hides a pack by its level |
| `PackRegistration.level` (charter contract) | `PackRegistration.yaml` (`required` and `properties`) | The Operator's ruling on DC2 |
| `PackSummaryQuery.Summary.level`, `RegistrationOutcome.level` | `packs.application` | Carried only for the mapper; each goes when nothing else reads it |

## Changed

| Element | Before | After |
|---|---|---|
| `PackRegistrationMapper` | maps `level` with `LevelEnum.fromValue` | maps no level |
| `requireRemovableEntry` / `removeWhole`, `requireWritableLocation` / `create` (storage) | compare real paths only; a pack domain linked out passes | also consult `Locations.whyReadOnly` over the real directory, as `writableRealDirectory` does (design §3.3) |

## Unchanged in S1, and S2's

- `PackLevel` (kernel) and the descriptor's `pack_level`; storage placement (`StorageRootLocations.levelIn`); the
  replace's identity check (`requireSameIdentity`, design §5.1); composition; `OfferingPack.level` and the effective
  reads' `level`.
- The integrity model: `MutabilityPolicySource`, `PerPackPolicy`, `ScopedPolicies`, the write gate's B8 rule.
