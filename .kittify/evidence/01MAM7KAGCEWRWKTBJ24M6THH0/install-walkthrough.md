# Install walk-through of Run the service on rc.10, 2026-12-24 (Op 01MAM7KAGCEWRWKTBJ24M6THH0)

The dispatcher asked for the guide to be re-qualified on `service-v0.1.0-rc.10` with Open Packs `v0.4.0`, the first
Open Packs release with Charter S2: every descriptor is `schema_version: "2.0"`, and its aggregator `built-in` is
renamed `general-purpose`. The page's own note held it on rc.8 with `v0.3.0` until both were published.

I followed `docs/guides/run-the-service.md` as a user would, in the form it has after this change. I worked in an
empty directory and used published assets only; I built nothing from a checkout. The method is that of the rc.8
qualification (`.kittify/evidence/01MAG1SH46E0583ZMBPNZSTS7Y/install-walkthrough.md`).

- **The run** is `walkthrough-transcript.txt`, a `bash -x` trace of `walkthrough-journey.sh`, the page's commands
  in order, with the service started and stopped between sections. The script also prints what this record states
  about the setting: the time, the OS, the tools, every digest, pack-doctor's summaries and the log checks.
  - In the transcript, the working directory reads `<workdir>` and the throwaway token reads `<token>`.
  - `bash -x` does not trace heredoc bodies: the example pack's files are in the script.
  - The script passes `jq -c` where the page prints indented JSON: the same values, on one line.
- **Earlier attempts are not recorded.** The first (14:35 UTC) had a fault of the script: its stop function killed a
  wrapper shell, not the JVM, so the second start found the port taken, and registration went to the first service,
  which has registration off (`503`). The script now runs the JVM as the background job itself, refuses to start one
  while the port answers, and waits for the port to close after a stop. Two clean runs followed (14:46 and 14:53 UTC)
  with the same results. The second, recorded here, adds the setting and evidence lines an adversarial review of
  the first asked for.

## Setting

- **When:** 2026-12-24, 14:53:26 to 14:54:32 UTC.
- **OS:** Ubuntu 24.04.5 LTS, Linux x86_64, in a cloud session container. Tools: `curl` 8.5.0, `jq` 1.7, `gh` 2.89.0.
- **Java:** Eclipse Temurin 25.0.5+8 (`openjdk version "25.0.5" 2026-10-20 LTS`), the JVM on the session's `PATH`.
- **Environment of the JVM:** every `java` call ran as `env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS
  java ...`, as the earlier walk-throughs and `scripts/release/smoke-service.sh` do. No service log and no pack-doctor
  output holds a `Picked up` line. The downloads (`curl`, `gh`) went through the session's HTTPS proxy.
- **Service** (tag, commit and publication read from the GitHub release, not from the run): release
  `service-v0.1.0-rc.10`, a pre-release published 2026-12-24 at 09:35 UTC. Its tag is at commit
  `03579a6e81693350f8c85cbe0a975637b85872c4`, as is `contract-charter-v0.2.0-rc.10`. The packs contract is
  `contract-packs-v0.1.0-rc.5`, unchanged.
  - The jar is `spec-kitty-charter-service-0.1.0-rc.10.jar`, SHA-256
    `753b854686d93911c23245e9d126e7cc3013ca0c1612aca1e6075c0ed097c429`.
  - The pack-doctor jar is `pack-doctor-0.1.0-rc.10.jar`, SHA-256
    `316225b8ed64a01a8927d0c660e55212f5193062db5ba3ab921e06af9a925207`.
