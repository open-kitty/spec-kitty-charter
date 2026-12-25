---
title: "ADR-0096: Lifecycle transitions carry actions, and an executor may provide one by id"
description: "Accepted 2026-12-24. A lifecycle transition carries an ordered on_transition list: emit an event, run a pack asset, or an executor action such as land."
doc_status: active
updated: 2026-12-25T00:00:00Z
decision_status: Accepted, built 2026-12-25
decision_date: '2026-12-24'
type: ADR
kind: ADR
related:
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0051-event-registry-a-thin-provider-neutral-consistency-check
  - adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions
  - adr/0054-guards-are-enforced-checks-implemented-by-executable-assets
  - adr/0089-the-mission-type-references-its-work-package-lifecycle
audience:
  - profile: pack-author
    guidance_text: Read this for how a lifecycle transition declares what happens when it is taken, and which executor-provided actions a pack may name.
  - profile: charter-service-contributor
    guidance_text: Read this before building action points on lifecycle transitions, their refusals and their place in the resolved mission-type read.
  - profile: core-maintainer
    guidance_text: Read this for the actions the resolved definition serves on each work-package transition, and which of them Core performs itself.
---

# ADR-0096: Lifecycle transitions carry actions, and an executor may provide one by id

## Status

**Accepted**, 2026-12-24. Decider: the Operator (as Architect), in this Mission's session question dialog of
24 December 2026: "Accept" (the record as drafted, the `run` kind and `action/1` included), open question 1 ruled at
its recommended default **(a)**, a closed list in the contract. The Operator ruled in the same dialog that this
Mission also builds ADR-0051's event registry kind, so that `emit` resolves as decision 2 says.

It **builds** [ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/) decision 15 for the
`on_transition` point of a lifecycle transition, and [ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/)
decision 16 as amended by [ADR-0053](/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions/) decision 17
(both accepted). It **settles** the field ADR-0053 decision 17 left to the schema work. It **adds** a third action
kind, the executor-provided action (decisions 3 and 4), which no accepted record holds, and **replaces** decision 16's
point shape `{emit: [<event>]}` with an ordered list of actions (decision 1), which is not built.

### Amendment 2026-12-25: built

Decisions 1 to 7 are **built** by the lifecycle-transition-actions Mission (`lifecycle-transition-actions-01MAMTH2`), and qualified through the
running service and the generated client (`kitty-specs/lifecycle-transition-actions-01MAMTH2/qualification/`). The build
settles the following points the decisions left open.

- **The closed list** is the `enum` of `lifecycle.schema.json`'s `executor_action`; the load reports that one schema
  failure under the violation `executor_action_undeclared`, and a parity test pins the schema, the domain's
  `ExecutorAction` and the served `MissionLifecycleAction.executorAction` equal.
- **The served action** is a flat `MissionLifecycleAction`: `kind`, exactly the operand of its kind
  (`executorAction`, `asset {pack, id}`, `event {namespace, type}`), `config` as compact JSON text, `source` (a
  `MissionGuardSource` of kind `lifecycle`) and `_links`, which name a `run`'s asset read in the read's scope.
- **A cross-pack `run`** resolves through the lifecycle's pack's `depends_on` closure, by the mechanism guards now use
  ([ADR-0054](/adr/0054-guards-are-enforced-checks-implemented-by-executable-assets/), Amendment 2026-12-25).
- **The refusals** of decision 6 are the compose's when they need the closure: at registration `event_unresolved`
  and a cross-pack asset that is not executable answer `422 validation_failed`, a missing cross-pack asset the
  reference codes, and a same-pack `run` the per-pack closure's `artifact_schema_error`.
- **A `run` under an activation** links its asset only when the pack in force for the id is the pack the action names.

## Context

- The Operator ruled on 24 December 2026, relayed by the Custodian Lab dispatcher, that "land" is the action of the
  work-package lifecycle transition `approved -> done`, and that Core performs it.
- Charter rc.10 cannot say so. `lifecycle.schema.json`'s `Transition` is closed (`from`, `to`, `event`, `guard`), and
  the served `MissionLifecycleTransition` is closed (`from`, `to`, `event`, `guards`). ADR-0050 decisions 15 and 16
  are accepted and not built: the lifecycle-provision Mission built "guards but no actions" (Operator, 22 December;
  ADR-0050, Amendment 2026-12-22).
