# Draft for open-kitty/open-packs#470 (to post when the Charter snapshot is available)

**Reopen: the lifecycle reference is buildable** (Operation Crossroads, Undertaking I; Charter Mission
`lifecycle-provision-01MAE74A`, open-kitty/spec-kitty-charter#845).

Charter's packs contract now carries ADR-0089's shape, in place of the `submachine` this issue was waiting for. The
field names below are final.

```yaml
# on the mission type
work_package_lifecycle:
  lifecycle: work-package            # or <pack>::lifecycle:<id> through depends_on
  add_guards:                        # optional, add-only, on lifecycle edges
  - transition: {from: for_review, to: done}
    guard: [{ref: review-approved}]
# on a step
transitions:                         # optional; absent = next step, last to end; no actions
- {to: plan, event: replan, guard: [{ref: ...}]}
work_package_moves:                  # the moves this step performs
- transition: {from: planned, to: in_progress}
completes_when: {work_packages_in: [done, canceled]}
# on a step enhancement
add_lifecycle_guards:
- transition: {from: in_progress, to: for_review}
  guard: [{ref: static-analysis}]
```

Charter refuses:

- a state the lifecycle does not declare;
- a move or added guard between two states with no edge;
- `completes_when` or moves without a lifecycle;
- a guard that does not resolve, or whose `config` does not fit its `config_schema`;
- `end` as a step id.

A lifecycle or guard of another pack is resolved through `depends_on`.

**Proposed authoring, for Open Packs to decide:**

1. Each foundation type that divides work into Work Packages references `work-package` (`software-dev`, `qa`,
   `cave-dev` across packs: `foundation::lifecycle:work-package`). The implement and review steps declare their moves,
   and review declares `completes_when`.
2. Prompts state outcomes instead of naming Core's `move-task` command; this is already #469.
3. `research` and `documentation`: whether they have Work Packages, and with which lifecycle, is the authors' choice
   (#468, open-packs#412 §5). Crossroads' `research-inquiry` lifecycle is an available example (Wayfinder PR #136,
   `probes/definitions/`).
4. The shipped `work-package` lifecycle: X-A found it omits five guarded edges Core checks. Whether the definition
   should state them is the authors' decision. Charter checks structure, not completeness against Core.

**Also available:** a terminal state may declare `outcome: <author-defined id>` (the Architect's ruling of 22 December
2026; no universal vocabulary). The shipped `work-package` lifecycle could declare `done: complete` and `canceled:
abandoned`, as Charter's own example does.

**Not available:** actions and emits (separately scoped).

**Sequencing:** after the Charter release that carries this (the S1+S2 RC if ready, else the next one) and after S4
(#459), which moves descriptors to schema 2.0.
