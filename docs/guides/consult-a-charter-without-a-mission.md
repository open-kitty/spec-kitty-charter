---
title: Consult an activation without a Mission
description: Ask an activation what applies to your work when you state a profile and your circumstances and no Mission type or step, and read what the answer does and does not claim.
doc_status: draft
updated: 2027-01-01T00:00:00Z
type: Guide
kind: How-To
related:
  - guides/run-the-service
  - adr/0088-a-charter-is-consulted-without-a-mission
  - adr/0098-an-activation-names-the-adopted-artifacts-that-hold-for-all-its-work
  - adr/0102-a-step-s-guidance-has-an-address-of-its-own
  - adr/0018-action-context-read-and-seam-access-surface
  - adr/0105-guidance-is-served-over-mcp-by-the-running-service
  - guides/connect-an-agent-over-mcp
  - architecture/resolution-model
audience:
  - profile: contract-consumer
    guidance_text: Follow this to read applicable governance for ad-hoc work, with no CLI and no Mission runtime.
  - profile: governance-lead
    guidance_text: Read this to see what an actor outside a Mission is told by the governance you established.
---

# Consult an activation without a Mission

An activation establishes a way of working for a context. Anyone who works in that context can ask it what applies,
whether or not the work is a step of a Mission. This page shows the one read that answers
([ADR-0088](/adr/0088-a-charter-is-consulted-without-a-mission/)). You need a running service, an activation and a
token with the scope `activation:read` ([scoped tokens](/guides/run-the-service/#give-a-client-less-than-the-full-token)). An agent that supports MCP can ask
the same without building addresses: [Connect an agent over MCP](/guides/connect-an-agent-over-mcp/).

## Ask

These commands use port `18080`, as [Run the service](/guides/run-the-service/) does. Use your service's port.

```bash
api=http://127.0.0.1:18080/api/v1
id=my-project   # your activation's id
auth="Authorization: Bearer $CHARTER_TOKEN"

# What applies to anyone working here.
curl -sS -H "$auth" "$api/activations/$id/context"

# As a profile, doing a kind of work, with the bodies inline.
curl -sS -H "$auth" \
  "$api/activations/$id/context?agentProfile=architect-alphonso&env=activity:design-review&include=body"
```

State what you know and nothing else:

| You state | With | It adds |
| --- | --- | --- |
| The Mission step you take part in, if any | `missionType=<id>&action=<id>` | The step's own walk (`action`) and what the Mission type scopes (`mission_type`); the same items as the step's own address ([which address to use](#which-address-to-use)) |
| The profile you work as | `agentProfile=<id>` | What the profile's governance walk reaches, when the activation puts the profile in force |
| Your circumstances | `env=<facet>:<value>`, repeatable | A mark on each item that writes conditions; it lists nothing more and nothing less |
| How far suggestions go | `depth=0` or `1` | The suggestions one `suggests` hop away |
| What to serve inline | `include=title`, `include=body`, `include=considerations` | Each item's title, body or considerations |
| What else is in force | `include=not_listed` | Every artifact in force nothing you stated reaches, with its standing |
| Material you mean to read | `consult=<kind>:<id>`, repeatable | Its standing toward your work; it lists nothing more |

The dimensions combine: a step of a Mission and a profile in one request answer the step's guidance and what the
profile adds, each item labelled by the part that reached it first (`action`, `mission_type`, `profile`, `project`).
If you know a role and no profile, ask `GET …/roles/{role}/profile-selection` first and state the profile it picks;
Charter does not assign roles or check that you hold one.

## Which address to use

The guidance for a Mission step has two addresses. One service answers both.

| | The step's own address | The general address |
| --- | --- | --- |
| Address | `…/mission-types/{missionType}/actions/{action}/context` | `…/activations/{id}/context` |
| Use it when | You hold a step of a Mission | There may be no step, or you want what only this answer has: `notListed`, `unadoptedRequirements`, `consulted` |
| Get there | The step's `effective-context` link | The activation's `consultation` link |
| You must state | The Mission type and the step | Nothing |
| You may state | `agentProfile`, `env`, `include`, `depth` | Those, and `missionType`, `action` and `consult` |
| Mission type in force | The guidance | The same guidance for the same step, profile, `env`, `include` and `depth` |
| Mission type **not** in force | No items, whatever the profile: there is no step to run | What your profile reaches and what holds for all work |

**So do not take an empty list for "no guidance", or a filled one for "this step may run".** At both addresses, look at
`skipped.missionTypeNotInForce`: when it names your Mission type, the activation does not put it in force.
`completeness` does not tell you: both answers are `complete`, because nothing is missing from either.

You can reach a step's guidance by links alone. From the activation:

1. `artifacts` with `kind=mission_type` lists the Mission types.
2. An item's `effective-artifact` is the Mission type. Each entry of its `steps` has a `self`.
3. That `self` is the step. Its `effective-context` is the guidance, a template you fill with your `agentProfile` or
   leave empty.

## Read the answer

```json
{
  "agentProfile": {"artifactId": "architect-alphonso", "state": "active", "reason": "selected"},
  "artifacts": [
    {"kind": "directive", "artifactId": "DECISION_RECORDS", "state": "active", "reason": "selected",
     "enforcement": "advisory", "appliesThrough": "profile", "packId": "team",
     "listedInOwnRight": true,
     "reachedBy": [{"source": "agent_profile:architect-alphonso", "relation": "requires",
                    "when": "when a design is decided"}]},
    {"kind": "directive", "artifactId": "JAVA_STYLE", "state": "active", "reason": "selected",
     "enforcement": "required", "appliesThrough": "project", "packId": "team",
     "listedInOwnRight": true,
     "applicability": {"outcome": "undetermined", "failed": [],
                       "open": [{"facet": "team::language", "reason": "unstated", "values": ["cobol", "java"]}]}},
    {"kind": "styleguide", "artifactId": "adr-style", "state": "active", "reason": "selected",
     "appliesThrough": "profile", "packId": "team",
     "listedInOwnRight": false,
     "reachedBy": [{"source": "agent_profile:architect-alphonso", "relation": "requires",
                    "when": "when writing a decision record",
                    "reason": "One form keeps the records comparable."}]}
  ],
  "unadoptedRequirements": [],
  "notListed": {"inForceElsewhere": 1, "inForce": 1},
  "consulted": [
    {"kind": "directive", "artifactId": "TEST_FIRST", "title": "Test first", "standing": "in_force_elsewhere",
     "scopedBy": ["action:software-dev/implement"]}
  ],
  "skipped": {"projectWideNotInForce": [{"kind": "procedure", "artifactId": "landing"}]},
  "environment": [
    {"facet": "team::activity", "values": ["design-review"], "origin": "request", "classification": "supplement"}
  ],
  "revision": "sha256:…",
  "governanceFingerprint": "sha256:…"
}
```

This is the contract's example with members left out of each object (`required`, `policy`, the links, the rest of
`agentProfile` and of `skipped`) and without `tensions`, `enhancements` and `inapplicable`; no list is shortened. One
entry is added to it, in `skipped`: the activation names a procedure for all work that is no longer in force
([what to do then](#have-adopted-guidance-listed-for-all-work)). Each
item carries six separate facts. Do not merge them:

| Member | Says | Does not say |
| --- | --- | --- |
| `state`, `reason` | Whether the activation puts the item in force, and why | That it pertains to your work |
| `enforcement` | How strictly a directive binds where it applies, as its author wrote it | That it applies here |
| `applicability` | Whether it pertains to the circumstances you stated: `applicable`, `inapplicable` or `undetermined` | That you may or may not act: it is no permission and no exemption |
| `appliesThrough` | Which part reached it first: `action`, `mission_type`, `profile` or `project` | How important it is, or that a `profile` item is not project-wide too |
| `listedInOwnRight` | Whether the read starts from the item: your step or Mission type scopes it, it is project-wide, or it is an ancestor of your profile | How important it is |
| `reachedBy` | Which listed artifacts, or your profile, require or suggest it, with the `when` and `reason` their author wrote | Whether a `when` holds, or, of an item listed in its own right, that a `when` limits it |

An item in force with no `applicability` writes no condition and pertains everywhere. `undetermined` means a fact is missing:
`open` names the facet and its values, so state one and ask again.

Look at `listedInOwnRight` before you use a `when` in `reachedBy`. In the example the profile requires two items under
a condition:

- `adr-style` has `listedInOwnRight: false`. It is listed only because the profile requires it "when writing a decision
  record", so you decide whether your case is that one.
- `DECISION_RECORDS` has `listedInOwnRight: true`. It is project-wide as well, so it is listed whatever the profile says.
  "When a design is decided" limits the profile's requirement, not the item.

Both are in force and listed either way; Charter evaluates no `when`. Where several relationships reach an item, each is
given with its own words, and one without a `when` states no condition of its own.

A condition does not carry down a chain. If your profile requires a procedure only in one case, and the procedure requires a
tactic with no condition, the tactic's `reachedBy` shows no `when`. Follow `source` back to the procedure's own item to find
it, until you reach your profile or an item listed in its own right.

An item without `reachedBy` was not reached through a followed `requires` or `suggests` relationship: it is listed in its
own right, or it is a glossary context that listed items use. Suggestions are followed only as far as `depth` goes, so at
`depth=0` no `suggests` relationship is given, even between two items in the list.

With `depth=1` the list also holds **suggestions**: artifacts a listed item suggests that the activation does not
select. A suggestion has `state: inactive` and a `suggestion` member. It is available material, not governance, and
its `appliesThrough` says how it was reached, not that it applies.

## What the answer does not claim

- **It is not the whole of the governance.** `notListed` counts every artifact in force that nothing you stated
  reaches: in force elsewhere (for example a directive only a step of a Mission scopes) or in force and reached by
  nothing you stated. They are established, and they bind where they apply. Follow `not-listed` (or ask
  `include=not_listed`) for each with its standing and, when in force elsewhere, the steps or Mission types that own it. If your work is one of them, state it
  and ask again: the service does not decide that for you.
- **It does not lose what is required and not adopted.** `unadoptedRequirements` names what a listed item requires
  that the activation does not put in force, such as a procedure your profile requires. It does not apply. Its
  `requiredBy` names each source with the condition, if any, under which that source requires it, so you can tell a gap
  that matters to your work from one that does not. To read its title, ask for it with `consult`.
- **Asking about material does not make it apply.** `consulted` gives each artifact you named one standing:
  `applicable`, `inapplicable` or `undetermined` (listed, by its mark in your environment), `available_suggested`,
  `in_force_elsewhere` (with the steps or Mission types that own it), `in_force` (nothing you stated reaches it),
  `available` (on offer, not adopted) or `not_available` (not on offer here). Each artifact on offer comes with its
  `title`, here and in the `not_listed` inventory, so you can tell which is worth reading.
- **Text is not a relation.** A profile's body may cite directives by name; only its graph relations put governance in
  this answer. With `include=body`, read a citation as text.
- **It does not turn available material into governance.** An artifact the activation does not put in force is
  never an item in force: it appears only as a suggestion, marked as one. The answer's `artifacts` link lists every
  artifact out of force with its state and reason; `skipped` names what the activation's document selects,
  denies or names for all work and what its packs require, where that has no effect. A profile that is held and not in force is answered in `agentProfile` with its state, and adds nothing.
- **It does not check what you told it.** `environment` gives each fact its origin, `established` (the activation's)
  or `request` (yours). The service resolves from both and verifies neither.
- **It does not judge.** It lists and marks. Weighing the guidance and doing the work are yours.

## Have adopted guidance listed for all work

Some guidance you adopted is in force and still not listed when no Mission is stated: a directive a Mission step scopes,
or a procedure or styleguide nothing listed leads to. If it holds for all the work, name it in the activation's
`projectWide` ([ADR-0098](/adr/0098-an-activation-names-the-adopted-artifacts-that-hold-for-all-its-work/)):

```json
{
  "selected": {"directive": ["DECISION_RECORDS", "TEST_FIRST"], "procedure": ["landing"]},
  "projectWide": {"directive": ["TEST_FIRST"], "procedure": ["landing"]}
}
```

- Each entry must be in force, or the write is refused with `not_in_force`. The list adopts nothing.
- A named item is listed with `appliesThrough: project`, together with what it requires. A Mission step that scopes it
  still lists it once, as `action`.
- Its conditions and `enforcement` stay as authored: an advisory item stays advisory.
- An entry can lose its effect later, and the read does not fail: the item is just no longer listed. Look at
  `skipped.projectWideNotInForce` whenever you read the answer, and after each change of the activation or its packs. It
  is present only when an entry has no effect. What to do depends on the cause:
  - Another artifact now overrides it (`skipped.overridden` names which one). The replacement does not take over the
    entry: name the replacement in `projectWide` in place of the old one.
  - It is no longer selected, or it is deactivated. Adopt it again, or replace the activation without the entry.
- Name few. Each entry, and what it requires, is in every answer.

## Record what governed the work

The answer is the same for the same `revision`, `governanceFingerprint` and request. Keep the pair with the work, for
example in a commit trailer: together they name the activation document and the packs the answer was resolved from.
