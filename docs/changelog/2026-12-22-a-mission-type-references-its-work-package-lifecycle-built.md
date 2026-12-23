---
okf_version: "0.2"
title: A mission type references its work-package lifecycle (built)
description: "A mission type names its work-package lifecycle and adds guards; steps declare transitions, moves and completion; references may cross packs."
doc_status: active
updated: 2026-12-22T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0089-the-mission-type-references-its-work-package-lifecycle
  - adr/0050-mission-types-and-lifecycles-as-declared-state-machines
  - adr/0066-a-step-enhancement-may-contribute-prompt-fragments
audience:
  - profile: pack-author
    guidance_text: Read this for the new mission-type and step-enhancement fields and what Charter refuses.
  - profile: charter-service-contributor
    guidance_text: Read this for where each refusal is judged, per pack or at composition.
---

# A mission type references its work-package lifecycle (built)

The packs contract builds [ADR-0089](/adr/0089-the-mission-type-references-its-work-package-lifecycle/) decisions 1
to 7 and 10, and [ADR-0050](/adr/0050-mission-types-and-lifecycles-as-declared-state-machines/) decisions 8 to 11 (#434,
[#845](https://github.com/open-kitty/spec-kitty-charter/pull/845)).

- **A mission type may reference one work-package lifecycle** with `work_package_lifecycle`. The lifecycle is the type's
  own or another pack's (`<pack>::lifecycle:<id>`, through the type's `depends_on` closure). `add_guards` adds guards
  to its edges. Absent means none; Charter defines no default.
- **A step may declare** `transitions` to other steps or to `end` (with guards, no actions), the
  `work_package_moves` it performs, and when it is complete (`completes_when`). An on-demand step declares no
  transitions.
- **A step enhancement may add lifecycle guards** (`add_lifecycle_guards`) to edges of its target mission type's
  lifecycle.
- **Charter refuses** a binding that does not fit its lifecycle:
  - a state it does not declare;
  - no edge between the two states of a move or added guard;
  - a guard that does not resolve, or whose `config` does not fit its `config_schema`;
  - moves or `completes_when` without a lifecycle;
  - `end` as a step id. This one is **breaking**: a pack that already names a step `end` is now refused (listed under
    Breaking in the packs CHANGELOG).

  The refusal comes per pack when the lifecycle is the type's own, and at composition when the lifecycle is another
  pack's.

- **A terminal state may declare its outcome** (`outcome`), an author-defined identifier with no universal vocabulary
  (decision 12, answered by the Architect's ruling of 22 December 2026).

The fields are authored and validated, but no read serves them yet. The pack and activation mission-type reads that
serve the resolved definition (decision 11) follow in a later change of the same Mission. Not built: action points and
emits.
