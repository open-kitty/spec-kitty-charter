# Qualification: three materially different definitions (WP05)

**Status:** both parts are done against artifacts built from main.

- Part 1 covers pack validation and composition through `pack-doctor`.
- Part 2 covers registration, activation and the reads through the running service jar and the generated client.
- Part 2 ran on a build of main at `bd8307a3`, ahead of rc.10. A re-run on the published rc.10 artifacts is a follow-up, not a condition (see "Part 2" below).

## Inputs

Operation Crossroads' experiment definitions (Wayfinder `research/operation-crossroads`, PR #136,
`docs/research/operation-crossroads-2026-12/probes/definitions/`): the `crossroads-xdefs` pack and the three
`*.d8-extension.yaml` files. `build_packs.py` folds into two packs everything the contract now expresses:

| Pack | Holds |
|---|---|
| `xbase` | The `work-package` lifecycle (the incumbent nine lanes, as Crossroads copied them) and its five built-in guards |
| `xdefs` (`depends_on` xbase) | `software-delivery`, which references `xbase::lifecycle:work-package` across packs. `architectural-research`, with its own `research-inquiry` lifecycle and asset-backed guards. `retirement`, with its own `liability` lifecycle and asset-backed guards |
| `xgate` (`depends_on` xdefs; part 2) | One step enhancement, `evidence-first`, that adds `xdefs::guard:evidence-cited` to the research lifecycle's `proposed -> investigating` edge (ADR-0089 decision 6) |

What each definition now carries in the contract, with the gaps closed:

- `work_package_lifecycle` (G1, G14);
- step `transitions` with events, including the research back-edge `challenge-findings -> investigate` and the
  retirement back-edge `qualify-absence -> characterise-guarantees` (G2);
- `work_package_moves` (G4);
- `completes_when` (G5).

The read that would serve all of this (G15) is WP04.

Left out, because no decision exists for them:

