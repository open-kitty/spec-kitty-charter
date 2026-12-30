#!/usr/bin/env bash
# Publishes the container image of a release, built from its released jar for linux/amd64 and linux/arm64, under the tag
# <version>, then reads it back (check-image.sh). It prints the image's digest on stdout.
#
# Usage: scripts/release/publish-image.sh <version> <jar>
#
# A version that is already published is not pushed again: it is only checked, and refused when it is not this release's.
# docker must be signed in to the registry. IMAGE names another repository than ghcr.io's.
# .github/workflows/release-packages.yml runs it.
set -euo pipefail

if [[ $# -ne 2 || ! -f "$2" ]]; then
  echo "usage: $0 <version> <jar>" >&2
  exit 2
fi
version="$1"
jar="$2"
image="${IMAGE:-ghcr.io/open-kitty/spec-kitty-charter/charter-service}"
here="$(cd "$(dirname "$0")" && pwd)"

if answer="$(docker buildx imagetools inspect "$image:$version" 2>&1)"; then
  echo "$image:$version is published already; it is checked, not replaced" >&2
elif ! grep -qiE 'not found|denied|403 Forbidden' <<<"$answer"; then
  # Only a clear "not there" may lead to a push, which would replace the tag. For a package that does not exist yet,
  # ghcr.io answers "denied" or "403 Forbidden"; without the right to read it, a push is refused too.
  echo "error: cannot tell whether $image:$version is published: $answer" >&2
  exit 1
else
  # docker's own builder makes no image for two platforms, so one that does is created for this run.
  builder="charter-image-$$"
  trap 'docker buildx rm --force "$builder" > /dev/null 2>&1 || true' EXIT
  docker buildx create --name "$builder" --driver docker-container --driver-opt network=host \
    --driver-opt image=moby/buildkit:v0.33.1@sha256:cec9f139f45e93c5c69c60f8b07cfad9f43f4ef6b6a6cd917527fea5ff2e3dea \
    > /dev/null
  "$here/build-image.sh" "$jar" "$version" --builder "$builder" --platform linux/amd64,linux/arm64 \
    --annotation "index:org.opencontainers.image.source=https://github.com/open-kitty/spec-kitty-charter" \
    --annotation "index:org.opencontainers.image.description=The Charter service, the jar of release v$version on Java 25." \
    --annotation "index:org.opencontainers.image.licenses=EUPL-1.2+" \
    --tag "$image:$version" --push >&2
fi
"$here/check-image.sh" "$version" "$jar"
