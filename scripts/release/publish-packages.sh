#!/usr/bin/env bash
# Publishes a release's Maven packages to GitHub Packages: the release's own files, never built again. It publishes the
# packages the registry does not hold yet, so a run after one that broke off does the rest, then reads every file back.
#
# Usage: GITHUB_TOKEN=<token> scripts/release/publish-packages.sh <version> <release-dir>
#
# <release-dir> holds the files of the GitHub release. The token needs write:packages. REGISTRY names another Maven
# registry. .github/workflows/release-packages.yml runs it; the rehearsal runs it against a directory.
set -euo pipefail

if [[ $# -ne 2 ]]; then
  echo "usage: GITHUB_TOKEN=<token> $0 <version> <release-dir>" >&2
  exit 2
fi
version="$1"
release="$(realpath "$2")"
here="$(cd "$(dirname "$0")" && pwd)"

missing="$("$here/check-packages.sh" --missing "$version" "$release")"
tasks=()
for package in $missing; do
  artifact="${package#*:}"
  if [[ "$artifact" == charter-client ]]; then
    tasks+=(:client-java:publishClientPublicationToGitHubPackagesRepository)
  else
    tasks+=(":publish${artifact^}PublicationToGitHubPackagesRepository")
  fi
done
if [[ "${#tasks[@]}" != 0 ]]; then
  # Only the POMs and the uploads run: the files are the release's, so nothing is generated or compiled.
  export ORG_GRADLE_PROJECT_GitHubPackagesUsername="${GITHUB_ACTOR:-token}"
  export ORG_GRADLE_PROJECT_GitHubPackagesPassword="${GITHUB_TOKEN:-}"
  cd "$here/../.."
  ./gradlew --no-build-cache --no-configuration-cache "${tasks[@]}" \
    -PreleasedDir="$release" -PreleasedVersion="$version" ${REGISTRY:+-PpackageRegistry="$REGISTRY"} \
    -x :client-java:jar -x :client-java:sourcesJar
fi
"$here/check-packages.sh" "$version" "$release"
