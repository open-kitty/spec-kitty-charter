---
okf_version: "0.2"
title: A lifecycle state may exclude its contribution from incorporation
description: A lifecycle can say that the work of a package in a given state is not to be incorporated, so an executor no longer goes by the state's name.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0099-a-lifecycle-state-may-exclude-its-contribution-from-incorporation
audience:
  - profile: pack-author
    guidance_text: Read this to declare which states keep a work package's work out of the result.
  - profile: contract-consumer
    guidance_text: Read this before you regenerate a client; a lifecycle state gains a member.
---

# 2026-12-29 — A lifecycle state may exclude its contribution from incorporation

**A lifecycle can now say that work which stands in a state is not to be incorporated**
([ADR-0099](/adr/0099-a-lifecycle-state-may-exclude-its-contribution-from-incorporation/)).

- **Why.** Nothing in a lifecycle said it, so an executor went by the state's name, such as `canceled`.
- **What is new.** Any state may declare `incorporation: excluded`. The mission-type read serves it.
- **It is one fact.** It does not say that the work ended, what the ending means, or that anything was incorporated.
- **When it is absent,** the lifecycle declares nothing, and an executor that has to know refuses.
- **What is refused.** The declaration on a state that a transition with `executor_action: land` enters or leaves.
- **For a client.** Regenerate it.
