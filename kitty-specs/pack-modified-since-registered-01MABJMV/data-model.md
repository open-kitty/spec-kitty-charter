# Data model: a pack modified since it was registered says so

Nothing new is persisted. The version history is unchanged in shape: `(pack_version, revision, registeredAt)` per
entry, at `<writable root>/.history/<packId>.json`.

## RegistrationState (derived, application layer)

| Field | Type | Meaning |
|---|---|---|
| `state` | `UNRECORDED \| REGISTERED \| MODIFIED` | No history entry for the stored `pack_version`; entry equal to the stored revision; entry differs |
| `registered` | `Optional<PackRevision>` | The oldest history entry's revision for the stored `pack_version` (PEP 440 equality); empty iff `UNRECORDED` |

- `RegistrationState.of(PackRevision current, Optional<PackVersionHistory.Entry> entry)`.
- `RegistrationState.registeredNow(PackRevision revision)`: for a created or replaced registration result.
- **Invariant:** `registered` is empty exactly when `state` is `UNRECORDED`.
- **Rule:** `PackVersionHistory.registeredFor(List<Entry> history, String packVersion)` returns the entry whose label
  equals the version by `sameLabel`. It is unique by IC-16, and the oldest wins if a hand-edited or legacy file holds
  more than one.

## Records that carry it

- `PackSummaryQuery.Summary` + `registration`
- The registration result: filled by `PackRegistrationMapper` (`registered` for created and replaced; the read port for
  unchanged). `RegistrationOutcome` is unchanged.
- `OfferingReadService.OfferingEntry` + `registration`
- `ClosureSnapshot.PackEntry` (activations) + `registration`

## Records that carry the notices

`ImpactCheck.Notices` is unchanged. These carry it:

- `PackWriteStore.commit` returns `(PackRevision, Notices)`. The removal services keep their own `impact.judge`
  result, and `PackRemovalStore` is unchanged.
- `DirectiveRegistrationService.Registered`, the paradigm, styleguide and toolguide equivalents, and
  `RelationshipRegistrationService.Registered` gain `notices`.
- `ArtifactRemovalService` and `RelationshipRemovalService` return `(PackRevision, Notices)`.

## The restore (state transition)

```
stored (V, R')  with history (V, R),  R' != R
  register (V, R)       -> replaced, stored (V, R), registered            [restore]
  register (V, R'')     -> 409 pack_version_conflict, unchanged          (R'' != R, R'' != R')
  register (V, R')      -> unchanged, stays modified
  register (V+, R+)     -> replaced, history + (V+, R+), registered
  granular write        -> stored (V, R'''), modified; history unchanged
stored (V, R0) with no history entry for V                              [unrecorded]
  granular write        -> history + (V, canon(R0)) [heal, before the swap], stored (V, R1), modified
  register (V, canon(R0)) -> replaced [restore of the placed files], registered
no writable root          -> always unrecorded; the heal is skipped
```
