package ai.speckitty.charter.activations.application;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A step enhancement in force under an activation that adds lifecycle guards to a step of a mission type (ADR-0089
 * decision 11), as the winning copy writes them: the mission-type read adds them to the work-package lifecycle's edges.
 *
 * @param packId the configured identifier of the pack that holds the winning copy
 * @param packName the name that pack's descriptor declares, which its bare references name it by
 * @param enhancement the enhancement's id
 * @param added its {@code add_lifecycle_guards}, in authored order
 */
public record EffectiveLifecycleEnhancement(String packId, String packName, String enhancement, List<Edge> added) {

    /**
     * Checks the parts and copies the entries.
     *
     * @param packId the pack
     * @param packName its name
     * @param enhancement the id
     * @param added the entries
     */
    public EffectiveLifecycleEnhancement {
        Objects.requireNonNull(packId, "packId");
        Objects.requireNonNull(packName, "packName");
        Objects.requireNonNull(enhancement, "enhancement");
        added = List.copyOf(added);
    }

    /**
     * The guards added to one edge of the lifecycle.
     *
     * @param from the edge's source state
     * @param to its target state
     * @param guards the entries, in authored order
     */
    public record Edge(String from, String to, List<Entry> guards) {

        /**
         * Checks the parts and copies the entries.
         *
         * @param from the source
         * @param to the target
         * @param guards the entries
         */
        public Edge {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            guards = List.copyOf(guards);
        }
    }

    /**
     * One guard entry, as written.
     *
     * @param ref the guard reference, {@code [<pack>::]<id>}
     * @param config its {@code config}, as authored
     * @param blocking its {@code blocking}, as authored
     */
    public record Entry(String ref, Optional<ConfigValue> config, Optional<Boolean> blocking) {

        /**
         * Checks the parts.
         *
         * @param ref the reference
         * @param config the config
         * @param blocking the blocking flag
         */
        public Entry {
            Objects.requireNonNull(ref, "ref");
            Objects.requireNonNull(config, "config");
            Objects.requireNonNull(blocking, "blocking");
        }
    }
}
