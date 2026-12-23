# Mission Specification: Storage integrity and profile inheritance guarantees

**Mission Branch**: `kitty/mission-storage-profile-guarantees-01MA9NHX`
**Created**: 2026-12-20
**Status**: Draft
**Commissioned by**: the Operator, through the Cloud Kitty Root Dispatcher (disposition 6 of the response to
Operation Canary).
**Source evidence**: Operation Canary's report, branch `op/canary-mutation-signal` at `0e5c453`,
`.kittify/evidence/01MA9CY3VG7TSPK54DVSB9GDSQ/operation-canary-mutation-signal.md` and `survivors/*.tsv`.

## Purpose

Operation Canary found five behavioral guarantees of the pack store and of profile resolution that no test holds and
no per-PR gate reaches. They protect stored governance content and the profile served to consumers. This Mission
confirms each guarantee against Charter's intended design, guards each one with a behavioral test at the level a
consumer meets it, and fixes any product defect the verification exposes.

The scope is the guarantees, not the mutants Canary listed. A test is written only where it guards a stated guarantee
of machinery whose existence is justified. No test is written to kill a mutant or move a score.

## The guarantees, confirmed against intended design

Each guarantee was checked against Charter's ADRs, specs and contract, and against Wayfinder (`open-kitty/wayfinder`).
Intent was not inferred from the code. Wayfinder records no ADR or open question on the commit store, the crash repair,
the write locks or profile resolution, and nothing marks this machinery for removal.

