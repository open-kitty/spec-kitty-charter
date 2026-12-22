# Plan-point review (in-session subagent), 22 December 2026

**Arrangement.** One in-session subagent took the contract-design and domain lenses. It read the plan, the spec, the
research note, ADR-0089, ADR-0050 (decisions 8–21), ADR-0054, ADR-0053 (decisions 7, 17, 19, 22), ADR-0066, ADR-0022,
and the packs and charter schemas. It changed nothing. The review ran on the draft plan before any code was written.

**Limitation.** Neither the subagent nor the runner looked at Keystone S2's effective-read changes, because S2 is still
in progress. WP04 is reviewed again after the rebase.

| # | Severity | Finding | Disposition |
|---|---|---|---|
| 1 | HIGH | Step "one target per event" is an invented rule, and its basis was misread (ADR-0050 d8's amendment carries step conventions *to* lifecycles, not the reverse) | **Fixed.** Dropped. Only decided refusals remain (plan item 2) |
| 2 | HIGH | Spec FR-002 and plan item 3 disagreed on moves for on-demand steps | **Fixed.** Moves are allowed on on-demand steps; the spec is corrected |
| 3 | MEDIUM | Refusing a transition into an on-demand step, and refusing `completes_when` on one, were inferred | **Fixed.** Both dropped |
| 4 | MEDIUM | Duplicate guards on one edge were undefined | **Fixed.** A guard stands once per source and edge. The read states "every entry applies; order carries no meaning" |
| 5 | MEDIUM | Cross-pack resolution on the pack read was over-claimed; the dependents check may miss the new references | **Fixed.** WP03 extends the dependents check; the read refuses unresolvable references with the unreadable answer |
| 6 | MEDIUM | Implicit transitions were not materialised, which would force a later breaking change | **Fixed.** Every step's effective transitions are served, `implicit: true` where none were authored |
| 7 | MEDIUM | Decision 10's "brings into force" question had to be stated as left open | **Fixed.** Stated in plan item 6 |
| 8 | LOW | The guard read lacked `description` and the asset link; the scope of a guard's cross-pack asset was unsaid | **Fixed.** Both added; `<pack>::asset:` stays refused, per ADR-0054 d11 |
| 9 | LOW | The order of sibling enhancements was unspecified | **Fixed.** EffectivePromptQuery's enhancer order is reused |
| 10 | LOW | One fault got different codes depending on where it was judged | **Fixed.** One code and detail per fault |
| 11 | LOW | The name `add_lifecycle_guards` was chosen without saying so | **Fixed.** Recorded in plan; ADR-0089 amendment in WP06 |
| 12 | NIT | A union-typed `addedBy` generates poorly in clients | **Fixed.** Now a discriminated `source` object |
| 13 | NIT | The restated `GuardEntry` copies could drift | **Fixed.** A parity test in WP01 pins them equal |

The review confirmed as sound: expanding lifecycle transitions with merged guards; the packs change as `### Added`
and the charter change as `### Breaking`; actions out of scope.
