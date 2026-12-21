# Install walk-through of Run the service on rc.7, 2026-12-21 (Op 01MAC8TF4X84EYJ34HH095NB60)

The Operator ruled "Re-qualify on rc.7". I followed the guide `docs/guides/run-the-service.md`, with its version moved
to `0.1.0-rc.7`, as a user would, in an empty directory, with published assets only. I built nothing from a checkout.
The method is the one of the rc.6 qualification (`.kittify/evidence/01MA9CZG7MYJA9C2TCZAXVC5CR/install-walkthrough.md`).

## Setting

- **When:** 2026-12-21, 12:24 to 12:27 UTC.
- **OS:** Ubuntu 24.04.5 LTS, Linux 6.18.44 x86_64, in a cloud session container. Tools: `curl` 8.5.0, `jq` 1.7,
  `gh` 2.89.0.
- **Java:** Eclipse Temurin 25.0.5+8 (`openjdk version "25.0.5" 2026-10-20 LTS`,
  `OpenJDK Runtime Environment Temurin-25.0.5+8 (build 25.0.5+8-LTS)`), the JVM on the session's `PATH`.
- **Environment of the JVM:** every `java` call ran as `env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS
  java ...`, as `scripts/release/smoke-service.sh` does, so the JVM read none of these variables. `java -version` and
  the four service logs hold no `Picked up` line, nor does pack-doctor's standard error. The downloads (`curl`, `gh`)
  went through the session's HTTPS proxy. The service itself made no outbound call.
- **Service:** release `service-v0.1.0-rc.7`.
  - Its tag is at commit `40c66b7e1f1e4668276b15462c84c90f44e14f52`. It was published 2026-12-21 at 12:21 UTC, as a
    pre-release.
  - The jar is `spec-kitty-charter-service-0.1.0-rc.7.jar`, SHA-256
    `c0bb087088462a73507c434b454df0c3fb71978a11fce8fa74d5e18975fe0f1a`.
  - The pack-doctor jar is `pack-doctor-0.1.0-rc.7.jar`, SHA-256
    `c03f057c25116751f8858ea225af1089d1a54b830eb13e540a0926ba69483090`.
- **Packs:** Open Packs release `v0.2.1`, at commit `dd87e94ebf2db51321a05adb715a7bd730326b61`. Its archives are
  byte-identical to the ones the rc.6 walk-through used (same SHA-256 for all eight):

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

## The Open Packs pairing

`service-v0.1.0-rc.7` reads packs contract `0.1.0-rc.4` (`GET /info`). **No Open Packs release is written for it.**

- Open Packs has three release tags, `v0.1.0`, `v0.2.0` and `v0.2.1` (`git ls-remote --tags`); `v0.2.1` is the
  highest.
- A pack declares no packs contract version; Open Packs proves its packs against the charter that `charter.lock.yaml`
  pins (charter ADR-0070). At `v0.2.0` and `v0.2.1` that pin is charter `main` at `68ec4a5f0` (2026-12-13), with no
  release tag. That commit follows `contract-packs-v0.1.0-rc.2` and precedes `contract-packs-v0.1.0-rc.3`: the packs
  are proven against neither rc.3 nor rc.4. The README names no contract version.
- Open Packs `main` (not released) pins `service-v0.1.0-rc.6`, which reads packs contract `0.1.0-rc.3`.

So the walk-through ran with `v0.2.1`, the latest release. **rc.7 accepted it:**

- the seven placed built-in packs were served and composed with no `pack_unreadable`;
- the `python` org pack and the project-pack example registered `succeeded`;
- the four service logs hold one `WARN` line, the refusal of the registration sent while registration was off (`503
  pack_source_unavailable`, a step of the guide), and no `ERROR` line; there is no version or contract warning;
- `pack-doctor-0.1.0-rc.7.jar validate --config-root ./charter --round-trip --full`, over the walk-through's
  configuration root (the seven built-in packs, `python` and `my-project`), exited `0`: nine packs, 0 violations,
  0 notices, 17 warnings. Every warning is `file_not_held`, a `README.md` or `.gitkeep` in `foundation` or `writing`
  that is not pack content ("not held, not served, not refused").

What packs contract rc.4 changes does not reach `v0.2.1`. The archives hold no `excluding:` (now refused on an agent
profile), no `expands_to:` (now structured; `target` and `args` refused) and no `requirement_kinds:` (new). The
governed read of the agent profile `implementer-ivan` answered `200` with no `excluding` member.

## How it was run

- **Script:** I copied the guide's commands into one bash script and ran it with `bash -v`, which prints each line
  before its output. A second script, run right after in the same directory, checked the assets with `gh` and ran
  pack-doctor.
