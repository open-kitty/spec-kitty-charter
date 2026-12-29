#!/usr/bin/env bash
# Rehearses the publication of the container image against a registry of its own on this machine: a new version is
# published for both platforms, publishing it again changes nothing, and another jar under the same version is refused.
# The base image and the images it pulled back stay in the local image store.
#
# Usage: scripts/release/rehearse-image.sh <jar> <version>
set -euo pipefail

if [[ $# -ne 2 || ! -f "$1" ]]; then
  echo "usage: $0 <jar> <version>" >&2
  exit 2
fi
jar="$1"
version="$2"
here="$(cd "$(dirname "$0")" && pwd)"
registry="charter-image-rehearsal-$$"
work="$(mktemp -d)"
cleanup() {
  docker rm --force --volumes "$registry" > /dev/null 2>&1 || true
  rm -rf "$work"
}
trap cleanup EXIT

docker run --detach --name "$registry" --publish 127.0.0.1::5000 \
  registry:2@sha256:a3d8aaa63ed8681a604f1dea0aa03f100d5895b6a58ace528858a7b332415373 > /dev/null
IMAGE="$(docker port "$registry" 5000/tcp | head -n 1)/charter/charter-service"
export IMAGE
curl --noproxy '*' --silent --fail --retry 20 --retry-delay 1 --retry-all-errors --output /dev/null "http://${IMAGE%%/*}/v2/"

first="$("$here/publish-image.sh" "$version" "$jar" 2> "$work/log")" || { cat "$work/log" >&2; exit 1; }
echo "ok: $version is published for both platforms, $first"
again="$("$here/publish-image.sh" "$version" "$jar" 2> "$work/log")" || { cat "$work/log" >&2; exit 1; }
if [[ "$again" != "$first" ]] || ! grep -q "published already" "$work/log"; then
  echo "FAIL: publishing $version again did not leave it as it was: $first, then $again" >&2
  exit 1
fi
echo "ok: publishing it again changes nothing"
cp "$jar" "$work/other.jar"
echo x >> "$work/other.jar"
if "$here/publish-image.sh" "$version" "$work/other.jar" > /dev/null 2> "$work/log" \
  || ! grep -q "the jar inside the image is not other.jar" "$work/log"; then
  cat "$work/log" >&2
  echo "FAIL: another jar under the published version was not refused" >&2
  exit 1
fi
echo "ok: another jar under the published version is refused"
