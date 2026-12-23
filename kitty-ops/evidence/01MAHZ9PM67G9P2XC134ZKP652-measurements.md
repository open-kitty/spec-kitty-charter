# Op 01MAHZ9PM67G9P2XC134ZKP652: measurements (2026-12-23)

An observation for #866, not a budget. Charter bf67d94 (before) and the change on `fix/866-dump-resolver-once`
(after), on a cloud container with 4 cores, through `./gradlew :packs:test`. The harness was a throwaway JUnit test,
not committed. It built a `YamlDumpEmitter` document with `schema_version` and 400 `terms` entries of five string
fields each (about 4,000 scalars, keys included) and dumped it 30 times to warm up. It then timed 50 dumps on one
thread, with `System.nanoTime` for the time and `ThreadMXBean.getCurrentThreadAllocatedBytes` for the allocation.

| | ms per dump | allocated per dump |
|---|---|---|
| Before | 85.77 | 254,821.8 KiB |
| After | 5.96 | 4,196.5 KiB |

One run each, on a shared machine. Read the ratio, not the absolute figures.
