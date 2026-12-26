package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import java.util.List;
import java.util.Optional;

/**
 * The port the closure rule checks a guard's {@code config_schema} and a guard entry's {@code config} through (#355,
 * ADR-0054 decision 4): compiling a JSON Schema offline is not pure domain, so the storage edge implements it and the
 * rule is given it. It also reads the config schemas the packs contract owns for built-ins.
 */
public interface ConfigSchemas {

    /**
     * Why a schema does not compile offline as a Draft 2020-12 JSON Schema.
     *
     * @param schema the schema, as a tree
     * @return the problems, each a sentence; empty when it compiles
     */
    List<String> schemaProblems(ConfigValue schema);

    /**
     * Why a value does not fit a schema that compiles.
     *
     * @param schema the schema, as a tree
     * @param value the value; empty when none is given
     * @return the problems, each naming the JSON pointer it is at; empty when it fits
     */
    List<String> valueProblems(ConfigValue schema, Optional<ConfigValue> value);

    /**
     * The config schema the packs contract publishes for a built-in ({@link BuiltinGuard#configSchemaFile()}), read
     * from the published file itself, so the check and the contract cannot drift.
     *
     * @param builtin the built-in
     * @return the schema, as a tree; empty when the built-in has no contract config schema
     */
    Optional<ConfigValue> builtinConfigSchema(BuiltinGuard builtin);

    /**
     * The schema a transition entry's {@code config} for this guard is checked against: for a built-in whose config
     * schema the packs contract owns, that one, whatever the guard declares (the load refuses a guard that declares
     * its own); otherwise the guard's own {@code config_schema} (ADR-0054, Amendment 2026-12-26).
     *
     * @param guard the guard an entry names
     * @return the schema; empty when the guard takes no config
     */
    default Optional<ConfigValue> effectiveConfigSchema(Guard guard) {
        if (guard.implementation() instanceof GuardImplementation.Builtin builtin
                && builtin.guard().configSchemaFile().isPresent()) {
            return builtinConfigSchema(builtin.guard());
        }
        return guard.configSchema();
    }
}
