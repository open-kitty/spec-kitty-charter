---
title: Share an activation with contributors
description: Commit a project's activation to its repository, recreate it on each contributor's Charter service, pass on a change, and check that two services hold the same one.
doc_status: active
updated: 2027-01-02T00:00:00Z
type: Guide
kind: How-To
related:
  - guides/run-the-service
  - guides/run-in-a-container
  - guides/connect-an-agent-over-mcp
  - adr/0084-the-charter-service-holds-the-authoritative-active-charter
  - adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version
audience:
  - profile: governance-lead
    guidance_text: Follow this to put your project's activation in its repository, so that contributors can recreate it and review changes to it.
  - profile: individual-developer
    guidance_text: Follow this to recreate a project's activation on your own service, and to update it when the project changes it.
---

# Share an activation with contributors

To share an activation, commit its document to your repository. Each contributor sends that file to their own Charter
service. An activation is the set of guidance a project has chosen; its document is the JSON the service stores for it.

**Git does not update anyone's service.** Each service answers from the document it stores, and the committed file is a
copy of it ([ADR-0084](/adr/0084-the-charter-service-holds-the-authoritative-active-charter/)). After every change, each
contributor sends the file again.

If you would rather keep one activation for everybody, run one service for the team and give each person a token
of their own: see [Run the service in a container](/guides/run-in-a-container/). You can still commit the file there, to
review changes in pull requests.

## Before you start

