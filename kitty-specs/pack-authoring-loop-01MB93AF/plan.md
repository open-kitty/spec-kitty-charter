# Implementation Plan: Pack-authoring loop

**Branch**: `mission/pack-authoring-loop` | **Date**: 2027-01-02 | **Spec**: [spec.md](spec.md)
**Input**: Mission specification from `kitty-specs/pack-authoring-loop-01MB93AF/spec.md`

## Summary

Five new operations and one new response header close the loop: two checks (a whole draft pack, and draft files laid over a
stored pack), one download, and two template reads (by pack and by activation). Three reads stop answering an undeclared
304. Everything is additive under the contract's gate, so it can ship as **0.3.1**.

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
| D2 | The item check judges as a single-item write does: no version order, and only problems the draft files add | A stored pack's version would otherwise make every item check fail, and faults already stored would hide the author's own | Judging the overlay as a registration |
| D3 | A check answers directly (200), not as a job | There is no source to fetch and nothing to keep. A job would store a result for a caller who only reads | The registration's 202 and polling |
| D4 | The decisive steps of a registration become named steps. A registration stops at the first that refuses, in today's order; a check runs every step it can and lists the ones it could not make | One set of rules (C-003), and all problems in one answer (FR-004) | A second judge for checks, which would drift |
| D5 | A check runs outside the registry lock, in a verified read, with its own two places | With the lock, readers could hold up every publication (NFR-002). Packs that change meanwhile give the existing `stale_input` | Reusing the dry run, which takes the lock and a publisher's place |
| D6 | The download is its own resource, `GET /packs/{packId}/archive`, and `Accept` picks gzip or zip | `getPack` promises never to answer 304, and the download should. Its JSON answer and the generated clients stay as they are | Content negotiation on `GET /packs/{packId}`, which #543 prefers |
| D7 | The archive holds exactly the files the pack revision covers, in path order, with fixed times, owners and modes | Then the same revision gives the same bytes and registers again as `unchanged` | Copying the directory, which can hold files the service does not model |
| D8 | Pack-level templates are read at `GET /packs/{packId}/artifacts/template/{templateName}`, and under an activation at the same path below it. The reference lists, which already name a template, now link it | The list entry exists today without a link, so only the read and the link are missing | Listing `template` as a served kind: it adds an enum value to responses, which forces 0.4 |
| D9 | `listPackArtifacts` computes the revision inside the read of its rows. It and the three reads with a wrong 304 set their tag through `DeferredETag` | The page and its tag come from one state (FR-020), and no fourth 304 appears | Setting the tag on the response entity |
| D10 | No refusal code is added to the shared list. A download over 32 MiB is refused with a code of its own operation's problem schema | The gate rates a value added to a response enum as breaking | A new shared code, in 0.4 |

## Release decision (for the Operator)

**Ship this as 0.3.1, tagged before PR #942 merges.**

- Every change above is rated informational by the gate (oasdiff 1.32.1): a new operation, a new response header, and new
  keys in the open `_links` map. An added response property or enum value is an error; the design has neither.
- Spec Kitty 4.0.0 reads only 0.3.x. PR #942 moves `main` to `0.4.0-SNAPSHOT`.
- **A 0.3.1 from a separate branch is not possible today.** `.github/workflows/service-release.yml` refuses a tag on a commit
  that is not on `main`.
- So the order is: this Mission merges, `v0.3.1` is tagged, then PR #942 merges. If #942 cannot wait, this work ships in
  0.4.0, or the release workflow must first accept a maintenance branch.

## Charter Check

| Rule | Result |
|---|---|
| The contract is never broken within a minor (ADR-0022) | Pass: additive only, proven by the gate in `verifyAll` |
| The charter's model is canonical, and no old shape is kept beside a new one | Pass: no shape changes |
| Accepted decisions are amended openly (DIRECTIVE_003) | Needed: see IC-06 |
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
- **Affected surfaces**: `service/artifacts-edge`, the reference lists' links, new path, parameter and schema files
- **Sequencing/depends-on**: none
- **Risks**: a Mission Type's template links to its skeleton read, not to the new one.

### IC-03 - Download a pack

- **Purpose**: a stored pack leaves as an archive that registers again as `unchanged`.
- **Relevant requirements**: FR-009, FR-010, FR-011, FR-012, FR-013, FR-014, FR-015, NFR-004
- **Affected surfaces**: a new archive writer in `service/packs`, `PackFileSet`, `PackRegistrationMapper` (the link)
- **Sequencing/depends-on**: none
- **Risks**: the whole archive is built before the first byte is sent, so that a change or the size limit refuses it cleanly.

### IC-04 - A registration's judgement as named steps

- **Purpose**: the same rules can stop at the first refusal or collect every problem.
- **Relevant requirements**: FR-003, FR-004, FR-005, C-003
- **Affected surfaces**: `PackRegistrationService`, `ClosureImpactCheck`, `PackRefusals`
- **Sequencing/depends-on**: none
- **Risks**: the highest in this plan. The order and wording of today's refusals must not change; the existing registration
  scenarios and tests pin them and stay as they are.

### IC-05 - Check a draft

- **Purpose**: a reader learns every problem of a draft, and nothing is stored.
- **Relevant requirements**: FR-001, FR-002, FR-006, FR-007, FR-008, NFR-001, NFR-002, NFR-003, C-002
- **Affected surfaces**: two new operations, a check service in `service/packs`, admission with its own places, staging
- **Sequencing/depends-on**: IC-04
- **Risks**: a reading token can now make the service work hard; the places, the size limits and the extraction limits bound it.

### IC-06 - Decisions and guides

- **Purpose**: the record says what changed, and an author finds the loop in one guide.
- **Relevant requirements**: C-004, FR-013, FR-022
- **Affected surfaces**: a new ADR for checks (amending ADR-0075 decision 9); amendments to ADR-0065 (download), ADR-0071 and
  ADR-0074 (the list's tag, the template reads); the pack-authoring guide
- **Sequencing/depends-on**: written with the concern each decision belongs to
- **Risks**: none beyond the ADR number, which is chosen when the ADR is written.
