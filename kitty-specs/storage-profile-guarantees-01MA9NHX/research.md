# Research: Storage integrity and profile inheritance guarantees

Method: an in-session research subagent read Charter's ADRs, specs and contract, and Wayfinder, for each guarantee,
quoting design sources only, never code. I re-read the load-bearing quotes first-hand (ADR-0038 lines 228-250,
ADR-0073 lines 208-215, ADR-0065 lines 380-390, and the `decision_status` of each). The code reads below are mine.

## Decisions

1. **G1 crash repair is guarded at two levels.** ADR-0038's #281 extension states the outcome at the listing ("stays
   unserved", "several aside copies, which is warned once"). The existing `twoAsideCopiesAreNotGuessedBetween` holds
   the unserved outcome for two copies but not the warning, zero copies, or the primitive's answer. A wrong `true` from
   `restoreInterruptedSwap` is masked at the listing today by `PackDirectories.resolve`, which also refuses anything
   but one aside copy. That redundancy is why the primitive's own answer needs a direct test: the listing's
   `unrepaired` set and its warning depend on it.
2. **G2 is tested from another thread.** `PackWriteLocks` hands out a `ReentrantLock`; a hold leaked by the listing's
   thread is invisible to a `tryLock` on that same thread. The check takes the lock from a second thread after the
   listing returns. Tested against ADR-0073 D11 (`tryLock` only), not ADR-0038's older ten-second wait.
3. **G3 is asserted over the whole writable root.** NFR-002 says "zero stored files". The assertion compares every
   regular file under the writable root, hidden entries and `.history/` included, before and after the failed write.
   This also covers the staging prefixes, which the existing helper `noCommitResidue` misses (`.pack-write-`,
   `.history/*.tmp-*`).
   - `create` stages its history before `reserve`, so a create refused for a taken name (`REGISTRATION_CONFLICT`)
     exercises the history discard and the staging cleanup.
   - `replaceWhole` stages its history before the swap, so a failing swap exercises both.
4. **G4 is held as determinism plus the stated order.** No contract or scenario fixes the listing order. ADR-0038
   line 126 states "built-in first, then by name". `FileSystemPackSources.fingerprint` folds packs in listing order,
   and `PackSummaryQuery.configuredAs` takes the first match, so the order must not vary between listings. Without
   the sort, the `TreeSet` of entries still gives a deterministic path order; the sort is what puts built-in first.
   The test pins the stated order with a fixture where path order and level order disagree.
   *(Superseded for the test by F6, 2026-12-20: a pack's level does not set its precedence (Keystone D3), so the test
   reads each pack's declared level and no longer pins where a level sits; determinism is recorded, not tested, FR-004.)*
5. **G5 is one table-driven property** over `ProfileField.values()`. Its oracle is `AgentProfile`'s accessor named
   by the row's `javaField`, read reflectively, so a wrong shape (the field never counts as declared) or a wrong copy
   fails the row. Fixtures: one profile declaring every field, a second declaring every field with different values
   (each a losing replacement for the first), and a minimal profile with only the required fields.

## Evidence

| Guarantee | Source | Standing |
|---|---|---|
| G1 | `docs/adr/0038-one-configuration-root-a-directory-per-domain.md` lines 230-255; `docs/adr/0073-real-packs-register-as-they-are.md` D11, lines 190-192; `docs/changelog/2026-10-31-interrupted-commit-repair.md` line 33 | Accepted |
| G2 | ADR-0038 line 230; ADR-0073 lines 212-213; ADR-0065 D12, lines 383-388 | Accepted |
| G3 | `kitty-specs/regular-artefact-read-registration-01M5SC0T/spec.md` line 94 (NFR-002); ADR-0065 line 129 and D9; `kitty-specs/layer-merge-and-effective-reads-01M6R0J6/plan.md` lines 976-981 (IC-16); ADR-0065 line 384 (NFR-009 sweep) | NFR-002 spec is Draft; ADRs Accepted |
| G4 | ADR-0038 line 126; `contracts/charter/schemas/Offering.yaml` lines 3-5; ADR-0048 lines 185 and 327 | Accepted |
| G5 | `docs/adr/0078-agent-profile-selection-performer-and-effective-profile.md` D5 (lines 158-166), D6 (176-181), D7 (192); `kitty-specs/slice-g-profile-resolution-01M7DFBF/spec.md` lines 136-137, 149-151; `contracts/charter/schemas/AgentProfile.yaml` lines 14-17 | ADR Accepted; spec Draft |
| Wayfinder | No ADR or open question on the commit store, repair, locks or profile resolution. Descriptive mentions only, in draft research. Its INV-02 ("Charter determines what applies", `docs/plans/open-decisions.md` line 463) is unrelated to Canary's label. | n/a |

## Open questions

- **F3 (for the Dispatcher):** whether a relayed disposition can lift charter.md line 86's PIT ban for this Mission (the charter
  as of 2026-12-13; settled 2026-12-20 when #817 amended that rule to allow targeted runs in undertakings).
  The Mission does not depend on it, and runs no PIT unless the Operator confirms.
- ADR-0078 line 116 says `specialization-context` loses `languages` and `frameworks` in a later model pass. The
  property over the table follows the table, so it needs no change when that lands.

## Rulings during implementation (2026-12-20, relayed by the Root Dispatcher)

- **F4:** `schema-version` and `excluding` take no part in inheritance or the dropped-field check. "schema-version"
  describes the representation of an authored artefact; "excluding" is an authored composition instruction local to
  the profile declaring it.
- **F5:** "Keep "excluding" inert. Do not introduce exclusion or removal semantics within this Mission. My previous
  qualification concerned the intended consistency of profile composition if and when exclusion semantics are
  established. It was not a commission to implement them. Record the finding that "excluding" currently has no
  operational effect, including the apparent discrepancy between its intended applicability and the prohibition on
  enhancers declaring it. [...] Consider retirement of the field as a legitimate alternative. Its presence in the
  existing schema does not establish a requirement for its future implementation. [...] No additional machinery is
  authorised."
- **Finding recorded:** `excluding` had no operational effect. Its contract description named the profile it enhances
  as its target, and ADR-0078 decision 7 refused it on every enhancer; no resolution design (ADR-0032) mentions it.
- **D15 (Keystone, Charter PR #822 section 14), accepted:** "Accept D15, retire excluding." Retired in WP03.
- **Consumer check for the retirement:** Core (`spec-kitty/spec-kitty` at `0a610f50`) uses `excluding` only in its
  own union resolver, which applies it to profile files on disk, `src/charter/offering/agent_profiles/repository.py` (`_apply_excluding`), which Keystone names and
  Saving Grace deletes. No Core code reads `AgentProfileExcluding` or `AgentProfileFieldValues`. No profile on Open
  Packs at the pinned commit authors it. Charter's own example pack (`java-jenny`) did, and was updated with the model.
