#!/usr/bin/env bash
# Rehearses a release (ADR-0103) without publishing anything, so the release path is exercised on every change, not first
# on release day.
#
# Usage: scripts/release/rehearse-release.sh
#
# In a throwaway clone of HEAD with no remote, while info.version is a -SNAPSHOT, it:
#   1. expects the publishing gate (:contracts:checkReleaseTag) to refuse tags that are no release (malformed versions, a
#      placeholder, a -SNAPSHOT, a tag of an ended line), the unreleased commit, and expects contract-assets.sh to leave
#      nothing;
#   2. commits a synthetic release and expects a refusal while a changelog fragment is left unassembled (ADR-0047), and
#      while either contract CHANGELOG still names another version than info.version;
#   3. as the release pull request does, assembles the fragments and releases the version, tags it, and expects exactly
#      the release's files, checked as consumers check them. The service and pack-doctor jars are placeholders here: the
#      jar job builds and runs the real ones;
#   4. expects a release without one of its inputs to be refused, a missing or altered published file to be refused,
#      the GitHub release to be published through a draft (with a stand-in for gh), also when an answer is an error, and
#      the Maven packages to be published to a directory, read back, completed after a broken run and never replaced;
#   5. at the tagged release, expects every later commit to be refused, one that changes a packs contract file
#      included, until the next -SNAPSHOT is opened in all three places; that one is then compared with this release, and
#      a breaking change of the contract is refused;
#   6. from the unreleased commit, does the same for the next unused release candidate (<version>-rc.N, operator ruling
#      R1), expects the tag of another candidate to be refused, and reopens the -SNAPSHOT above it;
#   7. expects the jar journeys (check-jar-journeys.sh) to refuse a platform (linux-x64, linux-arm64, windows-x64) that
#      is missing or names another jar.
# On the release pull request, where info.version is already the release or a release candidate, it assembles that
# release as it stands (#571), and does step 7.
# Not rehearsed, because they need the remote: the tagged commit being on main, and the tag still naming the built commit
# when publishing, which service-release.yml checks, and the attestations, which verify-release.sh checks. The container
# image is smoke-image.sh's and rehearse-image.sh's, in service.yml, on the real jar. The clone has no remote, so its tags can never be pushed.
# service.yml runs it after verifyAll.
set -euo pipefail

root="$(git rev-parse --show-toplevel)"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
clone="$work/clone"

git clone --quiet --no-local "$root" "$clone"
cd "$clone"
git checkout --quiet --detach "$(git -C "$root" rev-parse HEAD)"
git remote remove origin

openapi=contracts/charter/openapi.yaml
charter_log=contracts/charter/CHANGELOG.md
packs_log=contracts/packs/CHANGELOG.md
# sed quits after the first match: piping into `head -n 1` would close the pipe early and kill sed on SIGPIPE under pipefail.
current="$(sed -n '/^  version:/{s/^  version: *\(.*\)$/\1/p;q}' "$openapi")"

fail() { echo "error: $1" >&2; exit 1; }
commit() {
  git add --all contracts
  git -c user.name=rehearsal -c user.email=rehearsal@invalid commit --quiet --all --message "rehearsal: $1"
}
set_info() { sed -i "0,/^  version: .*\$/s//  version: $1/" "$openapi"; }
set_heading() { sed -i "0,/^## .*\$/s//## $2/" "$1"; }
set_version() { set_info "$1"; set_heading "$charter_log" "$1"; set_heading "$packs_log" "$1"; }
reopen() { # reopen <snapshot>: opens it above the released headings, in all three places
  set_info "$1"
  for log in "$charter_log" "$packs_log"; do sed -i "0,/^## /s//## $1\n\nThe work toward the next release.\n\n## /" "$log"; done
}
refused_by() { # refused_by <task> <expected words> [<gradle args>...]: the task fails for that reason
  local task="$1" words="$2"
  shift 2
  if ./gradlew --quiet "$task" "$@" > "$work/gate.log" 2>&1; then
    fail "$task passed $*"
  fi
  if ! grep -qF -- "$words" "$work/gate.log"; then
    cat "$work/gate.log" >&2
    fail "$task failed, but not for '$words'"
  fi
  echo "refused, as expected: $task $* ($words)"
}
gate_refuses() { refused_by :contracts:checkReleaseTag "$2" "-PreleaseTag=$1"; } # gate_refuses <tag> <expected words>
passes() { # passes <task> <expected words>
  ./gradlew "$1" > "$work/gate.log" 2>&1 || { cat "$work/gate.log" >&2; fail "$1 failed"; }
  grep -qF -- "$2" "$work/gate.log" || { cat "$work/gate.log" >&2; fail "$1 passed without '$2'"; }
  echo "passed, as expected: $1 ($2)"
}

