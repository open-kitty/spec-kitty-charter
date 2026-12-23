---
title: "Operation Keystone: Charter architectural coherence, 2026-12-20"
description: Whether Charter's implementation, contracts, undertakings and plans realize its intended responsibilities, with discrepancies, open decisions and a sequence.
doc_status: draft
updated: 2026-12-22T00:00:00Z
type: Plan
kind: Planning
related:
  - plans/roadmap
  - plans/open-questions
  - architecture/offering-and-activation
  - architecture/logical-model
audience:
  - profile: governance-lead
    guidance_text: Read the short answer, the open decisions (section 9) and the undertakings table (section 11). Nothing here is decided.
  - profile: charter-service-contributor
    guidance_text: Read the discrepancies (section 7) before you pick up any of the issues they name; most fold into work that already exists.
  - profile: core-maintainer
    guidance_text: Read the boundary (section 6) and the two pieces of knowledge no contract owns (K13).
---

# Operation Keystone: Charter architectural coherence, 2026-12-20

<!-- cspell:ignore organisational authorised behaviour -- verbatim quotations of Wayfinder, which is written in British English -->
<!-- cspell:ignore writability acyclicity -- terms of the model under discussion -->

*Research for discussion, not a decision.* Commissioned by the Operator, who is also the Architect, through the
Cloud Kitty Root Dispatcher. Run as Spec Kitty Op `01MA9D5C6J4GJKEXF6NQ03F984` (architect-alphonso), read-only.
Nothing in this page is accepted, and it marks nothing Accepted or active. It authorizes no implementation.

**Pinned revisions.** Charter `2a2fba2` (main). Wayfinder `01ab24c` (main), plus unmerged branches named where cited.
Open Packs `5374705` (main). Core (spec-kitty) `0a610f50` (main), plus pull-request heads #8334 `f868ca5d` and #8373
`393ee3c9`. Released artifacts: `contract-charter-v0.2.0-rc.6`, `service-v0.1.0-rc.6`, Open Packs `v0.2.1`, each checked
against its published digest.

**Labels.** Each claim says which of these it rests on:

| Label | Meaning |
|---|---|
| CURRENT | Source on a main branch at the pinned revision |
| RELEASE | A published release artifact, run or inspected |
| PROSPECTIVE | Open issues, branches, pull requests, plans |
| Decided | A recorded Architect decision or direction (in Wayfinder), or an accepted ADR |
| Candidate | A recorded proposed reading, not a decision |
| Interpretation | This assessment's reading |
| Relayed | A record that reached its repository second-hand and is not confirmed first-hand |

## 1. Short answer

**The intended architecture and Charter's accepted records are largely coherent. The gaps are concentrated in one
domain responsibility (establishment), one contract seam (addressing and compatibility), and a backlog of plans and
issues written before the December rulings.** Charter is not becoming a second Core: Wayfinder's own leakage review
found nothing in Charter "that executes, tracks, verifies or records operational work"
(`wayfinder@01ab24c:docs/plans/open-decisions.md`, "Responsibility leakage into Charter"), and this assessment agrees.

- **Consultation, authority and definitions are realized well.** These are consulting without a Mission (ADR-0088), the
  service as the authoritative record of what is in force (ADR-0084), definitions identified by revision (ADR-0089), and
  skills that describe their invocation without running it (ADR-0091). The released rc.6 service registers, activates and
  consults on the documented journey with one exception (below). Its round-trip validation is not vacuous.
- **Establishment is under-modelled.** What Wayfinder keeps apart as *selected*, *established* and *in force* is one
  `select` act in Charter. A pack author's governing preset puts items in force for every adopter whose closure holds the
  pack, where Wayfinder places force with the adopter. An activation names no context, so the service cannot say which
  activation governs a project.
