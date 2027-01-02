---
title: Connect an agent over MCP
description: Give Claude Code, Codex or another MCP client read-only access to a running Charter service, check that it answers, and know which four questions it can ask.
doc_status: active
updated: 2027-01-01T00:00:00Z
type: Guide
kind: How-To
related:
  - adr/0105-guidance-is-served-over-mcp-by-the-running-service
  - adr/0087-scoped-bearer-tokens-and-the-four-authorities
  - guides/run-the-service
  - guides/run-in-a-container
  - guides/configuration-reference
  - guides/consult-a-charter-without-a-mission
audience:
  - profile: contract-consumer
    guidance_text: Follow this to let an agent ask a Charter service for guidance without teaching it the REST addresses.
  - profile: governance-lead
    guidance_text: Follow this to give an agent a read-only token of its own and check that it reads your activation.
---

<!-- cspell:ignore Streamable -->

# Connect an agent over MCP

From version 0.3.0 on, a running Charter service answers MCP clients at `/mcp`
([ADR-0105](/adr/0105-guidance-is-served-over-mcp-by-the-running-service/)). The endpoint only reads. It uses MCP's
Streamable HTTP transport, without sessions.

## Before you start

You need a running service with an activation, as [Run the service](/guides/run-the-service/) sets up: the jar on
`127.0.0.1:18080`, started from your working directory with the token in `token`. The commands below use that port. For
the container, use the port it publishes on the host; the example in `deploy/compose/` publishes `18080` too. Its
allowed hosts must then include `127.0.0.1`, the name in the addresses below, as
[Run the service in a container](/guides/run-in-a-container/#steps) writes them.

## Make the agent's token

Give the agent a token of its own, not the service's full one. The full token holds every scope, so an agent that
holds it can change activations and packs. An agent that asks for guidance needs two scopes only: `activation:read` to
read activations and the governance in force under them, and `offering:read` to read the text of an item. A command
the agent runs as you can read the token's file, so a read-only token limits what a leaked token can do.

1. Make the token, readable by you alone:

   ```bash
   (umask 077 && mkdir -p ~/.config/charter && openssl rand -hex 32 > ~/.config/charter/agent.token)
   ```

2. Write the line that names it. The service keeps the token's SHA-256 digest, never the token, so this file is no
   secret:

   ```bash
   digest=$(tr -d '[:space:]' < ~/.config/charter/agent.token | sha256sum | cut -d' ' -f1)
   echo "agent sha256:$digest activation:read offering:read" >> scoped-tokens
   ```

   The line is a name, the digest and the scopes. `>>` adds it to any list you already keep in `scoped-tokens`. Run
   this step once: each name may appear only once, so a second `agent` line stops the start. To make a new token, run
   step 1 again and replace the `agent` line instead of adding one. [Scoped tokens](/guides/run-in-a-container/#scoped-tokens) lists
   every scope; the key is `charter.scoped-tokens` in the
   [Configuration reference](/guides/configuration-reference/).

3. Stop the service with Ctrl-C and start it again with the list. The service reads its settings once, at the start.
   Keep any other option you started it with, such as `--charter.registration.enabled=true`:

   ```bash
   . ./versions.env
   CHARTER_TOKEN="$(cat token)" CHARTER_SCOPED_TOKENS="$(cat scoped-tokens)" \
     java -jar "spec-kitty-charter-service-$v.jar" \
     --configRootLocation="$PWD/charter" --server.port=18080
   ```

   A malformed line stops the start, and the log names the entry and what is wrong with it. Under the container
   profile, copy the list into the secrets directory so that the image's user can read it, and restart the container:

   ```bash
   sudo install -o 65532 -m 400 scoped-tokens secrets/charter.scoped-tokens
   docker compose restart
   ```

## Connect

Let the client ask a small script for the header. The token is then in no configuration file, on no command line and
in no environment variable that the agent's commands can print.

1. Save this as `~/.config/charter/headers.sh` and make it executable (`chmod 700`). It needs `jq`:

   ```bash
   #!/bin/sh
   exec jq -Rsc '{Authorization: ("Bearer " + gsub("\\s"; ""))}' "$HOME/.config/charter/agent.token"
   ```

   Run it once: it prints `{"Authorization":"Bearer …"}`.

2. Tell your client about the service.

**Claude Code**, for all your projects:

```bash
claude mcp add-json --scope user charter \
  "{\"type\":\"http\",\"url\":\"http://127.0.0.1:18080/mcp\",\"headersHelper\":\"$HOME/.config/charter/headers.sh\"}"
```

**Codex**, in `config.toml`, with the script's full path:

```toml
[mcp_servers.charter]
url = "http://127.0.0.1:18080/mcp"
http_headers_helper = "/home/you/.config/charter/headers.sh"
```

A client that cannot run a helper can read the token from an environment variable instead, such as Codex's
`bearer_token_env_var`. Every command the agent runs can then see it.

## Check the connection

1. `claude mcp list` shows `charter` as connected. That shows the client reached the service and was let in.
2. Ask the agent a question that needs the service, for example: "Use the charter MCP server: call `list_activations`,
   then `get_guidance` for the activation `my-project`, and list the ids of the items in force." It names the
   activation and the items the preset put in force, such as `DIRECTIVE_001` and `acceptance-test-first`.

Without a prompt to ask, send the call yourself. The header comes from standard input, so the token stays off the
command line:

```bash
printf 'Authorization: Bearer %s\n' "$(cat ~/.config/charter/agent.token)" |
  curl -sS -H @- -H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' \
    -d '{"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"list_activations","arguments":{}}}' \
    http://127.0.0.1:18080/mcp | jq -r '.result.isError, .result.content[0].text'
```

It prints `false`, then the activations with their revisions as JSON, such as
`{"items":[{"activationId":"my-project","revision":"sha256:…"}],"unreadable":[]}`.

## When it does not connect

- **`401`, with `WWW-Authenticate: Bearer`.** The service did not take the token: there is none, it is wrong, or the
  service was not restarted with the list. Check that the helper's path in the client is the script's full path, that
  the script prints the header, and that the digest was made from the token without whitespace, as above.
- **`403` with no `code`.** The service refused the request before reading the token: its `Host` is not one the
  service accepts, or it carries an `Origin` or `Sec-Fetch-Site` header, as a browser sends. Connect to
  `http://127.0.0.1:<port>/mcp`, where the jar listens; it also accepts the `Host` names `localhost` and `[::1]`, but
  does not listen on `::1`, so a client that resolves `localhost` to `::1` first is refused the connection. Never a
  LAN address or another name. Under the container profile, list the name clients use in
  `charter.container.allowed-hosts`. A refused scope answers differently, as below.
- **A tool error with `code` `scope_missing`.** The call needs a scope the token's line lacks, and `detail` names it,
  for example `activation:read`. Add the scope to the line and restart the service.
- **`read_item` answers the item's `standing` but no text, with `itemRefused`.** Its `code` is `scope_missing`, naming
  `offering:read`: the token can read the activation but not the item's text. Add `offering:read` to the line.
- **Connection refused or timed out, while the `curl` above works from a terminal of your own.** The client runs in a
  sandbox that blocks the address. Allow `127.0.0.1` and the port in the client's sandbox settings.
- **The agent never asks.** See [Tell the agent to use it](#tell-the-agent-to-use-it).

## What it can ask

| Tool | Answers | Scope |
| --- | --- | --- |
| `list_activations` | Which activations the service holds | `activation:read` |
| `get_guidance` | What applies, for an optional mission step, agent profile and circumstances; and what else is in force | `activation:read` |
| `read_item` | One item with its text, and how it stands under an activation | `activation:read`, and `offering:read` for most kinds |
| `list_items` | The items of an activation or a pack, by kind, state or words in the title | `activation:read` for an activation, `offering:read` for a pack |

- **Every question about an activation names it.** There is no default.
- **Only an item in state `active` binds.** Anything else is reference material.
- **A list comes in pages.** When `hasNextPage` is true, ask again with `pageCursor`.
- **A refusal is a tool error** with the same `code` that REST answers. One case differs: without the scope for an item's
  text, `read_item` still answers its `standing`, and `itemRefused` names the scope the text needs.

## Tell the agent to use it

A connection does not make an agent ask. Say in the repository's `AGENTS.md` which activation is its own, that it asks for
guidance at the start of a task, and that the repository's own rules come first.

## What this page is qualified for

Walked on 2027-01-01 on Linux x64 with the Charter service 0.3.0 jar and the Open Packs 0.8.1 foundation packs, with
Claude Code 2.1.358, on another port than `18080`: the token, the restart, the helper, the `curl` check, and an agent
that called `list_activations` and `get_guidance` through the guide's server settings. `claude mcp add-json --scope
user` itself was not run, since it changes the account's settings, and so neither was `claude mcp list`; the walk passed
the same JSON per invocation. The 401, 403, `scope_missing` and `itemRefused` answers above were reproduced; the sandbox
case was not. Codex and the container route were not walked.
