# Keystone addendum: typed factories and unused accessors (Canary referral)

Op 01MA9NEMEWM36NZYNATK8C1S53 (architect-alphonso), read-only, charter 2a2fba2. Referral relayed by the Root
Dispatcher from the Operator's Canary disposition; Canary evidence: branch op/canary-mutation-signal 0e5c453,
.kittify/evidence/01MA9CY3VG7TSPK54DVSB9GDSQ/operation-canary-mutation-signal.md (rows at lines 98-105, §3, §6 item 3).

First-hand checks (commands run in the Charter checkout):

- Production callers of KindRef per-kind factories outside KindRef/Relationship: 1 file, packs/domain/Guard.java:144
  (`Relationship.implementedBy(KindRef.guard(...), KindRef.asset(...))`).
- Production callers of typed Relationship factories: the same single line.
- Sealed kind markers (kernel/domain/kinds, 32 files, 390 lines) imported in main only by KindRef, Relationship and
  KindTypes. KindTypes (75 lines) is called only by EndpointTableAgreementTest (243 lines) and KindRefTest (72 lines).
- RELATIONSHIP_IS_BOUND is in deployable HexagonalArchitectureTest (ADR-0064 decision 13).
- GuardEntry.blocks() has no production caller. `.blocks()` in GuideMarkdown belongs to a different type.
- ADR basis read: ADR-0064 decision 13 and its amendments; ADR-0077 decision 5 ("One source", "Typed by kind markers",
  "One checked bridge") and its rejected alternative "Per-relation record types, or one factory per relation";
  ADR-0054 ("The client enforces"; decision 7).

No subagent squad was used: the question is narrow, and every claim was checked directly at source.
The assessment is section 13 of docs/plans/engineering-notes/keystone-architectural-coherence-2026-12-20.md.
