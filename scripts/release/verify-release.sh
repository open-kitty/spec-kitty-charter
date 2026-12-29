#!/usr/bin/env bash
# Verifies a published release from the outside: downloads it and checks what a consumer relies on.
#
# Usage: scripts/release/verify-release.sh v<version>
#
#   - the GitHub release is published, and is a pre-release exactly when its version has a pre-release suffix;
#   - it holds exactly the expected files, and every checksum agrees (check-release-assets.sh);
#   - every asset carries the attestation of service-release.yml at this tag;
#   - GitHub Packages holds the same files as Maven packages (check-packages.sh);
#   - the container image has its version tag, both platforms and the released jar (check-image.sh), and an attestation.
#
# service-release.yml runs it after every release. By hand, run it from a checkout of the tag with Docker, Python 3 and gh
# 2.68 or later, signed in. GitHub Packages asks for the scope read:packages, for public packages too:
# `gh auth refresh --hostname github.com --scopes read:packages` adds it, or give a personal access token (classic) with
# it as GITHUB_TOKEN. The public image needs no sign-in.
# IMAGE and REGISTRY name other places than ghcr.io and GitHub Packages, to try the script itself.
# Every check runs, and the exit code is 1 when any failed. It changes nothing that is published.
set -euo pipefail

if [[ $# -ne 1 || "$1" != v* ]]; then
  echo "usage: $0 v<version>" >&2
  exit 2
fi
tag="$1"
version="${tag#v}"
repo="open-kitty/spec-kitty-charter"
image="${IMAGE:-ghcr.io/open-kitty/spec-kitty-charter/charter-service}"
here="$(cd "$(dirname "$0")" && pwd)"
if [[ "$(gh attestation verify --help 2>&1)" != *--source-ref* ]]; then
  echo "error: this gh cannot check which tag an attestation is for (--source-ref); install gh 2.68 or later" >&2
  exit 2
fi
GITHUB_TOKEN="${GITHUB_TOKEN:-${GH_TOKEN:-$(gh auth token)}}"
export GITHUB_TOKEN

dir="$(mktemp -d)"
trap 'rm -rf "$dir"' EXIT
failed=0
problem() {
  echo "error: $1" >&2
  failed=1
}

state="$(gh release view "$tag" --repo "$repo" --json isDraft,isPrerelease --jq '"\(.isDraft) \(.isPrerelease)"')"
prerelease=false
case "$version" in *-*) prerelease=true ;; esac
[[ "$state" == "false $prerelease" ]] || problem "$tag is (draft, pre-release) = ($state), not (false $prerelease)"

gh release download "$tag" --repo "$repo" --dir "$dir"
"$here/check-release-assets.sh" "$version" "$dir" || problem "the files of the release are not as expected"

while IFS= read -r asset; do
  if gh attestation verify "$dir/$asset" --repo "$repo" --source-ref "refs/tags/$tag" \
    --signer-workflow "$repo/.github/workflows/service-release.yml" > /dev/null; then
    echo "attested: $asset"
  else
    problem "$asset has no valid attestation of service-release.yml at $tag"
  fi
done < <("$here/expected-assets.sh" "$version")

"$here/check-packages.sh" "$version" "$dir" \
  || problem "the Maven packages on GitHub Packages are not the release's"

if digest="$(IMAGE="$image" "$here/check-image.sh" "$version" "$dir/spec-kitty-charter-service-$version.jar")"; then
  # Attested by the workflow that pushed it: at the tag, or on main when it was run again by hand from there.
  attested=false
  for ref in "refs/tags/$tag" refs/heads/main; do
    if gh attestation verify "oci://$image@$digest" --repo "$repo" --source-ref "$ref" \
      --signer-workflow "$repo/.github/workflows/release-packages.yml" > /dev/null 2>&1; then
      attested=true
      echo "attested: $image:$version, $digest (from $ref)"
      break
    fi
  done
  "$attested" || problem "$image@$digest has no valid attestation of release-packages.yml"
else
  problem "the container image is not the release's"
fi

if [[ "$failed" != 0 ]]; then
  echo "$tag is NOT verified" >&2
  exit 1
fi
echo "$tag is verified: the GitHub release, the Maven packages and the container image hold what they should"
