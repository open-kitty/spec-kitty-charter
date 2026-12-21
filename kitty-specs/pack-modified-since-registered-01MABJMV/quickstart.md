# Quickstart: see a local modification and restore the release

1. **Register the release.** `PUT /packs/acme` with the `1.0.0` archive, then poll until it ends.
   `GET /packs/acme` answers `"modifiedSinceRegistered": false`, with `registeredRevision` equal to `revision`.
2. **Edit it piecemeal.** `PUT /packs/acme/artifacts/directive/A` with `If-Match`. The answer carries `notices`, and
   `notices.activationsAffected` names the activations whose in-force set changed.
3. **See it.**
   - `GET /packs/acme` answers `"modifiedSinceRegistered": true`. `registeredRevision` is still the release, and
     `revision` has moved.
   - `GET /offering` and `GET /activations/{id}/packs` answer `true` for `acme`.
4. **Restore the release.** `PUT /packs/acme` with the same `1.0.0` archive. The job succeeds with `outcome:
   replaced` and `previousVersion: 1.0.0`, and the pack reads `false` again. A `1.0.0` archive with any other content
   is still refused `409 pack_version_conflict`.
5. **A pack placed as files.** It reads `false`, with no `registeredRevision` (unrecorded). After its first granular
   write it reads `true`, and the content it had before that write is the one a restore takes it back to.
