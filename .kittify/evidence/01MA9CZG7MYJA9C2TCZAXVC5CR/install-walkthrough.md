# Install walk-through of Run the service, 2026-12-20 (Ops 01MA9CZG7MYJA9C2TCZAXVC5CR, 01MA9E3YXKXD3FYXSFP26K5W6F)

I followed the guide `docs/guides/run-the-service.md` from branch `docs/install-guide-qualified` as a user would, in an
empty directory, with published assets only. I built nothing from a checkout.

This file records the run of 09:57 to 09:59 UTC, made for Op `01MA9E3YXKXD3FYXSFP26K5W6F` after review. It replaces
the first recorded run (09:43 UTC). The first run started the JVM with the JVM option variables of the session set,
which `scripts/release/smoke-service.sh` removes on purpose. `evidence.md` beside this file is the copy that the
Spec Kitty CLI wrote when Op `01MA9CZG7MYJA9C2TCZAXVC5CR` closed. It records that first run, and this file supersedes
it.

## Setting

- **When:** 2026-12-20, 09:57 to 09:59 UTC.
- **OS:** Ubuntu 24.04.5 LTS, Linux 6.18.44 x86_64, in a cloud session container. Tools: `curl` 8.5.0, `jq` 1.7,
  `gh` 2.89.0.
- **Java:** Eclipse Temurin 25.0.5+8 (`openjdk version "25.0.5" 2026-10-20 LTS`).
- **Environment of the JVM:** the session's shell sets `JAVA_TOOL_OPTIONS` (a proxy and a trust store) and
  `_JAVA_OPTIONS` (a diagnostic flag).
  - Every `java` call ran as `env -u JAVA_TOOL_OPTIONS -u _JAVA_OPTIONS java ...`, so the JVM read neither variable.
    `smoke-service.sh` removes these and `JDK_JAVA_OPTIONS`, which this session does not set. The proof:
    - `java -version` printed no `Picked up` line.
    - The four service logs hold no `Picked up` line.
  - The downloads (`curl`, `gh`) went through the session's HTTPS proxy. The service itself made no outbound call.
- **Service:** release `service-v0.1.0-rc.6`.
  - Its tag is at commit `956ec7184b01d8a7f8870b68bd0c58df82a4d906`. It was published 2026-12-20 at 01:23 UTC.
  - The jar is `spec-kitty-charter-service-0.1.0-rc.6.jar`, SHA-256
    `05cb0003120bcc15d450b9e838b9f0f3378fcfba558ef6bbffd06cce8f474b59`.
- **Packs:** Open Packs release `v0.2.1`, at commit `dd87e94ebf2db51321a05adb715a7bd730326b61`. It was the highest `v*`
  tag of `open-kitty/open-packs` on 2026-12-20 (`git ls-remote --tags` lists `v0.1.0`, `v0.2.0` and `v0.2.1`).
  Archive digests:

  | Archive | SHA-256 |
  |---|---|
  | `architecture-v0.2.1.tar.gz` | `6ded2f69a3dae832c1075fb146bdd08c5dae14ee852fb503c7ff2b4a62aaac86` |
  | `built-in-v0.2.1.tar.gz` | `9e14f8184b2a15923c63fd93a33a65afe4b3f917008d23c4beb3cadea741159d` |
  | `foundation-v0.2.1.tar.gz` | `c8ce86d9a3cc294f1e356fe702ba769876038bc0a5bc3d49131b70030036f630` |
  | `planning-analysis-v0.2.1.tar.gz` | `83d0a0df50276060d166a1bc9bd10e8a4d60754892eda384a7d6d9bc09684fea` |
  | `python-v0.2.1.tar.gz` | `a6784b22f7269d06ff8c4bb5618dd92d655c13565d0ff7406db5500e3ffc3a69` |
  | `refactoring-v0.2.1.tar.gz` | `5776d7fe238683863987e67e51a21ea7115dde4da3b0ed79f3c32ec6b94f4282` |
  | `testing-v0.2.1.tar.gz` | `7044526db59e1723e3559711d3c80aa86abb68c97b29fc9f6e30d1bf5ad8d4dc` |
  | `writing-v0.2.1.tar.gz` | `125bfe05308b647988564719bb9c7a3426079ac0c20a29b8980bbcbf8805613a` |

