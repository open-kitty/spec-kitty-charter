"""Build the Crossroads specimen packs for this Mission's qualification (the Operator's direction of 25 December 2026).

Runs the lifecycle-provision Mission's builder (kitty-specs/lifecycle-provision-01MAE74A/qualification/build_packs.py)
on Wayfinder's crossroads-xdefs pack and d8 extensions, unchanged, then folds in what Charter now expresses that the
specimen declares:

- land: the work-package lifecycle's approved -> done is split out of the [in_review, approved] -> done edge and
  carries on_transition: [{executor_action: land}] (the Operator's ruling of 24 December 2026; ADR-0096).
- terminal outcomes: the research-inquiry lifecycle's accepted and rejected states declare the outcomes the specimen
  names (terminal_outcomes.work_unit: complete, complete-negative; ADR-0089 decision 12, built in rc.10).

Everything else the specimen declares that Charter cannot express is left out and listed in README.md.

Usage: python3 build_specimen.py <crossroads-xdefs pack dir> <extensions dir> <OUT>
"""

import importlib.util
import shutil
import sys
import tempfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
BUILDER = HERE.parents[2] / "lifecycle-provision-01MAE74A" / "qualification" / "build_packs.py"


def main(src, extensions, out):
    spec = importlib.util.spec_from_file_location("build_packs", BUILDER)
    builder = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(builder)
    with tempfile.TemporaryDirectory() as scratch:
        copy = Path(scratch) / "crossroads-xdefs"
        shutil.copytree(src, copy)
        for prompt in copy.rglob("*.prompt.txt"):  # Wayfinder stores the prompts as .txt; the pack contract needs .md
            prompt.rename(prompt.with_name(prompt.name.removesuffix(".prompt.txt") + ".prompt.md"))
        builder.main(copy, extensions, out)
    out = Path(out)
    wp = out / "xbase" / "lifecycles" / "work-package.lifecycle.yaml"
    lifecycle = builder.load(wp)
    split = []
    for t in lifecycle["transitions"]:
        if t.get("to") == "done" and t.get("from") == ["in_review", "approved"]:
            split.append({**t, "from": "in_review"})
            split.append({**t, "from": "approved", "on_transition": [{"executor_action": "land"}]})
        else:
            split.append(t)
    lifecycle["transitions"] = split
    builder.dump(wp, lifecycle)
    ri = out / "xdefs" / "lifecycles" / "research-inquiry.lifecycle.yaml"
    research = builder.load(ri)
    outcomes = {"accepted": "complete", "rejected": "complete-negative"}
    for state in research["states"]:
        if state["id"] in outcomes:
            state["outcome"] = outcomes[state["id"]]
    builder.dump(ri, research)
    print("folded: land on approved -> done; outcomes on accepted and rejected")


if __name__ == "__main__":
    main(*sys.argv[1:4])
