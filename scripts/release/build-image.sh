#!/usr/bin/env bash
# Builds the service's container image (deploy/image/Dockerfile) from a jar, which goes in unchanged.
#
# Usage: scripts/release/build-image.sh <jar> <version> <docker buildx build arguments...>
# REVISION names the commit it is of; this checkout's by default.
#
# smoke-image.sh builds it for the machine it runs on and starts it; publish-image.sh builds it for every platform.
set -euo pipefail

if [[ $# -lt 3 || ! -f "$1" ]]; then
  echo "usage: $0 <jar> <version> <docker buildx build arguments...>" >&2
  exit 2
fi
jar="$1"
version="$2"
shift 2
root="$(cd "$(dirname "$0")/../.." && pwd)"
context="$(mktemp -d)"
trap 'rm -rf "$context"' EXIT
mkdir "$context/config-root"
cp "$jar" "$context/service.jar"
cp "$root/LICENSE" "$root/LICENSE-MIT" "$root/NOTICE" "$context/"
chmod 0755 "$context/config-root"
chmod 0644 "$context/service.jar" "$context/LICENSE" "$context/LICENSE-MIT" "$context/NOTICE"
# No BuildKit attestations: the release attests the image by its digest, as it attests every asset.
docker buildx build --file "$root/deploy/image/Dockerfile" --provenance=false --sbom=false \
  --build-arg "VERSION=$version" --build-arg "REVISION=${REVISION:-$(git -C "$root" rev-parse HEAD)}" \
  "$@" "$context"
