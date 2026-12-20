# Operation Forward Bearings: next steps for spec-kitty-charter

**Op:** `01MA96SN1XXXD6PHQYGKEXKQN0`, profile `architect-alphonso`, branch `ops/forward-bearings-charter`.
Commissioned by the Custodian Lab dispatcher (dispatcher Op `01MA96N88CATPBWYS4QZTM3R8W`), 2026-12-20.

**Scope.** Research only. Nothing was implemented, and no issue, label, milestone or PR was created or changed.
Outside the Op, the only actions were read-only clones of Wayfinder (`01ab24c`), Open Packs (`89c55035`) and Core
(`0a610f50`) into scratch space, and a local run of the published rc.6 jar.

**Evidence base, as of 2026-12-20:**
- Charter `main` at `2a2fba2`.
- Wayfinder `main` at `01ab24c`, and draft PR #97.
- The tracker traces of Clear Bearings: Op `01MA792J`, comments of 2026-12-19 14:35–15:06Z, epic #361 and intake #815.
- The 19–20 Dec Op comments on #773, #796, #804 and #810.
- A run of `service-v0.1.0-rc.6` on Temurin 25.0.5 with Open Packs foundation and built-in packs.
- One reading of Core `main` at `0a610f50`.

Quotations given as the Architect's are relayed source records in Wayfinder. None is confirmed in a public record.

## Bottom line

