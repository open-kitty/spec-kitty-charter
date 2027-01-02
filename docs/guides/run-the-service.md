---
title: Run the service
description: Install the Charter service from its release, give it the Open Packs foundation packs, and read the effective guidance of an activation; packs placed or registered.
doc_status: active
updated: 2027-01-02T00:00:00Z
type: Guide
kind: How-To
related:
  - guides/run-in-a-container
  - guides/share-an-activation
  - guides/compose-packs
  - guides/check-packs
  - guides/service-build
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0094-the-pack-level-decides-no-write-registration-or-read
  - adr/0020-offering-and-activations
  - adr/0090-the-service-is-distributed-as-a-jar-native-image-retired
audience:
  - profile: governance-lead
    guidance_text: Follow this to install the Charter service from its release, give it the Open Packs foundation packs and read the guidance an activation puts in force.
  - profile: pack-author
    guidance_text: Follow this to try your packs in a running service, placed before the start or registered at run time.
---

# Run the service

This page installs the Charter service from its published release and takes you to the effective guidance of an
activation. You download the service jar and check it, give the service the foundation packs of
[Open Packs](https://github.com/open-kitty/open-packs) by registering them (or placing them in its configuration root),
create an activation, apply a preset to it, and register a further pack while the service runs.

The service jar holds no packs. A service started on an empty configuration root serves an empty offering until you
give it packs.

These commands are tested on Linux x64. On other platforms they may differ; see
[What this page is qualified for](#what-this-page-is-qualified-for).

## What you need

- **Java 25 or later**, on `JAVA_HOME` or `PATH`. The release is qualified on Eclipse Temurin 25; another vendor's Java
  25 or later is expected to work but is not tested. There is no native executable
  ([ADR-0090](/adr/0090-the-service-is-distributed-as-a-jar-native-image-retired/)). There is a container image too,
  which brings its own Java ([Run the service in a container](/guides/run-in-a-container/)). `java -version` shows the
  version that `java` runs.
- `curl`, `jq`, `sha256sum`, `tar` and `openssl` for the commands below. The [GitHub CLI](https://cli.github.com/)
  (`gh`) checks the jar's provenance; it is optional, and needs a version with the `attestation` command, which
  some distribution packages are too old to have.

The commands are for `bash` or `zsh`. Run them from one empty working directory. Start the service in one terminal and send the requests from a
second one, in the same directory.

## Get the service

1. Find the latest release, download its jar and checksums, and check the jar. Each release attaches
   `spec-kitty-charter-service-<version>.jar`, `SHA256SUMS` and a `.sha256` per asset
   ([What a release holds](/guides/service-build/#what-a-release-holds)). The release's tag is `v<version>`. The
   version is kept in `versions.env`, so that a second terminal can read it:

   ```bash
   latest() { curl -fsSLI -o /dev/null -w '%{url_effective}' "https://github.com/$1/releases/latest" | sed -n 's|.*/releases/tag/v||p'; }
   v=$(latest open-kitty/spec-kitty-charter)
   echo "v=$v" > versions.env
   base=https://github.com/open-kitty/spec-kitty-charter/releases/download/v$v
   curl -fsSLO "$base/spec-kitty-charter-service-$v.jar"
   curl -fsSLO "$base/SHA256SUMS"
   sha256sum --check --ignore-missing SHA256SUMS
   ```

   **Using Spec Kitty core?** Spec Kitty 4.0.0 reads final `0.3.x` releases of Charter, and refuses another minor line.
   If the latest release is on a later line than `0.3`, set `v` to the newest `0.3.x` release. Install Spec Kitty with its
   Charter client, `spec-kitty-cli[charter]==4.0.0`, as core's
   [connect guide](https://github.com/open-kitty/spec-kitty/blob/v4.0.0/docs/guides/how-to/governance/connect-to-a-charter-service.md)
   describes.

   The last command names the jar and prints `OK`. If `echo "$v"` prints nothing, look the version up on the
   [releases page](https://github.com/open-kitty/spec-kitty-charter/releases) and set `v` yourself.

2. Optionally, check that the release workflow built the jar from the release's tag. `gh` must be signed in
   (`gh auth login`):

   ```bash
   gh attestation verify "spec-kitty-charter-service-$v.jar" --repo open-kitty/spec-kitty-charter \
     --signer-workflow open-kitty/spec-kitty-charter/.github/workflows/service-release.yml \
     --source-ref "refs/tags/v$v" && echo verified
   ```

   It exits 0 when the attestation holds. Run without a terminal, as in the recorded walk-through, it printed nothing of
   its own, hence the `echo`.

3. Make a token of at least 32 characters, readable by you alone:

   ```bash
   (umask 077 && openssl rand -hex 32 > token)
   ```

### Give a client less than the full token

The token above holds every scope. Scoped tokens limit what a client can do, and they work in both ways of running the
service: the jar and the container. For the jar, set `charter.scoped-tokens` as a property or as the environment
variable `CHARTER_SCOPED_TOKENS`. [Scoped tokens](/guides/run-in-a-container/#scoped-tokens) lists the format and the
scopes.

## Start it and check it

1. Start the service on a configuration root of its own, here `charter/` in the working directory. It listens on
   `127.0.0.1` only. Without `--server.port` it takes a free port and logs it (`Tomcat started on port ...`):

   ```bash
   CHARTER_TOKEN="$(cat token)" java -jar "spec-kitty-charter-service-$v.jar" \
     --configRootLocation="$PWD/charter" --server.port=18080
   ```

   The log names where it reads packs. On a new root it says the directory does not exist yet, so no pack is served.

2. Every request needs the token as `Authorization: Bearer <token>`. In the second terminal:

   ```bash
   . ./versions.env
   auth="Authorization: Bearer $(cat token)"
   api=http://127.0.0.1:18080/api/v1
   ```

   These examples put the token in `curl`'s arguments, which other users of the same machine can read while `curl`
   runs. On a shared machine, pass the header on standard input instead: `curl -H @- "$api/info" <<<"$auth"`.

3. Check which versions the service reports. `serviceVersion` is the service's build, `contractVersion` names the
   operations it serves (the charter contract) and `packsContractVersion` the pack shapes it reads (the packs
   contract). All three are the release's. The full answer also lists `packSchemaVersions`, the `schema_version` each
   kind of pack file must declare. A pack must be written for that packs contract; one written for another version may
   be refused: `422 validation_failed` when you register it, and listed in the offering's `refusedClosures` when it was
   placed:

   ```bash
   curl -sS -H "$auth" "$api/info" | jq '{serviceVersion, contractVersion, packsContractVersion}'
   ```

4. Read the API root. It links `info`, `offering`, `kinds`, `artifacts`, `activations` and the contract
   (`service-desc`). The pack resources, `/api/v1/packs/<pack-id>` and below, are not linked from it: address them by
   the ids the offering lists. `/api/v1` without the slash answers `308 Permanent Redirect` to it, so `curl -L` follows
   it.

   ```bash
   curl -sS -H "$auth" "$api/" | jq '._links | keys'
   ```

5. Read the offering. It is empty, because the service has no packs yet:

   ```bash
   curl -sS -H "$auth" "$api/offering" | jq -c .packs
   ```

   It prints `[]`.

6. Stop the service with Ctrl-C in its terminal.

## Where the service finds its packs

The service keeps its files under one directory, the **configuration root**, `charter.config-root`:

- **Default:** `~/.spec-kitty/charter` (Java's `user.home`). Set another with `--configRootLocation=<dir>`, or with the
  property `charter.config-root` from any Spring property source, such as the environment variable
  `CHARTER_CONFIGROOT`. A relative path is resolved against the working directory at the start. The service creates
  the root when it starts, and its lock file in it.
- **Layout:** each pack is a directory `<root>/packs/<pack-id>/` holding its `pack.yaml`. The directory's name is the
  pack's id in the API, such as `/api/v1/packs/foundation/artifacts`: lower-case letters and digits, joined by single
  hyphens. Hidden entries, files and other names are not packs.
- **No levels:** every pack sits side by side and is served by its directory. A `pack_level` a pack declares is a
  display label that places and decides nothing ([ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/)).
- **Descriptor version:** a pack's `pack.yaml` declares `schema_version: "2.0"`. The service refuses a pack whose
  descriptor is older or unversioned, naming the remedy; see
  [Upgrade a stored pack to schema_version 2.0](/guides/compose-packs/#upgrade-a-stored-pack-to-schema_version-20).
- **When:** the directory is listed on every read, so a pack copied in while the service runs is served on the next
  request. A root or `packs` directory that does not exist yet holds no packs: the service starts and its offering is
  empty.
- **At the start** the log names the directory, for example
  `Packs are read from /home/me/charter/packs/<pack>/ (charter.config-root /home/me/charter, set with ...)`, and says
  so when it does not exist yet.

## Give it the Open Packs foundation packs

Open Packs publishes each pack of a release `v<X.Y.Z>` as its own archive, `<pack>-v<X.Y.Z>.tar.gz`, with a
`.sha256`, and a `registration-index-v<X.Y.Z>.json` that lists every pack's name, digest and dependencies, and its
`pack_level` label where the pack declares one.
The foundation of Open Packs is the `general-purpose` pack: it holds no artifacts of its own and depends on member packs
such as `foundation`, `writing` and `testing`, at the same release. Which members it has can change between releases, so
the steps below read them from the release's index. Their `pack_level` labels decide nothing.

**The foundation packs are ordinary packs.** Open Packs publishes them and recommends them for initial provisioning;
the service gives them no special place and no special rules
([ADR-0094](/adr/0094-the-pack-level-decides-no-write-registration-or-read/)). Registering them, like registering any
pack, makes them available and adopts them nowhere: an activation puts them in force only when it names them. You give
them to the service in either of two ways:

- **Register them** while the service runs, as you register any pack, and as the steps below do: each pack after the
  packs it depends on, so `general-purpose` last, since a registration is refused `pack_dependency_unknown` while a pack it
  depends on is not held.
- **Place them** in the configuration root before you start it (see [Place them instead](#place-them-instead)).
  Placing files stays supported ([ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/)).

Either way, a foundation pack can then be changed through the service like any pack, by a token that holds
`offering:publish`. `GET /packs/{packId}` then reads its `registrationState` as `modified`, and registering the
release archive again restores it ([ADR-0093](/adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version/)).

**Which Open Packs release.** Use the latest release that is compatible with your service. Each
[Open Packs release](https://github.com/open-kitty/open-packs/releases) says in its notes which Charter release its
packs were proven against. The latest one is usually right; if its notes ask for a newer service than yours, take the
newest release before it that does not. A pack written for another packs contract than the service reads
(`packsContractVersion` of `GET /info`) may be refused (see [When something is refused](#when-something-is-refused)). If your service is newer than any Open Packs release
was proven against, and refuses its packs, set `v` in [Get the service](#get-the-service) to the Charter release
those notes name.

1. In the first terminal, download the release's registration index, then `general-purpose` and every pack it depends on, and check them. The
   commands list each pack after the packs it depends on, the order a registration needs:

   ```bash
   op_v=$(latest open-kitty/open-packs)
   op=https://github.com/open-kitty/open-packs/releases/download/v$op_v
   printf 'op_v=%s\nop=%s\n' "$op_v" "$op" >> versions.env
   mkdir -p downloads
   curl -fsSL -o downloads/index.json "$op/registration-index-v$op_v.json"
   jq -r '(.packs | map({(.name): [.depends_on[].name]}) | add) as $deps
     | def closure($n): ($deps[$n][] | closure(.)), $n;
     reduce closure("general-purpose") as $p ([]; if index($p) then . else . + [$p] end) | .[]' \
     downloads/index.json > downloads/packs.txt
   while read -r p; do
     (cd downloads && curl -fsSLO "$op/$p-v$op_v.tar.gz" && curl -fsSLO "$op/$p-v$op_v.tar.gz.sha256")
   done < downloads/packs.txt
   (cd downloads && sha256sum --check *.sha256)
   ```

   To use an older release, set `op_v` to its version before the next lines. Every pack in `downloads/packs.txt`
   prints `OK`. The `.sha256` comes from the same release as the archive, so it shows that the download
   is complete, not who made it.

2. Start the service again with registration on. **Registration is off by default**
   (`charter.registration.enabled=false`): while it is off, every registration answers `503 pack_source_unavailable`,
   whose detail names the property to set.

   ```bash
   CHARTER_TOKEN="$(cat token)" java -jar "spec-kitty-charter-service-$v.jar" \
     --configRootLocation="$PWD/charter" --server.port=18080 \
     --charter.registration.enabled=true
   ```

   As an environment variable, a property is written in capitals with the dots replaced by underscores and the
   hyphens dropped: `CHARTER_REGISTRATION_ENABLED=true`. The second terminal is used from here on.

3. Register the packs, each after the packs it depends on. A registration sends the archive under the pack's
   id, which must equal the `name` its `pack.yaml` declares. It answers `202` with `Location`, the registration's
   status, which reads `pending`, then `running`, until its `state` is `succeeded` or `refused` (a refused one
   carries its `problem`). In the second terminal, read `versions.env` again, since it now names the Open Packs
   release. The shell function `register <pack id> <archive>` sends one archive and waits for the end. It stops and
   prints the answer when the service refuses the request outright:

   ```bash
   . ./versions.env
   register() {
     rm -f headers
     curl -sS -D headers -o answer.json -H "$auth" -H 'Content-Type: application/gzip' -X PUT \
       --data-binary @"$2" "$api/packs/$1" || return 1
     location=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
     [ -n "$location" ] || { cat answer.json; echo; return 1; }
     until s=$(curl -sS -H "$auth" "http://127.0.0.1:18080$location" | jq -c '{state, outcome: .result.outcome, problem}') \
       && echo "$s" | grep -qE '"state":"(succeeded|refused)"'; do sleep 1; done; echo "$1 $s"
   }
   while read -r p; do
     register "$p" "downloads/$p-v$op_v.tar.gz" || break
   done < downloads/packs.txt
   ```

   Each line ends `{"state":"succeeded","outcome":"created","problem":null}`. The service stores each pack under
   `charter/packs/<pack>/`, so it is served after a restart too.

4. The offering now lists the packs, and each reads `registrationState` `registered`:

   ```bash
   curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, level, registrationState}]'
   ```

### Place them instead

To give the service the packs without registering them, place them before it starts. Each archive holds one directory
named after its pack, which becomes the pack's directory:

```bash
mkdir -p charter/packs
while read -r p; do tar -xzf "downloads/$p-v$op_v.tar.gz" -C charter/packs; done < downloads/packs.txt
ls charter/packs
```

It lists the packs of `downloads/packs.txt`. Start the service as in [Start it and check it](#start-it-and-check-it),
and the offering lists them.

## Start an activation from a preset

An activation puts in force only what it selects, plus what its packs lock. A fresh activation over a large offering
holds next to nothing in force, and nothing is adopted for you because it happens to be on offer. To start from a
prepared baseline instead of choosing artifact by artifact, apply a **preset** a pack of the activation holds:
`PUT /activations/{activationId}/presets/{presetId}`, with `If-Match` on the activation's revision. A preset adds its
members to the selections, and keeps what is already selected.

1. Create an activation, `my-project`, over the `general-purpose` pack. Naming `general-purpose` brings the packs it depends on with it:

   ```bash
   curl -sS -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' -X PUT "$api/activations/my-project" \
     -d '{"schemaVersion": 2, "packs": [{"packId": "general-purpose"}]}' -D created.txt -o /dev/null
   head -1 created.txt
   ```

   The answer is `201`.

2. Apply its `minimal` preset. It selects a few foundational directives, a tactic and the `software-dev` mission
   type:

   ```bash
   rev=$(tr -d '\r' < created.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
   curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
     "$api/activations/my-project/presets/minimal" -d '{}' | jq -c '[.applied[] | "\(.kind) \(.artifactId)"]'
   ```

3. Read the effective guidance. This consults the action `implement` of `software-dev`:

   ```bash
   curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/context" \
     | jq -c '[.artifacts[] | .artifactId]'
   ```

   It prints the ids of the artifacts the preset put in force for this action, such as `DIRECTIVE_001` and
   `acceptance-test-first`.

4. Read the activation's artifacts of one kind through its `artifacts` link, a template with `{?kind,state}`:

   ```bash
   href=$(curl -sS -H "$auth" "$api/activations/my-project" | jq -r '._links.artifacts.href')
   curl -sS -H "$auth" "http://127.0.0.1:18080${href%%\{*}?kind=directive&state=active" \
     | jq -c '.items[] | {artifactId, state, reason}'
   ```

   Each item says whether the artifact is in force (`state`) and why (`reason`, here `selected`), and links its content
   (`artifact`).

A preset selects no agent profile unless it names one, so profile selection answers the pack's fallback profile
(`generic-agent`, fit `fallback`) until you select the profiles you work with. Select each one, with the activation's
current revision; it is then the candidate for its role:

```bash
curl -sS -D sel.txt -o /dev/null -H "$auth" "$api/activations/my-project"
rev=$(tr -d '\r' < sel.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
  "$api/activations/my-project/selections/agent_profile/implementer-ivan" -d '{}' | jq .applied
curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/profile-selection" \
  | jq '[.candidates[] | {id, fit}]'
```

`GET /packs/{packId}/presets` lists the presets a pack holds. Which preset is a good start is the packs' authors'
call, not the service's: the service applies what you choose.

To give other contributors the same activation, see [Share an activation with contributors](/guides/share-an-activation/).

## Register a pack while the service runs

The service runs with registration on since [Give it the Open Packs foundation packs](#give-it-the-open-packs-foundation-packs),
and the `register` function of that section is still defined in the second terminal. If you placed the foundation
packs instead, start the service with `--charter.registration.enabled=true` and define the function first.

1. Download the Open Packs `python` pack from the same release and check it. It depends on packs the service now
   holds. Use the second terminal. In a new one, first read `versions.env`, set `auth` and `api`, and define `register`:

   ```bash
   (cd downloads && curl -fsSLO "$op/python-v$op_v.tar.gz" && curl -fsSLO "$op/python-v$op_v.tar.gz.sha256" \
     && sha256sum --check "python-v$op_v.tar.gz.sha256")
   ```

2. Register it under its id:

   ```bash
   register python "downloads/python-v$op_v.tar.gz"
   ```

   It prints `python {"state":"succeeded","outcome":"created","problem":null}`.

3. Read the pack:

   ```bash
   curl -sS -H "$auth" "$api/packs/python" | jq -c '{packId, version}'
   curl -sS -H "$auth" "$api/packs/python/artifacts" | jq -c '[.items[] | {kind, id}]'
   ```

   The offering now lists `python` beside the foundation packs, an ordinary pack like them.

4. To bring it into force, add it to the activation's packs. `GET` answers the activation with its `config`; a `PUT`
   takes the bare config, with `If-Match` on the revision:

   ```bash
   curl -sS -D act.txt -H "$auth" "$api/activations/my-project" \
     | jq '.config | .packs += [{"packId": "python"}]' > config.json
   rev=$(tr -d '\r' < act.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
   curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
     "$api/activations/my-project" -d @config.json -o /dev/null -w '%{http_code}\n'
   ```

   The answer is `200`, and the activation's packs are `general-purpose` and `python`. Then select the artifacts you want in
   force, as above.

### Other sources of a registration

These sources are documented but not part of the recorded walk-through. Each is off by default; switch it on when you
start the service. Every key, with its default, is in the
[Configuration reference](/guides/configuration-reference/#service-keys); what each source does and refuses is in
[Building the service](/guides/service-build/#registering-packs).

| To register from | Set, beside `charter.registration.enabled=true` |
|---|---|
| A local directory | `charter.pack-sources.filesystem.enabled=true` and `charter.pack-sources.filesystem.root=<dir>`, a directory outside the configuration root |
| An https archive (`.tar.gz` or `.zip`) | `charter.pack-sources.https.enabled=true` and `charter.pack-sources.https.allowed-hosts=<host>,...` |
| A git repository | `charter.pack-sources.git.enabled=true`, `charter.pack-sources.git.allowed-hosts=<host>,...` and **git 2.43.0 or later** on the `PATH` or at `charter.pack-sources.git.executable` |

`POST /api/v1/packs` names the source and the pack id to register it under, and answers `202` with `Location` as
above. For example, with the filesystem source on and the pack's directory under `<dir>`:

```bash
curl -sS -D headers -H "$auth" -H 'Content-Type: application/json' "$api/packs" \
  -d '{"kind": "filesystem", "packId": "<id>", "path": "<directory under the root>"}' | jq .state
```

The other kinds take the same call with another body:

- an https archive: `{"kind": "https_archive", "packId": "<id>", "url": "https://<allowed host>/<archive>"}`, with
  an optional `sha256` the download must match. The service fetches it directly, through no proxy;
- a git repository: `{"kind": "git", "packId": "<id>", "url": "https://<allowed host>/<repo>.git", "ref":
  "refs/tags/<tag>"}`. `ref` may also be a commit id, or `refs/heads/<branch>`, which needs a `commit` or an
  `If-Match` / `If-None-Match: *` header. The service fetches one public repository over https, never checks out a
  work tree and refuses links and submodules.

[Compose packs](/guides/compose-packs/#register-a-pack) has the version rule, the dry run and the refusals of a
registration.

## Add your project's own pack

The recorded walk-through registered this example pack and read it back through the pack reads; adding it to an
activation and consulting it was not part of it.

Governance only your project holds goes in a pack of its own, registered like any pack. It has the same shape as
every other pack: a `pack.yaml` with a `pack_id` (a ULID) and a `pack_version`, the packs it builds on in
`depends_on`, and its artifacts in the plural kind directories
(`directives/`, `tactics/`, ...), each file valid under the packs contract the service reads. For example, a project
directive that builds on the Open Packs `foundation` pack, at the version the index lists:

```bash
foundation_version=$(jq -r '.packs[] | select(.name=="foundation") | .version' downloads/index.json)
mkdir -p my-project/directives
cat > my-project/pack.yaml <<YAML
schema_version: '2.0'
pack_id: 01MA0E0000P0JECT0CA1PACK00
pack_version: 0.1.0
name: my-project
depends_on:
- pack_id: 01M75HSYR9S9KPA372PHGT0EX3   # foundation's pack_id, from its pack.yaml
  range: ==$foundation_version
YAML
cat > my-project/directives/project-001-mission-scope.directive.yaml <<'YAML'
id: PROJECT_001
schema_version: '1.0'
title: Mission Type Scope Directive
intent: |
  Define the primary mission scope and core user outcome that this project optimizes for.
enforcement: required
validation_criteria:
- Every feature specification references the mission type.
YAML
tar -czf my-project.tgz -C my-project .
register my-project my-project.tgz
```

It prints `my-project {"state":"succeeded","outcome":"created","problem":null}`, and the offering lists `my-project`
beside the other packs. It declares no `pack_level`, so the offering's `level` for it is `null`. Then add
`{"packId": "my-project"}` to the activation's packs (as for `python`), and select `PROJECT_001`; a consultation then lists it as applying through `project`. [Check packs](/guides/check-packs/) shows how
to check the pack on your machine before you register it, and [Compose packs](/guides/compose-packs/) how its
references to other packs are written.

Earlier Spec Kitty releases kept a project's governance in `.kittify/charter/charter.md` (with `charter.yaml`
and `graph.yml` beside it) and could keep a project's own pack in `.kittify/charter-packs`. Spec Kitty 4.0.0 reads
neither ([upgrade guide](https://github.com/open-kitty/spec-kitty/blob/v4.0.0/docs/guides/how-to/installation/upgrade-to-4-0.md#3-re-author-governance-and-template-overrides)).
Keep the files as the record of what your team decided, and re-author what still applies:

- **Rules and terms specific to your project**, such as the directives of `charter.md` or the terms of
  `.kittify/glossaries/`: as artifacts of a pack like the one above, one file per artifact. Core's guide names such a
  pack `pack_level: project`. The service keeps a `pack_level` as a label and shows it as the offering's `level`, but
  nothing reads it ([ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/)):
  declaring it or not changes nothing.
- **Material other teams could use**: contribute it to [Open Packs](https://github.com/open-kitty/open-packs).

The `.kittify/charter-packs` layout is not a pack the service accepts: it has singular kind directories and another
graph format, among other differences. The service refuses it with `validation_failed`, naming each fault. Rewrite it
in the shape above; the service has no reader for the older one.

## From a source checkout

In a checkout of this repository, `./gradlew :deployable:bootJar` builds the jar as
`service/deployable/build/libs/deployable-<version>.jar`, and `scripts/usability/quickstart.sh` runs a similar
journey (placement, and registration from a filesystem source) over the charter's own example packs
(`service/packs/src/testFixtures/resources/example-packs`), which exist only in a checkout. It needs bash 3.2 or later,
Java 25 or later, `curl`, `jq`, `openssl` and `python3`. In a container you build, the same layout applies under the
image's configuration root (`CHARTER_CONFIGROOT`); see [Run the service in a container](/guides/run-in-a-container/).

## When the jar does not start

- **`java.lang.UnsupportedClassVersionError` at the start.** The message says the jar `has been compiled by a more
  recent version of the Java Runtime (class file version 69.0)` and that `this version of the Java Runtime only
  recognizes class file versions up to 65.0` (Java 21), or another number below 69.0. The `java` that ran it is older
  than Java 25. Install Java 25 or later, put it first on `PATH` or set `JAVA_HOME`, check it with `java -version`, and
  start the jar again.

## When something is refused

- **The offering is `partial` and lists the pack in `refusedClosures`, or an activation over it is refused.** A placed pack was written for
  another version of the packs contract, or breaks it. The `detail` names the file and the fault, for example
  `unknown relation 'in_tension_with'` in a graph document or `unknown key 'considerations'` in a tactic. Compare the
  pack's source with the `packsContractVersion` that `GET /info` reports, and take the packs from a release written for
  it.
- **The offering is empty.** The packs are not where the service looks: compare the `Packs are read from` line of the
  log with where you placed them.
- **`503 pack_source_unavailable`.** Its `detail` names what to set: registration or the source kind switched off
  (the property and its environment variable), or, for git, that no git was found, or the version found and the
  2.43.0 the source needs.
- **`500 pack_unreadable`, "`pack.yaml` of `<pack>` declares schema_version …; this service reads 2.0".** The pack
  predates the descriptor version this release reads. Register its 2.0 release at a newer `pack_version`, dependencies
  first, or remove it ([Compose packs](/guides/compose-packs/#upgrade-a-stored-pack-to-schema_version-20)).
- **`400` on `POST /packs`.** The body breaks the `PackSource` schema. The problem's `violations` name each breach at
  its JSON pointer, for example `/packId` with `missing_member`.
- **`422` on `PUT /activations/{activationId}` or `POST /activations`.** The activation document is refused; its `violations` name each refused part.

## What this page is qualified for

| Platform | State |
|---|---|
| Linux x64 | **Walked through** on 2026-12-30 with the latest releases of the service and of Open Packs on that day, on Eclipse Temurin 25: the commands from [Get the service](#get-the-service) to [Register a pack while the service runs](#register-a-pack-while-the-service-runs), with another port, in two interactive terminals under `bash` and under `zsh`, the alternative [Place them instead](#place-them-instead), and [Add your project's own pack](#add-your-projects-own-pack). Not part of it: the attestation check and [Other sources of a registration](#other-sources-of-a-registration). The record, with the versions used, is `.kittify/evidence/01MB3E7BY0XQQAQ705M93FXP3G/install-walkthrough.md` in this repository. **Walked again** on 2027-01-01 with the Charter service 0.3.0 and Open Packs 0.8.1, on OpenJDK 27 under `zsh`, with another port: from [Get the service](#get-the-service) to [Start an activation from a preset](#start-an-activation-from-a-preset), and on to an agent that asked the activation over MCP ([Connect an agent over MCP](/guides/connect-an-agent-over-mcp/)); the record is `kitty-specs/front-door-governed-agent-01MB91VF/research/walk-2027-01-01.md`. |
| Linux arm64, Windows x64 | The jar's launch is qualified by the release's jar journey; **the user steps of this page are not yet qualified.** |
| macOS arm64 | **Not qualified by the pipeline**, neither the launch nor the user steps: the release no longer runs a jar journey there (since 2026-12-23, [ADR-0090](/adr/0090-the-service-is-distributed-as-a-jar-native-image-retired/)). The jar is expected to run on Java 25 there. |
| Any other platform (macOS x64, Windows arm64, ...) | **Not yet qualified**, neither the launch nor the user steps. |

**What the jar journey covers, and what it does not.** On every release, the `jar-journey` jobs of `service.yml` start
the jar the build produced, the very file that is then released (each journey records its SHA-256, and the release
checks it), with stock Temurin 25, and run `scripts/release/smoke-service.sh` under bash (Git Bash on Windows). It
checks the launch, readiness on `GET /api/v1/info`, a governed read over a small smoke pack, registration of an
uploaded pack, and termination and cleanup. A release requires it to pass on linux-x64, linux-arm64 and windows-x64. It
does not download the release, check its digests or attestations, use Open Packs content, or follow the steps of this
page: on those platforms the user steps are not yet qualified, and commands may differ (the checksum tool on macOS, the
shell on Windows). This page gives the Linux commands only.
