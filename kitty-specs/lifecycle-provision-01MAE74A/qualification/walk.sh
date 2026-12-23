#!/usr/bin/env bash
# WP05 part 2: register, activate and read the three qualification definitions through the running service jar and
# the generated client.
#
# Usage: walk.sh <service jar> <client classpath file> <packs dir> <work dir>
#   <client classpath file> holds one line: the charter-client jar and its runtime classpath, ':'-separated.
#   <packs dir> is build_packs.py's output (xbase, xdefs, xgate).
set -u
JAR=$(realpath "$1"); CP=$(cat "$2"); PACKS=$(realpath "$3"); W=$4
HERE=$(cd "$(dirname "$0")" && pwd)
rm -rf "$W" && mkdir -p "$W" && cd "$W"
exec > >(tee "$W/record.txt") 2>&1
step() { echo; echo "=== $*"; }
plain() { env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS "$@"; }
(umask 077 && openssl rand -hex 32 > token)
auth="Authorization: Bearer $(cat token)"
api=http://127.0.0.1:18081/api/v1

step "Start the service, registration on"
if curl -s -o /dev/null http://127.0.0.1:18081/; then echo "port 18081 is in use: stop that service first"; exit 1; fi
# env, not the plain function: a function run with & is a subshell, and $! must be the java process the trap stops.
CHARTER_TOKEN="$(cat token)" env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS java -jar "$JAR" --configRootLocation="$W/charter" --server.port=18081 \
  --charter.registration.enabled=true > service.log 2>&1 &
pid=$!
trap 'kill $pid 2>/dev/null; wait $pid 2>/dev/null' EXIT
for i in $(seq 1 120); do curl -fsS -o /dev/null -H "$auth" "$api/info" 2>/dev/null && break; sleep 1; done
kill -0 $pid 2>/dev/null || { echo "the service did not start; see service.log"; exit 1; }
curl -sS -H "$auth" "$api/info" | jq -c '{serviceVersion, contractVersion, packsContractVersion}'

step "Register xbase, xdefs and xgate (in dependency order)"
for p in xbase xdefs xgate; do
  tar -czf "$p.tar.gz" -C "$PACKS/$p" .
  curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT --data-binary @"$p.tar.gz" \
    "$api/packs/$p" -o /dev/null
  status=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
  until s=$(curl -sS -H "$auth" "http://127.0.0.1:18081$status" | jq -c '{state, outcome: .result.outcome, problem}') \
    && echo "$s" | grep -qE '"state":"(succeeded|refused)"'; do sleep 1; done
  echo "$p $s"
done
curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, registrationState}]'

step "Activate: the three mission types and xgate's enhancement in force"
curl -sS -o /dev/null -w '%{http_code}\n' -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' \
  -X PUT "$api/activations/q-1" -d '{"schemaVersion": 2, "packs": [{"packId": "xgate"}],
    "selected": {"mission_type": ["software-delivery", "architectural-research", "retirement"],
                 "step_enhancement": ["evidence-first"]}}'

step "Read over HTTP: each definition's lifecycle, its edges with their guard entries, and the steps"
for t in software-delivery architectural-research retirement; do
  echo "--- $t"
  curl -sS -D h.txt -H "$auth" "$api/activations/q-1/artifacts/mission_type/$t" -o "$t.activation.json"
  echo "HTTP $(head -1 h.txt | tr -d '\r') ETag $(tr -d '\r' < h.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')"
  jq -c '.missionType.workPackageLifecycle | {ref, pack, initial, states: [.states[].id],
    edges: [.transitions[] | "\(.from) -[\(.event)]-> \(.to) \([.guards[]? | "\(.pack)::\(.guard)<\(.source.kind)>"])"]}' \
    "$t.activation.json"
  jq -c '[.missionType.steps[] | {id, onDemand, to: [.transitions[]? | "\(.to)/\(.event)"], moves: .workPackageMoves,
    completes: .completesWhen.workPackagesIn}]' "$t.activation.json"
  curl -sS -H "$auth" "$api/packs/xdefs/artifacts/mission_type/$t" -o "$t.pack.json"
done
echo "--- the guard xgate's enhancement adds, on the activation read and not on the pack read"
jq -c '.missionType.workPackageLifecycle.transitions[0] | {from, to, guards}' architectural-research.activation.json
jq -c '.missionType.workPackageLifecycle.transitions[0] | {from, to, guards}' architectural-research.pack.json
echo "--- a step read"
curl -sS -H "$auth" "$api/activations/q-1/artifacts/mission_type/retirement/steps/qualify-absence" \
  | jq -c '{id, transitions, workPackageMoves, completesWhen}'

step "Read through the generated client (charter-client, okhttp-gson)"
plain java -cp "$CP" "$HERE/ClientReads.java" "$api" token q-1
