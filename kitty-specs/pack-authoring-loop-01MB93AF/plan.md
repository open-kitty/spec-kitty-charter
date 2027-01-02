# Implementation Plan: Pack-authoring loop

**Branch**: `mission/pack-authoring-loop` | **Date**: 2027-01-02 | **Spec**: [spec.md](spec.md)
**Input**: Mission specification from `kitty-specs/pack-authoring-loop-01MB93AF/spec.md`

## Summary

Five new operations and one new response header close the loop: two checks (a whole draft pack, and draft files laid over a
stored pack), one download, and two template reads (by pack and by activation). Three reads stop answering an undeclared
304. Everything is additive under the contract's gate. The release line is the Operator's decision, below.

## Technical Context

**Language/Version**: Java 25 (Temurin), OpenAPI 3.1 for the contract
**Primary Dependencies**: Spring Boot MVC, as in the service today; no dependency is added
**Storage**: pack directories on the file system; drafts only in the owner-only staging area, removed after each check
**Testing**: `@contract` scenarios first (`contracts/charter/scenarios/`), JUnit 5, ArchUnit, the whole-pack round trip
**Target Platform**: Linux server, JVM and native image
**Project Type**: single Gradle build: `contracts/` and the service modules under `service/`
**Performance Goals**: a check never holds the registry lock; two checks run at once and the next is refused with `Retry-After`
**Constraints**: additive within 0.3.x; archives of at most 32 MiB; the extraction limits of a registration
**Scale/Scope**: 5 operations, 1 header, 3 corrected reads, 4 issues

## Engineering decisions

Each is a proposal for the plan-point review. The Operator approves the contract changes (C-006).

| # | Decision | Why | Alternative set aside |
|---|---|---|---|
| D1 | Two checks: `POST /packs/{packId}/checks/pack` takes the whole draft as an archive; `POST /packs/{packId}/checks/items` takes an archive that holds only the draft files, laid over the stored pack | One item is often several files (a toolguide and its guide, a step and its prompt), and its links live in the graph documents. An overlay covers every kind with one shape and the archive reader that exists | One JSON shape per kind: four kinds have one today, the other kinds would need new ones |
| D2 | The item check lays the draft files over a copy of the stored pack, restamps the manifest, and judges the result as a registration without the version order. Problems the stored pack already has are listed apart. The archive's paths are the pack's own: no top directory is stripped, and a draft manifest is refused | Only four kinds have a single-item write, and that write never looks at a changed `pack.yaml`. One judgement covers every kind | Judging the overlay as a single-item write, which the first draft of this plan did |
| D3 | A check answers directly (200), not as a job | There is no source to fetch and nothing to keep. A job would store a result for a caller who only reads | The registration's 202 and polling |
| D4 | The decisive steps of a registration become named steps. A registration stops at the first that refuses, in today's order; a check runs every step it can and lists the ones it could not make | One set of rules (C-003), and all problems in one answer (FR-004) | A second judge for checks, which would drift |
| D5 | A check runs outside the registry lock, in a verified read. The activations are listed once and compared again at the end. Checks have their own places: four bodies arriving, two judged, counted in the free-space check | With the lock, readers could hold up every publication (NFR-002). Packs or activations that change meanwhile give the existing `stale_input` | Reusing the dry run, which takes the lock and a publisher's place |
| D6 | The download is its own resource, `GET /packs/{packId}/archive`, and `Accept` picks gzip or zip | `getPack` promises never to answer 304, and the download should. Its JSON answer and the generated clients stay as they are | Content negotiation on `GET /packs/{packId}`, which #543 prefers |
| D7 | The archive holds exactly the files the pack revision covers, in path order, with fixed times, owners and modes. All limits of the archive reader are applied before sending. `If-None-Match` is honoured only while the pack's manifest is current | Then a registered pack gives the same bytes and registers again as `unchanged`. Without a current manifest the revision does not cover file names | Copying the directory, which can hold files the service does not model |
| D8 | Every template is read by its identity at `GET /packs/{packId}/templates/{templateName}`, and at the same path under an activation. The reference lists, which already name a template, now link it. The skeleton reads stay | A Mission Type's template and a pack-level one share one kind of identity, so one read that serves both can never pick the wrong one | `/artifacts/template/…`: it shares an address with the generic item read, so ADR-0100 decision 8 demands the `Artifact` schema there |
| D9 | `listPackArtifacts` computes the revision inside the read of its rows. It and the three reads with a wrong 304 set their tag through `DeferredETag` | The page and its tag come from one state (FR-020), and no fourth 304 appears | Setting the tag on the response entity |
| D10 | In 0.4.0, a download over a limit is 409 with a new shared code, `pack_archive_refused`. In a 0.3.1 it would be a 409 without a code | The gate rates a value added to a response enum as breaking, and a code outside the shared list breaks the rule for clients (`http-status-codes.md`) | A code known to one operation only |
| D11 | `PackCheck` carries `completeness`, `partial` when a check was not made | ADR-0101 decision 1; added later, it would be a breaking change | `notChecked` alone |