- **Harness changes:** the guide runs the service in one terminal and sends requests from a second. The script
  instead:
  - runs the service in the background and waits for its port;
  - prefixes each `java` call as above;
  - stops the service with `kill -TERM $pid; wait $pid; echo "stopped: $?"` in place of Ctrl-C (exit 143).
- **Marking:** the harness lines and the extra checks carry the `# harness` comment. Every other command is the
  guide's text, with `0.1.0-rc.6` replaced by `0.1.0-rc.7`.
- **Raw output:** `walkthrough-transcript.txt` beside this file is the commands' full output (some commands cut their own output, as written), with the working directory
  replaced by `<dir>`.

## Result

| Step (guide section) | Result |
|---|---|
| Download the jar and `SHA256SUMS`, then `sha256sum --check` | pass |
| `gh attestation verify` of the jar | pass, exit 0. Run without a terminal it wrote 0 bytes to stdout and 0 to stderr (harness line); the guide's `&& echo verified` printed `verified` |
| Make the token, then start on a new configuration root | pass; the log says `Tomcat started on port 18080` and that the packs directory does not exist yet |
| `GET /info` | pass: `serviceVersion` `0.1.0-rc.7`, `contractVersion` `0.2.0-rc.7`, `packsContractVersion` `0.1.0-rc.4` |
| `GET /api/v1/` | pass: links `activations`, `artifacts`, `info`, `kinds`, `offering`, `self` and `service-desc`; no `packs` link |
| `GET /api/v1` (harness) | `308` to `/api/v1/` |
| `GET /offering` on the empty root | pass: `[]` |
| Download and check the seven built-in archives, then place them | pass |
| Restart, then `GET /offering` | pass: seven packs, all `built-in` (`built-in` 5.13.0, its six members 3.13.0) |
| Create an activation over `built-in`, apply preset `minimal`, read the `implement` context | pass: `201`; the preset adds five directives, one tactic and `software-dev`; the context holds six artifacts |
| The activation's `artifacts` link, with `kind=directive&state=active` | pass: five directives, `active`, reason `selected` |
| Profile selection before any selection (harness) | `[{"id":"generic-agent","fit":"fallback"}]`, as the guide says |
| Select `implementer-ivan`, then read profile selection | pass: change `added`; candidate `implementer-ivan`, fit `primary` |
| Governed read of `agent_profile/implementer-ivan` (harness) | `200`; no `excluding` member |
| Register with registration off (harness) | `503 pack_source_unavailable`; the detail names `charter.registration.enabled=true` |
| Restart with registration on, then register `python` with `PUT /packs/python` and the guide's poll loop | pass: `202` `pending`, then `{"state":"succeeded","outcome":"created","problem":null}` |
| Read `python` | pass: `org`, `3.0.0`, five artifacts; the offering lists eight packs; the pack is stored under `charter/packs/python/` |
| Add `python` to the activation (`GET` config, `PUT` the bare config with `If-Match`) | pass: `200`; the packs are `built-in` and `python` |
| Register a built-in pack (harness, polled until done) | `pending`, then `refused`: `409 registration_conflict`, "A built-in pack is read-only; only org and project packs are registered." |
| Register the project-pack example | pass: reads back as `project`, `0.1.0` |
| Stop, then the cleanup checks (harness) | the process ended (`kill -0` fails); a request to port 18080 is refused (`curl` exit 7); a new start on the same root is accepted, so the old process released the root's lock |
| Restart (harness), then `GET /packs/python` and the `implement` context | pass: `python` is still served (`org`, `3.0.0`); the context is unchanged |

**Compared with the rc.6 walk-through:** every step gave the same result, apart from the three versions `GET /info`
reports. No command of the guide needed a change other than the version.

**Asset checks beyond the guide (second script):**

- `gh release download service-v0.1.0-rc.7 --repo open-kitty/spec-kitty-charter` failed in this session: the session's
  GitHub access refuses GraphQL (`403`, "GitHub GraphQL is not available from Claude Code sessions"), which `gh release
  download` uses. This is a limit of the session, not of the release. I fetched the same five assets with `curl` from
  the release's download URLs into a fresh directory instead.
- `sha256sum --check SHA256SUMS` and each `.sha256` passed for both jars. The service jar is byte-identical to the one
  the walk-through downloaded.
- `gh attestation verify` of `pack-doctor-0.1.0-rc.7.jar`, with the same signer workflow and source ref: `verified`.

**Not covered:**

- The other registration sources (filesystem, https archive, git).
- Adding the project pack to an activation.
- Linux arm64, macOS and Windows.
- A pack written for packs contract `0.1.0-rc.4`: no Open Packs release is one.

The `.sha256` files of the Open Packs archives come from the same release as the archives. They prove that the
download is complete, not where it came from. No attestation of Open Packs assets was checked.

## Transcript (trimmed)

Long JSON lines are cut. Each `java` line ran with the `env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS`
prefix, written as `[env -u ...]` here.