| ID | Guarantee | Intended design (standing) | Verdict |
|---|---|---|---|
| G1 | Crash repair (#281) restores a half-swapped pack only from a sole `<name>.pack-old-*` aside copy. With zero or several, nothing is guessed: the pack stays unserved, the copies stay as they are, and several are warned once. A repair never reports a restore that did not happen. | ADR-0038 #281 extension, lines 230-255 (Accepted): "Nothing is guessed in these cases: zero aside copies; several aside copies, which is warned once"; "Such a pack stays unserved". ADR-0073 D11 (Accepted). | Stated |
| G2 | A listing's repair takes the pack's write lock with `tryLock` only, and releases it, so the registration that follows can take it from any thread. | ADR-0038 line 230 (repair under the pack's write lock), narrowed by ADR-0073 D11 lines 212-213 (Accepted): "The pack listing takes no read wait: it uses `tryLock` only". The release follows from ADR-0065 D12's lock discipline. | Stated in part (see Findings F1) |
| G3 | A refused or failed create or whole replace changes zero stored files: the live pack and the version history (IC-16) are as they were. The staging copy and the staged history it made are removed with it. | NFR-002 of `regular-artefact-read-registration-01M5SC0T` (Draft spec); ADR-0065 line 129 ("or nothing changes") and D9 (history written in the same swap); pack-delete-and-update-guard NFR-002 (history byte-identical). Staging is transient, swept after 15 minutes (ADR-0065 D12, NFR-009, `StagingSweeper`). | Stated for the pack and history; staging cleanup is defense in depth |
| G4 | The pack domain's listing has one deterministic order: built-in packs first, then by name, whatever order the file system lists entries in. | ADR-0038 line 126 (Accepted, a consequence): "built-in first, then by name". The listing order feeds the configured-packs fingerprint (`FileSystemPackSources.fingerprint`, folded in list order, used in ETags) and first-match lookups (`PackSummaryQuery.configuredAs`). The contracted merge order is computed elsewhere (Offering schema; ADR-0048: "the result never depends on the order packs are listed in"). | Stated as a consequence; determinism is load-bearing for the fingerprint. Re-scoped 2026-12-20 (Keystone handover D3): only determinism is the guarantee; the level-based position is not (see F6). *Noted 2026-12-22 (ADR-0095, Mission `composition-without-levels-01MACFJ0`):* the guarantee is kept and its built-in-first position is retired; the listing is ordered by configured id, and a property test pins the fingerprint's determinism and sensitivity |
| G5 | Profile inheritance: along `specializes_from`, every non-identity top-level field a descendant leaves absent is inherited from the nearest ancestor that declares it, identity fields never are, and an enhancer whose replacement of a field loses base content is refused naming that field. This covers every field of the table, `specialization-context` and `self-review-protocol` included. | ADR-0078 D5, D6 and D7 (Accepted, amended 2026-11-26); `slice-g-profile-resolution-01M7DFBF` spec (Draft, rulings D1-D7). Canary's label "INV-02" appears in no Charter source; the behavior is the one stated here. | Stated |

## Requirements

### Functional requirements

| ID | Requirement | Guarantee | Status |
|---|---|---|---|
| FR-001 | With a pack's live directory missing, a listing restores it from one aside copy and serves it. With zero aside copies, or two or more, the listing does not serve the pack, moves no aside copy and reports no restore; two or more are warned once. The repair primitive (`restoreInterruptedSwap`) answers `false` and moves nothing in each case it does not restore, including a live directory already present. | G1 | Proposed |
| FR-002 | After a listing that repaired a half-swapped pack (restored, or left for several copies), another thread can take that pack's write lock at once. The check runs on a thread other than the listing's, so a leaked hold cannot be masked by `ReentrantLock` letting its own thread back in. The same holds for a listing that hid a stale aside copy. | G2 | Proposed |
| FR-003 | A create refused or failed after its staging began, and a whole replace whose swap failed, leave every file under the writable root (the pack domain, hidden entries and `.history/` included) as it was. The tests' residue checks cover every staging prefix the store uses (`.pack-commit-`, `.pack-write-`, `.pack-discard-`, `.pack-old-`, `.history/*.tmp-*`). | G3 | Proposed |
| FR-004 | Re-scoped (F6): the listing reads each pack's declared level, and no test asserts where a pack of a given level sits. Determinism is recorded, not tested: a sorted entry set and a final sort make it so. | G4 | Proposed |
| FR-005 | One table-driven property over every row of the profile field table: for each non-identity field, a parent that declares it and a child that leaves it absent fold to the parent's value; for each identity field, the child's own value is kept; for each non-identity field, an enhancer replacing it with a value that loses base content is refused naming that field. The oracle is the profile's own accessor, not the table's shape function, so a row whose shape or copy is wrong fails. An enhancer restating the base value is accepted. Per the ruling on F4, `schema-version` is the profile's own: a specialization does not carry its parent's, and an enhancer's other schema version is accepted and not merged. `excluding` is retired (F5, D15; WP03). | G5 | Proposed |

### Non-functional requirements

| ID | Requirement | Threshold | Status |
|---|---|---|---|
| NFR-001 | Every new test asserts an outcome a consumer can observe: served or not, files present, lock obtainable, field value, refusal and its field. | 0 tests that assert only an internal call or exist only to kill a mutant | Proposed |
| NFR-002 | Tests carry only canonical shapes (charter, "Designing during the rewrite"). | 0 legacy shapes outside error-handling tests | Proposed |
| NFR-003 | Concurrency checks are bounded by a hang cap far above the work's time (#320) and never sleep to synchronize. | Hang cap 30 s; 0 `Thread.sleep` calls in new tests | Proposed |
| NFR-004 | The full gate passes. | `./gradlew verifyAll` exit 0 on Java 25 | Proposed |

### Constraints

| ID | Constraint | Status |
|---|---|---|
| C-001 | Not on the 4.0.0 critical path; no interference with #817, A2 or Saving Grace. | Proposed |
| C-002 | PIT is not part of the definition of done. A targeted run may serve as evidence only (Operator disposition 2, relayed); see Findings F3. | Proposed |
| C-003 | A product defect that verification exposes is fixed in this Mission; a consequential one is escalated to the Dispatcher at once. | Proposed |

### Out of scope

- The minor findings of Canary (`ScalarWriter`, `MarkdownScanner`, `Pep440Range`, `ExpectedArtifact`, warnings and
  test hooks).
- The `KindRef` and `Relationship` typed factories (referred to Keystone).
- Any change to the mutation workflow, floors, exclusions or schedule (the Lab's #817 reconciliation).
- Tests for machinery whose existence is not justified, such as the unused identity-field shapes of `ProfileField`.
- Distinguishing an empty `specialization-context` or self-review protocol from an absent one: the contract makes them
  the same (`AgentProfile.yaml`, lines 14-17).

## Success criteria

- **SC-001**: Each of G1 to G3 and G5 has at least one behavioral test that fails when the guarantee is broken, shown
  by breaking the guarded line by hand once and seeing the test fail (recorded in the work package's review). G4's
  determinism is recorded, not tested (FR-004, re-scoped by F6).
- **SC-002**: `./gradlew verifyAll` is green on the Mission branch.
- **SC-003**: Every defect found is fixed or escalated, and every finding is handled by the charter's severity scale.

## Findings from verification

- **F1 (documentation, LOW)**: ADR-0038's #281 extension (lines 237-244) still says a listing waits up to ten seconds
  for a pack's lock; ADR-0073 D11 narrowed it to `tryLock` only, and the code does that. ADR-0038 carries no pointer to
  the narrowing. Fold: add an amendment note to ADR-0038 pointing to ADR-0073 D11.
- **F2 (test weakness, MEDIUM)**: `PackCommitStoreTest.noCommitResidue` ignores `.pack-write-` (the staging prefix of
  `create`) and `.history/`, so the existing "a failed create leaves nothing behind" assertions cannot see the
  residue they name. Fixed under FR-003.
- **F3 (authority, for the Dispatcher; settled 2026-12-20 by #817)**: charter.md line 86, as of 2026-12-13, bans narrowed PIT runs in mission work and names only two
  exceptions. The brief relays Operator disposition 2 allowing targeted runs here as evidence. A relay is not a
  charter amendment, so this Mission does not depend on PIT and runs none unless the Operator confirms.

- **F4 (design question, ruled)**: `schema-version` and `excluding` were folded as content. The Operator, as
  Architect, ruled on 2026-12-20 in the Root Dispatcher session (relayed to this session) that neither takes part in
  inheritance or the loss check. Applied for `schema-version`: it is the profile's own in `ProfileField`, ADR-0078
  carries a dated amendment (accepted by the Operator in this session, 2026-12-20), the contract's `AgentProfile` text says so, and a `### Changed`
  fragment records it. For `excluding` the ruling became moot with F5.
- **F5 (semantic question, ruled; field retired)**: the F4 ruling asked that a specialization must not resurrect
  content its parent's `excluding` removed. No resolution applied `excluding` (the contract: "recorded as written and
  never applied"; ADR-0032 never mentions it), and decision 7 refused it on every enhancer, the only profile its
  description gave it a target on. The Operator ruled (relayed): "Keep "excluding" inert. Do not introduce exclusion or
  removal semantics within this Mission. [...] Consider retirement of the field as a legitimate alternative." Keystone
  assessed it (Charter PR #822, section 14, decision D15), and the Operator then accepted D15: "Accept D15, retire
  excluding" (relayed). WP03 retires the field from the packs schema, the contract, the domain and decision 7's refusal
  path, with no legacy reader and a `### Breaking` fragment. Outside the service only Core's own union resolver uses
  it, applying it to profile files on disk (`_apply_excluding`), the consumer Keystone names, in the engine Saving Grace deletes; no Core code reads the
  contract's `excluding` types.

- **F6 (Keystone handover D3, recorded 2026-12-20)**: D3, "a pack is a pack", says a designation must not determine
  precedence. The G4 test as first written pinned "built-in first, then by name", which would entrench precedence by
  level, since the listing order feeds the fingerprint and first-match lookups. On the Operator's direction (in this
  session) G4 is re-scoped: the test reads each pack's declared level without asserting position. A determinism test was
  tried and dropped: on this file system, packs written in opposite orders list identically, so breaking the sort did
  not fail it. Canary's own recommendation accepts "a record that a later sort makes it so" for this case. The built-in-
  first sort in `StorageRootLocations.all` is left for the D3 reconciliation (#773, #818). Open Packs validates its
  content with Charter's pack-doctor and schemas at a pinned release on every PR (checked), so no ticket was filed.

## Assumptions

- "INV-02" in the brief means the inheritance behavior of ADR-0078 D5-D7; Wayfinder's INV-02 is unrelated.
- The stale-residue sweeper (NFR-009) is the backstop for staging; the immediate cleanup on failure is still guarded,
  because the store's contract states it and a failed write's full pack copy would otherwise hold disk space for up to
  15 minutes.
- The commission (Root Dispatcher, 20 Dec) names the guarantees, scope and exclusions, and stands in for the discovery
  interview: the session has no interactive commissioner. The Dispatcher reviews this spec with the return report.
