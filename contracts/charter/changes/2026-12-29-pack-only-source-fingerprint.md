### Breaking

- **The source fingerprint covers pack files only** (issue #127). The shape does not change.
  - `Charter-Source-Fingerprint` and `ServiceInfo.sourceFingerprint` no longer cover `config.yaml` and `charter.yaml` of a
    project configuration directory. A service that had no such directory configured answers the same value as before.
  - The property `charter.project-config-dir` is gone. A service that still sets it starts and ignores it, under the
    container profile too. Remove it.
  - No read is refused any more with `pack_unreadable` or `stale_input` because of one of those two files.
  - `governanceFingerprint` does not change.
