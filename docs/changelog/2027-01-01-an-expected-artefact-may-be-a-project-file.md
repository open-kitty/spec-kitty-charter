---
okf_version: "0.2"
title: An expected artefact may be a file of the project
description: A Mission Type can say that a file it expects is kept in the project and not with the Mission's own papers.
doc_status: active
updated: 2027-01-01T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0106-an-expected-artefact-declares-where-its-path-starts
audience:
  - profile: pack-author
    guidance_text: Read this to declare an output that your step writes in the project.
  - profile: contract-consumer
    guidance_text: Read this before you regenerate a client; an expected artefact gains a member.
---

# 2027-01-01 — An expected artefact may be a file of the project

**An expected input or output can now declare `base: project`, and its path then starts at the root of the project**
([ADR-0106](/adr/0106-an-expected-artefact-declares-where-its-path-starts/)).

- **Why.** Nothing said where a path starts. A type whose step writes the project's pages could not declare them so that an
  executor finds them.
- **When it is absent,** the path starts at the Mission's own directory. That is how executors read it already, so no
  released pack changes meaning.
- **It proves only that a matching file exists.** The file may be older than the step.
- **Before you use it in a pack,** check that your executor knows it. Spec Kitty 4.0.0 refuses a definition that has it.
- **For a client.** Regenerate it. The contract moves to `0.4`, and Spec Kitty 4.0.0 reads only a `0.3` service: it refuses
  any `0.4` service, whether or not a pack uses `base`.
