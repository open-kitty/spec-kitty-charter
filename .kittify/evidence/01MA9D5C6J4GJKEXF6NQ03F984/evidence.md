# Operation Keystone: squad evidence

Op 01MA9D5C6J4GJKEXF6NQ03F984 (architect-alphonso). Seven profile-loaded lenses, read-only, same model family, briefed by one session (BRIEF below). Each report is the lens's own words; the orchestrator's first-hand checks and adjudications are in docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md. Pinned: charter 2a2fba2, wayfinder 01ab24c, open-packs 5374705, spec-kitty 0a610f50.

## Brief

### Operation Keystone — squad brief (shared by every lens)

You are one lens of a profile-loaded research squad (open-packs `procedure:adversarial-squad-deployment`,
point-cut: ad-hoc decision). The orchestrator runs Op 01MA9D5C6J4GJKEXF6NQ03F984 (architect-alphonso).

#### The question

Do Charter's current implementation, its published contracts, its active undertakings and its planned
evolution form a coherent realisation of its *intended* architectural responsibilities? Where not, what
kind of discrepancy is each: missing capability, ambiguous decision, incompatible contract,
implementation defect, or misplaced responsibility? Where is there compensatory complexity or duplicated
domain knowledge? Not every discrepancy needs a new implementation undertaking — say so where it doesn't.

#### Checkouts (read-only; do NOT edit, stage, commit, push, comment, or open issues/PRs)

- Charter: /home/user/spec-kitty-charter (origin/main 2a2fba2). Architecture: docs/adr (0001–0091),
  docs/architecture, docs/plans, docs/development, contracts/, service/, client-java/, packs/, kitty-specs/.
  `.kittify/charter/charter.md` is the project charter. GitHub API works for this repo only:
  `gh api repos/open-kitty/spec-kitty-charter/...` (issues, pulls, releases). Open issues list is in
  /tmp/claude-0/s/578442715275/scratchpad/keystone/issues.txt.
- Wayfinder (intended architecture — the authority): /home/user/open-kitty/wayfinder (main 01ab24c).
  docs/adr (0001–0011), docs/architecture (+ domain/), docs/plans (open-decisions.md, roadmap.md,
  strategic-direction.md, charter-integration-dependencies.md), docs/context (Architect rulings,
  dispositions — e.g. architect-disposition-2026-12-19-provisioning-and-product-composition-answers.md
  = A1–A3), docs/research (operation-event-horizon, senses-of-skill-2026-12, ...).
  Local branches not on main: `pr-97` (Open Reach, docs/research/operation-open-reach-2026-12/),
  `ops/forward-bearings-dispatch` (kitty-ops/forward-bearings/forward-bearings-consolidated.md),
  `ops/forward-bearings-wayfinder`, `docs/forward-bearings-release-pointers`, `pr-90`, `pr-96`.
  Read with `git -C /home/user/open-kitty/wayfinder show <branch>:<path>`.
- Open Packs: /home/user/open-kitty/open-packs (main 5374705). Branch with orientation procedures:
  FETCH_HEAD / origin front-door/orientation-procedures (62f302f).
- Core (spec-kitty): /home/user/open-kitty/spec-kitty (main 0a610f50, shallow).
- Released artefacts (Charter GitHub releases): contract-charter-v0.2.0-rc.6 (openapi, Java client jar,
  Python wheel openkitty_charter_client-0.2.0rc6, scenarios) and service-v0.1.0-rc.6 (service jar,
  pack-doctor jar). Download only into your own scratch dir with
  `gh release download <tag> -R open-kitty/spec-kitty-charter -D <dir>`. Java and Python are available.
  Never substitute an editable source install for a released artefact; if you must, say so loudly.

#### Rules of evidence

- Wayfinder records intent; do not infer intended architecture from incumbent code.
- Keep three things apart and label each claim: CURRENT SOURCE (main), PUBLISHED RELEASE (rc.6 tags),
  PROSPECTIVE (open issues, branches, PRs, plans).
- Keep ACCEPTED decisions apart from candidate interpretations; label your interpretations.
- Cite every claim by repo + path + commit (and a quoted anchor), e.g. `charter@2a2fba2:docs/adr/0084-...md "quoted words"`.
- Verify by reading code and running existing tests/artefacts. Do not prototype changes.
- Scratch files only under /tmp/claude-0/s/578442715275/scratchpad/keystone/<your-lens>/.
- Timebox: about 30–40 minutes of work. Breadth over polish, but every finding grounded.
- Not authorised to recommend: new services, universal DTOs, duplicated validation layers, new governance
  mechanisms, additional 4.0.0 release gates. Do not touch or recommend changes to mutation-testing
  arrangements (another operation owns that). Follow the brief's naming constraint.

#### Load your profile first (route 2: self-loaded)

In /home/user/spec-kitty-charter run:
  spec-kitty agent profile show <your-profile-id>
  spec-kitty charter context --action <research|review|plan> --profile <your-profile-id>
State in your verdict which directives/tactics you applied. If it fails, say so and proceed from the
on-disk profile, stating the limitation.

#### Output

Write your full report to /tmp/claude-0/s/578442715275/scratchpad/keystone/<your-lens>/report.md and
return it as your final message too (max ~1500 words). Structure:

1. Lens + profile loaded (and what it applied).
2. Intended model for your lens (from Wayfinder/ADRs, with standing: accepted / proposed / candidate).
3. Findings, each as: `[SEVERITY] repo:path::anchor - issue - classification - recommendation`
   with SEVERITY in HIGH/MEDIUM/LOW, classification one of missing-capability / ambiguous-decision /
   incompatible-contract / implementation-defect / misplaced-responsibility / compensatory-complexity /
   duplicated-knowledge / no-discrepancy. Mark CURRENT/RELEASE/PROSPECTIVE.
4. Capabilities and guarantees to preserve.
5. Undertakings (open issues/epics/branches) in your lens: continue / redirect / reconsider, with reason.
6. Open decisions that belong to the Architect/Operator.
7. Honest concessions: where your lens does not apply or evidence is thin.
8. Verdict (one paragraph).

## Lens: domain

### Keystone — lens: DOMAIN MODELLING AND SEMANTIC RESPONSIBILITIES

#### 1. Lens and profile

