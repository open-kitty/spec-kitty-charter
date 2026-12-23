# Install walk-through of Run the service on rc.8, 2026-12-22 (Op 01MAG1SH46E0583ZMBPNZSTS7Y)

The dispatcher relayed the request to re-qualify the guide on the published rc.8 with Open Packs `v0.3.0`, and then a
second request: the walk-through should register the foundation packs, as any pack is registered, rather than place
them. Registering worked on rc.8, so the guide now walks registration and keeps placement as an alternative.

I followed `docs/guides/run-the-service.md` as a user would, in the form it has after that change, with its versions
moved to `0.1.0-rc.8` and `v0.3.0`. I worked in an empty directory and used published assets only; I built nothing
from a checkout. The method is the one of the rc.7 qualification
(`.kittify/evidence/01MAC8TF4X84EYJ34HH095NB60/install-walkthrough.md`).

Two runs are recorded:

- **The registration journey** (`walkthrough-transcript.txt`): the page as it now reads, which this record
  qualifies.
- **An earlier run of the placement journey** (`walkthrough-transcript-placement.txt`), on the page as it read
  before the change. It showed the same results, and in it the foundation packs were also registered on a fresh root.

In both transcripts the working directory reads `<workdir>`.

## Setting

- **When:** the registration journey ran on 2026-12-23, 00:21 to 00:22 UTC; the placement journey ran on
  2026-12-22, 23:39 to 23:40 UTC.
- **OS:** Ubuntu 24.04.5 LTS, Linux x86_64, in a cloud session container. Tools: `curl` 8.5.0, `jq` 1.7, `gh` 2.89.0.
- **Java:** Eclipse Temurin 25.0.5+8 (`openjdk version "25.0.5" 2026-10-20 LTS`). It is the JVM on the session's
  `PATH`.
- **Environment of the JVM:** every `java` call ran as `env -u JAVA_TOOL_OPTIONS -u JDK_JAVA_OPTIONS -u _JAVA_OPTIONS
  java ...`, as the rc.7 walk-through and `scripts/release/smoke-service.sh` do. No service log and no pack-doctor
  output holds a `Picked up` line. The downloads (`curl`, `gh`) went through the session's HTTPS proxy. The service
  itself made no outbound call.
- **Service:** release `service-v0.1.0-rc.8`, a pre-release published 2026-12-22 at 23:03 UTC. Its tag is at commit
  `5b7a6b6d05845b601527b1d82c81f4f40544d2ed`, as is `contract-charter-v0.2.0-rc.8`.
  - The jar is `spec-kitty-charter-service-0.1.0-rc.8.jar`, SHA-256
    `9c4456f83424e15477ae585ec84b15dcf0896d38cfa8657ac5752113477132e4`.
  - The pack-doctor jar is `pack-doctor-0.1.0-rc.8.jar`, SHA-256
    `127a6935a21e4d83aaeea67d1bae38cec03fd2be3327e5cf729dc394b659373f`.
- **Packs:** Open Packs release `v0.3.0`, at commit `6b7b0b1bc4b39789d4b8057c716030d70adfa24a`, published 2026-12-21:

  | Archive | SHA-256 |
  |---|---|
  | `architecture-v0.3.0.tar.gz` | `6b1c8b30a1f15466e79ff153d2222089812890b933979e9ffb3c01581dac351f` |
  | `built-in-v0.3.0.tar.gz` | `d90d7aab72a9711dcdf118fc1d2847f59665037958d5601365d36244e594889c` |
  | `foundation-v0.3.0.tar.gz` | `12358e7d4f2007fad416d941cd435b5f77f1baa0efaaf3490a38bcb912a731a1` |
  | `planning-analysis-v0.3.0.tar.gz` | `e71af3f1bc03b534ea412f815e026fc3314a75aac869366f8d1238a95605f179` |
  | `python-v0.3.0.tar.gz` | `90cc8ef4367b0ca7b1dd4a67b8f7586e3f8c1777609e898dafa204cf7809ea5e` |
  | `refactoring-v0.3.0.tar.gz` | `d5969d5efb192ecfde30cca39482013532829fd706804b39ab671eb00670d821` |
  | `testing-v0.3.0.tar.gz` | `3e74ad9cb1d5e128737c1728c6acff2f8fa380920a61f474e61a1f94c336e191` |
  | `writing-v0.3.0.tar.gz` | `94013debbe711de31a6e2e0207ec0003725ea49faf1237c4947affc27f1cbaf0` |

## The Open Packs pairing

- **What the pairing is.** Open Packs `v0.3.0`'s `charter.lock.yaml` pins `service-v0.1.0-rc.7` (commit `40c66b7e`).
  That release reads packs contract `0.1.0-rc.4`, the same one `service-v0.1.0-rc.8` reads. So, unlike `v0.2.1`, which
  the rc.7 page used, this release is proven against a charter that reads the packs contract rc.8 reads.
