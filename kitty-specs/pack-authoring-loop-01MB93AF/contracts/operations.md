# Operations this Mission adds or changes

The contract files are written in the implementation, scenarios first. This page fixes what the review judges.

| Operation | Method and path | Scope | Answers |
|---|---|---|---|
| `checkPackDraft` | `POST /packs/{packId}/checks/pack` | `offering:read` | 200 `PackCheck`; 400, 401, 403, 413, 415, 500, 503 |
| `checkPackItemsDraft` | `POST /packs/{packId}/checks/items` | `offering:read` | as above, and 404 `pack_not_found` |
| `getPackArchive` | `GET /packs/{packId}/archive` | `offering:read` | 200 archive; 304, 400, 401, 403, 404, 406, 409, 500 |
| `getPackTemplate` | `GET /packs/{packId}/artifacts/template/{templateName}` | `offering:read` | 200 `PackTemplate`; 400, 401, 403, 404, 500 |
| `getEffectiveTemplate` | `GET /activations/{activationId}/artifacts/template/{templateName}` | `activation:read` | as above |
| `listPackArtifacts` (changed) | unchanged | unchanged | 200 gains `ETag: PackRevisionETag` |

## Rules

- **Check bodies** are the archive media types a registration takes. An archive that cannot be opened is a 200 with a
  `content` problem. A body over 32 MiB is 413, and a media type that is no archive is 415.
- **Busy**: 503 with `Retry-After` when both places are taken. A body that is still arriving takes no place, as for a
  registration.
- **Registration switched off** does not switch checks off.
- **Download**: `Accept` picks `application/gzip` (also for `*/*`) or `application/zip`, and every answer carries
  `Vary: Accept`. The `ETag` is the quoted pack revision and `If-None-Match` is honoured, as `getPackDocument` does. A pack whose
  archive is over 32 MiB is 409 with the code `pack_archive_too_large`, in a problem schema of this operation alone.
- **`templateName`** is one path segment, escaped as `skeletonName` is. A Mission Type's template is not found here; its
  skeleton read serves it.
- **Links**: `getPack` gains `archive`. A referenced template gains `artifact` and, under an activation, `effective-artifact`.

## Scenarios, written first

1. A reader checks a valid draft; the offering is unchanged.
2. Three faulty items give three problems in one answer.
3. A draft item that names a missing item, and a draft pack that names a missing pack.
4. A draft whose `pack.yaml` cannot be read lists what was not checked.
5. A second item check on the same stored pack is not refused for its version.
6. A modifier's token, which lacks `offering:read`, is refused 403.
7. Each format downloads and registers again as `unchanged`; two downloads are the same bytes; a known revision is 304.
8. An unknown pack, an `Accept` that is not offered, and an archive over the limit.
9. A tactic's suggested pack-level template is linked and read, by pack and by activation; a Mission Type's links its skeleton.
10. Each list page's `ETag` equals `getPack`'s, stays when another pack changes and moves when this one does.
11. A matching `If-None-Match` still answers 200 on the four reads.
