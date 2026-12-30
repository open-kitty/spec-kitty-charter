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

Charter is for teams, and people working alone, who want everyone on a project, AI agents included, to work by the same
agreed rules. You run it as a service beside your project.

It holds **Charter Packs**: versioned collections of directives, procedures, styleguides and other guidance. An
**activation** names the packs a project builds on and selects what is in force from them. Ask Charter what applies to
your work, and it answers with that guidance, or refuses the request and says why.

Charter is one of Open Kitty's independently useful capabilities, so you can call it from your own tools over REST,
and AI agents can ask it over MCP.
[Spec Kitty](https://github.com/open-kitty/spec-kitty) uses it to govern each step of a Mission, its unit of planned
work.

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

## Where to go next

| You want to | Read |
|---|---|
| Judge whether Charter fits | [The problem it solves](https://open-kitty.github.io/spec-kitty-charter/context/problem/) and the [decision records](https://open-kitty.github.io/spec-kitty-charter/adr/) |
| Set up guidance for a project | [Run the service](https://open-kitty.github.io/spec-kitty-charter/guides/run-the-service/) |
| Ask for guidance without Spec Kitty | [Consult a charter without a Mission](https://open-kitty.github.io/spec-kitty-charter/guides/consult-a-charter-without-a-mission/) |
| Let an AI agent ask Charter itself | [Connect an agent over MCP](https://open-kitty.github.io/spec-kitty-charter/guides/connect-an-agent-over-mcp/) |
| Write your own rules | [Compose packs](https://open-kitty.github.io/spec-kitty-charter/guides/compose-packs/) |

## Using it with Spec Kitty

[Spec Kitty core](https://github.com/open-kitty/spec-kitty) reads a project's governance from Charter once the project
names an activation. Core's `main` reads any final `0.2.x` release of Charter, but no Spec Kitty release includes the
Charter client yet. With Spec Kitty, install a `0.2.x` release of Charter: core does not read a later `0.x` line until
it moves to it. Core's
[connection guide](https://github.com/open-kitty/spec-kitty/blob/main/docs/guides/how-to/governance/connect-to-a-charter-service.md)
shows the route that works today.

## What is in this repository

| Part | What you find there |
|---|---|
| [`contracts/charter/`](contracts/charter/openapi.yaml) | The OpenAPI contract, the single source of every data type, with its [scenarios](contracts/charter/scenarios/) and [lint rules](contracts/lint/README.md) |
| [`service/`](service/) | The Java 25 and Spring Boot 4 service. It listens on loopback and asks for a bearer token by default |
| [`build-logic/`](build-logic/) | Gradle convention plugins |
| [`docs/`](docs/) | Context, architecture, decisions, plans and guides, [published as a site](https://open-kitty.github.io/spec-kitty-charter/) |

The service and its contract are released together, at one version
([ADR-0103](docs/adr/0103-one-version-and-one-release-for-every-artefact.md)).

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