## Release decision (for the Operator)

**Recommended: ship this in 0.4.0, after PR #942.**

| | 0.4.0, with #942 | 0.3.1, before #942 |
|---|---|---|
| Order | #942 merges now; this Mission follows | #942 waits until this Mission has merged and 0.3.1 is tagged and released |
| Who gets it | Services on 0.4. Pack Composer reads any version and shows a notice when it is not the one it was written for | Also services that Spec Kitty 4.0.0 uses, which reads only 0.3.x |
| Repository rules | Agree: the release guide makes a compatible addition a minor | Contradict: ADR-0022 D2 allows compatible changes in a patch, and `docs/guides/service-build.md` says "Patch: fixes only" |
| #543's named refusal code | Possible | Not possible |

- A 0.3.1 after #942 has merged is not possible: `service-release.yml` refuses a tag on a commit that is not on `main`.
- The contradiction between the guide and ADR-0022 needs a correction either way.
- The changes stay additive in both cases (C-001), so the choice does not change the design beyond D10.

## Charter Check

| Rule | Result |
|---|---|
| The contract is never broken within a minor (ADR-0022) | Pass: additive only, proven by the gate in `verifyAll` |
| The charter's model is canonical, and no old shape is kept beside a new one | Pass: no shape changes |
| Accepted decisions are amended openly (DIRECTIVE_003) | Needed: see IC-06. ADR-0087 gave a dry run the publishing scope because it judges an untrusted upload; a check with a reading scope reverses that reasoning and rests on D5's limits |
| Align with Wayfinder | Pass: ADR-0006 gives a component its own technical contract. No responsibility moves: the draft stays with its editor |
| Scenarios first; examples are charter's own (ADR-0070) | Planned in every concern |
| No full heavy suites in Mission work | Pass: targeted modules, then `verifyAll` before merge |
| No unverified dependency | Pass: none added |

## Project Structure

### Documentation (this mission)

