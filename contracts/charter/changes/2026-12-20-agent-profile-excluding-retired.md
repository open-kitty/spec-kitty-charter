### Breaking

- `AgentProfile.excluding` and the schemas `AgentProfileExcluding` and `AgentProfileFieldValues` are removed, with no
  reader of the old shape. The field was recorded and never applied, and an enhancer that declared one was refused; a
  specialization drops an inherited value by declaring the field without it (ADR-0078 decision 6). A pack whose agent
  profile writes `excluding` is now refused as an unknown key (packs contract, `agent-profile.schema.json`), and
  `profile_enhancement_drops_field` no longer names `excluding`. The Operator accepted the retirement on 2026-12-20
  (Keystone decision D15; ADR-0078 decision 7 as amended). No compatibility path is kept. What it changes:
  - **Generated clients.** A client generated from contract `0.2.0-rc.6` or earlier requires `AgentProfile.excluding`,
    so it fails to parse any agent profile body a service on this contract answers. The contract stays on the 0.2
    line, and a major.minor handshake does not tell the two apart: regenerate the client from this contract, or
    upgrade to a client published with it.
  - **Stored material.** A pack already stored with `excluding` on an agent profile no longer reads: re-register it
    without the field. No profile on Open Packs main or in its released archives writes it.
  - **Consumer qualification.** Core 4.0.0 is qualified only against Charter `service-v0.1.0-rc.6` with client
    `0.2.0rc6`; this change is not part of that qualified pairing.
