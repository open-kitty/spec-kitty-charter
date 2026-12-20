# Install walk-through of Run the service, 2026-12-20 (Op 01MA9CZG7MYJA9C2TCZAXVC5CR)

The guide `docs/guides/run-the-service.md`, as rewritten on branch `docs/install-guide-qualified`, followed as a user
in an empty directory, with published assets only. No build from a checkout was used.

## Setting

- **When:** 2026-12-20, 09:43 to 09:46 UTC (the recorded run); the refusal check below was re-run at 09:47 UTC.
- **OS:** Ubuntu 24.04.5 LTS, Linux 6.18.44 x86_64 (a cloud session container). `curl` 8.5.0, `jq` 1.7, `gh` 2.89.0.
- **Java:** Eclipse Temurin 25.0.5+8 (`openjdk version "25.0.5" 2026-10-20 LTS`).
- **Service:** release `service-v0.1.0-rc.6` (tag at `956ec7184b01d8a7f8870b68bd0c58df82a4d906`, published
  2026-12-20 01:23 UTC), `spec-kitty-charter-service-0.1.0-rc.6.jar`,
  SHA-256 `05cb0003120bcc15d450b9e838b9f0f3378fcfba558ef6bbffd06cce8f474b59`.
- **Packs:** Open Packs release `v0.2.1` (commit `dd87e94ebf2db51321a05adb715a7bd730326b61`), the highest `v*` tag of
  `open-kitty/open-packs` on 2026-12-20 (`git ls-remote --tags`: `v0.1.0`, `v0.2.0`, `v0.2.1`). Archive digests:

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

The guide's commands were copied into one bash script and run with `bash -v`, which echoes each line before its
output. The guide runs the service in one terminal and sends requests from a second; the script runs the service in
the background instead, waits for its port, and stops it with `kill -TERM` in place of Ctrl-C (exit 143). Those lines,
and the extra checks, are the harness and are marked so below. Every other command is the guide's text.

## Result

| Step (guide section) | Result |
|---|---|
| Download the jar and `SHA256SUMS`, `sha256sum --check` | pass |
| `gh attestation verify` of the jar | pass (exit 0; the attested subjects are both jars of the release) |
| Token, start on a new configuration root | pass; the log says the packs directory does not exist yet |
| `GET /info` | pass: `0.1.0-rc.6`, contract `0.2.0-rc.6`, packs contract `0.1.0-rc.3` |
| `GET /api/v1/` | pass: links `activations`, `artifacts`, `info`, `kinds`, `offering`, `self`, `service-desc`; no `packs` link |
| `GET /api/v1` | `308` to `/api/v1/` |
| `GET /offering` on the empty root | pass: `[]` |
| Download and check the seven built-in archives, place them | pass |
| Restart, `GET /offering` | pass: seven packs, all `built-in` |
| Activation over `built-in`, preset `minimal`, action context | pass: `201`; five directives, one tactic, `software-dev`; six artifacts in the context |
| The activation's `artifacts` link, `kind=directive&state=active` | pass: five directives, `active`, `selected` |
| Select `implementer-ivan`, profile selection | pass: `added`; candidate `implementer-ivan`, fit `primary` |
| Registration with registration off (harness) | `503 pack_source_unavailable`, detail names `charter.registration.enabled=true` |
| Restart with registration on, register `python` by `PUT /packs/python` | pass: `202` `pending`, then `succeeded`, outcome `created` |
| Read `python` | pass: `org`, `3.0.0`, five artifacts; the offering lists eight packs; stored under `charter/packs/python/` |
| Register a built-in pack (harness) | `refused`, `409 registration_conflict`, "A built-in pack is read-only; only org and project packs are registered." |
| Register the project-pack example | pass: read back as `project`, `0.1.0` |

The activation's context read again after a restart (harness, in the refusal re-run) is unchanged. In a later check
(09:49 UTC, same root), a second activation with only the `minimal` preset applied answered profile selection for
`implement` with `generic-agent`, fit `fallback`, as the guide says before a profile is selected.

