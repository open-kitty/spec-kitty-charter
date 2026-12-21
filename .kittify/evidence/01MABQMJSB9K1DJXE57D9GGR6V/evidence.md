# Wayfinder #123 against Keystone C and the Charter sequence: architect lens

Read-only assessment, 2026-12-21. Architect-alphonso lens. No edits, commits or pushes.

Sources and where they stand:
- Wayfinder `wf123` at b56d065, abbreviated **WF**. Paths in WF are relative to `/tmp/claude-0/s/926661446777/scratchpad/wf123`.
- Charter main at f9f1d8889, abbreviated **CH**.
- Mission C design in the coordinator worktree `kitty-specs/pack-modified-since-registered-01MABJMV/`, abbreviated **C**, using `design.md` line numbers.
- The gap synthesis, abbreviated **SYN**: `wt-ops/.kittify/evidence/01MABHPG6NFSV28P73QN89GMMH/synthesis.md`.

## (a) Does any of this change Keystone C's in-flight design?

**Verdict:**
- **WP01: no change.**
- **WP02: no change.**
- **WP03: no change.**
- **WP04 (not started): a small change** (three wording points, listed at the end of this section).
- Nothing warrants a pause.

### a1's "authored-against version" versus `registeredRevision` and `registrationState`: complementary, not the same, no conflict

- **Who records them.**
  - a1/Q8: a fact that the *dependent's author declares* on a relationship: "identify the source pack by stable ID and declare the version on which it depends" (WF `docs/context/architect-handover-2026-12-21-keystone-consolidated.md:508`). It is one of three facts kept apart, with the permitted range and the selected revision (WF `docs/architecture/domain/knowledge-establishment-and-guidance.md:526-541`).
  - C: `registeredRevision` is a fact *the service observes* about the pack itself. It is the digest first recorded in IC-16 history for the pack's `pack_version`, and is explicitly "not a claim that the pack is an upstream release" (C `design.md:41-49`, `:206-217`).
- **What they hold.**
  - The authored-against version is a version label on an edge.
  - `registeredRevision` is a content digest on a node.
  - Neither replaces the other.
- **How they combine.** Charter's eventual Q8 check can compare authored-against against the selected version (label axis). It can also use `registrationState` to say whether the selected label still names its registered content (content axis).
- **Today's descriptor has no authored-against field.**
  - `depends_on` carries only `pack_id` plus `range` (CH `contracts/packs/schemas/pack-descriptor.schema.json:55-74`).
  - `overrides` names only the artifact and the winning `member` (`:84-98`).
  - So nothing in C pre-empts it.

### Restore, "modified", Q8 notice (a8) and the #773 digest

**Q8 notice.** A notice keyed only on version labels would miss one case: an upstream granular hotfix at the *same* `pack_version`. The dependent's authored-against label still matches, but the content changed.
- C's `modified` state on `OfferingPack`, and in the `ActivationPackList` entity tag (DC7, C `design.md:243-251`), is exactly the signal a future notice can use.
- Under a8 the mechanism is wholly Charter's (WF `docs/context/architect-answers-2026-12-21-keystone-reconciliation.md:144-145`).
- C needs no change. The Q8 notice design should list "upstream `modified`" as an input.
- **A restore does not trigger a notice.** It returns the label to the content dependents were authored against.

**#773 digest.** C is honest that it proves nothing upstream (C `design.md:48-49`), and ruling C says #773 "waits" (WF `docs/context/architect-rulings-2026-12-21-keystone-gaps.md:67`). Two churn risks:
1. **The enum.** A future "verified release" must **not** become a fourth `registrationState` value. C itself records that adding an enum value breaks generated clients (C `design.md:308-310`).
   - ADR-0093 should say the enum covers only what the service recorded.
   - Release proof, if ever ruled, goes in a separate member.
2. **The comparator.** C's canonical revision (copy, drop unread files, stamp the manifest, digest; C `design.md:147-164`) is the natural comparator for a #773 proof.
   - ADR-0093 should name that function as the one a release proof would compare against.
   - This avoids a second digest definition later.