architect-alphonso, action `research`. `spec-kitty agent profile show` worked (RC9 4.0.0rc9). `charter context` printed the governance directives, then raised a Charter Context Error: packs `internal` and `qa` are configured with local paths that do not exist (`packs/internal`, `packs/qa`). So I worked from the directive list, without the pack bodies. Applied: DIRECTIVE_001 (architectural integrity), 003 (decision documentation: what each record's standing is), 031 (context-aware design: bounded contexts), 032 (conceptual alignment: terminology), 044 (canonical sources: duplicated knowledge). Wayfinder is the authority on intent. Labels: CURRENT = charter@2a2fba2 / wayfinder@01ab24c / open-packs@5374705. I did not check RELEASE (rc.6).

#### 2. Intended model (Wayfinder)

- **Six things are kept apart.** Material, provision, establishment and consultation belong to the Charter domain; application and evidence do not (`wayfinder@01ab24c:docs/architecture/domain/charter-domain.md` "From intellectual material to practice"). Standing: **Decided** (14 Dec closeout).
- **Five standings:** available, selected, established, in force, applicable. "These distinctions do not prescribe five lifecycle states" (same page, Q9). **Decided.** "A selection that nobody entitled has established is a proposal."
- **Registration ≠ establishment.** "Registering an offering does not establish or activate its governance". Charter is "responsible for accepting, validating, registering and establishing governance" (`docs/context/architect-disposition-2026-12-19-provisioning-and-product-composition.md` §2). Also: "capable of operating with … an initially empty catalogue"; "Distinguish compulsory embedded governance from the provisioning of an externally authored pack" (`…-answers.md` B5). **Decided** (Architect dispositions; not yet an accepted ADR: Wayfinder ADR-0011 is "Proposed").
- **Force comes from adoption.** "Publisher authority must not be conflated with adopter authority" (`docs/context/architect-rulings-2026-12-12-afternoon-sheet-and-e7-journeys.md` J4). "An intellectual relationship does not inherently establish normative force" (`knowledge-establishment-and-guidance.md` "Relationships are not governance"). **Decided** direction. Statement-level force and the relationship vocabulary are **open** (`docs/plans/open-decisions.md` "Statement-level normative force", "The vocabulary of intellectual relationships").
- **Consultation.** Deterministic resolution of actor-declared circumstances. "Resolution is not verification." It works without an Undertaking. **Decided** (charter-domain "What Charter answers for").
- **Semantic authority.** "A component owns its technical contract. A domain responsibility owns the semantic meaning" (`docs/adr/0006-…md` D1). **Accepted.**
- **Lifecycles (Event Horizon).** "Charter provides the applicable executable definitions"; there is no universal lane vocabulary (`docs/context/architect-disposition-2026-12-17-event-horizon-intended-architecture.md`). **Ratified.**
- **Skill.** "An invocable entry point that may carry substance, refer to material, or both"; "describing an invocation is not executing it" (`open-decisions.md` "The senses of 'skill'", S1–S3). **Decided.**

#### 3. Findings

**[HIGH] charter@2a2fba2:docs/architecture/descriptors.md::"its must-have items are the required floor of every project whose closure holds the pack". Publisher-authored force binds adopters transitively. Misplaced responsibility. CURRENT.**
A governing preset is pack content, registered under A1 `offering:publish` (`docs/adr/0087-…md` D3). It makes its must-have items mandatory for any activation whose `depends_on` closure contains the pack, and `required_*` is "Derived from the packs. Never stored in the document" (`offering-and-activation.md` "Who holds what"). Live case: `open-packs@5374705:packs/internal/presets/base.yaml` "The required floor of every project whose closure holds this pack" marks 14 items `must_have: true`. So a publisher's act decides normative standing, which is what J4 forbids. Adding an unrelated pack that depends on `internal` also adopts its floor, and an adopter cannot see this in its own document. Wayfinder records the gap ("an adopter can require adoption, which is neither adopter-established force nor statement-level", open-decisions). The underlying problem: no representation of organisation-level establishment exists apart from a pack, because an activation is per project (DA-22, open). **Recommendation:** treat this as an Architect question, not an implementation task. Should organisation-level establishment become an establishment record (e.g. an org activation that project activations inherit), with presets kept as material? Until that ruling, carry no new mechanism. Make the floor's origin visible in consultation answers: the existing `appliesThrough`/standing vocabulary can say "required by preset P of pack X" (#782 is close to this).

**[MEDIUM] charter:docs/adr/0065-pack-registration-replaces-the-whole-pack.md::D3 "built-in is read-only (409 registration_conflict)". Pack level couples classification, mutability and registrability. Incompatible contract. CURRENT.**
Verified in code: `service/packs/.../PackRegistrationService.java:427-431`. The only route for a foundational pack is copying it into `<root>/packs` (`service/deployable/src/main/resources/application.yaml` "provision packs by copying them"). This contradicts B5/B6 (an installation journey *registers* the foundation pack) and the Decided "Registration, intellectual ownership, normative standing and mutability are distinct concerns". The service itself embeds no governance: a missing root "serves no packs", so the empty-catalogue requirement is met. **Recommendation:** continue #773 with option (a) or (b). Keep the immutability intent as a write rule; it is not a registration gate. The same `application.yaml` comment "no activation API yet" is stale (LOW, fold in).

**[MEDIUM] charter:docs/adr/0087-…md::D3 `activation:modify` (A3) for `selectActivationArtifact`. The word "establishment" has two meanings. Ambiguous decision. CURRENT.**
In Charter, A2 "composition and establishment" covers the choice of packs and the undoing of choices. A3 "modification" adds items to `selected`, which puts them **in force** at once. By Q9, putting an item in force is establishment. Charter's `selected` field means Wayfinder's established + in force. Charter has no proposal state; the interview and `answers.yaml` that would hold selection-before-establishment stay in Core (`offering-and-activation.md` "Who holds what"). Wayfinder allows collapsing the established and in-force states. It does not allow calling establishment "selection". **Recommendation:** no new mechanism. Record in Charter's glossary (which has no "Established" or "Registration" entry; ADR-0029 makes it Charter's to own) how `selected`, A2 and A3 map to Wayfinder's five standings, as ADR-0088 D4 already does for `ArtifactStanding`. Ask the Architect whether A3 is a delegated, additive establishment authority.

**[MEDIUM] charter:docs/adr/0027-…md::D1 "at most one, unidirectional, Relationship per component pair" / D2 "realized by upstream normalization in open-packs". Duplicated knowledge (#808). The rule itself is an implementation rule. CURRENT.**
Wayfinder states no cardinality for intellectual relationships. Its only concern is that distinct statements "must not collapse into one graph-edge semantic", and the vocabulary is open. ADR-0027 calls the rule "a deliberate normalization". Under Wayfinder ADR-0006 D1 it is Charter's **technical representation rule**, not a domain invariant. It even risks the collapse Wayfinder warns of: it forces one structural relation per pair where `refines` and `requires` might both hold. Verified: `GraphRules.RULES` carries no structural-cardinality rule (`service/packs/.../rules/GraphRules.java:81-85`). Enforcement sits in open-packs Python, which has drifted. **Recommendation:** acceptance is Charter's (B5 "accepting, validating"), so the check belongs in Charter's pack-check/registration and open-packs consumes it (DIRECTIVE_044). Sequence #808 behind one Architect question: does one-per-pair survive the relationship-vocabulary decision? Do not present it as a domain invariant.

**[MEDIUM] Interview and establishment-time selection support has no owner. Missing capability. PROSPECTIVE (#815, #768; open-decisions "Establishment by interview and synthesis": "No owner is named").** Wayfinder puts "Support for choosing among ways of working" in the Charter domain (charter-domain "Boundaries", Candidate). Core's ~8,900-line implementation is being removed. **Recommendation:** an Architect decision (Charter, or an Open Packs procedure driving Charter's interface). Charter should not build it before then.

**[LOW] charter:docs/glossary/charter/README.md::"Active charter … One active charter per project". This states a cardinality Wayfinder keeps open (DA-22). Ambiguous decision. CURRENT.** Label it "the service's record", as Wayfinder's glossary does.

**[LOW] charter:docs/adr/0091-…md::decision_status "Proposed", merged as 2a2fba2 (PR #811, 2026-12-20).** The content matches S1–S3, and the code and contract shipped. The record status trails. Its acceptance is the Architect's or Operator's.

**No discrepancy (verified on records):**

- ADR-0088 consultation without a mission, with Q9-named standings and declarations that "never establish, revoke or relax".
- ADR-0084 authority and local copy, which mirrors Wayfinder's four allocations, including the two unallocated responsibilities.
- ADR-0089: "Absent means … Charter defines none", with reads carrying the pack revision. This satisfies Event Horizon and ADR-0007 I-1.
- The cascade is opt-in ("without it the write touches the named artifact alone"). `unadoptedRequirements` names a `requires` target and does not adopt it. Relationships confer no force at read.

#### 4. Capabilities and guarantees to preserve

- Deterministic consultation with no dimension required (ADR-0088).
- An empty catalogue that serves nothing.
- The service document is authoritative and a copy never competes (ADR-0084).
- Explicit standings that never present a partial answer as the whole (`notListed`).
- Definitions are revision-identified for I-1.
- Describe, never execute: skills (ADR-0091) and guards (ADR-0054).

#### 5. Undertakings

- #773: **continue.** Decouple level from registrability.
- #808: **redirect.** Implement it as Charter acceptance once the Architect confirms the rule; frame it as representation.
- #815 and #768: **continue as triage.** The interview row waits on an owner decision.
- #782 and #783/#784: **continue.** They serve intelligibility and consultation without a mission.
- #516 (statement authority vocabulary): **reconsider.** It pre-empts the open statement-level-force decision.
- Creeds and Values #16–#23: **reconsider sequencing** against Wayfinder "Value-impact assessments" (open). I did not examine them.

#### 6. Open decisions for the Architect or Operator

1. Where organisation-level establishment lives: a governing preset in a pack, or an establishment record (J4, DA-22).
2. Whether A3 "select" is establishment, and the vocabulary that follows.
3. Whether one-per-pair survives the relationship vocabulary.
4. Who owns the interview (ADR-0007 D-6).
5. Accepting ADR-0091 and Wayfinder ADR-0011.

#### 7. Concessions

- Not run: tests and the rc.6 artefacts. Claims about code are traces at specific lines.
- I read `knowledge-establishment-and-guidance`, `collaboration-catalogue`, `information-ownership`, `guarantees` and `invariants` only through headings and targeted sections.
- The HIGH finding rests on Architect direction (J4) and a Wayfinder worklist entry. No accepted Wayfinder ADR rules on presets, and the Architect may judge that "an org pack is the org's establishment".
- The Senses of Skill and Event Horizon findings come mainly from the records; I did not trace the code.

#### 8. Verdict

Charter's consultation, authority and lifecycle-definition records (ADR-0084, 0088, 0089, 0091) are a faithful and recent realisation of Wayfinder's intent. The weak point is establishment. Charter has no concept of establishment of its own:

- an item's force comes either from an author's token or from a publisher's governing preset that binds transitively through pack closure;
- "selection" names what Wayfinder calls establishment;
- the pack level ties normative tier, mutability and registrability together, which blocks provisioning the foundation pack as the Architect ordered.

These are mostly ambiguous decisions and misplaced responsibility, not implementation defects. The remedies are an Architect ruling on org-level establishment, a terminology mapping, and an amendment to ADR-0065 D3. None needs a new service or mechanism. The one-per-pair rule is Charter's representation choice, not a domain invariant. Charter owns acceptance, so it should enforce the rule itself rather than leave it to producers, once the Architect has confirmed it.

```mermaid
classDiagram
  direction LR
  class IntellectualMaterial["Intellectual material (artifact) — Decided; authors/Open Packs"]
  class Relationship["Intellectual relationship — Decided: no force; vocabulary OPEN; one-per-pair = Charter representation rule"]
  class Pack["Pack / offering — provision; level = classification only (target, #773)"]
  class Registration["Registration — Charter accepts·validates·registers; ≠ establishment (Decided 19 Dec)"]
  class GoverningPreset["Preset — material; must-have floor = publisher force (CURRENT; conflicts J4)"]
  class Establishment["Establishment — authorised act; force set here (Decided direction); org-level OPEN"]
  class Activation["Activation document = established + in force (ADR-0084); 'selected' ≡ established"]
  class Consultation["Consultation — deterministic; standings Q9 (ADR-0088)"]
  class Answer["Applicable / inapplicable / undetermined + source"]
  class Definition["Mission type / WP lifecycle definition — supplied, revision-identified (ADR-0089)"]
  class Skill["Skill — invocable entry point, describes invocation (ADR-0091 Proposed)"]
  IntellectualMaterial "0..*" -- "0..*" Relationship
  Pack "1" *-- "0..*" IntellectualMaterial
  Pack "1" *-- "0..*" GoverningPreset
  Registration --> Pack : makes available
  Establishment --> Activation : records
  Activation --> Pack : closure (packs)
  GoverningPreset ..> Activation : floor binds via closure (disputed)
  Consultation --> Activation
  Consultation --> Answer
  Definition --|> IntellectualMaterial
  Skill --|> IntellectualMaterial
```

## Lens: datamodel

### Keystone lens: internal data model and aggregate relationships (datamodel)

#### 1. Lens and profile

Profile `java-jenny` (implementer; action review). It loaded: `spec-kitty agent profile show java-jenny` worked under rc9. `spec-kitty charter context --action review --profile java-jenny` gave the bootstrap policy summary but reported an error: packs `internal` and `qa` are missing on disk. I applied the summary's rules: the charter's model is canonical, tests use the canonical shape, every finding is handled by severity, and no PIT. I also applied the profile's focus: exception discipline, ArchUnit awareness and determinism in collections. Nothing was edited. Gradle wrote only to gitignored `build/` directories.

#### 2. Intended model

- **Wayfinder (authority, conceptual; not a data model).** Five concepts are kept apart: Available, Selected, Established, In force and Applicable (**Decided**, `wayfinder@01ab24c:docs/architecture/domain/charter-domain.md` "Five things are kept apart"). It says outright "not a data model". One authority holds what is in force for a context (**Decided**: "The Charter service is authoritative"). INV-06 says unsupported or unauthorised semantics are "refused explicitly … never silently weakened" (**Candidate**, `invariants.md`). Two questions are left to solution design: whether a narrower context gets its own activation, and whether *established* is kept apart from *in force*.
- **Charter (accepted ADRs).**
  - `Pack` is the single aggregate root, keyed by kind. The graph documents stay outside it (ADR-0037).
  - Graph documents are the only source of relationships (ADR-0064).
  - Relationship identity is the unordered pair plus the pair class: one structural relationship and one tension per pair. Breaches are "fixed upstream, never collapsed on read" (ADR-0027 D1/D2, ADR-0036, ADR-0045).
  - "The domain owns how any walk is done", with one rationale (ADR-0082).
  - The stored activation document is the authoritative active charter (ADR-0084).
  - Governance is live unless a version is pinned (ADR-0085).
  - Generated DTOs stay at the edge (ADR-0004, ADR-0006).

#### Aggregates as implemented (CURRENT, charter@2a2fba2)

```mermaid
flowchart LR
  subgraph kernel["kernel.domain (shared vocabulary)"]
    AK[ArtifactKind enum]:::k --- NK[NodeKind enum]:::k
    NK --- KT["sealed Kind types + KindTypes map"]:::k
    NK --- ET["EndpointTable EnumSets"]:::k
    REL["Relationship<br/>equals = slot (pair+class)"]:::k
    DG["DoctrineGraph<br/>(list; merge collapses first-wins, unused in main)"]:::k
    RC["RefusalCode (76 wire tokens) / CharterRefusal"]:::k
  end
  subgraph packs["packs slice"]
    PACK["Pack AGGREGATE ROOT<br/>id: PackIdentifier<br/>Map&lt;ArtifactKind,List&lt;CharterArtifact&gt;&gt;<br/>presets, assetFiles, document, violations"]
    GD["graph documents + registered.graph.yaml<br/>(outside the aggregate)"]
    CAT["PackCatalogRepository.configured()<br/>= registered pack set (no aggregate)"]
    PG["PackGraph (domain): pack-graph walks"]
    APPW["application: EdgeIndex, GraphWalk, Reachability,<br/>GovernanceWalk, ActionContextWalk, ClosureView,<br/>PackMutabilityPolicy, ClosureImpactCheck"]
    REG["Directive/Paradigm/Styleguide/Toolguide<br/>RegistrationService (per-kind copies)<br/>RelationshipRegistrationService"]
  end
  subgraph acts["activations slice"]
    AD["ActivationDocument AGGREGATE<br/>id: ActivationId (opaque, no context)<br/>PackRef[] + selected/deactivated by ArtifactKind<br/>Revision = sha256(JCS)"]
    SNAP["GraphSnapshot / ClosureSnapshot / MergedSnapshot<br/>NodeRef, ArtifactRef (copies of Urn)"]
  end
  MT["missions.domain.MissionType<br/>implements CharterArtifact"] --> PACK
  PACK -. "held beside" .- GD
  CAT --> PACK
  REG --> PACK
  REG --> GD
  PG --> CAT
  APPW --> PACK
  APPW --> GD
  AD -- "PackRef by id (live, ADR-0085)" --> CAT
  APPW -- "ClosureViewSession (1010 lines) copies" --> SNAP
  PACK -- "ActivationImpact port: activation roots" --> AD
  classDef k fill:#eef
```

#### 3. Findings

1. **[HIGH] charter@2a2fba2:service/packs/.../domain/rules/GraphRules.java::`RULES … .must(UNBOUND).must(ENDPOINT_NOT_ALLOWED).must(TENSION_CONSISTENCY)`**
   - Issue: the structural one-per-pair invariant has no rule. Registration checks the structural slot against `registered.graph.yaml` only. A tension, by contrast, is checked against the authored documents (`RelationshipRegistrationService.java` `refuseSecondTension`).
   - Contract gap: the published taxonomy still tells clients that a structural relationship is held "at most one per pair" (`KindTaxonomyReadService.HeldAs.RELATIONSHIP`).
   - Classification: implementation-defect plus incompatible-contract (the contract promises what the service does not refuse). CURRENT. This is #808.
   - Recommendation: one domain rule beside `TENSION_CONSISTENCY`, used by load, pack-check and registration. Wait for the Architect's confirmation of the relationship model, which #808 itself requires.
2. **[MEDIUM] Slot identity and tension orientation are implemented in at least five places.**
   - The places:
     - `Relationship.sameSlot/equals` (kernel).
     - `RelationshipRegistrationService.sameSlot(Relationship, RelationshipDraft)`, which re-derives the pair-and-class check.
     - `RelationshipRegistrationService.stored(...)`, the orientation rule.
     - `GraphRules.tensions`, which keys a `Set<Urn>` and has its own orientation rule.
     - `DoctrineGraph.merge`.
   - The orientation rule (held side, else the smaller URN) is written twice. A change to it can drift.
   - Classification: duplicated-knowledge. CURRENT.
   - Recommendation: one domain predicate and one orientation function on `Relationship`/draft. Fold this into the #808 work.
3. **[MEDIUM] Containers disagree on what `Relationship.equals` means.** Because `equals` means "same slot":
   - `EdgeIndex` keys edges with `IdentityHashMap` to keep every edge.
   - `DoctrineGraph`'s constructor keeps duplicates.
   - `DoctrineGraph.merge` silently drops a later edge in the same slot, first-wins. Even a different structural relation (`suggests` beside `requires`) is dropped. The kernel test `aMergedGraphKeepsTheFirstRelationshipOfEachSlot` passes.
   - `merge` has no caller in main code.
   - Classification: compensatory-complexity (identity semantics forced on a value type). The silent collapse also contradicts ADR-0036 "never collapsed on read" and INV-06. CURRENT; the collapse is latent.
   - Recommendation: delete the unused `merge`, or have it refuse. Give the domain an explicit slot key instead of overloading `equals`. Decide this together with finding 1.
4. **[MEDIUM] ADR-0082 is not delivered for artifact walks.**
   - `GraphWalk`, `Reachability`, `GovernanceWalk`, `ActionContextWalk` (1337 lines), `EdgeIndex` and `ClosureView` (1465 lines) walk or index artifact relationships in `packs.application`.
   - `PackMutabilityPolicy` and `domain.MutabilityCheck`/`ImpactCheck` remain, because slices 5–7 are open.
   - 16 `packs.domain` files still import `CharterRefusal`. ADR-0082's target is "the only refusal mapping is Rationale to CharterRefusal".
   - Classification: misplaced-responsibility. CURRENT; #636 is PROSPECTIVE.
   - Recommendation: continue #636. Give the "unowned" artifact-walk item a slice, since it is where the graph logic is largest.
5. **[MEDIUM] The kind taxonomy is held in about eight representations.**
   - Kernel: `ArtifactKind` (token, plural, activatable), `NodeKind` (token, artifactKind, a plural again, two flags), the sealed `Kind` types plus the `KindTypes` map, and `EndpointTable` EnumSets.
   - Contract: the generated `ActivatableKind`.
   - Storage: `contracts/packs/file-kinds.yaml` plus `PackFileKind`.
   - Read side: the hand-kept `ArtifactReadService.SERVED`/`LITERAL_ITEM_KINDS`.
   - Agreement tests compensate: `EndpointTableAgreementTest`, `NodeKindPluralTest` (37 cases) and a parity test.
   - Gaps leak through: `SERVED` omits `template`, so a held template is served by no endpoint (#813).
   - Classification: duplicated-knowledge and compensatory-complexity. CURRENT.
   - Recommendation: drive what the read side serves from kernel facts, as `KindTaxonomyReadService` already does ("never listed here"). Give `SERVED` a kernel fact. Do not add another parity test.
6. **[MEDIUM] Per-kind registration services are copies, against ADR-0037's "a new kind only registers itself".**
   - The Directive, Paradigm and Styleguide services differ only in names. Paradigm's javadoc calls itself "a faithful copy … kept independent per-kind (plan D5)".
   - Concurrency policy differs by path: `If-Match` is optional for an artifact write and required for a relationship. This bears on #601.
   - Classification: duplicated-knowledge. CURRENT.
   - Recommendation: one kind-keyed registration over `Pack.with`. This belongs with #636 slice 5, which rewires these services anyway.
7. **[MEDIUM] The level guard ("built-in is read-only") is inline application code.**
   - It appears three times: `PackRegistrationService.checkIdentity`, `PackUninstallService` and `PackSummaryQuery.stored`.
   - Storage-location checks also apply (`CommitStorePackWriteStore` "read-only location").
   - It is not a domain rule. #773 asks to reconsider exactly this rule.
   - Classification: duplicated-knowledge, plus an ambiguous-decision pending #773. CURRENT/PROSPECTIVE.
   - Recommendation: when #773 is ruled, express writability once, as a domain policy over `PackLevel`/location.
8. **[MEDIUM] The activation aggregate has no context identity.**
   - `ActivationId` is "opaque, minted by the service or chosen by the client". Nothing binds an activation to a project or organisation, so the service cannot answer which activation governs a context, or prevent two from doing so.
   - ADR-0084 makes the stored document authoritative but leaves "representation unchanged".
   - Wayfinder requires "an unambiguous authoritative governance provider" per project and leaves narrower contexts open.
   - Classification: ambiguous-decision (my interpretation). CURRENT.
   - Recommendation: the Architect/Operator decides whether context binding is Charter's or the client's. No implementation until then.
9. **[LOW] The slice rule produces value copies of kernel identities.**
   - `NodeRef(kind,id)` ≈ `Urn`. Its own javadoc says "The packs slice may not import it … so it names a node by Urn". `ArtifactRef` ≈ a restricted `Urn`.
   - `GraphSnapshot`/`ClosureSnapshot`/`MergedSnapshot` are copied through `ClosureViewSession` (1010 lines).
   - Domain records are named and ordered after contract schemas ("the contract's `NodeReference`/`PackPin`/`ActivationConfig`"). DTOs do not leak: ArchUnit `TRANSPORT_STAYS_IN_ADAPTER` confines `..api..` types. But the domain is shaped by the contract.
   - Classification: compensatory-complexity. CURRENT.
   - Recommendation: no new undertaking. Use the kernel `Urn` where the type is identical, opportunistically.
10. **[LOW] Defects in the issues, confirmed in current source.**
    - #675: `PerPackPolicy` still uses `Map.copyOf` (line 30), and `RelationRules.notPermitted` passes `List.copyOf(policy.byPack().keySet())`. The order is hash-salted. Classification: implementation-defect.
    - #676: `WriteFacts.referencesAfter` still exists. Edge ends and written references share one list. Classification: implementation-defect (model conflation in `PackCompositionFacts`).
    - #601: `CommitStorePackWriteStore` judges `change.revalidated()`, built before the lock (around line 275). Latent.
    - #796 (contract path shadowing) and #720 (foreign anti-pattern declared as a node) are contract and registration-shape defects. They are outside the aggregate model except that #720 shows the registration path *re-declaring foreign nodes* in `registered.graph.yaml`. That is another symptom of the graph documents sitting outside the aggregate.
11. **[LOW] A legacy reader:** `ActivationFileCodec` upgrades a stored `schemaVersion: 1` document in memory. Recorded decision DM-01M6RFGMDH859CJP3RHHF9YC3H. Classification: no-discrepancy for stored data. Note the tension with AGENTS.md "no legacy reader beside the new one". The Operator may want it retired.

#### 4. Capabilities and guarantees to preserve

- The whole-pack stage-and-swap: a refusal changes zero files.
- `Pack.with` revalidating the aggregate.
- Revision = sha256 of the JCS canonical document.
- Deterministic ordering (`PackGraph` iterative walks, insertion order).
- The served kind taxonomy derived from the kernel.
- The ArchUnit onion and transport confinement.
- Refusal of tension duplicates.
- Stale-id dropping under live governance (`StaleIds`).

#### 5. Undertakings

- **#808:** continue, after the model ruling. Also absorb finding 2.
- **#636:** continue slices 5–7. **Redirect:** give the artifact walks (finding 4) a slice. Fold finding 6 into slice 5.
- **#813:** reconsider as a symptom of finding 5. Fix by making the served set derived, not by adding `template` to a hand list.
- **#773:** continue as a decision. Implementation should consolidate finding 7.
- **#49:** continue (`SLICES` in `HexagonalArchitectureTest` is also hand-kept). Low value.
- **#675, #676, #601:** continue; they are small and in-domain. #676's fix (separate sources in `PackCompositionFacts`) is a model change. Make it with #636.
- **#404:** reconsider only after #636 slice 5–6, because it opens a fail-closed gate.
- **#720, #796:** outside the core of this lens; no view.

#### 6. Open decisions for the Architect/Operator

1. The relationship model under review (ADR-0027 reopened): structural cardinality within a pack and across packs.
2. Whether an activation is bound to a context (project or narrower) inside Charter.
3. #773: whether built-in packs become registrable.
4. Whether the activation v1 upgrade reader is retired.

#### 7. Concessions

- I read the slices, not every class. Activations, missions, profiles and routing got a lighter survey than packs and the kernel.
- No release artefact was exercised. All claims are CURRENT source unless marked otherwise.
- Wayfinder's domain model is deliberately conceptual. "Intended aggregates" therefore come from Charter's ADRs, not Wayfinder.
- The claim that a pack with two structural edges loads and is walked is #808's code trace plus my reading of `GraphRules.RULES`. I did not execute a planted pack.
- **Tests run:**
  - `:kernel:test` (DoctrineGraphTest 9/9, RelationshipTest 13/13, EndpointTableAgreementTest 5/5, NodeKindPluralTest 37/37; all pass). This confirms the silent first-wins slot collapse in `DoctrineGraph.merge` and that the kind representations are held in agreement by tests.
  - `:packs:test` (GraphRulesTest 35/35, GraphBindingTest 9+23, RelationshipRegistrationServiceTest 35/35, PackGraphWalkBoundaryTest 3/3; all pass, in about 15 minutes under contention). The suite has a tension-duplicate test (`aSecondTensionOnThePairIsDuplicated`) and no structural-duplicate test. That is consistent with #808. `PackGraphWalkBoundaryTest` guards only pack-graph walks, which is why the application-layer artifact walks (finding 4) are not caught.

#### 8. Verdict

The data model is coherent at its core:

- one kind-keyed `Pack` root;
- one kernel identity for relationships;
- a canonical, hashed activation document;
- strict onion boundaries.

It realises most of the intended responsibilities. The main discrepancies are not missing capabilities:

- one rule (structural one-per-pair) that the contract publishes and the service does not refuse (HIGH, #808);
- domain knowledge spread across copies: slot identity and orientation, the kind taxonomy, the per-kind write services and the level guard;
- graph logic that ADR-0082 places in the domain but that still lives in the application layer.

Most of these need no new undertaking. They fold into #808, #636 (with a slice for the artifact walks) and #773. The one genuinely open model question is context binding of the active charter, which is the Architect's to decide.

## Lens: contract

### Keystone lens: the REST resource model, collaboration contracts and generated clients

#### 1. Lens and profile

Profile `paula-patterns` (architecture-scout), loaded with `spec-kitty agent profile show` (RC9 4.0.0rc9) in squad-delegate mode, so no scout swarm. Directives 001, 003, 030, 032 and 041 were applied, with the tactics `anti-corruption-layer` and `paula-patterns-architecture-scout-review`: look for recurring boundary leaks, ownership confusion, machine-output contracts and drift in terms, then separate the release action from the long-term issue. **Limitation:** `charter context --action review` ran in bootstrap mode only. Packs `internal` and `qa` are absent from `.kittify/config.yaml` paths, so the full policy came from reading `charter.md` directly.

How I checked: I downloaded the rc.6 assets by asset id through the REST API and all three `.sha256` files match. I diffed the operations with a script. I installed the **released** wheel `openkitty_charter_client-0.2.0rc6` into a fresh venv and probed it against mocked HTTP answers built from the contract's own examples. I inspected the Java jar with `javap`. I started no service.

#### 2. Intended model for this lens

- **Accepted (Wayfinder):** ADR-0004 A1: "Core is the adapting consumer of the intended Charter … contracts". ADR-0006 §1: "A component owns its technical contract. A domain responsibility owns the semantic meaning that the contract expresses" (`wayfinder@01ab24c:docs/adr/0006-…md`).
- **Decision required (Wayfinder):** "Whether the Charter service's design is the intended Charter contract that Core adapts to, and where that contract is described" (`wayfinder@01ab24c:docs/plans/open-decisions.md` "The contracts Core adapts to").
- **Direction (Architect, 8 Dec):** offering, then a Charter established by selection, then active Charter and contextual activations. "Do not assume that the current persistence model, project cardinality or API terminology settles the conceptual domain model" (`wayfinder@01ab24c:docs/context/architect-direction-2026-12-08-charter-cartography.md`).
- **Collaborations (Candidate, with Decided parts):** K-1 offering, K-2 establishing, K-3 asking what applies (X-29/X-16/X-73), K-5 change, K-6 reference resolution. G-K2 "Selecting puts nothing in force" is Decided only as to the distinction. G-K4 and G-K6 say nothing is silently omitted. G-K12 says Charter is deterministic (`wayfinder@01ab24c:docs/architecture/domain/guidance-collaborations.md` "Guarantees, gathered").
- **Charter's own accepted records:**
  - ADR-0007: a REST/HATEOAS contract of record, where "a client … never builds a path from parts" (`docs/development/hypermedia-hateoas.md`).
  - ADR-0021: generated clients are Core's seam. D3 to D5 (proxy, shadow, per-operation switch) were retired on 2026-12-12.
  - ADR-0022: in 0.x a minor version may break, with a `### Breaking` entry.
  - ADR-0074 rule 88: "One item read serves every kind … A kind gets a literal path only where its body needs one".

#### 3. Findings

**Resource model (RELEASE = CURRENT for operations).** rc.6 and main have the same 72 paths and 81 operations: operationIds, methods and response codes are identical (`scripts/inv.py`). Main differs from the release only in the `SkillExpansion` change, which is marked Breaking (#807, Architect S2 and S3).

```mermaid
graph LR
  root["GET / (ApiRoot, _links)"] --> info[/info, /openapi.yaml/]
  root --> off["Offering: /offering, /offering/kinds"]
  root --> packs["/packs (register POST) · /packs/{packId} (PUT archive, GET, DELETE)"]
  packs --> reg["/pack-registrations/{id} (poll)"]
  packs --> pres["/packs/{p}/presets[/{id}]"]
  packs --> rel["/packs/{p}/relationships PUT/DELETE"]
  packs --> pa["/packs/{p}/artifacts?kind= · /{kind}/{id} (generic) · /{kind}/{id}/references"]
  pa -. "literal twins shadow {kind}" .-> pal["agent_profile · asset(+payload) · skill · routing_catalog · glossary(+terms) · mission_type(+steps, skeletons)"]
  pa --> wr["POST/PUT only for directive, styleguide, paradigm, toolguide"]
  root --> act["/activations (Collection) · /{a} (Store: PUT/DELETE)"]
  act --> est["Establishment writes: selections/{kind}/{id} · exclusions/{kind}/{id} · presets/{id}"]
  act --> eff["Effective reads: artifacts?kind= · artifacts/{kind}/{id} (generic) · references · graph · packs · skipped · tensions"]
  eff -. "6 literal twins shadow {kind}" .-> effl["agent_profile · asset · skill · routing_catalog · glossary · mission_type"]
  act --> cons["Consultation: /context (ADR-0088, env/consult) · mission-types/{m}/actions/{a}/context|prompt|profile-selection · roles/{r}/profile-selection · task-types/{t}/model-recommendation"]
  act --> voc["vocabulary/terms|taboos|contextive (YAML)"]
```

- **[HIGH] charter:contracts/charter/paths/activations_activationId_artifacts_kind_artifactId.yaml::"this templated read does not serve it". RELEASE + CURRENT.**
  - **Issue (#796):** the contract has **12 GET route collisions**. Six literal per-kind operations shadow `getPackArtifact` and six shadow `getEffectiveArtifact` (`scripts/collide.py`). This confirms Forward Bearings' "12 route collisions".
  - **Released Python wheel, `get_effective_artifact(kind="mission_type")`:** a pydantic `ValidationError` (5 missing members).
  - **Released Python wheel, `kind="agent_profile"`:** decodes **silently** as `EffectiveArtifactRead` and **drops `agentProfile`, `governance` and `lineage`**. That is a silent omission, the thing G-K4 and G-K6 rule out.
  - The `kind` description still lists `agent_profile` as served. Its `depth` parameter only affects `agent_profile`, which this operation never answers, so it is dead.
  - **Cause:** ADR-0074's rule ("literal only where its body needs one") has eroded into two addressing models over one URI template. The precedence between them is stated only in prose.
  - **Classification:** incompatible-contract.
  - **Recommendation:** choose one addressing model per item path. The smallest safe change in 0.x is to restrict `kind` to the six kinds it actually serves (an enum or pattern), with `### Breaking`. This reverses the "slug, not an enum" ruling, so it needs the operator. It is not a 4.0.0 gate: Forward Bearings H1 says Core does not call this read. Confirm that in Core.
- **[MEDIUM] charter:docs/development/rest-resource-conventions.md::"described in the contract as a string". RELEASE.**
  - **Issue (#724):** the problem is worse than the issue says. The released Python methods `get_open_api_document` and `get_activation_vocabulary_contextive` are annotated `str`, but `ApiClient.deserialize` raises `ApiException(status=0, "Unsupported content type: application/yaml")`. The two clients disagree: Java returns `String`.
  - **Classification:** incompatible-contract.
  - **Recommendation:** issue option 2 (a JSON representation by content negotiation) keeps the answers typed. Correct the issue text either way.
- **[MEDIUM] charter:contracts/charter/schemas/CharterRefusalCode.yaml::"x-refusal declares, for every code, the HTTP status". RELEASE.**
  - **Issue (#130):** all 76 codes sit in one enum. The status-to-code knowledge exists only in the `x-refusal` vendor extension, which generators ignore.
  - **Measured on the wheel:** at 404, `kind_not_found` decodes as `CharterRefusal` with the typed `CharterRefusalCode.KIND_NOT_FOUND`. At 403, `scope_missing` decodes as `Problem` with an untyped string `code`. Consumers therefore branch on the code differently depending on the status.
  - Java needs the one hand-written class, `ProblemDetails`, to read refusals at all. So each client and the provider derive refusal handling separately, and the provider also hand-mirrors the codes in `service/kernel/.../RefusalCode.java`, guarded by tests.
  - **Classification:** duplicated-knowledge.
  - **Recommendation:** continue #130 and generate per-status schemas from `x-refusal`.
- **[MEDIUM] charter:build-logic/src/main/kotlin/charter.client-java.gradle.kts::"Reads every closed object as open". CURRENT.**
  - **Issue (#133 and #128):** the compatibility policy lives in generator flags, not in the contract.
  - The published contract says DTOs are closed (`additionalProperties: false`) and that wire tokens "never change once released".
  - Both clients are generated with `enumUnknownDefaultCase` (the wheel maps an unknown code to `UNKNOWN_DEFAULT_OPEN_API`; verified). Java adds `TolerantClientNormalizer`, which opens closed objects. Both apply `REMOVE_ANYOF_ONEOF…`, which flattens the `Artifact` union into 13 optional per-kind members.
  - Every consumer must repeat these pins (`contract-consumers.md` "Generate a client").
  - **Classification:** ambiguous-decision.
  - **Recommendation:** decide #133 by an ADR-0009 amendment or `x-extensible-enum`, so the contract itself carries the openness, before #128.
- **[MEDIUM] charter:docs/development/hypermedia-hateoas.md::"it never builds a path from parts", against ADR-0021's generated clients.**
  - **Issue:** the 81 generated methods build every URL from templates, while `_links` appears 451 times in the bundle. #796 follows directly from relying on template-built URLs. Two navigation models are maintained and neither is declared the consumer contract.
  - **Classification:** compensatory-complexity.
  - **Recommendation:** a decision by the owner (§6), not new implementation.
- **[MEDIUM] charter:contracts/charter/openapi.yaml::"Its own tag, so that the :artifacts-edge module implements it in a controller". CURRENT + RELEASE.**
  - **Issue:** tags, and so the 26 generated API classes (`EffectiveSkillsApi`, `EffectiveRoutingCatalogsApi`…), mirror the service's Gradle modules (`artifacts-edge`, `missions-edge`, `profiles-edge`, `routing-edge`). They do not follow the responsibilities: offering, registration, selection and establishment, consultation.
  - Per-artifact registration exists for only 4 kinds (POST/PUT for directive, styleguide, paradigm, toolguide), so the write surface follows the build history, not the domain.
  - **Classification:** misplaced-responsibility (internal structure leaks into the public contract).
  - **Recommendation:** at the next breaking minor, retag by responsibility and drop the module rationale from tag text.
- **[MEDIUM] Wayfinder `open-decisions.md` D-F, and charter `paths/activations_activationId_selections_kind_artifactId.yaml`.**
  - **Issue:** the `Activation` resource folds Selected Charter, Active Charter and contextual activation into one store. `selectActivationArtifact` changes what is in force, while G-K2 keeps selection apart from activation.
  - **Classification:** ambiguous-decision. It belongs to the Architect (D-F and "the contracts Core adapts to"), not to an undertaking.
- **[MEDIUM] charter issue #128. PROSPECTIVE.**
  - **Issue:** its premise ("ADR-0021 D5", "through the generated client and the proxy") cites mechanisms that were retired on 2026-12-12.
  - **Recommendation:** redirect it (§5).
- **[LOW] #127. RELEASE.** It is partly delivered: the scopes from ADR-0087 are present on `charterToken`, but `Charter-Worktree` still appears 175 times and `Charter-Instance` 0 times. Rescope the issue to the header rename and the pack-only fingerprint. Classification: no-discrepancy (an undertaking in progress).
- **[LOW] Core, PROSPECTIVE.** `spec-kitty@0a610f50:src/specify_cli/core/governance_provider.py` says "Core carries no Charter client yet". Only a CI test pins the rc.5 assets. So none of the client defects above reaches Core's mainline today. Classification: no-discrepancy.
- **[no-discrepancy] Consultation.**
  - `getEffectiveConsultationContext` (ADR-0088) realises K-3 closely: stated circumstances (`env`) mark items "applicable, inapplicable or undetermined and change no item"; `notListed` and `unadoptedRequirements` report what was left out or is not adopted; asking changes nothing (G-K5, G-K6, G-K12).
  - The domain responsibility is expressed here as a resource. Preserve it.

#### 4. Capabilities and guarantees to preserve

- The consultation resource and its three-way applicability.
- Answers that are never partial, and `ETag` plus `governanceFingerprint` and `revision` on effective reads.
- Machine-readable refusal codes, with their status recorded once in `x-refusal`.
- Checksummed releases of the contract and the two clients.
- 0.x breaking changes declared through `### Breaking` fragments; the SkillExpansion change shows the discipline working.
- Additive-tolerant clients: the *behaviour* is right, only its home is wrong.

#### 5. Undertakings

- **#796:** continue, with an operator decision on the addressing model. Widen its scope to all 12 collisions and to the silent `agent_profile` loss.
- **#724:** continue, and correct the record: the Python client raises instead of reading the raw body.
- **#130:** continue. It also removes the 403 `Problem` vs 404 `CharterRefusal` split for coded refusals.
- **#133:** continue, sequenced before #128.
- **#128:** redirect. Restate the evidence checklist without the retired proxy, and tie it to the Wayfinder decision on "the contracts Core adapts to".
- **#127:** rescope to what remains.
- **#178 (field-name alignment):** continue; it is in the same lens.

#### 6. Open decisions for the Architect or Operator

1. Is the published OpenAPI *the* intended Charter contract Core adapts to (Wayfinder: "Decision required")? ADR-0004 A1 points at a target that is not yet fixed.
2. Hypermedia or generated-client templates: which one is the consumer contract? Also generic item read vs literal per-kind reads (#796 options 1 to 3), and whether the slug ruling stands.
3. D-F: is a selection not in force a resource, and does the `Activation` store record a decider and basis (G-K3, G-K9)?
4. #133: does the contract, rather than generator flags, declare enums and objects open before 1.0?

#### 7. Honest concessions

- The Java collision failure is inferred from the generated signature (`EffectiveArtifactRead getEffectiveArtifact`) and was not executed. The jar's runtime dependencies are not bundled.
- The Python probes used mocked transport fed with the contract's examples, not a live service. The journey lens covers a live run.
- I did not read every Charter ADR in full: 0002, 0019, 0056, 0071, 0076 and 0083 were checked by title and status only.
- "Mirrors internal structure" is my interpretation of the tag text. The paths themselves are mostly noun-based and responsibility-shaped.
- No finding here needs a new service, a new validation layer or a 4.0.0 gate.

#### 8. Verdict

The external resource model largely does express Charter's responsibilities. Offering, registration, an establishment store with selection, exclusion and preset sub-resources, and a deterministic consultation resource (ADR-0088) map recognisably onto K-1 to K-3. The coherence breaks at three seams.

- **Addressing:** two addressing models share one URI space. That gives 12 collisions, of which one fails loudly and one silently drops data in the released client.
- **Compatibility:** the compatibility and refusal semantics live in generator flags and vendor extensions that the clients cannot see. So the Java client, the Python client and the provider each derive them again, and the two clients already disagree on YAML answers and on 403 vs 404 refusals.
- **Structure:** tags and write coverage follow the service's module history rather than the domain.

Most of this is ambiguous decision and contract hygiene inside Charter's 0.x latitude, not missing capability. The remaining open item is the Architect's: whether this contract is the intended one Core adapts to. Until that is ruled, ADR-0004's obligation has no fixed target.

## Lens: journeys

### Keystone lens: Open Packs producer and consumer journeys, run with released artefacts

#### 1. Lens and profile

I used profile `researcher-robbie` with action `research`. `spec-kitty agent profile show` worked. `spec-kitty charter context` returned the directives but reported a **Charter Context Error**: the config names packs `internal` and `qa` under `/home/user/spec-kitty-charter/packs/`, and they are not on disk. I worked from the directives it did return:

- DIRECTIVE_003 (record decisions with their sources),
- QA_003_NO_FAKE_GREEN (the non-vacuity probes below),
- PROJECT_002,
- the purpose-before-proxy directive: I checked each guarantee by running it, not by looking at CI colour.

#### What I ran

Every artefact below is a release download.

- **Charter `service-v0.1.0-rc.6`:** the service jar and pack-doctor. SHA-256 matches `SHA256SUMS`.
- **Charter `contract-charter-v0.2.0-rc.6`:** the Python wheel `openkitty_charter_client-0.2.0rc6`, installed into a venv, and `charter-openapi.yaml`.
- **Open Packs release `v0.2.1` (2026-12-16):**
  - The tag is the newest in `ls-remote`. `v0.2.0` published nothing.
  - I took the per-pack archives `foundation`, `writing`, `testing`, `refactoring`, `architecture`, `planning-analysis`, `built-in`, `java` and `python`, all with `curl -L` from `releases/download`, and all passed their `.sha256` checks.
  - The REST release listing for open-packs is refused here (repo not attached), so I could not list the release's assets and tried names from the release workflow's naming pattern.
- **Java 25.0.5 and git 2.43.0.**

Every script, log and JSON report is under `/tmp/claude-0/s/578442715275/scratchpad/keystone/journeys/`:

- `work/pd-*.json`
- `work/consumer-run1.txt`
- `scripts/consumer_journey.py`

I stopped the service I started. Port 18080 is free.

##### Producer journey: pack-doctor rc.6 (`validate --round-trip --full`, `LC_ALL=C.UTF-8`, per `charter@2a2fba2:docs/guides/check-packs.md`)

| # | Input | Result |
|---|---|---|
| P1 | released `foundation` 3.13.0 alone | exit 0; checks PACK, CLOSURE, REFERENCES, RELATIONS, ROUND_TRIP; 0 violations; 10 `file_not_held` warnings (README and .gitkeep files) |
| P2 | main `foundation` (open-packs@5374705) | exit 0, the same report |
| P3 | the released built-in closure plus `java` (8 packs, `--config-root`) | exit 0; 0 violations; 17 warnings |
| P4 | non-vacuity: released foundation with an unknown key in DIRECTIVE_001 | exit 1: `artifact_schema_error` and `round_trip_red`. **Not vacuous.** |
| P5 | non-vacuity: a graph edge to `tactic:no-such-tactic-zz` | exit 0. This matches the documented rule ("A bare reference that no pack holds is not a problem"). |
| P6 | Core's synthesized `.kittify/charter-packs` | exit 1, 41 violations. The service refuses the same pack with the same 41 faults (parity, ADR-0083). |

##### Consumer journey: service rc.6 with the released Python client

I followed `charter@2a2fba2:docs/guides/run-the-service.md`. Registration is off by default, and the guide says so. I switched it on with `--charter.registration.enabled=true --charter.pack-sources.filesystem.enabled=true --charter.pack-sources.filesystem.root=<dir>`, taken from the guide's table. The seven built-in-level packs were **placed** in `<config-root>/packs`, because the guide says "A built-in pack is only ever placed there".

| # | Step (client call) | Result |
|---|---|---|
| C1 | `get_service_info` | `0.1.0-rc.6`; contract `0.2.0-rc.6`; packs contract `0.1.0-rc.3` |
| C2 | `get_offering` | the 7 placed built-in packs |
| C3 | `register_pack_from_source` for foundation (built-in, filesystem) | 202, then **refused 409 `registration_conflict`**: "A built-in pack is read-only; only org and project packs are registered." |
| C4 | register `java` (org, filesystem) | succeeded |
| C5 | `register_pack_from_archive` with the guide's `my-project` project pack | succeeded |
| C6 | `replace_activation` (If-None-Match `*`) over built-in, java and my-project | 201 |
| C7 | `list_pack_presets("built-in")`, then `apply_activation_preset("minimal")` | 7 applied (5 directives, 1 tactic, software-dev) |
| C8 | `select_activation_artifact` PROJECT_001 | added |
| C9 | `get_effective_action_context(software-dev, implement)` | 7 artifacts, PROJECT_001 among them |
| C10 | `get_effective_consultation_context` (implementer-ivan) | served; the profile is `inactive/not_selected`, as documented |
| C11 | `https_archive` from the Open Packs release URL, with the `.sha256` value | **succeeded**: it followed GitHub's 302 to `release-assets.githubusercontent.com` (both hosts allow-listed) |
| C12 | `git` source of `open-packs.git` at `refs/tags/v0.2.1` | **refused 422 `validation_failed`**: `entry_type '.agents/skills/...' and 75 more`. The git kind takes the whole repository as one pack, and `PackSource.path` is "For filesystem" only. |
| C13 | DELETE of a foundation artifact with `If-Match: *` | reaches the referrer check (409 `artifact_referenced`), not a level refusal. `GET /packs/foundation` answers 404 "built-in … read-only". |
| C14 | DELETE of a foundation relationship | 409 `relationship_not_registered` (guarded) |

#### 2. Intended model for this lens

- **Accepted ruling, not yet in an accepted ADR.** `wayfinder@01ab24c:docs/context/architect-disposition-2026-12-19-provisioning-and-product-composition-answers.md`:
  - B5: "The standard Charter installation journey should acquire and register the foundation pack by default … Registration is distinct from governance establishment and activation." It also says to review ADR-0065 D3 and #773.
  - A2: "A documented and qualified consumer journey for connecting Core to Charter" gates Core 4.0.0.
  - B4: a manual installation journey is enough.
- **Proposed.** `wayfinder@01ab24c:docs/adr/0011-…md` "Status: Proposed", decision 4, carries the same text.
- **Accepted in Charter.** `charter@2a2fba2:docs/guides/run-the-service.md`: "registration writes org and project packs only (ADR-0065 D3)".
- **Pin policy.** `open-packs@5374705:charter.lock.yaml` pins `service-v0.1.0-rc.6`, with both jar digests equal to the ones I downloaded.

#### 3. Findings

- **[HIGH] RELEASE · `charter@2a2fba2:docs/guides/run-the-service.md::"A built-in pack is only ever placed there"` and C3.** The released Charter cannot do what B5 asks: the foundation pack can be placed, never registered. The installation journey therefore writes Charter's storage from outside. All 7 built-in Open Packs are affected, and every org pack depends on them.
  - *Classification:* ambiguous-decision. D3 stands against B5 until the Architect rules; #773 holds the options.
  - *Recommendation:* rule #773 first, then amend ADR-0065 D3. Do not re-level Open Packs to `org`.
- **[MEDIUM] CURRENT SOURCE · `charter@2a2fba2:service/packs/src/main/java/…/ArtifactRemovalService.java::removeUnderLocks`.** No step of removal checks the pack's level. `PackUninstallService` does ("A built-in pack is read-only"). C13 shows that a built-in pack's DELETE gets past the precondition with `If-Match: *`. Open Packs content is protected only incidentally: every artifact has a referrer or is written in the graph (`requireNotAuthored`). I could not produce an actual removal.
  - *Classification:* implementation-defect. This corroborates Forward Bearings H3.
  - *Recommendation:* add the level guard that uninstall already has. No new mechanism.
- **[MEDIUM] RELEASE · Open Packs `v0.2.1` against main.**
  - `foundation` main differs from `foundation-v0.2.1.tar.gz` in 32 files, among them `directives/037-…`, `missions/research/*` and `research.mission-type.yaml`. Both declare `pack_version: 3.13.0`.
  - The service and pack-doctor cannot tell the two apart. A consumer who places "foundation 3.13.0" may get either content.
  - *Classification:* implementation-defect on the Open Packs side (the version is not bumped with the content), or ambiguous-decision if unreleased main is allowed to carry the released version.
  - *Recommendation:* settle this in Open Packs' release practice. It is not Charter work.
- **[MEDIUM] RELEASE · `PackSource.path` ("For filesystem" only) and C12.** The Charter git source cannot address one pack in the Open Packs monorepo. Core's path does: `open-packs@5374705:docs/guides/use-a-charter-pack.md` uses `subdir: packs/qa`. The one public repository that publishes packs is therefore unreachable through Charter's git kind. Release archives (C11) do work.
  - *Classification:* incompatible-contract, with two models of the source (Core's `subdir`, none in Charter's). This is duplicated knowledge of what a pack source is.
  - *Recommendation:* decide whether release archives are *the* publication channel (the Open Packs ADR 2026-10-20-1 suggests so). If they are, document git as a single-pack-repository source and add nothing. If not, add a subpath to the git kind.
- **[MEDIUM] RELEASE · Journey documentation.**
  - `open-packs@5374705:docs/guides/use-a-charter-pack.md` documents only Core's local `.kittify/config.yaml` consumption path. No Open Packs guide registers a release with the Charter service.
  - Charter's run guide uses Charter's example packs, and mentions open-packs only for presets.
  - The working journey (C1 to C11) has to be assembled across both repositories.
  - *Classification:* documentation gap. A2 and Forward Bearings H2 need it qualified.
  - *Recommendation:* add one end-to-end "release archives to activation" page, in Charter's guide or Open Packs'.
- **[LOW] RELEASE · Packs-contract compatibility is not stated in the released pack archives.** Neither `pack.yaml`, `pack-manifest.yaml` nor `<pack>-v0.2.1.source.yaml` names the packs contract (`0.1.0-rc.3`) the packs were written for. The run guide tells consumers to "take the packs from a release written for it", and only `charter.lock.yaml` in the repository records that.
  - *Classification:* documentation gap.
  - *Recommendation:* state it in the release notes, not in a new field.
- **[LOW] CURRENT · `charter@2a2fba2:docs/guides/service-build.md` line 469 against line 456.** One says "accept only https on port 443 with no redirect". The other says `max-redirects` `3`, "each target is checked again". C11 followed a 302.
  - *Classification:* documentation gap.
- **[LOW] RELEASE · Where pack-doctor warnings go.** The `summary` counts `warnings: 10`, but `problems` is empty and the warnings go to stderr only. That is documented ("they are on standard error"), but the JSON consumer gets counts it cannot see.
  - *Classification:* no-discrepancy, a small usability point.
- **[LOW] RELEASE · Typo'd graph edge targets.** A graph edge to a non-existent bare target passes `--full` (P5). This is a documented rule, so a typo in an edge target is not caught.
  - *Classification:* no-discrepancy, but a guarantee gap worth an explicit decision.
- **[HIGH for A2, scope of #452] RELEASE · Core's synthesized project pack (P6).** It is refused with 41 faults: no `pack.yaml`, unknown keys `procedures`, `anti_patterns` and `applies_to_languages`, and other type errors. The guide says Charter "has no reader for the older one".
  - *Classification:* incompatible-contract. Under the charter model rule, Core aligns.
  - *Recommendation:* continue #452 on Core's side. Charter adds no legacy reader.

#### 4. Capabilities and guarantees to preserve

- The digest-verified release jars, and Open Packs' pin of both digests.
- pack-doctor and the service give the same answer (41 = 41). Pack-doctor catches schema and round-trip faults, so it is not vacuous.
- Registration of org and project packs over filesystem, archive and `https_archive` with `sha256`; the latter works against real GitHub release URLs.
- Relationship removal is guarded to `registered.graph.yaml`.
- An activation selects nothing implicitly, and presets add to it.

#### 5. Undertakings

- **#773: continue.** It is the B5 blocker. Rule on it before 4.0.0 qualification.
- **#452: continue.** Core's side.
- **Forward Bearings H3: continue.** The level guard is corroborated in code.
- **Forward Bearings H2: continue.** C1 to C11 shows the journey works once assembled. The work is documentation and qualification, not new capability.
- **Open Packs #362: reconsider its framing.** pack-doctor rc.6 is not vacuous on real faults (P4). Check whether #362 concerns the Open Packs CI wrapper, not the jar. I did not read that wrapper.
- **#543 (exportPack): no bearing on this lens.**

#### 6. Open decisions for the Architect or Operator

1. Does B5 require amending ADR-0065 D3? Pick an option from #773: (a) or (b), with immutability kept by forbidding piecemeal writes. And does it gate 4.0.0? Forward Bearings Q4 records that the sources disagree.
2. Are release archives the canonical publication channel for Open Packs? This decides whether the git kind needs a subpath.
3. May unreleased content carry a released `pack_version`? This is an Open Packs practice question.

#### 7. Concessions

- I could not list the Open Packs release assets through the API, so I inferred asset names from the release workflow. Every one I tried downloaded and matched its digest.
- I did not run:
  - the Java client jar,
  - `scripts/usability/quickstart.sh` (it uses Charter's example packs, not the released ones),
  - Windows or macOS.
- I did not exercise Core connecting to Charter. That is Core's half of A2.
- I could not prove an actual deletion of built-in content (C13). The evidence for that finding is the code plus the absence of a refusal.
- `https_archive` worked here even though the docs say "no proxy". I cannot explain the sandbox's network path, so I make no claim about proxy behaviour.

#### 8. Verdict

With released artefacts only, the Open Packs producer journey (pack-doctor rc.6 over released `v0.2.1` packs) is green and not vacuous. The consumer journey works through to a consulted charter when registration is switched on as the guide documents: rc.6 service, released Python client, org pack registered from filesystem and from the GitHub release URL, project pack registered by archive, activation, preset, selection, action and consultation context. It has one structural gap: the foundation pack and every built-in pack can only be *placed*, which contradicts the Architect's B5. That needs a ruling on #773 and an ADR-0065 D3 amendment, not new machinery. The other gaps are:

- a missing level guard on artifact removal (a defect),
- Open Packs content drifting under an unchanged `pack_version`,
- two incompatible models of a git pack source (Core's `subdir` against Charter's whole repository),
- the journey documented in pieces across two repositories.

None of these besides the D3 ruling needs a new implementation undertaking.

## Lens: core

### Keystone: the Core integration and independent Charter consumption lens

#### 1. Lens and profile

**Lens:** the boundary between Charter, Core and other consumers.

**Profile:** `python-pedro`, loaded on route 2 (self-loaded). `spec-kitty agent profile show python-pedro` worked with RC9 4.0.0rc9. `spec-kitty charter context --action review --profile python-pedro` returned the governance list, but it also reported a "Charter Context Error": the `internal` and `qa` packs named in `.kittify/config.yaml` are missing on disk. So I read the context with that limitation.

**What I applied:**

- DIRECTIVE_010 (Specification Fidelity): I measured the code against ADR-0007 and ADR-0011, not against what the code does today.
- DIRECTIVE_034/041 (test-first, quality): I read the code paths and checked the released artefact's digest. I did not prototype anything.
- Tactic `dependency-hygiene` and `supply-chain-install-safety`: the client wheel's digest was checked against Core's `uv.lock`.
- QA_003 (no fake green): I report what I verified, not what an issue claims.

**Evidence I added:** I fetched Core's PR heads into scratch only, read-only:

- #8334 at `f868ca5d`
- #8373 at `393ee3c9`
- Saving Grace `kitty/mission-core-consumes-only-01MA3P9W` at `67324b32`, and its `-lane-a` at `859c1d69`

I downloaded the release `contract-charter-v0.2.0-rc.6` with `dl-release.sh`. The wheel's sha256 `6b95b0f9…` matches Core #8373's `uv.lock`.

#### 2. Intended model

- **ADR-0007 (accepted 2026-12-16), §1–3:**
  - Core owns interpretation, execution and native delivery.
  - Core "holds no governance model of its own" (§7).
  - "A governed project obtains its applicable definition through Charter. It must not silently fall back to local definitions."
  - D-3: absence ≠ unavailability, with "no shadow resolver".
  - I-1: the consumed definition is recorded and stays distinguishable from later governance.
- **ADR-0007 release conditions 1–4:** all "Not met" (`wayfinder@01ab24c:docs/adr/0007…md` "Release conditions").
- **ADR-0011 (Proposed, draft):**
  - "Charter shall be independently installable and useful without Core."
  - "Successful Charter integration is a release gate for Core 4.0.0" (A2).
  - Provisioning and Events do not gate 4.0.0 (A2, A3, B4).
  - "Do not acquire, pin or bundle service artefacts without an established consumer need" (A3).
- **ADR-0004 A1 (accepted):** Core is the adapting consumer of Charter's contracts.
- **Open decisions** (`docs/plans/open-decisions.md` "The contracts Core adapts to"): whether the published contract *is* the intended contract is still open. D-3a says the key that states unavailability behaviour should be owned "by the pointer schema's owner, not Core". That is a candidate assignment, not a ruling.
- **Charter:**
  - ADR-0021 is amended 2026-12-12: the proxy and the shadow are retired, and D1 "the contract is the seam" stands.
  - ADR-0022 D3: the handshake matches major.minor in 0.x.
  - ADR-0084: the service holds the authoritative Active Charter.
  - ADR-0086: the deployer decides how the service runs.
  - ADR-0087: scoped tokens.
  - ADR-0088: a Charter can be consulted without a Mission.
  - All of these are Accepted.

#### 3. Findings

1. **[HIGH] core@0a610f50:src/specify_cli/core/governance_provider.py::`_ask` "Core carries no Charter client yet" — CURRENT.**
   - **Issue:** on main, every governed consultation returns `CHARTER_CLIENT_MISSING`. Main also still ships the full local governance engine: `src/charter` has 248 modules and about 77k lines, it reads a pinned Open Packs subtree (`packs/built-in.source.yaml`), and the `charter activate/interview/synthesize/context` commands remain. In a governed project, `charter context` still answers locally beside the pointer. That is two semantic authorities, against ADR-0084 and ADR-0007 §3.
   - **Classification:** misplaced-responsibility.
   - **Recommendation:** none new. Saving Grace already removes it: lane-a `859c1d69` has 0 modules under `src/charter`, and WP08 T033 "Thin `charter context`". #8334 supplies the client. Continue both. The risk is in sequencing them at merge, not in any missing design.
2. **[MEDIUM] core@393ee3c9 (#8373):src/specify_cli/core/charter_provider.py::`render_complete` — PROSPECTIVE.**
   - **Issue:** governed guidance reaches the performer as identifiers only ("- kind id [enforcement] (pack…)"). `get_effective_action_context` is called without `include=body`, although the published client (rc.6 `activation_api.py:2283`) and `EffectiveContextArtifact.body` ("so a client assembling the context reads no item on its own (J5)") provide it. Applicability, considerations, tensions and unadoptedRequirements are dropped too. This weakens D-3's "Core delivers applicable guidance".
   - **Classification:** implementation-defect.
   - **Recommendation:** a candidate finding for #8334's own review: request `include=body` and render the bodies. No Charter change is needed.
3. **[MEDIUM] same file, `render_complete` "they are not listed" — PROSPECTIVE.**
   - **Issue:** the contract says inapplicable items "stay in artifacts: inapplicable never means out of force" (`charter@2a2fba2:contracts/charter/schemas/EffectiveConsultationContext.yaml`). Core lists them unmarked and also tells the performer they are omitted. The performer cannot tell which items are inapplicable.
   - **Classification:** implementation-defect. It also misreads Charter's force/applicability semantics.
   - **Recommendation:** fix in #8334 by marking inapplicable items. One line of rendering.
4. **[MEDIUM] charter@2a2fba2 #796 and the rc.6 contract::`getEffectiveArtifact` shadowed by `getEffectiveMissionType` — RELEASE.**
   - **Issue:** rc.6 still types `kind` as a free slug (`activation_api.py:2663`). Core works around it: "The list read, not the single-artifact read… which the client cannot read as an effective artifact" (#8373 `charter_provider.py::_write_definition`).
   - **Forward Bearings H1:** I verified it on #8334 and #8373. `get_effective_artifact` is **not called**. Core calls `getServiceInfo`, `getEffectiveActionContext`, `getEffectiveConsultationContext`, `listEffectiveArtifacts`, and `getEffectiveMissionType/Step/Skeleton`. So the pin is safe.
   - **Classification:** incompatible-contract, plus compensatory complexity in Core (list read and filter).
   - **Recommendation:** continue #796 as Charter's off-path work. Option 1 is the right fix. Under ADR-0022 D3 it is a 0.x minor, and Core's handshake then refuses the whole service until Core re-pins. That is intended, and it should be said in the release notes.
5. **[MEDIUM] core lane-a@859c1d69:src/kernel/mission_runtime_shape.py::`step_ids_declare_wp_iteration` "canonical `implement` step" — PROSPECTIVE.**
   - **Issue:** `code_producing`, which turns on the implementation-commit gate and work-package lanes, is inferred from a step *named* `implement`. The executable meaning of a step id is Core's convention. The packs and service contract do not carry it: `code_producing` appears nowhere in Charter or Open Packs. A pack author or another executor cannot learn it from the contract. This replaces the type-id table (`BUILTIN_TYPE_CAPABILITIES`, main `capabilities.py:37`), which was a better outcome than keying on `software-dev`.
   - **Classification:** duplicated-knowledge / ambiguous-decision. It is the same family as R-1 (lifecycle transfer) and Charter #338–#340.
   - **Recommendation:** no new undertaking. Saving Grace WP11 should state it as a documented convention. Whether lifecycle semantics enter the packs contract is R-1, the Architect's.
6. **[MEDIUM] core@393ee3c9:governance_provider.py `POINTER_PATH` and charter_provider.py `URL_ENV` / `CREDENTIAL_PATH_ENV` — PROSPECTIVE.**
   - **Issue:** how a workspace names its governing activation (`.kittify/charter/charter-service.json`: `activation_id`, `revision`, `on_unavailable`), and how the endpoint and token are found, are defined only in Core. Charter's guides use a bare `$id` (`docs/guides/consult-a-charter-without-a-mission.md:34`). ADR-0090 mentions the pointer only as Core's.
   - **Classification:** missing-capability or ambiguous-decision (D-3a: "the key owned by the pointer schema's owner, not Core").
   - **Recommendation:** the Architect should rule who owns the pointer schema. This is not a 4.0.0 gate.
7. **[LOW] core@393ee3c9:pins/charter-service.source.yaml — PROSPECTIVE.**
   - **Issue:** Core pins the Charter service jar with `requires_core: '>=4.0.0rc10,<5'` and a `start_args` policy, `launchable=False`. The operator's ruling of 2026-12-20 justifies it as a qualification record (C8), so it does not breach A3. But "requires_core" on a component that is "useful without Core" reads as coupling.
   - **Classification:** no-discrepancy, with a wording NIT.
   - **Recommendation:** fold the wording into #8373 if it is touched again.
8. **[LOW] charter #13, #76, #768 "Increment 1: Core CLI authoritative offering reads" — PROSPECTIVE.**
   - **Issue:** #13's body still specifies the proxy, in which "every operation starts in-process". ADR-0021 retired that on 2026-12-12. #768's first increment (offering reads) predates the 14 December closeout, which made establish-then-consult the first increment (`wayfinder charter-integration-dependencies.md` §3), and Core no longer reads the offering at all.
   - **Classification:** misplaced-responsibility (stale undertakings).
   - **Recommendation:** reconsider. See §5.

#### 4. Capabilities and guarantees to preserve

The handshake on contract major.minor before the first read, which returns `CONTRACT_MISMATCH` and never reads anyway. Also preserve:

- Bounded reads (timeout, no retries).
- Separate codes: refusal for 4xx; unavailability for 408/429, transport errors and schema errors; and defects that propagate.
- `NotEstablished` kept distinct from `Unavailable`.
- No local fallback when governed: #8373 `prompt_builder._governance_context` "nothing local is consulted in its place".
- The recorded definition, which carries activation, revision, fingerprint and pack (I-1).
- Core consumes the client Charter publishes, with the digest locked, and generates none itself (ADR-0021 amended 2026-12-17).
- Charter's scoped tokens and its "no browser, loopback Host" guard.
- ADR-0088, consultation without a Mission. It is the entry point for every non-Core consumer.

#### 5. Undertakings

- **Continue:**
  - Saving Grace (WP05–WP11), with findings 1 and 5 already in its scope through WP07 and WP08.
  - #8334 and #8373, with findings 2 and 3 as candidates for their review. Not new issues.
  - Charter #796, off the 4.0.0 path.
  - #815, needs to weigh.
- **Close with evidence when Saving Grace lands:**
  - #76 (strangler stage 4 is in effect lane-a's deletion).
  - #73 (fail-closed and fingerprint are realised in `charter_provider.py`).
  - #468 (rc.6 is a contract release Core vendors: #8373 `pyproject.toml:116`).
  - #332, #337, #342, per Forward Bearings.
- **Redirect:**
  - #452: Core's synthesizer is deleted. What remains is ADR-0007 condition 4, a route for a project's own material into Charter. That belongs to Charter and Open Packs.
  - #13: re-author as "Core consumes the published client" (done in #8373), or close.
  - #768 increment 1: replace with establish → consult → deliver.
- **Reconsider:**
  - #361 (C2–C11 assume Core reads packs).
  - #338–#341 and #343: re-author after R-1, as Forward Bearings proposes.

#### 6. Open decisions for the Architect or Operator

1. Who owns the pointer schema and the unavailability key (D-3a). Finding 6.
2. R-1: whether lifecycle and step semantics (`implement` ⇒ work packages and code) enter the packs and service contract. Finding 5.
3. Whether the published contract *is* the intended contract that Core adapts to (open-decisions, "The contracts Core adapts to").
4. Whether a contract-minor cutover that refuses the whole service (ADR-0022 D3) is acceptable for non-Core consumers, or whether 1.0.0 comes first.

#### 7. Can a non-Core consumer use Charter from the contract alone?

Mostly yes, for *reading governance*. ADR-0088 gives it `GET /activations/{id}/context`, and `include=body` returns the item texts.

What it must know that the contract does not carry:

- (a) which activation governs its workspace, plus the endpoint and the token. These live in Core's pointer and env vars, or out of band.
- (b) the #796 trap: do not call `getEffectiveArtifact` for `mission_type`.
- (c) that inapplicable items stay in force.
- (d) how to acquire a running service with a registered pack (Open Reach: "Getting a running Charter is the heavy step").

To *execute* Missions, as another CLI would, it would additionally need Core's unpublished conventions: step ids that imply work packages, lanes and code gates; lane, guard and event semantics (#338–#341); and the packs-file layout Core re-serialises the contract into (`_write_definition`).

```mermaid
flowchart LR
  subgraph Intended["Intended (ADR-0007, ADR-0011, ADR-0088)"]
    OP[Open Packs: authored material] -->|registered via Charter's journey| CH[Charter service: establish, resolve, consult]
    CH -->|published contract + generated clients| CO[Core: interpret, execute, native delivery]
    CH -->|same contract| OC[Other consumers: MCP transport (gated), portal, other CLI]
    CO -->|guidance with provenance| PF[Performers / harnesses]
    CO -->|events library, services later| EV[Events]
  end
```

```mermaid
flowchart LR
  subgraph Realised["Realised: main 0a610f50, with PRs #8334/#8373 and SG lane-a prospective"]
    OPp[Open Packs pinned subtree] -->|read in-process| CG[Core src/charter: 248 modules, resolver, interview, glossary — main only; deleted on lane-a]
    CG --> COm[Core executor]
    COm -.->|governance_provider: CLIENT_MISSING on main| X((no call))
    CH2[Charter service rc.6] -->|client 0.2.0rc6, PR only: info, action/consultation context, list, mission type/step/skeleton; NOT getEffectiveArtifact; no include=body| COp[Core charter_provider]
    COp -->|ids only| PF2[Performers]
    CH2 -.->|curl only: Bike Shed; no adapter| OC2[Other consumers]
    COm -->|library| EV2[Events]
  end
```

#### 8. Honest concessions

- I did not run Core against a live service. Every PR behaviour was read, not executed.
- Saving Grace lanes are in flight. Lane-a is one lane, so the counts may differ at merge.
- I read the Wayfinder branches (Forward Bearings, Open Reach) only for this lens.
- The python-pedro profile is an implementer's. The architectural judgements here are labelled as interpretation, and the decisions are referred to the Architect.
- I did not verify ADR-0007 condition 1 (a Charter release that reads its packs).

#### 9. Verdict

The boundary is coherent in intent, and it is converging in implementation, though not yet realised. The intended split holds: Charter decides what applies, and Core executes and delivers. Core's prospective provider (#8334/#8373) consumes only the published rc.6 client, handshakes on the contract version, fails closed with distinct codes and never calls the generic item read. Saving Grace's lane-a deletes Core's governance engine. On current main, Core still carries a complete second governance authority and cannot ask Charter at all. That is the one HIGH finding, and it is already being removed.

The remaining discrepancies are small:

- Two delivery defects in #8334 (ids without bodies; inapplicable items mislabelled).
- One Charter contract defect already filed (#796).
- Two pieces of knowledge with no owner: the workspace→activation pointer, and the executable meaning of step ids. These are the only things a non-Core consumer would have to learn outside the contract.

None needs a new undertaking. Two need Architect rulings (D-3a, R-1), and several Charter issues need closing or re-authoring.

## Lens: sequencing

### Keystone lens: integrity, assurance and evolutionary sequencing

#### 1. Lens and profile

I loaded `planner-priti` with RC9 4.0.0rc9 (`spec-kitty agent profile show`). It refers to directives 003 and 053. I applied DIRECTIVE_053 (choose the unit of work), decomposition, dependency mapping and risk-first sequencing. `charter context --action plan` printed the charter's policy summary but also an error: the packs `internal` and `qa` are missing from disk (a known gap). I worked from the on-disk charter at `charter@2a2fba2:.kittify/charter/charter.md`.

#### 2. Intended model (Wayfinder; standing given for each)

- **What gates 4.0.0 (Decided, relayed).**
  - `wayfinder@01ab24c:docs/context/architect-disposition-2026-12-19-...-answers.md` A2: "Successful Charter integration is a release gate for Core 4.0.0". Automated installation, lifecycle management and provisioning are not prerequisites. B4: a "documented and qualified manual Charter installation journey is sufficient".
  - The **newer disposition** sits only on a branch: `wayfinder@6ac3cb6 (origin research/operation-forward-bearings):docs/context/architect-disposition-2026-12-20-forward-bearings.md` §3. It says "A pinned, published Charter release candidate is acceptable", and "Foundation-pack provisioning automation is not a release prerequisite. A documented, qualified manual registration journey is sufficient". §8 commissions two Charter items: the built-in write protection and the install guidance.
- **Obligations of an integration (Accepted / accepted in direction, R-2 and R-4).** `wayfinder@01ab24c:docs/plans/roadmap.md` §3: "Resolve consequential changes before making the relevant compatibility commitment". "No particular release number is inherently required". The guarantee from Core issue 7908 is "never silently truncate governance".
- **Guarantees (Decided as direction).**
  - Applicable expectations, `docs/architecture/domain/guarantees.md`. Its breach tests: "two askers ... same reference received different answers"; "an unreachable source was reported as 'nothing applies'".
  - "Existing supported guarantees are not silently weakened".
  - assurance.md: "Guarantees outlive mechanisms".
- **Release conditions (Proposed; owner: the Architect).** `docs/adr/0007` Release conditions table: condition 1, a Charter release that reads its packs, "Not met"; condition 4, "a route for a project's own governance material", "Not met". ADR-0011 (Proposed) leaves the ADR-0065 D3 / #773 review undecided.

#### 3. Findings

**[HIGH] charter@2a2fba2:docs/plans/roadmap.md::"routes every operation through a proxy" (also milestones.md "4.x cutover", #13 body, #128 checklist).**

- Issue: Charter's own plan pages and two P1 issues still sequence work by the proxy, shadow and per-operation switch. ADR-0021 retired that approach on 2026-12-12 ("D3 to D5 retired as the target architecture").
- More of the same:
  - The "4.x cutover" milestone is closed.
  - #768's "Increment 1: Core CLI authoritative offering reads" is the offering-read-first increment that the Closeout (§3) superseded.
  - roadmap.md was last updated on 2026-12-01.
- Classification: ambiguous-decision. It disagrees with Wayfinder's roadmap §6–7. (CURRENT)
- Recommendation:
  - Retire the stale plan text. This is a documentation correction that §8 of the 20 December disposition already covers in kind.
  - Re-scope #768's increment list to the Closeout's first increment: establish, consult, deliver.
  - Close #13 and #76, or re-author them for Core.
  - No new undertaking is needed.

**[HIGH] charter@2a2fba2:docs/adr/0022-contract-versions-start-at-0-x.md::D6 "The first route switched to the service needs 1.0.0" (and #128).**

- Issue: the 1.0.0 trigger rests on ADR-0021 D5, which is retired. Wayfinder says "No particular release number is inherently required" and lists "A Charter contract 1.0" under "Not on this roadmap".
- #128's evidence list asks for "the proxy", which no longer exists. It therefore cannot be satisfied, and it cannot be falsified either.
- Classification: ambiguous-decision. (CURRENT)
- Recommendation: restate #128 as the R-4 "compatibility commitment for the intended guarantees of the consumed contract". Make it explicitly **not** a 4.0.0 gate, since the 20 December disposition accepts an rc.

**[HIGH] charter@2a2fba2:contracts/lint/README.md::"a candidate ... is never a baseline" + "`0.2.0-SNAPSHOT` with only 0.1 releases has no baseline and passes".**

- Issue: no contract, packs or service release has ever been final. Verified: the releases API shows 0 non-prerelease releases, and no tag without a suffix exists.
- Consequences:
  - `checkContractCompatibility` has never had a baseline. Breaks between release candidates are caught only by the `### Breaking` prose discipline.
  - Charter's "never go wrong #2" ("no released contract is broken incompatibly") is therefore vacuous in practice.
  - Core 4.0.0 will pin an rc whose compatibility rests only on the pin's digest.
- Classification: missing-capability. It is not a defect: the rules work as written. (CURRENT and RELEASE)
- Recommendation:
  - Do not add a gate.
  - The first final contract release after the consequential changes settle becomes the first real baseline. That is the natural moment for the R-4 commitment.
  - Because the operator ruled that #196 must precede any final tag, #196 sits on *this* path, not on the 4.0.0 path.

**[MEDIUM] Release provenance (RELEASE, verified).**

- `service-v0.1.0-rc.6` assets match `SHA256SUMS`, and each asset carries SLSA build-provenance from `service-release.yml@refs/tags/service-v0.1.0-rc.6` plus a GitHub release attestation.
- `contract-charter-v0.2.0-rc.6`: the release is immutable (`immutable: true`) and carries a release attestation (`in-toto.io/attestation/release/v0.2`). It has **no build-provenance**, and `contract-release.yml` has no attest step.
- There are no tag rulesets: only "Protect main branch" (#196 open). Immutable releases stop an existing tag being moved. They do not stop the threat #196 names: a tag pushed at a commit whose workflow drops the checks.
- Classification: missing-capability, scoped by #196. (RELEASE)
- Recommendation: continue #196 before the first final release, and note immutability in #196. Contract build-provenance is optional hygiene. It is not a gate.

**[MEDIUM] charter@2a2fba2:service/packs/.../PackRegistrationService.java:427 (D3 refusal) vs PackWriteStore / ArtifactRemovalService (no `BUILT_IN` check).**

- Issue: whole-pack registration refuses built-in packs, while per-artifact writes and deletes have no level guard. "Read-only" is claimed but not delivered.
- I confirmed this by grep only. The behaviour is corroborated by the rc.6 run in Forward Bearings.
- Classification: implementation-defect. (CURRENT and RELEASE)
- Recommendation: continue. This is commissioned in §8 of the 20 December disposition and is independent of the D3 ruling.

**[MEDIUM] #773 / ADR-0065 D3 vs B5 and "manual registration journey".**

- Issue: the 20 December wording says "registration", but under D3 the foundation pack cannot be *registered* (`409`); it can only be *placed* as files. Registration is also off by default (`RegistrationAdmission.java:163`).
- Whether placing files satisfies "a documented, qualified manual registration journey" is undecided.
- Classification: ambiguous-decision. (PROSPECTIVE)
- Recommendation:
  - Ask the Architect one yes/no question: does placement count for 4.0.0?
  - If yes, #773 proceeds as Charter's own solution design, off the path.
  - If no, #773 becomes the only Charter *code* item on the 4.0.0 path, and it should be sized now.

**[MEDIUM] Determinism and history (ADR-0085).**

- Governance is live. ADR-0085 itself says "The service as built does not yet honor this" (pins), and a `governanceFingerprint` "cannot be resolved back" to the guidance it covered.
- Breach test: "what applied to past work stays knowable". This holds only for unpinned, current answers. The code has `EffectivePromptDeterminismTest`, and the fingerprint and ETag sit on every effective read.
- Classification: missing-capability. It is declared, not hidden. (CURRENT)
- Recommendation: keep it as successor work. It is not on the 4.0.0 path (A2 needs governed execution, not reconstruction).

**[MEDIUM] Fail-closed seam.**

- Charter refuses the whole offering on one unreadable file (open question 36, still open). That fails closed but too broadly.
- Wayfinder roadmap §3 counts "what a read says when part of the offering cannot be read" among the consequential changes that come before the commitment.
- Classification: ambiguous-decision. (CURRENT)
- Recommendation:
  - Settle it in the same contract round as #796, #127, #130, #133 and #724, before #128.
  - Core's refusal handling is Core's to settle (20 December disposition §1).

**[LOW] #701 (P1) is partly delivered.**

- `gradle-wrapper.properties` now has `distributionSha256Sum`, and no workflow uses `npx --yes`.
- Still open: `verify-signatures=false`, and the JDK checksum point (unverified).
- Classification: no-discrepancy, but the tracker overstates the gap. (CURRENT)
- Recommendation: narrow #701 to the signature decision. It is a PROJECT_002 matter, not a 4.0.0 matter.

**[LOW] charter.md "What this repository is for" / "Until the service is incorporated into core ... the oracle and core-compatibility clauses return".**

- Issue: Core becomes a consumer under A2. The charter's trigger for bringing back "core-compatibility" now contradicts the accepted "Core adapts" direction (Wayfinder ADR-0004) and the retirement of Core's Python charter.
- Classification: ambiguous-decision. (CURRENT)
- Recommendation: the Operator should restate the clause. It should not come back in its old form.

**[LOW] Wayfinder disagrees with Charter on two facts.**

- Wayfinder roadmap §2 says "No service release since rc.3". In fact rc.4 was released on 17 December and rc.6 on 20 December.
- Wayfinder ADR-0007 shows condition 1 as "Not met", while Charter #804 (closed) recorded it met on rc.6.
- Classification: duplicated-knowledge. (CURRENT)
- Recommendation: the Wayfinder reconciliation commissioned in §8 of the 20 December disposition corrects both.

**[LOW] #452 (P1, slice E).**

- Issue: the refused input is Core's synthesizer output. Under "Core adapts", that is Core's to change. Charter already registers org and project packs through `PUT /packs/{id}`.
- Saving Grace retires Core's interview and synthesis (20 December disposition §4).
- Classification: misplaced-responsibility. (PROSPECTIVE)
- Recommendation:
  - Reconsider #452. Close it, or reframe it as ADR-0007 condition 4's Charter half ("a route exists"), once the Architect states condition 4's standing.
  - Do not build a translator.

#### 4. Guarantees to preserve

- Contract-first generated clients (ADR-0021 D1 and D2).
- The service's store as the authoritative active charter (ADR-0084).
- Deterministic effective reads with the fingerprint and ETag.
- Whole-pack atomic, forward-only registration (ADR-0065 and ADR-0081).
- Operation with an empty catalogue (B5).
- SHA256SUMS and build-provenance on service releases; immutable releases.
- Strict Maven dependency verification and the whole-pack round trip (PROJECT_002).
- Typed refusals: never a silent "nothing applies".

#### 5. Undertakings

- **Continue.**
  - #196 before the first final release.
  - #796 together with #127's remainder, as one contract round on `-SNAPSHOT`. **Do not cut an rc that A2 must chase**: the 20 December disposition §1 requires qualifying "the actual candidate release combination", so a mid-A2 rc forces A2 to re-qualify.
  - The built-in write guard; the install and connect guide (#804 follow-up).
- **Redirect.**
  - #768: re-scope increment 1 to establish, consult and deliver.
  - #128: restate as the R-4 commitment, not a 4.0.0 gate.
  - #468: what it has left is #196 only, so close the slice and keep #196.
  - #701: narrow to signatures.
- **Reconsider.**
  - #13 and #76: proxy-era, and Core's work.
  - #452: see above.
  - #773: Charter's solution design after the placement ruling.
  - #702: needs open-packs and Core regeneration; it cannot be done here.
- **Untouched:** mutation testing, Saving Grace, A2.

##### Recommended sequence

1. **Phase 0, now, in parallel and not blocking A2.**
   - Entry: none.
   - Work:
     - Correct the stale plans and the tracker (#768, #128, #13, #468, #701).
     - Land the built-in write guard.
     - Publish the install and connect guide against the rc that A2 pins.
   - Settles: Charter's half of A2's third bullet.
2. **Phase 1, the A2 qualification (Core-owned).**
   - Entry: Core pins rc.6 (or the rc A2 has chosen) by digest, and confirms it calls no shadowed operation.
   - Settles: the Charter gate for 4.0.0.
   - Charter adds nothing during this phase except answers to defects.
3. **Phase 2, the contract settlement.**
   - Entry: A2 has fixed its pin. Rulings on #130, #133, #724, partial-unreadable reads, #796 option 1, and #773 (if placement suffices).
   - Settles: one breaking 0.x minor that holds the consequential changes.
4. **Phase 3, the first final and the commitment.**
   - Entry: Phase 2 has landed and #196 is applied.
   - Work: cut the first final contract and service release, which becomes the first compatibility baseline. Make the R-4 commitment (#128 as restated).
   - Settles: a real "no released contract broken" guarantee, and the baseline for a successor Core's pin move.
5. **Phase 4, successor increments.**
   - Entry: Core 4.0.0 is released.
   - Work: establishment and activation (#452 reframed, D-5), honouring pins and reconstructing history (ADR-0085 D2 and D5), and #773's registration if it was deferred.

#### 6. For the Architect / Operator

1. Does file placement satisfy "manual registration journey" for 4.0.0? This decides whether #773 is on the path.
2. Does ADR-0007 condition 4 (project material route) bind 4.0.0? The 20 December §3 asks for it to be recovered.
3. Confirm that the R-4 compatibility commitment (#128) follows 4.0.0 and is not required by it.
4. Operator: restate charter.md's "core-compatibility clauses return" trigger.
5. Should ADR-0022 D6 be amended, given that its trigger, ADR-0021 D5, is retired?

#### 7. Concessions

- I did not run the rc.6 jar. Behavioural claims about D3 and the write gap rely on Forward Bearings' run plus my reading of the code.
- The 20 December disposition is relayed and sits on an unmerged Wayfinder branch.
- The JDK-checksum part of #701 is unverified.
- I did not read Core's A2 PRs (#8334 and #8373).
- A same-model session wrote this, with no opposed lens of its own.

#### 8. Verdict

Charter delivers its core integrity guarantees in released form:

- deterministic, fingerprinted resolution;
- an authoritative store;
- digest-checked and attested service releases;
- contract-first clients.

What it claims and does not deliver is narrower than its plans suggest:

- read-only built-in packs (the write gap);
- pin honouring and history reconstruction (declared gaps);
- a contract-compatibility guarantee that has never had a baseline.

Its plans disagree with Wayfinder mainly because they are stale (proxy, cutover, 1.0 before the first route). The disagreement is not substantive. The sequence that keeps to the brief's limits is: support A2 on a pinned rc now, settle the contract after A2's pin is fixed, then cut the first final release behind #196 as the true compatibility baseline. Only the meaning of "manual registration" (#773) and ADR-0007 condition 4 could put Charter code on the 4.0.0 path, and the Architect should answer both before any work is scheduled on that assumption.

## Lens: opposed

### Keystone: opposed lens (randy-reducer, action: review)

#### 1. Lens and profile

I loaded `spec-kitty agent profile show randy-reducer` (RC9 4.0.0rc9). It cites DIRECTIVE_001 (architectural integrity), 024 (locality of change), 030, 034, 025 and 041, and the semantic-compression tactics: boundary mapping, redundancy discovery, dead-weight elimination and equivalence. `charter context --action review` loaded in **bootstrap only**. It reported that packs `internal` and `qa` are missing on disk and that the policy summary was INCOMPLETE (8 of 42 bullets). I worked from the profile and from charter.md as it is on disk. What I applied: I mapped what must not change first, then named only redundancy that the evidence shows. **Bias guard.** A reducer tends to merge look-alike code, for example folding four near-identical registration services into one generic service. That would treat the symptom. In each case below I first ask whether the path should exist at all. I did not prototype, edit or run the service.

#### 2. Intended model (Wayfinder@01ab24c)

- **Decided.** Charter is "an independently useful intellectual library and a means of representing, establishing, deterministically resolving and retrieving governance". It "does not enforce" anything. Its own duties are access control, authority over its records, integrity, deterministic resolution, intelligibility and revision history. It must not become "a universal organisational authority service", "an intelligent governance decision engine", "a mandatory execution coordinator" or "a universal governance and organisational context aggregator" (`docs/architecture/domain/charter-domain.md` §"What Charter answers for").
- **Decided.** Charter is "a purely deterministic service" (same page, §"A deterministic service"). "Presentation is the consumer's" (closeout §13). Core owns execution and native delivery (ADR-0007 §1, responsibilities 4 and 5). Registration is distinct from establishment (ADR-0011 §4).
- **Charter's capabilities:** UCap-03 (select, combine and resolve what applies) and UCap-18 (hold and offer recipes), in `capabilities-and-realisations.md`. Guarantee: "Applicable expectations" (`guarantees.md`). Each answer is *apply*, *nothing applies* or *not established*, and carries its source, its force and a revision.
- **Candidate, not ruled.** The combination semantics (`open-decisions.md` §"How expectations from several contexts combine"). Statement-level force (§"Statement-level normative force": "Decision required now? No. Before force is represented beyond today's tokens").

#### 3. Findings

Measured at charter@2a2fba2. `service/` has 144,043 lines of main Java and 210,466 lines of tests. `packs/` alone is 88,358 main lines (61%), and its `infra/storage` holds 140 files. There are 20 storage kinds (each with a `*Dso/*Yaml/*Binding` set), 17 artifact kinds, 76 refusal codes, and 72 paths with 81 operations (the same counts in RELEASE `charter-openapi.yaml` rc.6). The 91 ADRs run to 23,353 lines with about 420 amendment or supersession markers; ADR-0036 has 27, 0020 has 26 and 0050 has 25.

1. **[MEDIUM]** `charter:service/packs/.../application/DirectiveRegistrationService.java::registerDirective`. The service has two write paths. Per-artifact registration (ADR-0026) covers four kinds, plus relationships and DELETE. It sits beside whole-pack replacement, which ADR-0065 D1 itself calls "**helpers** for a small change; they are not the way to bring a pack to a known state". Only the whole-pack path refuses a built-in pack (`PackRegistrationService.java:427` "A built-in pack is read-only"). The per-artifact path runs the mutability check but has no level check. That is the H3 defect that Forward Bearings relayed, and I confirmed it by reading the code, not by running it. The Directive, Paradigm and Styleguide services are 129, 130 and 129 lines and nearly identical. **Classification:** compensatory-complexity, plus an implementation defect. **CURRENT/RELEASE.** **Recommendation:** fix the defect with one guard at the shared commit seam, not one per service. Then ask the structural question: does any intended responsibility, or any named consumer, need per-artifact writes? Wayfinder names establishment authority, not authoring CRUD. Do not just merge the four services.
2. **[MEDIUM]** `charter:contracts/charter/openapi.yaml::/activations/{activationId}/artifacts/{kind}/{artifactId}`. Literal per-kind routes sit beside the generic `{kind}` route, mirrored on the pack side and the activation side. #796 found 12 route collisions. Both colliding paths are in the rc.6 release, which I verified from the downloaded asset. Generated clients fail on them (relayed: SG-3 for Python). **Classification:** incompatible-contract. **CURRENT/RELEASE.** **Recommendation:** keep one item read per scope. Under ADR-0022 the 0.x line may break, so retire the shadowed form (or take #796 option 1) and do not document around it.
3. **[MEDIUM]** `charter:openapi.yaml::…/mission-types/{missionType}/actions/{action}/context` versus `…/context` (ADR-0088). Two consultation routes run one walk (`ActionContextWalk`) for one question. #784 proposes widening the first. **Classification:** duplicated-knowledge, which risks the guarantee's breach test: "two askers about the same work at the same reference received different answers". **Recommendation:** redirect #784. Keep the consultation route and retire the mission-keyed route instead of adding a parameter to it. The issue itself asks "whether the mission-keyed route stays a separate read at all".
4. **[LOW]** `charter:contracts/charter/schemas/CharterRefusalCode.yaml`. The codes include per-kind not-found codes (`directive_not_found`, `tactic_not_found` and so on) beside `artifact_not_found` and `kind_not_found`. Each kind costs about 600 to 2,600 main lines: `Guard*` 2,565 lines with no contract schema, `RoutingCatalog*` 2,046, `Skill*` 1,976. **Classification:** compensatory-complexity, because the typed per-kind model is the multiplier. **Recommendation:** no rewrite. Add a new kind only when a named consumer needs it, and fold the per-kind not-found codes the next time that area is touched.
5. **[LOW]** `charter:service/packs/.../domain/BuiltinGuard.java`. A closed enum of one consumer's lane checks (`REVIEW_APPROVED`, `SPEC_KITTY_PRE_REVIEW` "Core's pre-review gate"). Wayfinder already classifies this as class 3, incidental coupling (`open-decisions.md` §"Responsibility leakage"). **Classification:** duplicated-knowledge. **Recommendation:** don't extend it. No move is needed now.
6. **[LOW]** `charter:client-java/`. I found no consumer in open-packs@5374705, in spec-kitty@0a610f50 `src/`, or in the Charter service. #768 puts #217 out of scope as "conveniences". Core's main does not import the Python client yet; that use is PROSPECTIVE, through Saving Grace. **Classification:** compensatory-complexity (speculative generality). **Recommendation:** keep publishing the Java client while it costs little, and invest nothing more in it until a consumer exists.
7. **[LOW]** `charter:docs/adr/0051-…`. The event registry is accepted but not built (Wayfinder's leakage table: "decided and not built"). **Recommendation:** leave it unbuilt. Events integration is successor work and does not gate 4.0.0 (Architect A3).
8. **[MEDIUM]** ADR-0012, 0063 and 0053 d6, with 0059 D3. These fix a combination rule: a layer override replaces the whole artifact, and the highest level along the closure wins. Wayfinder's combination semantics are still a Candidate ("Neither 'most restrictive wins' nor 'most specific wins' is universal"). **Classification:** ambiguous-decision. **Recommendation:** no implementation work. Record how Charter's rule corresponds to Wayfinder's six candidate rules, for the Architect. Concession: the levels do realise the Decided rule that "a project-level preference cannot silently relax an organisational obligation".
9. **[HIGH]** `charter#516`, PROSPECTIVE. Authors would tag each statement INVARIANT, REQUIRED and so on. Its stated goal is Core's "action-packet compiler". Wayfinder: "force is established by whoever adopts, and an author's conviction is not force", and the decision is required "before force is represented beyond today's tokens". Presentation is the consumer's. **Classification:** ambiguous-decision and misplaced-responsibility. **Recommendation:** hold the issue until the Architect rules on statement-level force.
10. **[MEDIUM]** `charter#815`, PROSPECTIVE. Several rows would place in Charter things the decisions put elsewhere:
    - #3896 and #5210 (the compiled action packet) are presentation or native delivery, which belong to the consumer or to Core under ADR-0007 responsibility 5.
    - #1049 asks for model choice to be "recorded for audit", which is operational history.
    - #1041 asks to export governance to an enforcement substrate; enforcement stays client-side.

    **Classification:** misplaced-responsibility. **Recommendation:** in triage, keep #5209 only as surfacing a conflict as "not established". Decline the other rows or return them to Core.
11. **[MEDIUM]** The direction to move the glossary pipeline, the interview and SPDD to Charter (Forward Bearings consolidated §3, branch `ops/forward-bearings-dispatch`). In Core, `src/glossary` is 6,383 lines, among them `chokepoint`, `strictness` and `should_block`: it observes work and blocks it, which is enforcement. The synthesizer is 9,072 lines. The interview keeps an "intelligent, adaptive character", while Charter is "purely deterministic". SPDD writes blocks into project templates, which is execution. **Classification:** misplaced-responsibility if any of these goes into the Charter *service*. **Recommendation:** the content goes to Open Packs. The interview becomes an Open Packs procedure that drives Charter's establishment interface (governance-transfer research R-6). The pipeline stays with the consumer or retires.
12. **[MEDIUM]** Values and Creeds `charter#21` and `#23`, PROSPECTIVE. They add a ranking function and a stability probe. The epic was re-scoped on 12 November, before the 14 December direction: "Do not introduce … an automated judgement mechanism", and decision support is legitimate where it is "optional consumer-side". **Classification:** ambiguous-decision. **Recommendation:** keep #20 (the value-set kind) and #22 (the creed on the charter), which hold Charter's own material. Take #21 and #23 out of the service roadmap (research-only, or retire them), and re-scope the #16 epic against the 14 December direction.

#### 4. To preserve

- Deterministic resolution, and consultation without a Mission (ADR-0088).
- Whole-pack registration that is atomic and fully replaces the pack (ADR-0065 D1).
- Round-trip equality of meaning (ADR-0036). It gives "what is returned is what was established".
- Mutability levels (ADR-0012/0063).
- Scoped tokens and four authorities over Charter's own operations (ADR-0087), which are Charter's "access control".
- Live governance with pinning (ADR-0085), as Wayfinder intends.
- The single validation module and the pack-doctor jar (ADR-0075), which keep Open Packs from re-implementing the validation rules (but see #808).
- `_links` (ADR-0007/0019), which serve progressive disclosure under closeout §13.
- Model routing as advice (ADR-0080), which Wayfinder classes 1 and 5.

#### 5. Undertakings

- **#768:** continue, narrowed to increment 1 and establishment. It retires Core's own `src/charter`: 77,154 lines in 248 files that still exist at 0a610f50. That is the real duplication in the ecosystem.
- **#783:** continue, high value. Outside a mission an actor is told "0 items" although the project established governance (relayed from the Open Door evidence note). This is missing-capability against the guarantee.
- **#782:** continue. It is additive and is K-3's "why".
- **#781:** continue as a design, kept to the existing facet grammar. Add no new condition language.
- **#784:** redirect (finding 3).
- **#809:** continue, preferring a preset (existing mechanism) over a new edge kind.
- **#543:** reconsider. No intended responsibility needs it, because local copies are "not allocated"; defer it.
- **#516:** hold.
- **#815:** triage as in finding 10.
- **#21 and #23:** reconsider.
- **#773:** goes to the Architect (section 6).
- **#796:** do it, by retirement.

#### 6. For the Architect or Operator

- B5 against ADR-0065 D3 (#773).
- Statement-level force, before #516.
- An owner for the interview (D-6).
- Whether Charter's combination rule (finding 8) is accepted as the first realisation of the Candidate rules.
- Whether per-artifact writes have a consumer need (finding 1).

#### 7. Concessions

**I do not find architectural incoherence in the responsibilities.** Wayfinder's own leakage review found "nothing … that executes, tracks, verifies or records operational work". Most of the mechanisms I was asked to challenge are justified by a Decided duty: tokens, levels, round trip, activation, validation module and HATEOAS. The recurring discrepancies have three sources:

- surface redundancy (findings 1 to 3), which produces defects;
- decisions that are still open (findings 8 and 9, #773);
- content gaps (#783, #809).

That is the normal cost of moving fast, apart from the redundant surfaces, which keep coming back. Limits on this review:

- The line counts are not complexity measures.
- The amendment counts come from a regex.
- The Java-client search covered main branches only.
- The finding 1 defect was read in code, not run.
- The charter context loaded only partially.

#### 8. Verdict

Charter is not a second Core today, and its intended responsibilities hold. Its weight is concentrated in a typed, per-kind pack store. That store buys integrity at a high cost per kind. I would keep it and stop adding kinds without a named consumer. The real redundancy is on the surface: two write paths, colliding item reads and two consultation routes. Retiring a path, not consolidating code, removes these and the defects they produce. The risk lies ahead. #516, part of #815, the Values ranking and any move of the interview, glossary pipeline or SPDD into the service would take Charter past its Decided boundary toward the "intelligent governance decision engine" or the "aggregator" it must not become. Hold those, continue #783, #782 and #768 increment 1, and resolve #796 by retirement. The minimal Charter that still meets the guarantees has five parts:

- an offering store fed by whole-pack registration;
- activation (selection and establishment, with levels and required items);
- one consultation read that answers *apply*, *nothing applies* or *not established*, with source, force and revision;
- item reads;
- access control and revision history.

## Accuracy review of the synthesis (reviewer-renata) and dispositions

One reviewer, profile-loaded, read-only, after the synthesis was written. It checked 34 quotations (33 held), the
standing labels, the constraints and synthesis fidelity. Every finding was dispositioned:

| Finding | Severity | Disposition |
|---|---|---|
| §11 row misstated the relayed 20 Dec §7 issue numbers | MEDIUM | accepted: the row is split per §7, marked relayed, "after R-1" labelled Interpretation, #361 given its own row |
| Silent severity downgrades (sequencing HIGHs; opposed #516 HIGH) | MEDIUM | accepted: divergence notes added to K14, K15, K17; also #452 (journeys HIGH) in §11 |
| Two MEDIUM lens findings dropped (combination rule; fail-closed breadth) | MEDIUM | accepted: added as K19, K20 and decisions D12, D13 |
| Q9 "is a proposal" sentence attributed to the closeout record | LOW | accepted: cited as Wayfinder's own reading in charter-domain.md |
| K15 "disposition accepts" not marked relayed | LOW | accepted: quotes the disposition's wording, marked relayed |
| Independence stated flatly | LOW | changed: describes the actual relationship and cites the relayed §9 |
| K12 lost "are not listed" contradiction; wrong function name | LOW | accepted: verified at #8373 393ee3c9 and corrected |
| K3 dropped the purpose-before-proxy question and the Java client consumer point | LOW | accepted: carried as questions, not work |
| K1 18 vs 19 unexplained | NIT | accepted: base.yaml is internal's only must-have preset; the difference is stated as untraced |
| Phase 4 build-provenance criterion unattributed | NIT | accepted: labelled as the sequencing lens's and this assessment's recommendation |

The reviewer reported Charter HEAD as 956ec7184; the working tree was checked afterwards and was unchanged
(branch op/keystone-charter-coherence at 2a2fba2).
