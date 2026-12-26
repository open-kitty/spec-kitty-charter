package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.packs.domain.BuiltinGuard;
import ai.speckitty.charter.packs.domain.ConfigSchemas;
import com.networknt.schema.Error;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaLocation;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SchemaRegistryConfig;
import com.networknt.schema.dialect.Dialect;
import com.networknt.schema.dialect.Dialects;
import com.networknt.schema.keyword.DisallowUnknownKeywordFactory;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The JSON Schemas a pack file embeds, which the bundled set cannot know in advance: a guard's {@code config_schema},
 * and the transition entries' {@code config} it checks (ADR-0054 decision 4, ADR-0042 S4 as amended).
 *
 * <p>An embedded schema is checked against the Draft 2020-12 metaschema, then compiled with the same strict dialect as
 * the bundled schemas (an unknown keyword is refused) in a registry of its own whose loader allows exactly the Draft
 * 2020-12 metaschema and vocabulary IRIs, and with its patterns run by re2j in linear time (a pattern re2j cannot
 * compile refuses the schema): a reference keyword ({@code $ref}, {@code $dynamicRef}, an anchor) anywhere in the schema refuses it instead. Problems are short
 * facts ({@code <keyword> at <location>}); the validator's localized message text is never read.
 */
final class EmbeddedSchemas {

    /** The closure rule's port (#355): {@link #schemaProblems} and {@link #valueProblems}, as the rule is given them. */
    static final ConfigSchemas PORT = new ConfigSchemas() {
        @Override
        public List<String> schemaProblems(ConfigValue schema) {
            return EmbeddedSchemas.schemaProblems(schema);
        }

        @Override
        public List<String> valueProblems(ConfigValue schema, Optional<ConfigValue> value) {
            return EmbeddedSchemas.valueProblems(schema, value);
        }

        @Override
        public Optional<ConfigValue> builtinConfigSchema(BuiltinGuard builtin) {
            return EmbeddedSchemas.builtinConfigSchema(builtin);
        }
    };

    /** Where the service bundles the packs contract's built-in config schemas ({@code service/packs/build.gradle.kts}). */
    static final String BUILTIN_SCHEMA_DIR = "packs/interfaces/";

    private static final Map<BuiltinGuard, Optional<ConfigValue>> BUILTIN_SCHEMAS = new ConcurrentHashMap<>();

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private static final String DRAFT_2020_12 = "https://json-schema.org/draft/2020-12/schema";
    private static final String METASCHEMA_BASE = "https://json-schema.org/draft/2020-12/";

    /** The Draft 2020-12 metaschema and its vocabularies: the only IRIs an embedded schema may reach. */
    private static final java.util.Set<String> METASCHEMA_IRIS = java.util.Set.of(
            DRAFT_2020_12,
            METASCHEMA_BASE + "meta/core",
            METASCHEMA_BASE + "meta/applicator",
            METASCHEMA_BASE + "meta/unevaluated",
            METASCHEMA_BASE + "meta/validation",
            METASCHEMA_BASE + "meta/meta-data",
            METASCHEMA_BASE + "meta/format-annotation",
            METASCHEMA_BASE + "meta/content");

    /** The keywords that point at another schema; an embedded config schema is self-contained and may use none. */
    private static final java.util.Set<String> REFERENCE_KEYWORDS =
            java.util.Set.of("$ref", "$dynamicRef", "$dynamicAnchor", "$recursiveRef", "$recursiveAnchor", "$anchor");

    private static final SchemaRegistry REGISTRY = SchemaRegistry.withDefaultDialect(
            Dialect.builder(Dialects.getDraft202012())
                    .unknownKeywordFactory(DisallowUnknownKeywordFactory.getInstance())
                    .build(),
            builder -> builder.schemaLoader(loader -> loader.allow(iri -> METASCHEMA_IRIS.contains(iri.toString())))
                    .schemaRegistryConfig(SchemaRegistryConfig.builder()
                            .regularExpressionFactory(Re2jRegularExpressionFactory.INSTANCE)
                            .build()));

    private static final Schema METASCHEMA = REGISTRY.getSchema(SchemaLocation.of(DRAFT_2020_12));

    private EmbeddedSchemas() {}

