#!/usr/bin/env bash
# Builds the service's container image from a jar for this machine's platform, starts it as the guide says
# (docs/guides/run-in-a-container.md) and checks it. The jar's own behaviour is smoke-service.sh's.
#
# Usage: scripts/release/smoke-image.sh <jar> <version>
#
# It checks that the image runs as a non-root user, holds the very jar and sets no profile (ADR-0041 decision 1); that it
# refuses to start without its secrets; and that, with them, it gets healthy, answers GET /info with <version>, refuses a
# request without the token or for another host, stores an activation on its volume, and serves it from a new container on
# that volume. It leaves no container, volume or image behind.
set -euo pipefail

if [[ $# -ne 2 || ! -f "$1" ]]; then
  echo "usage: $0 <jar> <version>" >&2
  exit 2
fi
jar="$1"
version="$2"
here="$(cd "$(dirname "$0")" && pwd)"
name="charter-image-smoke-$$"
image="$name:test"
work="$(mktemp -d)"
cleanup() {
  docker rm --force "$name" "$name-files" > /dev/null 2>&1 || true
  docker volume rm "$name" > /dev/null 2>&1 || true
  docker image rm "$image" > /dev/null 2>&1 || true
  rm -rf "$work"
}
trap cleanup EXIT
fail() {
  echo "FAIL: $*" >&2
  docker logs "$name" >&2 2>&1 || true
  exit 1
}

"$here/build-image.sh" "$jar" "$version" --load --quiet --tag "$image" > /dev/null
docker create --name "$name-files" "$image" > /dev/null
"$here/check-image-content.sh" "$name-files" "$jar"

code=0
timeout 60 docker run --name "$name" --env SPRING_PROFILES_ACTIVE=container "$image" > "$work/refusal.log" 2>&1 || code=$?
[[ "$code" == 1 ]] && grep -q "/run/secrets" "$work/refusal.log" \
  || fail "without its secrets the container ended with $code, and not for the missing /run/secrets"
docker rm --volumes "$name" > /dev/null
echo "ok: the container refuses to start without its secrets"

token="$(od -An -tx1 -N20 /dev/urandom | tr -d ' \n')"
mkdir "$work/secrets"
printf '%s\n' "$token" > "$work/secrets/charter.token"
printf 'localhost' > "$work/secrets/charter.container.allowed-hosts"
printf 'Authorization: Bearer %s\n' "$token" > "$work/authorization"
# Readable by the image's user: a throwaway token, in a directory only this user can enter on the host.
chmod 0755 "$work/secrets"
chmod 0644 "$work/secrets"/*

start() {
  docker run --detach --name "$name" --env SPRING_PROFILES_ACTIVE=container --publish 127.0.0.1::8080 \
    --mount "type=bind,source=$work/secrets,target=/run/secrets,readonly" \
    --mount "type=volume,source=$name,target=/var/lib/spec-kitty/charter" "$image" > /dev/null
  base="http://$(docker port "$name" 8080/tcp | head -n 1)"
  for _ in $(seq 1 120); do
    [[ "$(http /actuator/health)" == 200 ]] && return
    [[ "$(docker inspect --format '{{.State.Running}}' "$name")" == true ]] || fail "the container ended"
    sleep 0.5
  done
  fail "the container was not healthy within 60 s"
}
http() { # http <path> <curl args...>, for the host $host: prints the status code; the body is in $work/body
  curl --noproxy '*' --silent --max-time 10 --output "$work/body" --write-out '%{http_code}' -H "Host: ${host:-localhost}" \
    "${@:2}" "$base$1" || true
}

start
[[ "$(http /api/v1/info)" == 401 ]] || fail "GET /info without the token is not a 401"
[[ "$(host=other.example http /api/v1/info -H "@$work/authorization")" == 403 ]] \
  || fail "a request for a host that is not listed is not a 403"
[[ "$(http /api/v1/info -H "@$work/authorization")" == 200 ]] || fail "GET /info did not answer 200"
grep -qF "\"serviceVersion\":\"$version\"" "$work/body" || fail "GET /info does not report $version: $(cat "$work/body")"
echo "ok: the container gets healthy, reports $version, and refuses a missing token and another host"

mkdir -p "$work/packs/smoke"
printf 'schema_version: "2.0"\npack_id: 01ARWG13C0000000000000GZPK\npack_version: 1.0.0\nparent_pack: null\nname: smoke\n' \
  > "$work/packs/smoke/pack.yaml"
chmod -R u=rwX,go=rX "$work/packs"
docker cp "$work/packs" "$name:/var/lib/spec-kitty/charter/" > /dev/null
[[ "$(http /api/v1/activations -X POST -H "@$work/authorization" -H 'Content-Type: application/json' \
  --data '{"schemaVersion":2,"packs":[{"packId":"smoke"}]}')" == 201 ]] \
  || fail "POST /activations did not answer 201: $(cat "$work/body")"
activation="$(grep -o '"activationId":"[^"]*"' "$work/body" | head -n 1 | sed 's/^"activationId":"//; s/"$//')"
docker stop --timeout 30 "$name" > /dev/null
docker rm "$name" > /dev/null
start
[[ -n "$activation" && "$(http "/api/v1/activations/$activation" -H "@$work/authorization")" == 200 ]] \
  || fail "a new container on the same volume does not serve activation '$activation'"
echo "ok: a new container on the same volume serves what the first one wrote"
