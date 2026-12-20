# B3 (#818): the invariant behind ADR-0065 D3

Op `01MA9S8MV20PH6QTGTQQ162MRY` (architect-alphonso). Read-only research. Charter read at `origin/fix/built-in-level-guard` (PR #818; main `1f9e74bc1`), Wayfinder at `3c7e741`. Line numbers are at the PR branch.

## Answers

**1. Is read-only intrinsic, or a restriction on operations?** It restricts operations. It is not a property of the stored pack. Confidence: medium-high.
- ADR-0065 gives D3 no rationale of its own. The level comes from Core's model, where a built-in pack shipped inside the tool (#773 comment of 2026-12-19; ADR-0012:111-112). Charter embeds no pack, and the level is just the `pack_level` the pack's own `pack.yaml` declares (`StorageRootLocations.java:33-37, 509-524`).
- The intent (Wayfinder closeout Q5, `architect-decisions-2026-12-14-...md:142-152`) is that "registration, intellectual ownership, normative standing and mutability are distinct concerns", and that authorised registration of *immutable released offerings* must be possible. Immutability is a property of a release: its content is not edited piecemeal. The level does not make a pack unwritable.
- §8 of the Forward Bearings disposition reads "protect read-only built-in packs against **unintended** modification" (`architect-disposition-2026-12-20-forward-bearings.md:204`).

**2. Can built-in packs be replaced in upgrades?** Today, only from outside the service. The intent is yes, through registration. That is not yet ruled. Confidence: medium.
- Today: placement by copying into `packs/` (`ConfigRoot.java:18`; a copy is seen at the next read, `StorageRootLocations.java:39`). Registration is refused (`PackRegistrationService.java:429`), and so is a replace with a re-levelled upload (`:464-466`, 422). A release upgrade therefore means swapping files offline.
- Intent: B5 says the standard journey registers the foundation pack. B6 says no silent overwrite or uncontrolled upgrade (`wayfinder/docs/adr/0011-...md:148-160`). Q5 says no second provisioning path. Together they point to whole replacement by a newer release under ADR-0081's forward-only order. #773 options 1 to 3 propose this. The ruling is pending (`0011:246`).
- Conflict: Q5's "no second provisioning path" sits against ADR-0086 (the deployer decides how the service runs). Whether pre-placed files stay a supported route is open (#773 comment, question 6).

**3. Can an authorised administrator retire them?** Today, no. The sources are silent on intent. Confidence: low.
- `DELETE /packs/{id}` refuses a built-in pack (`PackUninstallService.java:138`; ADR-0081 §8, `0081:126`).
- ADR-0087 has no administrator authority. Publication (A1, `offering:publish`) covers registration, `deletePack` and every per-artifact write alike (`0087:85,116`).
- B5's "operate with alternative offerings or an initially empty catalogue" implies that removal is needed (#773 comment, option 1b). An operator can delete the directory offline today.

**4. Consumer-facing writes only, or all storage mutations?** Consumer-facing (service API) writes only. Confidence: high for what exists, medium for intent.
- The storage layer's own notion of "read-only" is about location, not level. A pack whose real directory is outside the configuration root is refused `pack_unreadable` (`StorageRootLocations.java:319-334`; `DomainRepositoryService.java:689-702`; ADR-0038, amended 2026-10-31). Removal is refused outside the writable root (`CommitStorePackWriteStore.java:449-467`).
- The startup swap repair restores built-in packs. `mayRestore` does not check the level (`StorageRootLocations.java:300-311`).
- `pack-doctor remediate` rewrites any pack. It uses the level only to read the pack (`PackRemediation.java:391`).
- No sync process exists.
- Nothing in Wayfinder or the ADRs asks these tools to treat built-in packs differently.

## The invariant

*A foundational (built-in) pack's content is never changed piecemeal through the service's publication operations. It changes only as a whole: today by no service operation, and by registering a newer release once #773 is ruled.*

This is **(b), a policy about operations**, and it binds every caller alike: every `offering:publish` holder is subject to it. It is not a storage invariant, for three reasons:
- the intended direction needs storage to replace a built-in pack whole (and probably to remove it);
- the offline tools legitimately rewrite built-in packs;
- the level is self-declared content: a placed copy that declares `org` escapes the rule, so the rule cannot be a property of the stored bytes.

## What follows for placement

- **It stays at the policy boundary.** The one correctly placed guarantee is the rule stated once (`ReadOnlyLevel`) and judged by the port that every piecemeal write consults: `PackMutabilityPolicy.writableRootOf` (`PackMutabilityPolicy.java:334-340`). It refuses before any closure is composed.
- Registration's call at `checkIdentity` and uninstall's call at `:138` are the two whole-pack operations that the #773 ruling would change. Keeping them separate from the piecemeal guard is what lets that ruling change them alone.
- **`writableRealDirectory` is the wrong place.** `replaceWhole` and `create` share it (`PackCommitStore.java:654`), so a level check there would block whole-pack registration, which #773 intends to allow. It would also mix a governance concept into a gate that today means only "the service owns this directory".
- `commitEdited` (`PackCommitStore.java:357-363`) serves only the per-artifact writes, so a check there would be technically consistent with the rule. It would add nothing but defence in depth, and it would refuse late, after the impact work.
- Test-only constructors that bypass the port do not justify that extra layer.
- **The operator tools** (repair, remediate, file placement) stay outside the rule. The ADR should say so explicitly.
- Stale text to fix: `ConfigRoot.java:18` says packs are "provisioned by copying ... until registration of new packs is served". The ADR-0065 D3 heading, "Only org and project packs are writable", is broader than the invariant.

## Open questions for the Architect

1. **D3's future (#773).** (1) Amend D3: whole registration allowed, piecemeal refused. (2) As (1), and rename the `built-in` level, for example to `foundational`. (3) As (1), with configured first-start registration. (4) Status quo.
2. **Retirement.** Is `DELETE /packs/{id}` allowed for a foundational pack? If so, under `offering:publish`, or under a new administrator authority (an ADR-0087 change)?
3. **Placed files.** Do files placed by a deployer stay a supported route (ADR-0086), or is registration the only route at every level (Q5)?
4. **Scope of the rule.** Confirm that the offline and operator tools are out of scope: rule applies to service API writes only (recommended), or to every mutation.
5. **Placement.** (A) The policy port only (recommended). (B) The port plus a defence-in-depth check in `commitEdited`. (C) Storage only.
6. **Refusal order and code.** Should the level refusal come before `428`/`412`/`404`? Today it comes after them (#818 note, ADR-0065:63). Does `registration_conflict` stay the code for a piecemeal write?
