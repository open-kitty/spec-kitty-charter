# Keystone corrections from the D1-D4 research (Wayfinder PR #117 §8)

Op 01MAADDAPG1PAAEYBF2G07BZFJ (architect-alphonso). Relayed by the Root Dispatcher as data. Each point was checked at
source before it was folded in:

1. K19: ADR-0012 and ADR-0063 define mutability levels (open, extendable, locked). Precedence comes from ADR-0053 d6
   ("project over org over built-in"), with whole-artifact layer override (d6 amendment of 2026-11-05, ADR-0059).
   Corrected in K19 and in K1's citation.
2. K3: Keystone D3 ("A pack is a pack"), as relayed in wayfinder pr-117
   docs/context/architect-disposition-2026-12-20-keystone-d1-d4.md, says pack designations "must not intrinsically
   determine" mutability or registration behavior. K3's "should not wait for D3" is marked overtaken, the guarantee is
   reframed as release fidelity, and the phase 0 and undertakings rows are redirected.
3. K4: the rc.6 openapi (sha256 9d0295d0...) has four URL overlaps with disjoint methods: literal PUT paths for
   directive, paradigm, styleguide and toolguide against the generic {kind} path's GET and DELETE. Added.
The §9 note records the D1-D4 dispositions as relayed, with their stated status. Nothing is marked Accepted.
Checks: check_docs.py all, markdownlint-cli2 and cspell, each 0 issues.
