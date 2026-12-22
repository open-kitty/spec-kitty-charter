#!/usr/bin/env bash
# The run-the-service guide's walk-through, with the service built from main and Open Packs v0.3.0.
# Usage: walk.sh <service.jar> <downloads-dir> <workdir>
set -uo pipefail
jar=$1; dl=$2; wd=$3
rm -rf "$wd"; mkdir -p "$wd"; cd "$wd" || exit 1
export no_proxy='*' NO_PROXY='*'
step() { printf '\n### %s\n' "$*"; }
(umask 077 && openssl rand -hex 32 > token)
auth="Authorization: Bearer $(cat token)"; api=http://127.0.0.1:18081/api/v1
start() { CHARTER_TOKEN="$(cat token)" java -jar "$jar" --configRootLocation="$PWD/charter" --server.port=18081 "$@" > "service-$RANDOM.log" 2>&1 & echo $! > pid
  for _ in $(seq 1 90); do curl -s -o /dev/null "$api/info" && return; sleep 1; done; echo "did not start"; }
stop() { kill "$(cat pid)"; wait "$(cat pid)" 2>/dev/null; }

step "Start on an empty root"; start
curl -sS -H "$auth" "$api/info" | jq -c '{serviceVersion, contractVersion, packsContractVersion}'
curl -sS -H "$auth" "$api/" | jq -c '._links | keys'
curl -sS -o /dev/null -w '%{http_code} -> %{redirect_url}\n' -H "$auth" "${api}"
curl -sS -H "$auth" "$api/offering" | jq -c .packs
stop

step "Place the seven foundation packs of v0.3.0"
mkdir -p charter/packs
for p in built-in foundation writing testing refactoring architecture planning-analysis; do
  tar -xzf "$dl/$p-v0.3.0.tar.gz" -C charter/packs; done
ls charter/packs | tr '\n' ' '; echo
start
curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, level}]'

step "Activation over built-in, preset minimal"
curl -sS -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' -X PUT "$api/activations/my-project" \
  -d '{"schemaVersion": 2, "packs": [{"packId": "built-in"}]}' -D created.txt -o /dev/null
head -1 created.txt
rev=$(tr -d '\r' < created.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project/presets/minimal" -d '{}' | jq -c '[.applied[] | "\(.kind) \(.artifactId)"]'
curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/context" \
  | jq -c '[.artifacts[] | .artifactId]'
href=$(curl -sS -H "$auth" "$api/activations/my-project" | jq -r '._links.artifacts.href')
curl -sS -H "$auth" "http://127.0.0.1:18081${href%%\{*}?kind=directive&state=active" \
  | jq -c '.items[] | {artifactId, state, reason}'

step "Select an agent profile"
curl -sS -D sel.txt -o /dev/null -H "$auth" "$api/activations/my-project"
rev=$(tr -d '\r' < sel.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project/selections/agent_profile/implementer-ivan" -d '{}' | jq -c .applied
curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/profile-selection" \
  | jq -c '[.candidates[] | {id, fit}]'
curl -sS -H "$auth" "$api/packs/built-in/presets" | jq -c '[.items[] | .presetId // .id]'
stop

step "Registration off answers 503"
start
curl -sS -H "$auth" -H 'Content-Type: application/gzip' -X PUT --data-binary @"$dl/python-v0.3.0.tar.gz" \
  "$api/packs/python" -o reg503.json -w '%{http_code}\n'; jq -c '{status, code: (.code // .type)}' reg503.json
stop

step "Register the python org pack with registration on"
start --charter.registration.enabled=true
poll() { status=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
  until s=$(curl -sS -H "$auth" "http://127.0.0.1:18081$status" | jq -c '{state, outcome: .result.outcome, problem}') \
    && echo "$s" | grep -qE '"state":"(succeeded|refused)"'; do sleep 1; done; echo "$s"; }
curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT \
  --data-binary @"$dl/python-v0.3.0.tar.gz" "$api/packs/python" | jq -c .state; poll
curl -sS -H "$auth" "$api/packs/python" | jq -c '{packId, version, registrationState}'
curl -sS -H "$auth" "$api/packs/python/artifacts" | jq -c '[.items[] | {kind, id}]'
curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, level}]'
curl -sS -D act.txt -H "$auth" "$api/activations/my-project" | jq '.config | .packs += [{"packId": "python"}]' > config.json
rev=$(tr -d '\r' < act.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project" -d @config.json -o /dev/null -w '%{http_code}\n'
curl -sS -H "$auth" "$api/activations/my-project" | jq -c '[.config.packs[].packId]'

step "Register built-in foundation over its placed copy (re-send of the same release)"
curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT \
  --data-binary @"$dl/foundation-v0.3.0.tar.gz" "$api/packs/foundation" | jq -c .state; poll
curl -sS -H "$auth" "$api/packs/foundation" | jq -c '{packId, level, version, registrationState}'

step "Add your project's own pack"
mkdir -p my-project/directives
cat > my-project/pack.yaml <<'YAML'
schema_version: '1.0'
pack_id: 01MA0E0000P0JECT0CA1PACK00
pack_version: 0.1.0
name: my-project
pack_level: project
depends_on:
- pack_id: 01M75HSYR9S9KPA372PHGT0EX3   # foundation's pack_id, from its pack.yaml
  range: ==3.14.0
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
curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT --data-binary @my-project.tgz "$api/packs/my-project" | jq -c .state; poll
curl -sS -H "$auth" "$api/packs/my-project" | jq -c '{packId, level, version}'
stop

step "Restart: state survives"
start
curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | .packId] | length'
curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/context" | jq -c '[.artifacts[] | .artifactId]'
stop
echo; echo "walk done"
