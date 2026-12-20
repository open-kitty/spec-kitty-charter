# Review fold on PR #818 (Op 01MA9JWKMKQEC5WS0Q6CAWYE0C)

Branch `fix/built-in-level-guard`, 2026-12-20. Folds the independent review of #818.

- M1: the order of answers is documented in compose-packs, the ADR-0065 note, the docs changelog, the contract fragment
  and http-status-codes; a scenario pins it (stale If-Match on a built-in pack: 412, nothing written; `*`: 409). It
  pins existing behaviour, so it was green when added, not red.
- M2: the contract fragment is under `### Breaking`. M3: the CLI's Op commit carries the trailer (filter-branch, tree
  unchanged, force-with-lease). M4: placement left to the Architect, open in the PR.
- L1, L2, L3, L5, NIT folded; L4 and L6 recorded under "Not done" in the PR.
- Tests: `:packs:test` 7,717 tests, 0 failed; `:packs:spotlessCheck`, `:packs:checkstyleMain`, `:packs:javadoc` pass;
  the two affected features (104 scenarios) pass, the only failure being the switch gate under the feature filter.
  check_docs.py (eight checks), markdownlint-cli2 and cspell clean. No verifyAll: only Javadoc changed in code.
