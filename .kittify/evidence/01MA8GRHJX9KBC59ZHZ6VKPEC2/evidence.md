## Verified: the published `service-v0.1.0-rc.6` reads the current Open Packs release, v0.2.1

Op `01MA8GRHJX9KBC59ZHZ6VKPEC2`, 20 Dec 2026. I ran the published assets, not a build from the tag.

### What was run

- **Service.** I downloaded `spec-kitty-charter-service-0.1.0-rc.6.jar` from the [`service-v0.1.0-rc.6` release](https://github.com/open-kitty/spec-kitty-charter/releases/tag/service-v0.1.0-rc.6), published 2026-12-20 01:23 UTC from tag `956ec7184`.
  - Checked with `sha256sum -c SHA256SUMS`: OK. The jar's digest is `05cb0003120bcc15d450b9e838b9f0f3378fcfba558ef6bbffd06cce8f474b59`.
  - Ran it on Temurin 25.0.5.
  - `/info`: `serviceVersion 0.1.0-rc.6`, `contractVersion 0.2.0-rc.6`, `packsContractVersion 0.1.0-rc.3`.
- **Packs.** I downloaded all 19 pack archives of Open Packs **v0.2.1**: tag `dd87e94e`, released 17 Dec, the latest Open Packs release. Each `.tar.gz.sha256` checked OK.
  - All 19 were placed under the configuration root.
  - The 7 built-in-level packs can only be placed, not registered (ADR-0065 D3, #773).
- **pack-doctor.** The published `pack-doctor-0.1.0-rc.6.jar`, run as `validate --config-root ... --round-trip --full`, gave **19 packs, 0 violations, exit 0**. Its 19 warnings are all `file_not_held` for README and `.gitkeep` files, which are expected.

### What the running service answered

| Read | Result |
|---|---|
| `GET /offering` | 200: 19 packs (7 built-in, 12 org), `refusedClosures: []` |
| `GET /packs/{id}/artifacts`, each of the 19 | 200 for every pack. `built-in` is the umbrella pack and holds no artifacts of its own |
| One activation rooted at each pack (`POST /activations`, `packs: [<id>]`) | 201 for all 19 |
| Per activation: `artifacts?state=inactive`, `artifacts?state=active`, `graph`, `tensions`, `skipped` | 200 for all 19 x 5 reads. With nothing selected, `internal` puts 19 must-have items in force and every other pack 1 |
| An activation on `python` selecting `DIRECTIVE_031` and `python-pedro` | 201. The effective `active` read lists them |
| `GET .../mission-types/software-dev/actions/specify/context` | 200 |
| `GET /packs/foundation/artifacts/mission_type/research` | 200, with 8 skeletons (the research templates of #810) |
| Service log | no `ERROR` lines |

### Verdict

The condition of Wayfinder ADR-0007, "a Charter release that reads the packs it is released with", is **met** by `service-v0.1.0-rc.6` with Open Packs `v0.2.1`. Closing as completed.

### Not covered

- Registration at run time was not exercised. Re-authored org and project packs register through `PUT /packs/{id}`, and built-in packs cannot be registered: that is #773.
- Open Packs `main` is 27 commits past v0.2.1. Only released packs were judged.
- The run used Linux x64 only. Per-platform runs are the release's own `jar-journey` jobs, all four green on run 50561852706.
