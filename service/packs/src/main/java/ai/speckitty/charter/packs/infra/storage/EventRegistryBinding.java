package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.domain.EventRegistry;
import ai.speckitty.charter.packs.domain.EventRegistryIdentifier;
import ai.speckitty.charter.packs.domain.EventType;

/**
 * The {@link KindBinding} of the event registry (ADR-0051): {@link EventRegistryDso} to {@link EventRegistry} and back. A
 * registry lives at {@code event_registries/<id>.event-registry.yaml} (decision 4, ADR-0053 decision 28); a file
 * anywhere else is refused by placement.
 */
enum EventRegistryBinding implements KindBinding<EventRegistryDso, EventRegistry> {
    /** The binding. */
    INSTANCE;

    /** The file and schema token of a registry: {@code event_registries/<id>.event-registry.yaml}. */
    private static final String TOKEN = "event-registry";

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.EVENT_REGISTRY;
    }

    @Override
    public Class<EventRegistry> entityType() {
        return EventRegistry.class;
    }

    @Override
    public Class<EventRegistryDso> dsoType() {
        return EventRegistryDso.class;
    }

    @Override
    public String idOf(EventRegistryDso dso) {
        return dso.id();
    }

    @Override
    public String fileToken() {
        return TOKEN;
    }

    @Override
    public String schemaName() {
        return TOKEN;
    }

    /** A registry's place: {@code event_registries/<id>.event-registry.yaml}. */
    @Override
    public String fileName(String elementId) {
        return ArtifactKind.EVENT_REGISTRY.plural() + "/" + elementId + "." + TOKEN + ".yaml";
    }

    @Override
    public boolean idIsFileStem() {
        return true;
    }

    @Override
    public boolean placedAtItsFileName() {
        return true;
    }

    @Override
    public EventRegistry toEntity(PackIdentifier pack, EventRegistryDso dso) {
        return new EventRegistry(
                new EventRegistryIdentifier(dso.id()),
                pack,
                dso.schemaVersion(),
                dso.title(),
                dso.description(),
                dso.entries().stream()
                        .map(entry -> new EventType(entry.namespace(), entry.type(), entry.name()))
                        .toList());
    }

    @Override
    public EventRegistryDso toDso(EventRegistry registry) {
        return new EventRegistryDso(
                registry.localId(),
                registry.schemaVersion().orElseThrow(),
                registry.title(),
                registry.description(),
                registry.entries().stream()
                        .map(entry -> new EventRegistryDso.Entry(entry.namespace(), entry.type(), entry.name()))
                        .toList());
    }
}