**Guide corrections found by the walk-through:** none in the commands as rewritten. A first, unrecorded pass of the
same steps (09:38 to 09:41 UTC, same assets) was used to write them; it found that `gh attestation verify` prints
nothing of its own without a terminal (the guide now ends it with `&& echo verified`), that a release archive with its
top-level pack directory registers by `PUT` as it is, and that a registration status carries its outcome under
`result.outcome`.

**Not covered:** the other registration sources (filesystem, https archive, git), adding the project pack to an
activation, Linux arm64, macOS and Windows. The Open Packs archives' `.sha256` files come from the same release as the
archives, so they check the download, not its origin; no attestation of Open Packs assets was checked.

## Transcript (trimmed)

Long JSON lines are cut. The untrimmed output, as `bash -v` wrote it, is `walkthrough-transcript.txt` beside this
file, with the working directory written as `<dir>`.

```text
$ v=0.1.0-rc.6
$ base=https://github.com/open-kitty/spec-kitty-charter/releases/download/service-v$v
$ curl -fsSLO "$base/spec-kitty-charter-service-$v.jar"
$ curl -fsSLO "$base/SHA256SUMS"
$ sha256sum --check --ignore-missing SHA256SUMS
spec-kitty-charter-service-0.1.0-rc.6.jar: OK
$ gh attestation verify "spec-kitty-charter-service-$v.jar" --repo open-kitty/spec-kitty-charter \
  --signer-workflow open-kitty/spec-kitty-charter/.github/workflows/service-release.yml \
  --source-ref "refs/tags/service-v$v" && echo verified
verified
$ (umask 077 && openssl rand -hex 32 > token)
$ ls -l token | cut -c1-10                                   # harness
-rw-------
$ CHARTER_TOKEN="$(cat token)" java -jar spec-kitty-charter-service-0.1.0-rc.6.jar \
  --configRootLocation="$PWD/charter" --server.port=18080 > start-1.log 2>&1 &   # harness: & and log
$ grep -o 'Packs are read from.*' start-1.log                # harness
Packs are read from <dir>/charter/packs/<pack>/ (charter.config-root <dir>/charter, set with
--configRootLocation=<dir> or CHARTER_CONFIGROOT). It does not exist yet, so no pack is served: copy each pack
directory into it, or register packs with registration on (charter.registration.enabled=true).
$ auth="Authorization: Bearer $(cat token)"
$ api=http://127.0.0.1:18080/api/v1
$ curl -sS -H "$auth" "$api/info" | jq '{serviceVersion, contractVersion, packsContractVersion}'
{ "serviceVersion": "0.1.0-rc.6", "contractVersion": "0.2.0-rc.6", "packsContractVersion": "0.1.0-rc.3" }
$ curl -sS -H "$auth" "$api/" | jq '._links | keys'
[ "activations", "artifacts", "info", "kinds", "offering", "self", "service-desc" ]
$ curl -sS -o /dev/null -w '%{http_code} %{redirect_url}\n' -H "$auth" "http://127.0.0.1:18080/api/v1"   # harness
308 http://127.0.0.1:18080/api/v1/
$ curl -sS -H "$auth" "$api/offering" | jq -c .packs
[]
$ kill -TERM $pid; wait $pid; echo "stopped: $?"            # harness: Ctrl-C
stopped: 143
$ op=https://github.com/open-kitty/open-packs/releases/download/v0.2.1
$ mkdir -p downloads
$ for p in built-in foundation writing testing refactoring architecture planning-analysis; do
    (cd downloads && curl -fsSLO "$op/$p-v0.2.1.tar.gz" && curl -fsSLO "$op/$p-v0.2.1.tar.gz.sha256")
  done
$ (cd downloads && sha256sum --check *.sha256)
architecture-v0.2.1.tar.gz: OK
built-in-v0.2.1.tar.gz: OK
foundation-v0.2.1.tar.gz: OK
planning-analysis-v0.2.1.tar.gz: OK
refactoring-v0.2.1.tar.gz: OK
testing-v0.2.1.tar.gz: OK
writing-v0.2.1.tar.gz: OK
$ mkdir -p charter/packs
$ for a in downloads/*-v0.2.1.tar.gz; do tar -xzf "$a" -C charter/packs; done
$ ls charter/packs
architecture built-in foundation planning-analysis refactoring testing writing
$ CHARTER_TOKEN="$(cat token)" java -jar spec-kitty-charter-service-0.1.0-rc.6.jar \
  --configRootLocation="$PWD/charter" --server.port=18080 > start-2.log 2>&1 &   # harness
$ curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, level}]'
[{"packId":"foundation","level":"built-in"},{"packId":"testing","level":"built-in"},
 {"packId":"refactoring","level":"built-in"},{"packId":"writing","level":"built-in"},
 {"packId":"architecture","level":"built-in"},{"packId":"planning-analysis","level":"built-in"},
 {"packId":"built-in","level":"built-in"}]
$ curl -sS -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' -X PUT "$api/activations/my-project" \
  -d '{"schemaVersion": 2, "packs": [{"packId": "built-in"}]}' -D created.txt -o /dev/null
$ head -1 created.txt
HTTP/1.1 201
$ rev=$(tr -d '\r' < created.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
$ curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project/presets/minimal" -d '{}' | jq -c '[.applied[] | "\(.kind) \(.artifactId)"]'
["directive DIRECTIVE_001","directive DIRECTIVE_010","directive DIRECTIVE_024","directive DIRECTIVE_028",
 "directive DIRECTIVE_030","mission_type software-dev","tactic acceptance-test-first"]
$ curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/context" \
  | jq -c '[.artifacts[] | .artifactId]'
["DIRECTIVE_001","DIRECTIVE_010","DIRECTIVE_024","DIRECTIVE_028","DIRECTIVE_030","acceptance-test-first"]
$ href=$(curl -sS -H "$auth" "$api/activations/my-project" | jq -r '._links.artifacts.href')
$ curl -sS -H "$auth" "http://127.0.0.1:18080${href%%\{*}?kind=directive&state=active" \
  | jq -c '.items[] | {artifactId, state, reason}'
{"artifactId":"DIRECTIVE_001","state":"active","reason":"selected"}
{"artifactId":"DIRECTIVE_010","state":"active","reason":"selected"}
{"artifactId":"DIRECTIVE_024","state":"active","reason":"selected"}
{"artifactId":"DIRECTIVE_028","state":"active","reason":"selected"}
{"artifactId":"DIRECTIVE_030","state":"active","reason":"selected"}
$ curl -sS -D sel.txt -o /dev/null -H "$auth" "$api/activations/my-project"
$ rev=$(tr -d '\r' < sel.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
$ curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project/selections/agent_profile/implementer-ivan" -d '{}' | jq .applied
[ { "kind": "agent_profile", "artifactId": "implementer-ivan", "change": "added" } ]
$ curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/profile-selection" \
  | jq '[.candidates[] | {id, fit}]'
[ { "id": "implementer-ivan", "fit": "primary" } ]
$ curl -sS -H "$auth" -H 'Content-Type: application/gzip' -X PUT \
  --data-binary @downloads/foundation-v0.2.1.tar.gz "$api/packs/foundation" | jq -c '{status, code, detail}'   # harness
{"status":503,"code":"pack_source_unavailable","detail":"Registration is switched off: set
charter.registration.enabled=true (env CHARTER_REGISTRATION_ENABLED=true)."}
$ kill -TERM $pid; wait $pid; echo "stopped: $?"            # harness: Ctrl-C
stopped: 143
$ CHARTER_TOKEN="$(cat token)" java -jar spec-kitty-charter-service-0.1.0-rc.6.jar \
  --configRootLocation="$PWD/charter" --server.port=18080 \
  --charter.registration.enabled=true > start-3.log 2>&1 &   # harness
$ (cd downloads && curl -fsSLO "$op/python-v0.2.1.tar.gz" && curl -fsSLO "$op/python-v0.2.1.tar.gz.sha256" \
  && sha256sum --check python-v0.2.1.tar.gz.sha256)
python-v0.2.1.tar.gz: OK
$ curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT \
  --data-binary @downloads/python-v0.2.1.tar.gz "$api/packs/python" | jq .state
"pending"
$ status=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
$ sleep 3                                                    # harness: one poll after 3 s
$ curl -sS -H "$auth" "http://127.0.0.1:18080$status" | jq -c '{state, outcome: .result.outcome, problem}'
{"state":"succeeded","outcome":"created","problem":null}
$ curl -sS -H "$auth" "$api/packs/python" | jq -c '{packId, level, version}'
{"packId":"python","level":"org","version":"3.0.0"}
$ curl -sS -H "$auth" "$api/packs/python/artifacts" | jq -c '[.items[] | {kind, id}]'
[{"kind":"styleguide","id":"python-conventions"},{"kind":"toolguide","id":"python-mutation-tools"},
 {"kind":"toolguide","id":"python-review-checks"},{"kind":"toolguide","id":"python-supply-chain"},
 {"kind":"agent_profile","id":"python-pedro"}]
$ curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, level}]'      # harness
[... the seven built-in packs ..., {"packId":"python","level":"org"}]
$ ls charter/packs                                           # harness
architecture built-in foundation planning-analysis python refactoring testing writing
$ # the project-pack example of the guide, verbatim (pack.yaml, one directive, tar, PUT)
$ curl -sS -H "$auth" -H 'Content-Type: application/gzip' -X PUT --data-binary @my-project.tgz "$api/packs/my-project"
{"registrationId":"01MA9DEHS6B1T4EFTM30VN72K8","state":"pending","packId":"my-project",...}
$ sleep 3; curl -sS -H "$auth" "$api/packs/my-project" | jq -c '{packId, level, version}'   # harness
{"packId":"my-project","level":"project","version":"0.1.0"}
$ kill -TERM $pid; wait $pid; echo "stopped: $?"            # harness
stopped: 143
```

