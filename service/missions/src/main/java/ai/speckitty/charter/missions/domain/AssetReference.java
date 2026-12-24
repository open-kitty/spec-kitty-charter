package ai.speckitty.charter.missions.domain;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The code asset a {@code run} action names (ADR-0096 decision 2): {@code asset:<id>} in the lifecycle's own pack, or
 * {@code <pack>::asset:<id>} in a pack its pack depends on (ADR-0054 decision 11).
 *
 * @param pack the other pack's name, a pack id; empty for the lifecycle's own pack
 * @param id the asset's id
 */
public record AssetReference(Optional<String> pack, String id) {

    private static final Pattern SPELLING = Pattern.compile("(?:([^:]+)::)?asset:([A-Za-z0-9_/.-]++)");

    /**
     * Checks the parts.
     *
     * @param pack the other pack's name, possibly empty; a pack id
     * @param id the asset id
     * @throws IllegalArgumentException when the pack name is no pack id, or the id is blank
     */
    public AssetReference {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("an asset reference names an asset id");
        }
        pack.filter(name -> !PackQualifiedReference.isPackName(name)).ifPresent(name -> {
            throw new IllegalArgumentException(PackQualifiedReference.refusal(name));
        });
    }

    /**
     * Reads the authored spelling.
     *
     * @param text {@code asset:<id>} or {@code <pack>::asset:<id>}
     * @return the reference
     * @throws IllegalArgumentException when the text is neither spelling, or names a pack longer than a pack id
     */
    public static AssetReference parse(String text) {
        int qualifier = text.indexOf("::");
        if (qualifier > PackIdentifier.MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "run names a pack longer than " + PackIdentifier.MAX_LENGTH + " characters");
        }
        Matcher m = SPELLING.matcher(text);
        if (!m.matches()) {
            throw new IllegalArgumentException(
                    "run names '" + text + "', which is neither asset:<id> nor" + " <pack>::asset:<id>");
        }
        return new AssetReference(Optional.ofNullable(m.group(1)), m.group(2));
    }

    /**
     * Whether the reference names another pack.
     *
     * @return {@code true} for {@code <pack>::asset:<id>}
     */
    public boolean crossPack() {
        return pack.isPresent();
    }

    /**
     * The authored spelling.
     *
     * @return {@code asset:<id>} or {@code <pack>::asset:<id>}
     */
    public String spelling() {
        return pack.map(p -> p + "::").orElse("") + "asset:" + id;
    }
}