### Extendable deactivation: #123 says open, C's gap 6 resolves it. No authority conflict, a wording fix.

- **Wayfinder leaves it to Charter.** WF lists it "Still open … Charter's sources disagree; **Charter's to resolve**" in three places:
  - `docs/plans/open-decisions.md:483-484`;
  - `docs/architecture/domain/knowledge-establishment-and-guidance.md:555-556`;
  - `docs/research/keystone-dispositions-2026-12/README.md:1559-1563`.
- **The handover is silent on it.** Its Q3 table prohibits deactivation only for `locked`. It says open/extendable removal "must be read with actual established obligations" (WF handover `:399-402`). It does not forbid deactivating an extendable artefact.
- **Charter's evidence allows it.**
  - The code, ADR-0030 d1 and the logical model allow it.
  - Only ADR-0012 d1 and the `MutabilityLevel` javadoc disagree (SYN:16; CH `docs/adr/0012-*.md:39` already notes the partial supersession by ADR-0030).
- **C resolves it the same way** (C `design.md:522-530`): allowed, and refused only for a locked or required target. That honours Q3's "read with established obligations" through `floorRefusal`.

**The issue is attribution, not substance.** C's planned annotation reads "the Architect's ruling of 2026-12-21". The ruling only orders "the gap-6 records fix" (WF rulings `:69`). The *content* is Charter's own resolution, which Wayfinder leaves to Charter.

**WP04 should:**
- attribute the resolution to Charter (SYN gap 6, ADR-0030 d1), ordered by ruling C's sequence;
- comment on #123 or #120 so WF moves the item from "still open" to "resolved by Charter (ADR-0093 / ADR-0012 annotation)".

No Architect decision is needed (see (c)1).

### WP01 and WP03 shapes against a1, A and a5: churn risk

| WP | What a1, A or a5 touches | Churn? |
|---|---|---|
| WP01 | `OfferingPack` keeps its required `level` (CH `contracts/charter/schemas/OfferingPack.yaml:39-46`). A/D3 will demote or retire it in its own breaking change. WP01's two new members are orthogonal | None |
| WP03 | Reuses `PackRegistrationNotices`, whose floor text is level-based ("union across the levels… within one level the copy… last in closure order replaces", CH `PackRegistrationNotices.yaml:15-19`, `:30-32`). B rewrites that description, not the shape. WP03's fragments do not restate the level rule (C `contracts/*.md:42-66`) | None. Keep it that way: refer to `PackRegistrationNotices` and never restate the floor rule |
| WP03 | a1's "refused or surfaced" bare redefinition. A per-artifact `PUT` of an id a dependency holds *is* such a redefinition. If the Architect picks "surfaced", that means a new member on the closed `PackRegistrationNotices` (additive, an `### Added` fragment). If "refused", it means a compose refusal and no shape change | None now. It is a reason to prefer "refused" ((c)2) |
| WP03 | `ActivationImpactAdapter.differs` compares a winner's "pack, level or policy" (C `design.md:326`). A drops `level` there | Internal only |
| WP03 | `DELETE` 204→200 `PackContentRemoved` is C's one Breaking change. Doing it now, before A/B's breaking minor, is fine | None |

**ADR-0065 D3.** C amends ADR-0065 D4 and D9 only, and puts #818's guard out of scope (C `design.md:505`). D3 (built-in registration refused) belongs with the #818 retirement, not C. Correct as designed.

**Q8's stable ID.** C keys its history by the configured pack id (the kebab slug, `design.md:145`), reusing IC-16's existing keying. The Q8 stable-ID choice ((c)3) concerns relationship edges, not this history. No change.

### WP04's small changes, all wording