No substantial redesign is needed. On its own, Charter works: the rc.6 jar installs, starts, answers with an empty
catalogue and reads all 19 Open Packs v0.2.1 packs (#804, reproduced here).

**A2 gates two things for Core 4.0.0**, and Charter owes its half of each:
- **A released Charter service.** Charter's half is a contract Core can pin without a known breaking fix behind it
  (R1).
- **A qualified consumer journey.** Charter's half is the installation and connection documentation (R2).

**R3 does not gate 4.0.0.** Foundation-pack *registration* is Charter's own direction (B5, B6). A2, B4 and ADR-0011 §5
keep provisioning off the 4.0.0 gate.

**Core's half is in flight, not absent.**
- Core `main` at `0a610f50` has no `[charter]` extra and no URL or token setting, and `governance_provider._ask()`
  answers `CHARTER_CLIENT_MISSING`. This rests on one reading of the code.
- Saving Grace's SG-3 PRs (spec-kitty #8317 and #8334) carry a `charter_provider.py` that calls the generated client,
  according to the evidence in #796.

## Recommendations

### R1. Settle the consumed contract before Core pins it: the #796 collision set first, then the release question

- **Need.**
  - #796 (4.0 GA milestone) is real and still on `main`. The literal `…/artifacts/mission_type/{id}` route answers
    `Artifact`, while the templated `getEffectiveArtifact` promises `EffectiveArtifactRead`.
  - Its comment of 17 Dec counts **12 such collisions** computed from the bundled contract:
    - the asset read fails too;
    - four kind bodies are dropped silently.
  - The proposed fix (18:44Z) is a breaking contract change: retire the overlapping generic item read and give its
    standing to `…/{kind}/{artifactId}/meta`. Core's provider does not call that read, so the change is cheap now and
    costly once others build on it.
  - #127's remaining reshape is a breaking cleanup: drop `Charter-Worktree` and `ServiceInfo.worktree`, and make the
    fingerprint cover pack files only. The header is still on the routes on `main`.
- **Intended outcome.**
  - The collision set is resolved by the Captain-approved proposal on #796, with a `### Breaking` entry under ADR-0022.
  - #127's remainder is folded in where it is cheap.
  - A release candidate is cut for Core to pin, by tag, commit and SHA-256 (ADR-0021 D2, amended 2026-12-17).
  - #128 is retitled, because its 14 Dec comment already scopes it to "the intended guarantees of the consumed
    contract". Its proxy-era checklist goes.
- **Why this ordering.**
  - The contract is the boundary Core adapts to (Wayfinder ADR-0004 A1). Fixing an ambiguity in it before the first
    consumer pins is the cheapest point.
  - A pin insulates Core: a later 0.x break reaches Core only when Core moves its pin. So #127 must not hold Core.
- **What this does *not* assert.** A2 says "an actual released Charter service", and `service-v0.1.0-rc.6` is a
  published release. Whether an rc is enough is the Architect's question; I read it as yes. The final-release
  conditions on #468 (#196 tag rules, #701 dependency verification) are Charter's own hygiene. They are not A2 gates.
- **Evidence.**
  - #796 and its comments of 17 Dec.
  - `contracts/charter/paths/activations_activationId_artifacts_mission_type_missionTypeId.yaml` and the templated
    `…_kind_artifactId.yaml`.
  - #127 (comment of 14 Dec), #128, #468 (comment of 19 Dec) and #768.
  - Wayfinder roadmap §3–4: "A Charter contract 1.0" is "Not on this roadmap".
- **Dependencies.** Approval of the #796 proposal. The Operator cuts the tags. Core's SG-3 provider moves to the new
  pin.
- **Consequence of deferral.** Core pins a contract with 12 known ambiguous routes. Fixing them later is breaking for
  every consumer that has started to use them.
- **Mode and timing.** Implementation, immediately. It is one small contract Mission.

### R2. Publish and qualify Charter's half of the consumer journey: install, then connect

- **Need.** B4 says "a documented and qualified manual Charter installation journey is sufficient". It is not met
  today:
  - `docs/guides/run-the-service.md` is `draft`.
  - Its pack steps use `testFixtures` example packs that exist only in a source checkout (lines 45–47, 83–89 and
    129–137).
  - Download and verification are documented only in the contributor guide (`service-build.md`).
  - No user-facing step gets the foundation pack. Open Packs publishes per-pack archives with digests, but the
    `built-in` umbrella also needs its six member packs.
  - There are no Windows steps, although Windows gates the release.
  - Nothing says how a consumer connects: base URL, token and scopes, the client wheel, and what an unavailable
    service looks like.
  - Registration is off by default (`charter.registration.enabled`). Any journey that registers must say how to switch
    it on.
- **Intended outcome.**
  - One user-facing install page, taken out of `draft`.
  - A "connect a consumer" section covering Charter's half only. Core documents its own half.
  - Recorded walk-throughs of both, on the release candidate Core pins, on the three gating platforms.
  - Whether the walk-through becomes a release job is the Operator's open question on #804. It is not a default.
    ADR-0010 leaves "adequately qualified" to the component, and DIRECTIVE_056 warns against a job that serves only
    as visible adherence. The named risk it would guard is that published assets cannot be installed by following the
    guide.
- **Stale text to correct alongside, so the journey isn't contradicted:**
  - `README.md:13-24` (rc.4 and rc.5 shown as current, "spec-kitty-open-packs") and `README.md:69`.
  - Three stale comments in `application.yaml`.
  - `docs/plans/roadmap.md`, last updated 2026-12-01, which still plans the proxy and shadow that ADR-0021 retired on
    2026-12-12.
  - The API root's missing link to `/packs`, which a client following hypermedia needs.
- **Evidence.**
  - #804's first comment (Op `01MA7Z6A`, branch `ops/install-journey-check`), whose observations 1–8 still hold. #804
    is now closed, so option C has no open home.
  - This Op's journey run.
  - `scripts/usability/quickstart.sh` exists but no workflow runs it.
- **Dependencies.**
  - R1, for the client version the connect section names.
  - Core's SG-3, for its half of the documentation.
  - The Operator's answer on what "qualified" means (#804; Wayfinder ADR-0010 Q1).
  - It does *not* depend on R3: placing the pack works today.
- **Consequence of deferral.** Core 4.0.0 cannot evidence A2's third bullet, and the gap surfaces in Core's release.
- **Mode and timing.** Qualification, starting immediately.

### R3. Foundation-pack registration: finish the D3 review B5 asked for, propose the amendment, and close the write gap now

- **Need.**
  - B5 says the standard journey "should acquire and register the foundation pack by default" and asks Charter to
    "review the rationale behind Charter ADR-0065 D3 and issue #773".
  - ADR-0065 D3 refuses every `pack_level: built-in` pack. Reproduced on rc.6: `409 registration_conflict`, from
    `PackRegistrationService.java:427-430`.
  - Charter embeds no governance (the rc.6 jar holds no `pack.yaml`), so D3 protects nothing that B5 wants protected.
- **A defect that needs no ruling.** Per-artifact writes, relationship writes and `DELETE`s have **no level guard**.
  A built-in pack placed as files accepts piecemeal edits today, and `docs/guides/compose-packs.md` overstates the
  protection (#773, comment of 19 Dec). Fix it now whatever D3 becomes, as a normal defect.
- **Intended outcome.**
  - An ADR-0065 amendment proposed along #773 option 1: register a released offering under `offering:publish` from
    its digest-checked release archive, refuse piecemeal writes to it, and replace it only as a whole and only forward
    (ADR-0081). Include sub-choice 1b, uninstall, so that B5's "alternative offerings or an initially empty catalogue"
    stays true.
  - The service keeps starting and serving with an empty catalogue, under a scenario.
  - A git or https source cannot select a subpath, and `open-kitty/open-packs` is a monorepo (`422`, 76 entries). So
    the journey names the per-pack archives; no new source feature is needed.
- **Escalate only what the Architect must decide.**
  - #773's question 1: renaming the level to `foundational`. That changes seven Open Packs packs with no deprecation
    window.
  - Question 4: whether first-start provisioning (B6) sits in Charter or in the aggregator.
  - Whether deployer-placed files remain supported (ADR-0086). #773's comment notes that Q5's "no second provisioning
    path" "can be read either way".
- **Not a Core 4.0.0 prerequisite** (A2, B4; ADR-0011 §5). Placing files stays a valid interim deployer route.
- **Evidence.**
  - #773 and its options comment (Op `01MA89ES`, branch `ops/adr-0065-d3-review`).
  - #804, observation 6.
  - Wayfinder ADR-0011 §4 (Proposed).
  - This Op's rc.6 run.
- **Dependencies.** Architect rulings on the three questions above. Open Packs, if the level is renamed.
- **Consequence of deferral.**
  - Piecemeal edits to "read-only" packs stay possible.
  - B5's default journey cannot be built.
  - Copy-the-files spreads as the habitual route.
- **Mode and timing.**
  - The write guard is an immediate implementation.
  - The amendment is a proposal now, implemented after the rulings.

## Housekeeping (already ruled, or routine; not a recommendation slot)

- **Relocate the nine "Core:" issues** (#332, #334, #337–#343) to Core's tracker, as ruled on epic #361 on 19 Dec.
  Only access is missing.
- **Restate issue-tracker rule 5**, as the same ruling asks.
- **Relabel #768's increment 1** as Charter's half. #13, #73 and #76 describe Core's work.
- **Triage #815's nine needs as needs.** Most are post-4.0.0 or Open Packs material:
  - mission-scoped doctrine, against #162;
  - action packets, against #516;
  - enforcement levels, which are Open Packs #233 and are enforced by the consumer;
  - model routing, against ADR-0080.

  None should become a 4.0.0 prerequisite.
- **Consider #813 an ordinary P2 defect.** A graph-linked template outside `missions/` is held but not served.

## Considered and deliberately not recommended now

- **#452 (Core's synthesized project pack).** Ownership is open (D-5, I-A). Re-authoring through `PUT /packs/{id}`
  already exists. Do not build a translator.
- **Later concerns, not 4.0.0:** the container image (#234), MCP transport, hosted Charter, an installer, native
  builds, establishment by interview (D-6), and template supply following the graph (#810 gap a). They belong to Open
  Reach (PR #97) or follow A2, A3, B4 and ADR-0090.

## Capabilities to preserve

| Capability | Classification |
|---|---|
| Deterministic resolution: offering, activation, effective reads, action context, consultation without a Mission (ADR-0088) | Stays. Qualify it through R2 |
| Whole-pack registration: atomic swap, forward-only version, impact check, `dryRun`, pack `DELETE` (ADR-0065, ADR-0081) | Stays. Adapt D3 (R3) |
| Operating with an empty catalogue; no embedded governance | Stays. It is the B5/B6 test |
| Contract-first generation of the server and both clients (ADR-0021 D2, amended) | Stays |
| Whole-pack round trip over Charter's example packs (PROJECT_002, ADR-0070) | Stays |
| `pack-doctor` jar | Stays |
| Jar journey on 4 operating systems, 3 of them gating (ADR-0090) | Stays |
| Scoped bearer tokens (ADR-0087) | Stays |
| The generic item read `getEffectiveArtifact` | Implementation goes. Its standing moves to `/meta`, per the #796 proposal (R1) |
| Divergence register against Core's Python charter | Stays for now. Revisit once Saving Grace removes Core's Python charter |
| `BuiltinGuard` lane predicates | Implementation goes in time. Lifecycle vocabulary is per definition (ADR-0089). Low priority |
| Strangler, shadow and switch-gate plans in `roadmap.md` and `strangler-transition.md` | Should disappear from the plans. ADR-0021 already retired them |

## Cross-repository dependencies

- **Core (open-kitty/spec-kitty).**
  - Land SG-3's provider: the `[charter]` extra and wheel pin, URL and token settings, `_ask()`, and the pointer
    writer.
  - Write Core's half of the connection guide.
  - Retire the `CHARTER_SERVICE` `serve --worktree` policy (`services/policies.py:58`) and the stale
    `pins/README.md:38-39`.
  - Resolve #8363 against the A–E boundary.
- **Open Packs.**
  - The per-pack release archives already exist (v0.2.1).
  - The `built-in` umbrella's member set must be stated.
  - The level of the seven built-in packs changes if #773 takes the rename.
  - Content needs from #815.
- **Wayfinder.**
  - ADR-0011 acceptance.
  - ADR-0007's release-conditions table shows condition 1 as "Not met", but #804 recorded it met on rc.6 with Open
    Packs v0.2.1. One of the two records is now wrong, and Core's release check will read Wayfinder.
  - ADR-0010 Q1: what "qualified" means.

## Questions for the Architect

1. **Release.** Does A2's "actual released Charter service" admit a pinned release candidate? This report reads it as
   yes.
2. **#773.** Should the built-in level be renamed? Does first-start provisioning sit in Charter or in the aggregator?
   Do deployer-placed files remain supported? The rest of option 1, including 1b, is Charter's solution design
   (B6: "The precise implementation remains a solution-design decision").
3. **Partially unreadable governance.** Is it Charter's contract that states the policy for an answer where part of
   the governance cannot be read? Must that policy be in place before the compatibility commitment?
4. **D-11.** Confirm that the contract version is Charter's.
5. **ADR-0007's conditions.** Who records that a release condition is met, and where?

## Limitations and independence

- **How the review was arranged.**
  - One Op with the architect profile synthesised the findings.
  - Three in-session subagents gathered evidence: tracker archaeology, a Wayfinder digest, and an empirical run of the
    journey.
  - An opposed-lens subagent challenged need, reopened decisions and disguised 4.0.0 prerequisites. It checked claims
    against primary sources.
- **What the opposed lens changed.**
  - It removed the claim that R3 and the housekeeping are A2 gates.
  - It demoted the tracker relocation from a recommendation.
  - It narrowed the release work to an Architect question.
  - It surfaced the write gap, the 12-collision scope of #796 and the registration-off default.
- **Independence.** Every participant is the same model family in one session, so errors may be correlated.
  - The strongest corroboration is behavioural: the rc.6 jar was rerun independently of #804 and gave the same reads
    and the same D3 refusal.
- **What was not available.**
  - Core's and Open Packs' trackers could not be read through the API (403).
  - Core #8363 and the SG-3 PRs (#8317, #8334) are known only through Core's files and #796's comments, not read
    directly.
  - No summary record of Clear Bearings exists. Its conclusions were rebuilt from issue comments.
- **Tooling.** RC9 accepted the repository. `charter context` reported that `packs/internal` and `packs/qa` were
  missing (they are not committed, and `syncPacks` was not run), but it produced the context anyway. That gap is
  known in `charter.md`.
- **Not exercised.** Docker, Windows, macOS, a git source for a single-pack repository, and any Core branch with a
  client.
