# Which omissions prevent executing research-inquiry? (#880–#883, and what else)

The Operator asked, on 25 December 2026, relayed by the dispatcher, for a short analysis with no design programme. For
each omission, it says whether it genuinely prevents Core from executing the published research-inquiry or is optional
expressiveness. It answers specifically whether the lack of step actions (#882) prevents Core from performing the
activities the definition declares.

**Subject:** open-packs#507 (`analysis-research-generic-base-01MAP5BT`) at `a70b28f`.

- **Definitions read:** `packs/analysis-research/missions/research-inquiry/research-inquiry.mission-type.yaml`, its
  `research-inquiry` lifecycle, its two asset guards and four step prompts.
- **Plan read:** `kitty-ops/research/research-inquiry-plan-2026-12-25.md` of open-packs#507 at `a70b28f` (not in this
  repository).

**The test applied.** An omission blocks execution when an executor following the definition alone could not take the
specimen from start to end without hard-coding research-specific behavior. Generic executor capabilities do not count
as compensation. Examples are invoking a step's role with its prompt, letting a performer choose among a step's declared
transitions, or creating a Work Package on a performer's request.

## Verdicts

| Omission | Blocks execution? | Why |
|---|---|---|
| **#882 step actions** (`kind`, `per`) | **No** | A step already declares its activity: `role`, the prompt, its expected inputs and outputs, its `work_package_moves` and `completes_when`. Core performs it by invoking the role's performer with the prompt, which is generic. `kind` is redundant here: every step is a prompted performer. `per` would let Core run `investigate` and `challenge-findings` once per Work Package, in parallel and isolated. Without it Core runs each step once and the prompt iterates the lines ("for each open line"). That is coarser, not blocked. Inferring `per` from `work_package_moves` would be the hard-coded compensation the ruling forbids. |
| **#882 performer independence** | **No** for running the specimen; **yes** for enforcing it | The `opposed-review-recorded` guard checks the evidence (an opposed review recorded), as the Operator's consolidation ruling directs. That the reviewer is a different performer is not checked. Checking it needs executor-supplied performer identity in the guard's input: #879, now in rc.11, plus #864 for who may hold a role. |
| **#881 `when` predicates** | **No** | `challenge-findings` declares `reinvestigate -> investigate` and `all_decided -> publish-findings`; `publish-findings` declares `published -> end` and `reinvestigate -> investigate`. The performer picks the declared transition and its event, and the prompts say when, which is generic. What is lost is a declared, checkable condition. That can come later as a guard on the step transition. How the Work Packages' standing would reach such a guard is not settled here: `parameters` carry only scalars and lists of scalars. |
| **#880 decomposition** | **No, on one condition** | The definition says, in prose and an output artifact (`inquiries/*.md`, "one Work Package each, starting in `proposed`"), that `frame-question` opens the Work Packages, and the lifecycle's `initial` gives their state. Core can execute this if it offers a generic, performer-invoked "create a Work Package" capability. It **cannot** if Work Packages are created only from a hard-coded step or artifact, such as Core's software-dev assumption "the step that produces the tasks artifact". Such an assumption is exactly the forbidden compensation, and for this specimen it is also wrong. |
| **#883 undertaking outcomes and `completion.all_of`** | **No** for the main path | The published type expresses completion without `all_of`: `publish-findings` `completes_when [accepted, rejected]`, the blocking output `findings.md`, and `published -> end`. The outcome (`published` vs `inconclusive`) is not expressible. Core can record "reached end" truthfully, but it cannot record the budget-exit "inconclusive" ending as anything but an abandonment. That is optional expressiveness, and the Operator deferred declared outcomes on 22 December. |

## What does block execution (beyond #880–#883)

1. **guard/1 input (#879): blocking, and already in rc.11's scope.**
   - Both guards need to know where a line's files are: the Mission workspace, `evidence/<wp>.md` and
     `challenges/<wp>/*.review.md`.
   - guard/1 publishes no input key for it, and the plan's recommended guard fails closed (exit 2) without one.
   - So `investigating -> challenged` and `challenged -> accepted | rejected` never pass, no line reaches a terminal
     state, and the inquiry cannot complete.
   - The ruled generic key-value parameters, supplied by the executor and named by the pack's guidance, give the
     guards a channel for that input. They lift the block only once Open Packs moves the published guards onto it:
     today the guards read top-level `repository_root`, `work_package_id` and `details.inquiry_workspace`, which the
     guard/1 input schema refuses. They must read `parameters.repository_root`, `parameters.work_package_id` and
     `parameters.inquiry_workspace`, and their guidance must name those keys. That is Open Packs work.
2. **`completes_when` over no Work Packages is not a gap.** ADR-0089 decision 5 already says the condition "holds
   while the Mission has no Work Package" (its open question 6, ruled), so the specimen's no-lines path is defined.
3. **Trust for asset guards: a precondition, not a Charter omission.**
   - Core runs asset guards only from packs the project trusts (ADR-0053 decision 17; #157 is not built).
   - A project that has not marked `analysis-research` trusted gets indeterminate verdicts. These block, failing
     closed.

## Bring to the dispatcher before rc.11's scope is final

- **Execution-blocking and in scope:** #879 (guard/1 input). This is where the specimen actually stops.
- **Not blocking, and not in rc.11:** #880 (provided Core creates Work Packages generically), #881, #882 and #883.
- **For Core, not Charter:** do not tie Work Package creation to a step or artifact, and do not infer `per` from
  `work_package_moves`. Either would be the hard-coded compensation the ruling forbids.
