# :deployable:test heap: measurements (Op 01MAHP9DV8VA4JSSQY9Z493TTQ, 2026-12-23)

Machine: cloud container, 4 CPU, 16 GB, Temurin 25.0.5, Gradle 9.8.1. Method: `-Xlog:gc` on the forked test JVM
(through JAVA_TOOL_OPTIONS), `jcmd GC.class_histogram` and `GC.heap_dump`, dominator sizes computed with
org.gridkit.jvmtool:hprof-heap 0.16. "Live set" is the heap after a full collection.

## The test JVM's limit
Command line of the live worker: `-Xmx512m`; VM flag MaxHeapSize=536870912; G1. The build set no maxHeapSize, so
this is Gradle's default for a test worker on any machine.

## CI failures of #859 (run 51340270886, head 7271c3ac0)
- attempt 1, job 158611516246: OOM 11.9 min into :deployable:test, in snakeyaml ScannerImpl.scanBlockScalar under
  PackRoundTrip.run (PackDoctorMain.verdict).
- attempt 2, job 158636474950: OOM 9.7 min in, in Pattern.compile under Yaml11SafeDumpSchema.getScalarResolver
  (PackRemediation.remediate).
- main 1cb1a2344, job 158531771726 (passed): :deployable:test ran 18.7 min.

## Runs here
| Run | Tree | Heap | Test JVM | Full GCs | Time in full GC | Live set | Tests |
|---|---|---|---|---|---|---|---|
| 1 | 7271c3ac0 | 512 MB | 982 s | 1,579 | 592 s | 496 MB from 285 s on | 2,857 pass |
| 2 | + import held by SoftReference | 512 MB | 375 s | 7 | 2 s | import kept softly, ~465 MB at the end | 2,857 pass |
| 3 | + import released in @AfterAll | 512 MB | 387 s | 10 | 5 s | 356-377 MB late; 487 MB during the third import | 2,857 pass |
| 4 | run 3 + context cache maxSize=4 | 512 MB | 386 s | 5 | 3 s | 107-180 MB; 267-287 MB during an import | 2,857 pass |
| 6 | main abda688, unchanged (stopped at 581 s) | 512 MB | >581 s | 527 by then | 181 s by then | 491-492 MB from 390 s on | not finished |
| 7 | main abda688 + the fix, `:deployable:check` | 650 MB | 331 s | 3 | 1 s | 161 MB during PackDoctorReportContractTest | 2,841 pass |

Runs 3, 4 took a class histogram each minute, which forces a full collection; those are not counted above.
Run 5 (the fix on main at 512 MB, beside run 6) is void: the container's memory limit killed its Gradle daemon.
Run 6 ran beside run 5 until that point, so its times are under contention; its live set is not affected.

## What filled the heap (run 1, dump at 436 s, live set 496 MB)
- com.tngtech.archunit.core.domain.JavaClasses, 1 instance: retains 188,891,823 bytes.
- org.springframework.beans.factory.support.DefaultListableBeanFactory, 23 instances: retain 249,365,409 bytes,
  5.3 to 23.4 MB each, most about 11 MB (a JsonMapper's serializer cache is about 10 MB of each).
- org.junit.platform.suite.engine.SuiteEngineDescriptor (Cucumber's features and pickles): 24,480,503 bytes.
- Per-class timing, run 1: PackDoctorReportContractTest's nested classes took 633 s of the 995 s of test time
  (52.9 + 330.4 + 25.7 + 181.9 + 42.1); in run 4 the two longest took 13.4 s and 8.0 s.

## After the fix (run 7, histogram during PackDoctorReportContractTest)
- DefaultListableBeanFactory: 4 instances. Context cache statistics at the end: size 4, maxSize 4, missCount 26
  (23 without the bound).
- com.tngtech.archunit JavaClass / JavaClasses: 0 instances; ArchUnit's static caches (resource names,
  descriptors): 1.5 MB.
- Total live: 161 MB.

## Not measured
- The fix under CI's load: the pull request's own Service / verify run is that measurement.
- Main's full baseline run time (stopped at 581 s once the plateau was shown).
