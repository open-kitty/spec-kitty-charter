package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.application.SchemaTwoUpgrade;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The identity scalars of a stored {@code pack.yaml} that fails the descriptor schema (DC-24, design §14.4): its
 * {@code pack_id}, {@code name} and {@code pack_version}, each a string as written or absent, and the
 * {@code schema_version} it declares, which only the pre-2.0 refusal's remedy text names. Nothing else is read, and
 * nothing of an earlier shape's meaning: this is no reader of an old descriptor. It reads the raw YAML mapping through
 * the readers' guards ({@link ParsedYaml}) and never through a link, so a file no reader can walk holds no identity,
 * never a crash.
 *
 * @param schemaVersion the {@code schema_version}: the string as written, or the number equal to 2 as the loader reads
 *     it ({@code 2}, or a float as the {@link java.math.BigDecimal} of its text, so {@code 2.00} keeps its digits but
 *     {@code 2e0} does not); empty when absent or any other value
 * @param declared how the file declares its {@code schema_version}
 * @param packId the {@code pack_id} as written; empty when absent or not a string
 * @param name the {@code name} as written; empty when absent or not a string
 * @param packVersion the {@code pack_version} as written; empty when absent or not a string
 */
record RawIdentity(
        Optional<String> schemaVersion,
        Declared declared,
        Optional<String> packId,
        Optional<String> name,
        Optional<String> packVersion) {

    /** How a {@code pack.yaml} declares its {@code schema_version}. */
    enum Declared {
        /** It declares none. */
        ABSENT,
        /** As a string, {@link #schemaVersion}. */
        STRING,
        /** As the YAML number 2.0 (or 2), unquoted, where the schema reads the string {@code "2.0"}. */
        UNQUOTED_TWO,
        /** As any other value. */
        OTHER
    }

    /** A version below 2.0 as an earlier descriptor wrote it: {@code 1}, {@code 1.0}, {@code 1.2} and the like. */
    private static final Pattern BELOW_TWO = Pattern.compile("[01](?:\\.[0-9]++)*+");

    /**
     * Reads the scalars of the {@code pack.yaml} in a pack directory.
     *
     * @param directory the pack's directory
     * @return the scalars; empty when there is no file a reader can walk to a mapping
     */
    static Optional<RawIdentity> of(Path directory) {
        Path packYaml = directory.resolve(PackFileSet.PACK_YAML);
        if (!Files.isRegularFile(packYaml, LinkOption.NOFOLLOW_LINKS)) {
            return Optional.empty();
        }
        try {
            return ofText(PackFileSet.noFollowText(packYaml));
        } catch (IOException | RuntimeException unreadable) {
            return Optional.empty();
        }
    }

    /**
     * Reads the scalars of a {@code pack.yaml} text.
     *
     * @param text the file's text
     * @return the scalars; empty when the text is no mapping a reader can walk
     */
    static Optional<RawIdentity> ofText(String text) {
        Object document = ParsedYaml.documentOrNull(text);
        if (!(document instanceof Map<?, ?> root)) {
            return Optional.empty();
        }
        return Optional.of(new RawIdentity(
                schemaVersionRead(root),
                declared(root),
                scalar(root, "pack_id"),
                scalar(root, "name"),
                scalar(root, "pack_version")));
    }

    /**
     * The refusal of the pack's descriptor when it predates version 2.0 ({@link SchemaTwoUpgrade#refusal}), or when it
     * declares 2.0 as a YAML number rather than the string the schema requires, whose remedy is to quote it.
     *
     * @param pack the configured name of the pack
     * @param readOnly whether the pack lies in a read-only location
     * @return the refusal; empty when the file declares {@code schema_version} 2.0 or a later version, so its fault is
     *     another, which the schema names
     */
    Optional<CharterRefusal> preSchemaTwoRefusal(String pack, boolean readOnly) {
        if (declared == Declared.UNQUOTED_TWO) {
            String quoted = "schema_version: \"" + PackDescriptor.SCHEMA_VERSION + "\"";
            return Optional.of(new CharterRefusal(
                    RefusalCode.PACK_UNREADABLE,
                    "pack.yaml of " + pack + " declares schema_version as the number "
                            + schemaVersion.orElse("2.0") + "; the schema reads the string \""
                            + PackDescriptor.SCHEMA_VERSION + "\": "
                            + (readOnly
                                    ? "the pack lies in a read-only location: re-provision the location with the"
                                            + " pack's descriptor declaring " + quoted + ", outside the service"
                                    : "quote it, as " + quoted)
                            + " (ADR-0095)."));
        }
        return beforeSchemaTwo()
                ? Optional.of(SchemaTwoUpgrade.refusal(pack, schemaVersion, packId, name, readOnly))
                : Optional.empty();
    }

    /**
     * Whether the file declares no {@code schema_version}, or a version below 2.0 as a string ({@code "1.0"},
     * {@code "1.2"}): a descriptor from before ADR-0095, which only its 2.0 release replaces. A later version, or a
     * value that is no version, is not excused as pre-2.0: the schema refuses it like any other fault.
     *
     * @return {@code true} for a pre-2.0 descriptor
     */
    boolean beforeSchemaTwo() {
        return switch (declared) {
            case ABSENT -> true;
            case STRING -> schemaVersion.filter(BELOW_TWO.asMatchPredicate()).isPresent();
            case UNQUOTED_TWO, OTHER -> false;
        };
    }

    private static Declared declared(Map<?, ?> root) {
        if (!root.containsKey("schema_version")) {
            return Declared.ABSENT;
        }
        return switch (root.get("schema_version")) {
            case String ignored -> Declared.STRING;
            case Number number when number.doubleValue() == 2.0 -> Declared.UNQUOTED_TWO;
            case null, default -> Declared.OTHER;
        };
    }

    private static Optional<String> schemaVersionRead(Map<?, ?> root) {
        return root.get("schema_version") instanceof Number number && number.doubleValue() == 2.0
                ? Optional.of(String.valueOf(number))
                : scalar(root, "schema_version");
    }

    private static Optional<String> scalar(Map<?, ?> root, String key) {
        return root.get(key) instanceof String value ? Optional.of(value) : Optional.empty();
    }
}
