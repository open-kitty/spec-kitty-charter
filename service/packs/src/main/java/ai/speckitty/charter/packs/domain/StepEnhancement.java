package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.kernel.domain.IdentifierGrammar;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.markdown.SlotId;
import ai.speckitty.charter.kernel.validation.Constraints;
import ai.speckitty.charter.kernel.validation.ModularRuleset;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * A step enhancement of a {@link Pack} (ADR-0053 decision 22, ADR-0066): an artifact of the enhancing pack that only
 * adds, here the prompt fragments it fills into named slots of the step it enhances. Its URN is
 * {@code step_enhancement:<id>}.
 *
 * <p>It names no target: the step it enhances is the target of its one {@code enhances} edge in the pack's graph
 * documents, never a field, and it carries no range, anchor, position or priority either. It may hold no entry: the
 * absent {@code prompt_fragments} shape is refused by a load rule, not by this constructor. Two enhancements are equal
 * when they have the same id.
 *
 * <p>It may also add guards to edges of the lifecycle its target step's mission type references
 * ({@link #addLifecycleGuards()}, ADR-0089 decision 6): for the whole mission type, add-only, judged when the
 * enhancement and its target are composed (decision 7); its guard references resolve in the enhancing pack's closure
 * (decision 10).
 */
public final class StepEnhancement implements CharterArtifact {

    /** The one schema version of the shape. */
    public static final String SCHEMA_VERSION = "1.0";

    private static final ModularRuleset<StepEnhancement> RULES = ModularRuleset.<StepEnhancement>emptyRules()
            .must(Constraints.of(
                    "A step enhancement identifier must match ^[a-z][a-z0-9]*(-[a-z0-9]+)*$ and be at most 64 characters.",
                    enhancement -> IdentifierGrammar.isLetterFirstSlug(enhancement.id)))
            .must(Constraints.of(
                    "A step enhancement needs the schema version " + SCHEMA_VERSION + ".",
                    enhancement -> enhancement.schemaVersion.equals(SCHEMA_VERSION)))
            .must(Constraints.of(
                    "A step enhancement's slot must match " + SlotId.GRAMMAR + ", each part at most 64 characters.",
                    enhancement -> enhancement.promptFragments.stream()
                            .allMatch(entry -> SlotId.tryParse(entry.slot()).isPresent())));

    /**
     * One prompt fragment the enhancement fills: the slot it fills and the companion that holds the text.
     *
     * @param slot the slot id, {@code <namespace>:<name>}
     * @param fragment the companion's path and body
     */
    public record Entry(String slot, PromptFragment fragment) {
        /**
         * Checks that both components are present.
         *
         * @param slot the slot id
         * @param fragment the fragment
         */
        public Entry {
            Objects.requireNonNull(slot, "slot");
            Objects.requireNonNull(fragment, "fragment");
        }

        /**
         * The companion's name, beside the enhancement file.
         *
         * @return the fragment's path
         */
        public String path() {
            return fragment.path();
        }
    }

    /**
     * Guards added to the lifecycle edges from one state to another (ADR-0089 decision 6), as authored.
     *
     * @param from the state the edges leave
     * @param to the state they enter
     * @param guards the guard entries, in authored order, at least one
     */
    public record LifecycleGuards(String from, String to, List<GuardEntry> guards) {
        /**
         * Checks the parts and copies the entries.
         *
         * @param from the source state
         * @param to the target state
         * @param guards the entries
         */
        public LifecycleGuards {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            guards = List.copyOf(guards);
            if (guards.isEmpty()) {
                throw new IllegalArgumentException("an add_lifecycle_guards entry names at least one guard");
            }
        }
    }

    /**
     * One guard entry (ADR-0054 decision 2), as authored: {@code ref} is the guard's bare id or
     * {@code <pack>::guard:<id>}.
     *
     * @param ref the guard reference as written
     * @param config the entry's configuration, when stated
     * @param blocking the blocking flag, when stated
     */
    public record GuardEntry(String ref, Optional<ConfigValue> config, Optional<Boolean> blocking) {
        /**
         * Checks the parts.
         *
         * @param ref the reference
         * @param config the configuration
         * @param blocking the blocking flag
         */
        public GuardEntry {
            Objects.requireNonNull(ref, "ref");
            Objects.requireNonNull(config, "config");
            Objects.requireNonNull(blocking, "blocking");
        }
    }

    private final String id;
    private final PackIdentifier packId;
    private final String schemaVersion;
    private final List<Entry> promptFragments;
    private final List<LifecycleGuards> addLifecycleGuards;

    /**
     * Reconstructs a step enhancement from its parts.
     *
     * @param id the enhancement's id, equal to its file stem
     * @param packId the pack that owns it
     * @param schemaVersion the schema version text, {@value #SCHEMA_VERSION}
     * @param promptFragments the fragments it fills, in authored order; possibly none
     * @param addLifecycleGuards the lifecycle guards it adds, in authored order; possibly none
     * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when an invariant is breached
     */
    public StepEnhancement(
            String id,
            PackIdentifier packId,
            String schemaVersion,
            List<Entry> promptFragments,
            List<LifecycleGuards> addLifecycleGuards) {
        this.id = Objects.requireNonNull(id, "id");
        this.packId = Objects.requireNonNull(packId, "packId");
        this.schemaVersion = Objects.requireNonNull(schemaVersion, "schemaVersion");
        this.promptFragments = List.copyOf(Objects.requireNonNull(promptFragments, "promptFragments"));
        this.addLifecycleGuards = List.copyOf(Objects.requireNonNull(addLifecycleGuards, "addLifecycleGuards"));
        RULES.guard(this);
    }

    /**
     * Reconstructs a step enhancement that adds prompt fragments only.
     *
     * @param id the enhancement's id, equal to its file stem
     * @param packId the pack that owns it
     * @param schemaVersion the schema version text, {@value #SCHEMA_VERSION}
     * @param promptFragments the fragments it fills, in authored order; possibly none
     * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when an invariant is breached
     */
    public StepEnhancement(String id, PackIdentifier packId, String schemaVersion, List<Entry> promptFragments) {
        this(id, packId, schemaVersion, promptFragments, List.of());
    }

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.STEP_ENHANCEMENT;
    }

    @Override
    public PackIdentifier packId() {
        return packId;
    }

    @Override
    public String localId() {
        return id;
    }

    @Override
    public Optional<String> schemaVersion() {
        return Optional.of(schemaVersion);
    }

    @Override
    public String label() {
        return id;
    }

    @Override
    public Optional<String> description() {
        return Optional.empty();
    }

    /**
     * The fragments the enhancement fills, in authored order.
     *
     * @return the entries, possibly none
     */
    public List<Entry> promptFragments() {
        return promptFragments;
    }

    /**
     * The guards the enhancement adds to its target mission type's work-package lifecycle (ADR-0089 decision 6).
     *
     * @return the entries, in authored order; possibly none
     */
    public List<LifecycleGuards> addLifecycleGuards() {
        return addLifecycleGuards;
    }

    /** Entity identity: equal when the id is equal, whatever the other fields hold. */
    @Override
    public boolean equals(@Nullable Object other) {
        return this == other || (other instanceof StepEnhancement that && id.equals(that.id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "StepEnhancement[" + id + " of pack " + packId.value() + "]";
    }
}
