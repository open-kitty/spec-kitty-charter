#!/usr/bin/env bash
# WP05 part 2: register, activate and read the three qualification definitions through the running service jar and
# the generated client.
#
# Needs curl, jq, openssl, tar and Java 25 or later (the service jar needs it; ClientReads.java alone runs on 21).
#
# Usage: walk.sh <service jar> <client classpath file> <packs dir> <work dir>
#   <client classpath file> holds one line: the charter-client jar and its runtime classpath, ':'-separated.
#   <packs dir> is build_packs.py's output (xbase, xdefs, xgate).
set -u
JAR=$(realpath "$1"); CP=$(cat "$2"); PACKS=$(realpath "$3"); W=$(realpath -m "$4")
HERE=$(cd "$(dirname "$0")" && pwd)
# The work dir is emptied: refuse one that holds anything but an earlier run's files.
if [ -e "$W" ] && [ -n "$(ls -A "$W")" ] && [ ! -f "$W/record.txt" ]; then
  echo "$W is not empty and holds no earlier record: pass a new or earlier work dir"; exit 1
fi
rm -rf "$W" && mkdir -p "$W" && cd "$W"
exec > >(tee "$W/record.txt") 2>&1
step() { echo; echo "=== $*"; }
fail() { echo "FAILED: $*"; exit 1; }
# get <url> <out>: a GET whose status must be 200, the body kept in <out>.
get() { local code; code=$(curl -sS -o "$2" -w '%{http_code}' -H "$auth" "$1") || fail "GET $1"
  [ "$code" = 200 ] || { cat "$2"; fail "GET $1 answered $code"; }; }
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
up=no
for i in $(seq 1 120); do curl -fsS -o /dev/null -H "$auth" "$api/info" 2>/dev/null && { up=yes; break; }; sleep 1; done
[ "$up" = yes ] || fail "the service did not answer within 120 s; see service.log"
curl -sS -H "$auth" "$api/info" | jq -c '{serviceVersion, contractVersion, packsContractVersion}'

step "Register xbase, xdefs and xgate (in dependency order)"
for p in xbase xdefs xgate; do
  tar -czf "$p.tar.gz" -C "$PACKS/$p" .
  curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT --data-binary @"$p.tar.gz" \
    "$api/packs/$p" -o /dev/null
  status=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
  [ -n "$status" ] || { cat headers; fail "registering $p gave no Location"; }
  for i in $(seq 1 300); do
    s=$(curl -sS -H "$auth" "http://127.0.0.1:18081$status" | jq -c '{state, outcome: .result.outcome, problem}')
    echo "$s" | grep -qE '"state":"(succeeded|refused)"' && break; sleep 1
  done
  echo "$p $s"
  echo "$s" | grep -q '"state":"succeeded"' || fail "registering $p did not succeed"
done
curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, registrationState}]'

step "Activate: the three mission types and xgate's enhancement in force"
code=$(curl -sS -o created.json -w '%{http_code}' -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' \
  -X PUT "$api/activations/q-1" -d '{"schemaVersion": 2, "packs": [{"packId": "xgate"}],
    "selected": {"mission_type": ["software-delivery", "architectural-research", "retirement"],
                 "step_enhancement": ["evidence-first"]}}')
echo "$code"; [ "$code" = 201 ] || { cat created.json; fail "the activation was not created"; }
get "$api/activations/q-1/artifacts?kind=mission_type" types.json
echo "mission types in force, by the pack of each winner:"; jq -c '[.items[] | {artifactId, packId, state}]' types.json

step "Read over HTTP: each definition's lifecycle, its edges with their guard entries, and the steps"
for t in software-delivery architectural-research retirement; do
  echo "--- $t"
  code=$(curl -sS -D h.txt -o "$t.activation.json" -w '%{http_code}' -H "$auth" \
    "$api/activations/q-1/artifacts/mission_type/$t")
  [ "$code" = 200 ] || { cat "$t.activation.json"; fail "the activation read of $t answered $code"; }
  echo "$code, ETag $(tr -d '\r' < h.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')"
  jq -c '.missionType.workPackageLifecycle | {ref, pack, initial, states: [.states[].id],
    edges: [.transitions[] | "\(.from) -[\(.event)]-> \(.to) \([.guards[]? | "\(.pack)::\(.guard)<\(.source.kind)>"])"]}' \
    "$t.activation.json"
  jq -c '[.missionType.steps[] | {id, onDemand, to: [.transitions[]? | "\(.to)/\(.event)"], moves: .workPackageMoves,
    completes: .completesWhen.workPackagesIn}]' "$t.activation.json"
  get "$api/packs/xdefs/artifacts/mission_type/$t" "$t.pack.json"
done
echo "--- the activation read against the pack read, whole bodies, links dropped (diff -u; no output: the same)"
norm() { jq -S 'del(.. | ._links?)' "$1"; }
for t in software-delivery architectural-research retirement; do
  echo "- $t"
  diff -u <(norm "$t.pack.json") <(norm "$t.activation.json") --label pack --label activation | tail -n +3
done
echo "--- a step read"
get "$api/activations/q-1/artifacts/mission_type/retirement/steps/qualify-absence" step.json
jq -c '{id, transitions, workPackageMoves, completesWhen}' step.json

step "Read through the generated client (charter-client, okhttp-gson)"
plain java -cp "$CP" "$HERE/ClientReads.java" "$api" token q-1 || fail "the client reads"
