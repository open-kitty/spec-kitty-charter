---
title: "ADR-0106: An expected artefact declares where its path starts"
description: "Accepted 2027-01-01. path_pattern is read in the Mission's own directory, and an artefact kept in the project says so with base: project."
doc_status: active
updated: 2027-01-02T00:00:00Z
decision_status: Accepted
decision_date: '2027-01-01'
type: ADR
kind: ADR
related:
  - adr/0044-mission-types-consolidated-into-one-sanitized-shape
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0054-guards-are-enforced-checks-implemented-by-executable-assets
  - adr/0104-a-failed-step-is-the-clients-to-handle
audience:
  - profile: pack-author
    guidance_text: Read this to say whether an artefact is one of the Mission's own papers or a file of the project.
  - profile: core-maintainer
    guidance_text: Read this for where an executor looks for a declared artefact, and what it must not infer.
  - profile: charter-service-contributor
    guidance_text: Read this before you change path_pattern or path_conventions in the Mission Type schema.
---

# ADR-0106: An expected artefact declares where its path starts

## Status

**Accepted**, 2027-01-01, for issue [#939](https://github.com/open-kitty/spec-kitty-charter/issues/939).

**Accepted by the Operator** on 1 January 2027, in a local session: "Accept 940, it makes sense." Nothing in the schema,
the service or a pack changes with this record; the change that builds it follows.

It amends [ADR-0044](/adr/0044-mission-types-consolidated-into-one-sanitized-shape/): the two artefact entries gain `base`,
and `path_pattern` gets a stated start. The change that builds it annotates ADR-0044.

## Context

The Architect's clarification for Operation Second Light, as relayed to the session that wrote this record (Wayfinder does
not hold it): authored material describes logical placement and what artefacts
are expected; the executor resolves the actual place, revision, branch and worktree. Where the contract cannot express
something, it is to be extended here, not made up for with a rule in the executor.

`path_pattern` is "a glob in the mission's workspace" (ADR-0044), and no record says which directory that is. Two readings
are in use:

- **The Mission's own directory.** Nearly every pattern in Open Packs `v0.8.1` means this: `spec.md`, `tasks/WP*.md`,
  `evidence/*.md`. Core and the custody service read all patterns this way.
- **The project.** The `documentation` type declares `docs/**/*.md`, and its step writes the project's pages. Read in the
  Mission's directory, that output is never found. Up to Open Packs `v0.8.0` it was blocking, so the step could not complete;
  `v0.8.1` no longer requires it
  ([spec-kitty#8817](https://github.com/open-kitty/spec-kitty/issues/8817),
  [open-packs#584](https://github.com/open-kitty/open-packs/issues/584)).

The name does not settle it: `research/source-register.csv` is a Mission paper in the `research` type, whose
`path_conventions.workspace` is the project directory `research/`. An executor that guessed from `path_conventions` would
look for that file in the wrong place.

## Decision

1. **`path_pattern` starts at the Mission's own directory** when nothing else is said. That is the directory in which the
   executor keeps the Mission's record. Its name and location are the executor's; a definition does not name them.
2. **An expected input or output may declare `base: project`.** Its pattern then starts at the root of the project.
   `project` is the only value, and absent means decision 1.
3. **`path_conventions` are directories of the project.** ADR-0044 already calls them project-workspace
   directories. They tell a performer where work goes. An executor does not derive an artefact's base from them.
4. **A base is a logical place, not a branch or a checkout.** On which branch a Mission's papers are recorded, and in which
   checkout a project file is looked for, stays with the executor. It decides by the base, never by a file's name.
5. **A required project artefact proves only that a matching file exists.** It may have been there before the step. An author
   who needs to know that this step wrote it uses a guard (ADR-0054).
6. **The resolved read serves it** as `base` on the expected artefact, absent when undeclared.

## Consequences

### Positive

- The `documentation` type can say what it means with one line per output, and can require its pages again.
- No released definition changes meaning: the default is how Core and custody already read every pattern.
- An executor no longer needs names to place an authored file. Core does that today for some directory names
  ([spec-kitty#8849](https://github.com/open-kitty/spec-kitty/issues/8849)).

### Negative

- Core refuses a definition with a field it does not know, and the custody service passes over it and looks in the wrong
  place. Both must learn `base` before a pack uses it.
- Core's Charter client copies the fields it knows, so a definition read from the service loses `base` without an error until
  Core copies it.
- Core's acceptance check still resolves a path convention that is also a declared artefact in the Mission's directory
  (`validate_mission_paths`). Aligning it is Core's.

### Risks

- Project files are the project's. An executor that may write a Mission's papers has no permission from this field to write
  the project's.

## Not reopened here

**Is a required output also required when a step sends the Mission back?** Today, yes:
[ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/) decision 13 has a blocking output guard every
transition out of its step, and [ADR-0104](/adr/0104-a-failed-step-is-the-clients-to-handle/) kept that and holds the options
for later. The trial adds a case to it: a step "agree the treatment" had two ways out, `agreed` and `look-again`, and a
required output, the agreement. The Mission cannot be sent back until the paper that could not be agreed has been written.

## Alternatives considered

- **Say only that the base is the Mission's directory, and add no field.** The smallest change, and it makes the packs
  unambiguous. Rejected as the whole answer: the `documentation` type then cannot declare its real output at all.
- **Let the executor also look under `path_conventions`** (option 2 of spec-kitty#8817). Rejected: it infers a place from a
  different field. Applied to every convention rather than `deliverables` alone, it also gives the wrong answer for
  `research/source-register.csv`.
- **A prefix in the pattern**, such as `project:docs/**`. Rejected: every reader of a pattern would have to parse it, and a
  reader that does not would silently match nothing.
- **A named root per artefact, declared by the author.** More general, and no Mission Type needs it.

## References

- ADR-0044 (the artefact entry and `path_conventions`); ADR-0050 decision 13; ADR-0054; ADR-0104.
- The trial: `instrument-conservation`, a Mission Type written for it, run from supply to landing in
  [spec-kitty#8851](https://github.com/open-kitty/spec-kitty/pull/8851).
