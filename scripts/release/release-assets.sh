#!/usr/bin/env bash
# Assembles the files of a release (ADR-0103) from the build's workflow artifacts, and writes their checksums.
#
# Usage: scripts/release/release-assets.sh <version> <in-dir> <out-dir>
#
# <in-dir> holds the downloaded artifacts, one directory each (actions/download-artifact without merge-multiple):
#   service-jar/deployable-<version>.jar              pack-doctor-jar/pack-doctor-<version>.jar
#   contract-assets/                                  what scripts/release/contract-assets.sh built
# Anything else there (a jar-journey marker, a leftover file) is not taken.
# <out-dir> receives exactly the files expected-assets.sh lists, checked by check-release-assets.sh. A missing input fails
# the run and is named.
set -euo pipefail

if [[ $# -ne 3 ]]; then
  echo "usage: $0 <version> <in-dir> <out-dir>" >&2
  exit 2
fi
version="$1"
in="$2"
out="$3"
here="$(cd "$(dirname "$0")" && pwd)"

if [[ -e "$out" ]] && [[ -n "$(ls -A "$out")" ]]; then
  echo "error: $out is not empty" >&2
  exit 1
fi
mkdir -p "$out"

take() { # take <source> <name>
  if [[ ! -s "$1" ]]; then
    echo "error: the build produced no $1" >&2
    exit 1
  fi
  cp "$1" "$out/$2"
}

take "$in/contract-assets/packs-contract.sha256" packs-contract.sha256
"$here/expected-assets.sh" "$version" > "$out/.assets"
while IFS= read -r asset; do
  case "$asset" in
    spec-kitty-charter-service-*) take "$in/service-jar/deployable-$version.jar" "$asset" ;;
    pack-doctor-*) take "$in/pack-doctor-jar/$asset" "$asset" ;;
    *) take "$in/contract-assets/$asset" "$asset" ;;
  esac
  (cd "$out" && sha256sum "$asset" > "$asset.sha256" && cat "$asset.sha256" >> SHA256SUMS)
done < "$out/.assets"
rm "$out/.assets"

"$here/check-release-assets.sh" "$version" "$out"
