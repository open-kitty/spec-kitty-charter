#!/usr/bin/env bash
# WP03: applicable authority (ADR-0097) through the running service jar and the generated client, as the
# lifecycle-transition-actions Mission did. Needs curl, jq, openssl, tar and Java 25 or later.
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
port=18083; api=http://127.0.0.1:$port/api/v1
json='Content-Type: application/json'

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
etag() { tr -d '\r' < "$1" | awk -F': ' 'tolower($1)=="etag" {print $2}'; }

step "Start the service, registration on"
if curl -s -o /dev/null http://127.0.0.1:$port/; then echo "port $port is in use"; exit 1; fi
# env, not the plain function: a function sent to the background is a subshell, and $! would not be java.
CHARTER_TOKEN="$(cat token)" env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS java -jar "$JAR" \
  --configRootLocation="$W/charter" --server.port=$port --charter.registration.enabled=true > service.log 2>&1 &
pid=$!
trap 'kill $pid 2>/dev/null; wait $pid 2>/dev/null' EXIT
up=no
for i in $(seq 1 120); do curl -fsS -o /dev/null -H "$auth" "$api/info" 2>/dev/null && { up=yes; break; }; sleep 1; done
[ "$up" = yes ] || fail "the service did not answer within 120 s; see service.log"
curl -sS -H "$auth" "$api/info" | jq -c '{serviceVersion, contractVersion, packsContractVersion}'

step "Register q-auth"
register q-auth "$PACKS/auth" | tee r1; grep -q '"state":"succeeded"' r1 || fail "q-auth"

step "Activate q-auth's mission type, naming an authority source"
code=$(curl -sS -o created.json -w '%{http_code}' -H "$auth" -H 'If-None-Match: *' -H "$json" -X PUT \
  "$api/activations/q-1" -d '{"schemaVersion": 2, "packs": [{"packId": "q-auth"}], "selected": {"mission_type": ["auth"]},
  "authoritySource": {"uri": "https://directory.example/governance"}}')
echo "$code"; [ "$code" = 201 ] || { cat created.json; fail "the activation was not created"; }
jq -c '{revision, authoritySource: .config.authoritySource}' created.json

step "Read over HTTP: every edge with its authority, and the steps' roles"
for scope in "packs/q-auth" "activations/q-1"; do
  echo "--- $scope"
  curl -sS -D h.txt -o read.json -H "$auth" "$api/$scope/artifacts/mission_type/auth"
  echo "ETag $(etag h.txt)"
  jq -r '.missionType.workPackageLifecycle.transitions[]
    | "\(.from) -[\(.event)]-> \(.to): authority \(.authority // "(none)")\(if (.actions | length) > 0
      then ", actions \([.actions[] | .executorAction // .kind])" else "" end)"' read.json
  for step in implement authorize-publication; do
    echo "step $step: role $(curl -sS -H "$auth" "$api/$scope/artifacts/mission_type/auth/steps/$step" | jq -r .role)"
  done
done

step "The read's ETag covers the authority: a changed authority answers a new tag"
curl -sS -D h.txt -o /dev/null -H "$auth" "$api/activations/q-1/artifacts/mission_type/auth"; tag=$(etag h.txt)
echo "If-None-Match $tag: $(curl -sS -o /dev/null -w '%{http_code}' -H "$auth" -H "If-None-Match: $tag" \
  "$api/activations/q-1/artifacts/mission_type/auth")"
cp -r "$PACKS/auth" auth2 && sed -i 's/authority: release-manager/authority: maintainer/; s/pack_version: 1.0.0/pack_version: 1.0.1/' \
  auth2/lifecycles/work-package.lifecycle.yaml auth2/pack.yaml
register q-auth auth2
curl -sS -D h2.txt -o read2.json -H "$auth" -H "If-None-Match: $tag" "$api/activations/q-1/artifacts/mission_type/auth"
echo "after the change, If-None-Match $tag: $(head -1 h2.txt | tr -d '\r'); new ETag $(etag h2.txt)"
jq -c '[.missionType.workPackageLifecycle.transitions[] | select(.to == "done") | .authority]' read2.json

step "The activation's revision covers the authority source; one that names none serves no member"
curl -sS -D h.txt -o a.json -H "$auth" "$api/activations/q-1"; before=$(jq -r .revision a.json)
code=$(curl -sS -o a2.json -w '%{http_code}' -H "$auth" -H "If-Match: $(etag h.txt)" -H "$json" -X PUT \
  "$api/activations/q-1" -d '{"schemaVersion": 2, "packs": [{"packId": "q-auth"}], "selected": {"mission_type": ["auth"]},
  "authoritySource": {"uri": "urn:example:governance-register"}}')
echo "replace: $code, revision changed: $([ "$(jq -r .revision a2.json)" != "$before" ] && echo yes || echo no)," \
  "authoritySource $(jq -c .config.authoritySource a2.json)"
code=$(curl -sS -o n.json -w '%{http_code}' -H "$auth" -H 'If-None-Match: *' -H "$json" -X PUT "$api/activations/q-2" \
  -d '{"schemaVersion": 2, "packs": [{"packId": "q-auth"}]}')
echo "q-2 (no source): $code, has authoritySource: $(jq '.config | has("authoritySource")' n.json)"

step "Refused: an authority that is not a role token, and malformed authority sources"
cp -r "$PACKS/auth" bad1 && sed -i 's/authority: operator/authority: generic/; s/name: q-auth/name: q-bad1/;
  s/01MAQ8MYQ0A0TH000000000AA1/01MAQ8MYQ0A0TH000000000BB1/' bad1/lifecycles/work-package.lifecycle.yaml bad1/pack.yaml
register q-bad1 bad1
echo "q-bad1 read: $(curl -sS -o /dev/null -w '%{http_code}' -H "$auth" "$api/packs/q-bad1")"
for source in '{"uri": "not a uri"}' '{}' '{"uri": "https://x.example", "token": "abc"}'; do
  code=$(curl -sS -o bad.json -w '%{http_code}' -H "$auth" -H 'If-None-Match: *' -H "$json" -X PUT \
    "$api/activations/q-bad" -d "{\"schemaVersion\": 2, \"packs\": [{\"packId\": \"q-auth\"}], \"authoritySource\": $source}")
  echo "authoritySource $source: $code $(jq -c '{code, violations: [.violations[]? | .pointer]}' bad.json)"
done
echo "q-bad read: $(curl -sS -o /dev/null -w '%{http_code}' -H "$auth" "$api/activations/q-bad")"

step "Read through the generated client (charter-client, okhttp-gson)"
plain java -cp "$CP" "$HERE/ClientReads.java" "$api" token q-1 || fail "the client reads"
