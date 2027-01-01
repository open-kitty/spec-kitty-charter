<div align="center">
  <img src=".github/assets/readme-banner.png" alt="Charter: shared principles, contextual guidance. Four bespectacled cats confer over an open book in an observatory library." width="100%">
  <h1>Spec Kitty Charter</h1>
  <p><strong>Agree how you work. Give people and AI the guidance that fits the task.</strong></p>
</div>

[![Latest release](https://img.shields.io/github/v/release/open-kitty/spec-kitty-charter?style=flat-square&logo=github)](https://github.com/open-kitty/spec-kitty-charter/releases/latest)
[![License: EUPL-1.2+](https://img.shields.io/badge/license-EUPL--1.2%2B-blue?style=flat-square)](LICENSE)
[![Java 25+](https://img.shields.io/badge/java-25%2B-blue?style=flat-square)](https://open-kitty.github.io/spec-kitty-charter/guides/run-the-service/#what-you-need)
[![API: OpenAPI 3.1](https://img.shields.io/badge/API-OpenAPI%203.1-6BA539?style=flat-square&logo=openapiinitiative&logoColor=white)](contracts/charter/openapi.yaml)
[![Documentation site](https://img.shields.io/badge/docs-site-blue?style=flat-square)](https://open-kitty.github.io/spec-kitty-charter/)

Charter is an independently useful library of ways of working and the service that resolves, deterministically, which of
the governance a project has established applies to a piece of work. It supplies that guidance and the executable
definitions to any person, tool or agent, over REST or MCP, and leaves applying it to them.

Charter holds the packs that authors such as [Open Packs](https://github.com/open-kitty/open-packs) publish, and records
what a project's authorized adopter establishes from them as an **activation**. Ask it what applies to your work: state
what you can, such as a profile, an activity, or a Mission Type and step if you have one. It answers the same way every
time, says how each item stands and why, or refuses and says why. It also supplies the executable definitions a governed
Spec Kitty project runs. Charter does not execute or coordinate work. For now, applying, verifying and enforcing what applies
stay with the consumer.

[Spec Kitty](https://github.com/open-kitty/spec-kitty) core is one client, through a client generated from Charter's
published contract. It asks what applies at each step of a Mission, its unit of planned work. Agents can ask Charter
directly over MCP, with no Mission at all.

## Try it

You need Java 25 or later, `curl`, `jq`, `sha256sum` and `openssl`. These commands are for Linux.

```bash
v=$(curl -fsSLI -o /dev/null -w '%{url_effective}' https://github.com/open-kitty/spec-kitty-charter/releases/latest | sed -n 's|.*/releases/tag/v||p')
base=https://github.com/open-kitty/spec-kitty-charter/releases/download/v$v
curl -fsSLO "$base/spec-kitty-charter-service-$v.jar"
curl -fsSLO "$base/SHA256SUMS"
sha256sum --check --ignore-missing SHA256SUMS

(umask 077 && openssl rand -hex 32 > token)
CHARTER_TOKEN="$(cat token)" java -jar "spec-kitty-charter-service-$v.jar" \
  --configRootLocation="$PWD/charter" --server.port=18080
```

In a second terminal, in the same directory:

```bash
curl -sS -H "Authorization: Bearer $(cat token)" http://127.0.0.1:18080/api/v1/info | jq '{serviceVersion, contractVersion}'
```

A new service holds no packs, so it has no guidance to give yet. Stop it with Ctrl-C, then follow
[Run the service](https://open-kitty.github.io/spec-kitty-charter/guides/run-the-service/) from the start, in an empty directory. It adds the foundation packs of
[Open Packs](https://github.com/open-kitty/open-packs), creates an activation and reads its guidance. To use a container
instead, see [Run the service in a container](https://open-kitty.github.io/spec-kitty-charter/guides/run-in-a-container/).

## Charter and Open Packs

Charter authors no guidance of its own. The content comes in packs, and
[Open Packs](https://github.com/open-kitty/open-packs) publishes the shared ones: each release offers every pack as a
checked archive, with an index that lists their dependencies. You give a service packs by registering them while it
runs (`POST /api/v1/packs`) or by placing them in its configuration root before it starts. An activation then records
what a project establishes from those packs; holding a pack puts nothing in force.

A pack is written for a version of the packs contract, in [`contracts/packs/`](contracts/packs/README.md), which this
repository defines and releases. `GET /api/v1/info` reports the version a service reads. Each Open Packs release
names the Charter release it was proven against: Open Packs 0.8.1 works with Charter 0.3.0.

[Run the service](https://open-kitty.github.io/spec-kitty-charter/guides/run-the-service/#give-it-the-open-packs-foundation-packs)
has the steps, and [Compose packs](https://open-kitty.github.io/spec-kitty-charter/guides/compose-packs/) shows how to
write your own. Report a problem with a pack's content in
[open-kitty/open-packs](https://github.com/open-kitty/open-packs/issues), and a problem with the service or the
contract here.

## Where to go next

| You want to | Read |
|---|---|
| Judge whether Charter fits | [The problem it solves](https://open-kitty.github.io/spec-kitty-charter/context/problem/) and the [decision records](https://open-kitty.github.io/spec-kitty-charter/adr/) |
| Set up guidance for a project | [Run the service](https://open-kitty.github.io/spec-kitty-charter/guides/run-the-service/) |
| Ask for guidance without Spec Kitty | [Consult a charter without a Mission](https://open-kitty.github.io/spec-kitty-charter/guides/consult-a-charter-without-a-mission/) |
| Let an AI agent ask Charter itself | [Connect an agent over MCP](https://open-kitty.github.io/spec-kitty-charter/guides/connect-an-agent-over-mcp/) |
| Write your own rules | [Compose packs](https://open-kitty.github.io/spec-kitty-charter/guides/compose-packs/) |

## Using it with Spec Kitty

[Spec Kitty core](https://github.com/open-kitty/spec-kitty) 4.0.0 reads Charter `0.3.x`. Install it with the Charter
client, the `charter` extra:

```bash
uv tool install --index https://open-kitty.github.io/spec-kitty/simple/ "spec-kitty-cli[charter]==4.0.0"
```

Then point the project at your service and activation, as core's
[connection guide](https://open-kitty.github.io/spec-kitty/guides/how-to/governance/connect-to-a-charter-service/)
describes. A project with no connection keeps working as before.

**Upgrading a project that had `.kittify/charter/charter.md`** (or `.kittify/charter-packs/`)? Spec Kitty 4.0.0
reads neither. Re-author what still applies as a pack of your project's own
([Add your project's own pack](https://open-kitty.github.io/spec-kitty-charter/guides/run-the-service/#add-your-projects-own-pack)),
and contribute what other teams could use to [Open Packs](https://github.com/open-kitty/open-packs), as section 3 of
core's [upgrade guide](https://github.com/open-kitty/spec-kitty/blob/v4.0.0/docs/guides/how-to/installation/upgrade-to-4-0.md#3-re-author-governance-and-template-overrides) describes.

## What is in this repository

| Part | What you find there |
|---|---|
| [`contracts/charter/`](contracts/charter/openapi.yaml) | The OpenAPI contract, the single source of every data type, with its [scenarios](contracts/charter/scenarios/) and [lint rules](contracts/lint/README.md) |
| [`contracts/packs/`](contracts/packs/README.md) | The packs contract: the pack JSON Schemas, the file-kind table and the conformance cases |
| [`client-java/`](client-java/) | The build of the generated clients: the Java client (`org.open-kitty:charter-client`) and the Python client (`openkitty-charter-client`) |
| [`service/`](service/) | The Java 25 and Spring Boot 4 service. It listens on loopback and asks for a bearer token by default |
| [`build-logic/`](build-logic/) | Gradle convention plugins |
| [`docs/`](docs/) | Context, architecture, decisions, plans and guides, [published as a site](https://open-kitty.github.io/spec-kitty-charter/) |

One tag releases every artefact at one version: the service, pack-doctor, both contracts and both clients
([ADR-0103](docs/adr/0103-one-version-and-one-release-for-every-artefact.md)).
[For contract consumers](docs/development/contract-consumers.md) says where they are published.

## How it is built

- **Contract first.** The service generates its server interfaces from the contract, and core generates its client from a
  released copy. Neither imports the other's code.
- **Differences from core's old Python charter are recorded** in the
  [divergence register](docs/conformance/divergence-register.md).
- **It answers questions and records no events.** Core writes what happens in a Mission, following the
  [`spec-kitty-events`](https://github.com/open-kitty/spec-kitty-events) contracts.

The reasons are in the [decision records](https://open-kitty.github.io/spec-kitty-charter/adr/).

## Contribute

```bash
./gradlew verifyAll
```

This runs the contract checks, code generation, formatting, static analysis, tests and coverage reports. It needs Java 25
and the full Git history. Read [Building the service](https://open-kitty.github.io/spec-kitty-charter/guides/service-build/) for what each gate covers and what
some tests need from your machine, and the [contributing guide](https://open-kitty.github.io/spec-kitty-charter/guides/contributing/) before you open a pull
request. Every commit is signed off under the [DCO](DCO).

## License

[EUPL-1.2](LICENSE) or later, © 2026 Open Kitty Community and contributors.

Releases made before the switch to the EUPL-1.2 remain available under the [MIT License](LICENSE-MIT), with its Spec
Kitty, Inc. and Open Kitty Community notices. Files the tools generate or copy into your project may be used on any
terms, and some components keep their own licenses. [NOTICE](NOTICE) says which.
