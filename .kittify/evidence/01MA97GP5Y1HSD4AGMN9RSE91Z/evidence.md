# Operation Forward Bearings, addendum: mutation testing and the nine "Core:" issues

**Op:** `01MA97GP5Y1HSD4AGMN9RSE91Z` (`architect-alphonso`), branch `ops/forward-bearings-charter`. 2026-12-20.

This addendum adds to the main report, Op `01MA96SN`, at
`.kittify/evidence/01MA96SN1XXXD6PHQYGKEXKQN0/forward-bearings-charter.md`. It answers the two questions the Operator
added, which the dispatcher relayed.

**Limits.** Research only. No issue was moved or edited. Mutation testing was not run. Core was read three ways:
- `main` at `0a610f50`;
- the Saving Grace mission branch `kitty/mission-core-consumes-only-01MA3P9W` at `67324b32` (2026-12-20 05:54Z):
  `spec.md` and `plan.md`;
- Core's tracker, through GitHub search only. Direct Core API calls returned 403.

## R5. Mutation testing: narrow it, take `infra.storage` out of the weekly run, and make the change the Operator's ruling

**The Operator's question:** "Has it identified anything we wish to action? Or is it merely there for performative
reasons?"

### What the runs found

The evidence covers 111 matching commits and about 70 issues and PRs. The commit classification comes from commit
messages and diffstats, and is accurate to about ±2.

- **Real production defects: 1, found indirectly.** #386 (`Pep440Range.overlaps` disagreed with `admits`, fixed in
  `d4427a134`) was found by the independent review of a kernel survivor triage during the founding mission. That was
  before the weekly regime. **No defect has come from a weekly run.**
