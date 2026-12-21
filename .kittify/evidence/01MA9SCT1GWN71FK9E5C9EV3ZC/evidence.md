# Keystone addendum 2: the agent profile's excluding field (F5 referral)

Op 01MA9SCT1GWN71FK9E5C9EV3ZC (architect-alphonso), read-only, Charter 2a2fba2. The referral was relayed by the Root
Dispatcher from the Operator's F5 ruling. The source Mission storage-profile-guarantees-01MA9NHX and its pending ADR-0078
amendment were not reachable here (no matching branch on origin). The F4 wording is taken from the relay.

First-hand checks:

- ADR-0032: `grep -c excluding` = 0. The deferral in Exclusion.java points at no design.
- ADR-0078 decision 7 (line 192-194) and alternative "Remove `excluding` from the profile schema" (line 300-302);
  decision 5 (enhancer refused when it loses base content) and decision 6 (descendant-declared field replaces the
  ancestor's).
- Contract: contracts/charter/schemas/AgentProfile.yaml `excluding` description ("recorded as written and never
  applied here (ADR-0032)"). The packs schema has no description for the field.
- Domain: service/profiles/domain/Exclusion.java ("applying it is resolution, which is not this slice's job yet").
- Open Packs main 5374705 and released v0.2.1 archives: no agent profile authors excluding. Two prose matches in
  foundation step prompts.
- Core 0a610f50: src/charter/offering/agent_profiles/repository.py resolves specializes_from by union merge, then
  applies the leaf's excluding (`_apply_excluding`, lines 222-232, 939-948). This is the field's origin and only
  consumer, inside the engine Saving Grace deletes.

The assessment is section 14 of docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md.
