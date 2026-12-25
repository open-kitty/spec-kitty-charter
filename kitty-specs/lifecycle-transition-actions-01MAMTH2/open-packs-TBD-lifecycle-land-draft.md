# Draft issue for open-kitty/open-packs (open-packs#TBD-lifecycle-land)

**Title:** Foundation work-package lifecycle: declare that approved -> done lands (executor_action: land)

## Need

Charter's next release candidate (rc.11) lets a lifecycle transition declare what taking it entails
(spec-kitty-charter ADR-0096; Mission `lifecycle-transition-actions-01MAMTH2`). The Operator ruled on 24 December
2026 that "land" is the action of the work-package lifecycle transition `approved -> done`, performed by Core. Until
the foundation pack's software-development lifecycle declares it, Core has no definition to read it from, and a
landed work package stays `approved`.

## Change

On the foundation work-package lifecycle, the `approved -> done` transition gains:

```yaml
on_transition:
- executor_action: land
```

`executor_action` ids are a closed list in Charter's packs contract (`lifecycle.schema.json`); `land` is its first
entry. An id outside it is refused with the violation `executor_action_undeclared`.

## Optional, not asked by the ruling

- Emits for the lifecycle's transitions, once a pack (for example spec-kitty-events as a registrant) holds an
  `event_registries/<id>.event-registry.yaml` that claims their namespace (ADR-0051). Write each emit as
  `{namespace, type}`.

## Sequencing

Adopt with the pinned charter release that ships the field (rc.11). Proving against an earlier release refuses the key.
