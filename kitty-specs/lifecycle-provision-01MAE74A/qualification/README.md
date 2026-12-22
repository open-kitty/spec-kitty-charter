# Qualification: three materially different definitions (WP05, part 1: registration)

**Status:** part 1 is done. It covers pack validation and composition through the branch's own `pack-doctor`.

Part 2 (registration, activation and the reads through the running service and the generated client) follows WP04.

## Inputs

Operation Crossroads' experiment definitions (Wayfinder `research/operation-crossroads`, PR #136,
`docs/research/operation-crossroads-2026-12/probes/definitions/`): the `crossroads-xdefs` pack and the three
`*.d8-extension.yaml` files. `build_packs.py` folds into two packs everything the contract now expresses:

| Pack | Holds |
|---|---|
| `xbase` (org) | The `work-package` lifecycle (the incumbent nine lanes, as Crossroads copied them) and its five built-in guards |
| `xdefs` (project; `depends_on` xbase) | `software-delivery`, which references `xbase::lifecycle:work-package` across packs. `architectural-research`, with its own `research-inquiry` lifecycle and asset-backed guards. `retirement`, with its own `liability` lifecycle and asset-backed guards |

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
java -jar service/pack-doctor/build/pack-doctor/pack-doctor-0.1.0-SNAPSHOT.jar \
  validate --pack packs/xbase:org --pack packs/xdefs:project --round-trip --full
```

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

The descriptors use `schema_version` "1.0" and `pack_level`. After the rebase onto S2 they move to "2.0".
