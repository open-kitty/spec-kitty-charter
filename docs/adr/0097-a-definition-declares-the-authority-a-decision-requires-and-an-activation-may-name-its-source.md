---
title: "ADR-0097: A definition declares the authority a decision requires, and an activation may name where its holders are found"
description: "Accepted 2026-12-25. A decision's authority is a kind, resolved only against an external source an activation may name; Charter holds no holder."
doc_status: active
updated: 2026-12-25T00:00:00Z
decision_status: Accepted, built 2026-12-25
decision_date: '2026-12-25'
type: ADR
kind: ADR
related:
  - adr/0032-steps-name-roles-and-profile-selection-order
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0054-guards-are-enforced-checks-implemented-by-executable-assets
  - adr/0078-agent-profile-selection-performer-and-effective-profile
  - adr/0088-a-charter-is-consulted-without-a-mission
  - adr/0089-the-mission-type-references-its-work-package-lifecycle
  - adr/0096-lifecycle-transitions-carry-actions-and-an-executor-may-provide-one
audience:
  - profile: pack-author
    guidance_text: Read this for how a definition states the kind of authority a decision requires, on a step and on a lifecycle edge.
  - profile: charter-service-contributor
    guidance_text: Read this before building authority on lifecycle edges, the activation's authority source and their place in the reads.
  - profile: core-maintainer
    guidance_text: Read this for what Charter serves for Core to check an actor's authority against, and what Charter leaves to Core and to the authority source.
---

# ADR-0097: A definition declares the authority a decision requires, and an activation may name where its holders are found

<!-- cspell:ignore authorised Authorised authorise Organisational organisational accountabilities fulfilment -- verbatim in the quoted directions and Wayfinder text -->

## Status

**Accepted**, 2026-12-25. Decider: the Operator, in the Custodian Lab dispatcher session's question dialog on
25 December 2026, relayed by the dispatcher: "Accept as drafted." The same dialog ruled the open questions (below):
open question 1, "Fixed: always the operator role"; open question 3, "On the activation"; open questions 2 and 4, "No
to both, for now". Built by the #864 Mission, for the next Charter release candidate.

