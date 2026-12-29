#!/usr/bin/env bash
# Publishes the GitHub release of a tag from its assembled files, as a draft first.
#
# Usage: GH_TOKEN=<token> scripts/release/publish-release.sh <owner/repo> v<version> <dir> <notes-file>
#
# <dir> holds exactly the files of the release (check-release-assets.sh). The token needs contents: write.
#   1. A published release of the tag ends the run: a release is never replaced.
#   2. Drafts of this very tag, left by a run that broke off, are removed. A draft was never public.
#   3. The files go to a new draft, which is downloaded again and compared with <dir>.
#   4. The draft is published. When GitHub answers with an error, the script looks at what happened: published after all
#      is a success with a warning; anything else fails.
#
# It never deletes a release that is, or may be, published: releases here are immutable, and the tag name of a deleted
# one can never be used again. So it does not let `gh release create` upload and publish in one go: gh deletes the
# release when the answer to its publish call is an error, also when GitHub did publish it.
# .github/workflows/service-release.yml runs it; the rehearsal runs it against a stand-in for gh.
set -euo pipefail

if [[ $# -ne 4 || "$2" != v* ]]; then
  echo "usage: GH_TOKEN=<token> $0 <owner/repo> v<version> <dir> <notes-file>" >&2
  exit 2
fi
repo="$1"
tag="$2"
version="${tag#v}"
dir="$3"
notes="$4"
here="$(cd "$(dirname "$0")" && pwd)"
pause="${PUBLISH_RELEASE_PAUSE:-5}"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

fail() {
  echo "::error::$1" >&2
  exit 1
}
# published, none, or unknown. This route answers for published releases only; a draft is a 404.
state() {
  local answer
  if answer="$(gh api "repos/$repo/releases/tags/$tag" --jq '"draft=\(.draft)"' 2>&1)"; then
    if [[ "$answer" == draft=false ]]; then echo published; else echo none; fi
  elif [[ "$answer" == *"HTTP 404"* ]]; then
    echo none
  else
    echo "$answer" >&2
    echo unknown
  fi
}

"$here/check-release-assets.sh" "$version" "$dir"

case "$(state)" in
  published) fail "$tag is already released; a release is never replaced. For its packages, run release-packages.yml" ;;
  unknown) fail "cannot tell whether $tag is already released; nothing was done" ;;
esac

# Drafts have no route by tag, so they are found in the list, which shows them to a token that can write.
gh api --paginate "repos/$repo/releases?per_page=100" \
  --jq '.[] | select(.draft) | "\(.id) \(.tag_name)"' > "$work/drafts"
while read -r id draft_tag; do
  if [[ "$draft_tag" == "$tag" ]]; then
    echo "removing draft $id of $tag, left by an earlier run"
    gh api --method DELETE "repos/$repo/releases/$id"
  fi
done < "$work/drafts"

flags=()
publish_flags=(--prerelease=false)
if [[ "$version" == *-* ]]; then
  flags=(--prerelease)
  publish_flags=(--prerelease --latest=false)
fi
files=()
while IFS= read -r file; do files+=("$dir/$file"); done < <("$here/expected-assets.sh" --files "$version")
# With --draft, gh neither publishes nor cleans up: an upload that breaks off leaves a draft, which the next run removes.
gh release create "$tag" --repo "$repo" --draft --verify-tag --title "Charter $version" "${flags[@]}" \
  --notes-file "$notes" "${files[@]}"

for attempt in 1 2 3; do
  draft="$work/draft-$attempt"
  if gh release download "$tag" --repo "$repo" --dir "$draft"; then break; fi
  if [[ "$attempt" == 3 ]]; then fail "the draft of $tag cannot be read back; it is not published. Run this again"; fi
  sleep "$pause"
done
if ! diff -r "$dir" "$draft" >&2; then
  fail "the draft of $tag does not hold the assembled files; it is not published. Run this again"
fi

if gh release edit "$tag" --repo "$repo" --draft=false "${publish_flags[@]}"; then
  echo "$tag is released"
  exit 0
fi
# The answer was an error, which does not say whether GitHub published.
for _ in 1 2 3; do
  sleep "$pause"
  now="$(state)"
  if [[ "$now" == published ]]; then
    echo "::warning::GitHub answered with an error, but $tag is released"
    exit 0
  fi
done
if [[ "$now" == none ]]; then
  fail "$tag is not released: GitHub refused to publish the draft. Run this again"
fi
fail "GitHub answered with an error, and it is unknown whether $tag is released. Look at the release page before anything else, and delete nothing"