You need a running service, as [Run the service](/guides/run-the-service/) sets up, and the token that page makes. A
[scoped token](/guides/run-in-a-container/#scoped-tokens) needs `activation:read` and `activation:compose`, and
`offering:read` and `offering:publish` to register packs. An agent's read-only token is not enough.

Run the commands in a terminal where `auth` and `api` are set as on that page. Set two more values for your own
project, the activation's id and the path of the file in your clone of the repository:

```bash
id=my-project
file=/path/to/repository/charter/my-project.json
```

Charter does not prescribe a place for the file. Use the same id on every service, because people and agents
name the activation by it. An id holds letters, digits and `-`, starts with a letter or digit, and has at most 64
characters.

## Put the activation in your repository

1. Check that nothing in the activation is out of date:

   ```bash
   curl -fsS -H "$auth" "$api/activations/$id/skipped" | jq '.report | {staleIds, denyNotApplied, projectWideNotInForce, pinNotHeld}'
   curl -fsS -H "$auth" "$api/activations/$id/artifacts" \
     | jq '[.environment[]? | select(.classification == "unresolved")]'
   ```

   Each should be empty or `null`. Your own service keeps such entries, but another service refuses to create an
   activation with them, or drops them:

   | Entry | What it holds | What to do before you export |
   |---|---|---|
   | `staleIds` | Items your packs no longer have | Nothing by hand: your service drops them the next time you change the activation |
   | `denyNotApplied` | Items you switched off that a pack now requires or locks | Take them out of `deactivated` |
   | `projectWideNotInForce` | Items in `projectWide` that are no longer in force | Take them out of `projectWide`, or select them again |
   | `pinNotHeld` | Pack versions you named and no longer hold | As for `staleIds` |
   | The second command | Facts in `environment` that your packs no longer declare | Take them out of `environment` |

2. Write the activation's document to the file:

   ```bash
   mkdir -p "$(dirname "$file")"
   curl -fsS -H "$auth" "$api/activations/$id" -o current.json \
     && jq -S '.config' current.json > "$file"
   ```

3. Beside it, tell contributors:

   - the activation's id;
   - which release of Charter and of each pack source you use, such as Open Packs;
   - which packs to register. The `packs` in the file are only the ones the activation names, so the packs they
     depend on must be registered too;
   - where to get your project's own pack, if the activation names one;
   - who approves a change.

4. Commit the file and the instructions. The document holds no token. Never commit one: each contributor makes their
   own.

## Recreate it on another service

1. Register the packs the instructions name, as
   [Run the service](/guides/run-the-service/#give-it-the-open-packs-foundation-packs) shows.
2. Create the activation:

   ```bash
   curl -sS -X PUT -H "$auth" -H 'If-None-Match: *' -H 'Content-Type: application/json' \
     --data-binary "@$file" "$api/activations/$id" -o answer.json -w '%{http_code}\n'
   ```

| Answer | Meaning |
|---|---|
| `201` | Created. [Check that nothing was left out](#check-that-nothing-was-left-out). |
| `412` | Your service already has an activation with this id. Nothing was changed. [Update it](#pass-on-a-change) instead. |
| `409` | The file switches off an item that a pack requires or locks. Nothing was stored. |
| `422` | The service refused the document, often because it lacks a pack or an item the file names. Nothing was stored. `jq . answer.json` says which. |
| Any other `4xx` | Nothing was stored. `jq . answer.json` gives the reason, such as a token without the scope (`403`). |

### Check that nothing was left out

After a `201` or `200`, look for what the service dropped from the document:

```bash
jq '{dropped, droppedPins}' answer.json
```

Both should be `null`. The service does not refuse everything it lacks:

- `droppedPins` lists pack versions the file names and your service does not hold. The activation then uses the
  version your service does hold.
- `dropped` lists items that your activation already named and your packs no longer hold. Only an update can drop
  these.

If either lists something, your packs are not the ones the file was written for. Compare them with the instructions.

## Pass on a change

Change the file in a pull request, so that the people who decide on your guidance can review it. The service stores each
list sorted, capitals before small letters. Only `packs` keeps the order you write. It leaves out an empty list of
selected items, refuses an empty list under `deactivated`, and writes the facets in `environment` with their pack, such
as `foundation::language`. Write the file the same way, or the comparison below shows differences that mean nothing.

Once the change is merged, each contributor updates their own service:

1. Pull the change. If the instructions now name an extra pack, register it first. If they name another release of the
   packs you have, follow [Move to another release of the packs](#move-to-another-release-of-the-packs) instead of the
   steps below.
2. Read what your service holds, and compare it with the file:

   ```bash
   curl -fsS -D current.txt -H "$auth" "$api/activations/$id" -o current.json \
     && diff <(jq -S '.config' current.json) <(jq -S . "$file")
   ```

   No output means they are the same, and you are done. A line that starts with `<` is on your service, and one
   that starts with `>` is in the file. The update removes an item you see only after `<`, including anything you added
   for yourself. An item you see after both, in the same list, stays: only the comma behind it changed. In another list,
   it moved, for example from `selected` to `deactivated`.

3. Send the file, on the condition that your service still holds what you compared:

   ```bash
   rev=$(tr -d '\r' < current.txt | awk -F': ' 'tolower($1)=="etag" {print $2}')
   curl -sS -X PUT -H "$auth" -H "If-Match: ${rev:?repeat step 2 first}" -H 'Content-Type: application/json' \
     --data-binary "@$file" "$api/activations/$id" -o answer.json -w '%{http_code}\n'
   ```

   If the shell says `repeat step 2 first`, the read failed and nothing was sent. Without that check, `curl` would leave
   the condition out and overwrite whatever your service holds.

   `200` means it was replaced: [check that nothing was left out](#check-that-nothing-was-left-out). `412` means the
   activation or one of its packs changed since you read it, and nothing was stored: go back to step 2. `409` and `422`
   mean much the same as [when you create it](#recreate-it-on-another-service); `jq . answer.json` gives the reason.

### Move to another release of the packs

Packs released together can require each other's exact version, as the Open Packs foundation packs do. Registering the new
release over the old one is then refused with `pack_dependency_out_of_range`, whichever pack you start with.
Set up the new release beside the old one instead:

1. Save every other activation you want to keep, each to a file of its own, as
   [above](#put-the-activation-in-your-repository). A new configuration root starts without activations.
2. Stop the service. Start it again with registration on, as [Run the
   service](/guides/run-the-service/#give-it-the-open-packs-foundation-packs) shows, but give `--configRootLocation` a
   new, empty directory. You can keep your token and port.
3. Register every pack your activations need: those of the new release, and also your project's own pack and any from
   other sources, because the new directory holds none. If your own pack asks for an exact version of a pack that moved,
   raise that version first.
4. [Create the activation](#recreate-it-on-another-service) from the file, and then the activations you saved. An item the
   new release no longer has is refused here with `422`; take it out of the file and try again.

The old directory is unchanged. To go back, start the service on it again.

## Check that two services agree

Ask each service for two values:

```bash
curl -fsS -H "$auth" "$api/activations/$id/artifacts" | jq '{revision, governanceFingerprint}'
```

- **The same `revision`:** both hold the same activation document.
- **The same `governanceFingerprint` too:** both also hold the same packs for it, so the same guidance is on offer.

The `revision` alone is not enough. An activation that names a pack without a version follows whichever version the
service holds, so two services can hold the same document and still answer differently
([ADR-0085](/adr/0085-governance-is-live-a-pack-update-applies-at-once-unless-the-active-charter-pins-a-version/)).

## Using Spec Kitty

`.kittify/charter/charter-service.json` connects a Spec Kitty project to Charter. It holds the activation's id, not
its content, so it does not share the activation by itself. It also makes creating a Mission depend on a running Charter
service, and by default working on one too. Spec Kitty's
[connection guide](https://open-kitty.github.io/spec-kitty/guides/how-to/governance/connect-to-a-charter-service/)
describes it.

## Example

[Open Kitty's website](https://github.com/open-kitty/open-kitty.github.io/tree/main/.kittify/charter) keeps its
activation and its instructions for contributors this way.
