package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * What a guard entry's checks need of the guard it names: the schema its {@code config} is checked against, and the
 * built-in whose config schema the packs contract owns, when it is one (ADR-0054, Amendment 2026-12-26). The load and
 * the composition judge an entry by the same facts, in the same words.
 *
 * @param configSchema the schema an entry's config is checked against, empty when the guard takes no config
 * @param contractBuiltin the built-in whose contract config schema that is, when the guard is implemented by one
 */
public record GuardFacts(Optional<ConfigValue> configSchema, Optional<BuiltinGuard> contractBuiltin) {

    /**
     * The event a transition that names none is taken on (ADR-0050 decision 8). The missions slice's
     * {@code StepTransition.NEXT} is the same word; this slice's domain may not depend on that one
     * (HexagonalArchitectureTest), so it is spelled here as well.
     */
    public static final String NEXT = "next";

    /**
     * Checks the fields.
     *
     * @param configSchema the schema
     * @param contractBuiltin the built-in
     */
    public GuardFacts {
        Objects.requireNonNull(configSchema, "configSchema");
        Objects.requireNonNull(contractBuiltin, "contractBuiltin");
    }

    /**
     * The facts of a guard.
     *
     * @param guard the guard
     * @param schemas the port that reads a built-in's contract config schema
     * @return the facts
     */
    public static GuardFacts of(Guard guard, ConfigSchemas schemas) {
        Optional<BuiltinGuard> builtin = guard.implementation() instanceof GuardImplementation.Builtin b
                        && b.guard().configSchemaFile().isPresent()
                ? Optional.of(b.guard())
                : Optional.empty();
        return new GuardFacts(schemas.effectiveConfigSchema(guard), builtin);
    }

    /**
     * What the entry's config is checked against, worded for a refusal.
     *
     * @return {@code its config_schema}, or {@code the packs contract's config schema for builtin:<id>}
     */
    public String schemaWording() {
        return contractBuiltin
                .map(builtin -> "the packs contract's config schema for builtin:" + builtin.id())
                .orElse("its config_schema");
    }

    /**
     * The first event the entry's config names that the guarded subject never takes, worded for a refusal. An event a
     * misspelled name drops would silently shrink the set it belongs to (an implementer missed lets a hand-off pass), so
     * the config may name only events the subject takes, {@value #NEXT} always among them.
     *
     * @param config the entry's config, as authored
     * @param subjectEvents the events the guarded subject's transitions take, with the default applied
     * @param subject the subject, worded, for example {@code lifecycle 'work-package'}
     * @return the problem; empty when every named event is one the subject takes, or the guard's config names none
     */
    public Optional<String> unknownEvent(Optional<ConfigValue> config, Set<String> subjectEvents, String subject) {
        if (contractBuiltin.isEmpty() || config.isEmpty() || !(config.get().toParsed() instanceof Map<?, ?> fields)) {
            return Optional.empty();
        }
        for (String key : contractBuiltin.get().configEventKeys()) {
            if (fields.get(key) instanceof List<?> names) {
                for (Object name : names) {
                    if (name instanceof String event && !event.equals(NEXT) && !subjectEvents.contains(event)) {
                        return Optional.of("its config names the event '" + event + "' in " + key + ", which " + subject
                                + " never takes (a transition that names no event is taken on next)");
                    }
                }
            }
        }
        return Optional.empty();
    }
}