- **What these runs found.**
  - The rc.8 service registered the eight packs it was sent, each `created`: the seven foundation packs, and
    `python`. It also served the seven placed. No service log holds a `WARN` line.
  - The rc.8 pack-doctor (`validate --config-root ... --round-trip --full`) answered exit 0 and **0 violations** both
    times:
    - over the registered root (the seven, `python` and the example project pack): 9 packs and 0 warnings;
    - over the placed root (the placement run): 9 packs and 17 warnings, each a `README.md` or `.gitkeep` that is not
      pack content (`file_not_held`), as on rc.7.
  - So registration stored none of those 17 files: the stored packs hold only what the packs contract models.

## Step by step: the registration journey

Each step ran as the guide writes it, with the versions moved. The results are as the transcript records them.

| Guide section | Step | Result |
|---|---|---|
| Get the service | 1. Download the jar and `SHA256SUMS`, and check them | `spec-kitty-charter-service-0.1.0-rc.8.jar: OK` |
| | 2. `gh attestation verify ... --source-ref refs/tags/service-v0.1.0-rc.8` | exit 0, `verified` |
| | 3. Token | made, mode `600` |
| Start it and check it | `GET /info` | `serviceVersion` `0.1.0-rc.8`, `contractVersion` `0.2.0-rc.8`, `packsContractVersion` `0.1.0-rc.4` |
| | API root | `["activations","artifacts","info","kinds","offering","self","service-desc"]` |
| | Offering | `[]` |
| Give it the Open Packs foundation packs | 1. Seven archives and their `.sha256` | 7 × `OK` |
| | 2. Start with `--charter.registration.enabled=true` | started |
| | 3. `register` the six members, then `built-in` | each `{"state":"succeeded","outcome":"created","problem":null}`; the service stored them under `charter/packs/` |
| | 4. Offering | the seven packs, each `built-in` and `registered` |
| Start a charter from a preset | Create `my-project` over `built-in` | `201` |
| | Apply `minimal` | five directives (`DIRECTIVE_001`, `_010`, `_024`, `_028`, `_030`), `mission_type software-dev`, `tactic acceptance-test-first` |
| | Context of `implement` | `["DIRECTIVE_001","DIRECTIVE_010","DIRECTIVE_024","DIRECTIVE_028","DIRECTIVE_030","acceptance-test-first"]`, as the guide prints |
| | Artifacts link, directives in force | five items, each `active`, `selected` |
| | Profile selection | `implementer-ivan` `added`; selection answers `implementer-ivan`, fit `primary` |
| Register an org pack while the service runs | 1. `python-v0.3.0.tar.gz` and its `.sha256` | `OK` |
| | 2. `register python ...` | `succeeded`, `created` |
| | 3. Read it | `python` `3.0.0`, five artifacts; the offering lists it as `org` beside the seven |
| | 4. Add it to the activation | `200` |
| Add your project's own pack | `register my-project my-project.tgz` | `succeeded`, `created`; the offering lists `my-project` `0.1.0` as `project`. **Changed:** `foundation` of `v0.3.0` is `3.14.0`, so the example's `range` is `==3.14.0` (the page said `==3.13.0`) |
| (beyond the page) | Restart on the same root | the nine registered packs are served |
| Place them instead | Unpack the archives into another root and start on it | the seven foundation packs are served (with `python`, whose archive was in `downloads/` too) |

Not run: [Other sources of a registration](/guides/run-the-service/#other-sources-of-a-registration), and adding the
example project pack to an activation and consulting it. Neither ran on rc.7 either.

## The release's jar journeys

Read from the workflow runs, not run here:

- In run `51186501510` (workflow `service`, push of `5b7a6b6d`), `jar-journey` passed on linux-x64, linux-arm64,
  windows-x64 and macos-arm64.
- In run `51188070396` (workflow `service-release`), `jvm / jar-journey` passed on the same four.

## What this run verified, and what it did not

- **Verified here, on Linux x64 only:**
  - every qualified command of the page, the registration of the foundation packs included, against the published
    rc.8 assets and Open Packs `v0.3.0`;
  - the placement alternative;
  - pack-doctor rc.8 over the registered and over the placed packs.
- **Not verified here:** the user steps on Linux arm64, Windows x64 and macOS arm64. Those platforms rest on the
  release's jar journey, which covers the launch and a smoke journey, not this page's steps.

## Changes to the page

- The foundation packs are now **registered** in the walk-through ("Give it the Open Packs foundation packs"), as any
  pack is registered. Placing them is the documented alternative ("Place them instead").
- A `register` shell function sends one archive and waits for its status. The org pack and the project pack use it
  too.
- The org-pack section no longer restarts the service: registration is on from the foundation packs on.
- The versions: `0.1.0-rc.8`, `0.2.0-rc.8` and Open Packs `v0.3.0`.
- The Open Packs pairing paragraph.
- The example's `range`, now `==3.14.0`.
- The qualification table and the jar-journey paragraph.
