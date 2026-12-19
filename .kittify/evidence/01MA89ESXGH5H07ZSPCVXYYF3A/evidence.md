## ADR-0065 D3 against the Architect's B5 and B6: options

This comment sets out options for a ruling. It does not decide anything. No ADR or code changes with it: a superseding ADR goes back to the dispatcher first. Op `01MA89ESXGH5H07ZSPCVXYYF3A`, read at `main` `956ec7184`.

### The rulings this is read against

- **B5.** The standard Charter installation journey acquires and registers the foundation pack by default. Registration is distinct from establishing governance and from activation. Charter must still be able to run with other offerings or with an empty catalogue. Compulsory embedded governance is one thing; provisioning an externally authored pack is another.
- **B6.** Explicitly configured provisioning at first start is permissible. It must never silently overwrite, impose or uncontrollably upgrade.
- These match Wayfinder's closeout decisions of 14 December: Q5 ("registration, intellectual ownership, normative standing and mutability are distinct concerns"; no second provisioning path; raised against D3) and Q8 (registering the foundational pack establishes nothing).

### What D3 does, and where its rationale comes from

D3: "The `pack_level` of the staged pack must be `org` or `project`; built-in is read-only (`409 registration_conflict`)." The code enforces it in three places:

- `PackRegistrationService.checkIdentity` (`service/packs/.../application/PackRegistrationService.java:427`) refuses registration, both `PUT` and `POST`.
- `PackUninstallService` (`:137`) refuses uninstalling a built-in pack.
- `PackSummaryQuery` (`:147`) answers `404` for a built-in pack's registration summary. The contract says the same (`paths/packs_packId.yaml`).

The per-artifact and relationship writes and `DELETE`s have **no level guard**. A built-in pack placed as files can take them today, so "read-only" holds only for whole-pack writes. `docs/guides/compose-packs.md` overstates this.

ADR-0065 gives no rationale of its own for D3. The level comes from Core's model, where a built-in pack ships inside the tool. ADR-0012 builds on that: the built-in pack "ships its own policy file". The layering of `pack_level` comes from ADR-0020 and ADR-0048. So D3 combines two things:

1. **A writability rule:** what is built-in came with the product, so nobody writes it.
2. **An immutability rule** for a released offering: no piecemeal edits.

Charter today has **no compulsory embedded governance**. The service jar holds no pack (`service/*/src/main/resources` holds only configuration). An empty configuration root starts with an empty offering (`docs/guides/run-the-service.md`, "Where the service finds its packs"). So for Charter, "built-in" describes externally authored material (seven Open Packs packs, `foundation` among them), not something Charter embeds. Rule 1 has nothing left to protect. Its only effect is the one #773 reports: a built-in pack can enter only by having files written into `<config-root>/packs`. That is the second provisioning path that Q5 rules out. Rule 2 still holds, and B5 does not contest it.

**Conclusion:** under B5, D3 must change. Charter can stay unchanged only if the standard journey keeps placing files, which Q5 excludes. What the ruling has to settle is how D3 changes.

### Options

**Option 1. Separate the level from writability. Amend D3 (recommended as the minimum).**

- A built-in-level pack is registered like any other pack: a whole pack through `PUT /packs/{id}` or `POST /packs`, under `offering:publish`.
- Rule 2 becomes an explicit rule:
  - the artifact `PUT`/`DELETE` and the relationship writes are refused for it. This is a **new guard**: today these writes are not refused by level;
  - it changes only by whole-pack replacement with another release, under ADR-0081's forward-only version order, so there is no silent downgrade;
  - D3's "the level and `pack_id` must equal the stored pack's" stays.
