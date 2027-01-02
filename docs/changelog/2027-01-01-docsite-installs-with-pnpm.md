---
okf_version: "0.2"
title: The docsite installs with pnpm instead of npm
description: 'The docsite in site/ installs with pnpm 11.22.0: the lockfile is site/pnpm-lock.yaml, and a second checkout no longer copies every library.'
doc_status: active
updated: 2027-01-01T00:00:00Z
type: Changelog
kind: Changelog
related:
  - guides/docsite
audience:
  - profile: charter-service-contributor
    guidance_text: Read this if you build the docsite locally; delete site/node_modules and install with pnpm.
---

# 2027-01-01 — The docsite installs with pnpm instead of npm

**The docsite in `site/` installs with pnpm instead of npm.** npm copied several hundred megabytes of libraries
into every checkout that built the site. pnpm links them from one store on the machine, so a second checkout costs
almost nothing.

## What changed

- The lockfile is `site/pnpm-lock.yaml`; `site/package-lock.json` is gone. The new lockfile records the same 760
  package versions.
- The pnpm version is the `packageManager` field of `site/package.json`, `11.22.0`. The docs site workflow reads it
  from there.
- `site/pnpm-workspace.yaml` holds the pnpm settings. The `form-data` override moved there from `site/package.json`,
  and `allowBuilds` allows no dependency to run an install script, as the workflow's `--ignore-scripts` did.
- The scripts keep their names: `npm run build` becomes `pnpm run build`, and so on.
- The lint tools in `tools/docs-lint/` still install with npm.
- The service, the contract and the published site are unchanged.

## What to do

Delete `site/node_modules`, then run `pnpm install --frozen-lockfile` in `site/`.
[Build the docsite](/guides/docsite/) has the other commands.
