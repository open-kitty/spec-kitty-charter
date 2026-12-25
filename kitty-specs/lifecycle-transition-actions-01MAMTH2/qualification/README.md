# Qualification: lifecycle transition actions through the running service (WP06)

**Status:** done, against a build of the Mission branch after `b9c7164c2` (not a published or attested artifact). It
reports `serviceVersion` 0.1.0-SNAPSHOT, `contractVersion` 0.2.0-SNAPSHOT and `packsContractVersion` 0.1.0-SNAPSHOT.

## Inputs

Two packs written for this walk, in `packs/`:

- `q-events` holds the event registry `delivery` (`org.example.delivery`: `landed.v1`, `canceled.v1`) and the
  executable asset `archive`.
- `q-flow` depends on `q-events`. Its lifecycle's `approved -> done` carries `executor_action: land` (with a
  `config`), a `run` of its executable asset `notify`, and an `emit` written joined
  (`org.example.delivery.landed.v1`). Its `"*" -> canceled` emits `{namespace, type}` and runs
  `q-events::asset:archive`, an asset of the pack it depends on.

## Run

```bash
./gradlew :deployable:bootJar :client-java:jar   # plus the client's runtime classpath, ':'-separated, in a file
./walk.sh service/deployable/build/libs/deployable-0.1.0-SNAPSHOT.jar <client classpath file> <work dir>
```

The record is `record.txt`, with the bearer token replaced by `<token>`.

## Results

- **Registration:** both packs register (`created`). The registry is read at
  `/packs/q-events/artifacts/event_registry/delivery`.
- **The read** (pack and activation): `approved -[land]-> done` serves, in order, `executor_action land` with its
  config as JSON text, `run q-flow::notify` (linked to the asset read), and `emit {org.example.delivery,
  landed.v1}`. The emit was written joined; it is served as the entry it resolved to. `"*"` expands to four
  `-> canceled` edges, each with its emit and a `run q-events::archive`, the cross-pack asset resolved through
  `depends_on` and linked to its effective read under the activation. Every other edge serves no action.
- **The ETag covers the actions:** an unchanged read answers 304. After `q-flow` 1.0.1 changes `land`'s config,
  the old tag answers 200 with a new tag and the new config.
- **Refusals:** an `executor_action: deploy` is refused `validation_failed` with the violation
  `executor_action_undeclared` at `#/transitions/3/on_transition/0/executor_action`, and the mission type that names
  the lifecycle falls with it (`artifact_schema_error`). An emit no registry lists is refused by the compose,
  `pack_unreadable` with `event_unresolved` at the lifecycle file. Neither pack is stored.
- **The generated client** (charter-client, okhttp-gson) reads the same definition typed
  (`MissionLifecycleAction.KindEnum`, `asset`, `event`), answers 304 to its own tag, and reads the registry
  through `EventRegistriesApi`.

## Not covered here

- An activation over two packs whose registries overlap (`event_namespace_overlap`): `event-registries.feature` and
  `EventRegistryComposeTest` pin it.