## How it was run

- **Script:** I copied the guide's commands into one bash script and ran it with `bash -v`, which prints each line
  before its output.
- **Harness changes:** the guide runs the service in one terminal and sends requests from a second. The script
  instead:
  - runs the service in the background and waits for its port;
  - prefixes each `java` call as above;
  - stops the service with `kill -TERM $pid; wait $pid; echo "stopped: $?"` in place of Ctrl-C (exit 143).
- **Marking:** the harness lines and the extra checks carry the `# harness` comment. Every other command is the
  guide's text.
- **Raw output:** `walkthrough-transcript.txt` beside this file is the untrimmed output, with the working directory
  replaced by `<dir>`.

## Result

| Step (guide section) | Result |
|---|---|
| Download the jar and `SHA256SUMS`, then `sha256sum --check` | pass |
| `gh attestation verify` of the jar | pass, exit 0. Run without a terminal it wrote 0 bytes to stdout and 0 to stderr (harness line); the guide's `&& echo verified` printed `verified` |
| Make the token, then start on a new configuration root | pass; the log says the packs directory does not exist yet |
| `GET /info` | pass: `serviceVersion` `0.1.0-rc.6`, `contractVersion` `0.2.0-rc.6`, `packsContractVersion` `0.1.0-rc.3` |
| `GET /api/v1/` | pass: links `activations`, `artifacts`, `info`, `kinds`, `offering`, `self` and `service-desc`; no `packs` link |
| `GET /api/v1` (harness) | `308` to `/api/v1/` |
| `GET /offering` on the empty root | pass: `[]` |
| Download and check the seven built-in archives, then place them | pass |
| Restart, then `GET /offering` | pass: seven packs, all `built-in` |
| Create an activation over `built-in`, apply preset `minimal`, read the `implement` context | pass: `201`; the preset adds five directives, one tactic and `software-dev`; the context holds six artifacts |
| The activation's `artifacts` link, with `kind=directive&state=active` | pass: five directives, `active`, reason `selected` |
| Profile selection before any selection (harness) | `[{"id":"generic-agent","fit":"fallback"}]`, as the guide says |
| Select `implementer-ivan`, then read profile selection | pass: change `added`; candidate `implementer-ivan`, fit `primary` |
| Register with registration off (harness) | `503 pack_source_unavailable`; the detail names `charter.registration.enabled=true` |
| Restart with registration on, then register `python` with `PUT /packs/python` | pass: `202` `pending`, then `succeeded` with outcome `created` |
| Read `python` | pass: `org`, `3.0.0`, five artifacts; the offering lists eight packs; the pack is stored under `charter/packs/python/` |
| Register a built-in pack (harness, polled until done) | `pending`, then `refused`: `409 registration_conflict`, "A built-in pack is read-only; only org and project packs are registered." |
| Register the project-pack example | pass: reads back as `project`, `0.1.0` |
| Restart (harness), then `GET /packs/python` and the `implement` context | pass: `python` is still served (`org`, `3.0.0`); the context is unchanged |

**Compared with the first recorded run:** no step's result differed without the JVM option variables.

**Guide corrections found by the walk-through:** none in the commands as rewritten. I wrote the commands from a first,
unrecorded pass of the same steps (09:38 to 09:41 UTC, same assets). That pass found three things:

- `gh attestation verify` prints nothing of its own without a terminal.
- A release archive, with its top-level pack directory, registers by `PUT` as it is.
- A registration status carries its outcome under `result.outcome`.

**Not covered:**

