# Quickstart: replacing and settling without levels

This follows the rulings of 2026-12-21 and Charter's recommended calls (design §11).

1. **To replace an artifact of a pack you build on,** hold your own copy with the same id. Then declare in your
   `pack.yaml`:

   ```yaml
   schema_version: "2.0"          # required (DC-12)
   depends_on:
     - { pack_id: 01M75HSYR9S9KPA372PHGT0EX3, range: ">=1.2,<2" }
   overrides:
     - { artifact: directive:DIRECTIVE_010, replaces: 01M75HSYR9S9KPA372PHGT0EX3, version: "1.2.0" }
   ```

   The artifact must be `open` along the closure, or the replacement is refused `override_not_permitted`.

2. **Without the `overrides` entry, the closure is refused** `pack_sibling_conflict`: "redefines an artifact of a pack
   it builds on without a replacement entry". Where you build on two packs that both hold the id, name each of them.

3. **When two packs you depend on both hold one id** and neither depends on the other, the closure is refused unless you
   settle it. To settle it, do not hold a copy yourself, and declare:

   ```yaml
   overrides:
     - { artifact: tactic:t, member: <pack_id of the pack whose copy you want>, version: "2.0.0" }
   ```

   If another pack that does not build on yours also settles it, the closure is refused until a pack that builds on both
   of you settles it. A settlement from a pack that does not build on both contestants does not count; it is named only
   if the contest stays unsettled. Two unrelated settlers that name the same member agree, and both pass. If a contestant's copy is `extendable` or `locked`, no settlement can displace it
   (design DC-5): keep only one of the holders in the closure, or ask its author to open it.

4. **There is no pack level.** `pack_level`, if you write it, is a free display label (any single-line text) that
   decides nothing; your existing value can stay. The foundation packs are ordinary packs that Open Packs publishes
   and recommends for initial provisioning. A project pack that used to replace an org
   artifact without depending on it is now refused. Add `depends_on` and a replacement entry.

5. **Presets.** To let your copy of a preset id that a pack you build on also holds supply the selection, declare
   `{preset: <id>, replaces: <that pack's pack_id>, version: "<its version>"}`. Without it, the closure is refused.
   The floor still requires every must-have item of every governing copy in the closure, applied or not.
