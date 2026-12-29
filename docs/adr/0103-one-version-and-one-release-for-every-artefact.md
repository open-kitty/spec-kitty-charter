---
title: "ADR-0103: One version and one release for every artefact"
description: "Accepted 2026-12-29. A tag v<version> publishes the service, both contracts and the clients in one GitHub release and on GitHub Packages, all at that version, from 0.2.0 on."
doc_status: active
updated: 2026-12-29T00:00:00Z
decision_status: Accepted
decision_date: '2026-12-29'
type: ADR
kind: ADR
related:
  - adr/0022-contract-versions-start-at-0-x
  - adr/0046-service-release-line-and-native-packaging
  - adr/0041-containerized-configuration-model
  - adr/0090-the-service-is-distributed-as-a-jar-native-image-retired
  - guides/service-build
  - development/contract-consumers
audience:
  - profile: contract-consumer
    guidance_text: Read this for the tag to pin from 0.2.0 on, and what a version says about the artefact you use.
  - profile: core-maintainer
    guidance_text: Read this for what stays the same for the service pin and the client wheel, and what to change.
  - profile: charter-service-contributor
    guidance_text: Read this before you change a version, a release gate or a release asset.
---

# ADR-0103: One version and one release for every artefact

## Status

**Accepted**, 2026-12-29.

**Decided by the Operator** on 29 December 2026, in a local session, on the question which release to prepare next:

> let's go for `0.2.0`, and align all artefacts on the same version. That makes it less confusing for consumers of the
> package. ( see how we do the same in events -> single version tag, multiple releases, major versions aligned )

The same day the Operator decided three things about where a release is published, following the choices made for Events:

- The service, pack-doctor and both contracts are Maven packages on GitHub Packages, beside the Java client.
- The service is also a container image on ghcr.io. The question named ADR-0090's "jar only"; the answer was "Yes, same
  as Events". The approved text: one image per release, for linux-x64 and linux-arm64, built from the released jar
  itself, with provenance.
- The release page starts with a fixed text from the workflow. A maintainer replaces it by hand with a message for
  consumers that points to the changelogs.

