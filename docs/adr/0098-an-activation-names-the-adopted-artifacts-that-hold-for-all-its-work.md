---
title: "ADR-0098: An activation names the adopted artifacts that hold for all its work"
description: "Accepted 2026-12-29. An optional projectWide list makes adopted artifacts roots of the project-wide part of a context read. It lists; it does not adopt."
doc_status: active
updated: 2026-12-29T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-29'
type: ADR
kind: ADR
related:
  - adr/0018-action-context-read-and-seam-access-surface
  - adr/0020-offering-and-activations
  - adr/0059-switch-gate-cascade-edges-and-activation-rulings
  - adr/0088-a-charter-is-consulted-without-a-mission
  - architecture/composition-and-activation-rules
  - architecture/offering-and-activation
  - guides/consult-a-charter-without-a-mission
audience:
  - profile: governance-lead
    guidance_text: Read this to have guidance you adopted reach people and agents who work outside a mission step.
  - profile: contract-consumer
    guidance_text: Read this for the new member of the activation document and what a context read then lists.
  - profile: charter-service-contributor
    guidance_text: Read this before you change the ownership rule, the write rules or the skipped report.
---

# ADR-0098: An activation names the adopted artifacts that hold for all its work

## Status

**Accepted**, 2026-12-29, for issue [#783](https://github.com/open-kitty/spec-kitty-charter/issues/783). Decider: the
Operator, who approved option A of the proposal on that issue and then this record, both in a local session's question
dialog.

It extends, and does not supersede, the ownership rule of
[ADR-0018](/adr/0018-action-context-read-and-seam-access-surface/) D5 (as amended 2026-11-12) and of
[ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/) decision 2: the project-wide part gains one source of
roots.

## Context

A context read lists an artifact in force through the first part of the ownership rule that reaches it. The
project-wide part starts from the directives, tactics and paradigms that no action and no mission type scopes. Guidance
a project adopted can therefore be in force and never be listed for ordinary work, in two cases a pack cannot repair:

- **A scoped directive.** A mission substep may delegate only to an artifact its step scopes
  (`substep_delegation_unscoped`), and any scope edge takes the artifact out of the project-wide part. In Open Packs,
  `DIRECTIVE_001`, `003`, `024` and `030` are delegated to, and also matter for work outside a mission.
- **A procedure or a styleguide.** Neither kind is a root, so it is listed only when a listed item leads to it. The
  procedure `landing-contributor-prs` is in force in four repositories' activations, and none of the consultations tried
  there listed it.

The Architect's direction of 2026-12-16 asks that the activation do this: these artifacts "can be activated by themselves
without going through a mission step". What holds for all the work differs per project, so the activation is the place to
say it.

## Decision

1. **`ActivationConfig` gains the optional `projectWide`**: per kind, the ids of adopted artifacts that hold for all
   the activation's work. It has the shape of `selected`. Its kinds are `directive`, `tactic`, `paradigm`, `procedure`
   and `styleguide`. The name is the ownership rule's own word for the part it feeds.
2. **It lists; it does not adopt.** An entry changes nothing about what is in force. `selected`, the required floor and
   the locks still decide that.
3. **A named artifact in force is a root of the project-wide part**, whatever its kind and its authored scope.
   - Its `listedInOwnRight` is true, and what it requires, suggests and uses as vocabulary follows as for any root,
     `unadoptedRequirements` included.
   - An item an earlier part reaches is listed once, by that part, and keeps that part's `appliesThrough`.
   - Its scope edges, applicability mark and `enforcement` keep their meaning. An inapplicable item is marked, not hidden.
4. **Both context reads list it.** The action context runs the same walk, and the project-wide part of that walk already
   lists what holds for all work. An artifact that holds for all work holds for a mission step too, including a step
   that does not scope it.
5. **Its standing is that of a listed item**: `applicable`, `inapplicable` or `undetermined`. It is no longer
   `in_force_elsewhere`, and carries no `scopedBy`: that member explains why an artifact in force is *not* listed. It
   leaves the `notListed` counts.
6. **A write is refused for an entry it adds that would not be in force**: `422 activation_invalid`, violation
   `not_in_force`, at the entry. An id the closure does not hold is `unknown_artifact`, as in `selected`. In-force is
   judged on the document as it will be stored. The rule for entries already stored is the one deny entries have (W6,
   W25): a write does not judge an entry it does not add.
7. **An entry that later leaves force stays, has no effect and is reported.** A pack change, an unselect, a deactivate
   or a preset with `replace` can cause it. So can an artifact that overrides the named one and comes into force, for
   example by a select: that write answers `200` without a warning, and the replacement does not take over the entry. It
   is in force and only counted in `notListed`, until a replace of the document names it in place of the old one. The read answers as if the entry were absent and names it in the skipped
   report's new `projectWideNotInForce`. When the artifact is in force again, it is listed again. An id the closure no
   longer holds is a stale id (`staleIds`), and the next write drops and reports it as for `selected`.
8. **Every other write keeps the member**: select, unselect, deactivate, reactivate and preset. No per-artifact operation
   changes it; a replace of the document does.
9. **Absent and empty are one document**, and an activation without the member keeps its stored form, revision and
   answers. `projectWideNotInForce` is present only when it names something. The effective reads' tag domain stays at the
   `v6` that #782 introduced: neither change is released, and an entry changes the revision the tag already covers.

## Consequences

### Positive

- A project makes adopted guidance visible outside missions without a pack change, and without affecting other projects.
- The same list serves every actor. Nobody needs to know an id beforehand to find it.

### Negative

- Whoever writes the activation has one more choice to make and to keep up to date.
- A generated client regenerates: `ActivationConfig` and `SkippedReport` are closed response schemas and gain a member.
- A service version without this member cannot read a stored document that has it. Tested with `0.1.0-rc.13`:
  - *Symptom.* Every read of that activation answers `500 internal_error` with no cause in the answer; the service's log
    says the stored activation "is not an activation document".
  - *Effect.* Other activations keep working, and `GET /activations` names this one under `unreadable`. Removing a pack
    also answers `500`, even a pack no activation uses.
  - *Recovery.* Replace the activation with a `PUT` that has no `projectWide` and no `If-Match`, or `DELETE` it. Better,
    remove the member before going back.

### Risks

- A long list makes every answer longer, and buries what matters. The guide says to name few artifacts.
- An entry out of force is easy to miss, because the read does not fail. The report names it in every context answer, and
  the guide tells readers to look there.

## Alternatives considered

- **Everything selected holds for all work.** No new member, but it floods ordinary answers: Core's activation selects
  58 items of these kinds, and an ordinary query listed 28 when this was proposed.
- **Packs mark artifacts as general.** One decision for every project, while what is general differs per project. The
  direction of 2026-12-16 places it in the activation.
- **Drop the entry when its artifact leaves force.** The next write would lose a choice the project made, although a
  pack change may bring the artifact back.
- **Refuse the write that takes a named artifact out of force.** An unselect or a preset would then fail until a replace
  removes the entry first. Deny entries set the opposite precedent.
- **Let an artifact that overrides a named one take over its entry.** The list would follow replacements by itself, but
  could then show an artifact nobody chose for all the work. The Operator decided against it on 29 December 2026: whoever
  writes the activation names the replacement.
- **Reuse an existing bucket of the skipped report.** None fits. An artifact that is merely not selected is in no bucket,
  and the others give the rule that keeps an artifact *out of force*, not an entry without effect.

## Not decided here

- Whether a preset may propose `projectWide` entries.
- Whether a per-artifact operation should add and remove an entry.
- Whether toolguides, or any other kind, may be named.
- Whether the write that takes a named artifact out of force should warn about it.
- Which artifacts each repository names. That is content.

## References

- [#783](https://github.com/open-kitty/spec-kitty-charter/issues/783): the proposal, the evidence and the approval.
- [#782](https://github.com/open-kitty/spec-kitty-charter/issues/782): `reachedBy` and `listedInOwnRight`.
- [#808](https://github.com/open-kitty/spec-kitty-charter/issues/808): constraints need a reason in a relationship's
  meaning. This record adds no rule on the number or direction of relationships.
