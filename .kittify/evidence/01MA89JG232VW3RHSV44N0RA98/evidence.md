## #810 investigation: how Charter supplies a mission type's templates

Op `01MA89JG232VW3RHSV44N0RA98`. Charter read at `main` `956ec7184`. Open Packs read at Charter's pin `1692a3b1` and compared with `89c55035`. Read only: no code changed and no scenario was run.

### Answer to ask 1

**Charter supplies every template of a mission type, but not through the graph. It finds them by where the files sit.**

- `contracts/packs/file-kinds.yaml:377` classifies every file under `missions/<type>/templates/` as `kind: template`, with the id `<type>/<path>`. README files, hidden files and `plan-field-declaration.yaml` are excluded.
- The mission-type read lists all of these as `skeletons[]` (`MissionTypeHoldingRead.java:151`). Each one is readable at `.../mission_type/{t}/skeletons/{name}`, in both the pack and the activation variants.
- The only other link to a template is per step. A step's expected output whose `templatePath` (from the mission-type YAML, not the graph) names a skeleton gets a `_links.skeleton`.
- Charter does not read the graph for any of this:
  - `service/missions-edge` reads no graph edge;
  - the action-context walk follows `scope`, `requires`, `suggests` and `vocabulary`, never `instantiates`;
  - the effective reads drop templates by kind (`ClosureView.java:1320`, decision `01M702A71YF7WNDTG2AA89K8ZA`);
  - no endpoint resolves a `template:` node through an edge.

What the foundation pack at the pin holds:

- **Linked:** the 6 `template:` nodes. Each has one `instantiates` edge, from an action (`action.graph.yaml`): the plan and spec templates of plan, research and software-dev.
- **Not linked:** 6 research files (`research-template.md`, `data-model-template.md`, `task-prompt-template.md`, `tasks-template.md` and the two research CSVs) and 2 software-dev files (`task-prompt-template.md`, `tasks-template.md`). None has a graph node.
- **Served:** all 14 files, linked or not.

So **nothing a link would point to goes missing for any foundation mission type**, the research case included. Nothing is withheld, and the Mission's missing templates were not a Charter supply failure.

### Answer to ask 2: the gap, in its precise shape

The ask says to record it if Charter supplies the set "some other way than through the graph". It does, so here is the gap:

1. **What is supplied comes from location, not from the graph.** A template is served because it sits under `missions/<t>/templates/`. Being linked makes no difference to what is served. The mission-type and action answers do not show a mission type's or an action's graph links (`requires`, `scope`, `instantiates`).
2. **A graph-linked template outside `missions/` is not served at all.** In `writing`, `template:stakeholder-persona-template` and `template:system-context-canvas-template` are reached by `suggests` edges from a tactic. They sit outside `missions/`, and no endpoint serves them. They are linked from a tactic, not from a mission type, so they are adjacent to #810 rather than inside it. They are the one case where something linked is actually not supplied.
3. **No scenario ties a `template:` node or an `instantiates` edge to what is served.** `mission-types.feature` proves the directory listing and the `templatePath` link.

Making supply follow the graph would change the shape of the answers. One way: the action context or the mission-type answer carries `instantiates` targets as `_links` to the skeleton read. That is a contract change, and per semi-auto-delivery (b) it is the Operator's decision. **Recommendation:** treat item 2 as the defect, a linked template that cannot be read, and fix it. Decide item 1 (surface `instantiates` links) as a design question. Charter needs neither to supply the research templates. I have not opened a separate issue: this comment records the gap on #810, as the ask requests. I will file one if the Operator wants it tracked apart.

### Ask 3: after open-packs#427

The newly linked research templates will be served if:

- they stay under `missions/research/templates/`;
- their node URNs are `template:research/<path>`, matching the id Charter computes. I inferred this; I did not run the graph-reference validation;
- Charter's `openPacksRef` is bumped past #427.

They are already served today, so that verification only confirms that the new nodes resolve. Pending #427.

### Pin compared with 89c55035

Over the 511 commits:

- the template files are the same, with content edits to 4 software-dev templates, and `template.graph.yaml` has the same 6 nodes;
- no template edges are added;
- the 14 step-contract files are deleted;
- `pack-manifest.yaml` now lists 14 `kind: template` entries, which matches what Charter classifies.

None of this changes the answer.

### How this was checked

A subagent traced the code and the pack. I spot-checked its key claims against the source: the file-kind rule, the skeleton filter, the effective-kind filter, the absence of graph reads in `missions-edge`, and the 6 `instantiates` targets. I did not run the service against the real foundation pack.
