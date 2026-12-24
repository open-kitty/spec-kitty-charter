#!/usr/bin/env bash
# Run-the-service walk-through on service-v0.1.0-rc.10 with Open Packs v0.4.0, as the page reads after this change.
set -u
cd "$1"
step() { echo; echo "=== $1"; }
J() { env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS java "$@"; }
PID=
start() { # start <log> <extra args...>; the service is the background job itself
  local log=$1; shift
  curl -s -o /dev/null "$api/info" && { echo "port 18080 busy"; exit 1; }
  CHARTER_TOKEN="$(cat token)" exec env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS java -jar spec-kitty-charter-service-$v.jar --configRootLocation="$PWD/charter" --server.port=18080 "$@" > "$log" 2>&1 &
  PID=$!
  for i in $(seq 1 120); do curl -sf -H "$auth" "$api/info" >/dev/null 2>&1 && return 0; sleep 1; done; echo "did not start"; exit 1
}
stop() { kill "$PID"; wait "$PID" 2>/dev/null; for i in $(seq 1 30); do curl -s -o /dev/null "$api/info" || return 0; sleep 1; done; echo "port still answering"; exit 1; }
api=http://127.0.0.1:18080/api/v1
set -x
step 'Setting'
date -u +%FT%TZ
. /etc/os-release; echo "$PRETTY_NAME $(uname -m)"
env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS java -version
curl --version | head -1; jq --version; gh --version | head -1
step 'Get the service'
v=0.1.0-rc.10
base=https://github.com/open-kitty/spec-kitty-charter/releases/download/service-v$v
curl -fsSLO "$base/spec-kitty-charter-service-$v.jar"
curl -fsSLO "$base/SHA256SUMS"
sha256sum --check --ignore-missing SHA256SUMS
sha256sum "spec-kitty-charter-service-$v.jar"
gh attestation verify "spec-kitty-charter-service-$v.jar" --repo open-kitty/spec-kitty-charter \
  --signer-workflow open-kitty/spec-kitty-charter/.github/workflows/service-release.yml \
  --source-ref "refs/tags/service-v$v" && echo verified
(umask 077 && openssl rand -hex 32 > token)
stat -c %a token
step 'Start it and check it'
auth="Authorization: Bearer $(cat token)"
api=http://127.0.0.1:18080/api/v1
start svc-empty.log
grep -m1 'Packs are read from' svc-empty.log
curl -sS -H "$auth" "$api/info" | jq -c '{serviceVersion, contractVersion, packsContractVersion}'
curl -sS -H "$auth" "$api/" | jq -c '._links | keys'
curl -sS -H "$auth" "$api/offering" | jq -c .packs
stop
step 'Give it the Open Packs foundation packs'
op=https://github.com/open-kitty/open-packs/releases/download/v0.4.0
mkdir -p downloads
for p in general-purpose foundation writing testing refactoring architecture planning-analysis; do
  (cd downloads && curl -fsSLO "$op/$p-v0.4.0.tar.gz" && curl -fsSLO "$op/$p-v0.4.0.tar.gz.sha256")
done
(cd downloads && sha256sum --check *.sha256 && sha256sum *.tar.gz)
curl -fsSL "$op/registration-index-v0.4.0.json" | jq -c '[.packs[] | {name, version, level}]'
start svc.log --charter.registration.enabled=true
register() { # register <pack id> <archive>
  curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT \
    --data-binary @"$2" "$api/packs/$1" -o /dev/null
  status=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
  until s=$(curl -sS -H "$auth" "http://127.0.0.1:18080$status" | jq -c '{state, outcome: .result.outcome, problem}') \
    && echo "$s" | grep -qE '"state":"(succeeded|refused)"'; do sleep 1; done; echo "$1 $s"
}
for p in foundation writing testing refactoring architecture planning-analysis general-purpose; do
  register "$p" "downloads/$p-v0.4.0.tar.gz"
done
ls charter/packs
curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, level, registrationState}]'
step 'Start a charter from a preset'
curl -sS -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' -X PUT "$api/activations/my-project" \
  -d '{"schemaVersion": 2, "packs": [{"packId": "general-purpose"}]}' -D created.txt -o /dev/null
