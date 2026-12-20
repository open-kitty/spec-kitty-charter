# Op 01MA9T7B: landing-squad minors on #818

All four minors and the judge() note are folded in 7efe4cdf1, a fast-forward on 2c90d14a2 as the lander allowed.
- The order-of-answers list is complete in compose-packs, the ADR clarification, both changelogs and http-status-codes.
- The 422 replace claim is pinned by a new scenario in whole-pack-registration.feature. It passed on its own (8.0 s), and the only failure in that filtered run is the switch-gate coverage check, as expected under a filter.
- The CharterRefusalCode wording is fixed, and the ADR note is now a Clarification.
- :packs:spotlessCheck and checkstyleMain pass. The docs checks, cspell and markdownlint are clean.

Not done: the squad note that registration_conflict covers both a duplicate id and a built-in pack, so clients tell them apart only by the detail text. That is a contract-design question, and it belongs with the Architect placement ruling (M4).
