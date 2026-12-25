package ai.speckitty.charter.packs.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * What a pack holds and writes that the composition judges across packs for events (ADR-0051): the registries it holds,
 * each with the namespaces it claims and the event types it lists, so that the closure can refuse two registries that
 * claim overlapping namespaces (decisions 6 and 7) and resolve another pack's {@code emit} against them (decision 9).
 *
 * @param registries the registries the pack holds, by id, in file order
 */
public record EventFacts(Map<String, Registry> registries) {

    /** A pack that holds no registry. */
    public static final EventFacts NONE = new EventFacts(Map.of());

    /**
     * Copies the map, keeping its order.
     *
     * @param registries the registries
     */
    public EventFacts {
        registries = Collections.unmodifiableMap(new LinkedHashMap<>(registries));
    }

    /**
     * One registry as the composition reads it.
     *
     * @param file the registry's file, pack-relative
     * @param namespaces the namespaces it claims, in authored order
     * @param identifiers the joined identifiers of the event types it lists
     */
    public record Registry(String file, List<String> namespaces, Set<String> identifiers) {
        /**
         * Checks the fields and copies the collections.
         *
         * @param file the file
         * @param namespaces the namespaces
         * @param identifiers the identifiers
         */
        public Registry {
            Objects.requireNonNull(file, "file");
            namespaces = List.copyOf(namespaces);
            identifiers = Set.copyOf(identifiers);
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
