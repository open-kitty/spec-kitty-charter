---
okf_version: "0.2"
title: The YAML dump builds its scalar resolver once
description: The packs storage layer's dump schema compiled its resolver patterns again for every scalar it wrote; it now builds the resolver once and shares it. The bytes are unchanged.
doc_status: active
updated: 2026-12-23T00:00:00Z
type: Changelog
kind: Changelog
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you change how the packs storage layer quotes or resolves a scalar when it writes YAML.
---

# 2026-12-23 — The YAML dump builds its scalar resolver once

**Every pack file and graph shard the service writes is dumped with less work, and its bytes are unchanged**
([#866](https://github.com/open-kitty/spec-kitty-charter/issues/866)).

**The cause.** The dump schema (`Yaml.dumpSchema()`, used by `YamlDumpEmitter`, `GraphShardWriter` and
`GraphDocumentYaml`) built a new resolver each time it was asked for one, compiling seven patterns. snakeyaml-engine
3.2 asks for it twice for each scalar it writes, so each scalar cost fourteen pattern compilations. The cost was
CPU time and short-lived garbage. Nothing was retained.

**The fix.** The patterns are `static final`, and each schema, the dump schema and the loading schema, builds its
resolver once and shares it across dumps and threads. Once it is built, a snakeyaml-engine resolver only reads its
table of patterns (a `java.util.regex.Pattern` is safe to share), and nothing adds to the table after it is built.

**The same output.** `YamlDumpSchemaResolutionTest` pins what each schema resolves a plain scalar as, and the exact
text of a dump that quotes every YAML 1.1 form. It was written and passed before the change. It also checks that the
loading schema never reads the dump's YAML 1.1 forms once the dump resolver is built. The storage round-trip tests
pass unchanged.

**Observed, not a budget.** One machine, one 400-entry document (about 4,000 scalars), the mean of 50 dumps after
warm-up: 85.8 ms and 249 MiB allocated per dump before, 6.0 ms and 4.1 MiB after.
