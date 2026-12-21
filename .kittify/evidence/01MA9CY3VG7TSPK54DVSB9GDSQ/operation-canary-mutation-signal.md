# Operation Canary: what Charter's mutation testing signal is worth, and how it is used

**Op:** `01MA9CY3VG7TSPK54DVSB9GDSQ` (`researcher-robbie`), branch `op/canary-mutation-signal` at `2a2fba2` (= `origin/main`).
**Date:** 2026-12-20. **Nature:** read-only research. No schedule, threshold, exclusion, policy, product code, issue or
PR was changed.

> **Status (2026-12-20, evening): evidence, not recommendations.** Since this report was written, the Operator has
> disposed of Operation Canary. The disposition was relayed through the Custodian Lab and the Root Dispatcher and has
> no public record of its own. PR #823 implements its disposition 6, and the landing review of #819 summarises it as a
> monthly owned review Op, a report-only sweep, retired floors and lightweight triage. #817 merged at 15:55Z
> (`d1ba50792`). Sections 6, 7 and 9 are superseded by that disposition. They stand as the evidence and the options as
> they were weighed before it, not as advice awaiting a decision. Sections 1–5 and 8 are unchanged.
>
> *Note added 2026-12-20, later the same evening: the disposition now has a public record, Wayfinder
> [`docs/context/architect-direction-2026-12-20-canary-mutation-signal.md`](https://github.com/open-kitty/wayfinder/blob/beee520/docs/context/architect-direction-2026-12-20-canary-mutation-signal.md)
> ("Operation Canary: the Operator's disposition, as relayed"). The line above is kept as written, as Op evidence.*

## Summary

- **The signal is real but goes unread.** Survivors in the current reports point to unguarded consumer-facing behaviour
  in two places:
  - the crash-repair, lock-release and failure-cleanup paths of the pack commit store;
  - field inheritance in profile resolution.
- **Most of the rest is noise:** equivalents, cross-module coverage that PIT's per-module scope cannot see, and dead API.
- **Since 2026-11-20 nobody has triaged a green weekly report.** Reports are read for wall-clock time only.
- **Every useful outcome came from triaging survivors in context.** That happened in narrowed, in-mission runs and in
  their review, and the charter has banned that setting since 2026-11-20 without replacing it. A floor with margins of
  tens to hundreds of mutants cannot raise the signal by itself.
- **The weekly floors are drifting toward their triggers unseen.**
  - At `HEAD`: activations margin 9 mutants (was 103 on 23 Nov), pack-doctor 2, routing 2, profiles 8.
  - Kernel fell from 84.1 % to 80.0 %.
  - The next red runs are likely to come from scope artefacts and new untested adapters, not from lost tests.
- **R5 in the Forward Bearings addendum gives a wrong reason for removing `infra.storage`.** The per-PR round trip and
  the contract scenarios do not exercise its commit atomicity, crash repair or lock handling. Its survivors are where
  the consequential gaps are.
- **Recommendation:** fix how findings are consumed (an owner, deltas, durable equivalents, cross-module credit), and
  close the handful of consequential gaps with behavioural tests. Then choose a frequency that matches a triage
  cadence. Do not cut storage on the "already gated" argument.

## 1. Evidence recovered, and what was not available

| Source | Status |
|---|---|
| Forward Bearings addendum (Op `01MA97GP`, R5) | Read on `origin/ops/forward-bearings-charter` (not on `main`). It says it opened no PIT report and had no opposed lens. |
| PR #812 (storage in two class-name parts) and its comments | Read |
| ADR-0062 and its 14 amendments; `charter.md` ban (line 86) | Read |
| Scheduled and dispatched runs since 16 Nov (12 runs; `mutation-testing.yml`) | Listed. Summary job logs fetched for 8 runs. |
| Run artefacts (HTML/XML reports) of runs 47737690097, 49201080161, 50496020565 | **Exist but were unreachable.** The blob hosts behind the artefact downloads are blocked by this environment's network policy. |
| Job summaries of green runs | **Unavailable through the API.** They are written to `GITHUB_OUTPUT` and the step summary, not to the log. |
| Alert issues #402, #461, #644 | Read. #644 (23 Nov) holds the last full summary table that is publicly recorded. |
| Triage records: WP05 (`test-mutation-floors-01M6NSDR`), `routing-survivor-triage-2026-11-25.md`, `pack-code-unification.md` "Outcomes of WP10" | Read |
| **Fresh reports.** A local PIT run at `2a2fba2`: the `others` shard (11 modules, 44m49s on 4 cores) and a narrowed run of `PackCommitStore`, `StorageRootLocations` and `ScalarWriter` | Generated. Survivor lists are in `survivors/*.tsv` beside this report. |

**Unavailable evidence is not the same as an absence of findings.** The green weekly reports did contain survivors.
What is missing is any record that someone read them for survivors. The history lens found that the weekly runs were
consulted only for their durations: 30 Nov → #686/#687, 14 Dec → #657/#812.

**Judgement call to flag.** The charter (line 86) says only `mutation-testing.yml` runs PIT, and forbids narrowed runs in
mission work. This Op is not mission work. Its runs set no floor and feed no DoD, and the commission asks for the actual
reports, which the network made unreachable. On DIRECTIVE_056 (purpose before proxy) I ran PIT locally, in a separate
worktree, for evidence only. If the Operator reads the ban as covering research Ops too, this was a deviation and should
be recorded as one.

## 2. Representative findings from the reports

Current scores at `HEAD` (local run, PIT's definitions, the same `floors.json` the workflow writes):

| Module | Mutants | Score | Floor | Margin (mutants) | Uncovered | On 23 Nov (#644) |
|---|--:|--:|--:|--:|--:|---|
| pack-doctor | 466 | 90.5 % | 90 | **2** | 18 | — |
| routing | 79 | 93.6 % | 90 | **2** | 0 | 83.5 %, FAIL (floor mis-set; fixed in #644 follow-up) |
| routing-edge | 52 | 94.2 % | 85 | 4 | 2 | 92.4 %, margin 3 |
| profiles | 339 | 92.6 % | 90 | 8 | 7 | 91.1 %, margin 3 |
| **activations** | 2241 | **85.4 %** | 85 | **9** | 201 | 91.2 %, margin 103 |
| missions-edge | 172 | 91.2 % | 85 | 10 | 7 | 91.2 % |
| missions | 179 | 78.7 % | 70 | 15 | 30 | 78.7 % |
| artifacts-edge | 440 | 88.8 % | 85 | 17 | 41 | 90.5 % |
| profiles-edge | 223 | 94.6 % | 85 | 21 | 4 | 98.8 % |
| pack-validation | 456 | 90.5 % | 85 | 25 | 27 | 90.1 % |
| **kernel** | 927 | **80.0 %** | 75 | 46 | 137 | 84.1 %, margin 78 |
| packs: 3 storage classes (narrowed, not a floor group) | 386 | 82 % killed | — | — | 18 | — |

### Storage module (`infra.storage`, narrowed to the three classes the addendum and the opposed lens disputed)

`PackCommitStore` carries ADR-0026 D3 / NFR-002 ("a refused or failed registration changes **zero** stored files") and
the #281 crash-window repair. Survivors and their categories:

| Mutant (class::method:line) | What survives | Category | Consequence |
|---|---|---|---|
| `PackCommitStore::restoreInterruptedSwap:861` | Returns `true` when there is not exactly one aside copy | Invariant not exercised ("only from a sole aside copy") | **Consequential.** Repair would report a pack restored that is still missing. |
| `PackCommitStore::restoreInterruptedSwap:857` (NO_COVERAGE) | Guard: parent missing, or live directory already present | Boundary not tested | Consequential path, untested |
| `StorageRootLocations::restore:278, 285-291` | The repair's resolution answer and the multi-aside warning | Missing behavioural assertion | **Consequential:** the listing's answer after a crash. Minor for the warning. |
| `StorageRootLocations::ifUnlocked:266` | `lock.unlock()` removed | Domain invariant not exercised (concurrency) | **Consequential:** a leaked per-pack write lock. Single-thread tests cannot see it, because `ReentrantLock` is re-entrant for the same thread. |
| `PackCommitStore::create:763-768`, `replaceWhole:671-676` | Staging and history cleanup on failure removed | Exceptional-condition test missing | **Consequential** for NFR-002's "zero stored files" on a failed create or replace |
| `StorageRootLocations::all:168` | The sort (built-in first, then by name) removed | Determinism invariant not exercised | Probably consequential: the root order is a determinism guarantee. Needs triage, to check whether a later sort masks it. |
| `ScalarWriter::printable:167` (6), `plainSafe`, `literal` | Code-point and length boundaries | Mostly equivalent or immaterial | Immaterial: a different but valid scalar style. `rereadsAsValue` is uncovered (worth one row). |
| `StorageRootLocations::warnUnrepaired:315`, `PackCommitStore$1::swap:201` (`afterHide` test hook) | Logging and test-hook calls | Immaterial | Immaterial |

Five of these are consequential crash-repair, lock and cleanup behaviours. The per-PR gates do not reach them:

- `DomainRoundTrip` drives `DomainRepositoryService` over valid example packs (`DomainRoundTrip.java:197-198`).
- No contract scenario mentions a crash, an aside copy, or a lock (grep of `contracts/charter/scenarios`).
- `InterruptedCommitRepairTest` and `LinkedPackCommitTest` cover the main paths, but not these branches.

### Smaller modules (27 mutants classified by the analyst lens, adjudicated first-hand where they diverged)

| Finding | Category | Consequence |
|---|---|---|
| `ProfileField` `SPECIALIZATION_CONTEXT` shape → null (`ProfileField.java:173`); likewise `SELF_REVIEW_PROTOCOL` (226/229), `SCHEMA_VERSION`, `AVATAR_IMAGE` | Domain invariant not exercised: "an absent non-identity field is inherited, a dropped one is refused" | **Consequential.** The resolved profile served to consumers can lose an inherited field silently (INV-02). One table-driven property over `ProfileField.values()` would cover about 6 survivors. |
| `ProfileField` alt-roles copy (line 80) | Missing assertion (tests assert alt-roles come out empty) | Minor. I first read this as an inheritance loss, but alt-roles is an identity field (line 78), never inherited. |
| Identity-field shapes in `ProfileField` (PROFILE_ID, ALT_ROLES, …) | Unnecessary implementation: never read, because `identity()` is checked first | Immaterial; could be retired |
| `MarkdownScanner::isDeeperHeading:370-377` | Boundary test missing (`### H` followed by `---`) | Minor: a false refusal of a valid pack |
| `MarkdownScanner::heading/opener/FenceTracker` | Configuration: covered by packs `MarkdownCodecTest`, which kernel's PIT run cannot see | Immaterial as a signal |
| `Pep440Range` padding, `compareRelease` (6) | Equivalent, already recorded in WP05. Re-reported because the record is keyed by line number, and the lines moved twice. | Immaterial; reporting noise |
| `Pep440Range::addCandidateTexts:262` (local-label probe) | New since WP05; untriaged | Minor: `overlaps` with `+local` versions |
| `KindRef` (12 factories), `Relationship` (14 typed factories) uncovered | Unreachable implementation: no caller. Mandated by ADR-0064 D13 (compile-time typing), unused in production. | A design question for the Architect, not a test |
| `FacetReference`, `Considerations`, `Lifecycle`, `MissionType` uncovered | Configuration: asserted in packs, missions-edge and activations tests | Noise. About 60-70 % of kernel's and all of missions' uncovered mutants (sampled). |
| `routing` `Checks` (5) | Equivalent: every caller uses the returns as statements (2026-11-25 triage) | Permanent noise |
| `activations` `EffectiveReadMapper` (46 uncovered), `ActivationController` (26) | New adapter code: the consultation links, #780 / ADR-0088, 16 Dec. Guarded per PR by `consultation-context.feature`, invisible to unit-test PIT. | Not a gap in guarantees. It is the cause of the 9-mutant margin. |
| `missions` `ExpectedArtifact::isRelativeInside:93` | Boundary not tested (leading backslash) | Minor |

## 3. Engineering significance

- **Consequential and actionable:** about 5 storage behaviours and 1 profile-resolution property. These are integrity
  guarantees (NFR-002, the #281 crash repair, determinism, INV-02 inheritance) with no other per-PR guard.
- **Worth one triage pass each:** `Pep440Range:262`, `MarkdownScanner` `### H`/`---`, `ExpectedArtifact`, the
  `StorageRootLocations` sort, `ScalarWriter::rereadsAsValue`.
- **Design questions, not tests:** the dead typed factories in `KindRef` and `Relationship`, the unused identity-field
  shapes, `GuardEntry.blocks`.
- **Noise:**
  - equivalents re-reported every week;
  - cross-module coverage counted as uncovered;
  - REST adapters whose guarantees are guarded by contract scenarios but counted in a unit-test-only score.
  
  This is most of the "Top surviving or uncovered classes" column the summary shows.

The signal-to-noise ratio is moderate for survivors and poor for uncovered counts. It is good enough to be worth a
human pass. It is not good enough to read as a raw list every week.

## 4. Useful and unproductive findings: examples

**Useful (they changed a guarantee or the code):**

1. **#386, `Pep440Range.overlaps` disagreed with `admits`.** A reviewer of the WP05 survivor triage found it (fixed in
   `d4427a134`). It is the only production defect, and it came from reading survivors in context.
2. **#554 storage triage (`c3a1edd0f`, `7ae86198a`).** The narrowed run pinned refusal and ordering behaviours no test
   held; a sorted helper had hidden the order. It also deleted a dead field (`5ff3f45d3`).
3. **Kernel dead code removed (`94c9e04eb`, #383).** The survivor triage exposed unused code. Counter-example: #370 had
   written tests for `Checks` six days before it was deleted as unused.
4. **Today:** `restoreInterruptedSwap:861`, `ifUnlocked:266` and `ProfileField:173`. See section 2.

**Unproductive:**

1. `routing` `Checks` (5 permanent equivalents) and the `Pep440Range` equivalents, re-listed weekly.
2. Kernel's `Lifecycle`/`FacetReference`/`Considerations` NO_COVERAGE: artefacts of per-module scope.
3. The `activations` margin, collapsed by a new REST mapper that contract scenarios already guard. The floor will go red
   for a reason that is not a test-quality regression.
4. Mutant-only tests for code later deleted (#370 `Checks`).

## 5. How the findings have been acted on or neglected

The practice-and-history lens independently re-checked the addendum's counts:

- **Acted on:** about 13 test or code commits and 2 dead-code deletions. About 12 of the 13 came from in-mission,
  first-floor or narrowed runs between 5 and 18 Nov. The addendum counted "~8"; its direction holds.
- **Defects:** one (#386), found by review of a triage.
- **Since the ban (2026-11-20):**
  - the only survivor action followed the one red run (#644, routing, 3b49f6637), and that action used the
    "PIT tuning" exception, which ADR-0062 limits to #530/#531;
  - green runs: 30 Nov, 7 Dec and 14 Dec produced no test or code change.
- **Neglected:** `MarkdownScanner`, `ProfileField`, `DomainRoundTrip`, `PackCommitStore` and `StorageRootLocations`
  recur unchanged. The profiles margin of 3 on 23 Nov, flagged in #644's table, was never triaged.
- **Justifications:**
  - Equivalent records exist with one-line reasons, but are keyed by line number and now stale.
  - Scope exclusions (Spring `*.config`, `infra.api`, `*WiredTest`, tags) are stated in ADR-0062 decision 4 but not
    reasoned.
  - "Accept, naming an owner" (decision 7.3) has never been used.
- **Guidance:**
  - ADR-0062 decision 7 and `service-build.md` give the triage order.
  - The summary header explains score, strength and margin.
  - The only procedure (open-packs `mutation-testing-review`) is per work package, which the charter bans.
  - No documented route takes a green weekly report to a triage, an owner and a cadence.
- **Reporting:** the summary shows the top five classes by raw count, with:
  - no change since the previous run;
  - no suppression of recorded equivalents;
  - no marker for cross-module coverage.
  
  The alert fires only on a red run. A green report therefore asks nothing of anyone.

**Why targeted runs paid off and the weekly runs do not:**

1. **Ownership and context.** The survivors fell on code the same session had just written, with a reviewer already
   looking.
2. **The ban** removed that setting and nothing replaced it.
3. **Floor design.** Margins of 46 to 200 mutants absorb any single weakened test (ADR-0062 says so).
4. **Signal quality.** Equivalents and cross-module noise dominate the visible list.
5. **The effort went to making the run finish.** 14 amendments, mostly shards and timeouts.

Implementation maturity is not the explanation. The consequential storage gaps are in code that changed after the
ban (`PackCommitStore` and `StorageRootLocations` carry #281 and #657-era growth).

## 6. Improvement options the evidence supported (superseded by the disposition; kept as evidence)

### To Charter itself (product and test suite)

1. **Storage integrity: add behavioural tests, not mutant kills.**
   - Crash repair with two or more aside copies, and with the live directory present (`restoreInterruptedSwap`,
     `StorageRootLocations.restore`).
   - A cross-thread check that a repair releases the pack's write lock.
   - "A failed create or replace leaves no staging or history residue" (NFR-002).
   - A test that the root listing order is deterministic, or a record that a later sort makes it so.
2. **Profile resolution.** One table-driven property over `ProfileField.values()`: an absent non-identity field is
   inherited, and an enhancer's drop of it is refused.
3. **Retire unnecessary implementation:**
   - unused identity-field shapes in `ProfileField`;
   - `GuardEntry.blocks`;
   - `Checks` returns that every caller discards.
   
   Put the `KindRef`/`Relationship` typed factories (ADR-0064 D13) to the Architect: keep them as a compile-time contract,
   or retire them.
4. **Small triage items:** the `Pep440Range:262` local-label probe, `### H`/`---`, a leading backslash in
   `ExpectedArtifact`.

### To the assurance practice

5. **Give green reports an owner and a cadence.** One named triage per run, or per month. Each survivor gets one of:
   - test (behavioural);
   - equivalent;
   - dead code;
   - cross-module;
   - accepted, with an owner.
   
   Without this, any frequency is performative.
6. **Make the report a delta:**
   - new and resolved survivors since the last run;
   - equivalents and accepted mutants suppressed from a durable record keyed by class, method and mutator, not line;
   - uncovered mutants that other modules' tests cover, marked as such.
   
   These are changes to `mutation_summary.py` and a record file. They need no change of policy.
7. **Credit cross-module coverage, or score it separately.** For example, a consumer-module pass that mutates kernel
   classes using packs' tests (the `pit-targets.init.gradle` mechanism exists). Alternatively, a scope that excludes
   REST adapters guarded by contract scenarios, as `:packs` already excludes `infra.api`. That would stop false red runs
   such as the coming activations one.
8. **Restore a sanctioned setting for targeted triage.** A narrowed run on a changed core class, with its survivors
   triaged in that PR or in a follow-up, is the use the evidence shows paying off. This needs an Operator ruling on the
   2026-11-20 ban. The routing triage already stretched the tuning exception.
9. **Write the reasons for the scope exclusions** into ADR-0062 decision 4.

## 7. Alternatives for frequency and scope (evidence-informed)

PR #817 (open and unmerged when this section was written, head `90beeb81`; merged 2026-12-20T15:55Z as `d1ba50792`) adds an ADR-0062 amendment headed "Evidence for Operation Canary, not a
decision". It names three options: (a) the run as it is; (b) report-only, with no floor and no alert, its survivors
feeding targeted reviews; (c) dispatch only. It also treats removing `infra.storage` as a narrowed form of (a). The
same PR would permit targeted, triaged PIT runs in undertakings, replacing the 2026-11-20 ban. Its storage figures for
19 Dec (89.7 %, 245 survived and 181 uncovered of 4,136) agree with this Op's reading. I read #817 as evidence only and
did not comment on it.

**What the evidence says about each option:**

| Option | What it keeps | What it loses | Verdict on the evidence |
|---|---|---|---|
| **(a) As it is** (weekly, every module, floors and alert) | The coarse backstop: a module that stops testing, or loses a large block of tests, turns the run red | Nothing about the signal improves. The next red runs are likely to be scope artefacts (activations margin 9 mutants, pack-doctor 2, routing 2), which bring churn without a test-quality regression. Green reports stay unread. | Acceptable only with an owner and a delta (recommendations 5–7). On its own it is the arrangement that has produced no action since 20 Nov. |
| **(a) narrowed: `infra.storage` out** (Forward Bearings R5) | Runner time (29–41 % per run) and shard churn | Measurement of the code that holds the consequential survivors: crash repair, lock release, failure cleanup. Its premise ("already gated per PR") is false for those paths. | Not supported. If storage leaves the weekly run, it should be for cost against value, with an automatic run on change and before release. Manual-only will not happen. |
| **(b) Report-only, survivors feeding targeted reviews** | It matches where every useful outcome came from (survivors read in context), and it ends the floor and shard churn | The floors: the only *enforced* test-adequacy threshold (no JaCoCo or Sonar gate). However, the summary script already fails, and the alert fires, when a listed module or group has no report (ADR-0062, 2026-11-12 amendment). The "tests stopped running" backstop can survive without floors if that check and its alert stay. What is lost is detection of a large deletion of tests that still run. | **Viable, and the closest fit to the evidence, on two conditions.** First, keep the no-report check and its alert. Second, give the report an owner and a delta; otherwise "feeding targeted reviews" means nobody reads it. |
| **(c) Dispatch only** | All scheduled runner time and churn | Drift visibility: the activations slide from 103 to 9 mutants of margin was visible only to a full run. The consequential storage gaps sit in code no current undertaking is changing, so targeted runs would not find them. Per the opposed lens, a manual-only run tends not to happen. | Not recommended as the only arrangement. It is sufficient only if targeted runs (#817) are routine and a periodic full sweep still happens, for example before each GitHub release. |
| **(d) The composite this Op proposed before the disposition: (b) or (a), plus a cadence matched to triage** | Weekly or monthly full run, with the no-report alert. Floors optional, at the Operator's choice. A delta report against a durable equivalents and accepted record. A named triage owner per run or per month. Storage included, or run on change and before each release. Targeted runs per #817 for changed code. | Some runner time; an owner's time | Follows ADR-0062's own rule: "the run follows the cadence its findings are triaged at". Its value depends on the triage, not on the frequency. |
| (e) Retire | Runner time | The signal that found #386 and today's storage and profile gaps | Not supported |

**Between (a) and (b),** the evidence does not decide. Floors have turned a run red once, on a mis-set floor. Their
margins hide single gaps, and they will soon turn runs red on scope artefacts. The case for keeping them is deterrence
and a hard threshold, which six weeks of history cannot measure. If floors stay, fix the scope artefacts first
(recommendation 7); otherwise the first red runs will teach people to ignore them.

Whatever the cadence, it should follow triage capacity, not the reverse. No mutation-score target is recommended.

## 8. Limitations

- **The local runs are not the CI reports.** They are at `2a2fba2` on a 4-core container: comparable, not identical.
- **Storage coverage is partial.** It was examined only for three classes (386 mutants of about 4,136). `DomainRoundTrip`
  and `FileSystemPackInspector` were not run. The opposed lens notes `DomainRoundTrip`'s survivors are partly a scope
  artefact (it is driven by `:pack-validation` tests).
- **Domain-module shards were not run:** `packs` domain, application and rules (about 4,800 mutants).
- **Classification is reasoning.** Survivors were classified by reading code; no killing test was written or run (by
  design: no product change). Equivalence calls are not proven.
- **Green-run summaries and artefacts were unavailable** (job outputs; a blocked blob host). The trend between 23 Nov and
  `HEAD` comes from #644 and the local run only.
- **Charter context was degraded.** `spec-kitty charter context` failed in the main checkout because `packs/internal`
  and `packs/qa` are not synced there; delegates applied the governance list it still printed.
- **The squad:** history and practice (`researcher-robbie`), survivor classification (`analyst-annie`), and an opposed
  lens on both value and reduction (`reviewer-renata`), all in-session subagents. I adjudicated one divergence first-hand
  (`ProfileField` alt-roles: the analyst was right). I verified the storage claims and every storage survivor in
  section 2 against the source.

## 9. Decisions that were open for the Operator when this report was written (since disposed of; see the status note)

1. Who triages a green report's survivors, and at what cadence (recommendation 5)? Without an owner, every other choice
   is moot.
2. Whether to land #817's targeted-run amendment (recommendation 8), which the evidence supports, with a durable triage
   record. Until it lands, whether the 2026-11-20 ban covers research Ops (section 1, judgement call). #817 states its
   disposition is relayed and "not confirmed in a public record".
3. Among #817's options: (b) report-only fits the evidence if the no-report alert and an owned delta stay. (a) needs
   the same owner and delta, and a fix for scope artefacts first. (c) alone loses drift visibility. Decide Forward
   Bearings R5 (take `infra.storage` out) on cost against value, not on "already gated", which does not hold.
4. How to handle scope artefacts before they turn the run red: cross-module credit, or adapter exclusion
   (recommendation 7). activations has 9 mutants of margin, and pack-doctor and routing have 2.
5. Whether to commission the Charter fixes in section 6 (1–4) as a Mission or as Ops. The storage items are
   integrity-relevant: by the charter's scale they would rate HIGH as review findings.
