# #826 requirement kinds: grounding findings (read only)

**Op:** 01MAAN28H5XRKZT265JGE5KT96 (RC9, researcher-robbie, analyze), 20 Dec 2026.

**Sources read**
- Charter Mission branch `kitty/mission-requirement-kinds-01MAAC7F` at `e579991e6`: ADR-0092, design, spec, plan, tasks and the WP03/WP04 prompts. WP01's lane is not pushed, so I read the README "Requirement IDs" text from the design, not from what landed.
- Charter main: the Keystone note from #822, `docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md`.
- Open Packs main `7965ea64`, including `charter.lock.yaml`.
- Wayfinder main: ADR-0006/0007, INV-01/02, the Keystone × Clockwork handover (#119, merged), the 20 Dec rulings and the Clockwork answers.
- Wayfinder #117 (Keystone D1–D4, still open).
- Issues, from public pages. The `gh` API was not available for Charter, Open Packs or Core.

**Squad and independence**
- An opposed-lens subagent (the session's model, Opus) received the sources and the questions, but not my reading.
- An issue-sweep subagent (also Opus) worked the trackers.
- They share a model family and the same on-disk sources, so they were independent in context only, not in model.
- I re-checked the consequential claims myself: the `success-criterion` glossary text, WP04's restated grammar, open-packs#443's wording and the ADR-0007/0006 quotes.

## 1. Verdict

The Mission is well aligned with the intended architecture in what it decides: who holds the kinds and who interprets them. Its risks are in wording and in sequencing.

- **Ownership.** The kinds move out of Core's type-keyed `_kinds_for("research")` into the Mission Type definition. Charter establishes and serves them, and Core keeps interpretation. That matches:
  - ADR-0007 §1 ("operational interpretation, execution and coordination", lines 139 and 162);
  - ADR-0006 §1;
  - INV-01 and INV-02;
  - handover D8 ("must not infer undertaking semantics from hard-coded Mission Type … identifiers");
  - handover D1 ("correct Charter, not Core's duplicated representations").
- **Little is mandatory.** The field is optional, absent means none, there is no default set, Charter enforces only the prefix, and the change is additive on 0.x contracts. That answers most of handover §5's worry about "mandatory conformity".
- **§5 supports the core of it.** §5 lists "functional, quality and constraint distinctions" and "traceability and meaningful references" under *preserve*.
- **Keystone (#822, #117) does not treat requirement kinds.** No Wayfinder domain page owns requirement-ID meaning yet. That is a gap for the reconciliation, not an objection.

## 2. The sequencing discrepancy: contract availability versus consumer adoption

| | open-packs#443 (Operator-authored, 20 Dec) | ADR-0092 and design §9 |
|---|---|---|
| Status | "**Deferred: not a Core 4.0.0 prerequisite and no release commitment.**" For 4.0.0 the rule "stays keyed on `research`, stated as a known limitation" | Delivery order 1→2→3. "Target Core 4.0.0 without blocking it" |
| Open Packs declaring | Reopens when "Core's successor work on definition-driven execution picks it up, or a pack author needs custom requirement kinds" | Step 2, right after the Charter release |
| Absent field | "When the field is absent, the base four apply." | Absent means none, with no default (decision 3) |
| Shape | A flat prefix list `[FR, NFR, C, SC, DR, AR, QR]`, marked "Candidate shape (for discussion, not prescribed)" | Per-kind `{prefix, term, coverage}`. Research declares DR, AR and QR only |

The handover sides with #443 on adoption. D8 says assess the surviving Core machinery only after Saving Grace, says "do not presume … preservation of current Core", and calls itself "not a new 4.0.0 gate". Design §8 has Core adopting the declaration inside the incumbent `requirement_mapping`, `mission_finalize_validation`, `_substantive.py` and `runtime_bridge_guards`, aimed at 4.0.0. That is the incumbent machinery D8 asks not to entrench before the assessment.

**Reading** (mine, for the Operator to rule):
- **Contract availability** (step 1: packs contract `0.1.0-rc.4`, charter contract `0.2.0-rc.7`, service `rc.7`) is uncontroversial. It is #826's scope and can ship now.
- **Consumer adoption** splits in two:
  - *Open Packs declaring* (step 2) can follow the Charter release, but only once Open Packs bumps its pin. `charter.lock.yaml` pins `service-v0.1.0-rc.6`, and its schema pass and pack-doctor gate run that release over the closed schema, so a declaration made before the bump fails Open Packs' own CI. This is the mechanical form of ADR-0092's order risk.
  - *Core's flip* (step 3) should be framed as D8 successor work, not a 4.0.0 target. That matches #443.
- **Proposed change:** in ADR-0092 (Consequences, Delivery order) and design §1 and §9, replace "target Core 4.0.0" with "Core adopts in its definition-driven successor work (handover D8; open-packs#443). Not a 4.0.0 target." Decide whether Open Packs declares at step 2 or waits with #443. The Operator decides; the ADR text change is the Architect's.
- **#443's text needs updating** whichever way that goes. "Absent → base four" contradicts the accepted decision 3, and its shape is superseded. Proposed: edit the body to point to ADR-0092 and keep the deferral. I made no edit, as instructed.

## 3. Methodological entanglement (handover §5): what should change before WP03/WP04

Ranked by consequence. WP03 and WP04 are both `in_progress` (claimed 20 Dec), so this is late. Items 1–3 are wording or example changes; none reopens a ruled decision.

1. **WP04 states the "universal" grammar a second time** (WP04 T016 step 3: qualifier, prefix, digit width, suffix in the `requirement-id` glossary definition). That works against SC-003 ("stated in exactly one place") and embeds the §5-flagged grammar in content that Open Packs' foundation will inherit.
   - *Change:* define `requirement-id` by its purpose ("a stable reference to one requirement a Mission's specification declares") and point to the packs contract. Do not restate the grammar.
   - *Who:* the WP04 reviewer, under SC-003.
2. **The reconciliation flag is only in the ADR.** The packs README says the format is "the same for every kind and every mission type", and consumers read the README, not the ADR.
   - *Change:* one line in the README section: "Provisional: under review in the Keystone × Clockwork reconciliation (ADR-0092 decision 4 note)." That carries the Operator's "flag for reconciliation" to where it binds.
   - *Who:* the Operator, on wording. It is a WP01 or WP05 follow-up edit and touches no code.
3. **`success-criterion` encodes Core's checks in a definition.** The example glossary (`service/packs/src/testFixtures/.../spec-kitty-core.glossary.yaml:700`) names `finalize-tasks`, work packages and `unknown_spec_id`. WP04 leaves it as is, against its own rule, "what the kind is, not how Core checks it".
   - *Change:* rewrite it in the glossary's own terms.
   - *Who:* the WP04 reviewer.
4. **WP03 examples show only one methodology.** T013 shows `requirementKinds: []` only if an example type "is meant to" have none.
   - *Change:* make one charter-contract example `[]` or research DR/AR/QR unconditionally, so no single kind set reads as canonical.
   - *Who:* the WP03 reviewer.
5. **`gated` wording names a phase.** "Must map to planned work, or planning does not finalize" reintroduces a planning phase. ADR-0092 rejected `must_map_to_wp` for naming one mechanism, and D8 says decomposition is contextual. WP03 then fixes `coverage` as a closed enum on a required response member of generated clients.
   - *Change (recommended, small):* add to WP03's consumer note that the `coverage` value set may widen while the contract is 0.x, and that clients must refuse or skip an unknown value rather than crash.
   - *Not before WP03:* rewording `gated` itself is decision 2 text, so leave it to the reconciliation.
   - *Who:* the Operator for the note, the Architect for decision 2's wording.
6. **Record for the reconciliation, no change now.**
   - A kind *requires* an upper-case prefix, so a type that cites requirements another way cannot declare kinds at all.
   - The coverage values are "the three behaviours Core shows today" (design §1, research.md). §5's "the as-is is evidence, not the design authority" applies.
   - Wayfinder ruling J4 (12 Dec, `architect-rulings-2026-12-12-afternoon-sheet-and-e7-journeys.md:118`): "Investigate the requirement-kind use case before deciding its representation or retirement". The Mission's docs do not cite it. Design §2 and §8 effectively are that investigation, but the reconciliation should record it as answered.

**WP03 interaction to check:** charter#796. Generated clients fail validation on the MissionType read path because `getEffectiveArtifact` is shadowed by `getEffectiveMissionType`, and WP03 adds a required member to that same read. WP03's contract tests should exercise the generated client on that path, or note that #796 is still open.

## 4. Issue dispositions

| Item | State | Disposition |
|---|---|---|
| charter#826 | open | This Mission (WP01–WP05). Close on merge. |
| charter#164 | closed 20 Dec, not planned | Superseded by #826. Nothing owed. |
| open-packs#443 | open, deferred | Follow-up in Open Packs, gated on the pin bump and on the §2 ruling. Its body contradicts decision 3: update it to point to ADR-0092. |
| open-packs#412 | open | Keep separate (the research section rule, per ADR-0092 decision 8). It should not grow a second substantive-spec declaration. |
| open-packs#239 | open, P2 | Pair with #443. Its premise may be stale after core PR #5907: re-verify. |
| charter#796 | open, P2 | Keep separate; check it in WP03 (§3). |
| charter#821 | open | Keep separate (revision identity headers on the same reads; orthogonal). |
| charter#157 | open | Keep separate (a reason executable B is deferred). |
| charter#340 / core#2599 | closed 20 Dec / 19 Dec | Evidence for the B deferral only. ADR-0092 still cites #340 as a precondition: it should name core#8379, which absorbed it. |
| charter#342 | open, P3 | Fold into the Core-flip follow-up (grammar.py is a site it names). |
| core#5956 | open, P1 | The natural home of the Core flip. It is stale: blocked on the closed #164 and asks for executable kind handlers. Re-scope it to consume `requirement_kinds` as D8 successor work. No Core issue currently tracks the flip. |
| core#3481 | open, P2 | Fold into the flip: `_substantive.py` sees FR only, versus FR/NFR/C in requirement_mapping. |
| core#7958 | open, P2 | Keep separate. `coverage` is the natural input for its fix. |
| core#8379 | open, deferred | Keep separate (lifecycle execution). It is the D8 vehicle the flip should sit beside. |
| core#5065, #4221, #4906 | open | Keep separate (per-ref status; runtime guards; accept's software-dev triple, #412 territory). |
| charter#516 | open | Keep separate. Handover D6 says reconsider it; it does not touch kinds. |
| charter#452 | open | Keep separate. Handover D9 says reconsider it; it does not touch kinds. |
| charter#763 | open, P3 | Keep separate (a kind's term mints no edge). |
| charter#827 (PR, not read) | open | Bears on where the Core-flip follow-up is filed. |

Not read (seen in search lists only): charter#518, charter#827's body, and core#3519's close date.

## 5. Escalations for the Operator

1. **Is Core adoption a 4.0.0 target** (ADR-0092 and design) **or deferred successor work** (#443 and D8)? I recommend deferred successor work.
2. **Does Open Packs declare right after the Charter release, or wait with #443?**
3. **The README "provisional" line and the WP03 consumer note:** fine to add inside this Mission?
