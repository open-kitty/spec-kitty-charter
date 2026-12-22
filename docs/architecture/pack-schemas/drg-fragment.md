---
title: "Pack schema: Graph fragment"
description: "The graph fragment pack schema (drg-fragment): its properties, required fields and a rendered diagram, for authors of pack files."
doc_status: draft
updated: 2026-12-22T00:00:00Z
type: Architecture
kind: Schematic
schematic_path: schemas/drg-fragment.schema.json
audience:
  - profile: pack-author
    guidance_text: Read this when your pack contributes artifacts and edges to the graph through drg/fragment.yaml.
---

# Pack schema: Graph fragment

This page describes a loaded graph fragment, `drg/fragment.yaml`, with its provenance. Any pack may ship one; the file
kind was `org-fragment` until ADR-0095 renamed it (DC-21). Read it when your pack contributes artifacts and edges to
the graph; the diagram, the property list and the link to the schema file are generated from the schema itself.
