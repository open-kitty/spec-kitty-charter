# Install walk-through of Run the service on rc.8, 2026-12-22 (Op 01MAG1SH46E0583ZMBPNZSTS7Y)

The dispatcher relayed the request to re-qualify the guide on the published rc.8 with Open Packs `v0.3.0`. I followed
`docs/guides/run-the-service.md` as a user would, with its versions moved to `0.1.0-rc.8` and `v0.3.0`. I worked in an
empty directory and used published assets only; I built nothing from a checkout. The method is the one of the rc.7
qualification (`.kittify/evidence/01MAC8TF4X84EYJ34HH095NB60/install-walkthrough.md`), with one addition: the
foundation packs were also registered on a fresh root, the path the guide said the next candidate would re-qualify.
The transcript is `walkthrough-transcript.txt` beside this file. In it, the working directory reads `<workdir>`.

## Setting

- **When:** 2026-12-22, 23:39 to 23:40 UTC.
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
- **What this run found.** The rc.8 service served the seven placed foundation packs with no refusal, and its logs
  hold no `WARN` line. It registered all eight packs it was sent: the seven foundation packs, and `python`. The rc.8
  pack-doctor (`validate --config-root ... --round-trip --full`, over the seven, `python` and the example project pack)
  answered exit 0: 9 packs, **0 violations**, 17 warnings, 0 notices. Each warning is a `README.md` or `.gitkeep` that
  is not pack content (`file_not_held`), as on rc.7.

## Step by step

Each step ran as the guide writes it, with the versions moved. Results are as the transcript records them.

| Guide section | Step | Result |
|---|---|---|
| Get the service | 1. Download the jar and `SHA256SUMS`; check | `spec-kitty-charter-service-0.1.0-rc.8.jar: OK` |
| | 2. `gh attestation verify ... --source-ref refs/tags/service-v0.1.0-rc.8` | exit 0, `verified` |
| | 3. Token | 65 bytes, mode `600` |
| Start it and check it | 1. Start on a new root | The log names `<root>/packs/<pack>/`; Tomcat started on port 18080 |
| | 3. `GET /info` | `serviceVersion` `0.1.0-rc.8`, `contractVersion` `0.2.0-rc.8`, `packsContractVersion` `0.1.0-rc.4` |
| | 4. API root | `["activations","artifacts","info","kinds","offering","self","service-desc"]`; `/api/v1` answers `308` to `/api/v1/` |
| | 5. Offering | `[]` |
| Give it the Open Packs foundation packs | 1. Seven archives and their `.sha256` | 7 × `OK` |
| | 2. Place | `architecture`, `built-in`, `foundation`, `planning-analysis`, `refactoring`, `testing`, `writing` |
| | 3. Offering | the seven packs, each `built-in`; no `WARN` in the log |
| Start a charter from a preset | 1. Create `my-project` over `built-in` | `201` |
| | 2. Apply `minimal` | five directives (`DIRECTIVE_001`, `_010`, `_024`, `_028`, `_030`), `mission_type software-dev`, `tactic acceptance-test-first` |
| | 3. Context of `implement` | `["DIRECTIVE_001","DIRECTIVE_010","DIRECTIVE_024","DIRECTIVE_028","DIRECTIVE_030","acceptance-test-first"]`, as the guide prints |
| | 4. Artifacts link, directives in force | five items, each `active`, `selected` |
| | Profile selection | `implementer-ivan` `added`; selection answers `implementer-ivan`, fit `primary` |
| | Presets of `built-in` | `default`, `minimal` |
| Register an org pack while the service runs | 1. Start with `--charter.registration.enabled=true` | started |
| | 2. `python-v0.3.0.tar.gz` and its `.sha256` | `OK` |
| | 3. Register under `python` | `"pending"`, then `{"state":"succeeded","outcome":"created","problem":null}` |
| | 4. Read it | `python` `3.0.0`, five artifacts; the offering lists it as `org` beside the seven; stored under `charter/packs/python/` |
| | 5. Add it to the activation | `200`; the activation's packs are `built-in` and `python` |
| Add your project's own pack | Register the example | `succeeded`, `created`; the offering lists `my-project` `0.1.0` as `project`. **Changed:** `foundation` of `v0.3.0` is `3.14.0`, so the example's `range` is `==3.14.0` (the page said `==3.13.0`) |
| Give it the Open Packs foundation packs, the registration path (new) | Fresh root, registration on: register `foundation`, `writing`, `testing`, `refactoring`, `architecture`, `planning-analysis`, then `built-in` | each `succeeded`, `created`; the offering lists the seven as `built-in`; `GET /packs/built-in` reads `registrationState` `registered`; an activation over `built-in` is `201` |

Not run, as on rc.7: [Other sources of a registration](/guides/run-the-service/#other-sources-of-a-registration), and
adding the example project pack to an activation and consulting it.

## The release's jar journeys

Read from the workflow runs, not run here:

- In run `51186501510` (workflow `service`, push of `5b7a6b6d`), `jar-journey` passed on linux-x64, linux-arm64,
  windows-x64 and macos-arm64.
- In run `51188070396` (workflow `service-release`), `jvm / jar-journey` passed on the same four.

## What this run verified, and what it did not

- **Verified here, on Linux x64 only:**
  - every qualified command of the page, against the published rc.8 assets and Open Packs `v0.3.0`;
  - the registration of the seven foundation packs;
  - pack-doctor rc.8 over the nine packs.
- **Not verified here:** the user steps on Linux arm64, Windows x64 and macOS arm64. Those platforms rest on the
  release's jar journey, which covers the launch and a smoke journey, not this page's steps.

## Changes to the page

- The versions: `0.1.0-rc.8`, `0.2.0-rc.8` and Open Packs `v0.3.0`.
- The Open Packs pairing paragraph.
- The project example's `range`, now `==3.14.0`.
- The registration path of the foundation packs, now qualified.
- The qualification table and the jar-journey paragraph.
