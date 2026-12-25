#!/usr/bin/env bash
# The Crossroads research-inquiry specimen through the running service (the Operator's direction of 25 December 2026).
# This shows PROVISIONING: Charter registers, validates and serves the definitions. It shows no execution: nothing here
# runs a step, moves a work package, evaluates a guard or performs an action.
#
# Usage: walk.sh <service jar> <specimen packs dir (build_specimen.py's OUT)> <work dir>
set -u
JAR=$(realpath "$1"); PACKS=$(realpath "$2"); W=$(realpath -m "$3")
if [ -e "$W" ] && [ -n "$(ls -A "$W")" ] && [ ! -f "$W/record.txt" ]; then
  echo "$W is not empty and holds no earlier record"; exit 1
fi
rm -rf "$W" && mkdir -p "$W" && cd "$W"
exec > >(tee "$W/record.txt") 2>&1
step() { echo; echo "=== $*"; }
fail() { echo "FAILED: $*"; exit 1; }
(umask 077 && openssl rand -hex 32 > token)
auth="Authorization: Bearer $(cat token)"
port=18083; api=http://127.0.0.1:$port/api/v1

step "Start the service, registration on"
CHARTER_TOKEN="$(cat token)" env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS java -jar "$JAR" \
  --configRootLocation="$W/charter" --server.port=$port --charter.registration.enabled=true > service.log 2>&1 &
pid=$!
trap 'kill $pid 2>/dev/null; wait $pid 2>/dev/null' EXIT
for i in $(seq 1 120); do curl -fsS -o /dev/null -H "$auth" "$api/info" 2>/dev/null && break; sleep 1; done
curl -sS -H "$auth" "$api/info" | jq -c '{serviceVersion, contractVersion, packsContractVersion}' || fail "no service"

step "Register xbase, xdefs and xgate"
for p in xbase xdefs xgate; do
  tar -czf "$p.tar.gz" -C "$PACKS/$p" .
  curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT --data-binary @"$p.tar.gz" "$api/packs/$p" -o /dev/null
  status=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
  for i in $(seq 1 300); do
    s=$(curl -sS -H "$auth" "http://127.0.0.1:$port$status" | jq -c '{state, outcome: .result.outcome, problem: .problem.code}')
    echo "$s" | grep -qE '"state":"(succeeded|refused)"' && break; sleep 1
  done
  echo "$p $s"; echo "$s" | grep -q succeeded || fail "registering $p"
done

step "Activate the three specimen types, xgate's enhancement in force"
code=$(curl -sS -o created.json -w '%{http_code}' -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' \
  -X PUT "$api/activations/q-1" -d '{"schemaVersion": 2, "packs": [{"packId": "xgate"}],
    "selected": {"mission_type": ["software-delivery", "architectural-research", "retirement"], "step_enhancement": ["evidence-first"]}}')
echo "$code"; [ "$code" = 201 ] || { cat created.json; fail "activation"; }

step "architectural-research (research-inquiry): what the resolved definition serves"
curl -sS -o ar.json -H "$auth" "$api/activations/q-1/artifacts/mission_type/architectural-research"
jq -c '.missionType.workPackageLifecycle | {ref, pack, initial,
  states: [.states[] | "\(.id)\(if .terminal then " (terminal, outcome \(.outcome // "none"))" else "" end)"]}' ar.json
jq -r '.missionType.workPackageLifecycle.transitions[] | "  \(.from) -[\(.event)]-> \(.to)  guards \([.guards[] | "\(.pack)::\(.guard)<\(.source.kind)>\(if .config then " " + .config else "" end)"]) actions \(.actions | length)"' ar.json
echo "steps:"
jq -r '.missionType.steps[] | "  \(.id): transitions \([.transitions[]? | "-[\(.event)]-> \(.to)\(if .implicit then " (implicit)" else "" end)"]) moves \([.workPackageMoves[]? | "\(.from)->\(.to)"]) completes_when \(.completesWhen.workPackagesIn // [])"' ar.json
echo "guards named:"; jq -r '.missionType.guards[] | "  \(.pack)::\(.id) = \(.implementedBy)"' ar.json

step "software-delivery: the work-package lifecycle's approved -> done lands"
curl -sS -o sd.json -H "$auth" "$api/activations/q-1/artifacts/mission_type/software-delivery"
jq -r '.missionType.workPackageLifecycle.transitions[] | select(.to == "done") | "  \(.from) -[\(.event)]-> \(.to)  actions \([.actions[] | "\(.kind) \(.executorAction // "")"])"' sd.json

step "retirement (liability): states and the back-edge"
curl -sS -o rt.json -H "$auth" "$api/activations/q-1/artifacts/mission_type/retirement"
jq -r '.missionType.steps[] | select(.transitions) | "  \(.id): \([.transitions[] | "-[\(.event)]-> \(.to)"])"' rt.json

echo
echo "This record shows provisioning: the definitions are registered, validated and served. It shows no execution."
