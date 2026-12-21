# Quickstart: register, edit, see, restore and remove a built-in pack

1. **Register the foundation.** `PUT /packs/built-in` with the archive of a pack whose `pack.yaml` declares
   `pack_level: built-in`, then poll until it ends: `succeeded`, outcome `created`. `GET /packs/built-in` answers
   `level: built-in` and `registrationState: registered`. Register the packs that depend on it after it.
2. **Edit it piecemeal.** `PUT /packs/built-in/artifacts/directive/{id}` with `If-Match`. It is written as into any
   pack, and the answer carries the notices.
3. **See it.** `GET /packs/built-in`, `GET /offering` and `GET /activations/{id}/packs` answer `modified`.
4. **Restore it.** `PUT /packs/built-in` with the same archive: `replaced`, with `previousRegistrationState: modified`;
   the pack reads `registered` again.
5. **Remove it.** `DELETE /packs/built-in` with `If-Match`: `204` when nothing depends on it, `409
   pack_has_dependents` while a pack or an activation does.
6. **A pack the service does not own** (linked from outside the configuration root, in a pack domain linked out, or outside the writable root) is
   refused on every write path, whatever its level, as before.
