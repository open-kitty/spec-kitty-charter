# Built-in packs are read-only on every write (Op 01MA9CYM8QVTXZPEHHBRYGYQ6D)

Branch `fix/built-in-level-guard`, from `main` at `2a2fba263`, 2026-12-20.

- **Cause.** ADR-0065 D3 was written into `PackRegistrationService.checkIdentity` (WP14, 2026-11-08) and copied to
  `PackUninstallService` (ADR-0081, 2026-11-19). The mutability check became the seam every pack write consults later
  (#556, 2026-11-21) and judged only the closure's policy levels without the written pack (B8), so the written pack's
  own level never reached it. The per-artifact writes (since 2026-10-25) never had a level check.
- **Fix.** `packs.domain.ReadOnlyLevel` states the rule once. `PackMutabilityPolicy` (the wired check) refuses a Live
  write into a pack served at built-in, `409 registration_conflict`, before composing the closure. Registration and
  uninstall call the same rule where they refused before (same detail, same order).
- **Sequence.** Scenarios written first and run red (24 of 102 failed: the writes were accepted); fix; scenarios green.
  The unit test was written with the fix, not run red.
- **Verification.** `./gradlew verifyAll -PopenPacksDir=...` (open-packs at `1692a3b1`, the pinned ref): BUILD
  SUCCESSFUL, 16,771 service tests, 0 failed. `:pack-validation:wholePackRoundTrip` passed. `check_docs.py` (all
  eight) ok; markdownlint-cli2 and cspell clean on the changed docs.
- **Review.** Adversarial self-review in-session (no subagent tool was available in this session); see the PR.
