#!/usr/bin/env bash
# Checks the published container image of a release: its tag, its platforms, and that each platform's image holds the
# released jar (check-image-content.sh). It prints the image's digest on stdout.
#
# Usage: scripts/release/check-image.sh <version> <jar>
#
# IMAGE names another repository than ghcr.io's. publish-image.sh runs it after a push, verify-release.sh after a release.
set -euo pipefail

if [[ $# -ne 2 || ! -f "$2" ]]; then
  echo "usage: $0 <version> <jar>" >&2
  exit 2
fi
version="$1"
jar="$2"
image="${IMAGE:-ghcr.io/open-kitty/spec-kitty-charter/charter-service}"
here="$(cd "$(dirname "$0")" && pwd)"
work="$(mktemp -d)"
created=""
cleanup() {
  if [[ -n "$created" ]]; then docker rm --force "$created" > /dev/null 2>&1 || true; fi
  rm -rf "$work"
}
trap cleanup EXIT

if ! docker buildx imagetools inspect --raw "$image:$version" > "$work/index.json"; then
  echo "error: $image:$version cannot be read (is it published, and public?)" >&2
  exit 1
fi
# The digest of an image is that of these bytes.
digest="sha256:$(sha256sum "$work/index.json" | awk '{print $1}')"
python3 -I - "$work/index.json" > "$work/platforms" <<'PY'
import json, sys
for entry in json.load(open(sys.argv[1])).get("manifests", []):
    print(entry["platform"]["os"] + "/" + entry["platform"]["architecture"], entry["digest"])
PY
if [[ "$(awk '{print $1}' "$work/platforms" | sort | xargs)" != "linux/amd64 linux/arm64" ]]; then
  echo "error: $image:$version is not for exactly linux/amd64 and linux/arm64:" >&2
  cat "$work/platforms" >&2
  exit 1
fi
while read -r platform platform_digest; do
  echo "$platform $platform_digest" >&2
  created="$(docker create --quiet --platform "$platform" "$image@$platform_digest")"
  "$here/check-image-content.sh" "$created" "$jar" >&2
  docker rm "$created" > /dev/null
  created=""
done < "$work/platforms"
if answer="$(docker buildx imagetools inspect "$image:latest" 2>&1)" || ! grep -qi 'not found' <<<"$answer"; then
  echo "error: $image has a 'latest' tag, where a release publishes its version only, or it cannot be asked:" >&2
  echo "$answer" >&2
  exit 1
fi
echo "$digest"