The Operator then accepted this record with the [choices made in the build](#choices-made-in-the-build), in the question
dialog of a local session, together with the merge of pull request
[#922](https://github.com/open-kitty/spec-kitty-charter/pull/922). The Operator also decided that pushing the tag is
enough: no approval stands between the tag and the publication.

This record amends:

- [ADR-0022](/adr/0022-contract-versions-start-at-0-x/): the tag names, and the note of 2026-11-14 that gave the packs
  contract a line of its own. Its rules for 0.x and for candidates stand.
- [ADR-0046](/adr/0046-service-release-line-and-native-packaging/): decisions 1 to 4 and 7, and the amendment of
  2026-11-25 (#650).
- [ADR-0090](/adr/0090-the-service-is-distributed-as-a-jar-native-image-retired/): decision 1, "jar only".

## Context

Charter released on three lines, each with its own tag and version. On 29 December 2026 the newest were the charter
contract `0.2.0-rc.13`, the packs contract `0.1.0-rc.8` and the service `0.1.0-rc.13`. All three came from the same
commits. A consumer had to look up which versions belong together, and a release took three tags in a fixed order,
because the service could only bundle contracts that were already published.

## Decision

1. **One release line.** A tag `v<version>` on a commit of `main` publishes one GitHub release with every artefact: the
   service, pack-doctor, the charter contract, the packs contract, and the Java and Python clients.
2. **One version.** Every artefact has the version of the tag, whether or not it changed since the last release.
3. **The three lines end.** Nothing more is tagged `service-v*`, `contract-charter-v*` or `contract-packs-v*`. Their tags
   and releases stay as they are.
4. **The next release is the final `0.2.0`.** There is no final `0.1.0` of the packs contract or the service.
5. **The packages follow the release.** After the GitHub release exists, its files are published as Maven packages and its
   service jar as a container image. Nothing is built again. A failure there never loses the release and is repaired with
   a second run.

## Choices made in the build

Accepted with this record.

1. **`info.version` carries the version.** The build takes the version of the service and the clients from it;
   `gradle.properties` has none. The top headings of the two contract CHANGELOGs must equal it, `-SNAPSHOT` included, and
   the build refuses any difference on every commit.
2. **A 0.x minor needs `### Breaking` in both contract CHANGELOGs.** When nothing breaks in one of them, its section says
   so. The rule itself is unchanged.
3. **After a release, the build refuses every commit until the next `-SNAPSHOT` is open.** This was the charter
   contract's rule. It now covers the packs contract too, whose own rule froze only its files.
4. **The asset names stay.** `SHA256SUMS` now lists all nine assets. Every asset has a `.sha256` and an attestation,
   which the contract assets did not have before.
5. **The workflow keeps the file name `service-release.yml`.** Core and the guides verify an attestation against that
   path.
6. **A final release may be marked latest.** Service releases never were, so that the contract's release stayed the
   latest one; there is only one now.
7. **The packs contract steps from its last candidate, `0.1.0-rc.8`, to `0.2.0`.** The order rule asks for the final
   release of a candidate before any other version. The gate names this one candidate as the end of its line and exempts
   it. The exemption has no effect once `0.2.0`, or a candidate of it, is recorded above it.
8. **The gate finds each old version under its old tag.** Versions up to the last candidate of a line are looked up with
   that line's prefix, later ones with `v`. So the first baseline of the breaking-change check is `v0.2.0`.

9. **The Maven coordinates** follow Events, whose group is `org.open-kitty.events`:

   | Package | Files, as named on the GitHub release |
   |---|---|
   | `org.open-kitty.charter:charter-service` | `spec-kitty-charter-service-<version>.jar` |
   | `org.open-kitty.charter:pack-doctor` | `pack-doctor-<version>.jar` |
   | `org.open-kitty.charter:charter-contract` | `charter-openapi.yaml` (type `yaml`); `charter-scenarios.tar.gz` (classifier `scenarios`); `ActivationConfig.schema.json` (classifier `activation-schema`) |
   | `org.open-kitty.charter:packs-contract` | `packs-contract.tar.gz` (type `tar.gz`) |
   | `org.open-kitty:charter-client` | The Java client and its sources |

   The Java client keeps its group, since versions of it are published there. The Python wheel is on the release only:
   GitHub Packages has no Python registry.
10. **The image** is `ghcr.io/open-kitty/spec-kitty-charter/charter-service:<version>`, named as Events names its images. It
    is the released jar on Eclipse Temurin's Java 25 runtime, pinned by digest. It runs as user `65532`, sets the
    configuration root and its volume, and sets no profile (ADR-0041 decision 1). It has no `latest` tag and no tag per
    platform. It has no git, so the git source of registration does not work in it, and it carries no bill of materials.
11. **The image is started before a release, not after.** `service.yml` builds it from the jar and starts it: on
    linux-x64 for every pull request, and on both platforms in the jar journeys that a release and its rehearsal require.
12. **One list, and a check of every place.** `scripts/release/expected-assets.sh` names what a release holds. It is read to
    assemble the release, to publish the packages and to verify both afterwards (`scripts/release/verify-release.sh`, the
    last job of the workflow and a command for a maintainer).
13. **The packages have a workflow of their own**, `release-packages.yml`, which the release calls and which can be run by
    hand. An image's attestation therefore names that workflow. Events has the same steps inside its release workflow and
    repairs them by re-running the job, which GitHub allows for 30 days.

14. **A release is published through a draft** (`scripts/release/publish-release.sh`). The files go to a draft, which is read
    back and compared before it is published. Releases are immutable, and the tag name of a deleted one can never be used
    again, so the script deletes drafts of the same tag only. When GitHub answers the last step with an error, it looks
    whether the release is there.

**Rules that go**, because one release makes them pointless:

- the service's contracts being published, and their tags merged, before the service (#650), with the comparison of the
  published contract files with the commit's;
- a final service release bundling no contract candidate;
- an unchanged packs contract counting as its last release, so that it needed no new one;
- the separate freeze of the packs contract's files, which choice 3 covers;
- the check that the tag equals the version in `gradle.properties`, and the refusal of the placeholder `0.0.0`, which the
  gate refuses as any version the contract does not carry.

**Every other guarantee stays:** the tag's form, the commit on `main`, the tag unmoved, the contract checks, `verifyAll`,
the jar journey on three platforms, the checksums, the attestation, no release replaced, a pre-release for a suffix, and a
manual run that publishes nothing.

## Consequences

- **One number to pin.** The service, its contracts and the clients of one version belong together.
- **A version says less about one artefact.** The packs contract can move from one minor to the next with nothing
  changed. Its CHANGELOG says so.
- **A fix to one artefact releases all of them**, after the whole set of checks.
- **Consumers change what they look for.** A tool that follows the newest `contract-packs-v*` or `service-v*` tag stays on
  the last candidate without a message, until it looks for `v*`
  ([For contract consumers](/development/contract-consumers/)).
- **Reading a Maven package needs a token**, also from a public repository. A new container package is private until an
  organization admin makes it public, once.
- **The base image ages.** A Java or operating system fix reaches users of the image with the next release, not before.
- **A 0.x break in the service or in either contract raises the minor for all.** From 1.0.0 it raises the major for all.

## Alternatives considered

- **Three lines at equal numbers.** Rejected: it keeps three tags, their order and the rules between them.
- **A final `0.1.0` of the packs contract first**, to satisfy the order rule. Rejected: a release that nobody asked for,
  and one more version that belongs to no service.
- **Dropping the order rule for the packs contract.** Rejected: it would also let later candidates go without their final
  release.
- **Splitting contract and service files over two workflows.** Rejected: a release could then be published in part.
