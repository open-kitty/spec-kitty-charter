package ai.speckitty.charter.packs.infra.storage;

import static ai.speckitty.charter.packs.infra.storage.YamlFields.mappings;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.optional;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.required;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The YAML form of the event registry (ADR-0051 decision 2), in schema key order. The schema has already refused unknown
 * keys and wrong types before {@link #read(Map)} runs.
 */
enum EventRegistryYaml implements YamlFormat<EventRegistryDso> {
    /** The format. */
    INSTANCE;

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.EVENT_REGISTRY;
    }

    @Override
    public Class<EventRegistryDso> dsoType() {
        return EventRegistryDso.class;
    }

    @Override
    public EventRegistryDso read(Map<?, ?> root) {
        List<EventRegistryDso.Entry> entries = new ArrayList<>();
        for (Map<?, ?> entry : mappings(root, "entries")) {
            entries.add(new EventRegistryDso.Entry(
                    required(entry, "namespace"), required(entry, "type"), required(entry, "name")));
        }
        return new EventRegistryDso(
                required(root, "id"),
                required(root, "schema_version"),
                required(root, "title"),
                optional(root, "description"),
                entries);
    }

    @Override
    public String write(EventRegistryDso registry) {
        List<Map<String, Object>> entries = new ArrayList<>();
        for (EventRegistryDso.Entry entry : registry.entries()) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("namespace", entry.namespace());
            out.put("type", entry.type());
            out.put("name", entry.name());
            entries.add(out);
        }
        return new YamlDumpEmitter()
                .scalar("schema_version", registry.schemaVersion())
                .scalar("id", registry.id())
                .scalar("title", registry.title())
                .scalar("description", registry.description())
                .mappings("entries", entries)
                .dump();
    }
}
