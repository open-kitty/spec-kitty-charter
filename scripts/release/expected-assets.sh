#!/usr/bin/env bash
# The one list of what a release holds, and under which names it is published (ADR-0103). Assembling, publishing and
# verifying a release all read it.
#
# Usage: scripts/release/expected-assets.sh [--files | --packages] <version>
#
#   (none)      the assets of <version> on its GitHub release, one a line, sorted with LC_ALL=C
#   --files     every file of the GitHub release: the assets, one <asset>.sha256 each, SHA256SUMS over the assets, and
#               packs-contract.sha256, the sums of the files inside that archive
#   --packages  the Maven packages on GitHub Packages, a line for each file: <group>:<artifact id>, the file's name there,
#               and the asset it is
set -euo pipefail

mode=assets
case "${1:-}" in
  --files | --packages)
    mode="${1#--}"
    shift
    ;;
esac
if [[ $# -ne 1 ]]; then
  echo "usage: $0 [--files | --packages] <version>" >&2
  exit 2
fi
v="$1"
# The version's PEP 440 form, as python-client-wheel.py names the wheel.
pep440="$(sed -E 's/-rc\.([0-9]+)$/rc\1/; s/-alpha\.([0-9]+)$/a\1/; s/-beta\.([0-9]+)$/b\1/' <<<"$v")"

# asset, Maven package, and the rest of the file's name after <artifact id>-<version>. GitHub Packages has no Python
# registry, so the wheel is on the release only. The Java client keeps the group it was published under before (#220).
table() {
  cat <<LIST
spec-kitty-charter-service-$v.jar org.open-kitty.charter:charter-service .jar
pack-doctor-$v.jar org.open-kitty.charter:pack-doctor .jar
charter-openapi.yaml org.open-kitty.charter:charter-contract .yaml
charter-scenarios.tar.gz org.open-kitty.charter:charter-contract -scenarios.tar.gz
ActivationConfig.schema.json org.open-kitty.charter:charter-contract -activation-schema.json
charter-client-$v.jar org.open-kitty:charter-client .jar
charter-client-$v-sources.jar org.open-kitty:charter-client -sources.jar
openkitty_charter_client-$pep440-py3-none-any.whl
packs-contract.tar.gz org.open-kitty.charter:packs-contract .tar.gz
LIST
}

case "$mode" in
  assets) table | awk '{print $1}' ;;
  files)
    table | awk '{print $1; print $1 ".sha256"}'
    printf '%s\n' SHA256SUMS packs-contract.sha256
    ;;
  packages) table | awk -v v="$v" 'NF == 3 {split($2, id, ":"); print $2, id[2] "-" v $3, $1}' ;;
esac | LC_ALL=C sort
