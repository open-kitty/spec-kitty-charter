# Research: the pack-authoring loop

Gathered on 2027-01-01, before the specification.

## Decisions

- **#939 is out of scope** (Operator, 2027-01-01). PR #940 (ADR-0106) and PR #942 deliver it. Specifying it here
  would do the work twice. The Mission covers #918, #543, #813 and #943.
- **The optional 304 on `getPack` in #943 is left out.** Standing rulings exclude it (finding 2 below).

## Plan-point findings (2027-01-02)

- **The gate rates an added response enum value as an error** (`oasdiff checks`, 1.32.1: `response-property-enum-value-added`).
  A new shared refusal code or a new served kind therefore forces 0.4. New operations, headers, media types and `_links` keys do
  not.
- **No release from a side branch.** `service-release.yml` refuses a tag on a commit that is not an ancestor of `origin/main`.
- **A dry run takes the registry lock** (`PackRegistrationService.register` calls `store.exclusively` in both modes), and its
  decisive steps throw at the first refusal (`decide`).
- **A single-item write has no version rule** and reports only the faults it adds (`PackCommitStore.requireNoNewViolation`).
- **Templates are already named in the reference lists**, without a link (`ReferencedArtifact.yaml`).
- The open questions of the discovery are answered in [plan.md](plan.md), D1 to D10 and the release decision.

## Plan-point review (2027-01-02)

Three in-session subagents, in parallel, read-only, each told to refute one part of the first draft (`docs(mission): plan the
pack-authoring loop`): the contract and release, the checks, the download and templates. Limits: the same model family as the
author; the code findings come from reading, not running; the gate was run on scratch specs. The runner checked the claims about
ADR-0087, ADR-0100, the release guide and PR #942.

| Severity | Finding | Handled |
|---|---|---|
| HIGH | The template path shares an address with the generic item read; ADR-0100 decision 8 forbids another schema there | D8: `/templates/` |
| HIGH | A Mission Type's template and a pack-level one cannot be told apart by identity | D8: one read serves both |
| HIGH | The release guide says "Patch: fixes only", against ADR-0022 D2 | Release decision |
| HIGH | ADR-0087 gave judged uploads the publishing scope, and the plan did not say it reverses that | IC-05, IC-06 |
| HIGH | An item archive loses its top directory, and its overlay trips the manifest gate | D2 |
| HIGH | Most kinds have no single-item write, and that write ignores a changed `pack.yaml` | D2 |
| HIGH | Arriving bodies were unbounded, or shared the registration's places | D5, NFR-001, NFR-002 |
| HIGH | A pack placed by hand does not register again as `unchanged` | FR-010, D7 |
| MEDIUM | An overlay can remove things; dependencies, the `unchanged` exit and the location check were wrong or missing | `data-model.md` |
| MEDIUM | Steps stop early inside themselves | IC-04 |
| MEDIUM | Activations are not covered by the verified read | D5 |
| MEDIUM | Deadlines and staging cleanup were unspecified | NFR-001, IC-05 |
| MEDIUM | A revision without a current manifest does not cover file names | FR-011, FR-012, D7 |
| MEDIUM | The download applied one of the reader's limits | FR-014, D7 |
| MEDIUM | A code known to one operation breaks the rule for clients | D10 |
| MEDIUM | A partial check did not state its completeness | D11 |
| MEDIUM | One strong tag over two formats and over releases; an undeclared 206 | IC-03, recorded in the ADR |
| MEDIUM | Action contexts leave templates out, unsaid | Out of scope, with the decision |
| MEDIUM | #543's per-item case had no scenario | Scenario 7 |
| MEDIUM | #813's check of the Open Packs pin | Moot: no pin exists any more. Open Packs' own template is read in the acceptance step instead |
| LOW | Name length, read details, the link table, `POST` used to judge | `operations.md`, IC-06 |
| LOW | "The answer" should make missing files clear (#543) | The contract description says it; the registration lists them |

## Grounding

- Repo `open-kitty/spec-kitty-charter`, branch `mission/pack-authoring-loop`, fast-forwarded to `b7ea025ab` (PR #941). The line
  numbers below were read at `4ceb886c5`.
- `spec-kitty --version` 4.0.0. PR #941 brought the project to 4.0.0 and supplied its Mission Types.
- Default `java` is 27.0.1; Temurin 25 is at /usr/lib/jvm/temurin-25 and in SDKMAN. Gates must be run with JAVA_HOME on 25.
- Charter service: `/info` reports service and contract 0.3.0. Activation `spec-kitty-charter` revision
  `sha256:044eb143…`, governanceFingerprint `sha256:a38958b2…` (software-dev/specify).
- Events: not started, not needed. events-docs MCP answers. Wayfinder-docs MCP answers (335 pages).
- Wayfinder README on origin/main: ADRs 0001, 0003-0007, 0009 and 0010 accepted; 0008 and 0011 proposed; 0002 withdrawn.

## Release evidence (0.3.x patch or 0.4)

- ADR-0022 D2: a 0.y patch carries compatible changes only; oasdiff breaking check `--fail-on ERR`
  (`contracts/build.gradle.kts:311-318`, oasdiff 1.32.1).
- `contracts/compat/severity-levels.txt`: `response-optional-property-added` and `response-required-property-added`
  raised to ERR (operator ruling DM 01M5986E711JT296MA6NDN91MG, 2026-10-19: every response schema is closed).
  The 0.3.0 CHANGELOG applied it: an optional `title` forced 0.3.0.
- Defaults (oasdiff 1.32.1, checked on scratch specs by the squad): `endpoint-added`, `response-header-added`,
  `new-optional-request-parameter`, `response-non-success-status-added` (304 and 406 too), `response-success-status-added` are INFO.
- Adding a key to `_links` is not a property change: `Links.yaml` is an open map (`additionalProperties: Link`).
- Core 4.0.0's installed `openkitty-charter-client` 0.3.0 drops an unknown member without an error (checked:
  `MissionExpectedArtifact.from_dict` with an extra `base`). Charter's own Java client opens closed objects
  (`TolerantClientNormalizer`). The gate, not the clients, is what makes an added response property a minor.

## #939 is in flight elsewhere

- PR #940 (ADR-0106, the Operator accepted it on 1 Jan 2027) and draft PR #942 (`closes #939`; `base: project`;
  moves the contract to `0.4.0-SNAPSHOT`; Spec Kitty 4.0.0 refuses any 0.4 service).