```text
kitty-specs/pack-authoring-loop-01MB93AF/
|-- plan.md
|-- research.md
|-- data-model.md
|-- quickstart.md
|-- contracts/operations.md
`-- tasks.md        # the tasks step
```

### Source Code (repository root)

```text
contracts/charter/
|-- openapi.yaml, paths/, parameters/, headers/, schemas/, examples/
|-- scenarios/      # pack-checks, pack-archive, templates; additions to artifacts and agent-profile-reads
`-- changes/        # one fragment per issue
service/
|-- packs/          # steps of a registration, the check, the archive writer, the list's revision, the 304 fixes
|-- profiles-edge/  # the 304 fix of getPackAgentProfile
|-- artifacts-edge/ # the two template reads
`-- deployable/     # scenario steps, scopes, wiring
docs/adr/, docs/guides/
```

**Structure Decision**: no module is added. Judging and archiving stay in `service/packs`, which owns both today. The
template reads join the asset and skill reads in `service/artifacts-edge`.

## Implementation Concern Map

### IC-01 - The list's revision and the wrong 304s

- **Purpose**: a page says which revision it shows, and four reads keep their promise about `If-None-Match`.
- **Relevant requirements**: FR-019, FR-020, FR-021, FR-022
- **Affected surfaces**: `ArtifactReadService`, `ArtifactController`, `PackRegistrationController`, `AgentProfilesController`,
  `headers/PackRevisionETag.yaml`, `paths/packs_packId_artifacts.yaml`
- **Sequencing/depends-on**: none
- **Risks**: each page hashes the whole pack once more; accepted for now.

### IC-02 - Pack-level templates are readable

- **Purpose**: every link to a template a pack holds leads to its content.
- **Relevant requirements**: FR-016, FR-017, FR-018
- **Affected surfaces**: `service/artifacts-edge`, `ArtifactController` and the activation's reference links, new path,
  parameter and schema files
- **Sequencing/depends-on**: none
- **Risks**: under an activation the winner can be another pack's template of the same identity; the read answers the winner,
  as the asset read does. `templateName` must admit every path a pack can hold.

### IC-03 - Download a pack

- **Purpose**: a stored pack leaves as an archive that registers again as `unchanged`.
- **Relevant requirements**: FR-009, FR-010, FR-011, FR-012, FR-013, FR-014, FR-015, NFR-004
- **Affected surfaces**: a new archive writer in `service/packs`, `PackFileSet`, `PackRegistrationMapper` (the link)
- **Sequencing/depends-on**: none
- **Risks**: the whole archive is built before the first byte is sent, so that a change or a limit refuses it cleanly. One
  strong tag names two formats, and bytes that can differ between releases: the ADR records both. A `Range` request must get
  the whole archive, never a 206.

### IC-04 - A registration's judgement as named steps

- **Purpose**: the same rules can stop at the first refusal or collect every problem.
- **Relevant requirements**: FR-003, FR-004, FR-005, C-003
- **Affected surfaces**: `PackRegistrationService`, `ClosureImpactCheck`, `PackRefusals`
- **Sequencing/depends-on**: none
- **Risks**: the highest in this plan. The order and wording of today's refusals must not change; the existing registration
  scenarios and tests pin them and stay as they are. Steps that stop early inside themselves (identity, closure, the
  activation gate) are split until each can say what it skipped.

### IC-05 - Check a draft

- **Purpose**: a reader learns every problem of a draft, and nothing is stored.
- **Relevant requirements**: FR-001, FR-002, FR-006, FR-007, FR-008, NFR-001, NFR-002, NFR-003, C-002
- **Affected surfaces**: two new operations, a check service in `service/packs`, admission with its own places, staging
- **Sequencing/depends-on**: IC-04
- **Risks**: a reading token can now make the service work hard; the places, the size and extraction limits and the two
  deadlines bound it. Staging directories carry a job-style ULID and an owner, so the sweeper neither keeps nor takes them
  wrongly. The guard's scope table and its pinned counts change.

### IC-06 - Decisions and guides

- **Purpose**: the record says what changed, and an author finds the loop in one guide.
- **Relevant requirements**: C-004, FR-013, FR-022
- **Affected surfaces**: a new ADR for checks (amending ADR-0075 decision 9 and ADR-0087's scope of a judged upload);
  amendments to ADR-0065 (download), ADR-0071 and ADR-0074 (the list's tag, the template reads); the hypermedia table; the
  release guide's patch rule, as the Operator decides; the pack-authoring guide
- **Sequencing/depends-on**: written with the concern each decision belongs to
- **Risks**: none beyond the ADR number, which is chosen when the ADR is written.
