---
okf_version: "0.2"
title: A built-in guard declares review independence, with the separation rule in the definition
description: "builtin:review-independent compares the actors of named reviewer and implementer events under the separation rule the entry's config states; the contract owns its schema."
doc_status: active
updated: 2026-12-26T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0054-guards-are-enforced-checks-implemented-by-executable-assets
audience:
  - profile: pack-author
    guidance_text: Read this before you declare review independence on the edges that approve work.
  - profile: core-maintainer
    guidance_text: Read this for how a client evaluates builtin:review-independent and what it must record on actors.
---

# A built-in guard declares review independence, with the separation rule in the definition

**Review independence was a rule hard-coded in Core (`REVIEW_NOT_INDEPENDENT`), and no definition could declare it.**
On 26 December 2026 the Operator ruled that it belongs in the definition, as a guard, and Core keeps its interim check
until a definition declares one ([#897](https://github.com/open-kitty/spec-kitty-charter/issues/897); ADR-0054,
Amendment 2026-12-26).

- **Before:** the closed built-in list held six ids, and none expressed independence.
- **After:**
  - `builtin:review-independent` joins the list. A transition entry naming it states the rule in `config`:
    `separation`, clauses over `role`, `profile` and `tool` of which at least one must differ;
    `reviewer_events` and `implementer_events`, the events whose actors are reviewers and implementers; and
    optionally `since_events`, the events that restart the history it reads. The guard knows no lifecycle words.
  - The foundation rule, the roles differ and the profile or the tool differs, is
    `separation: [[role], [profile, tool]]`.
  - The config schema is the packs contract's, `interfaces/builtin-review-independent.config.schema.json`, whose
    descriptions state the evaluation. A guard implemented by it declares no `config_schema`, and Charter checks every
    entry's config against the published file, at load and at composition. Every event the config names must be one
    the guarded subject's transitions are taken on (`next` always allowed).
- **What the guard does not do:** it verifies no identity and sees only acts recorded as transitions. A definition
  names every event an implementer takes, the event-less move to review (`next`) included.
- **For consumers:** a reader with a closed list of built-in ids adds the new one (`### Breaking` in the packs
  CHANGELOG). The charter contract's shapes do not change.