```text
$ java -version                                              # harness
openjdk version "25.0.5" 2026-10-20 LTS
OpenJDK Runtime Environment Temurin-25.0.5+8 (build 25.0.5+8-LTS)
$ v=0.1.0-rc.7
$ base=https://github.com/open-kitty/spec-kitty-charter/releases/download/service-v$v
$ curl -fsSLO "$base/spec-kitty-charter-service-$v.jar"
$ curl -fsSLO "$base/SHA256SUMS"
$ sha256sum --check --ignore-missing SHA256SUMS
spec-kitty-charter-service-0.1.0-rc.7.jar: OK
$ gh attestation verify ... > att.out 2> att.err; echo "exit=$? stdout_bytes=... stderr_bytes=..."   # harness
exit=0 stdout_bytes=0 stderr_bytes=0
$ gh attestation verify "spec-kitty-charter-service-$v.jar" --repo open-kitty/spec-kitty-charter \
  --signer-workflow open-kitty/spec-kitty-charter/.github/workflows/service-release.yml \
  --source-ref "refs/tags/service-v$v" && echo verified
verified
$ (umask 077 && openssl rand -hex 32 > token)
$ CHARTER_TOKEN="$(cat token)" [env -u ...] java -jar spec-kitty-charter-service-0.1.0-rc.7.jar \
  --configRootLocation="$PWD/charter" --server.port=18080 > start-1.log 2>&1 &   # harness: & and log
$ grep -o 'Packs are read from.*' start-1.log                # harness
Packs are read from <dir>/charter/packs/<pack>/ (...). It does not exist yet, so no pack is served: ...
$ curl -sS -H "$auth" "$api/info" | jq '{serviceVersion, contractVersion, packsContractVersion}'
{ "serviceVersion": "0.1.0-rc.7", "contractVersion": "0.2.0-rc.7", "packsContractVersion": "0.1.0-rc.4" }
$ curl -sS -H "$auth" "$api/" | jq '._links | keys'
[ "activations", "artifacts", "info", "kinds", "offering", "self", "service-desc" ]
$ curl -sS -H "$auth" "$api/offering" | jq -c .packs
[]
$ kill -TERM $pid; wait $pid; echo "stopped: $?"            # harness: Ctrl-C
stopped: 143
$ op=https://github.com/open-kitty/open-packs/releases/download/v0.2.1
$ (download loop of the guide) ; (cd downloads && sha256sum --check *.sha256)
architecture-v0.2.1.tar.gz: OK   (and six more: OK)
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
$ (the guide's poll loop)
{"state":"succeeded","outcome":"created","problem":null}
$ curl -sS -H "$auth" "$api/packs/python" | jq -c '{packId, level, version}'
{"packId":"python","level":"org","version":"3.0.0"}
$ (GET the activation's config, add python, PUT it with If-Match)
200
$ (PUT /packs/foundation, registration on; poll until done)     # harness
"pending"
{"state":"refused","problem":{"status":409,"code":"registration_conflict",
 "detail":"A built-in pack is read-only; only org and project packs are registered."}}
$ (the project-pack example of the guide, verbatim; then GET /packs/my-project)
{"packId":"my-project","level":"project","version":"0.1.0"}
$ kill -TERM $pid; wait $pid; echo "stopped: $?"            # harness
stopped: 143
$ kill -0 $pid ...; curl ... 127.0.0.1:18080                  # harness: cleanup
process ended
curl to the port after stop: exit 7
$ (restart on the same root, without registration)          # harness
$ grep -c 'Picked up' start-*.log                               # harness
start-1.log:0  start-2.log:0  start-3.log:0  start-4.log:0
$ curl -sS -H "$auth" "$api/packs/python" | jq -c '{packId, level, version}'
{"packId":"python","level":"org","version":"3.0.0"}
$ (GET .../actions/implement/context)
["DIRECTIVE_001","DIRECTIVE_010","DIRECTIVE_024","DIRECTIVE_028","DIRECTIVE_030","acceptance-test-first"]
$ [env -u ...] java -jar pack-doctor-0.1.0-rc.7.jar validate --config-root ./charter --round-trip --full   # harness
exit=0   "summary" : { "packs" : 9, "violations" : 0, "warnings" : 17, "notices" : 0, "exit_code" : 0 }
```

## The release's jar journey for rc.7

Release run 50794577780 (`service-release.yml`, tag `service-v0.1.0-rc.7`) passed `jar-journey` on four platforms:
linux-x64, linux-arm64, windows-x64 and macos-arm64. The first three gate a release; macOS is only reported.

Each journey runs `scripts/release/smoke-service.sh` under bash, on the jar the build produced, with a smoke pack. It
does none of the following:

- download the release;
- check digests or attestations;
- use Open Packs content;
- follow the guide.
