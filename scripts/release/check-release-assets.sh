#!/usr/bin/env bash
# Checks that a directory holds exactly one release's files (expected-assets.sh) and that their checksums agree.
#
# Usage: scripts/release/check-release-assets.sh <version> <dir>
#
# release-assets.sh runs it on what it assembled; release-packages.yml and verify-release.sh on what they downloaded from
# the published release.
set -euo pipefail

if [[ $# -ne 2 ]]; then
  echo "usage: $0 <version> <dir>" >&2
  exit 2
fi
version="$1"
list="$(cd "$(dirname "$0")" && pwd)/expected-assets.sh"
cd "$2"

if ! diff <("$list" --files "$version") <(ls -A | LC_ALL=C sort) >&2; then
  echo "error: the files are not exactly those of a release of $version (< expected, > present)" >&2
  exit 1
fi
# Core's service pin reads SHA256SUMS line by line as <64 lowercase hex><space><space or *><bare name>.
if grep -Evq '^[0-9a-f]{64}  [^/ ]+$' SHA256SUMS; then
  echo "error: SHA256SUMS has a line core's pin cannot read" >&2
  exit 1
fi
if ! diff <("$list" "$version") <(awk '{print $2}' SHA256SUMS) >&2; then
  echo "error: SHA256SUMS does not list exactly the assets, sorted (< expected, > listed)" >&2
  exit 1
fi
sha256sum --check --strict --quiet SHA256SUMS
while read -r sum asset; do
  if [[ "$(cat "$asset.sha256")" != "$sum  $asset" ]]; then
    echo "error: $asset.sha256 does not agree with SHA256SUMS" >&2
    exit 1
  fi
done < SHA256SUMS

inside="$(mktemp -d)"
trap 'rm -rf "$inside"' EXIT
tar -xzf packs-contract.tar.gz -C "$inside"
sums="$PWD/packs-contract.sha256"
(cd "$inside" && sha256sum --check --strict --quiet "$sums")
if ! diff <(awk '{print $2}' "$sums") <(cd "$inside" && find packs-contract -type f | LC_ALL=C sort) >&2; then
  echo "error: packs-contract.sha256 does not list exactly the files of packs-contract.tar.gz (< listed, > present)" >&2
  exit 1
fi
echo "the $("$list" --files "$version" | wc -l | tr -d ' ') files of $version are all there, and every checksum agrees"
