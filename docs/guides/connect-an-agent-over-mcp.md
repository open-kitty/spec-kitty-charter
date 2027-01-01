---
title: Connect an agent over MCP
description: Give Claude Code, Codex or another MCP client read-only access to a running Charter service, and know which four questions it can ask.
doc_status: draft
updated: 2027-01-01T00:00:00Z
type: Guide
kind: How-To
related:
  - adr/0105-guidance-is-served-over-mcp-by-the-running-service
  - guides/run-the-service
  - guides/run-in-a-container
  - guides/consult-a-charter-without-a-mission
audience:
  - profile: contract-consumer
    guidance_text: Follow this to let an agent ask a Charter service for guidance without teaching it the REST addresses.
---

<!-- cspell:ignore Streamable -->

# Connect an agent over MCP

From version 0.3.0 on, a running Charter service answers MCP clients at `/mcp`
([ADR-0105](/adr/0105-guidance-is-served-over-mcp-by-the-running-service/)). The endpoint only reads. It uses MCP's
Streamable HTTP transport, without sessions.

## Before you start

You need a running service ([Run the service](/guides/run-the-service/)) and a token. Give an agent a token of its own with
the scopes `activation:read` and `offering:read`, not the service's full token
([Give a client less than the full token](/guides/run-the-service/#give-a-client-less-than-the-full-token)).

## Connect

Keep the token in a file that only you can read, and let the client ask a small script for the header. The token is then
in no configuration file, on no command line and in no environment variable that the agent's commands can print. A command
that the agent runs as you can still read the file, so give that token the two read scopes only.

1. Put the token in `~/.config/charter/agent.token` (mode `600`).
2. Save this as `~/.config/charter/headers.sh` and make it executable (`chmod 700`). It needs `jq`:

   ```bash
   #!/bin/sh
   exec jq -Rsc '{Authorization: ("Bearer " + gsub("\\s"; ""))}' "$HOME/.config/charter/agent.token"
   ```

3. Tell your client about the service. The examples use port `18080`, as [Run the service](/guides/run-the-service/)
   does; use your service's port (the container example publishes `8080`).

**Claude Code**, for all your projects:

```bash
claude mcp add-json --scope user charter \
  "{\"type\":\"http\",\"url\":\"http://127.0.0.1:18080/mcp\",\"headersHelper\":\"$HOME/.config/charter/headers.sh\"}"
```

`claude mcp list` then shows `charter` as connected.

**Codex**, in `config.toml`, with the script's full path:

```toml
[mcp_servers.charter]
url = "http://127.0.0.1:18080/mcp"
http_headers_helper = "/home/you/.config/charter/headers.sh"
```

A client that cannot run a helper can read the token from an environment variable instead, such as Codex's
`bearer_token_env_var`. Every command the agent runs can then see it.

A client that runs in a sandbox must be allowed to reach the address.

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
