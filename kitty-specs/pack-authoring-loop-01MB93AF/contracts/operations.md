# Operations this Mission adds or changes

The contract files are written in the implementation, scenarios first. This page fixes what the review judges.

| Operation | Method and path | Scope | Answers |
|---|---|---|---|
| `checkPackDraft` | `POST /packs/{packId}/checks/pack` | `offering:read` | 200 `PackCheck`; 400, 401, 403, 413, 415, 500, 503 |
| `checkPackItemsDraft` | `POST /packs/{packId}/checks/items` | `offering:read` | as above, and 404 `pack_not_found` |
| `getPackArchive` | `GET /packs/{packId}/archive` | `offering:read` | 200 archive; 304, 400, 401, 403, 404, 406, 409, 500 |
| `getPackTemplate` | `GET /packs/{packId}/templates/{templateName}` | `offering:read` | 200 `PackTemplate` with the pack revision as `ETag`; 400, 401, 403, 404 `artifact_not_found`, 500 |
| `getEffectiveTemplate` | `GET /activations/{activationId}/templates/{templateName}` | `activation:read` | as above, with 304 and the `ETag` of the activation's skeleton read |
| `listPackArtifacts` (changed) | unchanged | unchanged | 200 gains `ETag: PackRevisionETag` |

## Rules

- **Check bodies** are the archive media types a registration takes. An archive that cannot be opened is a 200 with a
  `content` problem. A body over 32 MiB is 413, and a media type that is no archive is 415. An item archive holds
  pack-relative paths, with no directory around them; a file the pack would not hold is a problem there.
- **Busy**: 503 with `Retry-After` when four bodies are arriving or two checks run. 503 `pack_storage_full` when there is no
  room, or the staging area cannot be written. These places are not the registration's.
- **Registration switched off** does not switch checks off.
- **Download**: `Accept` picks `application/gzip` (also for `*/*`) or `application/zip`, and every answer carries
  `Vary: Accept` and the 200 the source fingerprint. The `ETag` is the quoted pack revision; `If-None-Match` is honoured while
  the pack's manifest is current. `Range` is ignored. An archive a registration would refuse for its size, its number of files
  or a file name is 409 `pack_archive_refused` (without the code in a 0.3.1).
- **`templateName`** is one path segment, escaped as `skeletonName` is, and long enough for every path a pack can hold.
- **Links**: `getPack` gains `archive`. A referenced template gains `artifact` and, under an activation, `effective-artifact`.

## Scenarios, written first

1. A reader checks a valid draft; the offering is unchanged.
2. Three faulty items give three problems in one answer.
3. A draft item that names a missing item, and a draft pack that names a missing pack.
4. A draft whose `pack.yaml` cannot be read lists what was not checked.
5. A draft item is not refused for the stored pack's version; a fault the stored pack already has is listed apart; a draft
   manifest is refused; a replaced item that drops something another pack names is a problem.
6. A modifier's token, which lacks `offering:read`, is refused 403.
7. Each format downloads and registers again as `unchanged`, also after an item was written into the pack; two downloads are
   the same bytes; a known revision is 304. A pack placed by hand downloads, and its known revision is not 304.
8. An unknown pack, an `Accept` that is not offered, and an archive over the limit.
9. A tactic's suggested pack-level template is linked and read, by pack and by activation; a Mission Type's too.
10. Each list page's `ETag` equals `getPack`'s, stays when another pack changes and moves when this one does.
11. A matching `If-None-Match` still answers 200 on the four reads.
