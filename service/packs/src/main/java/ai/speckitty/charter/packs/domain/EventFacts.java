package ai.speckitty.charter.packs.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * What a pack holds and writes that the composition judges across packs for events (ADR-0051): the registries it holds,
 * each with the namespaces it claims and the event types it lists, so that the closure can refuse two registries that
 * claim overlapping namespaces (decisions 6 and 7) and resolve the emit actions against them (decision 9).
 *
 * @param registries the registries the pack holds, by id, in file order
 * @param emits the emit actions its lifecycles write, per writing file
 */
public record EventFacts(Map<String, Registry> registries, List<OwnedEmits> emits) {

    /** A pack that holds no registry and writes no emit. */
    public static final EventFacts NONE = new EventFacts(Map.of(), List.of());

    /**
     * Copies the collections, keeping their order.
     *
     * @param registries the registries
     * @param emits the emits
     */
    public EventFacts {
        registries = Collections.unmodifiableMap(new LinkedHashMap<>(registries));
        emits = List.copyOf(emits);
    }

    /**
     * Facts of registries alone.
     *
     * @param registries the registries
     */
    public EventFacts(Map<String, Registry> registries) {
        this(registries, List.of());
    }

    /**
     * One {@code emit} as written: the tuple, or the joined identifier alone (Operator, 25 December 2026).
     *
     * @param where the transition that emits it, worded
     * @param namespace the namespace, for the tuple form
     * @param type the type, or the joined identifier
     */
    public record Emit(String where, java.util.Optional<String> namespace, String type) {
        /**
         * Checks the fields.
         *
         * @param where the writer, worded
         * @param namespace the namespace
         * @param type the type or joined identifier
         */
        public Emit {
            Objects.requireNonNull(where, "where");
            Objects.requireNonNull(namespace, "namespace");
            Objects.requireNonNull(type, "type");
        }

        /**
         * The reference as written.
         *
         * @return {@code {namespace, type}} or the joined identifier
         */
        public String spelling() {
            return namespace
                    .map(ns -> "{namespace: " + ns + ", type: " + type + "}")
                    .orElse(type);
        }

        /**
         * Whether an entry is the one named: the same namespace and type, or for the joined form the same identifier.
         *
         * @param entry the entry
         * @return {@code true} when it matches
         */
        public boolean matches(Entry entry) {
            return namespace
                    .map(ns -> ns.equals(entry.namespace()) && type.equals(entry.type()))
                    .orElseGet(() -> type.equals(entry.namespace() + "." + entry.type()));
        }
    }

    /**
     * The emits one file writes.
     *
     * @param file the writing file, pack-relative
     * @param emits the emits, in authored order
     */
    public record OwnedEmits(String file, List<Emit> emits) {
        /**
         * Checks the fields and copies the list.
         *
         * @param file the file
         * @param emits the emits
         */
        public OwnedEmits {
            Objects.requireNonNull(file, "file");
            emits = List.copyOf(emits);
        }
    }

    /**
     * One entry of a registry.
     *
     * @param namespace the namespace
     * @param type the type
     */
    public record Entry(String namespace, String type) {
        /**
         * Checks the fields.
         *
         * @param namespace the namespace
         * @param type the type
         */
        public Entry {
            Objects.requireNonNull(namespace, "namespace");
            Objects.requireNonNull(type, "type");
        }
    }

    /**
     * One registry as the composition reads it.
     *
     * @param file the registry's file, pack-relative
     * @param namespaces the namespaces it claims, in authored order
     * @param entries the event types it lists, in authored order
     */
    public record Registry(String file, List<String> namespaces, List<Entry> entries) {
        /**
         * Checks the fields and copies the collections.
         *
         * @param file the file
         * @param namespaces the namespaces
         * @param entries the entries
         */
        public Registry {
            Objects.requireNonNull(file, "file");
            namespaces = List.copyOf(namespaces);
            entries = List.copyOf(entries);
        }
    }

    /**
     * Whether two namespaces overlap: equal, or one nested in the other on a dot boundary (ADR-0051 decision 7).
     * {@code com.acme} and {@code com.acme.review} overlap; {@code com.acme} and {@code com.acmecorp} do not.
     *
     * @param a one namespace
     * @param b another
     * @return {@code true} when they overlap
     */
    public static boolean overlap(String a, String b) {
        return a.equals(b) || a.startsWith(b + ".") || b.startsWith(a + ".");
    }
}