- It records provenance as `PackSourceRecord` already does for org packs.
- **Sub-choice 1a:** require a source that carries a digest for a built-in-level pack: `https_archive` with `sha256`, or `git` with a resolved `commit`. An archive `PUT` would then need a declared digest. This was #773's option (b).
- **Sub-choice 1b (needed for B5's empty or alternative catalogue):** allow `DELETE /packs/{id}` (uninstall) for a built-in-level pack under ADR-0081's dependents check. Today it is refused, so once foundation is registered it can never be removed. That contradicts "Charter must remain capable of operating with alternative offerings".
- Smallest change: one ADR, the three level checks reworked into one immutability rule, contract text and scenarios. Precedence (ADR-0012, ADR-0063) is untouched.

**Option 2. Option 1, and rename the classification in the model.**

- Retire `built-in` as the name of an offering level.
- Name what it now means, an externally authored foundational offering, for example `foundational`, with the same precedence slot.
- Reserve "embedded" for compulsory governance that ships inside a product. Charter has none.
- This puts B5's distinction into the canonical model instead of into a rule about a level. It also stops "built-in" from implying "comes with Charter".
- Cost: a model change with no compatibility window (charter rules). Seven Open Packs packs change their `pack_level`. The example packs, fixtures and guides change with them.
- Not to be confused with what #773 rejected, re-levelling to `org`: the slot stays below org.

**Option 3. Option 1, and explicitly configured provisioning at first start (B6), served by the service's own registration path.**

- A configuration property lists offering sources, each with a digest.
- At start, the service queues a normal registration job for each listed pack the catalogue does not hold, with `If-None-Match: *`.
- Guarantees:
  - it never replaces a pack that is already present, so there is no silent overwrite;
  - a later start never upgrades, so there is no uncontrolled upgrade; an upgrade is an explicit registration;
  - removing the property stops it.
- The standard distribution's configuration can name `foundation`, which meets B5's "by default". The property can be left empty, which keeps the empty catalogue.
- This does not build an installer. It is the "explicitly configured first-start provisioning" that B6 names, inside Charter and through the one provisioning path.
- Option 3 needs Option 1.
- Open point: whether a pack the operator deliberately uninstalled comes back at the next start. Under the absence rule it would, so the property, or a record of the uninstall, has to cover that.

**Option 4. Keep D3; the journey places files (the status quo).**

Listed only for completeness. Q5 excludes it.

### Registration and activation stay apart today, with two narrow edges

Since ruling B3-4 (#704), an activation must name its root packs:

- `ActivationConfig.yaml` requires `packs`, with `minItems: 1`;
- a stored activation without it is a corrupt store, never read as every configured pack (`ActivationFileCodec.java:49`).

So registering `foundation` adds it to no existing activation. That already meets B5's "registration is distinct from activation" and Q8's "registering establishes nothing". Two edges remain for B6's "never impose" and "never uncontrollably upgrade":

- **A new release of a pack in an activation's closure.** The activation names the pack, or a named pack depends on it. The new release can add must-have items through a governing preset, which puts them in force without selection (ADR-0031 decision 3). It can also add locks. ADR-0065 D6's impact check reports these and does not refuse them. `foundation` at open-packs `89c55035` has no preset, and its `policy.yaml` locks one artifact. Option 3's no-upgrade-at-start rule keeps this an explicit act. Whether a report is enough, or such a replacement needs confirmation, is a question below.
- **An activation that names a pack before it is registered** starts resolving it once the pack is registered (`PacksAvailability.java:115`). That is by design, and it is the activation's own choice.

Stale text, found on the way: ADR-0020 (lines 224 and 282) and ADR-0065 D6 still say "absent `packs` means every configured pack". They should carry a note pointing to B3-4. This is a docs fold for whichever PR carries the ruling.

### Questions for the Architect

1. Is D3 amended (Option 1) or superseded with a renamed level (Option 2)?
2. Is uninstalling a foundational pack allowed (1b)? B5's empty-catalogue clause suggests yes.
3. Is the digest required for foundational sources (1a)?
4. Does Charter carry first-start provisioning itself (Option 3)? Or is that the aggregator's job, calling `POST /packs` after start? If the aggregator does it, B6's guarantees have to be stated for the aggregator.
5. When a replacement release adds must-have items or locks to a stored activation's closure, is the impact report enough, or does the replacement need explicit confirmation (B6, "never impose")?
6. Do files pre-placed by a deployer stay a supported route (ADR-0086, the deployer decides how the service runs)? Or is registration the only route for every level? Q5's "no second provisioning path" can be read either way.

### What this does not cover

- No scenario was run. The code and doc references were read at `956ec7184`, and the absence of presets in `foundation` was read at open-packs `89c55035`.
- Review: a subagent fact-checked the draft against the code. It found that the first draft relied on the superseded "absent `packs`" rule and missed the third level guard. Both were corrected, and I re-read the schema and codec myself. Its conclusions were not reproduced by running anything.
- The ordering of registrations, a pack whose dependencies are not yet held (`pack_dependency_unknown`), stays as #773 describes it. None of these options changes it.
