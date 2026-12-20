---
okf_version: "0.2"
title: The agent profile's excluding is retired, and its schema version is its own
description: excluding leaves the packs schema, the contract and the domain; schema-version is never inherited or merged.
doc_status: active
updated: 2026-12-20T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0078-agent-profile-selection-performer-and-effective-profile
  - adr/0036-round-trip-fidelity-is-equality-of-meaning
audience:
  - profile: pack-author
    guidance_text: Read this if an agent profile you author or registered writes excluding.
  - profile: contract-consumer
    guidance_text: Read this before you read agent profiles with a client generated from contract 0.2.0-rc.6 or earlier.
---

# 2026-12-20 — The agent profile's excluding is retired, and its schema version is its own

**`excluding` had no operational effect: no resolution applied it, and an enhancer that declared one was refused.** The
operator accepted its retirement (Keystone decision D15;
[ADR-0078](/adr/0078-agent-profile-selection-performer-and-effective-profile/) decision 7 as amended). A specialization
drops an inherited value by declaring the field without it (decision 6).

- **Packs:** a profile that writes `excluding` is refused as an unknown key. A pack already stored with it no longer
  reads; re-register it without the field. No profile on Open Packs main writes it.
- **Contract:** `AgentProfile.excluding`, `AgentProfileExcluding` and `AgentProfileFieldValues` are removed. A client
  generated from contract `0.2.0-rc.6` or earlier fails to parse an agent profile from a service on this contract:
  regenerate or upgrade it. Core 4.0.0 is qualified only against Charter `service-v0.1.0-rc.6`.
- **Schema version:** a profile's `schema-version` is its own. A specialization no longer inherits it, and an enhancer
  written at another schema version is no longer refused as a drop (ADR-0078, amendment of 2026-12-20).
