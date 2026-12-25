# Qualification: the Crossroads research-inquiry specimen, served (the Operator's direction of 25 December 2026)

**This shows provisioning, not execution.** Charter registers, validates and serves the specimen's definitions through
the running service. Nothing here runs a step, moves a work package, evaluates a guard or performs an action: that is
the executor's, and no record here demonstrates that capability.

## Inputs and run

Wayfinder at `b45b2f2`, `docs/research/operation-crossroads-2026-12/probes/definitions/`: the `crossroads-xdefs`
pack and the three `*.d8-extension.yaml` files. `build_specimen.py` runs the lifecycle-provision Mission's builder
(#871) on them unchanged, then folds in what this Mission adds that the specimen declares:

- `land` on the work-package lifecycle's `approved -> done`;
- the research-inquiry lifecycle's terminal outcomes `accepted: complete` and `rejected: complete-negative`.

```bash
python3 build_specimen.py <crossroads-xdefs> <extensions> <out>
./walk.sh service/deployable/build/libs/deployable-0.1.0-SNAPSHOT.jar <out> <work dir>
```

`pack-doctor validate` accepts the three packs (0 violations). `record.txt` is the walk against a local build of the
Mission branch (not a published artifact).

## The specimen's semantics: what Charter now serves

| Specimen semantics | Served | Where |
|---|---|---|
| The unit's own lifecycle: authored states, initial, terminals | yes | `workPackageLifecycle.states`, `initial` |
| What a terminal state means (`terminal_outcomes.work_unit`) | yes | `states[].outcome` (ADR-0089 d12) |
| Guarded unit transitions, asset-backed guards with `config` | yes | `transitions[].guards`, `missionType.guards` |
| A guard added under the activation by an enhancement | yes | `guards[].source.kind = step_enhancement` |
| Back-edges and event-selected branches between steps | yes | `steps[].transitions` (`challenge-findings -[more_evidence]-> investigate`) |
| Which unit moves a step performs | yes | `steps[].workPackageMoves` |
| When a step is complete over unit states | yes | `steps[].completesWhen.workPackagesIn` |
| What taking a unit transition entails (land, run, emit) | yes, new | `transitions[].actions` (the work-package lifecycle's `approved -> done` lands) |

## What Charter still cannot express

| Specimen semantics | Gap | Tracked |
|---|---|---|
| `when` on a step transition over unit states (`any_work_unit_in`, `work_units_in`) | G3 | #881 |
| Decomposition: the step that creates units, one per what, steps that may add units | G11 | #880 |
| A step's action: `kind: agent-prompt`, `per: work_unit` or `mission` | G10 (the execution kind and `per`) | #882 |
| `performer_must_differ_from_step` | G12 | #882 (independence through guards, by the Operator's consolidation ruling) |
| The undertaking's outcomes (`published`, `inconclusive`) | G7 | #883 |
| The undertaking's completion: `all_of` over unit states, `artifact_present`, `step_reached`, `outcome_when_met` | G8 | #883 |
| The input a guard reads (the research guards need a workspace location) | guard/1 input | #879 |

Actions are declared on lifecycle transitions only; the specimen's actions are on steps, which no Charter field holds.
