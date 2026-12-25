---
title: "Pack schema: Event registry"
description: "The Event registry pack schema: its properties, required fields and a rendered diagram, for authors of pack files."
doc_status: draft
updated: 2026-12-25T00:00:00Z
type: Architecture
kind: Schematic
schematic_path: schemas/event-registry.schema.json
audience:
  - profile: pack-author
    guidance_text: Read this when you list the event types a lifecycle's emit actions may name.
---

# Pack schema: Event registry

This page describes an event registry, the event types a pack lists at
`event_registries/<id>.event-registry.yaml` ([ADR-0051](/adr/0051-event-registry-a-thin-provider-neutral-consistency-check/)).
Read it when you list the event types that a lifecycle's `emit` actions may name; the diagram, the property list and
the link to the schema file are generated from the schema itself.

- A registry is not activatable: it is in force with its pack. A namespace is claimed by one registry in a compose; two
  registries whose namespaces are equal or nested on a dot boundary are refused with the violation
  `event_namespace_overlap`. Two entries of one registry may not join to one identifier.
- An `emit` resolves against the registries of the lifecycle's pack and its `depends_on` closure. Write it as
  `{namespace, type}`, the canonical form. The joined identifier is accepted too, and served as its entry's tuple, but
  only the registries in force can split it. Either
  form is kept as you wrote it; one that resolves to no entry, or to more than one, is refused with `event_unresolved`.
