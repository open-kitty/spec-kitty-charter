#!/usr/bin/env bash
# WP06: the lifecycle transition actions through the running service jar and the generated client (as #871 did for the
# lifecycle provision). Needs curl, jq, openssl, tar and Java 25 or later.
#
# Usage: walk.sh <service jar> <client classpath file> <work dir>
#   <client classpath file> holds one line: the charter-client jar and its runtime classpath, ':'-separated.
set -u
JAR=$(realpath "$1"); CP=$(cat "$2"); W=$(realpath -m "$3")
HERE=$(cd "$(dirname "$0")" && pwd); PACKS="$HERE/packs"
if [ -e "$W" ] && [ -n "$(ls -A "$W")" ] && [ ! -f "$W/record.txt" ]; then
  echo "$W is not empty and holds no earlier record: pass a new or earlier work dir"; exit 1
fi
rm -rf "$W" && mkdir -p "$W" && cd "$W"
exec > >(tee "$W/record.txt") 2>&1
step() { echo; echo "=== $*"; }
fail() { echo "FAILED: $*"; exit 1; }
plain() { env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS "$@"; }
(umask 077 && openssl rand -hex 32 > token)
auth="Authorization: Bearer $(cat token)"
port=18082; api=http://127.0.0.1:$port/api/v1

# register <name> <dir>: a whole-pack registration of <dir> as an archive; prints the job's end state.
register() {
  tar -czf "$1.tar.gz" -C "$2" .
  curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT --data-binary @"$1.tar.gz" \
    "$api/packs/$1" -o /dev/null
  local status s
  status=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
  [ -n "$status" ] || { cat headers; fail "registering $1 gave no Location"; }
  for i in $(seq 1 300); do
    s=$(curl -sS -H "$auth" "http://127.0.0.1:$port$status")
    echo "$s" | jq -e '.state == "succeeded" or .state == "refused"' > /dev/null && break; sleep 1
  done
  echo "$s" > "$1.registration.json"
  jq -c '{state, outcome: .result.outcome, code: .problem.code,
    violations: [.problem.violations[]? | {code, pointer}]}' "$1.registration.json"
}

step "Start the service, registration on"
if curl -s -o /dev/null http://127.0.0.1:$port/; then echo "port $port is in use"; exit 1; fi
CHARTER_TOKEN="$(cat token)" env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS java -jar "$JAR" \
  --configRootLocation="$W/charter" --server.port=$port --charter.registration.enabled=true > service.log 2>&1 &
pid=$!
trap 'kill $pid 2>/dev/null; wait $pid 2>/dev/null' EXIT
up=no
for i in $(seq 1 120); do curl -fsS -o /dev/null -H "$auth" "$api/info" 2>/dev/null && { up=yes; break; }; sleep 1; done
[ "$up" = yes ] || fail "the service did not answer within 120 s; see service.log"
curl -sS -H "$auth" "$api/info" | jq -c '{serviceVersion, contractVersion, packsContractVersion}'

step "Register q-events, then q-flow (which depends on it)"
register q-events "$PACKS/events" | tee r1; grep -q '"state":"succeeded"' r1 || fail "q-events"
register q-flow "$PACKS/flow" | tee r2; grep -q '"state":"succeeded"' r2 || fail "q-flow"

step "The event registry read"
curl -sS -H "$auth" "$api/packs/q-events/artifacts/event_registry/delivery" | jq -c '{kind, id, packId,
  entries: [.eventRegistry.entries[] | "\(.namespace).\(.type)"]}'

step "Activate q-flow's mission type"
code=$(curl -sS -o created.json -w '%{http_code}' -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' \
  -X PUT "$api/activations/q-1" -d '{"schemaVersion": 2, "packs": [{"packId": "q-flow"}], "selected": {"mission_type": ["flow"]}}')
echo "$code"; [ "$code" = 201 ] || { cat created.json; fail "the activation was not created"; }

step "Read over HTTP: every edge with its actions"
for scope in "packs/q-flow" "activations/q-1"; do
  echo "--- $scope"
  curl -sS -D h.txt -o read.json -H "$auth" "$api/$scope/artifacts/mission_type/flow"
  echo "ETag $(tr -d '\r' < h.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')"
  jq -c '.missionType.workPackageLifecycle.transitions[] | "\(.from) -[\(.event)]-> \(.to): \([.actions[]
    | if .kind == "executor_action" then "executor_action \(.executorAction) \(.config // "")"
      elif .kind == "run" then "run \(.asset.pack)::\(.asset.id)"
      else "emit {\(.event.namespace), \(.event.type)}" end])"' read.json
done

step "The ETag covers the actions: unchanged 304, a changed land config answers a new tag"
curl -sS -D h.txt -o /dev/null -H "$auth" "$api/activations/q-1/artifacts/mission_type/flow"
tag=$(tr -d '\r' < h.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
echo "If-None-Match $tag: $(curl -sS -o /dev/null -w '%{http_code}' -H "$auth" -H "If-None-Match: $tag" \
  "$api/activations/q-1/artifacts/mission_type/flow")"
cp -r "$PACKS/flow" flow2 && sed -i 's/strategy: squash/strategy: rebase/; s/pack_version: 1.0.0/pack_version: 1.0.1/' \
  flow2/lifecycles/work-package.lifecycle.yaml flow2/pack.yaml
register q-flow flow2
curl -sS -D h2.txt -o read2.json -H "$auth" -H "If-None-Match: $tag" "$api/activations/q-1/artifacts/mission_type/flow"
echo "after the change, If-None-Match $tag: $(head -1 h2.txt | tr -d '\r'); new ETag" \
  "$(tr -d '\r' < h2.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')"
jq -c '[.missionType.workPackageLifecycle.transitions[] | .actions[] | select(.kind == "executor_action") | .config]' \
  read2.json

step "Refused: an executor action the contract does not list, and an emit no registry lists"
cp -r "$PACKS/flow" bad1 && sed -i 's/executor_action: land/executor_action: deploy/; s/name: q-flow/name: q-bad1/;
  s/01MAQ0A11F10W000000000000F/01MAQ0A11BAD1000000000000B/' bad1/lifecycles/work-package.lifecycle.yaml bad1/pack.yaml
register q-bad1 bad1
cp -r "$PACKS/flow" bad2 && sed -i 's/org.example.delivery.landed.v1/org.example.delivery.shipped.v1/; s/name: q-flow/name: q-bad2/;
  s/01MAQ0A11F10W000000000000F/01MAQ0A11BAD2000000000000B/' bad2/lifecycles/work-package.lifecycle.yaml bad2/pack.yaml
register q-bad2 bad2
echo "q-bad1 read: $(curl -sS -o /dev/null -w '%{http_code}' -H "$auth" "$api/packs/q-bad1")"

step "Read through the generated client (charter-client, okhttp-gson)"
plain java -cp "$CP" "$HERE/ClientReads.java" "$api" token q-1 || fail "the client reads"
