---
okf_version: "0.2"
title: An activation names what holds for all its work
description: An optional projectWide list makes adopted artifacts visible to everyone who asks the activation, whatever step their pack scopes them to.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0098-an-activation-names-the-adopted-artifacts-that-hold-for-all-its-work
  - guides/consult-a-charter-without-a-mission
audience:
  - profile: governance-lead
    guidance_text: Read this to have a directive, procedure or styleguide you adopted reach work outside a mission.
  - profile: contract-consumer
    guidance_text: Read this before you regenerate a client; the activation document and the skipped report gain a member.
---

# 2026-12-29 — An activation names what holds for all its work

**Adopted guidance no longer stays hidden from work outside a mission** (#783;
[ADR-0098](/adr/0098-an-activation-names-the-adopted-artifacts-that-hold-for-all-its-work/), proposed).

- **Why.** A directive that a mission step scopes, and a procedure or styleguide nothing listed leads to, were in force
  and never listed when no mission was stated.
- **What is new.** An activation may name such artifacts in `projectWide`. While they are in force, both context reads
  list them with `appliesThrough: project`.
- **It lists, it does not adopt.** A write that adds an entry that is not in force is refused. An entry that leaves force
  later stays, and `skipped.projectWideNotInForce` names it.
- **What does not change.** An activation without the list keeps its revision and its answers.
- **For a client.** Regenerate it. An older service cannot read a stored document that has the list.
  [Consult a Charter without a mission](/guides/consult-a-charter-without-a-mission/) shows how to use it.
