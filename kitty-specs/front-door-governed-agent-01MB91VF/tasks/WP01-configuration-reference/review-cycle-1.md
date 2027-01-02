---
affected_files: []
cycle_number: 1
mission_slug: front-door-governed-agent-01MB91VF
reproduction_command:
reviewed_at: '2027-01-01T18:18:42Z'
reviewer_agent: claude::reviewer-renata
wp_id: WP01
---

# WP01 review 1 (reviewer-renata, in-session subagent): changes requested

No HIGH. Every row matches the code for all 25 keys; the test cannot pass vacuously.

1. MEDIUM, `service/deployable/build.gradle.kts`: `compileJava` takes `processResources` as an absolute-path input; breaks cache reuse and recompiles on any resource change. Use `additionalMetadataLocations` and one RELATIVE input.
2. MEDIUM, page and test Javadoc: "the build fails until you do" holds only for record keys; an undeclared `@Value`/`getProperty` key is missed on both sides. Say so; scan `${charter.` placeholders.
3. MEDIUM, page "How to set a key": a property file beside the jar outranks the config-tree secrets (Spring config-data order).
4. MEDIUM, page `charter.container.secrets-dir` row: "only this environment-variable form works" is wrong (verified: all three spellings start).
5. LOW, page: secrets-dir cannot itself be a secret file; a file for another key stops the start.
6. LOW, test: wrong cell count gives an unhelpful IndexOutOfBounds; assert the count.
7. NIT, service-build.md: "no gate is relaxed anywhere else" contradicted by the new paragraph; no sunset stated.
8. NIT, test: `putIfAbsent` hides a conflicting second declaration. Pre-existing: `@Value` fallbacks repeat `/api/v1` and `1MB` at about 17 sites.

Decided, not changed: the env-var column stays unchecked; two spellings bind for several keys (verified for `charter.api.base-path`, `charter.insecure-no-token`), and the page names the one the guides use.
