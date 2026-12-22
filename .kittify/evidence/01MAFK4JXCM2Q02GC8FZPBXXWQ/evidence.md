# Interim RC check: Charter main with Open Packs v0.3.0, 2026-12-22 (Op 01MAFK4JXCM2Q02GC8FZPBXXWQ)

The Operator instructed (22 Dec 2026, relayed by the Root Dispatcher): "Check whether there is a concrete technical
reason why the current main cannot be usefully consumed with the existing Open Packs distribution. If there is none,
prepare an interim release for Operator publication." This record covers that check and the release preparation.
**No blocker was found.**

The evidence applies to the composition below only. A later breaking change needs renewed verification.

## Composition exercised

- **Charter:**
  - The service and pack-doctor built at main `1f18ab922b` (`0.1.0-SNAPSHOT`):
    - service jar SHA-256 `8b83f64efd075a73be8c9c9270768cfea7e2b1a92e4017a10fb705492a656680`;
    - pack-doctor SHA-256 `6f2c902627faa1a7239b97cd3cb8a46ac0db3a6d37079fb6ab7e7cf1e0bd1234`.
  - The same tree with the release commits applied, `61e22cd78`, which change only versions and the CHANGELOG:
    - `deployable-0.1.0-rc.8.jar`, SHA-256 `c29c948804e6fbf283242c29d7bfa1e5f55eeb57aa8c766d8c2d849fe628b235`;
    - `pack-doctor-0.1.0-rc.8.jar`, SHA-256 `b2b112942ad3c7e663ee6c4d752fc4511449e2888b2457c7bd5352ab65dcfaca`.
  - `GET /info` of the rc.8 build reports `serviceVersion` `0.1.0-rc.8`, `contractVersion` `0.2.0-rc.8` and
    `packsContractVersion` `0.1.0-rc.4`.
  - These are local builds, not release assets. The release builds its own jars at the merge commit.
- **Open Packs:** release `v0.3.0`, at commit `6b7b0b1bc4b39789d4b8057c716030d70adfa24a`. All 19 pack archives were
  downloaded from the release, with `registration-index-v0.3.0.json`
  (SHA-256 `2fd2233f44ef815fa8b38b9326137bdc7565e66494a6ebfaea82343379afa46f`). Each archive was
  checked against its own `.sha256` and against the digest the index lists: 19/19 OK.
- **Java:** Eclipse Temurin 25.0.5+8.
- **OS:** Linux 6.18.44 x86_64, in a cloud session container.
  - The service runs and the walk-through ran with the session's `JAVA_TOOL_OPTIONS` and `_JAVA_OPTIONS` set: a
    proxy, a trust store, and two intrinsics disabled.
  - `smoke-service.sh` removes them, as core does.
  - No other platform was exercised.

## What was run, and the results

1. **pack-doctor:**
   - Command: `validate --round-trip --full` over the 19 packs as one set, each at its declared level, with the main
     build and again with the rc.8 build.
   - Result: exit 0, **0 violations**, in 11.6 s. The 19 warnings are all `file_not_held` notes on README and
     `.gitkeep` files.