- **Meaningfully stronger tests: about 8 commits.**
  - Examples: `f6ec20079` (kernel), `69b0b495b` and `0b46fe673` (profiles 53 % → 97 %), `c3a1edd0f` (storage, #554),
    `3b49f6637` (routing).
  - Seven of the eight came from in-mission or narrowed runs between 5 and 18 November. The charter has banned those
    runs since 2026-11-20 (`charter.md:86-93`).
  - The only one since the ban is `3b49f6637`. It answered the single floor breach, on `routing`, whose floor of 90 had
    been set before the module was first measured.
- **Floor, configuration, shard and infrastructure churn: the large majority.**
  - About 40 commits.
  - Six PRs: #506, #521, #565, #655, #687 and #812.
  - Seven issues: #461, #494, #530, #531, #644, #657 and #686.
  - About 3,200 lines of machinery, and an ADR-0062 with 14 amendments.
- **Survivors nobody actioned.** The same survivors recur from report to report with no triage commit: `MarkdownScanner`
  (16), `Pep440Range` (9), and in storage `DomainRoundTrip` (21 survived and 22 uncovered). The green weekly runs of
  30 November and 7 and 14 December led to no test or code change. Their only follow-ups were shard splits.

### Cost

- **Runner time.** About 260–275 runner-minutes a week, on 9 shards.
- **`infra.storage`.** It took 106 of about 258 minutes on 14 December (job `pitest (packs-storage)`, verified). That
  is 36–41 % of the run, and its mutant count doubled in six weeks (2,092 → 4,133). Its score has held at 89.6–90.7 %
  against a floor of 85, and it has never come near the floor.
- **What the cost actually is.** The repository is public, so the minutes are free. The cost is wall clock and the
  maintenance churn above.

### Does it protect a guarantee nothing else protects?

- **Not PROJECT_002.** PROJECT_002's failures are guarded per PR by the whole-pack round trip and the contract
  scenarios. No PROJECT_002 guarantee depends on mutation testing.
- **What it alone gives.** The weekly floor is the repository's only *enforced* test-adequacy threshold. JaCoCo and
  Sonar report but do not gate. By ADR-0062's own account it catches "a large regression: a deleted test class, a
  module's tests no longer running … It does not catch a single weakened test."

### Recommendation

**Narrow.** Mutation testing as a technique paid off when it ran on a changed scope and its survivors were triaged.
The weekly floor, as it now stands, matches the Operator's worry that it is performative: it fired once, on a floor
that was mis-set, and nobody triages its survivor lists. This reading follows DIRECTIVE_056 and the open-packs
directive's own words: the score is "not a gate number optimised in isolation".

- **Remove `infra.storage` from the weekly run.** Make it a manual dispatch: run it when the pack store changes
  materially, or before a final release. The pack read path is gated on every PR by the round trip and the contract
  scenarios. This removes about 40 % of the cost and the current growth.
- **Keep a cheap weekly backstop** for the small modules and the packs domain and application. Whether it stays a
  floor or becomes report-only is the Operator's choice. A floor does keep the one guarantee nothing else enforces: no
  module silently stops testing.
- **Ask the Operator whether to restore one narrowed use.** An on-demand run scoped to a changed core class, with its
  survivors triaged in that PR, is the use the evidence shows paying off. It means revisiting the 2026-11-20 ban,
  which is the Operator's own ruling. I recommend asking, not presuming.
- **Not recommended: retiring the technique outright.** The deterrent value of a backstop can't be measured from six
  weeks of history, and the weekly floor's cheap part is cheap.

| | |
|---|---|
| **Evidence** | `.github/workflows/mutation-testing.yml`; ADR-0062 and its amendments of 2026-11-12 and 2026-12-19 ("Narrowing its scope or moving its floor… is left to the operator"); runs 47737690097, 49201080161 and 50496020565; #812, #657, #386 |
| **Mode and timing** | Retirement or narrowing. Immediate. It is a small workflow and ADR-0062 amendment once the Operator rules |
| **Consequence of deferral** | About 1.5 runner-hours a week, rising, for no recorded action, and continued shard-splitting churn |

## The nine "Core:" issues: still needed, who owns them, and would moving them back confuse Core?

### Why they confused Core

They were written on 2026-11-02 against Core at `9aed3a8` and against Charter shapes of that date: ADR-0049 to
ADR-0054, `submachine`, `add_guards`, and the `missions/` → `mission_types/` rename. Each says "the code change lands
in core". Since then three things have changed under them:

1. **Saving Grace deletes most of the code they cite.** `src/charter` and its ring go (plan l.40, about 21,800 lines),
   and so does the whole `glossary` package (plan l.103 and l.162, WP03).
2. **The architecture they assume was revised.**
   - ADR-0089 (accepted 2026-12-18) replaces `submachine`.
   - Event Horizon (17 Dec) gives the authored lifecycle ownership of its own state vocabulary.
   - Wayfinder ADR-0008 §6 (Proposed) treats an override as an authorised decision, not a `force` flag.
   - R-1, the lifecycle transfer, is out of 4.0. Saving Grace's C-005 and FR-013 *refuse* a declared lifecycle in
     4.0.0.
3. **Some now point the wrong way on timing, safety or compatibility.**
   - #332 says "can land before the cutover".
   - #338 asks Core to *read* the declared lifecycle that 4.0.0 refuses.
   - #340 asks Core to execute pack-supplied code fail-closed, while Saving Grace keeps the one gate fail-open as an
     interim (FR-016).

**Moving them back verbatim would recreate the confusion.** Core's tracker has no issue that covers them. A GitHub
search found no open lifecycle-transfer, guard-runner, generic-step-event or anti-pattern-prompt issue. So moving them
would put the November text into Core as fresh Core work.

### Per issue

| Issue | Still a need? | Owner now | Moving it back verbatim would… | Disposition |
|---|---|---|---|---|
| **#332** Retire the dead glossary pipeline | **No.** Saving Grace deletes `src/glossary` whole (WP03) and `glossary_hook` with `src/charter` | none | add a task for code the 4.0 Mission is already deleting | Close here as superseded by Saving Grace, citing its plan, once Saving Grace lands. Do not move |
| **#334** Banned terminology lists from glossary `avoid` | **The need as written dissolves.** Its consumer (chokepoint, strictness) is deleted with `glossary` | If terminology checking against an established glossary is still wanted, that is an architectural question: who checks it (Core at execution, an Open Packs procedure or a reviewer), consuming Charter's glossary reads (#106) | invent a consumer that 4.0 removes | Close here. Raise it with Wayfinder only if the Operator still wants terminology enforcement. Do not move |
| **#337** Read the `mission_types/<type>/` bundles | **Superseded.** Saving Grace FR-003 and FR-013 make Core read an explicitly supplied definition, recorded in the packs-contract layout. Directory naming is the packs contract's (Charter and Open Packs), not Core's. ADR-0050 D4's rename is still unexecuted in the packs: rc.6 serves `missions/<type>/` (#810) | Charter and Open Packs, for the layout | duplicate FR-003 and FR-013 with outdated paths | Close here. If the rename still stands, it is a Charter and Open Packs packs-contract item. Do not move |
| **#338** Lane machine from the declared lifecycle | **Yes, later.** It is the definition-driven lifecycle (Wayfinder roadmap §8; R-1; AS-11, decided and illustrative) | Core executes; Charter supplies the definition (ADR-0089); Wayfinder holds the open architecture (R-1, INV-02 wording, work in flight) | conflict with 4.0.0's C-005 and FR-013, which *refuse* a declared lifecycle. This is the clearest timing and compatibility confusion | Fold #338, #339 and #340 into **one** fresh Core issue, re-authored against ADR-0089, Event Horizon and Wayfinder ADR-0008. Mark it not-4.0.0, with the reopening condition "R-1 ruled". Close the three here with a pointer |
| **#339** Guard entries on transitions; `add_guards` | **The shape is retired** (`submachine` and `add_guards` are replaced by ADR-0089; `GateBinding` is deleted with `src/charter`). **The need survives** as guard binding inside #338's undertaking | as #338 | reintroduce retired shapes | Fold into the #338 issue |
| **#340** Fail-closed guard runner for executable pack assets | **Yes, later, and it is a safety question.** Running code from packs needs a trust policy (#157). Core #2536, "warn on executable pack code", is relayed in #815. Saving Grace keeps fail-open as an interim | Execution is Core's. Whether and how pack-supplied executables are trusted is an architectural question for Wayfinder, before any implementation | make "execute pack code fail-closed" look like ordinary 4.0 Core work | Fold the runner into the #338 issue. Refer the trust question to Wayfinder's open-decisions as a distinct entry, linked from #815's row for spec-kitty#2536 |
| **#341** Declared emit actions; generic step events | **Yes, later.** It depends on Events integration, which is successor work (A3), and on the Event Horizon reconciliation, deferred until Core adopts Events 13 | Core sends; Events defines the generic events; Charter declares `emit` (ADR-0051) | pull Events integration into Core's 4.0 view, against A3 | Do not move now. Wayfinder's deferred entry already holds the condition. Close here with a pointer; re-author in Core when Events 13 is adopted |
| **#342** Remove the software-dev special-casing | **Largely absorbed.** Saving Grace FR-014: "no table of type ids and no Core-held default" | Core | duplicate FR-014 with counts that are out of date | Close here as superseded by Saving Grace FR-014 once it lands. Core files any residue itself after the landing. Do not move |
| **#343** Render the active anti-patterns in review prompts | **Yes, Core-owned and post-4.0.** Prompt rendering is native delivery, Core's (ADR-0007 §1). After Saving Grace its input must come from Charter's effective context, not a local activation. The hardcoded checklist is harmless in 4.0 | Core, consuming Charter's effective or consultation context | low confusion, if it is re-authored with the new input | Move as one fresh Core issue, not verbatim. Mark it not-4.0.0, depending on Core consuming Charter's effective context (the "effective governance consultation" increment of #768). Remove the line "can land before the cutover" |

### Net result

- **Four issues are extinguished** by Saving Grace: #332, #334, #337 and #342.
- **Three fold into one deferred lifecycle undertaking:** #338, #339 and #340. #340 also needs a Wayfinder trust inquiry.
- **One waits on Events:** #341.
- **One is a genuine later Core need:** #343.

So **at most two new Core issues** are needed, plus one Wayfinder entry.

### What would stop the confusion coming back

- **Re-author, never transplant.** A Core issue cites current records (Wayfinder ADR-0007, ADR-0011, Charter ADR-0089,
  the Saving Grace FRs), never November file and line numbers or retired shapes.
- **Make the release boundary explicit.**
  - Each moved issue says "not a Core 4.0.0 prerequisite (A2/A3)".
  - Each carries Core's existing `deferred` label (seen on Core #3056).
  - Each gets a named reopening condition: "R-1 ruled" or "Core adopts Events 13".
- **Put the open architecture in one place.** It lives in Wayfinder's open-decisions, and the Core issue links to that
  entry. Neither tracker carries an undecided design as if it were a task.
- **Supply side and execution side.** The Charter side, which supplies the definition, stays in Charter's tracker only
  where Charter has work to do. The issue tracks it there only as a cross-link.
- **Close the Charter issues with a pointer**, one line each, when the Core issue exists, or when Saving Grace lands
  for the four it extinguishes. Do this through the Operator, as the ruling on #361 requires.
- **The Core Forward Bearings session** (`session_01E5wJU9jcv5DgSgSV88eXTs`) received the same question. These
  dispositions should be reconciled with its findings through the dispatcher before anything moves.

## Limitations

- **How the work was split.** The mutation evidence came from one in-session subagent. I spot-checked it: the job
  durations of run 49201080161, and the commits since 20 November.
- **The nine issues.** I assessed these myself, from the issues, Core `main`, and the Saving Grace `spec.md` and
  `plan.md`.
- **Saving Grace has not landed.** The "extinguished" dispositions assume it lands as planned. Close those issues
  after it lands, not before.
- **No opposed-lens pass on this addendum.** It is narrower than the main report, and its recommendations defer the
  decisions to the Operator.
- **Not available.** Core's tracker could be searched but not listed (403). PIT HTML reports were not opened, so
  "unactioned survivors" may include equivalent mutants.
