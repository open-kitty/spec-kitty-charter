package ai.speckitty.charter.missions.domain;

import ai.speckitty.charter.kernel.domain.IdentifierGrammar;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The lifecycle a mission type's {@code work_package_lifecycle} names (ADR-0089 decision 1): its bare id in the same
 * pack, or {@code <pack>::lifecycle:<id>} in another pack, resolved through the referring pack's dependency closure
 * (ADR-0089 decision 10, ADR-0053 decision 7).
 *
 * @param pack the other pack's name, a pack id; empty for the mission type's own pack
 * @param id the lifecycle's id
 */
public record LifecycleReference(Optional<String> pack, String id) {

    private static final String SEPARATOR = "::lifecycle:";

    /**
     * The longest spelling {@link #parse(String)} matches: a pack id ({@value PackIdentifier#MAX_LENGTH}), the separator
     * and a lifecycle id, the {@code maxLength} of the mission-type schema's lifecycle reference.
     */
    static final int MAX_SPELLING_LENGTH =
            PackIdentifier.MAX_LENGTH + SEPARATOR.length() + IdentifierGrammar.MAX_SLUG_LENGTH;

    private static final Pattern SPELLING =
            Pattern.compile("(?:(" + IdentifierGrammar.SLUG + ")" + SEPARATOR + ")?(" + IdentifierGrammar.SLUG + ")");

    /**
     * Checks the parts.
     *
     * @param pack the other pack's name, possibly empty; a pack id
     * @param id the lifecycle id
     * @throws IllegalArgumentException when the id is no lifecycle id, or the pack name is no pack id
     */
    public LifecycleReference {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(id, "id");
        if (!IdentifierGrammar.isSlug(id)) {
            throw new IllegalArgumentException("a lifecycle reference's id is a slug of at most "
                    + IdentifierGrammar.MAX_SLUG_LENGTH + " characters");
        }
        pack.filter(name -> !PackQualifiedReference.isPackName(name)).ifPresent(name -> {
            throw new IllegalArgumentException(PackQualifiedReference.refusal(name));
        });
    }

    /**
     * Reads the authored spelling.
     *
     * @param text a bare lifecycle id or {@code <pack>::lifecycle:<id>}
     * @return the reference
     * @throws IllegalArgumentException when the text is neither spelling
     */
    public static LifecycleReference parse(String text) {
        if (text.length() > MAX_SPELLING_LENGTH) {
            throw new IllegalArgumentException(
                    "a lifecycle reference is not longer than " + MAX_SPELLING_LENGTH + " characters");
        }
        int qualifier = text.indexOf("::");
        if (qualifier >= 0 && !PackQualifiedReference.isPackName(text.substring(0, qualifier))) {
            throw new IllegalArgumentException(PackQualifiedReference.refusal(text.substring(0, qualifier)));
        }
        Matcher m = SPELLING.matcher(text);
        if (!m.matches()) {
            throw new IllegalArgumentException(
                    "lifecycle reference '" + text + "' is neither <id> nor <pack>::lifecycle:<id>");
        }
        return new LifecycleReference(Optional.ofNullable(m.group(1)), m.group(2));
    }

    /**
     * Whether the lifecycle is in another pack.
     *
     * @return {@code true} for {@code <pack>::lifecycle:<id>}
     */
    public boolean crossPack() {
        return pack.isPresent();
    }

    /**
     * The authored spelling, the inverse of {@link #parse(String)}.
     *
     * @return the bare id, or {@code <pack>::lifecycle:<id>}
     */
    public String spelling() {
        return pack.map(p -> p + SEPARATOR + id).orElse(id);
    }
}
