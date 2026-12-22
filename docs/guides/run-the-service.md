---
title: Run the service
description: Install the charter service from its release, give it the Open Packs foundation packs, and read the effective guidance of an activation; packs placed or registered.
doc_status: active
updated: 2026-12-22T00:00:00Z
type: Guide
kind: How-To
related:
  - guides/run-in-a-container
  - guides/compose-packs
  - guides/check-packs
  - guides/service-build
  - adr/0065-pack-registration-replaces-the-whole-pack
  - adr/0094-the-pack-level-decides-no-write-registration-or-read
  - adr/0020-offering-and-activations
  - adr/0090-the-service-is-distributed-as-a-jar-native-image-retired
audience:
  - profile: governance-lead
    guidance_text: Follow this to install the charter service from its release, give it the Open Packs foundation packs and read the guidance an activation puts in force.
  - profile: pack-author
    guidance_text: Follow this to try your packs in a running service, placed before the start or registered at run time.
---

# Run the service

This page installs the charter service from its published release and takes you to the effective guidance of an
activation. You download the service jar and check it, give the service the foundation packs of
[Open Packs](https://github.com/open-kitty/open-packs) by placing them in its configuration root, create an activation
from a preset, and register an org pack while the service runs.

The service jar holds no packs. A service started on an empty configuration root serves an empty offering until you
give it packs.

## What this page is qualified for

| Platform | State |
|---|---|
| Linux x64 | **Qualified by a recorded walk-through** on 2026-12-21, of `service-v0.1.0-rc.7` with Open Packs `v0.2.1`, on Ubuntu 24.04 with Eclipse Temurin 25.0.5+8: every command on this page from [Get the service](#get-the-service) to [Register an org pack while the service runs](#register-an-org-pack-while-the-service-runs), except [Other sources of a registration](#other-sources-of-a-registration); also the registration of the example in [Add your project's own pack](#add-your-projects-own-pack). The record is `.kittify/evidence/01MAC8TF4X84EYJ34HH095NB60/install-walkthrough.md` in this repository; the earlier one, of `service-v0.1.0-rc.6`, is `.kittify/evidence/01MA9CZG7MYJA9C2TCZAXVC5CR/install-walkthrough.md`. |
| Linux arm64, Windows x64 | The jar's launch is qualified by the release's jar journey; **the user steps of this page are not yet qualified.** |
| macOS arm64 | The release runs the jar journey and reports it, but it does not gate a release; **the user steps of this page are not yet qualified.** |
| Any other platform (macOS x64, Windows arm64, ...) | **Not yet qualified**, neither the launch nor the user steps. |

**What the jar journey covers, and what it does not.** On every release, the `jar-journey` jobs of `service.yml` start
the jar the build produced, the very file that is then released (each journey records its SHA-256, and the release
checks it), with stock Temurin 25, and run `scripts/release/smoke-service.sh` under bash (Git Bash on Windows). It
checks the launch, readiness on `GET /api/v1/info`, a governed read over a small smoke pack, registration of an
uploaded pack, and termination and cleanup. A release requires it to pass on linux-x64, linux-arm64 and windows-x64; on
`service-v0.1.0-rc.7` it passed on all four platforms, macOS arm64 included (run
[50794577780](https://github.com/open-kitty/spec-kitty-charter/actions/runs/50794577780)). It does not download the release, check its
digests or attestations, use Open Packs content, or follow the steps of this page: on those platforms the user steps
are not yet qualified, and commands may differ (the checksum tool on macOS, the shell on Windows). This page gives the
Linux commands only.

## What you need

- **Java 25 or later**, on `JAVA_HOME` or `PATH`. The release is qualified on Eclipse Temurin 25; another vendor's Java
  25 or later is expected to work but is not tested. The jar is the service's only distribution: there is no native
  executable and no published container image
  ([ADR-0090](/adr/0090-the-service-is-distributed-as-a-jar-native-image-retired/)). `java -version` shows the version
  that `java` runs.
- `curl`, `jq`, `sha256sum`, `tar` and `openssl` for the commands below. The [GitHub CLI](https://cli.github.com/)
  (`gh`) checks the jar's provenance; it is optional.
- **The token variable of your release.** From `service-v0.1.0-rc.4` on, the service reads its token from
  `CHARTER_TOKEN` (property `charter.token`, [ADR-0087](/adr/0087-scoped-bearer-tokens-and-the-four-authorities/)).
  `service-v0.1.0-rc.3` and earlier read `CHARTER_WORKTREE_TOKEN` and refuse to start without it; this page describes
  `0.1.0-rc.4` and later.

Run the commands from one empty working directory. Start the service in one terminal and send the requests from a
second one, in the same directory.

## Get the service

1. Download the jar and the release's checksums, and check the jar. Each release `service-v<version>` attaches
   `spec-kitty-charter-service-<version>.jar`, `SHA256SUMS` and a `.sha256` per asset
   ([Release a service version](/guides/service-build/#release-a-service-version)):

   ```bash
   v=0.1.0-rc.7
   base=https://github.com/open-kitty/spec-kitty-charter/releases/download/service-v$v
   curl -fsSLO "$base/spec-kitty-charter-service-$v.jar"
   curl -fsSLO "$base/SHA256SUMS"
   sha256sum --check --ignore-missing SHA256SUMS
   ```

   The last command prints `spec-kitty-charter-service-0.1.0-rc.7.jar: OK`.

2. Optionally, check that the release workflow built the jar from the release's tag. `gh` must be signed in
   (`gh auth login`):

   ```bash
   gh attestation verify "spec-kitty-charter-service-$v.jar" --repo open-kitty/spec-kitty-charter \
     --signer-workflow open-kitty/spec-kitty-charter/.github/workflows/service-release.yml \
     --source-ref "refs/tags/service-v$v" && echo verified
   ```

   It exits 0 when the attestation holds. Run without a terminal, as in the recorded walk-through, it printed nothing of
   its own, hence the `echo`.

3. Make a token of at least 32 characters, readable by you alone:

   ```bash
   (umask 077 && openssl rand -hex 32 > token)
   ```

## Start it and check it

1. Start the service on a configuration root of its own, here `charter/` in the working directory. It listens on
   `127.0.0.1` only. Without `--server.port` it takes a free port and logs it (`Tomcat started on port ...`):

   ```bash
   CHARTER_TOKEN="$(cat token)" java -jar spec-kitty-charter-service-0.1.0-rc.7.jar \
     --configRootLocation="$PWD/charter" --server.port=18080
   ```

   The log names where it reads packs. On a new root it says the directory does not exist yet, so no pack is served.

2. Every request needs the token as `Authorization: Bearer <token>`. In the second terminal:

   ```bash
   auth="Authorization: Bearer $(cat token)"
   api=http://127.0.0.1:18080/api/v1
   ```

3. Check which contracts the service implements. `contractVersion` names the operations it serves (the charter
   contract, released as `contract-charter-v<version>`), `packsContractVersion` the pack shapes it reads (the packs
   contract, released as `contract-packs-v<version>`), and `packSchemaVersions` the `schema_version` each kind of pack
   file must declare. A pack must be written for that packs contract; one written for another version may be refused:
   `422 validation_failed` when you register it, `500 pack_unreadable` when a placed pack is read.
   `service-v0.1.0-rc.7` answers `serviceVersion` `0.1.0-rc.7`, `contractVersion` `0.2.0-rc.7` and
   `packsContractVersion` `0.1.0-rc.4`:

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
- **Descriptor version:** a pack's `pack.yaml` declares `schema_version: "2.0"`. Releases after
  `service-v0.1.0-rc.7` refuse a pack whose descriptor is older or unversioned, naming the remedy; see
  [Upgrade a stored pack to schema_version 2.0](/guides/compose-packs/#upgrade-a-stored-pack-to-schema_version-20).
- **When:** the directory is listed on every read, so a pack copied in while the service runs is served on the next
  request. A root or `packs` directory that does not exist yet holds no packs: the service starts and its offering is
  empty.
- **At the start** the log names the directory, for example
  `Packs are read from /home/me/charter/packs/<pack>/ (charter.config-root /home/me/charter, set with ...)`, and says
  so when it does not exist yet.

## Give it the Open Packs foundation packs

Open Packs publishes each pack of a release `v<X.Y.Z>` as its own archive, `<pack>-v<X.Y.Z>.tar.gz`, with a
`.sha256`, and a `registration-index-v<X.Y.Z>.json` that lists every pack's name, level, digest and dependencies.
The foundation of Open Packs is the `built-in` pack: it holds no artifacts of its own and depends on six member packs,
`foundation`, `writing`, `testing`, `refactoring`, `architecture` and `planning-analysis`, at the same release. Their
`pack_level` labels decide nothing. Open Packs `v0.2.1` packs predate `schema_version: "2.0"`, so the release after
`service-v0.1.0-rc.7` refuses them until Open Packs publishes the release that moves its packs to 2.0 (and renames its
aggregator); that release's notes name it. This page stays qualified on `rc.7` with `v0.2.1` until both are
re-qualified.

**The foundation packs are ordinary packs.** Open Packs publishes them and recommends them for initial provisioning;
the service gives them no special place and no special rules
([ADR-0094](/adr/0094-the-pack-level-decides-no-write-registration-or-read/)). Registering them, like registering any
pack, makes them available and adopts them nowhere: an activation puts them in force only when it names them. You give
them to the service in either of two ways:

- **Place them** in the configuration root before you start it, as the steps below do. Placing files stays supported
  ([ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/)), and it is the path this page is qualified on.
- **Register them** while the service runs, as you register any pack (see
  [Register an org pack while the service runs](#register-an-org-pack-while-the-service-runs)): each pack after the
  packs it depends on, so `built-in` last, since a registration is refused `pack_dependency_unknown` while a pack it
  depends on is not held. Registering the foundation packs works from the release after `service-v0.1.0-rc.7`;
  `service-v0.1.0-rc.7` still refuses it `409 registration_conflict`, because there the level a pack declares decided
  its registration. **This path is not yet qualified:** this page stays qualified on placement until the next
  candidate's walk-through re-qualifies the registration path.

Either way, a foundation pack can then be changed through the service like any pack, by a token that holds
`offering:publish`. `GET /packs/{packId}` then reads its `registrationState` as `modified`, and registering the
release archive again restores it ([ADR-0093](/adr/0093-a-stored-pack-says-whether-it-is-the-content-recorded-for-its-version/)).
Foundation-pack provisioning automation is not a release prerequisite.

**Which Open Packs release.** No Open Packs release is written for packs contract `0.1.0-rc.4`, the one
`service-v0.1.0-rc.7` reads. Open Packs `v0.2.1`, the latest release, is proven against an unreleased charter commit
that precedes packs contract `0.1.0-rc.3` (its `charter.lock.yaml`). It is the release this page was qualified with:
`service-v0.1.0-rc.7` serves its packs with no refusal and no warning, and [`pack-doctor`](/guides/check-packs/) of
`service-v0.1.0-rc.7` finds no violation in them. None of its packs writes what packs contract `0.1.0-rc.4` refuses
(`excluding` on an agent profile, `target` and `args` in a skill's `expands_to`).

1. Download the seven archives of Open Packs `v0.2.1` and check them:

   ```bash
   op=https://github.com/open-kitty/open-packs/releases/download/v0.2.1
   mkdir -p downloads
   for p in built-in foundation writing testing refactoring architecture planning-analysis; do
     (cd downloads && curl -fsSLO "$op/$p-v0.2.1.tar.gz" && curl -fsSLO "$op/$p-v0.2.1.tar.gz.sha256")
   done
   (cd downloads && sha256sum --check *.sha256)
   ```

   Each archive prints `OK`. The `.sha256` comes from the same release as the archive, so it shows that the download
   is complete, not who made it.

2. Place them. Each archive holds one directory named after its pack, which becomes the pack's directory:

   ```bash
   mkdir -p charter/packs
   for a in downloads/*-v0.2.1.tar.gz; do tar -xzf "$a" -C charter/packs; done
   ls charter/packs
   ```

   It lists `architecture`, `built-in`, `foundation`, `planning-analysis`, `refactoring`, `testing` and `writing`.

3. Start the service again, with the same command as before, and set `auth` and `api` in the second terminal if it is
   a new one. The offering now lists the seven packs:

   ```bash
   curl -sS -H "$auth" "$api/offering" | jq -c '[.packs[] | {packId, level}]'
   ```

A later Open Packs release works the same way when it is written for the packs contract the service reads
(`packsContractVersion` of `GET /info`). Check that before you place it: a pack written for another version may be
refused (see [When something is refused](#when-something-is-refused)).

## Start a charter from a preset

An activation puts in force only what it selects, plus what its packs lock. A fresh activation over a large offering
holds next to nothing in force, and nothing is adopted for you because it happens to be on offer. To start from a
prepared baseline instead of choosing artifact by artifact, apply a **preset** a pack of the activation holds:
`PUT /activations/{activationId}/presets/{presetId}`, with `If-Match` on the activation's revision. A preset adds its
members to the selections, and keeps what is already selected.

1. Create an activation, `my-project`, over the `built-in` pack. Naming `built-in` brings its six members with it:

   ```bash
   curl -sS -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' -X PUT "$api/activations/my-project" \
     -d '{"schemaVersion": 2, "packs": [{"packId": "built-in"}]}' -D created.txt -o /dev/null
   head -1 created.txt
   ```

   The answer is `201`.

2. Apply its `minimal` preset. It selects five foundational directives, one tactic and the `software-dev` mission
   type:

   ```bash
   rev=$(tr -d '\r' < created.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
   curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
     "$api/activations/my-project/presets/minimal" -d '{}' | jq -c '[.applied[] | "\(.kind) \(.artifactId)"]'
   ```

3. Read the effective guidance. The action `implement` of `software-dev` is now consulted with six artifacts:

   ```bash
   curl -sS -H "$auth" "$api/activations/my-project/mission-types/software-dev/actions/implement/context" \
     | jq -c '[.artifacts[] | .artifactId]'
   ```

   It prints `["DIRECTIVE_001","DIRECTIVE_010","DIRECTIVE_024","DIRECTIVE_028","DIRECTIVE_030","acceptance-test-first"]`.

4. Read the activation's artifacts of one kind through its `artifacts` link, a template with `{?kind,state}`:

   ```bash
   href=$(curl -sS -H "$auth" "$api/activations/my-project" | jq -r '._links.artifacts.href')
   curl -sS -H "$auth" "http://127.0.0.1:18080${href%%\{*}?kind=directive&state=active" \
     | jq -c '.items[] | {artifactId, state, reason}'
   ```

   Each item says whether the artifact is in force (`state`) and why (`reason`, here `selected`), and links its body
   (`effective-artifact`).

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

## Register an org pack while the service runs

**Registration is off by default** (`charter.registration.enabled=false`). While it is off, every registration answers
`503 pack_source_unavailable`, whose detail names the property to set. Once it is on, every pack can be registered,
the foundation packs included from the release after `service-v0.1.0-rc.7` (see
[Give it the Open Packs foundation packs](#give-it-the-open-packs-foundation-packs)).

1. Stop the service and start it again with registration on:

   ```bash
   CHARTER_TOKEN="$(cat token)" java -jar spec-kitty-charter-service-0.1.0-rc.7.jar \
     --configRootLocation="$PWD/charter" --server.port=18080 \
     --charter.registration.enabled=true
   ```

   As an environment variable, a property is written in capitals with the dots replaced by underscores and the
   hyphens dropped: `CHARTER_REGISTRATION_ENABLED=true`.

2. Download the Open Packs `python` org pack and check it. It depends on `foundation` and `testing`, which the service
   now holds. In a new terminal, set `op=https://github.com/open-kitty/open-packs/releases/download/v0.2.1` first:

   ```bash
   (cd downloads && curl -fsSLO "$op/python-v0.2.1.tar.gz" && curl -fsSLO "$op/python-v0.2.1.tar.gz.sha256" \
     && sha256sum --check python-v0.2.1.tar.gz.sha256)
   ```

3. Register it by sending the archive, under the pack's id, which must equal the `name` its `pack.yaml` declares. The
   answer is `202` with `Location`, the registration's status to poll until its `state` is `succeeded` or `refused` (a
   refused one carries its `problem`):

   ```bash
   curl -sS -D headers -H "$auth" -H 'Content-Type: application/gzip' -X PUT \
     --data-binary @downloads/python-v0.2.1.tar.gz "$api/packs/python" | jq .state
   status=$(tr -d '\r' < headers | awk -F': ' 'tolower($1)=="location" {print $2}')
   until s=$(curl -sS -H "$auth" "http://127.0.0.1:18080$status" | jq -c '{state, outcome: .result.outcome, problem}') \
     && echo "$s" | grep -qE '"state":"(succeeded|refused)"'; do sleep 1; done; echo "$s"
   ```

   The first answer is `"pending"`, and the status reads `running` while the service works. The loop waits until it
   ends: `{"state":"succeeded","outcome":"created","problem":null}`.

4. Read the pack:

   ```bash
   curl -sS -H "$auth" "$api/packs/python" | jq -c '{packId, version}'
   curl -sS -H "$auth" "$api/packs/python/artifacts" | jq -c '[.items[] | {kind, id}]'
   ```

   The offering now lists `python` as an org pack beside the seven foundation packs. The service stored it under
   `charter/packs/python/`, so it is served after a restart too.

5. To bring it into force, add it to the activation's packs. `GET` answers the activation with its `config`; a `PUT`
   takes the bare config, with `If-Match` on the revision:

   ```bash
   curl -sS -D act.txt -H "$auth" "$api/activations/my-project" \
     | jq '.config | .packs += [{"packId": "python"}]' > config.json
   rev=$(tr -d '\r' < act.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
   curl -sS -H "$auth" -H "If-Match: $rev" -H 'Content-Type: application/json' -X PUT \
     "$api/activations/my-project" -d @config.json -o /dev/null -w '%{http_code}\n'
   ```

   The answer is `200`, and the activation's packs are `built-in` and `python`. Then select the artifacts you want in
   force, as above.

### Other sources of a registration

These sources are documented but not part of the recorded walk-through. Each is off by default; switch it on when you
start the service. The full list, with defaults, is in [Building the service](/guides/service-build/#registering-packs).

| To register from | Set, beside `charter.registration.enabled=true` |
|---|---|
| A local directory | `charter.pack-sources.filesystem.enabled=true` and `charter.pack-sources.filesystem.root=<dir>`, a directory outside the configuration root |
| An https archive (`.tar.gz` or `.zip`) | `charter.pack-sources.https.enabled=true` and `charter.pack-sources.https.allowed-hosts=<host>,...` |
| A git repository | `charter.pack-sources.git.enabled=true`, `charter.pack-sources.git.allowed-hosts=<host>,...` and **git 2.43.0 or later** on the `PATH` or at `charter.pack-sources.git.executable` |

`POST /api/v1/packs` names the source and the pack id to register it under, and answers `202` with `Location` as
above. For example, with the filesystem source on and the org pack's directory under `<dir>`:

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

The recorded walk-through registered this example pack and read it back as a project pack; adding it to an
activation and consulting it was not part of it.

Governance only your project holds goes in a pack of its own, registered like any pack. It has the same shape as
every other pack: a `pack.yaml` with a `pack_id` (a ULID) and a `pack_version`, the packs it builds on in
`depends_on`, and its artifacts in the plural kind directories
(`directives/`, `tactics/`, ...), each file valid under the packs contract the service reads. For example, a project
directive that builds on the Open Packs `foundation` pack:

```bash
mkdir -p my-project/directives
cat > my-project/pack.yaml <<'YAML'
schema_version: '2.0'
pack_id: 01MA0E0000P0JECT0CA1PACK00
pack_version: 0.1.0
name: my-project
depends_on:
- pack_id: 01M75HSYR9S9KPA372PHGT0EX3   # foundation's pack_id, from its pack.yaml
  range: ==3.13.0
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
curl -sS -H "$auth" -H 'Content-Type: application/gzip' -X PUT --data-binary @my-project.tgz "$api/packs/my-project"
```

Poll the registration until it `succeeded` (the loop above), add `{"packId": "my-project"}` to the activation's packs
(as for `python`), and select
`PROJECT_001`; a consultation then lists it as applying through `project`. [Check packs](/guides/check-packs/) shows how
to check the pack on your machine before you register it, and [Compose packs](/guides/compose-packs/) how its
references to other packs are written.

The project pack that Spec Kitty core synthesizes into `.kittify/charter-packs` (4.0.0 release candidates) has an
older shape: no `pack_version`, singular kind directories, a single `graph.yaml` instead of the graph files the packs contract reads (`drg/fragment.yaml`, or `<kind>.graph.yaml`
files at the pack root, as Open Packs ships them), keys the
schemas do not declare (`procedures` on a directive) and unqualified references. The service refuses it with
`validation_failed`, naming each fault. Rewrite it in the shape above; the service has no reader for the older one.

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

- **`500 pack_unreadable` on the offering, or `500` when an activation is created.** A placed pack was written for
  another version of the packs contract, or breaks it. The `detail` names the file and the fault, for example
  `unknown relation 'in_tension_with'` in a graph document or `unknown key 'considerations'` in a tactic. Compare the
  pack's source with the `packsContractVersion` that `GET /info` reports, and take the packs from a release written for
  it.
- **The offering is empty.** The packs are not where the service looks: compare the `Packs are read from` line of the
  log with where you placed them.
- **`503 pack_source_unavailable`.** Its `detail` names what to set: registration or the source kind switched off
  (the property and its environment variable), or, for git, that no git was found, or the version found and the
  2.43.0 the source needs.
- **A registration of a foundation pack ends `refused` with `409 registration_conflict`, "A built-in pack is
  read-only".** The service is `service-v0.1.0-rc.7` or earlier, where the level a pack declared decided its
  registration. Place the pack in `<root>/packs/` instead, or run a later release (see
  [Give it the Open Packs foundation packs](#give-it-the-open-packs-foundation-packs)).
- **`500 pack_unreadable`, "`pack.yaml` of `<pack>` declares schema_version …; this service reads 2.0".** The pack
  predates the descriptor version this release reads. Register its 2.0 release at a newer `pack_version`, dependencies
  first, or remove it ([Compose packs](/guides/compose-packs/#upgrade-a-stored-pack-to-schema_version-20)).
- **`400` on `POST /packs`.** The body breaks the `PackSource` schema. The problem's `violations` name each breach at
  its JSON pointer, for example `/packId` with `missing_member`.
- **`422` on `PUT /activations/{activationId}` or `POST /activations`.** The activation document is refused; its `violations` name each refused part.