- The other registration sources (filesystem, https archive, git).
- Adding the project pack to an activation.
- Linux arm64, macOS and Windows.

The `.sha256` files of the Open Packs archives come from the same release as the archives. They prove that the
download is complete, not where it came from. No attestation of Open Packs assets was checked.

## Transcript (trimmed)

Long JSON lines are cut. Each `java` line ran with the `env -u JAVA_TOOL_OPTIONS -u _JAVA_OPTIONS` prefix, written as
`[env -u ...]` here.

```text
$ v=0.1.0-rc.6
$ base=https://github.com/open-kitty/spec-kitty-charter/releases/download/service-v$v
$ curl -fsSLO "$base/spec-kitty-charter-service-$v.jar"
$ curl -fsSLO "$base/SHA256SUMS"
$ sha256sum --check --ignore-missing SHA256SUMS
spec-kitty-charter-service-0.1.0-rc.6.jar: OK
$ gh attestation verify ... > att.out 2> att.err; echo "exit=$? stdout_bytes=... stderr_bytes=..."   # harness
exit=0 stdout_bytes=0 stderr_bytes=0
$ gh attestation verify "spec-kitty-charter-service-$v.jar" --repo open-kitty/spec-kitty-charter \
  --signer-workflow open-kitty/spec-kitty-charter/.github/workflows/service-release.yml \
  --source-ref "refs/tags/service-v$v" && echo verified
verified
$ (umask 077 && openssl rand -hex 32 > token)
$ CHARTER_TOKEN="$(cat token)" [env -u ...] java -jar spec-kitty-charter-service-0.1.0-rc.6.jar \
  --configRootLocation="$PWD/charter" --server.port=18080 > start-1.log 2>&1 &   # harness: & and log
$ grep -o 'Packs are read from.*' start-1.log                # harness
Packs are read from <dir>/charter/packs/<pack>/ (...). It does not exist yet, so no pack is served: ...
$ auth="Authorization: Bearer $(cat token)"
$ api=http://127.0.0.1:18080/api/v1
$ curl -sS -H "$auth" "$api/info" | jq '{serviceVersion, contractVersion, packsContractVersion}'
{ "serviceVersion": "0.1.0-rc.6", "contractVersion": "0.2.0-rc.6", "packsContractVersion": "0.1.0-rc.3" }
$ curl -sS -H "$auth" "$api/" | jq '._links | keys'
[ "activations", "artifacts", "info", "kinds", "offering", "self", "service-desc" ]
$ curl -sS -H "$auth" "$api/offering" | jq -c .packs
[]
$ kill -TERM $pid; wait $pid; echo "stopped: $?"            # harness: Ctrl-C
stopped: 143
$ op=https://github.com/open-kitty/open-packs/releases/download/v0.2.1
$ (download loop of the guide) ; (cd downloads && sha256sum --check *.sha256)
architecture-v0.2.1.tar.gz: OK
built-in-v0.2.1.tar.gz: OK
foundation-v0.2.1.tar.gz: OK
planning-analysis-v0.2.1.tar.gz: OK
refactoring-v0.2.1.tar.gz: OK
testing-v0.2.1.tar.gz: OK
writing-v0.2.1.tar.gz: OK
$ mkdir -p charter/packs
$ for a in downloads/*-v0.2.1.tar.gz; do tar -xzf "$a" -C charter/packs; done
$ (restart, as above)
$ curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, level}]'
[{"packId":"foundation","level":"built-in"}, ... ,{"packId":"built-in","level":"built-in"}]   (seven)
$ (PUT /activations/my-project over built-in); head -1 created.txt
HTTP/1.1 201
$ (PUT .../presets/minimal) | jq -c '[.applied[] | "\(.kind) \(.artifactId)"]'
["directive DIRECTIVE_001","directive DIRECTIVE_010","directive DIRECTIVE_024","directive DIRECTIVE_028",
 "directive DIRECTIVE_030","mission_type software-dev","tactic acceptance-test-first"]
$ (GET .../actions/implement/context) | jq -c '[.artifacts[] | .artifactId]'
["DIRECTIVE_001","DIRECTIVE_010","DIRECTIVE_024","DIRECTIVE_028","DIRECTIVE_030","acceptance-test-first"]
$ (the activation's artifacts link, kind=directive&state=active)
{"artifactId":"DIRECTIVE_001","state":"active","reason":"selected"}   (and four more)
$ (GET .../actions/implement/profile-selection)               # harness: before any selection
[{"id":"generic-agent","fit":"fallback"}]
$ (PUT .../selections/agent_profile/implementer-ivan) | jq .applied
[ { "kind": "agent_profile", "artifactId": "implementer-ivan", "change": "added" } ]
$ (GET .../actions/implement/profile-selection)
[ { "id": "implementer-ivan", "fit": "primary" } ]
$ (PUT /packs/foundation, registration off)                     # harness
{"status":503,"code":"pack_source_unavailable","detail":"Registration is switched off: set
charter.registration.enabled=true (env CHARTER_REGISTRATION_ENABLED=true)."}
$ (restart with --charter.registration.enabled=true)
$ (download python-v0.2.1, sha256sum --check)
python-v0.2.1.tar.gz: OK
$ curl -sS -D headers ... -X PUT --data-binary @downloads/python-v0.2.1.tar.gz "$api/packs/python" | jq .state
"pending"
$ curl -sS -H "$auth" "http://127.0.0.1:18080$status" | jq -c '{state, outcome: .result.outcome, problem}'
{"state":"succeeded","outcome":"created","problem":null}
$ curl -sS -H "$auth" "$api/packs/python" | jq -c '{packId, level, version}'
{"packId":"python","level":"org","version":"3.0.0"}
$ (PUT /packs/foundation, registration on; poll until done)     # harness
"pending"
{"state":"refused","problem":{"status":409,"code":"registration_conflict",
 "detail":"A built-in pack is read-only; only org and project packs are registered."}}
$ (the project-pack example of the guide, verbatim; then GET /packs/my-project)
{"packId":"my-project","level":"project","version":"0.1.0"}
$ (restart, without registration)                               # harness
$ grep -c 'Picked up' start-*.log                               # harness
start-1.log:0  start-2.log:0  start-3.log:0  start-4.log:0
$ curl -sS -H "$auth" "$api/packs/python" | jq -c '{packId, level, version}'
{"packId":"python","level":"org","version":"3.0.0"}
$ (GET .../actions/implement/context)
["DIRECTIVE_001","DIRECTIVE_010","DIRECTIVE_024","DIRECTIVE_028","DIRECTIVE_030","acceptance-test-first"]
```

## The release's jar journey for rc.6

Release run 50561852706 (`service-release.yml`, tag `service-v0.1.0-rc.6`) passed `jar-journey` on four platforms:
linux-x64, linux-arm64, windows-x64 and macos-arm64. The first three gate a release; macOS is only reported.

Each journey runs `scripts/release/smoke-service.sh` under bash, on the jar the build produced, with a smoke pack. It
does none of the following:

- download the release;
- check digests or attestations;
- use Open Packs content;
- follow the guide.

## Checked after the landing review (2026-12-20, 11:10 UTC)

The landing squad asked for two commands the walk-through did not record. Both ran on the same released jar, with
`env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS`, over a copy of the walk-through's configuration root
(port 18090):

- **Adding a pack to an activation** (the guide's step 5 of "Register an org pack"): before, `.config.packs` was
  `[{"packId":"built-in"}]`; the `PUT` of the bare config with `If-Match` answered `200`; after, it was
  `[{"packId":"built-in"},{"packId":"python"}]`.
- **The status poll loop** (step 3), with registration on: the `PUT` answered `"pending"`, and the loop printed
  `{"state":"succeeded","outcome":"unchanged","problem":null}` (`unchanged`, since that copy already held `python`).