The built-in refusal, re-run with a polling loop (the recorded run polled once, while the registration was still
`running`):

```text
$ CHARTER_TOKEN="$(cat token)" java -jar spec-kitty-charter-service-0.1.0-rc.6.jar \
  --configRootLocation="$PWD/charter" --server.port=18080 --charter.registration.enabled=true > start-4.log 2>&1 &
$ curl -sS -D h2 -H "$auth" -H 'Content-Type: application/gzip' -X PUT \
  --data-binary @downloads/foundation-v0.2.1.tar.gz "$api/packs/foundation" | jq .state
"pending"
$ # poll the Location until the state is neither pending nor running
{"state":"refused","problem":{"status":409,"code":"registration_conflict",
 "detail":"A built-in pack is read-only; only org and project packs are registered."}}
$ curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/context" \
  | jq -c '[.artifacts[] | .artifactId]'
["DIRECTIVE_001","DIRECTIVE_010","DIRECTIVE_024","DIRECTIVE_028","DIRECTIVE_030","acceptance-test-first"]
```

## The release's jar journey for rc.6

Release run 50561852706 (`service-release.yml`, tag `service-v0.1.0-rc.6`) passed `jar-journey` on linux-x64,
linux-arm64, windows-x64 and macos-arm64; the first three gate a release, macOS is reported only. Each journey runs
`scripts/release/smoke-service.sh` under bash on the jar the build produced, with a smoke pack: it does not download
the release, check digests or attestations, use Open Packs content, or follow the guide.
