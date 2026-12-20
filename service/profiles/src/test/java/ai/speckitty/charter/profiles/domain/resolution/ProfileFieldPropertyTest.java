package ai.speckitty.charter.profiles.domain.resolution;

import static ai.speckitty.charter.profiles.domain.resolution.Profiles.everyField;
import static ai.speckitty.charter.profiles.domain.resolution.Profiles.minimal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.profiles.domain.AgentProfile;
import ai.speckitty.charter.profiles.domain.Collaboration;
import ai.speckitty.charter.profiles.domain.SpecializationContext;
import ai.speckitty.charter.profiles.domain.resolution.ProfileEnhancementMerge.Enhancer;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every row of the profile field table keeps the folds' guarantees (ADR-0078 decisions 5 to 7): along
 * {@code specializes_from} a non-identity field the descendant leaves absent is inherited and an identity field never
 * is, and an enhancer whose replacement of a non-identity field loses base content is refused naming that field. The
 * oracle is the profile's own accessor named by the row, never the row's shape, so a row whose shape or copy is wrong
 * fails here.
 */
class ProfileFieldPropertyTest {

    private static final String PACK = "org-base";

    /** Declares every field, each with a value of its own. */
    private static final AgentProfile PARENT = everyField("implementer-ivan", PACK, "p", "1.0");

    /** Declares every field with a value that differs from {@link #PARENT}'s in each. */
    private static final AgentProfile OTHER = everyField("implementer-ira", PACK, "other", "2");

    /** Declares only the required fields. */
    private static final AgentProfile CHILD = minimal("implementer-jenny", PACK, Profiles.REVIEW)
            .role("implementer")
            .build();

    /**
     * Rows whose fold the design leaves open, put to the operator rather than pinned here: whether a specialization
     * inherits its parent's {@code excluding} (ADR-0078 decision 7: "on any other profile it stays as authored"), and
     * whether {@code schema-version} is inherited and an enhancer written at another schema version is a drop. An
     * enhancer's {@code excluding} is refused (decision 7), which {@code ProfileEnhancementMergeTest} holds.
     */
    private static final Set<ProfileField> PENDING_RULING = Set.of(ProfileField.EXCLUDING, ProfileField.SCHEMA_VERSION);

    static Stream<ProfileField> rows() {
        return ProfileField.values().stream();
    }

    static Stream<ProfileField> foldedRows() {
        return rows().filter(field -> !PENDING_RULING.contains(field));
    }

    static Stream<ProfileField> mergedRows() {
        return foldedRows().filter(field -> !field.identity());
    }

    /** The merged rows an enhancer may leave absent: every one but the required {@code specialization}. */
    static Stream<ProfileField> optionalMergedRows() {
        return mergedRows().filter(field -> !field.equals(ProfileField.SPECIALIZATION));
    }

    /** The fixtures declare every row, so no row below passes because a fixture left it out. */
    @ParameterizedTest(name = "{0}")
    @MethodSource("rows")
    void theFixturesDeclareEveryFieldAndDifferInEach(ProfileField field) {
        assertThat(declared(valueOf(PARENT, field)))
                .as("the parent declares it")
                .isTrue();
        assertThat(declared(valueOf(OTHER, field)))
                .as("the other profile declares it")
                .isTrue();
        assertThat(valueOf(CHILD, field)).as("the child's own differs").isNotEqualTo(valueOf(PARENT, field));
        if (!field.identity()) {
            assertThat(valueOf(OTHER, field)).as("the other value differs").isNotEqualTo(valueOf(PARENT, field));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("foldedRows")
    void aFieldTheChildLeavesAbsentIsInheritedUnlessItIsAnIdentityField(ProfileField field) {
        AgentProfile effective = ProfileInheritance.fold(List.of(PARENT, CHILD));

        if (field.identity() || field.equals(ProfileField.SPECIALIZATION)) {
            assertThat(valueOf(effective, field))
                    .as("an identity field, and the required specialization, are always the child's own")
                    .isEqualTo(valueOf(CHILD, field));
        } else {
            assertThat(declared(valueOf(CHILD, field)))
                    .as("the child leaves it absent")
                    .isFalse();
            assertThat(valueOf(effective, field))
                    .as("inherited from the parent")
                    .isEqualTo(valueOf(PARENT, field));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mergedRows")
    void anEnhancerWhoseReplacementLosesBaseContentIsRefusedNamingTheField(ProfileField field) {
        AgentProfile.Builder builder = minimal("implementer-ivan-org", "org-extra", PARENT.specialization());
        field.copy(builder, OTHER);
        AgentProfile enhancing = builder.build();
        assertThat(valueOf(enhancing, field))
                .as("the enhancer declares the other value")
                .isEqualTo(valueOf(OTHER, field));

        assertThatThrownBy(() -> ProfileEnhancementMerge.merge(
                        PARENT, List.of(new Enhancer(enhancing, new PackIdentifier("org-extra")))))
                .isInstanceOfSatisfying(ProfileEnhancementDropsField.class, refused -> {
                    assertThat(refused.field()).isEqualTo(field.yamlName());
                    assertThat(refused.pack()).isEqualTo(new PackIdentifier("org-extra"));
                });
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mergedRows")
    void anEnhancerThatRestatesTheBasesValueIsAccepted(ProfileField field) {
        AgentProfile.Builder builder = minimal("implementer-ivan-org", PACK, PARENT.specialization());
        field.copy(builder, PARENT);
        AgentProfile enhancing = builder.build();

        AgentProfile merged = ProfileEnhancementMerge.merge(PARENT, List.of(new Enhancer(enhancing, PARENT.packId())));

        assertThat(valueOf(merged, field)).isEqualTo(valueOf(PARENT, field));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("optionalMergedRows")
    void aFieldAnEnhancerLeavesAbsentKeepsTheBasesValue(ProfileField field) {
        AgentProfile enhancing =
                minimal("implementer-ivan-org", PACK, PARENT.specialization()).build();

        AgentProfile merged = ProfileEnhancementMerge.merge(PARENT, List.of(new Enhancer(enhancing, PARENT.packId())));

        assertThat(valueOf(merged, field)).isEqualTo(valueOf(PARENT, field));
    }

    /** The value of the row's field, read through the profile's accessor of that name. */
    private static Object valueOf(AgentProfile profile, ProfileField field) {
        try {
            return AgentProfile.class.getMethod(field.javaField()).invoke(profile);
        } catch (ReflectiveOperationException e) {
            throw new LinkageError("no readable accessor " + field.javaField() + " for " + field.yamlName(), e);
        }
    }

    /**
     * Whether a value is declared, independently of the table: present, not empty, and for the two objects whose
     * members are lists, at least one member not empty.
     */
    private static boolean declared(Object value) {
        return switch (value) {
            case Optional<?> optional -> optional.isPresent();
            case Collection<?> collection -> !collection.isEmpty();
            case SpecializationContext context ->
                Stream.of(
                                context.filePatterns(),
                                context.domainKeywords(),
                                context.writingStyle(),
                                context.complexityPreference())
                        .anyMatch(list -> !list.isEmpty());
            case Collaboration collaboration ->
                Stream.of(
                                collaboration.handoffTo(),
                                collaboration.handoffFrom(),
                                collaboration.worksWith(),
                                collaboration.outputArtifacts(),
                                collaboration.operatingProcedures(),
                                collaboration.canonicalVerbs())
                        .anyMatch(list -> !list.isEmpty());
            default -> value != null;
        };
    }
}
