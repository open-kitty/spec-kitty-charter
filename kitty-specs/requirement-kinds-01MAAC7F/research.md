# Research: requirement kinds declared by the Mission definition

Every decision below is settled by the approved design ([design.md](design.md); Operator, 2026-12-20). This file
records the evidence for each, in brief.

| Decision | Choice | Evidence |
|---|---|---|
| Carrier | A: a top-level `requirement_kinds` field | ADR-0050 d26, ADR-0053 d24. Templates and assets are opaque bytes (ADR-0040 d3; `Template.java`). Every Core reader works at mission level. |
| Executable B | Deferred | No asset runner (core #2599; core #8379, which absorbed charter #340), no trust decision (#157, wayfinder#106), no mission-type guard attachment (ADR-0089 unbuilt), no sandbox. ADR-0054 d7 fail-closed. ADR-0007 §1: checking a spec is Core's interpretation. |
| B as data | Not needed | A declared check would live on the referrer, so it is just more fields on A, and no consumer needs them. |
| C, a new kind | Not needed | Every per-kind behaviour reduces to prefix plus coverage. |
| Coverage values | `gated`, `reported`, `untracked` | Core today: FR / DR, AR, QR gate finalize (`mission_finalize_validation.py:81-83, :720`); SC is reported only; NFR and C are neither. |
| Absent | None, no default | Q2 (Operator). ADR-0089 d2 precedent. The schema's "never use a default". |
| Empty list | Refused | The `explicit_allowances` `minItems: 1` precedent: omit the field to declare none. |
| Term | A reference with no derived edge | ADR-0064 d11, the agent-profile precedent. Core does not read the URN. |
| Research kinds | DR, AR, QR only, all gated | Open Packs `research-spec-template.md`: Success Criteria are unnumbered, and there are no FR, NFR or C IDs. |
| ID format | Stated once in the packs README | Q4 (Operator). It is the same for every kind (Core `grammar.py`). |
| Release order | Service before the Open Packs declarations | The closed packs schema refuses an unknown field. Core's `mission_definition.py:294-308` ignores unknown keys. |
| Core adoption | Design §8 | Core 75477148. This includes retiring the dead `requirement_kinds.py` / `org_requirement_kinds.py` / `manifest_loader` seam, which has its own default. |

Squad: an architect lens on A, an implementer lens on A+B and an opposed lens, consolidated by the runner. Sources:
Charter, Core 75477148 (read only), Open Packs 7965ea64 and Wayfinder.

## Recorded for the Keystone × Clockwork reconciliation (no change now)

From the #826 research pass (Op 01MAAN28, 2026-12-20), relayed by the dispatcher:

- A kind requires an upper-case prefix (`^[A-Z]{1,8}$`), and the universal ID format is flagged under ADR-0092
  decision 4's note.
- The three `coverage` values mirror Core's current behaviours (finalize gating, the success-criteria report, neither).
  Rewording `gated` is decision 2 text and is left to the reconciliation.
- Wayfinder ruling J4 (2026-12-12, "investigate the requirement-kind use case") is effectively answered by design §2
  and §8.
- Timing (Operator, 2026-12-20): Core adopts in its 4.0 release work, after Saving Grace and not inside it.
- Open Packs declares only after bumping its `charter.lock` pin to the rc.7 service (plan, Delivery step 2).