- **Packs** (commit and publication read from the GitHub release; the digests are in the transcript): Open Packs
  release `v0.4.0`, at commit `43b629db1299f76e4715ae173b450a15aeb2ed08`, published 2026-12-24 at
  13:19 UTC:

  | Archive | SHA-256 |
  |---|---|
  | `architecture-v0.4.0.tar.gz` | `1470d95f1b9a016218901c2fe9e8726a6ee6e670c23dd55d42220e55845242cd` |
  | `foundation-v0.4.0.tar.gz` | `bf33b982689ebc06e5881de06309de52415573b9fb8a5ec5478c3e98f31b66a8` |
  | `general-purpose-v0.4.0.tar.gz` | `c0eb6c2c19c2eb680f23b556f24ba255b6b04d07d57ed1b49e2714c45a6f3d4e` |
  | `planning-analysis-v0.4.0.tar.gz` | `cd08dc16652dfdb6dca7dda595c660c9db0a5f88aa9619b9e88126aa172880a5` |
  | `python-v0.4.0.tar.gz` | `cc4032d4c42f586d115875b8b70fc9075fd0bb7784be17153a298487b1289089` |
  | `refactoring-v0.4.0.tar.gz` | `90a6b957b7f68bc574d08492fb7428ea496fa35f969e486e796f9847d90041c7` |
  | `testing-v0.4.0.tar.gz` | `b579e5575a1be241c77593e02e2f91ca563f540bcf2e9a980359ab2a0d4d3351` |
  | `writing-v0.4.0.tar.gz` | `dcc5b9a2d4932feec042ae88558aae08b538ec9fa2ab81f04cbf8840fab7217f` |

## The Open Packs pairing

- **What the pairing is** (read from Open Packs, not from the run). Open Packs `v0.4.0`'s `charter.lock.yaml` pins
  this very release, `service-v0.1.0-rc.10`
  (commit `03579a6e`, both jar digests as above). Its CI ran that release's pack-doctor and service over every pack.
  So, unlike earlier pairings, the Open Packs release is proven against the service it is installed on.
- **What this run found.**
  - The rc.10 service registered the nine packs it was sent, each `created`: the seven foundation packs, `python` and
    the example project pack. It also served the eight placed (the seven and `python`). None of the four service logs
    holds a `WARN` line.
  - The rc.10 pack-doctor (`validate --config-root ... --round-trip --full`) answered exit 0 and **0 violations** both
    times:
    - over the registered root: 9 packs and 0 warnings;
    - over the placed root: 8 packs and 17 warnings, 16 `README.md` files and one `.gitkeep`, none of them pack
      content (`file_not_held`).
  - So registration stored none of those 17 files.

## Step by step

Each step ran as the guide writes it. The results are as the transcript records them.

