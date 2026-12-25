# #864 applicable authority: grounding (25 Dec 2026)

<!-- cspell:ignore authorised Authorised authorise Organisational organisational accountabilities fulfilment behavioural -- verbatim in quoted Wayfinder text and file names -->

Read only. Sources: Wayfinder at b45b2f2, Charter main 1f4775e9f, Open Packs main 15ca9fc. Decisive quotes were checked against the files.

## Already decided

1. **Charter names the kind of authority, never the holder.** Wayfinder `architecture/domain/charter-domain.md`, "What Charter owns ... and what it does not thereby own". This is **Decided**: the Architect confirmed the 14 Dec supplement.
   - Charter "does not thereby own": "Organisational accountabilities and responsibility assignments", "Delegation of operational decision authority", "Operational decision routing or approval workflows", "Mission progression".
   - Its Excluded row says: "Who holds a role or an authority, and what has been delegated to whom: the organisational domain. A rule may say that a restart 'needs supervisor approval'; it does not say who tonight's supervisor is."
   - Charter may be relied on for "Naming the *kind* of authority a rule requires, never the holder". It "may consume authoritative contextual information without owning the source of organisational authority".
   - Delegation information is "held outside Charter". "Do not assume Charter must mediate access to this information."
2. **Charter ADR-0088 decision 5** (Accepted): "Roles inform; Charter does not assign or verify ... Role assignment and authority verification stay outside Charter." The same holds in ADR-0078: stating a profile "verifies no role".
3. **Labels confer nothing.** Wayfinder `organisational-domain.md`, "Decision authority" (the statements on labels are Decided, 11 Dec; the three answers are a Candidate):
   - "Nothing but authority confers authority. Technical permission, competency, assignment and operational autonomy do not"; "a caller-supplied actor label does not establish decision authority"; "A record is not a grant."
   - "who may decide?" has three answers: a holder, no one, or not established. "Not established" may not be answered by proceeding.
4. **The organisational domain is recognized but not commissioned** (14 Dec): "does not commission a new service". "Do not allocate an unrelated responsibility to an existing service merely because the intended independent capability is not yet implemented."
5. **Independence goes through guards.** The Operator's ruling, recorded on #882: "independence is expressed through guards, with evidence from the execution context, not as a performer field". The charter document says independence "is a characteristic of an assessment and its relationship to the work, not of the reviewer".
6. **No mandatory separation of duties.** Wayfinder `plans/open-decisions.md`, Decided 11 Dec: authority to assess and authority to accept are distinguished and may rest with one actor.
7. **Overrides are authorised decisions** (Wayfinder ADR-0008, Proposed): "A Boolean force flag is not, in itself, evidence of authority."

## What Charter already carries

- A step `role` token (open vocabulary; absent means any role may act). `operator` is reserved for human-performed profiles and never falls back.
- Profiles with a primary role, alt-roles and a `performer` (agent or human).
- `role_pins` in policy (tighten-only). Role locks are reserved but have no shape.
- Selection reads that turn a role into profiles (`selectAgentProfile`, `selectAgentProfileForStep`).
- Guards on transitions, with executor-supplied `parameters` (guard/1).

A profile is a behavioural identity, not an actor. Nothing binds a person or principal to a role.

## What it cannot say today

- The authority a **transition** requires. Transitions carry `guard` and `on_transition`, and no role. This covers a decision transition such as approve or revise, a `cancel` edge, and an action such as `land`.
- In Open Packs, who may cancel is guidance only. The commit for #505 says: "The lifecycle records no provenance, so who may cancel is guidance."
- Who holds a role, and delegation. Under item 1, this stays outside Charter.

## Consumers

- **research-inquiry challenge (#882):**
  - The step role is `reviewer`; that is expressible today.
  - Opposed independence belongs to guards by ruling (`opposed-review-recorded`, with the executor's evidence in `parameters`).
  - Nothing new is needed in Charter beyond the authority-kind question for the decision transitions.
- **authorise-publication** (the Open Packs research record `kitty-ops/research/c2-representative-definitions/`; not shipped, and not found as "Crossroads II" anywhere):
  - Step `role: operator`, with transitions `approve -> end` and `revise -> synthesis`.
  - Its open question K2: "Does Core resolve and enforce the step's role through the applicable delegation?"
  - The kind of authority sits on the step today, but not on the decision.
- **authorised cancellation:**
  - A `cancel` edge from every non-terminal state, unguarded, with no authority kind.
  - That is the clearest gap Charter can fill within its boundary.

## The conflict to rule on

The commission asks for "how a governance arrangement establishes who holds it, including delegation". Wayfinder's Decided boundary puts holders and delegation outside Charter, in an organisational domain that is not commissioned. The Operator's direction says "Charter supplies ... applicable authority". Read as the *kind* of authority required, it agrees with the boundary. Read as the *holders*, it reverses a Decided Architect boundary.

## The ruling and the review

- **The Operator's ruling** (question dialog, 25 Dec): "Kind + consumed source". Charter declares the kind. An activation may name an external authority source that Core consults; Charter serves the pointer and does not own or mediate the data.
- **Opposed review of the first draft:**
  - A step's `role` already declares the kind. This is #864's own reading and the Operator's 23 Dec ruling, so the draft dropped `authority` on step transitions.
  - A refusal when no source is named contradicts Keystone D7 ("No provider established: Ordinary ungoverned operation"), so it was dropped.
  - The pointer must not become a discovery path; connection and credentials stay in consumer configuration.
- **Fidelity review of the first draft:**
  - The research-inquiry row overstated today's independence check (the guard cannot see the performers, #882).
  - The research record is in Open Packs, not Charter.
  - Status labels and the contract consequence (Breaking, closed responses) were corrected.

Both reviews are folded into ADR-0097 as Proposed.