- **The contract has an addressing defect and keeps its compatibility rules outside itself.** Twelve route collisions
  are in the released contract (#796). The released Python client fails on one of them and decodes another into the wrong
  shape. What the contract promises about openness and refusal statuses lives in generator flags and a vendor extension
  that generated clients cannot see, and the two clients already disagree.
- **Built-in packs cannot be registered (ADR-0065 D3).** This leaves the Architect's B5 unrealized. "Read-only" is
  enforced on whole-pack writes but not on per-artifact writes and removals. Both are known (#773, Forward Bearings H3).
- **The real duplication of governance knowledge is in Core, not in Charter.** Core's main still carries a 77,154-line
  local governance engine and cannot ask Charter at all. Both are being removed by work already in flight (Saving Grace;
  #8334 and #8373), which this Op does not touch.
- **Inside the service, domain knowledge is copied rather than missing.** The kind taxonomy has about eight
  representations, relationship slot identity five, and the built-in level guard three. Three per-kind registration
  services are copies of each other. This is compensatory complexity, best folded into existing work (#636, #808, #773),
  not a new undertaking.

The single decision that most limits coherence is still open in Wayfinder: **whether the Charter service's published
contract is the intended contract Core adapts to** (`open-decisions.md`, "The contracts Core adapts to", "Decision
required"). Until it is ruled, contract settlement has no fixed target, and ADR-0004's obligation can be read two ways.

**No discrepancy found here calls for a new service, a new validation layer, a new governance mechanism or a new
4.0.0 gate.** Most need an Architect ruling, a contract change on the 0.x line, or a fold into an existing issue.

## 2. Method and its limits

- **Orientation** followed open-packs `orient-on-entering-work` (front-door/orientation-procedures, `62f302f`).
- **Squad.** A profile-loaded research squad (`procedure:adversarial-squad-deployment`, ad-hoc decision point-cut) of
  seven lenses, each self-loaded from its profile under RC9 4.0.0rc9:

  | Lens | Profile |
  |---|---|
  | Domain semantics | architect-alphonso |
  | Internal data model | java-jenny |
  | REST contract and clients | paula-patterns |
  | Open Packs journeys on released artifacts | researcher-robbie |
  | Core integration and independent consumption | python-pedro |
  | Integrity and sequencing | planner-priti |
  | Opposed: necessity of mechanisms and of the proposed direction | randy-reducer |

  The opposed lens was told of the reducer's bias toward consolidation and asked first whether a path should exist at all.
- **First-hand checks.** The orchestrating session checked the load-bearing claims at source before using them. These are
  marked ✓ in section 7. Among them:
  - the 12 collisions in the released openapi;
  - the released Python wheel's behavior on the colliding and YAML reads;
  - the missing level guard in the per-artifact write and removal services;
  - the absent one-per-pair rule in `GraphRules`;
  - Core #8373's calls;
  - the 409 refusal on registering foundation, from the journey log;
  - the 20 December disposition's text.
- **Limitations.**
  - All lenses ran on the same model family and were briefed by this session with one shared brief that named the
    question, the sources and the constraints, but no draft conclusions. Each worked from its own profile and
    returned before the synthesis was written. The relayed disposition of 20 December (§9) holds that a shared model
    family and commissioning session "do not by themselves establish" non-independence. The shared brief still frames
    every lens alike, so agreement between lenses is weaker evidence than agreement between unrelated reviewers.
  - After the synthesis, one further reviewer (reviewer-renata) checked 34 quotations against their sources, the
    standing labels and the constraints. Its findings are folded in.
  - `spec-kitty charter context` loaded only in bootstrap form in this checkout, because packs `internal` and `qa` named
    in `.kittify/config.yaml` are not on disk. Each lens worked from the directive list and the on-disk `charter.md`.
  - No live Core-to-Charter run was made; Core's pull-request behavior was read, not run.
  - The Java client was inspected, not executed.
  - Windows and macOS journeys were not run.
  - The GitHub API was available for the Charter repository only. Cross-repository facts come from git reads.

## 3. Charter's intended purpose and capability boundaries

From Wayfinder. Standing is given for each statement.

**Purpose (Decided).** "A Charter is an established way of working pertaining to a particular organisational or
operational context, made available as governance and guidance to actors undertaking work within that context."
Charter is "an independently useful intellectual library and a means of representing, establishing, deterministically
resolving and retrieving governance" (`wayfinder@01ab24c:docs/architecture/domain/charter-domain.md`, after the
directions of 14 December 2026).

**Six things kept apart (Decided).** Charter's are the first four: intellectual material, intellectual provision,
governance establishment and contextual consultation. The other two, operational application and historical evidence,
are not Charter's. "Registration and availability of intellectual material do not automatically establish normative
standing."

**Five standings (Decided, closeout Q9).** Available, selected, established, in force, applicable. "These distinctions
do not prescribe five lifecycle states or a particular storage model." Wayfinder's own reading of Q9 adds: "A selection
that nobody entitled has established is a proposal" (`charter-domain.md`, "Offering, selection and activation"; not in
the closeout record itself).

**Charter's own duties (Decided).** Access control, authority to establish or modify its records, information
integrity, deterministic resolution, intelligibility of returned governance, revision history.

**What Charter "must not become" (Decided).** "a universal organisational authority service", "an intelligent
governance decision engine", "a mandatory execution coordinator", "a universal governance and organisational context
aggregator". It "does not enforce how consuming actors use that governance". "Serving an enforcement expectation is not
the same responsibility as executing enforcement."

**Provisioning (Decided, disposition and answers of 19 December 2026).**

- Charter is responsible for "accepting, validating, registering and establishing governance".
- B5: the standard installation journey acquires and registers the foundation pack. Charter must also be able to run with
  other offerings or an empty catalogue.
- A2: "Successful Charter integration is a release gate for Core 4.0.0". Provisioning automation, service lifecycle
  management and an installer are not.

**Relayed, 20 December 2026** (`docs/context/architect-disposition-2026-12-20-forward-bearings.md`, a relayed source
record; read first on Wayfinder branch `research/operation-forward-bearings` `e11285a` and since merged to Wayfinder
`main`, `6a0f91b`):

- "A pinned, published Charter release candidate is acceptable for qualifying Core 4.0.0."
- "Foundation-pack provisioning automation is not a release prerequisite. A documented, qualified manual registration
  journey is sufficient."
- It commissions two Charter items: "protect read-only built-in packs against unintended modification" and "correct and
  qualify its installation guidance".
- On the interview: "Open Packs is a candidate home for reusable authored guidance; Charter retains deterministic
  establishment responsibilities."

**Authority and contracts (Decided).**

- "The Charter service is authoritative"; a local copy never competes.
- Charter publishes an intended, governed contract and Core adapts to it (Wayfinder ADR-0004).
- "A component owns its technical contract. A domain responsibility owns the semantic meaning" (Wayfinder ADR-0006).
- **Open:** whether the existing service's contract *is* that contract.

**Capability boundary (Interpretation, summarizing the above).**

| In Charter | Not in Charter |
|---|---|
| Hold and offer material; accept, validate, register packs | Author pack content (Open Packs) |
| Record establishment by an authorized party, and what is in force | Decide who is entitled (organizational domain) |
| Resolve deterministically what applies, with force, source and revision | Apply, verify or enforce it (consumer, external controls) |
| Hold recipes and lifecycle definitions | Advance a lifecycle, decide a transition (operational coordination) |
| Keep what applied earlier reconstructible | Record what occurred (Events, operational history) |
| Describe a skill's invocation, a guard, a model recommendation | Run, evaluate or choose them (consumer) |

## 4. Reconciled conceptual model

Wayfinder's concepts, mapped to Charter's realization. Wayfinder says its model "is not a data model". The mapping is
this assessment's (Interpretation); each Charter element cites the ADR that decided it.

```mermaid
flowchart TB
    subgraph WF["Wayfinder concepts (Decided unless marked)"]
        IM["Intellectual material"]
        AV["Available: offered, discoverable"]
        SEL["Selected: chosen for an arrangement<br/>(a proposal until established)"]
        EST["Established: an authorized decision<br/>gives standing in a context"]
        INF["In force: presently governs the context"]
        APP["Applicable: pertains to this work"]
        CTX["Context: organization, project, narrower<br/>(narrower contexts: left to solution design)"]
    end
    subgraph CH["Charter realization (accepted Charter ADRs)"]
        PK["Pack and its artifacts by kind<br/>ADR-0037, 0040, 0077"]
        REG["Registered offering<br/>whole-pack registration ADR-0065<br/>(built-in level refused: D3)"]
        GP["Governing preset: must-have items<br/>bind every closure holding the pack<br/>descriptors.md"]
        ACT["Activation document<br/>packs, selected, deactivated, environment<br/>ADR-0020, 0076, 0084"]
        SELOP["select / deactivate<br/>(takes effect at once)"]
        CONS["Consultation context<br/>applicable / inapplicable / undetermined<br/>ADR-0088"]
        AC["Mission-keyed action context<br/>ADR-0018"]
    end
    IM --> PK
    PK --> AV
    AV -.-> REG
    SEL -.->|"no separate representation"| SELOP
    EST -.->|"realized by the same act"| SELOP
    INF -.-> ACT
    GP -->|"puts items in force without<br/>an adopter's act"| INF
    APP -.-> CONS
    APP -.-> AC
    CTX -.->|"not bound: ActivationId is opaque"| ACT
    SELOP --> ACT

    classDef gap stroke:#b33,stroke-width:2px
    class GP,SELOP,AC gap
```

*Solid arrows: a direct realization. Dashed arrows: a correspondence that is partial or implicit. Red-outlined
elements are where the realization departs from the intended model (K1, K7, K8).*

What fits, and what departs:

| Wayfinder concept | Charter realization | Fit |
|---|---|---|
| Available | `GET /offering`, registered and placed packs | Fits. An empty catalogue serves nothing (B5's empty-catalogue clause holds) |
| Selected | Not represented apart from being in force; Core's interview holds selections before establishment | Departs (K8). Wayfinder leaves storage open, but its reading that an unestablished selection "is a proposal" has nowhere to live |
| Established | `selectActivationArtifact` under scope A3, `activation:modify`; ADR-0087 names A2 "composition and establishment" | Ambiguous (K8). Two authorities both read as establishing |
| In force | The activation document, plus a governing preset's must-have floor derived from pack closure | Partly departs (K1). The floor is set by the publisher, not the adopter |
| Applicable | Consultation context with three-way applicability, `notListed`, `unadoptedRequirements` | Fits well. Preserve |
| Context | `ActivationId`, opaque, with no binding to a project or organization | Open (K8). Wayfinder: "each project must have an unambiguous authoritative governance provider" |
| Mission Type as advisory recipe | Mission types, steps and lifecycles as declared definitions (ADR-0050, 0089) | Fits. Charter "does not run a machine" |
| Relationship (intellectual) | Graph documents, one structural relationship per unordered pair (ADR-0027) | Representation rule, not a domain invariant (K9). Wayfinder's vocabulary of intellectual relationships is open |

## 5. Collaboration: intended and realized

```mermaid
flowchart LR
    subgraph Intended["Intended (Wayfinder ADR-0004, 0006, 0007; 0011 Proposed)"]
        OPi["Open Packs<br/>authors and releases packs"] -->|"registers (B5)"| CHi["Charter<br/>offering, establishment,<br/>consultation"]
        CHi -->|"published contract + generated clients"| COi["Core<br/>executes work, consumes<br/>established governance"]
        CHi -->|"same contract"| OTi["Other consumers<br/>MCP, portals, people"]
        COi -->|"records occurrences"| EVi["Events"]
        COi --> PFi["Performers"]
    end
```

```mermaid
flowchart LR
    subgraph Realized["Realized, CURRENT and RELEASE, with PROSPECTIVE marked"]
        OPr["Open Packs v0.2.1"] -->|"org/project packs: registered<br/>built-in level (foundation): placed as files only"| CHr["Charter service rc.6"]
        OPr -->|"pinned subtree, packs/built-in.source.yaml"| CORE_LOCAL["Core main: src/charter<br/>77k lines, local engine"]
        CORE_LOCAL --> COr["Core main 0a610f50<br/>provider: CHARTER_CLIENT_MISSING"]
        CHr -.->|"PROSPECTIVE #8334/#8373: rc.6 Python client,<br/>6 operations, ids only, no include=body"| COr
        CHr -->|"curl only; no published consumer guide"| OTr["Other consumers"]
        COr --> EVr["Events 12.x (library)"]
    end
```

**The boundary reads as follows** (CURRENT, with PROSPECTIVE noted):

- **On Core's main.** Core still holds a second governance authority (`src/charter`, 248 modules). It cannot consult
  Charter: ✓ `core@0a610f50:src/specify_cli/core/governance_provider.py::_ask`, "Core carries no Charter client yet".
- **Saving Grace and #8334/#8373 (PROSPECTIVE) close this.** Saving Grace's lane deletes the local engine. ✓ The provider
  in #8373 checks the contract version first, fails closed with distinct outcomes, and calls only these operations:
  - `getServiceInfo`;
  - `getEffectiveActionContext`;
  - `getEffectiveConsultationContext`;
  - `listEffectiveArtifacts`;
  - `getEffectiveMissionType/Step/Skeleton`.

  It never calls the shadowed generic read, so pinning rc.6 is safe for Core.
- **What another consumer would need beyond the contract.**
  - To read governance:
    - its activation id, endpoint and token;
    - to avoid the #796 trap;
    - that inapplicable items stay in force;
    - how to obtain a running service with a registered pack.
  - To execute Missions as Core does: unpublished Core conventions.
    - Step ids imply work packages, lanes and the commit gate. In Saving Grace's lane-a, `code_producing` is inferred from
      a step named `implement`. `code_producing` appears in neither Charter nor Open Packs.
    - The workspace pointer `.kittify/charter/charter-service.json` and its unavailability key.

## 6. How the internal model aligns with the external contract

- **Domain over transport holds** (CURRENT). ArchUnit `TRANSPORT_STAYS_IN_ADAPTER` keeps generated DTOs in the adapter
  (ADR-0004, ADR-0006 of Charter). The domain is nevertheless *shaped* by the contract: records are named and ordered
  after contract schemas, and the slice rule makes the activations slice copy kernel identities (`NodeRef`, `ArtifactRef`)
  through a 1,010-line `ClosureViewSession`. This is a cost, not a defect.
- **Tags follow the service's modules, not the responsibilities** (CURRENT, RELEASE). The contract's tag text says a
  tag exists "so that the :artifacts-edge module implements it". The 26 generated API classes therefore follow
  `artifacts-edge`, `missions-edge`, `profiles-edge` and `routing-edge`. Per-artifact writes exist for four kinds only
  (directive, styleguide, paradigm, toolguide). These are the kinds the service grew first.
- **Two addressing models share one URI space** (RELEASE, ✓). ADR-0074 gives "a kind … a literal path only where its
  body needs one", beside a generic `{kind}` read. The literal routes shadow the generic one for six kinds in two scopes
  (K4). Hypermedia links (`_links`, 451 occurrences) are the accepted consumer contract (ADR-0007), while generated clients
  build every URL from templates (ADR-0021). The collision is what that mismatch costs.
- **One aggregate root, with the graph outside it** (CURRENT). `Pack` is the root (ADR-0037). The graph documents are the
  only source of relationships (ADR-0064) and sit outside the root. Relationship invariants are therefore checked in
  application services, by several copies (K10), and some not at all (K9).
- **The activation document is canonical and hashed** (CURRENT). Revision is the sha256 of the JCS form, and the
  contract carries `revision`, `governanceFingerprint` and `ETag` on effective reads. Internal and external agree here.

## 7. Discrepancies

Classification: missing capability, ambiguous decision, incompatible contract, implementation defect, misplaced
responsibility. Severity is this assessment's, after adjudicating the lenses. "4.0.0 path" refers to the Architect's A2
and the relayed 20 December disposition.

### Establishment and the domain model

**K1. A publisher's governing preset puts items in force for every adopter** — misplaced responsibility (HIGH for
coherence; not on the 4.0.0 path).

- ✓ `charter@2a2fba2:docs/architecture/descriptors.md`: "its must-have items are the required floor of every project
  whose closure holds the pack".
- `required_*` is "Derived from the packs. Never stored in the document" (`offering-and-activation.md`).
- Live case: `open-packs@5374705:packs/internal/presets/base.yaml` has 18 `must_have: true` lines.
- The rc.6 verification of #804 recorded that, with nothing selected, `internal` "puts 19 must-have items in force"
  (Charter branch `ops/804-verify-rc6`). `base.yaml` is the only preset in `internal` with must-have items. The
  difference between its 18 lines and the 19 items in force was not traced.
- Wayfinder: "Publisher authority must not be conflated with adopter authority" (Decided,
  `architect-rulings-2026-12-12-afternoon-sheet-and-e7-journeys.md` J4).
- The root is that organization-level establishment has no representation except as pack content. Charter's pack
  levels do carry a decided rule, that a project cannot silently relax an organizational obligation: the preset floor
  and cross-level precedence. The open question is who authors the floor, not whether a floor exists. *(Corrected
  2026-12-20: an earlier draft cited ADR-0012 and ADR-0063 here; those define mutability levels, not pack levels. See
  K19.)*
- **Disposition:** decision D2. Meanwhile, consultation answers should say where a floor comes from; #782 is close to
  this.

**K8. "Select" is establishment; there is no proposal state and no context binding** — ambiguous decision (MEDIUM).

- A3 `activation:modify` runs `selectActivationArtifact`, which puts an item in force at once.
- ADR-0087 calls A2 "composition and establishment".
- `ActivationId` is opaque and may be client-chosen, and nothing binds an activation to a project.
- Wayfinder leaves storage to solution design, but decides that each project has one unambiguous authoritative provider.
  The Charter glossary states "One active charter per project", a cardinality Wayfinder keeps open (DA-22).
- **Disposition:** decision D2. Map Charter's terms onto the five standings in Charter's glossary, which has no
  "Established" entry. ADR-0088 D4 already does this for `ArtifactStanding`.

**K9. One structural relationship per pair is stated but not refused, and its basis is in question** — ambiguous
decision, then implementation defect (MEDIUM).

- ADR-0027 D1 states the rule. D2 leaves enforcement to upstream normalization in Open Packs (#808).
- ✓ `GraphRules.RULES` has `UNBOUND`, `ENDPOINT_NOT_ALLOWED`, `TENSION_CONSISTENCY` and `ANTI_PATTERN_WITHOUT_FILE`,
  and no cardinality rule.
- A duplicate tension *is* refused (`RelationshipRegistrationService.refuseSecondTension`).
- The served taxonomy still describes relationships as "at most one per pair".
- Charter's own relationship-cardinality Op found the rule's semantic warrant "refuted on the day it was adopted". It
  proposed one structural relationship per *direction*, with named acyclicity rules (branch
  `op/relationship-cardinality-investigation`, Op `01MA6DP2`, PROPOSED).
- It is a representation rule under Wayfinder ADR-0006, not a domain invariant. Wayfinder's concern is only that distinct
  statements "must not collapse into one graph-edge semantic".
- **Disposition:** decision D5 first. Then Charter refuses its own rule at load, in pack-check and at registration, and
  Open Packs consumes that instead of its own drifted Python check.
- **Lens divergence.** The data-model lens rated K9 HIGH, as a published invariant that is not refused. The domain lens
  rated it MEDIUM, pending the ruling. Adjudicated as MEDIUM: enforcing a rule that may be replaced would be wasted work.

### Provision and registration

**K2. Pack level decides registrability, so B5 is not realized** — ambiguous decision (HIGH for coherence; 4.0.0
bearing open).

- ✓ `PackRegistrationService.java:430` refuses with "A built-in pack is read-only; only org and project packs are
  registered."
- ✓ On rc.6, registering foundation returned a job in state `refused` with 409 `registration_conflict` (journey log).
- The only route for a built-in pack is placing files in the store. Closeout Q5 rules out that second provisioning path.
- ADR-0065 gives no rationale of its own for D3. It inherits "built-in" from Core's model, where the pack ships inside
  the tool. Charter embeds no governance: its jar holds no pack.
- Options are recorded in branch `ops/adr-0065-d3-review` (Op `01MA89ES`). The minimum, option 1, separates level from
  writability: a built-in-level pack registers whole, is never written piecemeal, and can be uninstalled under the
  dependents check.
- **Disposition:** decision D3.

**K3. "Read-only" is not enforced on per-artifact writes and removals** — implementation defect (MEDIUM; commissioned).

- ✓ `DirectiveRegistrationService` and `ArtifactRemovalService` make no level check. The whole-pack, uninstall and
  summary paths each check it inline: three copies.
- `docs/guides/compose-packs.md` overstates the protection.
- The 20 December disposition (§8, relayed) commissions this fix.
- **Disposition:** fix once, at the shared write seam. Do not add a fourth inline copy.
- **Since 20 December** (relayed; Keystone disposition D3, "A pack is a pack", recorded in Wayfinder PR #117 as "Agreed
  architectural direction; repository reconciliation pending"). This assessment's earlier disposition, "the fix should
  not wait for D3: under either option, piecemeal writes to a built-in-level pack stay refused", is overtaken. D3 rules
  that the built-in, organizational and personal designations "must not intrinsically determine" mutability or
  registration behavior. So a guard keyed on the pack level is not the direction.
  - The guarantee to keep is narrower. Ordinary consumers already cannot write any pack, because every pack write takes
    `offering:publish` (ADR-0087), and D3 allows that "An authorised provisioning operation may legitimately install,
    replace or retire a pack".
  - What remains is the fidelity of a released pack: what is served under a pack id and version is what was registered
    for it. The D1–D4 research (Wayfinder PR #117, §8, G2) frames it so.
  - The commissioned guard landed as PR #818 (merged 2026-12-20, `0ee331c33`), keyed on the level at the mutability
    check. The Operator ruled to keep #818 and to decide it together with Wayfinder PR #117 (relayed). If the Architect
    accepts #117's direction, a follow-up retires the per-artifact helper writes and #818's level check, and keeps #818's
    scenarios as acceptance evidence.
- **Questions, not work** (opposed lens, purpose before proxy):
  - Per-artifact writes (ADR-0026) sit beside whole-pack registration, which ADR-0065 D1 calls the path and the others
    "helpers". Does any intended responsibility or named consumer need them? If not, the guard protects a path that
    could be retired.
  - No consumer of the released Java client was found on the main branches of Open Packs, Core or Charter. That is not
    a reason to stop publishing it, but it is a reason not to grow it.

**K18. Open Packs consumption: two smaller seams** — documentation gap and Open Packs practice (LOW–MEDIUM; not
Charter code).

- When this was written, no single guide covered "Open Packs release to Charter activation", and `run-the-service.md`
  was `draft`. *Since 20 December:* Charter #816 took the guide out of draft (`active`) and qualified it on Linux x64
  against rc.6 and Open Packs v0.2.1: download and verify, place the built-in packs, activate, apply a preset, consult,
  register an org pack. What remains is the "connect a consumer" journey. Open Packs' consumer guide still covers only
  Core's local path.
- Open Packs main and the released v0.2.1 foundation differ in 32 files under the same `pack_version: 3.13.0`. Neither
  pack-doctor nor the service can tell them apart.
- Charter's git source has no subpath, so the Open Packs monorepo is not reachable through it. Release archives work (RELEASE).
- **Disposition:**
  - the guide is part of the commissioned installation-guidance item; #816 landed its qualifying part;
  - version discipline belongs to Open Packs;
  - a git subpath is not needed if release archives are the canonical channel (decision D10).

### Contract and clients

**K4. Twelve route collisions in the released contract** — incompatible contract (HIGH for independent consumers; not
on the 4.0.0 path).

- ✓ `contract-charter-v0.2.0-rc.6:charter-openapi.yaml` (sha256 `9d0295d0…`): six literal per-kind reads shadow
  `getEffectiveArtifact` and six shadow `getPackArtifact`, for agent_profile, asset, glossary, mission_type,
  routing_catalog and skill.
- ✓ Four more URLs are split between two path entries: the literal per-kind `PUT` paths for directive, paradigm,
  styleguide and toolguide share their URL with the generic `{kind}` path's `GET` and `DELETE`. These are not
  same-method collisions, but a client has to know which template answers which method for one URL. *(Added
  2026-12-20 from the D1–D4 research, Wayfinder PR #117, §8; checked against the rc.6 openapi.)* Its candidate remedy is
  one operation per URL and method.
- ✓ In the released wheel `openkitty_charter_client 0.2.0rc6` (sha256 `6b95b0f9…`), `get_effective_artifact` with
  `mission_type` fails validation. With `agent_profile` it decodes the profile body as `EffectiveArtifactRead`, a type
  that has no field for the profile's governance and lineage.
- Core avoids it on purpose: "The list read, not the single-artifact read" (#8373 `_write_definition`). That is
  compensatory complexity in the consumer.
- **Disposition:** #796, on main, in the next breaking 0.x minor, after decision D4 picks one addressing model per item
  path.

**K6. Compatibility and refusal knowledge lives where generated clients cannot see it** — incompatible contract and
duplicated knowledge (MEDIUM).

- The contract says objects are closed and enum tokens never change. Both clients are generated with
  `enumUnknownDefaultCase`, and the Java client's `TolerantClientNormalizer` opens closed objects.
- Every consumer has to copy these settings (`docs/development/contract-consumers.md`).
- All 76 refusal codes share one enum. Each code's status lives only in `x-refusal`, which generators ignore.
- In the Python wheel, a 404 decodes as `CharterRefusal` with a typed code, but a 403 as `Problem` with a plain string.
  The provider mirrors the codes by hand (`RefusalCode.java`).
- ✓ The two YAML reads (`getOpenApiDocument`, `getActivationVocabularyContextive`) raise in the Python client
  ("Unsupported content type"), while Java returns a `String` (#724).
- **Disposition:** #133 before #128 (the contract declares what is open), #130, #724 (JSON by content negotiation).
  These are contract hygiene within 0.x latitude.

**K7. Two consultation reads run one walk** — duplicated knowledge (MEDIUM).

- ✓ The rc.6 contract has `getEffectiveConsultationContext` (ADR-0088) and the mission-keyed `getEffectiveActionContext`.
- Two askers of the same question can get differently shaped answers, which is the breach test of deterministic
  resolution.
- #784 proposes adding `agentProfile` to the mission-keyed read.
- **Disposition:** redirect #784. Express the mission-keyed read as a declared circumstance of the consultation read, or
  retire it in the same breaking minor as K4. Do not grow both.

**K15. The compatibility guarantee has never had a baseline** — missing capability, by sequencing (MEDIUM).

- No final release of anything exists.
- `contracts/lint/README.md`: "a candidate ... is never a baseline", so `checkContractCompatibility` has compared against
  nothing.
- Release tags are unprotected (#196).
- `contract-release.yml` publishes no build-provenance attestation. The service release does.
- **Disposition:** sequence phase 4 (section 10). Core's 4.0.0 compatibility rests on pinning rc.6 by digest. The
  relayed 20 December disposition accepts "a pinned, published Charter release candidate" for qualifying Core 4.0.0.
- **Lens divergence.** The sequencing lens rated this HIGH. Adjudicated as MEDIUM: the disposition accepts a pinned
  candidate for 4.0.0, so the missing baseline constrains the first final release, not the current one.

### Inside the service

**K10. Domain knowledge spread across copies** — duplicated knowledge and compensatory complexity (MEDIUM).

- **Kind taxonomy, about eight representations:**
  - `ArtifactKind`;
  - `NodeKind`;
  - the sealed `Kind` types;
  - the `EndpointTable` EnumSets;
  - the generated `ActivatableKind`;
  - `file-kinds.yaml` / `PackFileKind`;
  - the hand-kept `ArtifactReadService.SERVED` and `LITERAL_ITEM_KINDS`.

  `SERVED` omits `template`, which is #813.
- **Relationship slot identity and orientation, five places:**
  - `Relationship.equals`;
  - `RelationshipRegistrationService.sameSlot`;
  - `RelationshipRegistrationService.stored()`;
  - `GraphRules.tensions`;
  - `DoctrineGraph.merge`, which drops a later edge in a slot, first wins, and ✓ has no caller in main.
- ✓ **Registration services are copies:** `ParadigmRegistrationService` is "a faithful copy of
  DirectiveRegistrationService kept independent per-kind (plan D5)". The three are 129, 130 and 129 lines. This
  contradicts ADR-0037's "a new kind only registers itself".
- **Graph walks:** ADR-0082 ("the domain owns every graph walk") is delivered for pack-graph walks but not for artifact
  walks. `ActionContextWalk` (1,337 lines), `ClosureView`, `EdgeIndex`, `GovernanceWalk` and `Reachability` are in
  `packs.application`.
- **Disposition:** fold into existing work; no new undertaking.
  - #636: give the artifact walks a slice; put one kind-keyed registration in slice 5.
  - #808: one slot predicate.
  - #773: one writability policy.
  - #813: derive the served set from a kernel fact rather than adding `template` to a hand-kept list.
  - Delete or make refusing `DoctrineGraph.merge`.

**K16. Pin honouring and reconstruction of what applied are declared, not delivered** — missing capability, already
recorded (LOW).

- ADR-0085 says so itself: "The service as built does not yet honor this".
- A fingerprint cannot be resolved back to the guidance it covered. Wayfinder's "keep what applied earlier
  reconstructible" therefore holds only through the revision on the definitions.
- **Disposition:** post-4.0.0, as already planned.

### Boundary with Core

**K11. Core holds a second governance authority on main** — misplaced responsibility (HIGH, CURRENT; resolved
PROSPECTIVELY by Saving Grace and A2).

- **Disposition:** nothing new. The risk is the order of the merges, which is Core's to manage.

**K12. The prospective Core provider delivers ids only** — implementation defect in Core (MEDIUM, PROSPECTIVE).

- #8373 `_action_guidance` calls the action context without `include=body`; ✓ `include` does not appear in the
  provider. The contract offers the bodies so that "a client assembling the context reads no item on its own".
- `render_complete` then renders ids only. Considerations, tensions and `unadoptedRequirements` are dropped.
- ✓ It lists every item in force, inapplicable ones included and unmarked, and then tells the performer that the
  inapplicable items "are not listed". The contract says "inapplicable never means out of force", so the performer is
  told something false and cannot tell which items are inapplicable.
- **Disposition:** candidate inputs for #8334's own review, relayed through the Dispatcher. This Op does not interfere
  with the A2 work.

**K13. Two pieces of knowledge no contract owns** — ambiguous decision (MEDIUM; not a 4.0.0 gate).

- **The workspace pointer:**
  - which activation a workspace consults, and how a consumer finds endpoint and token (`.kittify/charter/charter-service.json`,
    `SPEC_KITTY_CHARTER_URL`);
  - Wayfinder's candidate reading assigns the unavailability key to "the pointer schema's owner, not Core" (D-3a).
- **The executable meaning of step ids:** R-1, Charter #338–#340.
- **Disposition:** decisions D7 and D8.
- **Since 20 December:** Operation Clockwork's findings for Keystone (Wayfinder `main`,
  `docs/research/operation-clockwork-2026-12/implementation-archaeology.md` §9) differ on two points. They are recorded
  here, not folded in.
  - Clockwork observed that the lane machine takes no step as input: a step named `implement` makes the "next" loop
    iterate over work packages and, on Saving Grace's lane, marks the Mission "code producing". This page's "step ids
    imply work packages, lanes and the commit gate" (section 5) runs those together.
  - "R-1" carries two senses. In Wayfinder's roadmap it is the ruling on Core's release gate, and §8 is the future
    undertaking. Saving Grace's register uses it for "no lifecycle transfer in 4.0". D8 below and phase 5 use it for the
    question of whether step and lifecycle semantics enter the contract, which is closer to the second.

### Plans and records

**K14. Plans and issues written before the December rulings still sequence the work** — stale records (MEDIUM).

- `docs/plans/roadmap.md` (updated 2026-12-01), `milestones.md`, #13 and #128 still describe the proxy, shadow and
  per-operation switch. ADR-0021 retired those on 2026-12-12 (D3–D5).
- #768's "Increment 1: Core CLI authoritative offering reads" predates the closeout, which made establish → consult the
  first increment.
- ADR-0022 D6 ("The first route switched to the service needs 1.0.0") rests on the retired D5. #128's evidence list
  requires the proxy, so it cannot be met.
- `charter.md`'s "core-compatibility clauses return" on incorporation sits against "Core adapts" (Wayfinder ADR-0004).
- Wayfinder has stale facts too:
  - its roadmap says "No service release since rc.3", but rc.4 and rc.6 exist;
  - Wayfinder ADR-0007 shows condition 1 "Not met", while Charter #804 recorded it met on rc.6 with Open Packs v0.2.1.
    The 20 December disposition asks for this reconciliation.
- **Disposition:** housekeeping (sequence phase 0). The ADR-0022 and `charter.md` items are the Operator's.
- **Lens divergence.** The sequencing lens rated the stale plans and the ADR-0022 D6 trigger HIGH. Adjudicated as
  MEDIUM: they mislead whoever plans from them, but nothing in force depends on them, and correcting them is
  housekeeping rather than design.

**K17. Prospective items that would take Charter past its boundary** — misplaced responsibility (MEDIUM,
PROSPECTIVE).

- **#516 (statement authority tags).** It would let authors grade statements to feed Core's action-packet compiler.
  Wayfinder holds that force comes from adoption, and that a decision is required "before force is represented beyond
  today's tokens".
- **#815 rows.**
  - The action-packet compiler is presentation, so it is Core's.
  - Model-choice audit recording is operational history.
  - Export to an external enforcement substrate is enforcement.
  - Keep only what states governance, such as a conflict surfaced as "not established".
- **The Forward Bearings proposal to move the glossary pipeline, the interview and SPDD to Charter.**
  - Core's glossary pipeline blocks work (`should_block`); that is enforcement.
  - The interview is adaptive, while Charter is deterministic.
  - The relayed 20 December disposition already places reusable interview guidance as an Open Packs candidate.
- **Values and Creeds #21 and #23** add a ranking function and a stability probe. They were scoped on 12 November, before
  the direction ruling out "an intelligent governance decision engine".
- **Disposition:** hold #516 until D6. Triage #815 by responsibility. Content goes to Open Packs; Charter keeps
  deterministic establishment. Re-scope #16 against the 14 December direction.
- **Lens divergence.** The opposed lens rated #516 HIGH. Adjudicated as MEDIUM: it is an open issue, not work in
  progress, and holding it until D6 costs nothing.

**K19. Charter's combination rule realizes a choice Wayfinder keeps open** — ambiguous decision (MEDIUM; no
implementation work).

- Charter fixes how expectations from several pack levels combine. Across levels "the layer merge applies (project over
  org over built-in)" (ADR-0053 d6), and a layer override "takes the place of the whole artifact" (ADR-0053 d6,
  amendment of 2026-11-05, after ADR-0059).
- *Corrected 2026-12-20:* an earlier draft also cited ADR-0012 and ADR-0063 here. Those define mutability levels
  (`open`, `extendable`, `locked`), which a pack author sets per artifact. They say what a later pack may do with it,
  and they do not read the pack level.
- Wayfinder decides that neither "most restrictive wins" nor "most specific wins" is universal, and records only a
  Candidate answer for how expectations combine (`open-decisions.md`, "How expectations from several contexts combine").
  The two quoted phrases are Wayfinder's own.
- Pack levels carry a decided rule: a project preference cannot silently relax an organizational obligation. The
  guarantee they carry is narrower than precedence in general: the preset floor and cross-level precedence.
- **Since 20 December** (relayed, D3): pack designations "must not intrinsically determine" precedence or governance
  resolution, so the combination rule can no longer rest on the level. The D1–D4 research names the preset floor along
  lineage as the correction that keeps the guarantee once levels go (Wayfinder PR #117, §8, G1).
- **Disposition:** decision D12. Record how Charter's rule corresponds to Wayfinder's candidate rules. Change nothing
  before it is ruled.

**K20. One unreadable file refuses the whole offering** — ambiguous decision (MEDIUM).

- The service fails closed, but more broadly than the failure. Charter's open question 36: "One file in any configured
  pack that does not load makes `GET /offering` answer 500 `pack_unreadable` for every pack". It is still open, and #777
  asks for an operator ruling on unreadable closures.
- Wayfinder's roadmap (§3) lists "what a read says when part of the offering cannot be read" among the changes to settle
  before the compatibility commitment. Wayfinder's "Governance that is incomplete or cannot be read" is open.
- **Disposition:** decision D13. If ruled before phase 2, it belongs in the same breaking minor; otherwise before
  phase 4.

### What is not a discrepancy

- Consultation without a Mission, standings, `notListed` and `unadoptedRequirements` (ADR-0088).
- Authority of the service document (ADR-0084).
- Definitions by revision (ADR-0089).
- Skills described, not run (ADR-0091).
- Guards declared, not run (ADR-0054).
- Lifecycles declared, not run (ADR-0050).
- An opt-in cascade.
- The empty catalogue.
- Release provenance and digests for the service jars.
- A non-vacuous pack-doctor: an unknown key gives exit 1.
- The enforcement vocabulary. It is mostly Charter guarding its own records. Wayfinder already recommends only a
  confirmation and an observation on product wording.

## 8. Capabilities and guarantees to preserve

- **Consultation.**
  - Deterministic consultation with no dimension required.
  - Three-way applicability, where "inapplicable" never means "out of force".
  - Answers that are never partial, with what was left out named.
- **Integrity of the record.**
  - The service as the authoritative record; a local copy never competes.
  - Revision as the sha256 of the canonical document.
  - `ETag`, `revision` and `governanceFingerprint` on effective reads.
- **Registration and validation.**
  - Whole-pack stage-and-swap: a refused write changes zero files.
  - `Pack.with` revalidates the whole aggregate.
  - One validation module shared by pack-doctor and the service; they agreed on 41 of 41 violations for Core's project
    pack.
- **Boundaries.**
  - Describe-not-execute for skills, guards, lifecycles and model recommendations.
  - Empty-catalogue operation; no embedded governance.
- **Access.** Scoped tokens and the four authorities over Charter's own operations (ADR-0087). The loopback guard.
- **Contract and releases.**
  - Contract-first generated clients, released with digests.
  - Declared `### Breaking` fragments.
  - Clients that tolerate additions (the behavior is right; only where it is declared needs changing).
- **On Core's side** (#8373, PROSPECTIVE): the major.minor check before the first read, fail-closed distinct outcomes,
  "not established" kept apart from "unavailable", and the recorded consumed definition (ADR-0007 I-1).

## 9. Open decisions

*Since 21 December:* the rulings that answer these decisions, and where each one now stands, are in
[section 15](#15-addendum-the-keystone-rulings-of-20-and-21-december-and-the-follow-up-sequence).

None is taken here. Ranked by how much coherence each unlocks.

**Since 20 December** (relayed): the Operator and the Architect's delegate (named "K4" in the source record; not
discrepancy K4 on this page) gave dispositions on D1–D4: contract authority; activation and
contextual consultation; "A pack is a pack"; resource addressing. They are recorded in Wayfinder PR #117
(`docs/context/architect-disposition-2026-12-20-keystone-d1-d4.md`) with the status "Agreed architectural direction;
repository reconciliation pending". This page does not restate them or mark anything Accepted. Their reconciliation
research is in the same PR (`docs/research/keystone-dispositions-2026-12/`). D5–D15 remain open.

| # | Decision | For | Why it matters | Records |
|---|---|---|---|---|
| D1 | Is the Charter service's published contract the intended Charter contract Core adapts to, and where is it described? | Architect | Without it, contract settlement (K4, K6, K7) has no fixed target and ADR-0004 reads two ways | Wayfinder `open-decisions.md`, "The contracts Core adapts to" |
| D2 | Establishment: does organization-level establishment live in a pack's governing preset or in an adopter's record? Is an A3 `select` an act of establishment? Is a selection not yet in force represented? Does an activation bind to a context, and with what cardinality? | Architect | K1, K8. These decide what "establishment" means in the contract | Q9; J4; DA-22; ADR-0087 |
| D3 | ADR-0065 D3 against B5: which option of #773 applies? For 4.0.0: does placing files in the store count as the "documented, qualified manual registration journey"? | Architect | K2. If placement does not count, D3 is on the 4.0.0 path; if it does, it is not | #773; branch `ops/adr-0065-d3-review`; disposition of 20 Dec §3 (relayed) |
| D4 | Addressing: one item path per scope, generic or per kind? Which is the consumer contract, hypermedia or generated templates? | Architect, then Charter | K4, K7 | ADR-0007, 0021, 0074; #796 |
| D5 | Relationship identity: does one structural relationship per pair survive, or does it become one per direction with named acyclicity rules? | Architect | K9; #808 waits on it | ADR-0027; Op `01MA6DP2` (proposed) |
| D6 | Statement-level force: is force represented beyond today's tokens? | Architect | K17; #516 waits on it | Wayfinder "Statement-level normative force" |
| D7 | Who owns the workspace pointer schema and its unavailability key (D-3a)? | Architect | K13; what every non-Core consumer must learn outside the contract | Wayfinder ADR-0007 D-3a (candidate) |
| D8 | R-1: do step and lifecycle semantics enter the packs and service contract? | Architect | K13; Core #338–#340 successor | Wayfinder roadmap §8 |
| D9 | Does ADR-0007 condition 4 (a route for a project's own governance material) bind 4.0.0? | Architect | #452's standing; Core's synthesizer is retired by Saving Grace | Wayfinder ADR-0007; disposition of 20 Dec §3 |
| D10 | Are Open Packs release archives the canonical channel? May unreleased content keep a released `pack_version`? | Operator, Open Packs | K18 | — |
| D11 | Amend ADR-0022 D6. Restate `charter.md`'s incorporation clause. Accept or not ADR-0091 (Charter) and ADR-0011 (Wayfinder) | Operator, Architect | K14; records that read Proposed while in use | — |
| D12 | Is Charter's combination rule (whole-artifact override, highest level wins) accepted as the first realization of Wayfinder's candidate combination rules? | Architect | K19 | Wayfinder "How expectations from several contexts combine"; ADR-0012, 0063 |
| D13 | What does a read say when part of the offering cannot be read? | Architect, Operator | K20; before the compatibility commitment | Charter open question 36; #777; Wayfinder roadmap §3 |

## 10. Recommended evolutionary sequence

*Since 21 December:* the follow-up sequence S0 to S4 under the rulings of 20 and 21 December is in
[section 15](#15-addendum-the-keystone-rulings-of-20-and-21-december-and-the-follow-up-sequence). Where it differs from the phases below, it applies.

Constraints respected: no new 4.0.0 gates, services, universal DTOs, validation layers or governance mechanisms. Saving
Grace and the A2 integration are not interrupted. Mutation-testing arrangements are out of scope.

**Phase 0: now, in parallel, component-owned.**

- **The built-in write guard (K3)**, once, at the shared write seam. Commissioned 20 Dec §8, relayed; landed as #818.
  Whether it stays a level guard or gives way to release fidelity is decided with Wayfinder PR #117 (see K3).
- **Installation and "connect a consumer" guidance (K18).** One journey from an Open Packs release to a consulted
  charter, against rc.6. State that registration is off by default, and how a built-in pack enters while D3 stands.
  Commissioned 20 Dec §8, relayed. *Since 20 December:* #816 landed the qualified install guide; the "connect a
  consumer" journey remains.
- **Housekeeping of stale records (K14).**
  - Re-author #768's increment 1 as establish → consult → deliver.
  - Redirect #128 and #13.
  - Close the #468 slice and keep #196.
  - Reconcile #701 with what is already fixed.
  - Correct `roadmap.md` and `milestones.md`.
- **Ask the Architect for D1–D3**, and for D9 if it bears on 4.0.0.

**Phase 1: A2 qualification, Core-owned.**

- **Entry:** Core pins rc.6 by digest. It already avoids the shadowed read.
- **Charter's part:** answer defects only. Do not cut a release candidate the A2 work would have to re-qualify against,
  unless a defect needs it.
- **Settles:** Charter integration as Core's 4.0.0 gate (A2).

**Phase 2: contract settlement, Charter, on main, as one breaking 0.x minor.**

- **Entry:** D1 and D4 ruled; the A2 pin fixed.
- **Content:**
  - #796 (one addressing model);
  - #784 redirected (K7);
  - #724;
  - #133 then #130: openness and refusal statuses declared in the contract;
  - the remainder of #127;
  - ADR-0065 D3 amended if D3 is ruled (option 1 at minimum);
  - the glossary mapping to the five standings (K8).
- **Notes:**
  - Under ADR-0022 D3, Core refuses the new minor until it re-pins. The release notes say so.
  - Charter's model rules apply: the rationalized shape replaces the old one outright, and fixtures, example packs and
    contract examples change with it.

**Phase 3: internal consolidation, opportunistically within #636.**

- **Content:**
  - the derived served-kind set;
  - one slot predicate;
  - one writability policy;
  - one kind-keyed registration;
  - artifact walks moved to the domain;
  - #808's own rule, once D5 is ruled.
- **Not** a separate undertaking.

**Phase 4: first final release.**

- **Entry:** phase 2 landed; #196 tag protection applied. The sequencing lens also proposes that the contract release
  carry build provenance, as the service release does; that is this assessment's recommendation, not a ruling.
- **Settles:** the first real compatibility baseline. #128 is restated as the compatibility commitment of Wayfinder's R-4,
  not tied to a route switch.

**Phase 5: after Core 4.0.0.**

- Establishment as D2 rules it, including ADR-0007 condition 4 (#452 reframed as a route for a project's own material).
- Pin honouring and reconstruction (ADR-0085, K16).
- The R-1 lifecycle successor issue (from #338–#340).
- The interview successor as Open Packs guidance driving Charter's establishment interface.
- Charter's MCP transport when its recorded gate passes (Open Reach, Wayfinder PR #97).

## 11. Undertakings: continue, redirect, reconsider

*Since 21 December:* the calls on #516, #452, #773, #808 and #818 are updated in
[section 15](#15-addendum-the-keystone-rulings-of-20-and-21-december-and-the-follow-up-sequence).

| Undertaking | Call | Reason |
|---|---|---|
| Built-in write guard (20 Dec §8), landed as #818 | Keep; decide with Wayfinder PR #117 | K3. If #117's direction is accepted, a follow-up retires the helper writes and the level check, keeping #818's scenarios as evidence (Operator ruling, relayed) |
| Installation guidance, H2 (20 Dec §8) | Continue, phase 0 | K18. #816 landed and qualified the install guide; the "connect a consumer" journey remains |
| #773 ADR-0065 D3 | Continue as a decision (D3) | K2; options already drafted |
| #796 route collisions | Continue, phase 2, after D4 | K4; widen to all 12 and the silent decode |
| #724, #130, #133 | Continue, phase 2 | K6 |
| #127 | Rescope | Scopes delivered in rc.6; only `Charter-Worktree` → instance identity and the pack-only fingerprint remain |
| #784 | Redirect | K7: do not grow the second consultation read |
| #782, #783 | Continue | Additive; they say why an item applies and close the "0 items outside a Mission" gap |
| #781 | Continue as design | Keep to the existing facet grammar; no new condition language |
| #808 | Redirect | After D5, as Charter's own acceptance rule; absorbs the slot-identity copies (K10) |
| #636 | Continue, widened | Add a slice for artifact walks; one kind-keyed registration in slice 5 (K10) |
| #813 | Reconsider | Derive the served set rather than extend a hand-kept list |
| #675, #676, #601 | Continue | Confirmed in source; #676 together with #636 |
| #404 | Wait | Until #636 slices 5–6; it opens a fail-closed gate |
| #768 epic | Redirect | Increment 1 to establish → consult → deliver; narrow to retiring Core's copy |
| #815 | Triage by responsibility | K17; keep only rows that state governance |
| #128 | Redirect | K14; drop the retired proxy, tie to D1 and phase 4 |
| #13, #76 | Reconsider; close with evidence after Saving Grace | Proxy-era; #8373 consumes the published client and Saving Grace deletes the read paths |
| #468 | Close the slice, keep #196 | Core vendors rc.6 in #8373 |
| #452 | Redirect | Its refused input is Core's synthesizer output, which Saving Grace retires; what remains is D9. *Lens divergence:* the journeys lens rated it HIGH for A2; the Core and sequencing lenses found its input retired. Adjudicated as a decision (D9), not a defect |
| #332, #334, #337, #342 | Follow the 20 Dec §7 disposition (relayed) | Close once Saving Grace's landing and qualification substantiate it |
| #338, #339, #340 | Follow §7 (relayed) | One definition-driven lifecycle undertaking "against the current Wayfinder direction"; the executable-code safety question goes to architectural discussion. *Interpretation:* its timing depends on R-1 (D8) |
| #341 | Follow §7 (relayed) | Retained with subsequent Events work |
| #343 | Follow §7 (relayed) | Reframed against the intended post-4.0 architecture |
| #361 | Reconsider | Not named in §7. Its C2–C11 assume Core reads packs, which Saving Grace retires |
| #516 | Hold | K17, until D6 |
| #16 (Values and Creeds), #21, #23 | Reconsider | K17; keep #20 and #22; take the ranking function and probe off the service roadmap |
| #543 pack export | Defer | No intended responsibility needs it now |
| #809 | Continue | Prefer a preset over a new edge kind |
| #701, #196 | Continue | Integrity items; #701 partly delivered, reconcile its body |
| #702 | Continue | Needs Open Packs and Core to regenerate |

## 12. Evidence index

Squad reports (the orchestrator's scratch, not committed). Each lens's report has its full citations:

| Lens | Report |
|---|---|
| Domain semantics | `domain/report.md` |
| Internal data model | `datamodel/report.md` |
| REST contract and clients | `contract/report.md` |
| Open Packs journeys | `journeys/report.md` |
| Core integration | `core/report.md` |
| Integrity and sequencing | `sequencing/report.md` |
| Opposed | `opposed/report.md` |

Earlier investigations this assessment builds on:

- Wayfinder `docs/architecture/domain/charter-domain.md`, `docs/plans/open-decisions.md` (the contracts Core adapts to;
  responsibility leakage; enforcement vocabulary), ADR-0004, 0006, 0007, 0011.
- The dispositions of 17 December (Event Horizon), 19 December (provisioning, A1–A3, B5) and 20 December (Forward
  Bearings, relayed; now on Wayfinder `main`).
- Senses of Skill (`docs/research/senses-of-skill-2026-12`) and Charter PR #811 / ADR-0091.
- Open Reach (Wayfinder PR #97, branch `pr-97`).
- Forward Bearings consolidated (branch `ops/forward-bearings-dispatch`).
- Operation Clockwork's findings for Keystone (Wayfinder `main` `6a0f91b`,
  `docs/research/operation-clockwork-2026-12/implementation-archaeology.md` §9), received after this page was written;
  see K13.
- Charter Op branches `op/relationship-cardinality-investigation`, `ops/adr-0065-d3-review`, `ops/804-verify-rc6` and
  `ops/forward-bearings-charter`.

## 13. Addendum: dead typed factories and unused accessors (Canary referral)

*Added 2026-12-20 under Op `01MA9NEMEWM36NZYNATK8C1S53` (architect-alphonso), read-only.* The Root Dispatcher relayed a
referral from the Operator's disposition of Operation Canary. Canary found that the typed factories in `KindRef` and
`Relationship` (ADR-0064 D13), and some unused accessors, survive mutation only because nothing uses them. The question is
whether they should continue to exist. No test coverage is to be written for them in the meantime. Evidence: Charter
branch `op/canary-mutation-signal` `0e5c453`, `.kittify/evidence/01MA9CY3VG7TSPK54DVSB9GDSQ/`. Code read at `2a2fba2`.
The same day, Charter #824 added an accepted amendment to ADR-0062, "Survivors that show code to remove": a survivor may
show that a distinction is unnecessary, and then the outcome is "to simplify, remove or move that code". This addendum's
recommendations are of that kind; it changes nothing about mutation testing.

### What the decision asked for, and what the code delivers

ADR-0064 decision 13 (accepted; amended 2026-11-12 and 2026-11-13) asks for two things:

1. **A guarantee.** "Each relation names the kinds it may connect … The answer is part of the model, not a validation
   table beside it." And: "A graph document that authors such an edge is refused when the pack is read or written, with
   a named refusal."
2. **A mechanism.** "In the domain, a relationship is built through constructors typed by its endpoint kinds
   (generics), so a combination the model does not allow does not compile."

ADR-0077 decision 5 realizes both:

- "One source": `EndpointTable`.
- "Typed by kind markers": a sealed marker type per kind, per-kind `KindRef` leaf factories, and one `Relationship`
  factory per rectangle of the table.
- "One checked bridge": code that holds only URNs binds through `EndpointRule.bind`.

The guarantee is delivered by the bridge: `GraphRules` `ENDPOINT_NOT_ALLOWED` at read and write, and
`relationship_endpoint_not_allowed` on `putPackRelationship`.

The mechanism protects almost nothing in production (✓ at `2a2fba2`):

| Element | Production callers outside the kernel's own typing classes |
|---|---|
| 19 `KindRef` per-kind factories | `KindRef.guard` and `KindRef.asset`, both at `packs/domain/Guard.java:144` |
| About 19 typed `Relationship` factories | `Relationship.implementedBy`, at the same line |
| 32 sealed marker types (390 lines) and `KindTypes` (75 lines) | None. `KindTypes` is called only by `EndpointTableAgreementTest` and `KindRefTest` |

The reason is ADR-0064's own decisions 1 and 2: relationships are authored only in a pack's graph documents. Every edge
the service holds comes from data, as URNs, and binds through `EndpointRule` at run time. No production path builds an
edge from Java code except a guard's derived `implemented_by` edge. The compile-time guarantee was decided before that
became fully true, and it now guards one call site and itself.

**What it costs.**

- A second encoding of the endpoint table: the factory signatures and the marker hierarchy.
- An agreement test (`EndpointTableAgreementTest`, 243 lines) that reflects over the factories to keep the two encodings
  equal.
- `KindRefTest` (72 lines).
- Recurring mutation noise.
- It is one of the roughly eight representations of the kind taxonomy counted in K10. The marker hierarchy and
  `KindTypes` are two of them.

**Classification.** Compensatory complexity and duplicated knowledge (K10 family). It is not a missing capability, and no
guarantee depends on it. Under Wayfinder ADR-0006 this is Charter's technical representation, so the choice is Charter's
to make. The recommendation below rests on the Wayfinder purpose-before-proxy directive (DIRECTIVE_056): keep the
guarantee, not a suggested mechanism.

### Options

| Option | What changes | Assessment |
|---|---|---|
| **Keep** | Nothing | Pays the second encoding for a future in which Java code constructs edges. No such need is recorded. Under the Operator's direction, the survivors stay uncovered, so the weekly signal keeps reporting them |
| **Retire (recommended)** | Delete the unused per-kind `KindRef` factories, the typed `Relationship` factories, the marker hierarchy and `KindTypes`, with their two tests. `Guard.java:144` binds through `EndpointRule` like every other edge, or keeps the one typed pair it uses. `EndpointTable` stays the single source, and `EndpointRule` the single checked bridge | Keeps the guarantee unchanged (refused at read and write, one table, named refusal). Removes one taxonomy encoding and one agreement test. Needs a superseding record amending ADR-0064 D13 and the "Typed by kind markers" bullet of ADR-0077 D5, replacing them outright, as the charter's model rules require |
| **Redesign** (generate the factories from the table) | Adds a generator | Rejected: it adds machinery to preserve a mechanism no consumer needs |

**What must be preserved under any option:**

- the table as the single source;
- the bridge as the one constructor path (the ArchUnit rule `RELATIONSHIP_IS_BOUND` in `HexagonalArchitectureTest`,
  adjusted to the classes that remain);
- the fixed fault order;
- the named refusals;
- refusal at read and write.

The ADR-0077 alternative "per-relation record types, or one factory per relation" stays rejected. Retiring is not a
return to it.

### The unused accessors

| Element | Finding | Recommendation |
|---|---|---|
| `GuardEntry.blocks()` (`missions/domain/GuardEntry.java`) | It applies the `blocking` default (`orElse(true)`), and nothing in production calls it. The record keeps `blocking` as authored (ADR-0036, equality of meaning), and ADR-0054 has the client apply the default when it runs the guard ("The client enforces", ADR-0054; decision 7, "Guards fail closed"; the glossary: "The charter declares it and the client runs it") | **Retire.** Computing a guard's effect is the consumer's side of ADR-0054. The service serves the flag as authored. No ADR is affected |
| Identity-field shapes in `ProfileField` (`PROFILE_ID`, `ALT_ROLES` and others) | Never read, because `identity()` is checked first (Canary §2) | **Redesign, small.** Give a merge shape only to inherited fields, so the enum cannot hold a shape that is never applied. No ADR is affected. Keep Canary's separate, consequential finding apart: the non-identity shapes (`SPECIALIZATION_CONTEXT` and others) guard INV-02 inheritance. They are a real test gap, not dead code |
| `Checks` returns that every caller discards (`routing`) | Equivalent mutants every week (Canary) | Outside this referral's ADR question. Canary already recommends retiring the return values. Agreed, no ADR basis needed |

### Disposition

- **For the Operator:** the typed factories are an accepted ADR's mechanism, so retiring them is a decision (D14 below).
  The accessors need no decision beyond ordinary review.
- **Meanwhile:** no tests for any of them, as the Operator directed. The work is small enough to fold into #636's
  consolidation (phase 3 of section 10) or into the next change that touches the kernel's relationship code. It is not
  a new undertaking.

| # | Decision | For | Records |
|---|---|---|---|
| D14 | Retire the compile-time typed relationship construction (`KindRef` per-kind factories, typed `Relationship` factories, kind markers, `KindTypes`), amending ADR-0064 D13 and ADR-0077 D5 so that the table and the bridge alone carry the endpoint guarantee? | Operator | ADR-0064 D13; ADR-0077 D5; Canary Op `01MA9CY3` |

## 14. Addendum: the agent profile's `excluding` field (F5 referral)

*Added 2026-12-20 under Op `01MA9SCT1GWN71FK9E5C9EV3ZC` (architect-alphonso), read-only.* The Root Dispatcher relayed a
referral from the Operator's F5 ruling of 20 December, with ADR-0078's open question of whether the field should exist
at all. The source is Charter Mission `storage-profile-guarantees-01MA9NHX`. Its ADR-0078 amendment, which records the
F4 ruling ("schema-version and excluding are the profile's own and are never inherited"), is pending acceptance and
was not read here (relayed). Code read at Charter `2a2fba2`.

### What exists

- **The schema and the contract carry it** (CURRENT, RELEASE). The packs schema `agent-profile.schema.json` declares
  its two forms (a list of fields, or a map of values per field) with no description. The contract's
  `AgentProfile.excluding` describes it as "What the profile drops from the profile it enhances" and adds: "It is
  recorded as written and never applied here (ADR-0032)".
- **The domain holds it as authored.** `profiles/domain/Exclusion.java`: "applying it is resolution, which is not this
  slice's job yet (ADR-0032)".
- **ADR-0032 has no design for it.** ADR-0032 decides role-based selection: steps name roles, a selection order, pins
  and ties. ✓ The word does not occur in it. The deferral points at a resolution design that was never written.
- **ADR-0078 refuses its one stated use** (decision 7). A non-empty `excluding` on an enhancer is refused with
  `profile_enhancement_drops_field`. Removing the field was "Not chosen *(operator, D7)*: nobody has ruled on the field,
  and removing it widens this slice." Decision 7 leaves removal "to a later model pass".
- **No content uses it.** ✓ No agent profile on Open Packs main (`5374705`) or in the released v0.2.1 archives authors
  it. The only matches are prose in two step prompts.

### Why the field existed, and why its purpose is already met

The field comes from Core's profile model (✓ `core@0a610f50:src/charter/offering/agent_profiles/repository.py`). There,
a `specializes_from` chain is resolved by a **union merge** of list fields, root to leaf. A child cannot shed a value it
inherits, so `_apply_excluding` removes fields or list values from the merged result afterwards. `excluding` was
compensation for union inheritance.

Charter's accepted resolution does not union, on either axis:

| Axis | Charter's rule (ADR-0078, accepted) | What `excluding` would add |
|---|---|---|
| Specialization (`specializes_from`) | Decision 6: "a top-level field the descendant declares replaces the ancestor's, and a field it leaves absent is inherited" | Nothing. A descendant drops a value by declaring the field without it |
| Enhancement (`enhances`) | Decision 5: a replacement "is refused when it loses base content". An enhancer only adds | A drop that decision 5 forbids, which is why decision 7 refuses it |

Core's union resolver, the field's only consumer, sits in the `src/charter` engine that Saving Grace deletes
(PROSPECTIVE, K11).

### Options

| Option | Assessment |
|---|---|
| **Implement** | Its purpose is already met on the specialization axis, and decision 5 forbids it on the enhancement axis. Implementing it would need a resolution rule that contradicts one of those two decisions, and would be new machinery. Not recommended |
| **Keep inert** | It costs a field whose name and description promise an effect the service never produces. The contract then has to warn that it is "never applied", a refusal path names it, and a domain type, two schema forms and a generated client model carry it. That works against the intelligibility of returned governance, one of Charter's own decided duties (section 3). Consumers who read the published contract, Core included, could take it for an applied drop |
| **Retire (recommended)** | Remove `excluding` from the packs schema, the contract (`AgentProfile`, `AgentProfileExcluding`, `AgentProfileFieldValues`), the domain (`Exclusion`) and the decision-7 refusal path. Under the charter's model rules this is an outright replacement: no deprecation window and no legacy reader. Under ADR-0036's refusal of unknown keys, a pack that still authors the field is then refused at registration, and none does today. The break ships in a 0.x minor with a `### Breaking` fragment (ADR-0022) |

**ADR basis for retiring:**

- ADR-0078 decision 6 already meets the purpose;
- decision 5 forbids the only other use;
- decision 7 explicitly defers removal to "a later model pass";
- ADR-0032 contains nothing that would need it.

The relayed F4 ruling (never inherited) is consistent with this and becomes moot once the field is gone.

### Disposition

- **For the Operator:** removing the field amends ADR-0078 decision 7 and closes its "Remove `excluding`" alternative. That
  is decision D15.
- **Timing:** it fits the breaking contract minor of phase 2 (section 10), or the Mission that owns ADR-0078's pending
  amendment. It is not a new undertaking, and it needs no machinery.
- **Meanwhile:** keep it inert, with no implementation and no new tests.

| # | Decision | For | Records |
|---|---|---|---|
| D15 | Retire the agent profile's `excluding` field from the packs schema, the contract and the domain, amending ADR-0078 decision 7? | Operator | ADR-0078 decisions 5–7; ADR-0032; F4/F5 rulings (relayed); Mission `storage-profile-guarantees-01MA9NHX`; Charter PR #823 (open), which proposes retiring it |

## 15. Addendum: the Keystone rulings of 20 and 21 December, and the follow-up sequence

*Added 2026-12-21 under Op `01MABQMJSB9K1DJXE57D9GGR6V` (architect-alphonso). Records only: no code, schema, contract
or test changes.* It folds the rulings below into this page and gives the follow-up sequence. Sections 1 to 14 are kept
as written; their recommendations are read with this section, and where they differ, this section applies. Charter
main at `40c66b7e1`.

**Registers.** Three registers share letters. This section keeps them apart:

- **§9 D1 to D15** are this page's own open decisions (Wayfinder calls them KD1 to KD15).
- **D1 to D9** and **Q1 to Q8** are the dispositions and rulings of the consolidated handover of 21 December, recorded
  in Wayfinder PR #123 (open, at `b56d065`; `docs/context/architect-handover-2026-12-21-keystone-consolidated.md`).
  The handover's D1 to D9 answer §9 D1 to D9 one for one.
- **A, B and C** are the Architect's rulings of 21 December on the six gaps of Wayfinder #120
  (`docs/context/architect-rulings-2026-12-21-keystone-gaps.md` in the same PR). They accept Charter's own evaluation,
  Op `01MABHPG6NFSV28P73QN89GMMH` (synthesis on branch `ops/forward-bearings-charter`,
  `.kittify/evidence/01MABHPG6NFSV28P73QN89GMMH/synthesis.md`).
- **a1, a3, a5 and a8** are the Architect's answers 1, 3, 5 and 8 of 21 December
  (`docs/context/architect-answers-2026-12-21-keystone-reconciliation.md` in the same PR).
- **Dialog Q1 to Q9** are the answers of 21 December to nine questions Charter put, given in question dialogs in the
  Custodian Lab dispatcher session and relayed by the dispatcher (**Relayed**). They are the Architect's, except three:
  Q1 (extendable deactivation) is Charter's own resolution, and Q4 (the authored-against form) and the notice
  mechanism of Q8 are Charter's calls. They are not the handover's Q1 to Q8.

### What is now decided

| Ruling | What it says, for Charter | Standing |
|---|---|---|
| D1 | Charter owns and publishes its technical contract for each release; consumers adopt a supported release through the generated client or another instrument; a defect in the contract is corrected in Charter, not compensated for in a consumer. "A qualified released Charter RC may satisfy the present Core release journey" | Decided |
| D3, Q2, Q3 | The pack level decides nothing: not mutability, registration, precedence or resolution. Whole-pack registration is the default write and granular writes stay. Authored integrity (`open`, `extendable`, `locked`) and required presence carry the guarantees | Decided |
| D5 | Retire the universal one-relationship-per-pair rule, with no one-per-direction rule in its place. A cardinality, symmetry or acyclicity rule needs a reason in the relationship's own meaning | Decided |
| D6 | No five-value statement-authority taxonomy (#516) at present | Decided |
| D9 | Project-authored material enters through ordinary registration and activation; no synthesizer, special project-pack representation, translation or migration for 4.0.0 | Decided |
| A | "The winner is the holder that builds on every other holder (depends_on ∪ parent_pack), subject to inherited integrity." Unordered holders are a contest, settled only by an `overrides` entry from a common dependent; incomparable holders with no settling override are refused. No depth or order tie-breaks. Level ordering is removed | Decided |
| B | The required-presence floor is the union of the preset copies. It ends the `parent_pack` relaxation of decision `01M6ZCXAJ9MTTF9XJSR89F3NYG`, which is superseded. Refined by dialog Q5 and Q6, "Dependency order; applied only": dependency order decides which copy's selection applies, and the union covers only the presets the activation applied. Charter's call, not in the answer: settling a preset contest through `overrides` waits until a journey needs it | Decided; refinement Relayed |
| C | A pack read derives "modified since registered" (`registrationState`); `requireNewer` accepts restoring the matching release; granular writes return notices; ADR-0081 d9 is amended. Being built by Mission `pack-modified-since-registered-01MABJMV` (ADR-0093 to come). This page does not restate its design | Decided |
| a1, dialog Q2 | A whole replacement is an explicit override naming its target and the version it was authored against. A bare same-id redefinition is refused, with the same compose refusal as a5 and no new shape | Decided; Q2 Relayed |
| a5 | When two `overrides` entries settle one contest, the one that builds on the other wins; if neither does, the composition is refused and surfaced until a common dependent settles it | Decided |
| a8, dialog Q3, Q4 | Notice of an upstream revision is Charter's to decide. Charter's call: derived on read, plus a notice when a new upstream version is registered; no notification service. The stable id is the ULID `pack_id` (Q3). The authored-against form is a version label (Q4, Charter's call) | Decided; Q3 and Q4 Relayed |
| a3 | #826 is a 4.0.0 target, not a release condition | Decided |
| Dialog Q1 | Deactivating an `extendable` artifact is allowed. This is Charter's resolution, not the Architect's: Charter's evaluation (gap 6) and ADR-0030 d1 already allow it. Mission C's WP04 makes the ADR-0012 change | Charter's resolution, Relayed |
| Dialog Q7 | Proving that a pack is the upstream release (#773's digest) keeps waiting | Relayed |
| Dialog Q9, "Amend D6" | Replace ADR-0022 D6 and the charter's core-compatibility text outright, to match D1 | Relayed. Done in this pass; the charter text needs the Operator's acceptance at merge |

### Where §9's decisions stand

| §9 | Now |
|---|---|
| D1 | Answered by D1. ADR-0022 D6 and the charter's text are replaced in this pass (S0) |
| D2 | Answered by D2: Charter needs awareness of context, not a model of it; an activation identifies an established arrangement. K1 and K8 are read with it |
| D3 | Answered by D3, Q2, Q3 and ruling C. ADR-0065 D3 and #818's `ReadOnlyLevel` retire together in S1. K3's recommendation to retire the per-artifact writes is superseded by Q2: they stay |
| D4 | Answered by D4 and Q7. #796 continues in the breaking minor of §10 phase 2; the generic and typed paths are reconciled at their source, with no kind enum or universal body DTO |
| D5 | Answered by D5. #808 is redirected to the retirement (see "Issues" below) |
| D6 | Answered by D6. #516 is closed (see "Issues" below) |
| D7, D8 | Answered by D7 and D8. K13 is read with them; nothing in this follow-up changes Charter for them |
| D9 | Answered by D9. #452 is reframed (see "Issues" below) |
| D10 | Open, partly informed. Ruling C bears on its second half (may unreleased content keep a released `pack_version`): a modified pack shows as modified on read. Neither half is decided; whether release archives are the canonical channel stays open, with #773's proof (dialog Q7) |
| D11 | ADR-0022 D6 and the charter's text: done in this pass. Accepting ADR-0091 stays the Operator's |
| D12 | Answered by Q1, A, a1 and a5. The combination rule is dependency specificity under authored integrity, with whole replacement only by explicit override. Realized in S2 |
| D13 | Open, unchanged. The handover asks that it be checked against the rulings, not assumed resolved |
| D14 | Open, unchanged |
| D15 | Accepted and landed (#823; changelog of 2026-12-20) |

### Records in conflict

Verified against main at `40c66b7e1`; line numbers are at that revision, before this pass's notes. **Amend now** is done in this pass. **Note now** adds a short dated note that
points to the ruling and to the step that replaces the text: the record still describes what the code does, and a
record that contradicts the running code would mislead whoever reads it first. **Supersede** happens in the named
step, with the behavior change.

| Record | Where | Conflicts with | Disposition |
|---|---|---|---|
| ADR-0022 D6: "The first route switched to the service needs 1.0.0", and 1.0.0 inside the cutover | `docs/adr/0022-contract-versions-start-at-0-x.md:130-146` | D1 | Amend now (dialog Q9) |
| Charter: "Core's Python charter stays in core as the oracle"; "the oracle and core-compatibility clauses return" at incorporation | `.kittify/charter/charter.md:17-19`, `:29-32` | D1 | Amend now (dialog Q9); the Operator accepts at merge |
| PROJECT_002 carries the same clause: the directive, its tactic, the interview answer and the `charter.yaml` summary | `.kittify/charter-packs/directive/002-risk-appetite-directive.directive.yaml` (`intent`, first procedure); `.kittify/charter/charter.yaml:143` | D1 | Listed under the charter's "Known gaps", as PROJECT_001 is. Regenerating them is for the Operator to schedule |
| The roadmap and the milestones still cite the replaced D6 ("Before the first switched route") | `docs/plans/roadmap.md:65`; `docs/plans/milestones.md:102` | D1 | K14's housekeeping (§10 phase 0), not this pass |
| ADR-0065 D3 (built-in packs are not registered) and its note that "Whether D3 itself changes is the open question of #773" | `docs/adr/0065-pack-registration-replaces-the-whole-pack.md:66-67`, `:177-183` | D3, Q2, ruling C | Note now; supersede in S1. *Superseded 2026-12-21 by ADR-0094* |
| Resolution model, across levels: "the level that applies wins (ADR-0053 d6)" | `docs/architecture/resolution-model.md:175` | A | Note now; supersede in S2 |
| Resolution model: `satisfiedBy` and `overriddenBy` sorted by the winning pack's level | `docs/architecture/resolution-model.md:241` | A | Note now; supersede in S2 |
| ADR-0053 d6: "Across levels the layer merge applies (project over org over built-in)" | `docs/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions.md:119-123` | A | Note now; supersede in S2. ADR-0059 decision 3 (a layer override replaces the whole artifact) goes with it: whole replacement becomes an explicit override (a1) |
| ADR-0048, Amendment 2026-11-18: only the distribution pack settles, entries of two distribution packs are refused | `docs/adr/0048-pack-composition-and-the-named-packs-split.md:95-120` | A, a5 | Note now; superseded by a5 in S2 |
| ADR-0048 d7: the level rule (`pack_level_violation`, `LEVEL_VIOLATION`) | same file, `:170-172` | D3, A | Note now; retire in S2 |
| ADR-0048 d5: "`parent_pack` is lineage only" (already amended 2026-11-06 to an ordering edge) | same file, `:166-167` | A: `parent_pack` is a builds-on edge | Note now; supersede in S2 |
| ADR-0048 d10: an id is unique across every pack in a compose | same file, `:187-190` | A, a1 | Note now; supersede in S2 (the holder of an explicit override shares the id; a bare redefinition is refused) |
| The descriptor requires `pack_level` with `depends_on` | `contracts/packs/schemas/pack-descriptor.schema.json:57`, `:159-175`; `docs/architecture/descriptors.md:83`, `:86`; ADR-0053 d8 (`:133-134`) | D3 | Supersede in S2, in the one descriptor break. Not edited now: a schema change is out of scope here |
| "Until #358 / until #357" texts. Both issues are closed: #357 put the settled member in force (PR B), and #358 made only the distribution pack settle (ADR-0048, Amendment 2026-11-18) | `docs/architecture/resolution-model.md:91-92`, `:184`; `docs/architecture/logical-model.md:196`; ADR-0053 d5 (`:117-118`); `contracts/packs/schemas/pack-descriptor.schema.json:5`, `:86`; `site/.contextive/definitions.yaml:257` (the generated glossary entry "Overrides edge"); `docs/conformance/divergences.yaml` DIV-219 | — (stale) | Marked stale now in the prose records. The schema descriptions, the generated glossary entry and DIV-219 (read by `DivergenceRegisterTest`) are left: S2 rewrites the `overrides` description with a1 |
| C29 (winning preset by closure order; a `parent_pack` child's copy replaces its parent's) and C31 (the floor per level; a replaced copy requires nothing). C15, C17, C18, C21 and C34 order by level too | `docs/architecture/composition-and-activation-rules.md:394-398`, `:405-410`; C15 `:248`, C17 `:266`, C18 `:273`, C21 `:286`, C34 `:449` | A, B | Note now; supersede in S2 |
| ADR-0012 d1 (an `extendable` artifact may not be deactivated) | `docs/adr/0012-pack-mutability-policy.md` | Dialog Q1 | Mission C's WP04; not here |
| ADR-0081 d9 (the history is kept "for label reuse only") | `docs/adr/0081-pack-uninstall-and-the-version-order.md:135` | C | Mission C (ADR-0093); not here |
| ADR-0027 d1 (one relationship per unordered pair), ADR-0036's "The one-relationship-per-pair rule stays a domain invariant", ADR-0045 d1 (pair classes, one structural relationship per pair) | `docs/adr/0027-drg-relationship-identity-bounded-unidirectional-collapse.md:78`; `docs/adr/0036-round-trip-fidelity-is-equality-of-meaning.md:313`; `docs/adr/0045-tension-beside-the-relationships-and-nodes-keep-every-declared-field.md:78-82` | D5 | Note now; supersede in the D5 relationships Mission |

Charter's evaluation also found code that orders by level outside these records: `LayerMerge.levelWinners`, the level
filter in `PackCompositionResolver.isDistribution`, `EdgeIndexRules.java:53-82`, `EffectiveReadService.java:1100-1102`,
`GraphProjection.java:41`, and the level on each `LayerOverride` side in the contract. They go in S2.

### Sequence

```text
S0  now, in parallel ── C: Mission pack-modified-since-registered-01MABJMV (ADR-0093 to come)
                     └─ this records pass
S1  after C merges ─── retire #818's ReadOnlyLevel together with ADR-0065 D3
S2  after S1 ───────── A + B + a1 + a5, one breaking change (the descriptor breaks once)
    in parallel ─────── optional: the D5 relationships Mission, joining the same minor release
S3  after S2 ───────── the Q8 upstream-revision notice (a8)
S4  after S2 released ─ Open Packs aligns
Waiting ────────────── the proof of the upstream release (dialog Q7); gaps 4 and 5 on demand
```

- **S0. Now.**
  - **C** runs as its own Mission. This page refers to it and does not duplicate it.
  - **This records pass:**
    - ADR-0022 D6 and the charter's text replaced (dialog Q9);
    - dated notes on the records above;
    - the "Until #358 / #357" texts marked stale;
    - #516, #452 and #808 handled.
- **S1. After C merges.**
  - Retire #818's `ReadOnlyLevel` and ADR-0065 D3 together. Once C shows a modified pack on read, a built-in pack
    gets `registered` or `modified` like any other, instead of a refusal.
  - A built-in pack then registers through ordinary registration (#773's option (a); D3).
  - The `### Breaking` fragment says that #818's "a built-in pack changes only by replacing its files" no longer holds.
  - ADR-0081's read-only location check is a storage concern and stays.
  - *Done 2026-12-21, Mission `built-in-pack-registers-ordinarily-01MACS5A`
    ([ADR-0094](/adr/0094-the-pack-level-decides-no-write-registration-or-read/)).* `ReadOnlyLevel` is retired with
    ADR-0065 D3's read-only rule; the level no longer decides access (no registration, write, removal or read is
    refused because a pack declares a level); the registration result answers no level (the Operator's DC2); the
    foundation packs register as ordinary packs; a pack domain linked out of the configuration root is read-only on the
    create and the removal too. The Operator's direction of 2026-12-21 ("The
    entire pack-level concept is being retired as a driver of domain behaviour") widens S2: the level's remaining
    uses, ADR-0065 D3's kept identity clause among them (ADR-0094 decision 3), are S2's. S2's ADR is ADR-0095.
- **S2. A, B, a1 and a5 as one breaking change.** a1 changes the `overrides` shape that A's settlement reads, and a5
  is A's settler rule. Landing A first and a1 later would break the descriptor twice and need a transitional same-id
  rule that nothing calls for. Contents:
  1. Remove level ordering: `levelWinners`, the level filter in `isDistribution`, and the other places listed above.
     `LayerOverrideSide.level` leaves the contract.
  2. Retire `LEVEL_VIOLATION` (ADR-0048 d7) and the `pack_level`-with-`depends_on` requirement.
  3. The winner and the settlement follow A and a5. The refusal of an unsettled contest tells the author to declare
     `depends_on` or settle it from a common dependent.
  4. `overrides` names its target and the version it was authored against (a1), as a version label against the ULID
     `pack_id` (dialog Q3, Q4). A bare same-id redefinition is refused with the compose refusal of a5.
  5. The floor is the union of the applied presets' copies (B, dialog Q6). Which copy's selection applies follows
     dependency order (dialog Q5). Charter's call: settling a preset contest through `overrides` waits for a journey
     that needs it.
  6. Supersede the records the table assigns to S2. Rewrite C15, C17, C18, C21, C29, C31 and C34 and the
     `PackRegistrationNotices` floor text.
  7. Fixtures, example packs and contract examples change with the model ("Tests and examples carry only the canonical
     shape"). Before landing, confirm by full URN that Open Packs holds no shared ids (Charter's evaluation found
     none by id, and no `overrides` or `parent_pack`).
  - A project pack that today replaces an org pack's open artifact without depending on it becomes a refused contest.
    That is a behavior change for packs users write; the `### Breaking` fragment states it.
  - **The D5 relationships Mission, optional, in parallel.** Retire the one-per-pair rule from ADR-0027 d1, ADR-0036
    and ADR-0045 d1 and from the slot identity (`Relationship.equals`, `sameSlot`, `refuseSecondTension`). Keep a
    cardinality, symmetry or acyclicity rule only where a relationship's meaning justifies it. Delete before adding
    validation (D5). It joins S2's minor release if ready.
  - *Built 2026-12-22, Mission `composition-without-levels-01MACFJ0`
    ([ADR-0095](/adr/0095-packs-compose-by-dependency-and-a-whole-replacement-is-an-explicit-override/), Accepted
    2026-12-23; marked delivered when it lands).* The winner is the holder that builds on every other holder, by an explicit
    replacement entry; a settlement counts from a pack that builds on every contestant (a5, with DC-6's agreeing
    settlers); the floor is every governing copy in the closure (DC-2, which supersedes item 5's "applied presets").
    Widened by the Operator's ruling (R9): the pack level is retired as a concept, `pack_level` is an optional display
    label (DC-20), the descriptor is `schema_version: "2.0"` (DC-12) and `org-fragment` is `drg-fragment` (DC-21).
    The records of the table above carry their notes. S4 is drafted for Open Packs and Core in the Mission's `research/`.
- **S3. After S2.** The Q8 notice (a8). It is derived on read: the selected upstream version is newer than the
  authored-against version, or the upstream pack shows C's `modified`. A notice is also returned when a new upstream
  version is registered. There is no notification service. It generalizes ADR-0050 d24's drift warning. Restoring a
  release gives no notice.
- **S4. After S2 is released.** Open Packs follows the model: explicit overrides with authored-against versions, and
  no `pack_level` requirement. Its Python one-per-pair check retires with D5. Content work is filed in
  `spec-kitty-open-packs` (issue-tracker Rule 4); core aligns through the generated client.

**Still waiting.**

- **Proof that a pack is the upstream release** (dialog Q7): tracked in Wayfinder's
  [open decisions](https://github.com/open-kitty/wayfinder/blob/main/docs/plans/open-decisions.md#provisioning-the-foundation-pack-and-product-composition) ("Still open on pack composition"). If it is ever ruled, it is a separate member, not a fourth
  `registrationState` value. *(Re-pointed 2026-12-21: this read "#773"; #773 closes with ADR-0094, DC9.)*
- **The Charter-mediated read-only offering lifecycle** (ADR-0094, DC7 (d)): "An authorised install, replacement or
  retirement of a read-only offering is distinct from ordinary consumer editing" (Keystone D3). Nothing serves it
  yet; a foundation pack in the default deployment can be edited through the service, and only `modified` tells a
  local change from the release.
- **#773's question 4, first-start provisioning:** does Charter carry explicitly configured first-start provisioning
  itself (B6), or does the aggregator call `POST /packs` after start, with B6's guarantees stated for it?
- **#773's question 5, confirming a replacement (B6):** when a replacement release adds must-have items or locks to a
  stored activation's closure, is the impact report enough, or does the replacement need explicit confirmation
  ("never impose")?
- **Gaps 4 and 5:** pins, retained revisions and ranges (ADR-0085), and removal by a derived pack (ADR-0030 d7). Taken
  on demand, when a journey needs them.
- **§9 D10, D13 and D14.**

Issue #826 is closed, delivered by #831. Under a3, its contract carrying the requirement kinds is a 4.0.0 target, not a
release condition.

### Issues

- **#516: closed as not planned.** D6 rules out the five-value taxonomy at present.
- **#452: reframed.** It is now the ordinary registration and activation of a conforming project-authored pack (D9).
  Core's synthesizer output is no longer its target.
- **#808: redirected.** It now retires the one-per-pair rule (D5) instead of enforcing it.

Each issue carries a comment that cites the ruling. No issue was filed.
