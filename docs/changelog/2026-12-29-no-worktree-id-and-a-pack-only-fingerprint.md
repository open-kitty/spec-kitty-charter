---
okf_version: "0.2"
title: No worktree id on the wire, and a fingerprint of the packs only
description: Responses no longer name a worktree, and the source fingerprint no longer covers a project's config.yaml and charter.yaml.
doc_status: active
updated: 2026-12-29T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0011-seam-runtime-fail-closed-daemon-and-freshness
  - adr/0020-offering-and-activations
  - adr/0086-the-deployer-decides-how-the-charter-service-runs
  - architecture/service-lifecycle
audience:
  - profile: contract-consumer
    guidance_text: Read this before you regenerate a client; the service info loses a member and every response loses a header.
  - profile: charter-service-contributor
    guidance_text: Read this for the configuration property that goes and the one that stays.
---

# 2026-12-29 — No worktree id on the wire, and a fingerprint of the packs only

**The contract no longer assumes one service per worktree that reads the project's files** (#127).

- **Why.** The deployer decides what a service serves
  ([ADR-0086](/adr/0086-the-deployer-decides-how-the-charter-service-runs/)), so a worktree id says nothing reliable, and
  no known client compared it. The service never read the two project files; it only digested them.
- **What goes from the responses.** The `Charter-Worktree` header and `worktree` in the service info. Nothing replaces
  them.
- **What the fingerprint covers.** The pack files. The value stays the same for a service that had no project
  configuration directory.
- **For a client.** Regenerate it. A client that shows the worktree id drops it.
- **For a deployer.** Remove `charter.project-config-dir`; it is ignored. `charter.worktree-id` stays optional and names
  the service in the registration audit log only.
- **What does not change.** The governance fingerprint, the token and its scopes, and the refusal of browsers and foreign
  hosts.
