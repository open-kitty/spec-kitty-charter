---
title: Configuration reference
description: Every setting the Charter service reads, with its type, default, environment variable and whether it is a secret; the keys, types and defaults are checked against the code.
doc_status: active
updated: 2027-01-02T00:00:00Z
type: Guide
kind: Reference
related:
  - guides/run-the-service
  - guides/run-in-a-container
  - guides/service-build
  - adr/0041-containerized-configuration-model
  - adr/0087-scoped-bearer-tokens-and-the-four-authorities
audience:
  - profile: governance-lead
    guidance_text: Look a setting up here when you run the service, from the jar or in a container.
  - profile: charter-service-contributor
    guidance_text: Add a row here when you add a setting; for a record's key the build fails until you do.
---

# Configuration reference

This page lists every setting of the Charter service. [Run the service](/guides/run-the-service/) and
[Run the service in a container](/guides/run-in-a-container/) show the settings in use; this page is where each one is
defined.

The build holds the [service keys](#service-keys) to the code. `ConfigurationReferenceTest` compares the table with the
Spring configuration metadata the build generates from the service's `@ConfigurationProperties` records, together with
`service/deployable/src/main/resources/META-INF/additional-spring-configuration-metadata.json`, which declares the keys
the service reads without a record. A key missing on either side, or a type or default that differs, fails the build.
The profile, environment-variable and meaning columns are written by hand; of the secret column, the test checks that a
secret has no default.

A key read without a record, through `@Value` or `Environment#getProperty`, is covered only once it is declared in that
file. The test finds a `${charter....}` placeholder in the main sources that is undeclared or falls back to another default;
it does not find a `getProperty` call.

## How to set a key

The service reads its settings through Spring Boot, so each key can be set in several ways. The first in this list wins:

1. **On the command line**, as `--charter.registration.enabled=true`. Not for `charter.token`: the service refuses the
   token from the command line and from system properties, since other users of the machine can read both.
2. **As an environment variable**: the key in capitals, with dots replaced by underscores and hyphens dropped
   (`CHARTER_REGISTRATION_ENABLED=true`). The table names the form to use. For
   `charter.container.secrets-dir`, which is read before the others are bound, it gives `CHARTER_CONTAINER_SECRETS_DIR`,
   which keeps the underscore; `CHARTER_CONTAINER_SECRETSDIR` works too.
3. **In a property file beside the jar**, such as an `application.yaml` in the working directory or in its `config/`.
4. **Under the container profile, as a file** in the secrets directory (`/run/secrets` by default), named after the key in
   dot form (`charter.token`). Only the token, the scoped tokens and the `charter.container.*` keys other than
   `charter.container.secrets-dir` may be set this way; a file for any other key stops the start.

`--configRootLocation=<dir>` is a short form of `charter.config-root`; `--configRootLocation <dir>` with a space works
too.

A key's value is read once, when the service starts. To change one, restart the service.

## Service keys

"Profile" says where a key applies: `any`, or only under the `container` profile. A secret has no default, and the service itself
never writes its value to a log or an answer. `—` means no default; the meaning then says what happens when the key is unset.

| Key | Type | Default | Profile | Secret | Environment variable | Meaning |
| --- | --- | --- | --- | --- | --- | --- |
| `charter.token` | `String` | — | any | yes | `CHARTER_TOKEN` | The token that holds every scope. At least 32 characters. Required, unless `charter.insecure-no-token` is `true`. Never a `${...}` placeholder. |
| `charter.scoped-tokens` | `String` | — | any | no | `CHARTER_SCOPED_TOKENS` | Further tokens with fewer scopes, one entry per line or separated by `;`: `<name> sha256:<digest> <scope> ...`. It holds digests, not tokens. Needs `charter.token`. The format and the scopes: [Scoped tokens](/guides/run-in-a-container/#scoped-tokens). |
| `charter.insecure-no-token` | `String` | — | any | no | `CHARTER_INSECURENOTOKEN` | Development only. Exactly `true` starts the service without a token, with a warning. Refused under the container profile. |
| `charter.config-root` | `Path` | — | any | no | `CHARTER_CONFIGROOT` | The directory the service keeps its packs and activations in. Unset, it is `~/.spec-kitty/charter` (Java's `user.home`), as `application.yaml` says. A relative path is resolved against the working directory. Under the container profile it must be an existing absolute directory; the image sets `/var/lib/spec-kitty/charter`. |
| `charter.worktree-id` | `String` | — | any | no | `CHARTER_WORKTREEID` | The id the audit log names the service by. Unset, it is derived from the real path of the configuration root. No answer carries it. |
| `charter.api.base-path` | `String` | `/api/v1` | any | no | `CHARTER_API_BASEPATH` | The path the API is served under. Its links and the request guard follow it. The MCP endpoint stays at `/mcp`; the reads behind its tools follow the base path. |
| `charter.registration.enabled` | `Boolean` | `false` | any | no | `CHARTER_REGISTRATION_ENABLED` | Allows registering packs (`PUT /packs/{packId}`, `POST /packs`) and the two removals of a pack. While it is off, each answers `503 pack_source_unavailable`. |
| `charter.registration.staging-dir` | `Path` | — | any | no | `CHARTER_REGISTRATION_STAGINGDIR` | Where a registration spools and extracts its upload. Unset, it is `<config-root>/staging`. Keep it on the volume of the packs. |
| `charter.pack-sources.https.enabled` | `Boolean` | `false` | any | no | `CHARTER_PACKSOURCES_HTTPS_ENABLED` | Allows `POST /packs` with an `https_archive` source. |
| `charter.pack-sources.https.allowed-hosts` | `List<String>` | — | any | no | `CHARTER_PACKSOURCES_HTTPS_ALLOWEDHOSTS` | The hosts an archive may be fetched from, comma-separated. Unset or empty refuses every URL. |
| `charter.pack-sources.https.timeout` | `Duration` | `60s` | any | no | `CHARTER_PACKSOURCES_HTTPS_TIMEOUT` | One deadline over resolution, every redirect and the body. |
| `charter.pack-sources.https.max-size` | `DataSize` | `32MB` | any | no | `CHARTER_PACKSOURCES_HTTPS_MAXSIZE` | The largest archive accepted. More than 32 MiB stops the start. |
| `charter.pack-sources.https.max-redirects` | `Integer` | `3` | any | no | `CHARTER_PACKSOURCES_HTTPS_MAXREDIRECTS` | The most redirects followed; each target is checked again. |
| `charter.pack-sources.git.enabled` | `Boolean` | `false` | any | no | `CHARTER_PACKSOURCES_GIT_ENABLED` | Allows `POST /packs` with a `git` source. It needs git 2.43.0 or later. |
| `charter.pack-sources.git.allowed-hosts` | `List<String>` | — | any | no | `CHARTER_PACKSOURCES_GIT_ALLOWEDHOSTS` | The hosts a repository may be fetched from. Unset or empty refuses every URL. |
| `charter.pack-sources.git.executable` | `Path` | — | any | no | `CHARTER_PACKSOURCES_GIT_EXECUTABLE` | The absolute path of the git binary. Unset, the service looks for `git` on the `PATH`. |
| `charter.pack-sources.git.timeout` | `Duration` | `60s` | any | no | `CHARTER_PACKSOURCES_GIT_TIMEOUT` | One deadline over the lookup, the wait for a slot and every git command. |
| `charter.pack-sources.filesystem.enabled` | `Boolean` | `false` | any | no | `CHARTER_PACKSOURCES_FILESYSTEM_ENABLED` | Allows `POST /packs` with a `filesystem` source. Switched on without a root, it stops the start. |
| `charter.pack-sources.filesystem.root` | `Path` | — | any | no | `CHARTER_PACKSOURCES_FILESYSTEM_ROOT` | The directory a `filesystem` path is read under. It must not overlap the configuration root or lie under `/proc`, `/sys` or `/dev`. |
| `charter.guide-fetch.allowed-hosts` | `List<String>` | — | any | no | `CHARTER_GUIDEFETCH_ALLOWEDHOSTS` | The hosts a toolguide's `guideUri` may be fetched from. Unset or empty refuses every `guideUri`. |
| `charter.guide-fetch.timeout` | `Duration` | `10s` | any | no | `CHARTER_GUIDEFETCH_TIMEOUT` | One deadline over the whole fetch of a guide. |
| `charter.guide-fetch.max-size` | `DataSize` | `1MB` | any | no | `CHARTER_GUIDEFETCH_MAXSIZE` | The largest guide accepted, fetched or sent. A toolguide registration body may be six times this plus 1 MiB. |
| `charter.guide-fetch.max-redirects` | `Integer` | `3` | any | no | `CHARTER_GUIDEFETCH_MAXREDIRECTS` | The most redirects a guide fetch follows. |
| `charter.container.allowed-hosts` | `List<String>` | — | container | no | `CHARTER_CONTAINER_ALLOWEDHOSTS` | The host names a request's `Host` may carry. Required under the container profile. Each entry is a host name, a dotted IPv4 address or a bracketed IPv6 address, without a port. |
| `charter.container.secrets-dir` | `String` | `/run/secrets` | container | no | `CHARTER_CONTAINER_SECRETS_DIR` | The absolute directory the service reads its secret files from at the start. It cannot itself be set by a file there. |

What the sources of a registration do, and what they refuse, is in
[Building the service](/guides/service-build/#registering-packs) and
[Compose packs](/guides/compose-packs/#register-a-pack); the guide fetch is in
[Fetching toolguide guides](/guides/service-build/#fetching-toolguide-guides).

## Keys that stop the start

- **`charter.packs` and `charter.storage.*`** are retired. Setting either stops the start; use `charter.config-root`.
- **A token from the command line or a system property**, including through `spring.application.json` given there.

## Spring settings the service sets or refuses

These are Spring Boot's own keys, not the service's, so the build does not check this table. The shipped
`application.yaml` sets them, and the start-up checks refuse a change that would widen what the service exposes.

| Key | Set to | A change is |
| --- | --- | --- |
| `server.address` | `127.0.0.1`; `0.0.0.0` under the container profile | Refused when it is not a loopback address, unless the container profile is on |
| `server.port` | `0` (a free port, which the log names); `8080` under the container profile | Refused when it is `0` under the container profile. The guides start the jar on `18080`, and the compose example publishes the container's `8080` on the host's `18080`. |
| `management.endpoints.web.exposure.include` | `health` | Refused when it exposes another endpoint |
| `management.endpoint.health.show-details`, `show-components` | `never` | Refused |
| `management.endpoint.health.probes.enabled`, `management.endpoints.web.discovery.enabled` | `false` | Refused when switched on |
| `management.server.port`, `management.server.address` | unset | Refused when set |
| `management.endpoints.web.base-path`, `path-mapping.*`, `health.group.*` | unset | Refused, except a base path of `/actuator` |
| `spring.jmx.enabled`, `management.endpoints.jmx.exposure.include` | `false`, unset | Refused when JMX is switched on or an endpoint exposed over it |
| `server.forward-headers-strategy` | `none` under the container profile | Refused under the container profile |
| `spring.mvc.log-request-details`, `logging.level` of `org.apache.coyote` at `TRACE`, `%{Authorization}i` in `server.tomcat.accesslog.pattern` | off | Refused under the container profile: each would log the token |

`SPRING_PROFILES_ACTIVE=container` switches the container profile on. It is never on by default. What else the profile
checks at the start is in [What stops the start](/guides/run-in-a-container/#what-stops-the-start).
