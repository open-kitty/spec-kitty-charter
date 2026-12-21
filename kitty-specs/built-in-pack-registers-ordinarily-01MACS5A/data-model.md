# Data model: a built-in pack registers like any other pack

Nothing new is persisted, and no pack file changes. The version history and the registration state of ADR-0093 are
unchanged in shape; they now apply to built-in packs through every read and write.

## Removed

| Element | Where | Why |
|---|---|---|
| `ReadOnlyLevel` (with `ReadOnlyLevel.Write`) | `packs.domain` | The level guard (#818, ADR-0065 D3), retired by ruling C |
| The level case of `MutabilityCheck` | its javadoc and the `@throws` of `judge` | No `Live` write is refused by level |
| The built-in branch of `PackSummaryQuery.stored` | `packs.application` | No read hides a pack by its level |

## Changed

| Element | Before | After |
|---|---|---|
| `PackRegistration.level` (charter contract) | inline `enum: [org, project]`, "never built-in, which is read-only" | `$ref: PackLevel.yaml` (`built-in`, `org`, `project`); "on a replace it equals the stored pack's" stays |
| `PackSummaryQuery.Summary` | never built for a built-in pack | built for every configured pack; `level` may be `BUILT_IN` |
| `requireRemovableEntry` / `removeWhole`, `requireWritableLocation` / `create` (storage) | compare real paths only; a pack domain linked out of the configuration root passes | also consult `Locations.whyReadOnly` over the real directory, as `writableRealDirectory` does (design §3.3) |

## Unchanged, and relied on

- `PackLevel` (kernel): a placement label read by storage placement (`StorageRootLocations.levelIn`), the replace's
  identity check (`requireSameIdentity`) and, until S2, composition.
- The storage checks: `WholePackWriteStore.requireWritableLocation`, `Locations.whyReadOnly`,
  `PackRemovalStore.requireRemovable`.
- The integrity model: `MutabilityPolicySource`, `PerPackPolicy`, `ScopedPolicies`, the write gate's B8 rule.
- `RegistrationState` (ADR-0093): answered for built-in packs by `getPack` too.