release() { # release <version>: tags HEAD v<version>, assembles its assets into $work/assets-<version>, checks them
  local version="$1" tag="v$1" in="$work/in-$1" out="$work/assets-$1" pep440 wheel
  echo "== The release $version is assembled"
  # -f: a checkout of the tagged release commit carries the tag already, and the clone has no remote to push it to.
  # An annotated tag, which names its commit through an object of its own, so the gates are proven for that kind too.
  git -c user.name=rehearsal -c user.email=rehearsal@invalid tag -f -a -m "rehearsal: $tag" "$tag" > /dev/null
  mkdir -p "$in/service-jar" "$in/pack-doctor-jar"
  scripts/release/contract-assets.sh "$tag" "$in/contract-assets"
  printf 'placeholder jar\n' > "$in/service-jar/deployable-$version.jar"
  printf 'placeholder pack-doctor jar\n' > "$in/pack-doctor-jar/pack-doctor-$version.jar"
  # The PEP 440 form is mapped here independently of build-logic's PythonPackageVersion.
  pep440="$(sed -E 's/-rc\.([0-9]+)$/rc\1/; s/-alpha\.([0-9]+)$/a\1/; s/-beta\.([0-9]+)$/b\1/' <<<"$version")"
  wheel="openkitty_charter_client-$pep440-py3-none-any.whl"
  scripts/release/release-assets.sh "$version" "$in" "$out"
  # release-assets.sh has held the files to expected-assets.sh. The names Open Packs reads are written out here, so a
  # change to that list cannot rename them unseen: it refuses a release without them.
  for asset in "spec-kitty-charter-service-$version.jar" "pack-doctor-$version.jar" packs-contract.tar.gz; do
    [[ -s "$out/$asset" && "$(awk '{print $2}' "$out/$asset.sha256")" == "$asset" ]] || fail "no $asset with its .sha256"
  done
  [[ -s "$out/packs-contract.sha256" ]] || fail "no packs-contract.sha256"

  # The client is the published package root's: a class of org.openkitty.charter.client, none of ai.speckitty. Listings
  # are written to a file first: grep -q on a pipe would exit at the first match and kill the writer on SIGPIPE.
  unzip -Z1 "$out/charter-client-$version.jar" > "$work/entries"
  grep -qx 'org/openkitty/charter/client/api/ServiceApi.class' "$work/entries" || fail "the client jar has no ServiceApi"
  ! grep -q '^ai/speckitty/' "$work/entries" || fail "the client jar holds a class under ai/speckitty"
  unzip -Z1 "$out/$wheel" > "$work/entries"
  grep -qx 'openkitty_charter_client/__init__.py' "$work/entries" || fail "$wheel holds no openkitty_charter_client package"
  unzip -p "$out/$wheel" "openkitty_charter_client-$pep440.dist-info/METADATA" > "$work/entries"
  grep -qx "Version: $pep440" "$work/entries" || fail "$wheel's metadata does not name the version $pep440"
  tar -tzf "$out/charter-scenarios.tar.gz" > "$work/entries"
  grep -qx 'scenarios/README.md' "$work/entries" || fail "the scenarios archive has no scenarios/README.md"

  # The packs contract, checked as docs/guides/pin-the-packs-contract.md writes it: exactly the tracked files of
  # contracts/packs at the tag, and the release record.
  rm -rf "$work/consumer"
  mkdir "$work/consumer"
  tar -xzf "$out/packs-contract.tar.gz" -C "$work/consumer"
  diff <({ git ls-files contracts/packs | sed 's|^contracts/packs/|packs-contract/|'; echo packs-contract/RELEASE.json; } \
    | LC_ALL=C sort) <(awk '{print $2}' "$out/packs-contract.sha256" | LC_ALL=C sort)
  # Open Packs refuses a RELEASE.json that does not name the version (without the v), the tag and the tagged commit.
  python3 -I - "$work/consumer/packs-contract/RELEASE.json" "$version" "$tag" "$(git rev-parse "$tag^{commit}")" <<'PY'
import json, sys
path, version, tag, commit = sys.argv[1:]
expected = {"contract": "packs", "version": version, "tag": tag, "commit": commit}
if json.load(open(path)) != expected:
    sys.exit(f"error: RELEASE.json is not {expected}")
PY
}

