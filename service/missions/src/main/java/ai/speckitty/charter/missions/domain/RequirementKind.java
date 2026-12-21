package ai.speckitty.charter.missions.domain;

import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import ai.speckitty.charter.kernel.validation.Constraints;
import ai.speckitty.charter.kernel.validation.ModularRuleset;
import java.util.Arrays;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One kind of requirement ID a Mission of a {@link MissionType} declares in its specification (ADR-0092): its prefix,
 * the glossary term that defines it, and what coverage of its IDs means. A type that declares no kind has none, never a
 * default set.
 *
 * @param prefix the kind's prefix in an ID, one to eight upper-case letters ({@code FR}, {@code NFR}), unique within its
 *     mission type; upper case makes the uniqueness sound for a reader that matches prefixes case-insensitively
 * @param term the glossary term that defines the kind: bare ({@code term:<context-id>/<term-id>}), a term of the type's
 *     own pack, or pack-qualified ({@code <pack>::term:<context-id>/<term-id>}), a term another pack holds. It is a
 *     reference the compose judges as it judges every other (ADR-0053 decision 7), and it mints no edge: the type
 *     derives no {@code vocabulary} relationship to it (ADR-0064 decision 11, ADR-0092)
 * @param coverage what coverage of the kind's IDs means
 */
public record RequirementKind(String prefix, PackQualifiedReference term, Coverage coverage) {

    private static final Pattern PREFIX = Pattern.compile("[A-Z]{1,8}");

    private static final ModularRuleset<String> PREFIX_RULES = ModularRuleset.<String>emptyRules()
            .must(Constraints.of(
                    "A requirement kind's prefix is one to eight upper-case letters (^[A-Z]{1,8}$).",
                    prefix -> PREFIX.matcher(prefix).matches()));

    private static final ModularRuleset<PackQualifiedReference> TERM_RULES =
            ModularRuleset.<PackQualifiedReference>emptyRules()
                    .must(Constraints.of(
                            "A requirement kind's term names a term: a term:<context-id>/<term-id> URN, bare or"
                                    + " pack-qualified, each id a letter-first kebab slug of at most 64 characters.",
                            PackQualifiedReference::namesATerm));

    /**
     * Checks every component.
     *
     * @param prefix the prefix
     * @param term the defining term
     * @param coverage the coverage
     * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when the prefix is not one to eight
     *     upper-case letters, or the term does not name a term
     */
    public RequirementKind {
        PREFIX_RULES.guard(Objects.requireNonNull(prefix, "prefix"));
        TERM_RULES.guard(Objects.requireNonNull(term, "term"));
        Objects.requireNonNull(coverage, "coverage");
    }

    /** What coverage of a kind's IDs means, as the schema's {@code coverage} names it. */
    public enum Coverage {
        /** Every ID of the kind must map to planned work, or planning does not finalize. */
        GATED("gated"),
        /** The kind's coverage is reported and never blocks. */
        REPORTED("reported"),
        /** The kind is declared and citable only: its coverage is neither checked nor reported. */
        UNTRACKED("untracked");

        private final String token;

        Coverage(String token) {
            this.token = token;
        }

        /**
         * The spelling in the schema.
         *
         * @return the token, for example {@code gated}
         */
        public String token() {
            return token;
        }

        /**
         * Looks a coverage up by its schema spelling. The schema refuses any other spelling before a file is read, so
         * this guards a value built through the API.
         *
         * @param token the spelling, for example {@code reported}
         * @return the coverage
         * @throws IllegalArgumentException when no coverage has that spelling
         */
        public static Coverage ofToken(String token) {
            Objects.requireNonNull(token, "token");
            return Arrays.stream(values())
                    .filter(coverage -> coverage.token.equals(token))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("A requirement kind's coverage is gated, reported"
                            + " or untracked, not '" + token + "'."));
        }
    }
}