## Code today (file:line)

- `registerPackFromArchive`: `contracts/charter/paths/packs_packId.yaml` put. Scope `offering:publish`; job + poll;
  `dryRun` runs every check and writes nothing (`PackRegistrationService.java:346-358`, `decide` 415-456; DRY_RUN
  returns before `commit` at 449-455). The read-time faults come back together (`readUpload` → `PackRefusals.of`,
  399-413); the store-relative checks (identity, version order, mutability, inbound references, impact) refuse one at a time.
- pack-doctor: `service/pack-doctor/` (`PackDoctorMain`); report schema `PackCheckReport.yaml` is the one STANDALONE
  contract file "no operation serves" (ADR-0075:319).
- Templates: `file-kinds.yaml` payload rules `*/templates/**/*` and `*/missions/*/templates/**/*` → kind `template`;
  `TemplateBinding.toEntityAt` (`TemplateBinding.java:47`, called at `PackAssembly.java:113`);
  `ArtifactReadService.SERVED` (`ArtifactReadService.java:90`) has no template; only the skeleton routes serve one.
- mission-type schema: `path_pattern` "in the mission's workspace" (`mission-type.schema.json` PathConventions,
  ExpectedInputArtifact, ExpectedOutputArtifact); charter `MissionExpectedArtifact.yaml` / `MissionExpectedInput.yaml` closed.

## #943 squad (three in-session subagents, parallel, read-only)

Arrangement: one Explore agent on the code, one general-purpose agent on the architecture (Wayfinder ratified pages, charter ADRs,
the oasdiff classification, run on the pinned binary), one general-purpose agent on the issue history (both repos). Each got only its brief.
Limits: the same model family as the runner; nothing was run against a live service; the 304 finding below was
reproduced by the runner afterwards, in controller tests. Posted on the issue: <https://github.com/open-kitty/spec-kitty-charter/issues/943#issuecomment-8286237824>

Findings, by severity:

1. **HIGH, pre-existing, reproduced: getPack, getPackArtifact and getPackAgentProfile answer an undeclared 304.**
   `PackRegistrationController.java:127`, `ArtifactController.java:110` and `AgentProfilesController.java:55` (the squad missed
   the third; the runner found it) set `.eTag(...)` on the ResponseEntity, so Spring's own If-None-Match check answers
   304 on a match (`DeferredETag.java:19-23` says this is why DeferredETag exists). The contract says "getPack takes no
   If-None-Match, so no 304 answers a stale body" (`packs_packId.yaml`, getPack), and ADR-0093 D3 says why: the ETag
   does not cover `registrationState`/`registeredRevision`. A contract breach ("What must never go wrong" 2). `getPackAgentProfile` sends one ETag for depth 0
   and depth 1. Three controller tests expect 200 and get 304: `research/red-tests-undeclared-304.patch`. Fix: route all three
   through `DeferredETag`.
2. **MEDIUM: the optional 304 on getPack contradicts accepted decisions.** Operator ruling 3 of 2026-11-11 (PR #500, "No
   If-None-Match / 304 on pack reads"), ADR-0071 amendment 2026-11-11, ADR-0089, ADR-0093 D3. Exceptions on purpose: asset
   payload (ADR-0074 D11) and `/doc` (ADR-0073 D8). No consumer asks for it (pack-composer #82, #93, #120). Recommend: drop it from #943.
3. **The list ETag fits the model** (ADR-0071 D5 as amended: every pack read of one thing answers the revision; skill, asset,
   preset, glossary and routing-catalog lists already send it). Additive: `response-header-added` is INFO → 0.3.x patch.
   It must be read inside the same `ConsistentRead` closure as the rows (`ArtifactReadService.java:438`), or a page's
   rows and its ETag can come from different states. Verified: the fingerprint
   (`PackFileSet.fingerprinted`) takes its files from `PackFileSet.digested`, as the revision does, so that guard holds.
4. **LOW: `PackRevisionETag.yaml` is stale.** It says only the asset payload reads honour If-None-Match; `getPackDocument`
   does too (`packs_packId_doc.yaml`). Fold.
5. **LOW: #943's Wayfinder line cites a ruling that does not exist.** No Wayfinder page mentions ETags; the basis is ADR-0006 §1
   (a component owns its technical contract). Corrected in the comment on the issue.
6. **Cost note:** every page then hashes the whole pack (`PackCommitStore.revisionOf`, no cache) on top of the full `load`.
   Proportionate for now; not a finding.
7. **Overlap:** #543 option (a) (content negotiation on `GET /packs/{packId}`) sits on getPack's resource and wants a 304:
   decide it with #943. Option (b), a sub-resource, keeps getPack's rule intact. #601 is about writes, not reads; no overlap.
   Consumer waiting: pack-composer#120 (blocked on #943).
