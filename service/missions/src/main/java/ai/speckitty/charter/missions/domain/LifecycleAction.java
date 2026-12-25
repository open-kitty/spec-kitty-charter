package ai.speckitty.charter.missions.domain;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import java.util.Objects;
import java.util.Optional;

/**
 * One action of a lifecycle transition's {@code on_transition} list (ADR-0050 decision 15, ADR-0096 decisions 1 to 3).
 * Charter declares and checks it; the executor performs it (ADR-0050 decision 2).
 */
public sealed interface LifecycleAction permits LifecycleAction.Executor, LifecycleAction.Run, LifecycleAction.Emit {

    /**
     * An action the executor provides, named by an id of the closed list (ADR-0096 decisions 3 and 4).
     *
     * @param action the action
     * @param config its configuration, as authored, when stated; a mapping
     */
    record Executor(ExecutorAction action, Optional<ConfigValue> config) implements LifecycleAction {
        /**
         * Checks the parts.
         *
         * @param action the action
         * @param config the configuration, possibly empty
         */
        public Executor {
            Objects.requireNonNull(action, "action");
            config = mapping(config, "an executor action's config is a mapping");
        }
    }

    /**
     * A pack code asset the client runs to the {@code action/1} interface (ADR-0096 decision 2).
     *
     * @param asset the asset
     * @param config the configuration passed to it, as authored, when stated; a mapping
     */
    record Run(AssetReference asset, Optional<ConfigValue> config) implements LifecycleAction {
        /**
         * Checks the parts.
         *
         * @param asset the asset
         * @param config the configuration, possibly empty
         */
        public Run {
            Objects.requireNonNull(asset, "asset");
            config = mapping(config, "a run action's config is a mapping");
        }
    }

    /**
     * An event the client sends (ADR-0051 decision 9), kept as its author wrote it.
     *
     * @param event the event type it names
     */
    record Emit(EventReference event) implements LifecycleAction {
        /**
         * Checks the part.
         *
         * @param event the event
         */
        public Emit {
            Objects.requireNonNull(event, "event");
        }
    }

    private static Optional<ConfigValue> mapping(Optional<ConfigValue> config, String refusal) {
        Objects.requireNonNull(config, "config");
        if (config.isPresent() && !(config.get() instanceof ConfigValue.Mapping)) {
            throw new IllegalArgumentException(refusal);
        }
        return config;
    }
}