journeys() {
  echo "== The jar journeys"
  local jar="$work/journey.jar" markers="$work/journeys" sum
  printf 'placeholder jar\n' > "$jar"
  sum="$(sha256sum "$jar")"
  sum="${sum%% *}"
  for platform in linux-x64 linux-arm64; do
    mkdir -p "$markers/jar-journey-$platform"
    echo "$platform $sum" > "$markers/jar-journey-$platform/$platform"
  done
  ! scripts/release/check-jar-journeys.sh "$markers" "$jar" 2> "$work/journeys.log" \
    || fail "a release with no windows-x64 jar journey was let through"
  grep -q "no passed jar journey on windows-x64" "$work/journeys.log"
  mkdir -p "$markers/jar-journey-windows-x64"
  echo "windows-x64 $(printf '0%.0s' $(seq 64))" > "$markers/jar-journey-windows-x64/windows-x64"
  ! scripts/release/check-jar-journeys.sh "$markers" "$jar" 2> "$work/journeys.log" \
    || fail "a jar journey of another jar was accepted"
  grep -q "the jar journey on windows-x64 names another jar" "$work/journeys.log"
  printf 'windows-x64 %s\r\n' "$sum" > "$markers/jar-journey-windows-x64/windows-x64"
  scripts/release/check-jar-journeys.sh "$markers" "$jar" > /dev/null
  echo "as expected: a missing journey and one of another jar are refused, every platform's of this jar passes"
}

if [[ "$current" != *-SNAPSHOT ]]; then
  # The release pull request: rehearse the release as it stands. The publishing gate refuses it unless both CHANGELOG
  # headings name the same release and no changelog fragment is left.
  release "$current"
  journeys
  echo "Rehearsed v$current as it stands: assembled. Nothing was published."
  exit 0
fi
version="${current%-SNAPSHOT}"
start="$(git rev-parse HEAD)"

echo "== 1. What is no release is refused"
gate_refuses v0.2 "is not a release (X.Y.Z)"
gate_refuses "v$version-rc-1" "not letters, digits and dots"
gate_refuses "v$version+build.1" "is not a release (X.Y.Z)"
gate_refuses v0.0.0 "info.version is $current"
gate_refuses "v$current" "is not a release (X.Y.Z)"
for ended in service-v contract-charter-v contract-packs-v; do gate_refuses "$ended$version" "is not a release tag"; done
if scripts/release/contract-assets.sh "v$version" "$work/refused" > "$work/refused.log" 2>&1; then
  fail "the assets of $current were assembled under v$version"
fi
grep -q "info.version is $current" "$work/refused.log" || { cat "$work/refused.log" >&2; fail "refused for another reason"; }
if [[ -e "$work/refused" ]] && [[ -n "$(ls -A "$work/refused")" ]]; then fail "a refused release left assets"; fi

echo "== 2. A release with a fragment left, or one version left behind, is refused"
probe=contracts/charter/changes/2000-01-01-rehearsal-probe.md
printf '### Added\n\n- A fragment the rehearsal plants, to prove the gate refuses an unassembled release.\n' > "$probe"
set_version "$version"
commit "release $version with a fragment left"
gate_refuses "v$version" "not assembled into the CHANGELOG"
# The documented order: assemble under the -SNAPSHOT heading, then release it. Assembly refuses a released section.
set_version "$current"
./gradlew --quiet :contracts:assembleContractChangelog
if ! grep -q "A fragment the rehearsal plants" "$charter_log" || [[ -e "$probe" ]]; then
  fail ":contracts:assembleContractChangelog did not move the fragment into $charter_log"
fi
commit "assembled"
assembled="$(git rev-parse HEAD)"
for behind in "$charter_log" "$packs_log"; do
  set_version "$version"
  set_heading "$behind" "$current"
  gate_refuses "v$version" "heading $current of $behind"
done
# The same holds on every build, not only at a release.
refused_by :contracts:checkPacksChangelog "heading $current of $packs_log"

echo "== 3. A synthetic release $version"
set_version "$version"
commit "release $version"
release "$version"

echo "== 4. A release without one of its inputs is refused"
for missing in "service-jar/deployable-$version.jar" "pack-doctor-jar/pack-doctor-$version.jar" \
  contract-assets/packs-contract.tar.gz; do
  mv "$work/in-$version/$missing" "$work/held"
  if scripts/release/release-assets.sh "$version" "$work/in-$version" "$work/partial" 2> "$work/partial.log"; then
    fail "a release without $missing was assembled"
  fi
  grep -qF "$missing" "$work/partial.log" || { cat "$work/partial.log" >&2; fail "$missing is not named"; }
  rm -rf "$work/partial"
  mv "$work/held" "$work/in-$version/$missing"
  echo "refused, as expected: a release without $missing"
