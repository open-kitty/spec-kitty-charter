#!/usr/bin/env bash
# Checks that GitHub Packages holds a release's Maven packages (expected-assets.sh --packages): every file equal to the
# release's own, and a POM that names the version and its tag.
#
# Usage: GITHUB_TOKEN=<token> scripts/release/check-packages.sh [--missing] <version> <release-dir>
#
# <release-dir> holds the files of the GitHub release (check-release-assets.sh). The token needs read:packages, for a
# public package too. REGISTRY names another Maven registry, such as the file:// one of the rehearsal.
# --missing is for publishing: it prints the packages (<group>:<artifact id>) of which the registry holds nothing yet, instead of refusing
# them. A package of which it holds only a part, or another file than the release's, is refused either way: GitHub
# Packages never overwrites a file.
set -euo pipefail

missing=false
if [[ "${1:-}" == --missing ]]; then
  missing=true
  shift
fi
if [[ $# -ne 2 ]]; then
  echo "usage: GITHUB_TOKEN=<token> $0 [--missing] <version> <release-dir>" >&2
  exit 2
fi
version="$1"
release="$2"
registry="${REGISTRY:-https://maven.pkg.github.com/open-kitty/spec-kitty-charter}"
here="$(cd "$(dirname "$0")" && pwd)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
"$here/expected-assets.sh" --packages "$version" > "$work/packages"

failed=0
problem() {
  echo "error: $1" >&2
  failed=1
}
fetch() { # fetch <group>:<artifact id> <file>: into $work; false when the registry has no such file
  local group="${1%%:*}" code
  local url="$registry/${group//.//}/${1#*:}/$version/$2"
  if [[ "$url" == file://* ]]; then
    [[ -f "${url#file://}" ]] && cp "${url#file://}" "$work/$2"
    return
  fi
  # The token goes in on stdin, so it is on no command line.
  code="$(curl -sSL --config - -o "$work/$2" -w '%{http_code}' "$url" \
    <<<"user = \"${GITHUB_ACTOR:-token}:${GITHUB_TOKEN:?a token with read:packages}\"")"
  case "$code" in
    200) return 0 ;;
    404) return 1 ;;
    *)
      echo "error: the registry answered $code for $url (does the token have read:packages?)" >&2
      exit 1
      ;;
  esac
}

for package in $(awk '{print $1}' "$work/packages" | uniq); do
  held=0 absent=()
  while read -r id file asset; do
    [[ "$id" == "$package" ]] || continue
    if fetch "$package" "$file"; then
      held=$(( held + 1 ))
      cmp "$work/$file" "$release/$asset" >&2 || problem "$file on GitHub Packages is not the release's $asset"
    else
      absent+=("$file")
    fi
  done < "$work/packages"
  pom="${package#*:}-$version.pom"
  if fetch "$package" "$pom"; then
    held=$(( held + 1 ))
    for element in "<version>$version</version>" "<tag>v$version</tag>"; do
      grep -qF "$element" "$work/$pom" || problem "$pom on GitHub Packages has no $element"
    done
  else
    absent+=("$pom")
  fi
  if [[ "${#absent[@]}" == 0 ]]; then
    echo "GitHub Packages holds $package:$version" >&2
  elif [[ "$held" == 0 ]] && "$missing"; then
    echo "$package"
  elif [[ "$held" == 0 ]]; then
    problem "GitHub Packages has no $package:$version"
  else
    problem "GitHub Packages holds $package:$version without ${absent[*]}: an upload broke off. Delete version $version in the package's settings, then publish again"
  fi
done
exit "$failed"
