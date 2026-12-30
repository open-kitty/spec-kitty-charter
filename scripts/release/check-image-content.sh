#!/usr/bin/env bash
# Checks a created container of the service's image, without running it: it holds the very jar given, runs as a non-root
# user and sets neither a profile nor a secret (ADR-0041).
#
# Usage: scripts/release/check-image-content.sh <container> <jar>
set -euo pipefail

if [[ $# -ne 2 || ! -f "$2" ]]; then
  echo "usage: $0 <container> <jar>" >&2
  exit 2
fi
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
docker cp "$1:/opt/charter/charter-service.jar" "$work/service.jar" > /dev/null
if ! cmp "$work/service.jar" "$2" >&2; then
  echo "error: the jar inside the image is not $(basename "$2")" >&2
  exit 1
fi
user="$(docker inspect --format '{{.Config.User}}' "$1")"
if [[ ! "$user" =~ ^[1-9][0-9]*:[1-9][0-9]*$ ]]; then
  echo "error: the image runs as '$user', not as a numbered non-root user" >&2
  exit 1
fi
if docker inspect --format '{{range .Config.Env}}{{println .}}{{end}}' "$1" \
  | grep -E '^(SPRING_PROFILES|CHARTER_TOKEN|CHARTER_SCOPED_TOKENS)' >&2; then
  echo "error: the image sets a profile or a secret (above)" >&2
  exit 1
fi
echo "ok: the image holds the very jar, runs as $user and sets no profile and no secret"