- Until a transition can carry its action, a software-development work package stays `approved` after it lands,
  because nothing in the definition says that landing is what `approved -> done` does. Core's rebuild of work-package
  execution (Cloud Kitty) needs it.
  *(Annotated 2026-12-25: read "a software-development lifecycle cannot author the landing as the action of its
  `approved -> done` transition, so nothing tells Core to perform it". The states carry no meaning of their own;
  see decision 3, as clarified.)*
- The accepted action kinds do not cover landing. An `emit` asks someone to subscribe; a code asset runs pack code in
  a sandbox (ADR-0054 decision 4's hardening: a read-only repository, no network by default). Landing writes to the
  repository and is the executor's own capability.
- Wayfinder's Keystone research asks (Q13) whether actions name capabilities, and never code, until pack-supplied code
  is decided. ADR-0053 decision 17 already decided that pack code may be named behind trust; an executor-provided
  action is the capability half of Q13.
- Charter is the definition and validation authority; the executor runs the machine (ADR-0050 decision 2). Nothing
  here gives Charter execution semantics.

## Decision

1. **A lifecycle transition may carry `on_transition`: an ordered, non-empty list of actions.** Each action has
   exactly one kind key: `emit`, `run` or `executor_action`. The list is declaration order; Charter assigns it no
   execution meaning beyond the order the author wrote. This replaces ADR-0050 decision 16's point shape
   `{emit: [<event>]}`, so that the three kinds sit in one ordered list. `on_enter` and `on_exit` (decision 15), and
   action points on Mission-level step transitions, are not in this record.
2. **The accepted kinds.**
   - `emit: <event>`, an event type authored as the joined string or as `{namespace, type}` and stored as
     `{namespace, type}` ([ADR-0053](/adr/0053-operator-rulings-on-the-pack-ecosystem-open-questions/) decision 25),
     resolved against an event registry in the pack's `depends_on` closure
     ([ADR-0051](/adr/0051-event-registry-a-thin-provider-neutral-consistency-check/) decision 9).
     *Corrected 2026-12-24, before any build: the accepted draft said "as the joined string" only, which contradicted
     ADR-0053 decision 25; the record follows that accepted ruling.*
     *Ruled 2026-12-25 (Operator, this Mission's question dialog), clarifying ADR-0053 decision 25 and ADR-0051 decision
     9: both authoring forms are preserved. A file stores what its author supplied; no writer rewrites an author's
     file, guesses a namespace boundary or resolves the closure to normalize an event reference. The canonical
     `{namespace, type}` applies to a resolved reference: when Charter resolves an `emit` against a registry of the
     closure, the resolved definition serves `{namespace, type}` from the matching registry entry. An `emit` that
     resolves to no entry, or a joined form that matches more than one, is refused at the validation boundary
     (`event_unresolved`). No lookup mechanism, auxiliary registry, parsing heuristic or compatibility layer is added.*
   - `run: {asset, config?}`, where `asset` is `asset:<id>` or `<pack>::asset:<id>`, resolved through the pack's
     `depends_on` closure, and the asset declares an `executable` block (ADR-0054 decision 5). `config` is an open
     object passed to the asset. The asset is run behind the trust policy of
     [#157](https://github.com/open-kitty/spec-kitty-charter/issues/157), and until then only from packs the project
     trusts (ADR-0053 decision 17). The interface the client runs it to is `action/1`: the same input object as
     `guard/1` and exit 0 for done, any other exit for failed; no verdict is read.
3. **A third kind: the executor-provided action.** `executor_action: <id>`, with an optional `config` object, names an
   action that the executor performs with its own code, such as `land`. Charter neither runs it nor describes what it
   does: the id is a name the executor answers to.
   *Clarified 2026-12-25 (Operator, relayed by the dispatcher): "Ensure that 'land' is treated as an authored
   invocation of an execution capability, not a special meaning attached to 'approved' or 'done'. Core remains
   responsible for safe incorporation and truthful recording of the operation's outcome. A failed operation must not
   falsely record successful completion." An executor action means what the author declares where it is written: the
   states it sits between carry no meaning of their own, and a lifecycle may declare `land` on any transition or on
   none. Charter declares the invocation only. The executor performs it, incorporates its result safely and records its
   outcome truthfully: when the action fails, the executor does not record the transition as taken or the target state
   as reached.*
4. **Executor action ids are a closed list, versioned with the contract,** as `builtin:` guard ids are (ADR-0054
   decision 6). The first list is `land`. A pack that names an id outside the list is refused at load, and before a
   whole-pack write, with the violation `executor_action_undeclared`; `pack-doctor` refuses it the same way. A client
   refuses an id it does not implement. An id joins the list by a contract minor, when an executor declares that it
   provides it.
5. **The resolved read serves the actions.** Each `MissionLifecycleTransition` of the resolved mission-type read
   ([#859](https://github.com/open-kitty/spec-kitty-charter/pull/859)'s shape) gains `actions`, always present and
   empty when the edge has none. A `"*"` or list `from` carries its actions onto every expanded edge. Each served
   action names its kind and its operand (`event`, `asset` with its pack, or `executorAction`), its `config` and its
   source (the lifecycle and its pack). The read's revision identity (its ETag) covers the actions, so a change to an
   action changes the tag.
6. **Refusals.** Besides decision 4's code: an `emit` that resolves in no registry of the closure is refused
   (ADR-0051 decision 9), and a `run` whose asset does not resolve, or declares no `executable` block, is refused with
   the reference refusals guards use today.
7. **No enhancement adds actions here.** A step enhancement's or mission type's additions to lifecycle transitions stay
   guards only (ADR-0089 decision 6); adding actions through them is left to
   [#434](https://github.com/open-kitty/spec-kitty-charter/issues/434).

## Consequences

- The foundation pack's software-development lifecycle can declare `approved -> done` with
  `on_transition: [{executor_action: land}]` (Open Packs content, filed there). The landing is that declaration's, not
  the states': another lifecycle may author `land` elsewhere, or not at all.
- A failed action is the executor's to record truthfully: it does not record the transition as taken (decision 3, as
  clarified).
- Core reads which transition lands from the definition, not from its own code.
- Adding an executor action needs a Charter contract minor. That couples a new executor capability to a Charter
  release, as a new built-in guard is coupled today.
- Emitting requires the event registry kind of ADR-0051, which is accepted and not built.
  *Annotated 2026-12-25: built by the Mission of the Amendment below.*

## Open questions (ruled 2026-12-24)

Question 1 is ruled (a); question 2 is ruled by acceptance: `run` uses `action/1`.

1. **Where the list of executor actions is declared** (decision 4). Recommended: **(a)** a closed list in the contract,
   as for built-in guards: checked offline by `pack-doctor`, the same answer on every deployment, and the ETag a
   function of the packs alone. **(b)** Deployment configuration lists the actions its executor provides, and
   registration refuses others: a new action needs no Charter release, but a pack's validity then depends on the
   deployment, and `pack-doctor` needs the list passed in. **(c)** The client names the actions it provides on each
   read, and the read refuses a definition that names others: the most decoupled, but the same definition reads
   differently per client.
2. **Whether `action/1` is right for `run`** (decision 2), or the interface waits for #157.

## Alternatives considered

- **Land as an emitted event that Core subscribes to.** Keeps one kind, but an event is a notification that anyone
  may ignore, not a step the transition entails, and the registry would carry an executor's capability as an event.
- **Land as a code asset.** Pack code would need repository write access and credentials, which ADR-0054's sandbox
  denies and #157 has not decided.
- **A free executor id, not checked.** Lets a typo stand until an executor refuses it at run time; the brief asks for a
  refusal with a named code.

## References

- ADR-0050 decisions 2, 15 and 16; ADR-0051; ADR-0053 decision 17; ADR-0054 decisions 4 to 6; ADR-0089 decisions 6
  and 11.
- Wayfinder: Keystone research Q13; Operation Crossroads `supplying-side.md`, gap G10.
- Charter #434, #157; pull requests #845, #859, #871.
