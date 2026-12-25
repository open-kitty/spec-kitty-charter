package ai.speckitty.charter.packs.infra.storage;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The stored form of an event registry (ADR-0051 decision 2), as the schema shapes it.
 *
 * @param id the {@code id}, the file stem
 * @param schemaVersion the {@code schema_version}
 * @param title the {@code title}
 * @param description the {@code description}, when stated
 * @param entries the {@code entries}, in authored order
 */
record EventRegistryDso(
        String id, String schemaVersion, String title, Optional<String> description, List<Entry> entries) {

    /**
     * Checks the fields and copies the list.
     *
     * @param id the id
     * @param schemaVersion the schema version
     * @param title the title
     * @param description the description
     * @param entries the entries
     */
    EventRegistryDso {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(schemaVersion, "schemaVersion");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        entries = List.copyOf(entries);
    }

    /**
     * One entry.
     *
     * @param namespace the {@code namespace}
     * @param type the {@code type}
     * @param name the {@code name}
     */
    record Entry(String namespace, String type, String name) {
        /**
         * Checks the fields.
         *
         * @param namespace the namespace
         * @param type the type
         * @param name the name
         */
        Entry {
            Objects.requireNonNull(namespace, "namespace");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(name, "name");
        }
    }
}
