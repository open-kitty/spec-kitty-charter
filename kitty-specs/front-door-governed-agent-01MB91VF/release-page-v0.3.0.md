# Draft for the v0.3.0 release page (FR-003, #944)

For the Operator to apply (`gh release edit v0.3.0 --notes-file <file>`, or on GitHub). A release page is published
text, so this Mission drafts it and does not edit it. Only the two places below change; the rest of the page, and the
part on checking a download, stay as they are.

## 1. The opening paragraph

Now:

> **AI agents can now ask a running Charter service for guidance themselves**, over MCP, a standard way to give agents
> tools. Upgrade if you want that, or item titles over REST. **If you use Spec Kitty core with Charter, stay on
> `0.2.x`:** core's client refuses any `0.3` service.

Replace with:

> **AI agents can now ask a running Charter service for guidance themselves**, over MCP, a standard way to give agents
> tools. Upgrade if you want that, or item titles over REST. **If you use Spec Kitty core with Charter, upgrade both
> together:** Spec Kitty core 4.0.0 reads final `0.3.x` releases of Charter and refuses any other minor line.

## 2. "Before you upgrade", a new first bullet

Add before "If you run the service":

> - **If you use Spec Kitty core:** move to core 4.0.0 with its Charter client, `spec-kitty-cli[charter]==4.0.0`, as
>   core's [upgrade guide](https://github.com/open-kitty/spec-kitty/blob/v4.0.0/docs/guides/how-to/installation/upgrade-to-4-0.md)
>   describes. A project that kept its governance in `.kittify/charter/charter.md` re-authors what still applies as a
>   pack of its own: [Add your project's own pack](https://open-kitty.github.io/spec-kitty-charter/guides/run-the-service/#add-your-projects-own-pack).

## Evidence

- Core 4.0.0 reads `0.3.x`: core's connect guide at `v4.0.0` ("This Spec Kitty reads Charter `v0.3.0` … every final `0.3.x` release"), linked from `README.md`, "Using it with Spec
  Kitty".
- The route for `charter.md`: core's upgrade guide section 3, "Re-author governance and template overrides".