2. **Registration on an empty root** (`charter.registration.enabled=true`):
   - Method: each archive sent with `PUT /packs/<name>`, in dependency order from the index, each job polled to its
     end.
   - Result: **19/19 `succeeded`, `created`**, the 7 `pack_level: built-in` packs among them, `foundation` first. This
     was run with the main build and again with the rc.8 build.
   - `getPack` then reads `registrationState: registered` for all 19.
   - `service-v0.1.0-rc.7` refused `foundation` `409 registration_conflict` (open-kitty/spec-kitty#8410).
3. **A full read sweep** (`check.py`; result in `record.json`), with the main build:
   - Reads covered:
     - `/`, `/offering` (19 packs) and `/offering/kinds`;
     - per pack: `getPack`, `/doc`, the presets, and each of the **465 artifacts** with its `/references`;
     - an activation over each pack alone, with each of its presets applied (all `200`);
     - per activation: its packs, artifacts, context, graph, tensions, skipped and vocabulary reads, and each active
       artifact's effective read;
     - each mission type's steps and skeletons, and `context`, `prompt` and `profile-selection` for every action.
   - Result: 3,945 calls, of which 3,422 answered `200` and 19 answered `201`.
   - The only other answers are 504 × `409 mission_type_not_in_force` on `prompt`, for mission types that an
     activation does not put in force: the contracted answer.
   - The slowest call took 0.81 s.
4. **The run-the-service guide's walk-through** (`walk.sh`), with Open Packs `v0.3.0` in place of `v0.2.1`. Transcript
   of the rc.8 run: `walkthrough-rc8-transcript.txt`. The main build's output is identical apart from the versions.
   - **Start on an empty root:** `/info`, the API root, the `308` redirect, and an empty offering.
   - **Placement:** the 7 foundation packs placed, and the offering lists them.
   - **Activation:** the activation answered `201`; the `minimal` preset applies 7.
   - **Reads:** the `implement` context gives the 6 documented ids, the directives read `active`/`selected`, and
     `implementer-ivan` is `primary`.
   - **Registration off:** `503 pack_source_unavailable`.
   - **Registration on:** `python` gives `created`, and adding it to the activation answers `200`.
   - **The guide's project pack:** `created`.
   - **Restart:** the offering and the context are unchanged.
   - **Re-send of `foundation`:** sending the archive of the placed `foundation` again answers `unchanged`, and the
     pack then reads `unrecorded`. A placed pack has no recorded baseline until the service's first write
     (ADR-0093).
5. **Release verification**, run at the release commits:
   - `:contracts:check`: passes.
   - `:contracts:checkReleaseTag -PreleaseTag=contract-charter-v0.2.0-rc.8`: passes.
   - `checkServiceReleaseTag -PreleaseTag=service-v0.1.0-rc.8`:
     - on the branch, it refuses only because `contract-charter-v0.2.0-rc.8` is not yet merged;
     - in a throwaway clone with no remote and that tag local-only, it passes, with `packsContract=0.1.0-rc.4`.
   - `scripts/release/rehearse-contract-release.sh`: passes, with the client jar `0.2.0-rc.8` and the wheel
     `0.2.0rc8`.
   - `scripts/release/rehearse-service-release.sh`: passes.
   - `scripts/release/smoke-service.sh` over the rc.8 jar, on linux-x64: passes.

## Through the client generated from the rc.8 contract

The checks above sent raw HTTP. To show that a consumer on the regenerated client can use this candidate, the
Python client was generated from main's contract and run against the rc.8 build on a fresh root (`client_check.py`;
result in `client-record.json`).

- **The client:**
  - generated with `:client-java:generatePythonClientPackage`;
  - packed by `scripts/release/python-client-wheel.py` as `openkitty_charter_client-0.2.0rc8-py3-none-any.whl`,
    SHA-256 `85ecf527870a39fd21999a02f9ec708cfedafff213240ef199e9ddd66869379d`;
  - a local build, not the release asset.
- **Registration and pack reads:**
  - The 19 v0.3.0 registrations decode (`PackRegistration` without `level`): 19/19 `succeeded`, `created`,
    `registered`.
  - The offering and `getPack` decode, with `registrationState`: 19/19 `registered`.
  - All 465 artifacts list (paginated) and read through `getPackArtifact`, with 0 decode or HTTP failures.
- **One composition over all 19 packs** (an activation naming every pack, with presets `minimal` and `default`):
  - it is created with `201`, and **no `pack_level_violation`** is raised;
  - the `software-dev`/`implement` context, the tensions, the graph and the 13-step mission type all read.
- **Re-sending each of the 19 archives:** 19/19 `unchanged`. No replace changes a declared level, so the `422` level
  rule does not trip.
