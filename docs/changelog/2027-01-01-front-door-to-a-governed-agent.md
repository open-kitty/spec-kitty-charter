---
okf_version: "0.2"
title: From the README to an agent that asks Charter, with every setting in one reference
description: 'The MCP guide takes a jar user from a token to an agent that answers; one host port, 18080; a configuration reference checked against the code; five glossary terms.'
doc_status: active
updated: 2027-01-01T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/connect-an-agent-over-mcp
  - guides/configuration-reference
  - guides/run-the-service
  - guides/run-in-a-container
audience:
  - profile: governance-lead
    guidance_text: Read this to see what changed on the path from the README to an agent that asks a running service.
  - profile: charter-service-contributor
    guidance_text: Read this for the configuration reference, its test and the one javac lint category it switches off.
---

# 2027-01-01 — From the README to an agent that asks Charter

**A new user, or someone upgrading to Spec Kitty core 4.0.0, now gets from the README to an AI agent that asks a
running Charter service over MCP on one set of pages, and every setting the service reads is in one reference.**
Before, the agent's token was explained only in the container guide, the compose example and the jar used different
ports, and hand-kept key lists disagreed with the code.

## What changed

- **Connect an agent over MCP** makes the agent's read-only token, restarts the jar with it, checks the connection
  with `list_activations`, and explains each refusal (#945).
- **One host port.** The compose example publishes `127.0.0.1:18080`, as the jar guides use. Inside the container the
  service still listens on `8080`. The container guide's allowed hosts include `127.0.0.1`, which MCP clients use.
- **[Configuration reference](/guides/configuration-reference/).** Every key, with its type, default, profile and
  environment variable. `ConfigurationReferenceTest` fails when a key is missing on either side, or its type or
  default differs (#230). The build adds `spring-boot-configuration-processor` 4.1.4 and switches off one javac lint
  category, `processing`, where the processor runs
  ([Building the service](/guides/service-build/#exceptions-to-a-gate)).
- **Corrected:** a registration switch is read once at the start, not at every request: restart the service to change
  one (DIV-609 too). The container's configuration root must be an existing absolute directory. The architecture
  pages write `selected.mission_type`, not the withdrawn `missionTypes`. A preset adds unless
  `replace: true`.
- **Releases** now say on their page which Spec Kitty core release reads them.
- **A project upgrading to Spec Kitty 4.0.0** that had `.kittify/charter/charter.md` is told to re-author it as a pack of its own
  (#944).
- **The glossary** names Open Packs' aggregator `general-purpose` and defines Activation, Selection, Registration,
  Mission and Charter service (#932).

## What to do

Nothing, unless you run the compose example: use port `18080` on the host.
