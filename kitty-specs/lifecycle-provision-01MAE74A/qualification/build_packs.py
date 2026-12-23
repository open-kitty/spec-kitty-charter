"""Build the qualification packs from Operation Crossroads' experiment definitions (WP05).

Input: the crossroads-xdefs scratch pack and its three d8-extension files, from Wayfinder's
research/operation-crossroads branch (docs/research/operation-crossroads-2026-12/probes/definitions/).

Output, in OUT: three packs.
  xbase  the work-package lifecycle and its five built-in guards (the incumbent nine lanes, as Crossroads copied them).
  xdefs  depends on xbase; three materially different mission types:
         software-delivery     references xbase::lifecycle:work-package (cross-pack, ADR-0089 decision 10)
         architectural-research references its own research-inquiry lifecycle, with asset-backed guards
         retirement            references its own liability lifecycle, with asset-backed guards
  xgate  depends on xdefs; one step enhancement that adds a guard to an edge of the research lifecycle (part 2)

What the contract now expresses is folded from the extension: work_package_lifecycle, step transitions (event and
guard, ADR-0050 decisions 8 to 11), work_package_moves and completes_when. What it still cannot express is left out
and listed in the qualification record: `when` conditions over unit states (G3), decomposition (G11), actions (G10),
performer constraints (G12), terminal outcomes (G6, pending) and undertaking outcomes and completion (G7, G8).

Usage: python3 build_packs.py <crossroads-xdefs pack dir> <extensions dir> <OUT>
"""

import shutil
import sys
from pathlib import Path

import yaml

XBASE_ID = "01MAE74A00000000000000XB01"
XDEFS_ID = "01MAE74A00000000000000XD01"
XGATE_ID = "01MAE74A00000000000000XG01"


def load(path):
    return yaml.safe_load(Path(path).read_text())


def dump(path, data):
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    Path(path).write_text(yaml.safe_dump(data, sort_keys=False, allow_unicode=True, width=120))


def fold(mission, extension, lifecycle_ref):
    mission["work_package_lifecycle"] = {"lifecycle": lifecycle_ref}
    by_from = {}
    for t in extension.get("progression", {}).get("transitions", []):
        entry = {"to": t["to"]}
        if "event" in t:
            entry["event"] = t["event"]
        by_from.setdefault(t["from"], []).append(entry)
    for step in mission["steps"]:
        declared = by_from.get(step["id"], [])
        implicit = len(declared) == 1 and "event" not in declared[0]
        if declared and not implicit:
            step["transitions"] = declared
        ext = extension.get("steps", {}).get(step["id"], {})
        moves = [{"transition": {"from": m["from"], "to": m["to"]}} for m in ext.get("work_unit_moves", [])]
        if moves:
            step["work_package_moves"] = moves
        when = ext.get("completes_when", {}).get("work_units_in")
        if when:
            step["completes_when"] = {"work_packages_in": when}
    return mission


def main(src, extensions, out):
    src, extensions, out = Path(src), Path(extensions), Path(out)
    if out.exists():
        shutil.rmtree(out)
    xbase, xdefs = out / "xbase", out / "xdefs"
    shutil.copytree(src, xdefs)
    (xdefs / "README.md").unlink(missing_ok=True)
    # xbase: the work-package lifecycle and the built-in guards it names.
    (xbase / "lifecycles").mkdir(parents=True)
    shutil.move(str(xdefs / "lifecycles" / "work-package.lifecycle.yaml"), xbase / "lifecycles")
    builtin = []
    for guard in sorted((xdefs / "guards").glob("*.guard.yaml")):
        if str(load(guard)["implemented_by"]).startswith("builtin:"):
            (xbase / "guards").mkdir(exist_ok=True)
            shutil.move(str(guard), xbase / "guards")
            builtin.append(guard.name)
    dump(xbase / "pack.yaml", {"schema_version": "2.0", "pack_id": XBASE_ID, "pack_version": "1.0.0",
                               "parent_pack": None, "name": "xbase"})
    (xbase / "drg").mkdir()
    (xbase / "drg" / "fragment.yaml").write_text("nodes: []\nedges: []\n")
    descriptor = load(xdefs / "pack.yaml")
    descriptor.pop("pack_level", None)  # S2 (ADR-0095): no level takes part in composition; the label is left out
    descriptor.update({"schema_version": "2.0", "pack_id": XDEFS_ID, "name": "xdefs",
                       "depends_on": [{"pack_id": XBASE_ID, "range": ">=1.0,<2"}]})
    dump(xdefs / "pack.yaml", descriptor)
    refs = {"software-delivery": "xbase::lifecycle:work-package",
            "architectural-research": "research-inquiry", "retirement": "liability"}
    for mission_id, ref in refs.items():
        path = xdefs / "missions" / mission_id / f"{mission_id}.mission-type.yaml"
        dump(path, fold(load(path), load(extensions / f"{mission_id}.d8-extension.yaml"), ref))
    # xgate (part 2): a step enhancement in force under an activation adds a guard to an edge of the research
    # lifecycle (ADR-0089 decision 6), so the activation read and the pack read of the same type differ by it.
    xgate = out / "xgate"
    dump(xgate / "pack.yaml", {"schema_version": "2.0", "pack_id": XGATE_ID, "pack_version": "1.0.0",
                               "parent_pack": None, "name": "xgate",
                               "depends_on": [{"pack_id": XDEFS_ID, "range": ">=0.0.1"}]})
    dump(xgate / "missions" / "architectural-research" / "enhancements" / "evidence-first.step-enhancement.yaml",
         {"schema_version": "1.0", "id": "evidence-first",
          "add_lifecycle_guards": [{"transition": {"from": "proposed", "to": "investigating"},
                                    "guard": [{"ref": "xdefs::guard:evidence-cited"}]}]})
    dump(xgate / "step_enhancement.graph.yaml",
         {"schema_version": "1.0", "generated_at": "STATIC", "nodes": [],
          "edges": [{"source": "step_enhancement:evidence-first",
                     "target": "xdefs::action:architectural-research/frame-question", "relation": "enhances"}]})
    print("xbase guards:", ", ".join(builtin))


if __name__ == "__main__":
    main(*sys.argv[1:4])
