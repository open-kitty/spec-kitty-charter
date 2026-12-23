---
okf_version: "0.2"
title: The service's tests release what they hold, and no longer fill the test JVM's heap
description: The deployable test JVM held an ArchUnit import and every Spring context until it ended, filling its 512 MB heap; both are now released after use. The heap is 650 MB.
doc_status: active
updated: 2026-12-23T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/service-build
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you add an architecture test or a @SpringBootTest to the deployable module, or a run of :deployable:test is slow or runs out of heap.
---

# 2026-12-23 — The service's tests release what they hold, and no longer fill the test JVM's heap

**`:deployable:test` no longer runs at the limit of its heap.** Pull request
[#859](https://github.com/open-kitty/spec-kitty-charter/pull/859) failed `Service / verify` twice with
`OutOfMemoryError: Java heap space`, in pack-doctor's in-process tests. Nothing in that pull request held memory:
the module's one test JVM was already full.

**The cause.** Every test class of the module runs in one JVM, whose heap was Gradle's default for a test worker,
512 MB. A heap dump on the failing commit showed what filled it, long after the tests that needed it had finished:

- **189 MB: one ArchUnit import** of every production class, kept in a `static final` field until the JVM ended.
  It grows with every production class.
- **249 MB: 23 Spring application contexts**, about 11 MB each. Spring's test context cache keeps up to 32 until the
  JVM ends. It grows with every new `@SpringBootTest` configuration.

From the fifth minute the live set stayed at 496 MB, and the tests that run last, pack-doctor in process over the
example packs, worked in what was left. A CI runner busy with the other modules' tests ran out of heap there.

**The fix releases both when their tests are done:**

- A test class imports the production classes in `@BeforeAll` (`ServiceClasses.importMain()`) and sets its field to
  `null` in `@AfterAll`. Each of the three classes pays for its own import, a few seconds.
- The test context cache keeps the four most recently used contexts
  (`service/deployable/src/test/resources/spring.properties`). The run starts 26 contexts where it needs 23.

**Measured** on the failing commit, on a quiet 4-core machine, at 512 MB:

| | Before | After |
|---|---|---|
| Test JVM run time | 982 s | 386 s |
| Full collections | 1,579 (592 s) | 5 |
| Live set | 496 MB | 107 to 180 MB; 287 MB during an import |
| Tests passed | 2,857 | 2,857 |

**The heap is now 650 MB**, set in `service/deployable/build.gradle.kts`, for safety (the Operator, 2026-12-23). It
is not what fixes the run: the figures above are at 512 MB.

**If the run fills its heap again**, something is held after its use: find it with a heap dump before the limit is
raised. [Building the service](/guides/service-build/#run-everything) says what a new test class must release.
