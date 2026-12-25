package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.validation.Constraints;
import ai.speckitty.charter.kernel.validation.ModularRuleset;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * An event registry (ADR-0051): a thin, provider-neutral list of event types, which a lifecycle's {@code emit} actions
 * resolve against. It holds no data schema, envelope, payload rule or transport. It is not activatable: it is in force
 * with its pack (decision 5), and it is not a CRG node (ADR-0053 decision 28). Within one registry the joined
 * identifiers are unique (decision 7); whether two registries of a compose overlap is the composition's question.
 */
public final class EventRegistry implements CharterArtifact {

    private static final ModularRuleset<EventRegistry> RULES = ModularRuleset.<EventRegistry>emptyRules()
            .must(Constraints.notBlank()
                    .described("An event registry needs a title that is not blank.")
                    .on(registry -> registry.title))
            .must(Constraints.notBlank()
                    .described("An event registry needs a schema version that is not blank.")
                    .on(registry -> registry.schemaVersion))
            .must(Constraints.of("An event registry lists at least one event type.", r -> !r.entries.isEmpty()))
            .must(Constraints.of(
                    "An event registry lists each event type once: no two entries join to the same identifier"
                            + " (ADR-0051 decision 7).",
                    EventRegistry::identifiersAreUnique));

    private final EventRegistryIdentifier id;
    private final PackIdentifier packId;
    private final String schemaVersion;
    private final String title;
    private final Optional<String> description;
    private final List<EventType> entries;

    /**
     * Reconstructs a registry from its parts.
     *
     * @param id the registry's identity
     * @param packId the pack that owns it
     * @param schemaVersion the schema version text
     * @param title the title
     * @param description the description, when stated
     * @param entries the event types, in authored order
     * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when a rule above is broken
     */
    public EventRegistry(
            EventRegistryIdentifier id,
            PackIdentifier packId,
            String schemaVersion,
            String title,
            Optional<String> description,
            List<EventType> entries) {
        this.id = Objects.requireNonNull(id, "id");
        this.packId = Objects.requireNonNull(packId, "packId");
        this.schemaVersion = Objects.requireNonNull(schemaVersion, "schemaVersion");
        this.title = Objects.requireNonNull(title, "title");
        this.description = Objects.requireNonNull(description, "description");
        this.entries = List.copyOf(entries);
        RULES.guard(this);
    }

    private static boolean identifiersAreUnique(EventRegistry registry) {
        Set<String> seen = new HashSet<>();
        return registry.entries.stream().allMatch(entry -> seen.add(entry.identifier()));
    }

    /**
     * The registry's identity.
     *
     * @return the identifier
     */
    public EventRegistryIdentifier id() {
        return id;
    }

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.EVENT_REGISTRY;
    }

    @Override
    public PackIdentifier packId() {
        return packId;
    }

    @Override
    public String localId() {
        return id.value();
    }

    @Override
    public Optional<String> schemaVersion() {
        return Optional.of(schemaVersion);
    }

    @Override
    public String label() {
        return title;
    }

    @Override
    public Optional<String> description() {
        return description;
    }

    /**
     * The title.
     *
     * @return the title
     */
    public String title() {
        return title;
    }

    /**
     * The event types, in authored order.
     *
     * @return the entries
     */
    public List<EventType> entries() {
        return entries;
    }

    /**
     * The namespaces the registry claims, in authored order (ADR-0051 decision 6).
     *
     * @return the namespaces, each once
     */
    public Set<String> namespaces() {
        Set<String> namespaces = new LinkedHashSet<>();
        entries.forEach(entry -> namespaces.add(entry.namespace()));
        return namespaces;
    }

    /** Entity identity: equal when the identifier is equal, whatever the other fields hold. */
    @Override
    public boolean equals(@Nullable Object other) {
        return this == other || (other instanceof EventRegistry that && id.equals(that.id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "EventRegistry[" + id.value() + " of pack " + packId.value() + "]";
    }
}
