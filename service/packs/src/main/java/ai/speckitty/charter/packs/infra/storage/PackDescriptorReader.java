package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackOverride;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.Pep440Range;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import ai.speckitty.charter.packs.domain.PackContents.SchemaViolation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Reads {@code pack.yaml} as facts, through the bundled {@code pack-descriptor} schema. A file that is not YAML or
 * breaks the schema is {@link FileRead.Unreadable}; any other is a {@link PackDescriptor} of what the file states,
 * with nothing defaulted: the {@code pack_level} label is as written or empty and {@code requires_core} is the raw
 * text. The schema is closed, so a key it does not declare, a retired field included, makes the file unreadable
 * (ADR-0036 decision 3), and it admits only {@code schema_version} {@value PackDescriptor#SCHEMA_VERSION}, so an
 * earlier descriptor is unreadable too: there is no reader of an earlier shape (ADR-0095). Beside the schema, the
 * reader refuses what the schema cannot say: an override's {@code version} that is no PEP 440 version (DC-9), and an
 * override that repeats another ({@link PackDescriptor#repeatedOverride}). The rules decide what any of it means.
 */
final class PackDescriptorReader {

    private static final String FILE = "pack.yaml";
    private static final String KIND = "pack-descriptor";

    private PackDescriptorReader() {}

    static FileRead<PackDescriptor> read(String text) {
        ParsedYaml parsed = ParsedYaml.parse(text, FILE);
        if (parsed.failure() != null) {
            return new FileRead.Unreadable<>(FILE, parsed.failure(), List.of());
        }
        Object document = parsed.document();
        List<SchemaViolation> violations = PackSchemas.bundled().validate(KIND, FILE, document);
        if (!violations.isEmpty()) {
            return new FileRead.Unreadable<>(FILE, null, violations);
        }
        if (!(document instanceof Map<?, ?> root)) {
            throw new IllegalStateException("a pack descriptor passed the schema but is no mapping");
        }
        List<PackOverride> overrides = overrides(root);
        Optional<SchemaViolation> badVersion = malformedVersion(overrides);
        if (badVersion.isPresent()) {
            return new FileRead.Unreadable<>(FILE, null, List.of(badVersion.get()));
        }
        Optional<String> repeated = PackDescriptor.repeatedOverride(overrides);
        if (repeated.isPresent()) {
            // The schema's uniqueItems cannot say "one entry per (artifact, replaces)": two entries that differ only
            // in their version are not identical items. The descriptor owns that rule; the reader refuses the
            // repeating entry as that keyword would.
            return new FileRead.Unreadable<>(
                    FILE,
                    null,
                    List.of(new SchemaViolation(
                            FILE,
                            List.of("overrides"),
                            "uniqueItems",
                            Optional.empty(),
                            Optional.of("overrides " + repeated.get()),
                            Map.of())));
        }
        return new FileRead.Read<>(
                FILE,
                new PackDescriptor(
                        required(root, "pack_id"),
                        required(root, "pack_version"),
                        optional(root, "parent_pack"),
                        required(root, "name"),
                        optional(root, "pack_level"),
                        optional(root, "requires_core"),
                        new PackPaths(optional(root, "pack_drg"), optional(root, "mutability_policy")),
                        dependencies(root),
                        overrides,
                        required(root, "schema_version"),
                        optional(root, "fallback_profile")));
    }

    /** The declared dependencies; the schema has already closed every entry. */
    private static List<PackDependency> dependencies(Map<?, ?> root) {
        @Nullable Object raw = root.get("depends_on");
        if (!(raw instanceof List<?> items)) {
            return List.of();
        }
        List<PackDependency> declared = new ArrayList<>(items.size());
        for (Object item : items) {
            if (!(item instanceof Map<?, ?> entry)) {
                throw new IllegalStateException("a depends_on entry passed the schema but is no mapping");
            }
            declared.add(new PackDependency(required(entry, "pack_id"), required(entry, "range")));
        }
        return List.copyOf(declared);
    }

    /** The declared overrides, in file order; the schema has already closed every entry to one of its three forms. */
    private static List<PackOverride> overrides(Map<?, ?> root) {
        @Nullable Object raw = root.get("overrides");
        if (!(raw instanceof List<?> items)) {
            return List.of();
        }
        List<PackOverride> declared = new ArrayList<>(items.size());
        for (Object item : items) {
            if (!(item instanceof Map<?, ?> entry)) {
                throw new IllegalStateException("an overrides entry passed the schema but is no mapping");
            }
            String version = required(entry, "version");
            if (entry.containsKey("preset")) {
                declared.add(new PackOverride.PresetReplacement(
                        required(entry, "preset"), required(entry, "replaces"), version));
            } else if (entry.containsKey("replaces")) {
                declared.add(new PackOverride.Replacement(
                        required(entry, "artifact"), required(entry, "replaces"), version));
            } else {
                declared.add(new PackOverride.Settlement(
                        required(entry, "artifact"), required(entry, "member"), version));
            }
        }
        return List.copyOf(declared);
    }

    /**
     * The first override whose {@code version} is no PEP 440 version (DC-9: its form only), as the violation at that
     * entry's {@code version}.
     */
    private static Optional<SchemaViolation> malformedVersion(List<PackOverride> overrides) {
        for (int i = 0; i < overrides.size(); i++) {
            String version = overrides.get(i).version();
            if (!Pep440Range.isVersion(version)) {
                return Optional.of(new SchemaViolation(
                        FILE,
                        List.of("overrides", String.valueOf(i), "version"),
                        "const",
                        Optional.of("version"),
                        Optional.of(version),
                        Map.of(Wording.REASON, "overrides/" + i + "/version '" + version + "' is no PEP 440 version")));
            }
        }
        return Optional.empty();
    }

    /** A string the schema has already required; anything else means the reader and the schema have drifted apart. */
    private static String required(Map<?, ?> root, String key) {
        return optional(root, key)
                .orElseThrow(() -> new IllegalStateException("'" + key + "' passed the schema but is not a string"));
    }

    private static Optional<String> optional(Map<?, ?> root, String key) {
        @Nullable Object value = root.get(key);
        return value instanceof String s ? Optional.of(s) : Optional.empty();
    }
}
