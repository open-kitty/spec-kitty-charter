package ai.speckitty.charter.missions.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import ai.speckitty.charter.kernel.validation.ConstraintBreachException;
import ai.speckitty.charter.missions.domain.RequirementKind.Coverage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * A requirement kind (ADR-0092): its prefix is one to eight upper-case letters, its term names a term, and its coverage
 * is one of three, each refusal the twin of an accepted value.
 */
@DisplayName("Requirement kind (ADR-0092)")
class RequirementKindTest {

    private static final PackQualifiedReference TERM =
            PackQualifiedReference.parse("term:spec-kitty-core/functional-requirement");

    @Test
    @DisplayName("a kind holds its prefix, its term as written and its coverage")
    void aKindHoldsItsMembers() {
        RequirementKind kind = new RequirementKind("FR", TERM, Coverage.GATED);

        assertThat(kind.prefix()).isEqualTo("FR");
        assertThat(kind.term()).hasToString("term:spec-kitty-core/functional-requirement");
        assertThat(kind.coverage()).isEqualTo(Coverage.GATED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"C", "NFR", "ABCDEFGH"})
    @DisplayName("a prefix of one to eight upper-case letters is accepted")
    void anUpperCasePrefixIsAccepted(String prefix) {
        assertThat(new RequirementKind(prefix, TERM, Coverage.UNTRACKED).prefix())
                .isEqualTo(prefix);
    }

    @ParameterizedTest
    @ValueSource(strings = {"fr", "", "ABCDEFGHI", "F1", "Fr", "FR ", "F-R"})
    @DisplayName("a prefix that is not one to eight upper-case letters is refused")
    void aMalformedPrefixIsRefused(String prefix) {
        assertThatThrownBy(() -> new RequirementKind(prefix, TERM, Coverage.GATED))
                .isInstanceOf(ConstraintBreachException.class)
                .hasMessageContaining("prefix is one to eight upper-case letters");
    }

    @Test
    @DisplayName("a pack-qualified term is accepted and kept as written")
    void aQualifiedTermIsAccepted() {
        PackQualifiedReference qualified = PackQualifiedReference.parse("foundation::term:spec-kitty-core/constraint");

        assertThat(new RequirementKind("C", qualified, Coverage.UNTRACKED).term())
                .hasToString("foundation::term:spec-kitty-core/constraint");
    }

    @ParameterizedTest
    @ValueSource(strings = {"directive:D1", "glossary_context:spec-kitty-core", "term:spec-kitty-core", "term:g/X"})
    @DisplayName("a term that names no term is refused")
    void aTermThatNamesNoTermIsRefused(String written) {
        PackQualifiedReference term = PackQualifiedReference.parse(written);

        assertThatThrownBy(() -> new RequirementKind("FR", term, Coverage.GATED))
                .isInstanceOf(ConstraintBreachException.class)
                .hasMessageContaining("term names a term");
    }

    @Test
    @DisplayName("every member is required")
    void everyMemberIsRequired() {
        assertThatThrownBy(() -> new RequirementKind(null, TERM, Coverage.GATED))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("prefix");
        assertThatThrownBy(() -> new RequirementKind("FR", null, Coverage.GATED))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("term");
        assertThatThrownBy(() -> new RequirementKind("FR", TERM, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("coverage");
    }

    @ParameterizedTest
    @CsvSource({"gated, GATED", "reported, REPORTED", "untracked, UNTRACKED"})
    @DisplayName("each coverage token maps to its coverage and back")
    void eachCoverageTokenMapsBothWays(String token, Coverage coverage) {
        assertThat(Coverage.ofToken(token)).isEqualTo(coverage);
        assertThat(coverage.token()).isEqualTo(token);
    }

    @ParameterizedTest
    @ValueSource(strings = {"GATED", "blocking", ""})
    @DisplayName("an unknown coverage token is refused")
    void anUnknownCoverageTokenIsRefused(String token) {
        assertThatThrownBy(() -> Coverage.ofToken(token))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gated, reported or untracked")
                .hasMessageContaining("'" + token + "'");
    }
}
