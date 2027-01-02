# Quickstart: try the pack-authoring loop

Against a scratch service with charter's example packs, never the shared one. `$C` is its `/api/v1` address and
`reader.curlrc` holds a reading token.

```bash
# 1. Check a draft pack, then one draft file laid over the stored pack
tar -C drafts -czf draft.tgz baseline
curl -K reader.curlrc -H 'Content-Type: application/gzip' --data-binary @draft.tgz "$C/packs/baseline/checks/pack"
curl -K reader.curlrc -H 'Content-Type: application/gzip' --data-binary @item.tgz "$C/packs/baseline/checks/items"

# 2. Download the stored pack; register it again with a publishing token and see the outcome "unchanged"
curl -K reader.curlrc -H 'Accept: application/gzip' -o baseline.tgz "$C/packs/baseline/archive"

# 3. Read a pack-level template
curl -K reader.curlrc "$C/packs/baseline/artifacts/template/writing~1meeting-minutes.md"

# 4. Compare the ETag of a list page with the pack's
curl -K reader.curlrc -sD - -o /dev/null "$C/packs/baseline/artifacts"
curl -K reader.curlrc -sD - -o /dev/null "$C/packs/baseline"
```
