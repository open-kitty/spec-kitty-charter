#!/usr/bin/env bash
# Builds the contract and client assets of a release (ADR-0103) into an output directory, from the checked-out commit:
#
#   charter-openapi.yaml           the charter contract's single-file bundle (./gradlew :contracts:bundleContract)
#   charter-scenarios.tar.gz       contracts/charter/scenarios/, the contract scenarios (the conformance corpus)
#   ActivationConfig.schema.json   contracts/offering/schemas/, the canonical activation document (JSON Schema 2020-12)
#   charter-client-<version>.jar, charter-client-<version>-sources.jar
#                                  the Java client generated from the bundle (client-java/, group org.open-kitty,
#                                  package org.openkitty.charter.client, Java 21), and its sources (#220)
#   openkitty_charter_client-<pep440>-py3-none-any.whl
#                                  the Python client generated from the bundle (distribution openkitty-charter-client,
#                                  import package openkitty_charter_client), at the version's PEP 440 form
#                                  (0.2.0-rc.5 is 0.2.0rc5)
#   packs-contract.tar.gz          the tracked files of contracts/packs/ under packs-contract/ (file-kinds.yaml, the
#                                  schemas, the conformance cases, the interfaces, the CHANGELOG, the README), and
#                                  packs-contract/RELEASE.json, which names the version, the tag and the commit
#   packs-contract.sha256          one sha256sum line per file of that archive, by its path in it
#
# Usage: scripts/release/contract-assets.sh <tag> <out-dir>
#
# It refuses unless the tag, info.version and the top heading of both contract CHANGELOGs name one released version
# (:contracts:checkReleaseTag) and the contract checks pass (:contracts:check). The clients' own checks and the service's
# tests of the packs contract are verifyAll's, which the release workflow runs on the same commit. The assets are built
# in a scratch directory and moved into <out-dir> only once all of them exist, so a refusal or a failure leaves <out-dir>
# without assets. Nothing comes from the build cache. release-assets.sh adds the jars and the checksums.
# .github/workflows/service-release.yml runs it, and rehearse-release.sh runs it on a synthetic release in CI.
set -euo pipefail

if [[ $# -ne 2 ]]; then
  echo "usage: $0 <tag> <out-dir>" >&2
  exit 2
fi
tag="$1"
out="$(realpath -m "$2")"
root="$(git rev-parse --show-toplevel)"
cd "$root"

if [[ -e "$out" ]] && [[ -n "$(ls -A "$out")" ]]; then
  echo "error: $out is not empty" >&2
  exit 2
fi

# The assets are those of the tagged commit: when the tag exists, a run on another commit refuses rather than mislabel
# them. A workflow_dispatch rehearsal names a tag that does not exist yet and builds from the chosen ref.
tagged="$(git rev-parse --verify --quiet "refs/tags/$tag^{commit}" || true)"
if [[ -n "$tagged" ]] && [[ "$tagged" != "$(git rev-parse HEAD)" ]]; then
  echo "error: the tag $tag does not name HEAD ($(git rev-parse --short HEAD)): check out the tag first" >&2
  exit 2
fi
# An uncommitted file never enters a release.
if [[ -n "$(git status --porcelain -- contracts)" ]]; then
  echo "error: contracts/ has uncommitted changes; a release is built from the commit" >&2
  exit 2
fi

# The publishing gate first: nothing is built for a tag the contracts do not carry.
./gradlew --no-build-cache :contracts:checkReleaseTag -PreleaseTag="$tag"
version="${tag#v}"
# The contract lint alone, as service.yml's verify job runs it (#775): beside the parallel tasks of the next call, a rule
# can pass vacuum's 60-second limit on a 4-core runner. That call then finds the lint up to date.
./gradlew --no-build-cache :contracts:lintContract
./gradlew --no-build-cache :contracts:check :client-java:jar :client-java:sourcesJar \
  :client-java:generatePythonClientPackage

stage="$(mktemp -d)"
scratch="$(mktemp -d)"
trap 'rm -rf "$stage" "$scratch"' EXIT

(cd build/contracts/contract && sha256sum --check --strict charter-openapi.yaml.sha256)
cp build/contracts/contract/charter-openapi.yaml "$stage/"
# The canonical activation document (#125, ADR-0020 D4): the bundle mirrors it, and consumers may validate with it.
git show HEAD:contracts/offering/schemas/ActivationConfig.schema.json > "$stage/ActivationConfig.schema.json"
cp "client-java/build/libs/charter-client-$version.jar" "client-java/build/libs/charter-client-$version-sources.jar" \
  "$stage/"

# The generated Python client (operator decision of 2026-12-17, ADR-0021 amendment), packed by python-client-wheel.py
# with the standard library only. Packed a second time from the same generation, the wheel must be the same bytes: the
# claim the docs make.
pack_wheel() { # pack_wheel <dir>: prints the wheel's path
  python3 -I scripts/release/python-client-wheel.py client-java/build/generated/client-python-package \
    openkitty_charter_client openkitty-charter-client "$1"
}
wheel="$(pack_wheel "$stage")"
mkdir "$scratch/wheel"
if ! cmp -s "$wheel" "$(pack_wheel "$scratch/wheel")"; then
  echo "error: packing the Python client twice gave different wheels" >&2
  exit 1
fi

# Reproducible archives: sorted names, fixed owner and modes, and the commit's time as every member's time.
mtime="$(git log -1 --format=%ct)"
archive() { # archive <dir> <out>: the NUL-separated paths on stdin, relative to <dir>
  LC_ALL=C sort -z \
    | tar -C "$1" --format=gnu --owner=0 --group=0 --numeric-owner --mode='u=rwX,go=rX' --mtime="@$mtime" \
        --no-recursion --null --files-from=- -cf - \
    | gzip -9n > "$2"
}
git -C contracts/charter ls-files -z scenarios | archive contracts/charter "$stage/charter-scenarios.tar.gz"

mkdir "$scratch/packs" "$scratch/packs/packs-contract" "$scratch/check"
git archive --format=tar HEAD contracts/packs | tar -x -C "$scratch/packs/packs-contract" --strip-components=2
# The release record a consumer's lock copies.
printf '{\n  "contract": "packs",\n  "version": "%s",\n  "tag": "%s",\n  "commit": "%s"\n}\n' \
  "$version" "$tag" "$(git rev-parse HEAD)" > "$scratch/packs/packs-contract/RELEASE.json"
(cd "$scratch/packs" && find packs-contract -type f -print0 | LC_ALL=C sort -z | xargs -0 sha256sum) \
  > "$stage/packs-contract.sha256"
(cd "$scratch/packs" && find packs-contract -print0) | archive "$scratch/packs" "$stage/packs-contract.tar.gz"
# The checks a consumer runs, before anything leaves the stage.
tar -xzf "$stage/packs-contract.tar.gz" -C "$scratch/check"
(cd "$scratch/check" && sha256sum --check --strict --quiet "$stage/packs-contract.sha256")
for required in RELEASE.json file-kinds.yaml CHANGELOG.md conformance/classifier-cases.yaml schemas/pack-document.schema.json; do
  if [[ ! -s "$scratch/check/packs-contract/$required" ]]; then
    echo "error: the archive has no packs-contract/$required" >&2
    exit 1
  fi
done

mkdir -p "$out"
mv "$stage"/* "$out/"
ls -l "$out"