| Guide section | Step | Result |
|---|---|---|
| Get the service | 1. Download the jar and `SHA256SUMS`, and check them | `spec-kitty-charter-service-0.1.0-rc.10.jar: OK` |
| | 2. `gh attestation verify ... --source-ref refs/tags/service-v0.1.0-rc.10` | exit 0, `verified` |
| | 3. Token | made, mode `600` |
| Start it and check it | Start on an empty root | the log names `<workdir>/charter/packs/<pack>/` |
| | `GET /info` | `serviceVersion` `0.1.0-rc.10`, `contractVersion` `0.2.0-rc.10`, `packsContractVersion` `0.1.0-rc.5` |
| | API root | `["activations","artifacts","info","kinds","offering","self","service-desc"]` |
| | Offering | `[]` |
| Give it the Open Packs foundation packs | 1. Seven archives and their `.sha256` | 7 × `OK` |
| | 2. Start with `--charter.registration.enabled=true` | started |
| | 3. `register` the six members, then `general-purpose` | each `{"state":"succeeded","outcome":"created","problem":null}`; the service stored them under `charter/packs/` |
| | (beyond the page) `registration-index-v0.4.0.json` | each pack with its `pack_level` label, which every Open Packs pack declares |
| | 4. Offering | the seven packs, each `registered`; each declares the label `built-in`, echoed as `level` |
| Start a charter from a preset | Create `my-project` over `general-purpose` | `201` |
| | Apply `minimal` | five directives (`DIRECTIVE_001`, `_010`, `_024`, `_028`, `_030`), `mission_type software-dev`, `tactic acceptance-test-first` |
| | Context of `implement` | `["DIRECTIVE_001","DIRECTIVE_010","DIRECTIVE_024","DIRECTIVE_028","DIRECTIVE_030","acceptance-test-first"]`, as the guide prints |
| | Artifacts link, directives in force | five items, each `active`, `selected` |
| | Profile selection before any is selected | `generic-agent`, fit `fallback`, as the page says |
| | Select `implementer-ivan` | `added`; selection answers `implementer-ivan`, fit `primary` |
| | `GET /packs/general-purpose/presets` | `default`, `minimal` |
| Register a pack while the service runs | 1. `python-v0.4.0.tar.gz` and its `.sha256` | `OK` |
| | 2. `register python ...` | `succeeded`, `created` |
| | 3. Read it | `python` `3.1.0`, five artifacts |
| | 4. Add it to the activation | `200`; the activation's packs are `general-purpose` and `python` |
| Add your project's own pack | `register my-project my-project.tgz` | `succeeded`, `created`; the offering lists `my-project` `0.1.0` with `level` `null`. **Changed:** `foundation` of `v0.4.0` is `4.0.0`, so the example's `range` is `==4.0.0` (the page said `==3.14.0`) |
| (beyond the page) | Restart on the same root | the nine registered packs are served |
| (beyond the page) | pack-doctor over the registered root | exit 0, 9 packs, 0 violations, 0 warnings |
| Place them instead | Unpack the archives into a fresh root and start on it | the seven foundation packs are served, each `unrecorded`, and `python` with them: the script runs placement last, when `python`'s archive is in `downloads/` too. In the page's order, placement comes before `python` is downloaded, so `ls` lists the seven the page names |
| (beyond the page) | pack-doctor over the placed root | exit 0, 8 packs, 0 violations, 17 `file_not_held` warnings |

Not run: [Other sources of a registration](/guides/run-the-service/#other-sources-of-a-registration). Neither did the
earlier walk-throughs run it.

Checked after the 14:46 clean run, on its registered root, and not part of the qualification (no transcript): adding `my-project` to the
activation answered `200`; selecting `PROJECT_001` answered `added`; the `implement` context then lists `PROJECT_001`
with `appliesThrough` `project`, as the page says.

## The release's jar journeys

Read from the workflow runs, not run here:

- In run `51550125763` (workflow `service`, push of `03579a6e`), `jar-journey` passed on linux-x64, linux-arm64 and
  windows-x64.
- In run `51551305350` (workflow `service-release`), `jvm / jar-journey` passed on the same three.

## What this run verified, and what it did not

- **Verified here, on Linux x64 only:**
  - every qualified command of the page against the published rc.10 assets and Open Packs `v0.4.0`;
  - the placement alternative;
  - pack-doctor rc.10 over the registered and over the placed packs.
- **Not verified here:** the user steps on Linux arm64 and Windows x64. Those platforms rest on the release's jar
  journey, which covers the launch and a smoke journey, not this page's steps. macOS arm64 is not qualified at all.

## Changes to the page

- The versions: `0.1.0-rc.10`, `0.2.0-rc.10`, packs contract `0.1.0-rc.5`, and Open Packs `v0.4.0`.
- The aggregator `general-purpose` in place of `built-in`: the member paragraph (which names the old name), the
  registration order, the activation, the `ls` listing and the activation's packs.
- The paragraph that held the page on rc.8 with `v0.3.0` is removed. The "Which Open Packs release" paragraph now
  describes `v0.4.0`, and says releases before it are refused. That follows from the descriptor version (see
  "Where the service finds its packs"); this run did not try one.
- The example's `range`, now `==4.0.0`.
- **A correction:** the page said the offering lists `my-project` "as a `project` pack". Under Charter S2
  (ADR-0095) a `pack_level` is a display label, echoed only when the pack declares one. The example declares none,
  so the offering's `level` for it is `null`. That was already so on rc.10 before this change. The page now says so.
- The registration index sentence: the index carries a pack's `pack_level` label where the pack declares one.
- The qualification table and the jar-journey paragraph.