- `when` conditions over unit states (G3);
- decomposition (G11);
- actions (G10);
- performer constraints (G12);
- terminal outcomes (G6, pending the Architect's design);
- undertaking outcomes and completion (G7, G8).

## Run

```bash
python3 build_packs.py <crossroads-xdefs> <extensions> packs
./gradlew :pack-doctor:packDoctorJar
java -jar service/pack-doctor/build/pack-doctor/pack-doctor-<version>.jar \
  validate --pack packs/xbase --pack packs/xdefs --pack packs/xgate --round-trip --full
```

Part 1 ran this with two packs and `--pack <dir>:<level>` (the 1.0 shape). The committed
`pack-doctor-full-report.json` is the three-pack run: re-indented, with the local work directory replaced by `<work>`.

## Results, at the mission branch (WP01–WP03 merged)

- **Accepted** (`pack-doctor-full-report.json`):
  - checks `PACK, CLOSURE, REFERENCES, RELATIONS, ROUND_TRIP`;
  - 0 violations, 0 warnings, exit 0.
  - The research definition's two guards are asset-backed. The cross-pack lifecycle is resolved through `depends_on`.
- **Refused, one change each:**

| Twin | Answer |
|---|---|
| `software-delivery` declares the move `planned -> done` (no such edge in `xbase`'s lifecycle) | `pack_unreadable`: "mission_type 'software-delivery' in pack `xdefs`: lifecycle 'xbase::lifecycle:work-package': step 'implement' declares the move planned -> done, but it declares no edge from 'planned' to 'done'", with violation `artifact_schema_error` |
| `xdefs` drops its `depends_on` | `pack_reference_pack_missing`: "… writes the lifecycle `xbase::lifecycle:work-package`, but the compose holds no pack named `xbase`" |
| `retirement` names `xbase::lifecycle:liability` | `pack_reference_artifact_missing`: "… but pack `xbase` does not hold `lifecycle:liability`" |

Part 1 ran with `schema_version` "1.0" descriptors and `pack_level`. `build_packs.py` now writes "2.0" descriptors and
leaves the level label out (ADR-0095). `pack-doctor` 0.1.0-rc.9, built from main at `f67edea6b`, accepts the three
packs: the same five checks, 0 violations, 0 warnings, exit 0 (`pack-doctor-full-report.json`). Only the acceptance
was re-run in the 2.0 shape; the refusal twins above are part 1's, from the 1.0 run.

## Part 2: through the running service and the generated client

### Run

```bash
python3 build_packs.py <crossroads-xdefs> <extensions> packs
./gradlew :deployable:bootJar :client-java:jar     # plus the client's runtime classpath, ':'-separated, in a file
./walk.sh service/deployable/build/libs/deployable-<version>.jar <client classpath file> packs <work dir>
```

`walk.sh` does the following:

1. Starts the jar on an empty configuration root with registration on.
2. Registers `xbase`, `xdefs` and `xgate` as archives.
3. Creates the activation `q-1` over `xgate`, with the three mission types and `evidence-first` in force.
4. Reads each definition over HTTP.
5. Reads the same through the generated client with `ClientReads.java` (charter-client, okhttp-gson).

The record is `part2-record.txt`.

### What it ran against

- **Service jar and client:** `deployable-0.1.0-SNAPSHOT.jar` and `charter-client-0.2.0-SNAPSHOT.jar`, built from
  main at `bd8307a3` (which includes #868). They report `serviceVersion` 0.1.0-SNAPSHOT, `contractVersion`
  0.2.0-SNAPSHOT and `packsContractVersion` 0.1.0-SNAPSHOT. They are not published or attested artifacts. An earlier
  run on a build of `f67edea6b` (the rc.9 tag) gave the same record apart from those versions. This commit goes into
  rc.10; a re-run on the published rc.10 jar and client is a follow-up.
- **Inputs:** the pack is part 1's copy of `crossroads-xdefs`. The extensions are from Wayfinder at `2e57a94b`
  (`docs/research/operation-crossroads-2026-12/probes/definitions/extensions/`). Wayfinder now stores the pack's step
  prompts as `.prompt.txt`; the pack contract needs `.prompt.md`, as part 1's copy has them.

### Results

- **Registration:** the three packs register, each `succeeded`, `created`, in dependency order.
- **Activation:** `q-1` is created (201) over `xgate` alone. The three mission types are in force, each won by
  `xdefs`, and `software-delivery`'s lifecycle is held by `xbase`: the closure takes in both packs.
- **The reads:** `getEffectiveMissionType` answers 200 for each definition. Through the client, each answers 304 to
  `If-None-Match` with the tag it was given. The three are materially different:

| Definition | Lifecycle (held by) | Edges | Guards named | Steps |
|---|---|---|---|---|
| `software-delivery` (control) | `xbase::lifecycle:work-package` (xbase, across packs) | 27, the nine lanes expanded | five built-ins of `xbase` | implicit `next` transitions; `accept -[accepted]-> end`; moves and `completes_when` on `implement`, `review`, `accept`; five on-demand steps with no transitions |
| `architectural-research` | `research-inquiry` (xdefs) | 6 | asset-backed guards of `xdefs`; `opposed-review-recorded`'s entry carries its `config` as JSON text, `{"min_opposed":1}` | the back-edge `challenge-findings -[more_evidence]-> investigate`; `publish-findings -[published]-> end` |
| `retirement` | `liability` (xdefs) | 5 | asset-backed guards of `xdefs` | the back-edge `qualify-absence -[residue_found]-> characterise-guarantees`, and `-[absence_qualified]-> end` |

- **An enhancement in force:** the record diffs each type's whole activation read against its pack read (links
  dropped).
  - `software-delivery` and `retirement`: no difference.
  - `architectural-research`: one hunk, the guard entry `xdefs::evidence-cited` on `proposed -> investigating`,
    with source `step_enhancement xgate/evidence-first`. Per edge, the guard entries are 1/0/1/0/1/1 on the activation
    read and 0/0/1/0/1/1 on the pack read.
- **Each guard entry carries its source**, with its pack and id. These definitions exercise the `lifecycle` and
  `step_enhancement` sources; none adds guards on its `work_package_lifecycle` reference, so no entry here has the
  `mission_type` source (the contract scenarios pin that one). Each guard named is served once, with its pack and
  `implemented_by`.

### Not covered here

- The refusal of a write whose enhancement in force addresses an edge the winning lifecycle lacks
  (`lifecycle_edge_missing`, #868). The build this walk ran on includes it, but the walk drives no such write; the
  contract scenarios of #868 pin it.
- The gaps listed above stay left out of the definitions.