1. Attribute the ADR-0012 d1 / `MutabilityLevel` resolution to Charter's evaluation under ruling C's ordering. Then notify Wayfinder #123 so it closes the "still open" item.
2. In ADR-0093, state that `registrationState` is a service-recorded axis, closed to release proof (#773), and distinct from Q8's authored-against version.
3. In ADR-0093, name the canonical-revision function as the comparator for any future release proof.

## (b) Proposed sequence

```
 S0  now, parallel ─┬─ C: WP01 ∥ WP03 → WP02 (after WP01) → WP04 (after all three; with the (a) wording) → merge
                    ├─ #822 follow-up (docs only)
                    ├─ Architect and Operator questions of (c), asked now
                    └─ Operator: ADR-0022 D6 / charter.md core-compatibility against D1 (housekeeping, any time)
 S1  after C merges ── Retire level as a write gate: #818 ReadOnlyLevel + ADR-0065 D3 (built-in registration refusal)
                       + #773 option (a) as ordinary registration
 S2  after S1 + (c)2-6 answered ── A + B + a1 + a5, one breaking descriptor/contract change
     parallel with S2 ── D5 relationships Mission (ADR-0027 d1, ADR-0036 L313, ADR-0045; #808 redirect or close),
                         landing in the same breaking minor if ready
 S3  after S2 ── Q8 upstream-revision notice (a8), generalising ADR-0050 d24's drift warning
 S4  after S2's contract is released ── Open Packs aligns (explicit overrides + versions; drops pack_level)
 Waits ── #773 digest ((c)7). Gaps 4 and 5 on demand. #826: a 4.0.0 target, no gate (a3)
```

| Step | Content | Depends on | Parallel with |
|---|---|---|---|
| S0a | Finish C as designed, plus the WP04 wording | WP plan (C `design.md:609-612`) | S0b, S0c |
| S0b | **#822 follow-up** folding D1–D9, Q1–Q8, A–C, a1, a5, a8, a3: rewrite §9 KD10–KD13 against the rulings, §10's phases and §11's "continue/redirect" rows. #516 reconsider (D6); #452 reframe (D9); #808 redirect or close (D5). Mark the "Until #358/#357" texts stale, to be retired in S2. List every record in conflict (the Root Dispatcher's list) with its target step. It must not restate C's design, only cite it | Nothing; docs only | S0a |
| S1 | Retire `ReadOnlyLevel` (SYN:55, "after C"). ADR-0065 D3 superseded; #773 option (a) becomes ordinary registration (WF research `:308-310`). Its Breaking fragment says #818's "changes only by replacing its files" no longer holds (SYN:73) | C merged: built-ins then get `registered`/`modified` honestly instead of a refusal | S0b |
| S2 | **A + B + a1 + a5 as one breaking change**, so the descriptor breaks once. It covers seven parts:<br>1. Delete `LayerMerge.levelWinners`, the level filter in `isDistribution`, `EffectiveReadService:1100-1102`, `GraphProjection:41`, and `LayerOverrideSide.level` (SYN:11, :27).<br>2. Retire `LEVEL_VIOLATION` (ADR-0048 d7).<br>3. Supersede ADR-0048 d5 ("parent_pack lineage only"), d10, and the 2026-11-18 single-settler amendment (replaced by a5); ADR-0053 d6; `resolution-model.md` L175/L241.<br>4. Change `overrides` to name target + authored-against version (a1), with `depends_on` gaining authored-against (Q8).<br>5. Drop "pack_level required with depends_on" (CH descriptor `:57`).<br>6. Refuse bare redefinitions (a1).<br>7. Make C29/C31's floor the union of every copy (B) and rewrite `PackRegistrationNotices`' floor text. | S1 (sequence ruled, WF rulings `:69`); (c)2–(c)6 answered | D5 Mission |
| S3 | Q8 notice: derive "selected revision newer than authored-against" and use C's `modified` on dependency closures | S2 (authored-against must exist) and C | S4 |
| S4 | Open Packs follows the model (charter model rule: Open Packs follows; core aligns via the generated client) | S2 released | S3 |

Why A+B+a1+a5 is one step: a1 changes the `overrides` shape that A's settlement reads, and a5 defines A's settler rule. Landing A first and a1 later would mean two breaking descriptor changes and a transitional same-id rule. Q5 (as bounded by answer 6, WF answers `:123-125`) disallows that transitional rule without demonstrated necessity.

## (c) Items needing the Architect or the Operator

| # | Item | Owner | Options | Recommendation |
|---|---|---|---|---|
| 1 | Extendable deactivation | **Charter**; no Architect needed | (i) Allow: ADR-0030 d1, the code, refused only for locked or required; (ii) Forbid: a code change, a behaviour regression; (iii) Refer to the Architect | **(i)**. WF already delegates it (`open-decisions.md:483-484`). C's gap 6 implements it. Fix the WP04 attribution and notify #123 |
| 2 | a1: "refused **or** surfaced", for bare same-id redefinition | Architect | (i) Refused: a compose refusal naming both holders, like an unsettled contest (a5); (ii) Surfaced: a new notice member, and the dependency's copy stays in force; (iii) Refused for new registrations, surfaced for existing packs | **(i)**. It is the same rule as a5's refusal, adds no new shape, and needs no transition (Q5). Open Packs has no shared ids (SYN:5), so nothing breaks there |
| 3 | Q8's "stable ID" | Architect | (i) ULID `pack_id`; (ii) kebab name; (iii) both, with the ULID canonical and the name as the qualifier | **(i)**. The descriptor already calls `pack_id` the "sole runtime identity", and `depends_on` and `overrides` already use it (CH descriptor `:5`, `:61-63`, `:98`). The name stays the `<name>::` display qualifier |
| 4 | Authored-against form: a version label or a revision digest | Charter design; Architect only if contested | (i) A PEP 440 label; (ii) a digest; (iii) the label, plus an optional digest later | **(i)**. Q8 says "declare the version" (WF handover `:508`); a digest belongs to #773 |
| 5 | Does dependency order decide preset precedence? | Architect | (i) Yes: A applies to presets, with unordered ones refused unless an `overrides` entry settles them; (ii) No: presets only feed B's floor union, with no precedence; (iii) Defer until a journey needs it | **(i), with (iii)'s timing for overrides.** Settling preset contests through `overrides` waits until a journey needs it (SYN:39-40). WF reads it this way (research `:1528-1531`) |
| 6 | Does B's union cover presets never applied? | Architect | (i) Only presets the established activation applied; (ii) every governing preset in the closure; (iii) every preset in the closure | **(i)**. Q4: availability is not adoption. Q3: protections are honoured "inside the adopted dependency closure and established selection" (WF knowledge page `:486-490`) |
| 7 | #773 proof of the upstream release | Architect (SYN:63) | (i) Keep waiting; (ii) the registration source carries the release's canonical revision, compared with C's canonical function and exposed as a separate member; (iii) post-4.0 | **(i) now, (ii) when needed.** Record in ADR-0093 that any proof is a separate member |
| 8 | Q8 notice mechanism (a8) | Charter; the Operator approves the design | (i) Derived on read (offering/activation): "upstream newer than authored-against", plus upstream `modified`; (ii) notices returned by the registration of a new upstream version, for affected dependents; (iii) an event or notification service | **(i)+(ii)**, mirroring C. (iii) is out: Q8 mandates no notification service (WF handover `:534`) |
| 9 | ADR-0022 D6 and `charter.md` core-compatibility (CH `charter.md:32`, `:112`, `:126`) against D1 ("A qualified released Charter RC may satisfy the present Core release journey"; consumers adopt via generated clients) | **Operator** | (i) Amend D6 and restate the clause: each release's contract is authoritative for that release, and a qualified RC suffices for Core 4.0.0; (ii) keep D6's 1.0.0-on-call and add a D1 pointer note only; (iii) leave as is until 1.0.0 | **(i)**. It is consistent with the charter's "replace outright" model rule; (ii) leaves two readers of one rule |
| 10 | #516 (D6), #452 (D9), #808 (D5) | Operator, via the #822 follow-up | Reconsider / reframe / redirect, or close | Fold them into S0b. #452 reframed to "ordinary registration and activation of project packs, with depends_on + explicit overrides" (D9 + a1) |
| 11 | #826 | None | Already answered: a 4.0.0 target, not a condition (a3) | Record it in the #822 follow-up |

**Limits.**
- This is one lens, from documents only; no code was run.
- The WF line numbers are at b56d065, and the C line numbers are from the coordinator worktree as found.
- I did not read the full #822 plan, only §9–§11.
