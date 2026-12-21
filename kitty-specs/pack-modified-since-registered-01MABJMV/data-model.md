# Data model: a pack modified since it was registered says so

Nothing new is persisted. The version history is unchanged in shape: `(pack_version, revision, registeredAt)` per
entry, at `<writable root>/.history/<packId>.json`.

## RegistrationState (derived, application layer)

| Field | Type | Meaning |
|---|---|---|
| `registered` | `Optional<PackRevision>` | The history's revision for the stored `pack_version` (PEP 440 equality); empty when unrecorded |
| `modified` | `boolean` | `registered` is present and differs from the stored revision |

- `RegistrationState.of(PackRevision current, Optional<PackVersionHistory.Entry> entry)`.
- `RegistrationState.registeredNow(PackRevision revision)`: for a created or replaced registration result.
- **Invariant:** `modified` implies `registered` is present.
- **Rule:** `PackVersionHistory.registeredFor(List<Entry> history, String packVersion)` returns the entry whose label
  equals the version by `sameLabel`, which is unique by IC-16.

## Records that carry it

- `PackSummaryQuery.Summary` + `registration`
- `PackRegistrationService.RegistrationOutcome` + `registration`
- `OfferingReadService.OfferingEntry` + `registration`
- `ClosureSnapshot.PackEntry` (activations) + `registration`

## Records that carry the notices

`ImpactCheck.Notices` is unchanged. These carry it:

- `PackWriteStore.commit` and `PackRemovalStore.remove` return `(PackRevision, Notices)`.
- `DirectiveRegistrationService.Registered`, the paradigm, styleguide and toolguide equivalents, and
  `RelationshipRegistrationService.Registered` gain `notices`.
- `ArtifactRemovalService` and `RelationshipRemovalService` return `(PackRevision, Notices)`.

## The restore (state transition)

```
stored (V, R')  with history (V, R),  R' != R
  register (V, R)       -> replaced, stored (V, R), modified = false     [restore]
  register (V, R'')     -> 409 pack_version_conflict, unchanged          (R'' != R, R'' != R')
  register (V, R')      -> unchanged, modified stays true
  register (V+, R+)     -> replaced, history + (V+, R+), modified = false
  granular write        -> stored (V, R'''), modified = true; history unchanged
stored (V, R0) with no history entry for V
  granular write        -> history + (V, R0) [heal], stored (V, R1), modified = true
```