    /**
     * Why an embedded schema is not a usable Draft 2020-12 schema.
     *
     * @param schema the embedded schema, as authored
     * @return the problems; empty when it is one
     */
    static List<String> schemaProblems(ConfigValue schema) {
        JsonNode node = PackSchemas.toTree(schema.toParsed());
        JsonNode declared = node.get("$schema");
        if (declared != null && !(declared.isString() && declared.asString().equals(DRAFT_2020_12))) {
            return List.of("$schema is not " + DRAFT_2020_12);
        }
        List<String> problems = describe(METASCHEMA.validate(node));
        if (!problems.isEmpty()) {
            return problems;
        }
        List<String> references = new ArrayList<>();
        referenceKeywords(node, "", references);
        if (!references.isEmpty()) {
            return references;
        }
        try {
            Schema compiled = REGISTRY.getSchema(node);
            compiled.initializeValidators();
            // A schema that compiles may still fail when it is evaluated (a $dynamicRef, a $ref resolved lazily):
            // evaluating it once against an empty mapping surfaces that here, not on the first entry that uses it.
            compiled.validate(PackSchemas.toTree(java.util.Map.of()));
            return List.of();
        } catch (RuntimeException refused) {
            return List.of("it does not compile offline (an unknown keyword, or a pattern RE2 cannot run): "
                    + refused.getClass().getSimpleName() + ": " + refused.getMessage());
        }
    }

    /**
     * Collects every reference keyword anywhere in the schema tree. An embedded config schema has no use for them, and a
     * self-referencing one ({@code $ref: '#'}, a {@code $defs} cycle) overflows the stack when it is evaluated, which no
     * probe against an empty mapping can be trusted to reach. It deliberately also refuses a key literally named
     * {@code $ref} inside {@code properties}, {@code const}, {@code enum}, {@code default} or {@code examples}: that fails
     * closed.
     */
    private static void referenceKeywords(JsonNode node, String at, List<String> found) {
        if (node.isObject()) {
            for (var field : node.properties()) {
                String where = at + "/" + field.getKey();
                if (REFERENCE_KEYWORDS.contains(field.getKey())) {
                    found.add("a reference keyword is not allowed in an embedded schema: " + field.getKey() + " at "
                            + where);
                }
                referenceKeywords(field.getValue(), where, found);
            }
        } else if (node.isArray()) {
            for (int i = 0; i < node.size(); i++) {
                referenceKeywords(node.get(i), at + "/" + i, found);
            }
        }
    }

    /**
     * The config schema the packs contract publishes for a built-in, read once from the bundled copy of the published
     * file.
     *
     * @param builtin the built-in
     * @return the schema; empty when the built-in has none
     * @throws IllegalStateException when the built-in names a file the service does not bundle
     */
    static Optional<ConfigValue> builtinConfigSchema(BuiltinGuard builtin) {
        return BUILTIN_SCHEMAS.computeIfAbsent(
                builtin,
                b -> b.configSchemaFile().map(file -> {
                    String resource = BUILTIN_SCHEMA_DIR + file;
                    try (InputStream in = EmbeddedSchemas.class.getClassLoader().getResourceAsStream(resource)) {
                        if (in == null) {
                            throw new IllegalStateException(file + " is missing from the classpath at " + resource);
                        }
                        return ConfigValue.of(MAPPER.readValue(in, Object.class));
                    } catch (IOException | JacksonException unreadable) {
                        throw new IllegalStateException(file + " cannot be read from the classpath", unreadable);
                    }
                }));
    }

    /**
     * Why a value does not fit an embedded schema.
     *
     * @param schema the embedded schema; it has no {@linkplain #schemaProblems problems}
     * @param value the value, as authored; an absent value is checked as an empty mapping
     * @return the problems; empty when the value fits
     */
    static List<String> valueProblems(ConfigValue schema, Optional<ConfigValue> value) {
        Optional<Schema> compiled = compile(PackSchemas.toTree(schema.toParsed()));
        if (compiled.isEmpty()) {
            return List.of("its schema does not compile offline");
        }
        Object instance = value.map(ConfigValue::toParsed).orElse(java.util.Map.of());
        try {
            return describe(compiled.get().validate(PackSchemas.toTree(instance)));
        } catch (RuntimeException unresolvable) {
            return List.of("its schema cannot be evaluated offline");
        }
    }

    private static Optional<Schema> compile(JsonNode node) {
        try {
            Schema schema = REGISTRY.getSchema(node);
            schema.initializeValidators();
            return Optional.of(schema);
        } catch (RuntimeException refused) {
            return Optional.empty();
        }
    }

    private static List<String> describe(List<Error> errors) {
        List<String> out = new ArrayList<>(errors.size());
        for (Error error : errors) {
            String at = error.getInstanceLocation().toString();
            out.add(error.getKeyword() + " at " + (at.isEmpty() ? "/" : at));
        }
        return out;
    }
}