- **The breaking changes, exercised through the client:**
  - a granular directive write into `foundation` answers its `notices`, and the pack then reads `modified`;
  - `deletePackArtifact` answers `200` with a `PackContentRemoved` body that carries `notices`;
  - the pack then reads `registered` again, and re-sending its archive answers `unchanged`.
- **Lifecycle files:** `foundation` carries `lifecycles/work-package.lifecycle.yaml`. It registers, and no lifecycle
  artifact is served, as at rc.7, until #845 lands. This is a known limitation, not a blocker.

## After the Operator's remediations (head `86b92fb38`)

The Operator asked, relayed by the Root Dispatcher, that the two observations below be handled in the release PR.

- **The re-send of a placed pack's archive** now records its baseline, so the pack reads `registered`. The fix is
  `86b92fb38`, with tests, the CHANGELOG entry under `## 0.2.0-rc.8` and the compose-packs guide. Its test was seen to
  fail without the fix: the outcome was `unchanged`, but the history stayed empty.
- **The `qa/` and `internal/` archive layout** is Open Packs': open-kitty/open-packs#492, filed with the Operator's
  consent.

The affected checks were run again on the rc.8 build at `86b92fb38`:

- **Jars:**
  - `deployable-0.1.0-rc.8.jar`, SHA-256 `9c4456f83424e15477ae585ec84b15dcf0896d38cfa8657ac5752113477132e4`;
  - `pack-doctor-0.1.0-rc.8.jar`, SHA-256 `127a6935a21e4d83aaeea67d1bae38cec03fd2be3327e5cf729dc394b659373f`.
- **The walk-through** (`walkthrough-rc8-transcript.txt`): its output is identical to the earlier run but for one line.
  After the re-send, `foundation` reads `registrationState: registered`, where it read `unrecorded`.
- **`smoke-service.sh`:** passes.
- **pack-doctor** `validate --round-trip --full` over the 19 packs: exit 0, 0 violations.
- **The regenerated-client check** (`client_check.py`, now paginated; `client-record.json`): every answer decodes.
  - All 19 registrations succeed with `created`, and every pack reads `registered`.
  - All 465 artifacts read, with 0 failures; no lifecycle artifact is served.
  - The all-packs activation is created (`201`), with no `pack_level_violation`.
  - Re-sending the 19 archives answers 19/19 `unchanged`.
  - The granular write answers its notices, the delete answers `200` `PackContentRemoved`, and `foundation` then reads
    `registered`.

## Known consumer impact: Open Packs' service check

Open Packs `scripts/ci/charter_service_check.py`, read at `6b7b0b1b`, places the `pack_level: built-in` packs and
registers only org and project packs (lines 20 and 443–452). Its docstring gives the reason as "read-only to
registration (ADR-0065 D3)", which no longer holds on this candidate.

- It reads levels from the offering, which still carries them, and sends no DELETE. So none of the breaking changes
  above touch it, and placement still works.
- It does not exercise built-in registration.
- It was not run here. Open Packs S4 retires the assumption, and it is not changed from this session.

## Observations, not blockers

- **Two Open Packs v0.3.0 archives are named for a short directory, not the pack name:**
  - `qa-v0.3.0.tar.gz` unpacks to `qa/` but holds `name: quality-assurance`;
  - `internal-v0.3.0.tar.gz` unpacks to `internal/` but holds `name: spec-kitty-internal`.

  Registering them under the pack name works. Placing them by `tar -x` serves them under the directory name. The guide
  places only the foundation packs, which are unaffected. This concerns Open Packs: filed as open-kitty/open-packs#492.

## Not verified

- **Platforms:** linux-arm64, Windows x64 and macOS arm64. The release run gates on its jar journeys.
- **The published release assets:** these runs used local builds.
- **`verifyAll`:** not run locally; the release pull request's CI runs it.
- **Remote gate checks:** whether the contract releases are published with their assets, and whether the commit is on
  `main`.
- **Registration sources:** the filesystem, https and git sources.
- **Consumers:** Core's own consumption.
