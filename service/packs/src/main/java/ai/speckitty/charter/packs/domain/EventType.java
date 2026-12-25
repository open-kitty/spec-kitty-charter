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

    /**
     * Whether an {@code emit} names this entry (ADR-0051 decision 9; Operator, 25 December 2026): for the tuple form the
     * same namespace and type, for the joined form the same joined identifier. The one matching rule, applied by the
     * compose ({@link EventRegistryCompose}) and by the resolved read ({@code DefinitionScope#event}).
     *
     * @param emitNamespace the emit's namespace, for the tuple form; empty for the joined form
     * @param emitType the emit's type, or its joined identifier
     * @return {@code true} when the emit names this entry
     */
    public boolean namedBy(java.util.Optional<String> emitNamespace, String emitType) {
        return emitNamespace
                .map(ns -> ns.equals(namespace) && emitType.equals(type))
                .orElseGet(() -> emitType.equals(identifier()));
    }
}