done

out="$work/assets-$version"
altered_refused() { # altered_refused <what> <expected words>: the check of a release's files refuses $work/altered
  if scripts/release/check-release-assets.sh "$version" "$work/altered" > "$work/altered.log" 2>&1; then fail "$1 passed"; fi
  grep -qF -- "$2" "$work/altered.log" || { cat "$work/altered.log" >&2; fail "$1 was refused otherwise"; }
  echo "refused, as expected: $1"
  rm -rf "$work/altered"
}
cp -R "$out" "$work/altered" && rm "$work/altered/charter-openapi.yaml.sha256"
altered_refused "a published release without one of its files" "not exactly those of a release"
cp -R "$out" "$work/altered" && echo x >> "$work/altered/charter-openapi.yaml"
altered_refused "a published release with other bytes" "charter-openapi.yaml: FAILED"

echo "== The GitHub release, published by a stand-in for gh"
# $GH_STATE/<id>/ is a release: its tag, its state (draft, published or deleted) and its files. ANSWER says what goes
# wrong. Nothing is removed: a deletion only changes the state, and one of a release that is no draft is refused.
mkdir "$work/bin"
cat > "$work/bin/gh" <<'GH'
#!/usr/bin/env bash
set -euo pipefail
find_release() { # find_release <tag> <state>: its directory
  local r
  for r in "$GH_STATE"/*/; do if [[ "$(cat "$r/tag") $(cat "$r/state")" == "$1 $2" ]]; then echo "$r"; fi; done
}
case "$1 $2" in
  "api repos/"*)
    if [[ "$ANSWER" == unreachable ]]; then echo "gh: HTTP 502" >&2; exit 1; fi
    if [[ -z "$(find_release "${2##*/tags/}" published)" ]]; then echo "gh: Not Found (HTTP 404)" >&2; exit 1; fi
    echo draft=false
    ;;
  "api --paginate")
    for r in "$GH_STATE"/*/; do if [[ "$(cat "$r/state")" == draft ]]; then echo "$(basename "$r") $(cat "$r/tag")"; fi; done
    ;;
  "api --method")
    r="$GH_STATE/${4##*/}"
    if [[ "$3" != DELETE || "$(cat "$r/state")" != draft ]]; then echo "deleting what is no draft" >&2; exit 9; fi
    echo deleted > "$r/state"
    ;;
  "release create")
    r="$(mktemp -d "$GH_STATE/XXXXXX")"
    mkdir "$r/files"
    echo "$3" > "$r/tag"
    if [[ " $* " == *" --draft "* ]]; then echo draft > "$r/state"; else echo published > "$r/state"; fi
    for file in "$@"; do if [[ "$file" == */assets-*/* ]]; then cp "$file" "$r/files/"; fi; done
    if [[ "$ANSWER" == upload-breaks ]]; then echo "the upload broke off" >&2; exit 1; fi
    if [[ "$ANSWER" == other-bytes ]]; then echo x >> "$r/files/charter-openapi.yaml"; fi
    ;;
  "release download") cp -r "$(find_release "$3" draft)files" "$7" ;;
  "release edit")
    if [[ "$ANSWER" == not-published ]]; then echo "HTTP 500" >&2; exit 1; fi
    echo published > "$(find_release "$3" draft)state"
    if [[ "$ANSWER" == published-with-an-error ]]; then echo "HTTP 502" >&2; exit 1; fi
    ;;
  *) echo "the stand-in does not know: gh $*" >&2; exit 9 ;;
esac
GH
chmod +x "$work/bin/gh"
publish_release() { # publish_release <what goes wrong> <ok|refused> <expected words> <releases then held, sorted>
  local code=ok held
  PATH="$work/bin:$PATH" ANSWER="$1" PUBLISH_RELEASE_PAUSE=0 scripts/release/publish-release.sh owner/repo "v$version" \
    "$out" /dev/null > "$work/publish.log" 2>&1 || code=refused
  held="$(for r in "$GH_STATE"/*/; do echo "$(cat "$r/tag"):$(cat "$r/state")"; done | sort | xargs)"
  if [[ "$code" != "$2" || "$held" != "$4" ]] || ! grep -qF -- "$3" "$work/publish.log"; then
    cat "$work/publish.log" >&2
    fail "publishing with '$1' ended as $code with '$held', not as $2 with '$4': $3"
  fi
  echo "as expected with '$1': $2, $3"
}
new_state() { # new_state <name>: holds one draft, of another tag, which nothing may touch
  export GH_STATE="$work/$1"
  mkdir -p "$GH_STATE/1"
  echo v9.9.9 > "$GH_STATE/1/tag"
  echo draft > "$GH_STATE/1/state"
}
new_state gh-1
publish_release unreachable refused "nothing was done" "v9.9.9:draft"
publish_release upload-breaks refused "the upload broke off" "v$version:draft v9.9.9:draft"
publish_release other-bytes refused "does not hold the assembled files" "v$version:deleted v$version:draft v9.9.9:draft"
new_state gh-2
publish_release not-published refused "GitHub refused to publish the draft" "v$version:draft v9.9.9:draft"
# GitHub publishes, and answers with an error: the release must stay.
publish_release published-with-an-error ok "but v$version is released" "v$version:deleted v$version:published v9.9.9:draft"
publish_release "" refused "already released" "v$version:deleted v$version:published v9.9.9:draft"
new_state gh-3
publish_release "" ok "v$version is released" "v$version:published v9.9.9:draft"
unset GH_STATE

