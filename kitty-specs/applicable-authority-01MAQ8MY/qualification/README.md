# Qualification: applicable authority through the running service (WP03)

**Status:** done, against a build of the Mission branch at `b44f0b9bd`, plus the walk script's own fixes (not a
published or attested artifact). It reports `serviceVersion` 0.1.0-SNAPSHOT, `contractVersion` 0.2.0-SNAPSHOT and
`packsContractVersion` 0.1.0-SNAPSHOT.

## Inputs

One pack written for this walk, `packs/auth` (`q-auth`):

- Its work-package lifecycle declares `authority: reviewer` on `in_review -> approved`, `authority: release-manager`
  on `approved -> done` (which also lands), and `authority: operator` on `"*" -> canceled`. `planned -> in_review`
  declares none.
- Its mission type `auth` has the steps `implement` (`role: implementer`) and `authorize-publication`
  (`role: operator`).

## Run

```bash
./gradlew :deployable:bootJar :client-java:jar   # plus the client's runtime classpath, ':'-separated, in a file
./walk.sh service/deployable/build/libs/deployable-0.1.0-SNAPSHOT.jar <client classpath file> <work dir>
```

The record is `record.txt`, with the bearer token replaced by `<token>`.

## Results

- **Registration:** `q-auth` registers (`created`).
- **The read, over HTTP, for the pack and the activation:**
  - Each edge serves its authority. `"*"` expands to three `-> canceled` edges, each with `authority: operator`.
  - `planned -> in_review` serves no `authority` member.
  - The step reads serve each step's `role`: `implementer` and `operator`.
- **The ETag covers the authority:** an unchanged read answers 304. After `q-auth` 1.0.1 changes `approved -> done`'s
  authority to `maintainer`, the old tag answers 200 with a new tag and the new authority.
- **The activation:**
  - A create with `authoritySource` answers 201 and serves it.
  - A replace that changes only the `uri` answers 200, with a new revision.
  - An activation that names none serves no `authoritySource` member.
- **Refusals:**
  - `authority: generic` is refused at registration: `validation_failed`, with `artifact_schema_error` at
    `lifecycles/work-package.lifecycle.yaml#/transitions/3/authority`, and the mission type that names the lifecycle
    falls with it. The pack is not stored.
  - A malformed authority source is refused `422 activation_invalid`: a `uri` that is not an absolute URI, or a
    missing `uri` (both at `/authoritySource/uri`), or an unknown member (`/authoritySource/token`). Nothing is
    stored.
- **The generated client** (charter-client, okhttp-gson) reads each edge's `authority`, each step's `role` and the
  activation's `authoritySource`, typed.

## What this does not show

- Core verifying an actor against a source. That is Core's work (ADR-0097 decision 5); Charter serves the declarations
  and the pointer, and nothing in Charter contacts the source.
