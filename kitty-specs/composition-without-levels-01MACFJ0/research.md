# Research: composition without levels

The rulings settle A, B (with its refinement), a1 and a5. This file records the evidence behind the design's choices and
the facts verified for it. The design calls are in [design.md](design.md) §11.

## Sources

| Source | Revision | What it gave |
|---|---|---|
| Charter | `origin/main` `827475117` | The code and records cited in the design, by line |
| Mission C (#835) | `feat/pack-modified-since-registered-01MABJMV` `70bd386d2` | `PackRegistrationNotices` on every write; `registrationState`; ADR-0093's structure of ruled points (R) and design calls (DC) |
| Wayfinder | `d01c443` (#123 merged as `a302785`) | Rulings A to C; answers 1, 5 and 8; the handover's Q1, Q3, Q4 and Q8; the composing-packs reference; research §22, §24, §26 and §27 |
| Charter's evaluation | Op `01MABHPG6NFSV28P73QN89GMMH` (`synthesis.md`, `architect-lens.md`, `opposed-lens.md`) | The gaps, the sites ordered by level, and the A, B and C options |
| #123 assessment | Op `01MABQMJSB9K1DJXE57D9GGR6V` (`wf123-assessment.md`) | The S2 contents; options for dialog Q2 to Q6 |
| Keystone page §15 | `docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md:1020-1191` | The records in conflict and the S1 to S4 sequence |
| Open Packs | `origin/main` `65469d02` | The full-URN check below |

## Decisions and evidence

| Decision | Choice | Evidence |
|---|---|---|
| Winner | The holder that builds on every other holder | R1. `PackGraph.buildsOn` already gives `depends_on` ∪ `parent_pack`. `isDistribution`'s reach (`PackCompositionResolver.java:1048-1053`) is the transitive form |
| Contestants | The maximal holders | A finite partial order with one maximal element has a greatest element, so "one maximal holder" is "builds on every other". This is the form that names contestants when there is no winner |
| Settlement | Only from a pack that builds on every contestant; a5 among settlers | R2, R7. Deleting the level clause of `isDistribution` (`:1040-1043`) is the opposed lens's "deleting a filter, not designing a new rule"; a5 replaces `TWO_DISTRIBUTIONS` |
| Bare redefinition | Refused `pack_sibling_conflict` | R6 (a1, dialog Q2). The #123 assessment's (c)2 recommended "refused": the same rule as a5, no shape, no transition (Q5) |
| Entry shape | Two forms, `replaces` and `member`, each with `version` | The rulings call both "an overrides entry". Q8 asks for the source pack by stable id (the ULID, R8) and a version (DC-0, a label) |
| Integrity | Replacement judged by C21; a settlement gated under DC-5 | R1, "subject to inherited integrity". C22 and A15 scope a lock to what the declarer builds on, and a settler builds on every contestant. DIV-219 records the settlement gap as "Recorded, not ruled" |
| Level ordering removed | Every site in design §7 | R3, D3. The evaluation named six sites; this design found five more: `STABLE_ORDER`, `EffectivePromptQuery.ORDER`, the `EffectiveSet` orders, `PackSetCheck`'s `NO_LEVEL`, and the change contests |
| Preset selection | Dependency winner; unordered holders refused; no settlement | R5. C-007: "settling a preset contest through overrides waits until a journey needs it" |
| Floor | The union of every governing preset copy in the closure (DC-2, Decided 2026-12-21) | R4. Today's floor is per level, with relaxation (`LayerMerge.java:189-202`; C31). The relayed "applied only" would have needed an applied set that no document stores (ADR-0020 ruling 3, `:215`, `:626`); DC-2 superseded it |
| Preset selection | Dependency winner plus an explicit preset replacement entry (DC-7, Decided) | R5's "Dependency order", with a1's explicitness extended to presets; reconciled in design §6 |
| Agreeing settlers | Pass when they settle the same contest and name the same member (DC-6, Decided; DC-18) | Answer 5 refined by the Architect: "Accept when they agree" |
| Refusal codes | `pack_sibling_conflict` and `override_not_permitted` only; `pack_level_violation` removed | R6 (relayed): "no new shape" for bare redefinition; reuse for invalid entries is Charter's DC-16. Both codes exist with their statuses (`CharterRefusalCode.yaml:660-663`, `:765-768`) |
| Classification | Breaking, both contracts | ADR-0022: the 0.x line may break on a minor. Members and an enum value are removed, and composition outcomes change |

## Verified facts

**Open Packs by full URN** (`65469d02`). The script is
`/tmp/claude-0/s/926661446777/scratchpad/s2-tools/op_urns.py`, run with `python3 -I`. It reads every artifact file's
`id` (or `profile-id`), keyed by kind, plus the presets, descriptors and graph documents. It finds:

- 19 packs and 747 artifact URNs, none held by two packs. The case-folded check is also clean.
- 8 preset ids (`default`, `minimal`, `event-driven`, `go`, `base`, `qa`, `rust`, `spdd`), each held by one pack.
- No descriptor `overrides`, no `parent_pack`, no graph `overrides` edge, and 5 `enhances` edges.
- `pack_level` is declared by all 19 packs: 12 `org` and 7 `built-in`. Every pack with `depends_on` declares it.

This agrees with the evaluation's opposed lens at `7965ea64`. It must be re-run before landing (NFR-001).

**Charter's example packs** (the same script):

- 119 artifact URNs.
- `routing_catalog:default` is held by `built-in` and `org-base`, and `org-base` depends on `built-in`.
- `styleguide:reasons-canvas-writing` is held by `org-alt`, `org-base` and `project`; `project` depends on both and
  settles the org contest.
- Two graph `overrides` edges (C27), and no `parent_pack`.

**Test surface:**

- 179 test classes name a `PackLevel` constant (71 construct one, per the code review).
- 88 scenario files and 91 test resources declare `pack_level`.
- 19 scenario files touch overrides, contests or the level rule.

## Provenance of the rulings

R1 to R4 and R7 are recorded in Wayfinder `d01c443` (the rulings record; answers 1 and 5). R5 ("Dependency order;
applied only"), R6's "refused … same compose refusal … no new shape" and R8 are dialog answers relayed by the
dispatcher. Wayfinder still lists preset precedence and the applied-only reach as open (`open-decisions.md`; the
composing-packs page), and its answer 1 reads "refused or surfaced". The design labels each R-point (design §9).

## Facts added by the independent code review (verified at `827475117`)

- `schema_version` is not required (`pack-descriptor.schema.json:154-158`); an unversioned descriptor is the legacy
  shape (`:8-9`; `PackDescriptor.java:23`, `:79`). 574 of 582 scenario `pack.yaml` blocks and 83 of 91 test-resource
  `pack.yaml` files are unversioned; 10 of 19 Open Packs packs declare it.
- `InForceResolution.inRuledOrder` (`:532-542`) orders overriders by level, and `EnvironmentMarking.judge` takes the
  first applicable overrider, so the order decides marks (DC-14).
- The compose judges contests before cycles (`PackCompositionResolver.java:405-414`).
- The floor is per closure at `ClosureSnapshot:20,296`, `InForceResolution:182`, `DocumentRules:425-449`,
  `ActivationExclusionService:111-116`, `ClosureImpactCheck:80` and `ClosureQueries:358` (DC-2).
- `pack_level` places packs (`StorageRootLocations:509-523`), a replace may not change it
  (`PackRegistrationService:464-467`), and `OrgFragmentRules:37-46` and `LevelRules` read it.
- 29 feature files carry 135 `depends_on` entries (DC-4); 71 Java test files construct a level (DC-3).

## The pack-level inventory (the Operator's ruling of 2026-12-21)

Design §14.2 holds the inventory, measured on the mission branch after merging `origin/main` `9fbba9043` and on Open
Packs `e193c039`. In brief:

- 37 main files name `PackLevel`; 190 test files hold 1,302 constants.
- 17 charter schemas `$ref` `PackLevel.yaml`; 25 examples carry 46 `level:` members.
- 585 `pack_level:` lines are in 91 feature files, plus 91 test resources and 13 scripts.
- Open Packs: 19 of 19 packs declare `pack_level` (7 `built-in`, 12 `org`), 18 declare `depends_on`, and
  `charter_service_check.py` and the cross-pack house rule read the level.
- Storage is already flat (`<config-root>/packs/<name>`); the version history and activations carry no level.
- Core could not be checked: there is no local clone.

## Under DC-20 (2026-12-21)

The Operator kept `pack_level` as a free display label (DC-20). Re-derivation, with evidence:

- The descriptor has no `description` field; a pack's description is its `README.md`, the pack document, which is free
  text (`pack-document.schema.json:5`). "Like the description" therefore reads as free text.
- Open Packs' tooling (relevant to the red window of design §14.6, after DC-12 and DC-21 were decided):
  - `validate_pack_schemas.py:223` fetches schemas by name;
  - `charter_service_check.py:430` compares the offering's `level` with `pack_level`;
  - `charter_pack_doctor.py:295` passes `--pack <dir>` with no level.
- Review H1, verified: `descriptorOf` in `PackRegistrationService` returns empty for an unreadable stored pack, so
  `requireFreePackId` and `requireFreeName` skip it.

## Not researched further

- **The S3 notice.** It is out of scope. S2 only provides its input, the authored-against versions.
- **Retiring the level label everywhere (DC-3 (c)).** That is a separate decision, if wanted.
