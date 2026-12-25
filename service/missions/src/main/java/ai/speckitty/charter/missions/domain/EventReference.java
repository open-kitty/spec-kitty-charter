package ai.speckitty.charter.missions.domain;

import java.util.Objects;
import java.util.Optional;

/**
 * The event type an {@code emit} action names (ADR-0051 decision 9), kept in the form its author wrote: the tuple
 * {@code {namespace, type}}, or the joined identifier {@code namespace + "." + type}, which only the registries in force
 * can split (Operator, 25 December 2026). Resolution, against the registries of the lifecycle's pack's closure, is the
 * composition's; the resolved definition serves the tuple of the entry it resolves to.
 *
 * @param namespace the namespace, for the tuple form; empty for the joined form
 * @param type the type, for the tuple form; the joined identifier, for the joined form
 */
public record EventReference(Optional<String> namespace, String type) {

    /**
     * Checks the parts.
     *
     * @param namespace the namespace, possibly empty
     * @param type the type or the joined identifier
     */
    public EventReference {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(type, "type");
    }

    /**
     * A reference written as the tuple.
     *
     * @param namespace the namespace
     * @param type the type
     * @return the reference
     */
    public static EventReference of(String namespace, String type) {
        return new EventReference(Optional.of(namespace), type);
    }

    /**
     * A reference written as the joined identifier.
     *
     * @param identifier the joined identifier
     * @return the reference
     */
    public static EventReference joined(String identifier) {
        return new EventReference(Optional.empty(), identifier);
    }

    /**
     * The joined identifier the reference names, in either form.
     *
     * @return {@code namespace + "." + type}, or the joined identifier as written
     */
    public String identifier() {
        return namespace.map(ns -> ns + "." + type).orElse(type);
    }

    /**
     * Whether an entry of a registry is the one this reference names: for the tuple, the same namespace and type; for
     * the joined form, the same joined identifier.
     *
     * @param entryNamespace the entry's namespace
     * @param entryType the entry's type
     * @return {@code true} when it matches
     */
    public boolean matches(String entryNamespace, String entryType) {
        return namespace
                .map(ns -> ns.equals(entryNamespace) && type.equals(entryType))
                .orElseGet(() -> type.equals(entryNamespace + "." + entryType));
    }
}