- **Issue:** [#864](https://github.com/open-kitty/spec-kitty-charter/issues/864), commissioned by the Operator on 25 December 2026 ("#864 start now"),
  relayed by the Custodian Lab dispatcher.
- **Ruled:** the Operator chose its reading in this session's question dialog on 25 December 2026. The option chosen
  was "Kind + consumed source": "Charter declares the kind. An activation may also name an external authority source
  that Core consults; Charter serves the pointer and does not own or mediate the data."
- **Reviewed** before it was put to the Operator, by an opposed reviewer and a fidelity reviewer (in-session subagents).
  The opposed reviewer argued that roles already carry the kind on steps, and that the draft's first refusal rule
  breaks Keystone D7. Both points are taken (decisions 1 and 5).

### Amendment 2026-12-25: built

Decisions 1 to 3 are **built** by the applicable-authority Mission (`applicable-authority-01MAQ8MY`), and qualified
through the running service and the generated client (`kitty-specs/applicable-authority-01MAQ8MY/qualification/`).
Decision 5 is Core's. The build settles the following points the decisions left open.

- **The token's definition:** `lifecycle.schema.json`'s `RoleToken`. Packs schemas are self-contained, so it repeats
  the constraints of a mission type step's `role`; a test pins the two equal.
- **The served member:** `MissionLifecycleTransition.authority`, absent when the edge declares none, on every edge a
  `"*"` or list `from` expands to. The resolved read's `ETag` covers it.
- **The step:** a step's `role` is served by the step read (`MissionStep.role`), not by the mission type's step
  summaries. Nothing is added for steps.
- **The activation member:** `ActivationConfig.authoritySource` (`ActivationAuthoritySource`), `{uri}`.
  - The `uri` matches a scheme, a colon and no whitespace, and has at most 2048 characters. The pattern is used
    rather than `format: uri`, which the generator would bind to `java.net.URI`.
  - A malformed source is refused `422 activation_invalid` (`invalid_value` at `/authoritySource/uri`, or
    `unknown_member`). This is the refusal every invalid activation document gets; no new code.
  - A stored file whose `uri` breaks the form is refused on read.
  - Every write path keeps the member: a replace, a preset, a cascading deactivate and a dropped stale pin.
  - An activation that names none keeps its canonical bytes and revision.
- **No new refusal code** on either side: an invalid `authority` is the schema's `artifact_schema_error`.

## Context

The Operator's ruling of 23 December 2026, recorded on #864:

> The undertaking definition declares the authority required for a decision. The applicable governance arrangement
> establishes who may exercise that authority, including legitimate delegation. Core verifies admissibility and
> records the attributable decision. Neither a self-declared agent name nor an actor's human/LLM classification
> establishes authority.

The Operator's direction of 25 December 2026, relayed by the dispatcher:

- "Charter supplies the applicable authored undertaking and work-package lifecycle graphs, steps, transitions, guards,
  actions, completion conditions and applicable authority. It does not execute them."
- "Core ... applies established authority ... Authorised performers or explicitly authorised automated operations
  exercise the applicable decisions; Core must not infer authority from a step name, state, successful guard or
  possession of a capability."
- "Cancellation is available to an appropriately authorised operator throughout an active undertaking."
- "A guard evaluates the declared condition, not the actor's entitlement."
- "A declared land action invokes safe incorporation. Landing does not itself imply an authored lifecycle transition,
  universal terminal state, approval or fulfilment."

What is already decided (read before this record was drafted):

- **Charter names the kind of authority, never the holder.** Wayfinder, *Charter domain*, "What Charter owns, what it
  may say, and what it does not thereby own". It is Decided: the Architect confirmed the supplement of 14 December.
  - Charter "does not thereby own": "Organisational accountabilities and responsibility assignments", "Delegation of
    operational decision authority", "Operational decision routing or approval workflows", "Mission progression".
  - Its Excluded row: "Who holds a role or an authority, and what has been delegated to whom ... A rule may say that a
    restart 'needs supervisor approval'; it does not say who tonight's supervisor is."
  - Charter may be relied on for "Naming the *kind* of authority a rule requires, never the holder". Delegation
    information is "held outside Charter": "Do not assume Charter must mediate access to this information".
- **Playing a role is not holding an authority.** Wayfinder, *Organisational and accountability domain*, "Who answers, who decides, who
  acts". It is Decided, with five distinctions kept apart.
  - **Decision authority** is "Standing to decide a matter ... It is held, within limits, and may be delegated."
  - On role and holder: "Fulfilling a role does not by itself confer every decision right."
  - Under "Decision authority", the statements on labels are Decided (the disposition of 11 December): "Nothing but
    authority confers authority"; "a caller-supplied actor label does not establish decision authority".
  - The three answers to "who may decide?" (a holder, no one, not established) are a Candidate.
- **Charter does not assign or verify roles.** [ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/)
  decision 5: "Role assignment and authority verification stay outside Charter". In
  [ADR-0078](/adr/0078-agent-profile-selection-performer-and-effective-profile/), stating a profile "verifies no role".
- **Keystone D7** (agreed):
  - "Connection/discovery and credentials belong to consumer configuration. Charter owns activation identity, its
    service interface and semantics of established governance."
  - "A pointer locates a provider/activation; it does not intrinsically authorise a governance exemption."
  - Its table: "No provider established: Ordinary ungoverned operation." "Established provider unavailable: Report
    explicitly; never treat it as absence." "Operation requires unavailable input: Refuse that operation under current
    integration semantics." "Unrelated operation or recovery: Remain usable."
- **Independence is expressed through guards**, with evidence from the execution context, not as a performer field
  (the Operator's ruling, recorded on [#882](https://github.com/open-kitty/spec-kitty-charter/issues/882)).
- **No mandatory separation of duties** (Wayfinder, *Open decisions*, Decided 11 December).

What Charter carries today:

- A step names a role (`role`, an open token; absent means any role may act;
  [ADR-0032](/adr/0032-steps-name-roles-and-profile-selection-order/)). #864 reads it as the authority a decision step
  requires: "An undertaking definition can declare `role: operator` on a decision step, for example the research
  shape's authorize-publication."
- Roles select profiles (ADR-0078). `operator` is reserved there for a human-performed profile.
- A lifecycle transition carries guards and actions
  ([ADR-0096](/adr/0096-lifecycle-transitions-carry-actions-and-an-executor-may-provide-one/)). It has no step, no role
  and no authority. In Open Packs, who may cancel a work package is prose guidance: the commit for open-packs#505
  reads "The lifecycle records no provenance, so who may cancel is guidance".
- Nothing names where the holders of an authority are found.

The consumers this record is tested against:

| Consumer | What it needs | Today | With this record |
|---|---|---|---|
| research-inquiry's `challenge-findings` step (role `reviewer`), which moves a finding `challenged -> accepted` or `challenged -> rejected` | The challenge is concluded by someone with the authority to review; independence is checked. | The role is declared. Independence is expressible as a guard (`opposed-review-recorded`), but not checked: the published guard says it "cannot check that the reviewer is not the investigator: no published guard/1 input carries the performers" (#882). | The step's `reviewer` is the authority kind Core resolves against the source (decision 1). The two edges declare none; independence stays a guard (decision 4), still needing the performers in guard/1 `parameters` (#882). |
| `authorize-publication`, a research type's step with `role: operator` and transitions `approve -> end` and `revise -> synthesis` (the Open Packs research record `kitty-ops/research/c2-representative-definitions/`; no shipped pack holds it) | The decision to publish needs publication authority, resolved through "the applicable delegation" (its open question K2), not taken from the step's name. | The role is declared. Nothing names where the delegation is. | Both transitions require `operator`, resolved against the activation's authority source (decisions 1 and 3). |
| Authorized cancellation of a work package (the foundation lifecycle's `cancel` edge, from every active state) | Cancelling requires an authority, and Core knows which one. | The edge is unguarded and names no authority. | The edge declares `authority: operator` (decisions 2 and 6). |

## Decision

1. **A step's role is the authority kind its decisions require.** This is #864's reading and the Operator's ruling of
   23 December, with no new field.
   - When a step declares `role`, taking any of the step's transitions requires the authority that token names. That
     covers an explicit transition and the implicit move to the next step.
   - The token names a **kind**, resolved only against the authority source (decision 3). It is never resolved through
     profile selection, role pins or a profile's `performer`. Performing the step under a profile that has the role
     does not establish the authority: "Fulfilling a role does not by itself confer every decision right."
   - ADR-0078's reservation of `operator` for a human-performed profile governs profile selection only. Whether an
     authority's holder must be a person is the source's to say.
   - A step without `role` declares no authority.
2. **A lifecycle transition may declare the authority taking it requires.** The field is `authority: <role-token>`, on
   `lifecycle.schema.json`'s `Transition`, and takes the role pattern (so `generic` is refused, as for a step's
   `role`). It names a kind, resolved as decision 1 says.
   - A `"*"` or list `from` carries it onto every edge it expands to, as guards and actions are.
   - Absent means the edge declares no authority.
   - A step that moves a work package across an edge (`work_package_moves`) is under both: the step's authority, for
     the step, and the edge's, for the move. Neither replaces the other.
   - An action is taken under its transition's authority. No action kind carries its own.
3. **An activation may name its authority source.** `authoritySource: {uri}` is a member of the activation document
   (`ActivationConfig`).
   - It identifies the source of authority holders and their delegations that governs the activation's context: an
     organizational directory, a governance register, a file the project keeps. This is how this record reads the
     Operator's "consumed source", and the Operator confirmed it (open question 3, ruled; reworded at the landing of
     #891).
   - It is part of the activation's identity, which D7 gives Charter. How to reach the source, and with which
     credentials, stays consumer configuration (D7): the `uri` names the source and need not be how Core connects to
     it. It carries no secret.
   - Charter stores it, serves it in the activation reads (`getActivation`, `listActivations`), and includes it in the
     activation's revision and `ETag`. It does not fetch, resolve, check or mediate what it names. *Built 2026-12-25:
     served by `getActivation`; `listActivations`, whose entries carry no document member, does not serve it.*
   - Absent means the activation names no source. Delegation is the source's business: Charter declares no delegation
     shape.
4. **Guards are unchanged.** A guard evaluates the declared condition, not the actor's entitlement. Independence stays
   with guards and the evidence the executor passes them (#882's ruling). This record adds no performer constraint
   (`performer_must_differ_from_step` is not adopted) and no actor key to guard/1.
5. **What Core does with it follows Keystone D7.** This decision records what the declarations mean to the executor;
   Charter enforces none of it.
   - **No source named:** ordinary ungoverned operation. Core may take the transition, and records the decision as
     asserted by the actor, not verified.
   - **Source named and answering:** the actor who takes a transition that requires an authority must hold it under the
     source. When the actor does not, Core refuses the transition, and the decision is referred.
   - **Source named and unavailable:** reported explicitly, never treated as absence. Core refuses the transitions that
     require an authority. Unrelated operations remain usable.
   - In every case, Core must not infer the authority from a step name, a state, a guard that passed or a capability,
     and records who exercised the decision and under which authority. Charter records nothing about it.
6. **Cancellation of a work package** is an authored edge with its authority, such as
   `{from: [...], to: canceled, event: cancel, authority: operator}`. Charter adds no implicit edge.
   - With no source, cancellation stays available (decision 5).
   - That the foundation pack's lifecycle declares the authority on its `cancel` edge is Open Packs content, once the
     packs contract carries the field. It replaces the guidance of open-packs#505.
   - Cancelling the undertaking itself always requires the `operator` authority (open question 1, ruled).
7. **What does not change.**
   - Charter holds no holder, identity, delegation or approval route. ADR-0088 decision 5 stands.
   - Role pins and role locks (ADR-0030, ADR-0078) select profiles, not authority holders.
   - The service's bearer scopes (ADR-0087) govern calls to the service, not decisions inside an undertaking.
   - ADR-0089 decision 11 says the executor needs no source other than the charter for the definition. Holders are not
     part of the definition, so naming where they are found does not contradict it.

## Consequences

- **The three consumers become expressible:**
  - research-inquiry, with its independence still waiting on #882's performers in guard/1;
  - `authorize-publication`, with no change to its definition;
  - work-package cancellation, with one field on one edge.
- **The packs contract** gains `authority` on the lifecycle `Transition`: a minor, additive, with nothing refused that
  was accepted. Open Packs can use it after it moves its pin.
- **The charter contract:**
  - `MissionLifecycleTransition` gains `authority`, absent when the edge declares none. The resolved read's `ETag`
    covers it.
  - `ActivationConfig`, and so `getActivation`, gains `authoritySource`.
  - Response objects are closed, so this is a minor with `### Breaking` entries: a generated client regenerates.
  - The step's served `role` is unchanged; this record gives it a meaning, not a shape.
- **Core** can check against a declared kind and a named source. Without a source it behaves as today, and records an
  assertion rather than a verification.
- **No organizational service is commissioned.** The source may be a file the project keeps.
- **Wayfinder** records none of the Operator's 25 December direction yet. That record is Wayfinder's to make.

## Considered options

- **Roles and profiles already carry it; add nothing.** Taken for steps (decision 1). Rejected for lifecycle edges: a
  `cancel` edge has no step and no role, and a guard cannot carry an entitlement.
- **An `authority` field on step transitions too.** Rejected: the one step consumer, `authorize-publication`, already
  declares its authority with `role`, and a per-transition field left `revise` uncovered in the first draft. Open
  question 2 keeps it for a step whose decision needs an authority other than its role.
- **A refusal when no source is named.** Rejected: it contradicts D7's "No provider established: Ordinary ungoverned
  operation", and would switch off cancellation for every adopter without a source.
- **The pointer in Core's consumer configuration only.** Not chosen by the Operator, whose option names the activation.
  Decision 3 keeps connection and credentials there.
- **Holders and delegation recorded in Charter.** Rejected by the Operator's ruling. It would reverse the Decided
  Charter-domain boundary and ADR-0088 decision 5.
- **Dedicated violation codes** for a reserved authority token or a credential in the `uri`. Dropped: the role pattern
  already refuses `generic`, and no consumer needs the other.

## Open questions, ruled

The Operator ruled all four on 25 December 2026, in the dialog that accepted this record.

1. ~~**Cancelling the undertaking.**~~ **Ruled: "Fixed: always the operator role."** A mission type declares no
   cancellation authority, and no field is added. Cancelling an undertaking requires the `operator` authority, resolved
   against the activation's authority source as decision 1 resolves a kind. With no source named, decision 5's
   ordinary operation applies. This is a rule for Core, and Charter serves nothing for it.
2. ~~**A step decision needing another authority.**~~ **Ruled: "No ... for now."** A step decision needs only its
   role's authority (decision 1). Revisit on a real consumer need.
3. ~~**The pointer's place.**~~ **Ruled: "On the activation."** Decision 3 stands: an identifier on the activation,
   with connection and credentials in Core's configuration.
4. ~~**A mission type adding authority to a shared lifecycle's edges.**~~ **Ruled: "No ... for now."** No mission type
   or step enhancement adds an authority requirement. Revisit on a real consumer need.
