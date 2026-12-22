package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.packs.application.SchemaTwoUpgrade;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

/**
 * The identity scalars of a stored {@code pack.yaml} that fails the descriptor schema (DC-24, design §14.4): its
 * {@code pack_id}, {@code name} and {@code pack_version}, each a string as written or absent, and the
 * {@code schema_version} it declares, which only the pre-2.0 refusal's remedy text names. Nothing else is read, and
 * nothing of an earlier shape's meaning: this is no reader of an old descriptor. It reads the raw YAML mapping through
 * the readers' guards ({@link ParsedYaml}) and never through a link, so a file no reader can walk holds no identity,
 * never a crash.
 *
 * @param schemaVersion the {@code schema_version} as written; empty when absent or not a string
 * @param packId the {@code pack_id} as written; empty when absent or not a string
 * @param name the {@code name} as written; empty when absent or not a string
 * @param packVersion the {@code pack_version} as written; empty when absent or not a string
 */
record RawIdentity(
        Optional<String> schemaVersion, Optional<String> packId, Optional<String> name, Optional<String> packVersion) {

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
                scalar(root, "schema_version"),
                scalar(root, "pack_id"),
                scalar(root, "name"),
                scalar(root, "pack_version")));
    }

    /**
     * The refusal of the pack's descriptor when it predates version 2.0 ({@link SchemaTwoUpgrade#refusal}).
     *
     * @param pack the configured name of the pack
     * @param readOnly whether the pack lies in a read-only location
     * @return the refusal; empty when the file declares {@code schema_version} 2.0, so its fault is another
     */
    Optional<CharterRefusal> preSchemaTwoRefusal(String pack, boolean readOnly) {
        return beforeSchemaTwo()
                ? Optional.of(SchemaTwoUpgrade.refusal(pack, schemaVersion, packId, name, readOnly))
                : Optional.empty();
    }

    /**
     * Whether the file declares another {@code schema_version} than the one this service reads, or none: a descriptor
     * from before ADR-0095, which only its 2.0 release replaces.
     *
     * @return {@code true} for a pre-2.0 descriptor
     */
    boolean beforeSchemaTwo() {
        return !schemaVersion.filter(PackDescriptor.SCHEMA_VERSION::equals).isPresent();
    }

    private static Optional<String> scalar(Map<?, ?> root, String key) {
        return root.get(key) instanceof String value ? Optional.of(value) : Optional.empty();
    }
}