echo "== The Maven packages, published to a directory and read back"
export REGISTRY="file://$work/registry" GITHUB_TOKEN=none
held="$work/registry/org/open-kitty"
packages_refused() { # packages_refused <expected words>
  if scripts/release/check-packages.sh "$version" "$out" > "$work/packages.log" 2>&1; then fail "the packages passed: $1"; fi
  grep -qF -- "$1" "$work/packages.log" || { cat "$work/packages.log" >&2; fail "the packages were refused otherwise"; }
  echo "refused, as expected: $1"
}
packages_refused "has no org.open-kitty.charter:charter-contract:$version"
scripts/release/publish-packages.sh "$version" "$out"
client_pom="$held/charter-client/$version/charter-client-$version.pom"
[[ "$(grep -c '<dependency>' "$client_pom")" == 5 ]] || fail "the client's POM does not name its five dependencies"
# A run after one that broke off publishes only what is not there yet, and replaces nothing.
rm -r "$held/charter/pack-doctor"
scripts/release/publish-packages.sh "$version" "$out"
echo x >> "$held/charter/charter-service/$version/charter-service-$version.jar"
packages_refused "charter-service-$version.jar on GitHub Packages is not the release's"
rm "$held/charter/charter-contract/$version/charter-contract-$version-scenarios.tar.gz"
packages_refused "without charter-contract-$version-scenarios.tar.gz: an upload broke off"
unset REGISTRY GITHUB_TOKEN

echo "== 5. After the release, nothing changes until the next -SNAPSHOT is open"
echo "# rehearsal" >> contracts/packs/file-kinds.yaml
commit "a packs contract change under the released $version"
refused_by :contracts:checkContractCompatibility "HEAD is not that release"
git reset --quiet --hard "v$version"
next="${version%.*}.$(( ${version##*.} + 1 ))-SNAPSHOT"
reopen "$next"
commit "open $next"
passes :contracts:checkContractCompatibility "compared against $version"
passes :contracts:checkPacksChangelog "PACKS"
# The baseline is this release: dropping an operation it published breaks its consumers.
sed -i '\|^  /info:$|,+1d' "$openapi"
git diff --quiet -- "$openapi" && fail "the rehearsal found no /info path to drop from $openapi"
refused_by :contracts:checkContractCompatibility "api-path-removed"

echo "== 6. A release candidate"
git checkout --quiet --force --detach "$assembled"
# The next unused number: 1 after none, else one above the highest the CHANGELOG lists.
n="$(sed -n "s/^## ${version//./\\.}-rc\.\([0-9][0-9]*\)\$/\1/p" "$charter_log" | sort -n | tail -n 1)"
rc="$version-rc.$(( ${n:-0} + 1 ))"
git tag -d "v$version" > /dev/null
set_version "$rc"
commit "release candidate $rc"
gate_refuses "v$version-rc.$(( ${n:-0} + 2 ))" "info.version is $rc"
release "$rc"
reopen "$current"
commit "$current after $rc"
passes :contracts:checkContractCompatibility "BUILD SUCCESSFUL"
passes :contracts:checkPacksChangelog "PACKS"
set_version "$next"
refused_by :contracts:checkPacksChangelog "follows the release candidate $rc"
git checkout --quiet --force --detach "$start"

journeys
echo "Rehearsed v$version and v$rc: refused while unreleased, unassembled, malformed or not one version, assembled once"
echo "released, frozen until the next -SNAPSHOT. Nothing was published."
