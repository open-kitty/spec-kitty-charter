# Op 01MA9CQW: infra.storage leaves the weekly mutation run (disposition 2026-12-20, section 6)

> **Superseded by Op 01MA9FCX.** The weekly-run change this Op made was reverted per the Operator's ruling of
> 2026-12-20; the weekly run is unchanged. Corrected figures (Op 01MA9E6R): the storage part scored 88.8 %, not 88.9
> (2037 of 2292, printed truncated), and the share of runner time was 29-41 %. The `readBack` reading below is
> corrected in ADR-0062's amendment of 2026-12-20. The commit hashes name the pre-rewrite history.

Draft PR #817, branch ci/mutation-storage-out-of-weekly, commit 367ba0cd6.

## Disclosure
The PIT reports of run 50496020565 were downloaded and read after the disposition arrived and before this Op was
opened, outside an Op.

## Report evidence
- Storage on 2026-12-19: part a-m 90.7 % (1,844 mutants), the rest 88.9 % (2,292). 245 survived; 181 had no coverage.
  The recorded scores lie between 88.9 % and 91.1 %, against a floor of 85.
- Runner time: storage took 41 (2026-11-16), 84, 85, 106 and 91 (58+33) runner-minutes, 30-41 % of each run from
  2026-11-30 to 2026-12-19.
- Survivors by class: DomainRoundTrip 26 survived and 32 uncovered; StorageConfiguration 25 uncovered;
  StorageRootLocations 18; ScalarWriter 18; ParsedYaml 15; FileSystemPackInspector$FullRead 14; PackCommitStore 14.
- Mutators: NullReturnVals 94 uncovered; ConditionalsBoundary 55 survived; VoidMethodCall 50; NegateConditionals 46;
  BooleanTrueReturn 40.
- Other modules: activations 85.4, kernel 80.0, missions 78.8, pack-doctor 90.6, pack-validation 90.6, profiles 92.6,
  routing 93.7, packs-edges 80.2, packs-application 86.3, domain 93.2, domain-a-o 93.1, domain-rules 95.1,
  storage-rules 93.0.

## Manual mutant
DomainRoundTrip.readBack returning emptyMap (PIT: SURVIVED) was applied by hand. DomainRoundTripTest (27 tests) and
WholePackFlowTest (6 + 3) all pass. aPresetTheWriterBreaksIsRefusedOnReadBack doesn't cover it: presets go through
inPlace, which reads back on its own. readBack serves artefacts, the policy file and pack.yaml, and no unit test
breaks one of those on write. Whether the gate's meaning comparison catches such a fault downstream wasn't checked.
Proposed as a follow-up (a test with an artefact-breaking writer); not fixed in #817.

## Verification
:build-logic:test green (MutationWorkflowGuardTest 5, MutationFloorsTest 34); :packs:pitest --dry-run configures;
check_docs.py (all CI checks), cspell and markdownlint-cli2 clean.