head -1 created.txt
rev=$(tr -d '\r' < created.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project/presets/minimal" -d '{}' | jq -c '[.applied[] | "\(.kind) \(.artifactId)"]'
curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/context" \
  | jq -c '[.artifacts[] | .artifactId]'
href=$(curl -sS -H "$auth" "$api/activations/my-project" | jq -r '._links.artifacts.href')
curl -sS -H "$auth" "http://127.0.0.1:18080${href%%\{*}?kind=directive&state=active" \
  | jq -c '.items[] | {artifactId, state, reason}'
curl -sS -D sel.txt -o /dev/null -H "$auth" "$api/activations/my-project"
rev=$(tr -d '\r' < sel.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/profile-selection" \
  | jq -c '[.candidates[] | {id, fit}]'
curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project/selections/agent_profile/implementer-ivan" -d '{}' | jq -c .applied
curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/profile-selection" \
  | jq -c '[.candidates[] | {id, fit}]'
curl -sS -H "$auth" "$api/packs/general-purpose/presets" | jq -c '[.items[] | .presetId // .id]'
step 'Register a pack while the service runs'
(cd downloads && curl -fsSLO "$op/python-v0.4.0.tar.gz" && curl -fsSLO "$op/python-v0.4.0.tar.gz.sha256" \
  && sha256sum --check python-v0.4.0.tar.gz.sha256 && sha256sum python-v0.4.0.tar.gz)
register python downloads/python-v0.4.0.tar.gz
curl -sS -H "$auth" "$api/packs/python" | jq -c '{packId, version}'
curl -sS -H "$auth" "$api/packs/python/artifacts" | jq -c '[.items[] | {kind, id}]'
curl -sS -D act.txt -H "$auth" "$api/activations/my-project" \
  | jq '.config | .packs += [{"packId": "python"}]' > config.json
rev=$(tr -d '\r' < act.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project" -d @config.json -o /dev/null -w '%{http_code}\n'
curl -sS -H "$auth" "$api/activations/my-project" | jq -c '[.config.packs[].packId]'
step "Add your project's own pack"
mkdir -p my-project/directives
cat > my-project/pack.yaml <<'YAML'
schema_version: '2.0'
pack_id: 01MA0E0000P0JECT0CA1PACK00
pack_version: 0.1.0
name: my-project
depends_on:
- pack_id: 01M75HSYR9S9KPA372PHGT0EX3   # foundation's pack_id, from its pack.yaml
  range: ==4.0.0
YAML
cat > my-project/directives/project-001-mission-scope.directive.yaml <<'YAML'
id: PROJECT_001
schema_version: '1.0'
title: Mission Type Scope Directive
intent: |
  Define the primary mission scope and core user outcome that this project optimizes for.
enforcement: required
validation_criteria:
- Every feature specification references the mission type.
YAML
tar -czf my-project.tgz -C my-project .
register my-project my-project.tgz
curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, version, level}]'
curl -sS -H "$auth" "$api/packs/my-project/artifacts" | jq -c '[.items[] | {kind, id}]'
stop
step '(beyond the page) Restart on the same root'
start svc-restart.log
curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | .packId] | sort'
stop
step '(beyond the page) pack-doctor over the registered root'
curl -fsSLO "$base/pack-doctor-$v.jar"
sha256sum --check --ignore-missing SHA256SUMS
sha256sum "pack-doctor-$v.jar"
J -jar pack-doctor-$v.jar validate --config-root charter --round-trip --full > pack-doctor-registered.txt 2>&1; echo "exit $?"
sed -n '/^{/,$p' pack-doctor-registered.txt | jq -c .summary
grep -c file_not_held pack-doctor-registered.txt
step 'Place them instead'
mv charter charter-registered
mkdir -p charter/packs
for a in downloads/*-v0.4.0.tar.gz; do tar -xzf "$a" -C charter/packs; done
ls charter/packs
start svc-placed.log
curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, level, registrationState}]'
stop
J -jar pack-doctor-$v.jar validate --config-root charter --round-trip --full > pack-doctor-placed.txt 2>&1; echo "exit $?"
sed -n '/^{/,$p' pack-doctor-placed.txt | jq -c .summary
grep -o 'file_not_held [^:]*' pack-doctor-placed.txt | sed 's|.*/||' | sort | uniq -c
step '(beyond the page) Logs'
grep -c " WARN " svc-empty.log svc.log svc-restart.log svc-placed.log
grep -c "Picked up" svc-empty.log svc.log svc-restart.log svc-placed.log pack-doctor-registered.txt pack-doctor-placed.txt
date -u +%FT%TZ
