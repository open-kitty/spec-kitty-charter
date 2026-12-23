# Draft note for Wayfinder's Navigator (Cloud Kitty): records S2 asks Wayfinder to hold

> **Draft, not sent.** The dispatcher relays it (design §9, "Wayfinder, flagged for Cloud Kitty"). Charter records the
> rulings in ADR-0095; these are the points Wayfinder does not yet hold.

Please:

1. Record the relayed dialog answers Q2 to Q6 (a1's "refused, with the same compose refusal as a5, no new shape"; the
   `pack_id` ULID as a named pack's stable id; the version-label form of authored-against; Q5's "dependency order
   decides which copy's selection applies"; Q6's floor) and the S2 rulings of 21 December: DC-2, DC-5, DC-6, DC-7,
   DC-14 (Decision Moments in the Mission's `decisions/`).
2. Close the composing-packs page's open item "whether ruling B's union reaches presets an activation never applied":
   DC-2 answers it, every governing copy in the closure. That supersedes the relayed "applied only" half of R5.
3. Close the open item "whether dependency order also decides preset precedence": dependency order decides, and an
   explicit preset replacement entry is required (DC-7, design §6).
4. Record answer 5's refinement: unordered settlers that agree on the member pass (DC-6).
5. Check the DC-7 reconciliation of design §6 against ruling B as recorded, and report any contradiction. The design
   found none.
6. Record the Operator's ruling retiring the pack level (design §14.1, R9) and DC-20, which keeps `pack_level` as D3's
   "descriptive label".
7. Record the Operator's acceptance of 22 December ("Accept as designed"): adding an override is a descriptor decision
   made by a whole-pack write; later edits of the copy stay granular; no new endpoint.
8. Record the later DC-22 ruling: Open Packs' aggregator becomes `general-purpose` in S4; Charter's example pack is
   `baseline`, with its own `pack_id`.
