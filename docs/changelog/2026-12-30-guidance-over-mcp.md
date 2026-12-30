---
okf_version: "0.2"
title: Agents can ask for guidance over MCP
description: The running service answers MCP clients at /mcp with four read-only tools, and the REST lists can serve and search titles.
doc_status: active
updated: 2026-12-30T00:00:00Z
type: Changelog
kind: Changelog
related:
  - adr/0105-guidance-is-served-over-mcp-by-the-running-service
  - guides/connect-an-agent-over-mcp
audience:
  - profile: contract-consumer
    guidance_text: Read this to connect an agent, or to ask for titles over REST.
---

# 2026-12-30 — Agents can ask for guidance over MCP

**An agent that supports MCP can use Charter without learning its addresses** (#928,
[ADR-0105](/adr/0105-guidance-is-served-over-mcp-by-the-running-service/)). See
[Connect an agent over MCP](/guides/connect-an-agent-over-mcp/).

- **Four read-only tools at `/mcp`.** `list_activations`, `get_guidance`, `read_item` and `list_items` answer what the REST
  reads behind them answer, with the same tokens and scopes.
- **Titles over REST.** `include=title` serves each item's title on the guidance and list reads of an activation. Without
  it, those answers are as before.
- **A title search over REST.** `title` narrows the list of an activation or a pack to the items whose title holds every
  word asked.
- **For a client.** This is version 0.3.0. An item has a new optional `title`, so regenerate a client before you connect it
  to a 0.3 service.
