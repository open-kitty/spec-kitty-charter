---
okf_version: "0.2"
title: Guides
description: Task-oriented how-tos for people who run or call Charter, pack authors and contributors.
doc_status: draft
updated: 2027-01-02T00:00:00Z
type: Guide
kind: Hub
audience:
  - profile: charter-service-contributor
    guidance_text: Find the how-to for the task in front of you.
  - profile: pack-author
    guidance_text: Find the how-to for writing or reviewing a pack artifact.
---

# Guides

## Run and consult

- [Run the service](/guides/run-the-service/) — install the service from its release, give it the Open Packs
  foundation packs, and read the effective guidance of an activation; packs placed before the start or registered at
  run time. Qualified on Linux x64.
- [Run the service in a container](/guides/run-in-a-container/) — the `container` profile under
  docker compose, with its secrets mounted and none committed, and one
  container per configuration root.
- [Share an activation with contributors](/guides/share-an-activation/) — commit an activation to your repository,
  recreate it on another service, pass on a change, and check that two services agree.
- [Configuration reference](/guides/configuration-reference/) — every setting the service reads, with its default,
  environment variable and whether it is a secret; the build checks it against the code.
- [Connect an agent over MCP](/guides/connect-an-agent-over-mcp/) — give Claude Code, Codex or another MCP client
  read-only access to a running service.
- [Consult an activation without a Mission](/guides/consult-a-charter-without-a-mission/) — ask what applies to your
  work from a profile and your circumstances, with no Mission type or step, and read what the answer claims.

## Author packs

- [Compose packs](/guides/compose-packs/) — declare `depends_on`, qualify references across packs, replace
  an artifact of a pack you build on, settle a contest, upgrade a stored pack to `schema_version: "2.0"`, and read the
  table of the ten composition refusals.
- [Author a procedure](/guides/author-a-procedure/) — the checklist for a procedure: what the closed
  schema refuses, and the three refusals of ADR-0052 that review applies.
- [Require presets on an organization's projects](/guides/enforce-org-presets/) — write a governing preset with
  must-have items and `policy.yaml` levels, and convert a pack that still ships `org-charter.yaml`.
- [Check packs](/guides/check-packs/) — download and verify the `pack-doctor` jar, check a set of packs on your machine
  with no service, and read its report, its exit codes and what only the service checks.

## Consume the contract

- [Generate your own client](/guides/generate-a-client/) — fetch and verify the published contract, and generate a Java
  or Python client with the pinned generator and the options that tolerate additive 0.x changes.
- [Pin the packs contract](/guides/pin-the-packs-contract/) — fetch a packs contract release, check it against its
  SHA-256s, record the pin, and run the classifier conformance cases against your own reader.

## Contribute

- [Contributing](/guides/contributing/) — how work lands in this repository.
- [Build the docsite](/guides/docsite/) — build and check the doc-kitty site locally, and see what CI publishes.
- [Build the service](/guides/service-build/) — build and test the Charter service, and change the contract or a
  dependency.
