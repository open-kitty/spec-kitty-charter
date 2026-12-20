# Quickstart: declaring a mission type's requirement kinds

1. In `missions/<type>/<type>.mission-type.yaml`, add:

   ```yaml
   requirement_kinds:
     - { prefix: FR, term: term:spec-kitty-core/functional-requirement, coverage: gated }
     - { prefix: SC, term: term:spec-kitty-core/success-criterion,      coverage: reported }
   ```

   Omit the field if the type's Missions use no requirement IDs. An empty list is refused.
2. Make sure the pack, or a pack it depends on, holds each term. Qualify a term another pack holds:
   `foundation::term:spec-kitty-core/…`.
3. Register the pack, then read the mission type. Its `requirementKinds` lists the kinds in the order you wrote them.
   A duplicate prefix, a lower-case prefix, an empty list or an unqualified cross-pack term is refused, and the
   refusal names the member at fault. A bare term no glossary holds is accepted and reported, as for any bare reference.
