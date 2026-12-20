# Drafts: reconciling the nine "Core:" issues

These are drafts for the dispatcher, written under the Operator and Architect disposition of 2026-12-20, §7. Nothing
has been filed or closed. Filing and closing wait for issue-management authorisation. The four closures marked
"after Saving Grace" also wait for Core Mission `core-consumes-only-01MA3P9W` to land on Core `main`.

The issue texts below do not carry over the November file:line references, shapes or acceptance criteria. Each one
names its deferral convention, its reopening condition and the architectural records it rests on.

---

## Draft A: new Core issue (open-kitty/spec-kitty) — definition-driven work-package lifecycle execution

**Title:** Execute the work-package lifecycle a Mission Type's definition declares (after R-1)

**Labels:** Core's existing `deferred` label (seen on spec-kitty#3056) and the domain labels Core uses for status and
runtime. **Milestone:** none, or Core's post-4.0.0 milestone if one exists.

**Body:**

> **Not a Core 4.0.0 prerequisite.** Core 4.0.0 keeps one configured lifecycle. It refuses a definition that declares
> a lifecycle (Saving Grace C-005, FR-013) and keeps the pre-review gate as one interim constant (FR-016). This issue
> records the later undertaking so that it is not lost. It is not work to schedule now.
>
> **Reopen when:** the Architect has ruled on R-1, the lifecycle transfer (Wayfinder `docs/plans/open-decisions.md`,
> ADR-0007's undecided list). Re-read this issue against that ruling before scheduling it.
>
> **The need.** A governed project runs a Mission whose type declares or references its work-package lifecycle. Core
> executes that lifecycle as the definition states it: its states, its transitions and the guards on them. It does
> not execute a lifecycle held in Core's code. For example, a pack-defined `draft → editorial_review → published`
> lifecycle runs without a Core change (Wayfinder `acceptance-scenarios.md`, AS-11, decided as illustrative).
>
> **What is already decided:**
> - A Mission Type specifies or references its applicable work-package lifecycle definitions (Wayfinder, decided
>   2026-12-17, D-1; Charter ADR-0089, accepted 2026-12-18).
> - The authored lifecycle definition owns its state vocabulary. There is no universal lane vocabulary, and Events
>   neither validates against lifecycle definitions nor replicates them (Operation Event Horizon ruling, 2026-12-17,
>   options B+C).
> - Core records the definition it consumed, and the record is not a cache (ADR-0007 I-1).
> - An override is an authorised decision, not a `force` flag (Wayfinder ADR-0008 §6, Proposed).
>
> **What is still open:**
> - R-1 itself.
> - Whether work in flight is interpreted against the definition it started with (Wayfinder open-decisions, "whether
>   work in flight keeps its definition"; the wording of INV-02).
> - How guards that run pack-supplied code are trusted. That is a separate architectural question (see Draft C).
>   This issue does not decide it.
>
> **Responsibility.**
> - Core executes the lifecycle (ADR-0007 §1).
> - Charter supplies the definition through its contract (ADR-0089's mission-type reference to the lifecycle).
> - Open Packs authors it.
> - Wayfinder holds the open architecture above.
>
> **Supersedes** spec-kitty-charter#338, #339 and #340, which were written on 2026-11-02 against Core `9aed3a8` and
> against shapes since retired (`submachine`, `add_guards`, `GateBinding`, step contracts). Their acceptance criteria
> are deliberately not carried over.

---

## Draft B: new Core issue (open-kitty/spec-kitty) — anti-patterns in review prompts from established governance

**Title:** Render the anti-patterns in force in review prompts, from the governance Charter returns

**Labels:** Core's existing `deferred` label, plus Core's review-domain label if one exists. **Milestone:** none, or
post-4.0.0.

**Body:**

> **Not a Core 4.0.0 prerequisite.** In 4.0.0, the review prompt's hardcoded anti-pattern checklist stays as it is.
>
> **Reopen when:** Core consumes Charter's effective or consultation context for a governed Mission. That is the
> "effective governance consultation" increment of spec-kitty-charter#768, which comes after the 4.0.0 Charter
> integration.
>
> **The need.** A governed project's review prompt names the anti-patterns that are in force for that Mission, as
> Charter returns them, ordered by their declared severity. The list does not come from a checklist held in Core.
> Deactivating an anti-pattern in the project's established governance removes it from the prompt. An organisation's
> anti-pattern appears once its pack is in force.
>
> **Responsibility.**
> - Rendering the prompt is native delivery, which is Core's (ADR-0007 §1, responsibility 5).
> - Which anti-patterns are in force is Charter's answer: activation and the effective context. The anti-pattern kind
>   and its severity are in Charter ADR-0052.
> - The content is Open Packs'.
>
> **Ungoverned projects.** What an ungoverned project shows, whether nothing or a Core-native default, is Core's call
> under ADR-0007 D-3 (no provider). This issue does not presume either answer.
>
> **Supersedes** spec-kitty-charter#343, written 2026-11-02. It assumed a local activation, which Saving Grace
> removes.

---

## Draft C: Wayfinder open-decisions entry (for the Architect's discussion) — trust for pack-supplied executable code

**Proposed placement:** Wayfinder `docs/plans/open-decisions.md`, beside the entries raised by the records of 16 to 19
December. This is a question; it records no decision.

**Draft entry:**

> **Whether, and how, pack-supplied executable code is trusted.** Charter ADR-0054 (Accepted 2026-11-02) makes a
> guard an artifact *implemented by* an executable pack asset or by a closed built-in id. Its consumer runs it,
> failing closed. Running code that arrives in a pack is a safety boundary that no Wayfinder record yet addresses.
>
> - Who decides that a pack's executable assets may run: the adopter at establishment, the project, the organisation
>   or the operator at run time?
> - Is that trust per pack, per release (digest) or per asset?
> - What sandbox is the minimum: no shell, an allowlisted runtime, a read-only repository, no network?
> - What happens when trust is absent: refuse, warn and skip, or run under a stricter sandbox?
> - Is a warning on registration or establishment Charter's to give (spec-kitty#2536, relayed in
>   spec-kitty-charter#815)?
>
> **Why it matters now, although nothing gates 4.0.0 on it.** Core 4.0.0 keeps one built-in pre-review gate, fail-open
> (Saving Grace FR-016). The guard runner of the former spec-kitty-charter#340, and the later lifecycle undertaking
> (R-1), would execute pack code. Deciding trust before anyone builds the runner avoids building one against an
> unstated safety model.
>
> **Related:** Charter ADR-0054 (Accepted; amended by ADR-0077 and ADR-0089); spec-kitty-charter#157 (open: "Trust policy for executable pack assets, and SBOMs"), which is Charter's side of the question and should be linked from the entry; spec-kitty#2536; R-1.

---

## Closing pointers for spec-kitty-charter (post these only with issue-management authorisation)

Each pointer ends with the footer:

```
---
_Generated by [Claude Code](https://claude.ai/code)_
```

**#332** (close as not planned, **after Saving Grace lands**):
> Closed as superseded. Core Mission `core-consumes-only-01MA3P9W` (Saving Grace) retires Core's whole `glossary`
> package (plan WP03) and deletes `src/charter`, `glossary_hook` included, so no dead pipeline remains to retire.
> Operator ruling on #361 (2026-12-19); disposition of 2026-12-20 §7.

**#334** (close as not planned, **after Saving Grace lands**):
> Closed: the need as written dissolves. Its consumer, Core's terminology check (`chokepoint` and `strictness`), is
> deleted with the `glossary` package (Saving Grace WP03). Charter serves glossary contexts and terms (#106). Whether
> anything should check terminology against an established glossary, and who would do it, is an architectural
> question; it is raised with Wayfinder only if the Operator wants terminology enforcement kept.

**#337** (close as not planned, **after Saving Grace lands**):
> Closed as superseded. Under Saving Grace (FR-003, FR-013), Core runs a Mission only from a definition explicitly
> supplied and recorded in the packs-contract layout. It no longer reads pack directories of its own. The directory
> naming belongs to the packs contract (this repository, with Open Packs). ADR-0050 decision 4's
> `missions/` → `mission_types/` rename is still unexecuted in the packs, and any work on it is a packs-contract item
> here, not Core work.

**#338** (close as not planned, **once Draft A is filed**):
> Moved to Core as one issue, re-authored against the current records: spec-kitty#NNNN (definition-driven
> work-package lifecycle execution, deferred until R-1 is ruled). This issue's November acceptance criteria are
> deliberately not carried over. The lane-name dependency was answered by the Event Horizon ruling of 2026-12-17
> (comment above).

**#339** (close as not planned, **once Draft A is filed**):
> Folded into spec-kitty#NNNN. The shapes this issue asked for (`submachine.add_guards` and step-contract
> `GateBinding`) are retired: Charter ADR-0089 replaced `submachine`, and Saving Grace deletes `GateBinding`. Guard
> binding is part of the lifecycle undertaking.

**#340** (close as not planned, **once Draft A is filed and Draft C is with Wayfinder**):
> Folded into spec-kitty#NNNN, for the runner. The trust question (when pack-supplied executable code may run, and
> under what sandbox) is raised with Wayfinder first: wayfinder#NNN / open-decisions entry. Until it is decided, no
> runner is built.

**#341** (close as not planned, **now**):
> Not moved. Sending declared `emit` actions and generic step events depends on integrating the Events services,
> which is successor work after Core 4.0.0 (Architect, 2026-12-19, A3). The Event Horizon reconciliation questions
> are deferred in Wayfinder's open-decisions until Core adopts Events 13. Re-author this in Core when that condition
> is met. Charter's part, the `emit` declaration (ADR-0051), is unchanged.

**#342** (close as not planned, **after Saving Grace lands**):
> Closed as superseded. Saving Grace FR-014 derives each capability the executor needs from what the definition
> declares, with no table of type ids and no Core-held default. Any `software-dev` literals left after it lands are
> Core's to file in its own tracker.

**#343** (close as not planned, **once Draft B is filed**):
> Moved to Core, re-authored against the current records: spec-kitty#NNNN (deferred until Core consumes Charter's
> effective context). This issue assumed a local activation, which Saving Grace removes.

**Epic #361:** tick or annotate each child with its successor. Restate issue-tracker rule 5 in a separate docs change
(the ruling of 2026-12-19 asks for it), so that it reads: "Core's work is tracked in Core's tracker; an issue here
names only Charter's side of a shared undertaking and links the Core issue."
