# Survivor lists: provenance

These lists come from a **local PIT run at `2a2fba2`** (`origin/main` on 2026-12-20), on a 4-core container, made for
Operation Canary. They are not the CI reports, and no floor was measured from them.

- **Format.** The first line is each module's status counts. Every other line is one mutant: status (`SURVIVED` or
  `NO_COVERAGE`), class, method, line, mutator, description. Lines are tab-separated.
- **Scope.** `kernel`, `missions`, `profiles`, `routing`, `activations`, `missions-edge` and `artifacts-edge` come from
  the workflow's `others` shard (`./gradlew mutationModules pitest -x :packs:pitest --continue`), each over its whole
  module group.
- **`storage-narrow.tsv`** (its first line reads `packs`) is a **narrowed** `:packs:pitest` run. It used
  `-I service/packs/pit-targets.init.gradle` and
  `-Dpit.classes=…infra.storage.PackCommitStore*,…StorageRootLocations*,…ScalarWriter*`, against the module's own target
  tests. It is not the `infra.storage` group: it covers 386 of that group's mutants.
