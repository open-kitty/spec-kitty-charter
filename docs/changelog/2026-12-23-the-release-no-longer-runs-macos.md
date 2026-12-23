---
okf_version: "0.2"
title: A service release no longer runs the macOS jar journey
description: The macOS arm64 jar journey is removed from the service pipeline, whose runner never started and held a release; releases are qualified on linux-x64, linux-arm64 and Windows x64.
doc_status: active
updated: 2026-12-23T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0090-the-service-is-distributed-as-a-jar-native-image-retired
  - guides/service-build
  - guides/run-the-service
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you run or change the service release, or wonder why no macOS journey shows in its run.
  - profile: core-maintainer
    guidance_text: Read this for which platforms a service release is qualified on now.
---

# 2026-12-23 — A service release no longer runs the macOS jar journey

**The service pipeline runs the jar journey on linux-x64, linux-arm64 and Windows x64 only.** The Operator removed the
macOS arm64 journey on 2026-12-23
([ADR-0090](/adr/0090-the-service-is-distributed-as-a-jar-native-image-retired/), amendment 2026-12-23).

**Why.** The macOS journey was run and reported but did not gate a release. In service-release run 51445399615 both
attempts of `jvm / jar-journey (macos-arm64)` never got a `macos-15` runner and ended cancelled. `continue-on-error`
does not cover a cancelled job, so the release's `jvm` job failed and nothing was assembled or published, although
the other three platforms had passed.

**What changed:**

- `service.yml`'s `jar-journey` matrix has three platforms, every one gating; its `gating` field and
  `continue-on-error` are gone.
- `scripts/release/check-jar-journeys.sh` requires the three markers and no longer looks for a macOS one;
  `scripts/release/rehearse-service-release.sh` rehearses the three.
- The release notes say the release is qualified on linux-x64, linux-arm64 and Windows x64, and that macOS is not run.

**For a macOS user.** The service jar is expected to run on macOS with Java 25 or later, but no release is qualified
there. [Run the service](/guides/run-the-service/#what-this-page-is-qualified-for) says what is qualified where.

No contract changes.
