package ai.speckitty.charter.packs.domain;

import java.util.Objects;

/**
 * One event type a registry lists (ADR-0051 decision 2): its namespace, its type and its human label. Its full
 * identifier is derived, never stored (decision 3).
 *
 * @param namespace the reverse-DNS namespace, for example {@code com.acme}
 * @param type the local name with its version, for example {@code review.requested.v1}
 * @param name the human label
 */
public record EventType(String namespace, String type, String name) {

    /**
     * Checks the parts.
     *
     * @param namespace the namespace
     * @param type the type
     * @param name the label
     */
    public EventType {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(name, "name");
    }

    /**
     * The full identifier, {@code namespace + "." + type} (ADR-0051 decision 3).
     *
     * @return the joined identifier
     */
    public String identifier() {
        return namespace + "." + type;
    }
}
