# Quickstart: see a local modification and restore the release

1. **Register the release.** `PUT /packs/acme` with the `1.0.0` archive, then poll until it ends. `GET /packs/acme`
   answers `"registrationState": "registered"`, with `registeredRevision` equal to `revision`.
2. **Edit it piecemeal.** `PUT /packs/acme/artifacts/directive/A` with `If-Match`. The answer carries `notices`, and
   `notices.activationsAffected` names the activations whose in-force set changed.
3. **See it.**
   - `GET /packs/acme` answers `"registrationState": "modified"`. `registeredRevision` is still what was recorded for
     `1.0.0`, and `revision` has moved.
   - `GET /offering` and `GET /activations/{id}/packs` answer `modified` for `acme`, and the latter's `ETag` changes.
4. **Restore the release.** `PUT /packs/acme` with the same `1.0.0` archive. The job succeeds with `outcome:
   replaced` and `previousVersion: 1.0.0`, and the pack reads `registered` again. A `1.0.0` archive with any other
   content is still refused `409 pack_version_conflict`.
5. **A pack placed as files.** It reads `unrecorded`, with no `registeredRevision`. After its first granular write it
   reads `modified`. Uploading the files as they were placed, at the same version, restores it.
