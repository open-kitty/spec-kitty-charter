package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.validation.Reason;
import ai.speckitty.charter.missions.domain.MissionType;
import ai.speckitty.charter.missions.domain.RequirementKind;
import ai.speckitty.charter.missions.domain.RequirementKind.Coverage;
import ai.speckitty.charter.packs.domain.PackCodes;
import ai.speckitty.charter.packs.domain.PackContents;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import ai.speckitty.charter.packs.domain.PackRoot;
import ai.speckitty.charter.packvalidation.PackCheck;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A mission type's {@code requirement_kinds} (ADR-0092; FR-001, FR-002, FR-004, FR-007) through the YAML format, the
 * binding and the store: read in authored order, written back as written, absent kept absent, and a repeated prefix
 * reported as a {@code uniqueItems} violation at the repeat's prefix, so validate mode and the load refuse the file with
 * the same pointer ({@code GlossaryYaml#rules} is the precedent).
 */
@DisplayName("A mission type's requirement kinds round-trip through the YAML format and the store (ADR-0092)")
class RequirementKindsStorageTest {

    private static final PackIdentifier PACK = new PackIdentifier("qa");
    private static final String TYPE = "missions/rx/rx.mission-type.yaml";

    /** The software-dev declaration, in the canonical shape, block style as the writer writes it. */
    private static final String DECLARED = """
            schema_version: '1.0'
            id: rx
            title: Rx
            description: A mission type.
            requires_substantive_spec: true
            requirement_kinds:
            - prefix: FR
              term: term:spec-kitty-core/functional-requirement
              coverage: gated
            - prefix: NFR
              term: term:spec-kitty-core/non-functional-requirement
              coverage: untracked
            - prefix: C
              term: term:spec-kitty-core/constraint
              coverage: untracked
            - prefix: SC
              term: term:spec-kitty-core/success-criterion
              coverage: reported
            path_conventions:
              workspace: kitty-specs
            steps:
            - id: a
              title: A
            - id: b
              title: B
            """;

    /** The same type without the field. */
    private static final String UNDECLARED = """
            schema_version: '1.0'
            id: rx
            title: Rx
            description: A mission type.
            requires_substantive_spec: true
            path_conventions:
              workspace: kitty-specs
            steps:
            - id: a
              title: A
            - id: b
              title: B
            """;

    /** The declaration with {@code FR} again at index 2. */
    private static final String REPEATED = """
            schema_version: '1.0'
            id: rx
            title: Rx
            description: A mission type.
            requirement_kinds:
            - prefix: FR
              term: term:spec-kitty-core/functional-requirement
              coverage: gated
            - prefix: NFR
              term: term:spec-kitty-core/non-functional-requirement
              coverage: untracked
            - prefix: FR
              term: term:spec-kitty-core/constraint
              coverage: untracked
            steps:
            - id: a
              title: A
            - id: b
              title: B
            """;

    private static final String REPEAT_POINTER = "/requirement_kinds/2/prefix";
    private static final String REPEAT_SAYS = "'" + REPEAT_POINTER + "' breaks schema keyword 'uniqueItems'";

    private final YamlSerializationStrategy strategy = new YamlSerializationStrategy();

    // ---- read, domain, write ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("the declaration reads to its kinds in order and writes back byte for byte")
    void theDeclarationRoundTripsByteForByte() {
        MissionType type = MissionTypeBinding.INSTANCE.toEntity(PACK, read(DECLARED));

        assertThat(type.requirementKinds())
                .extracting(RequirementKind::prefix, kind -> kind.term().toString(), RequirementKind::coverage)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(
                                "FR", "term:spec-kitty-core/functional-requirement", Coverage.GATED),
                        org.assertj.core.groups.Tuple.tuple(
                                "NFR", "term:spec-kitty-core/non-functional-requirement", Coverage.UNTRACKED),
                        org.assertj.core.groups.Tuple.tuple("C", "term:spec-kitty-core/constraint", Coverage.UNTRACKED),
                        org.assertj.core.groups.Tuple.tuple(
                                "SC", "term:spec-kitty-core/success-criterion", Coverage.REPORTED));
        assertThat(throughTheDomain(read(DECLARED))).isEqualTo(DECLARED);
    }

    @Test
    @DisplayName("a pack-qualified term round-trips as written, qualifier included")
    void aQualifiedTermRoundTripsAsWritten() {
        String qualified = DECLARED.replace(
                "term: term:spec-kitty-core/success-criterion",
                "term: foundation::term:spec-kitty-core/success-criterion");
        assertThat(qualified).isNotEqualTo(DECLARED);

        MissionType type = MissionTypeBinding.INSTANCE.toEntity(PACK, read(qualified));

        assertThat(type.requirementKinds().getLast().term().packName()).contains("foundation");
        assertThat(throughTheDomain(read(qualified))).isEqualTo(qualified);
    }

    @Test
    @DisplayName("a type without the field has no kinds and is written back without the key")
    void absentStaysAbsent() {
        MissionTypeDso dso = read(UNDECLARED);

        assertThat(dso.requirementKinds()).isEmpty();
        assertThat(MissionTypeBinding.INSTANCE.toEntity(PACK, dso).requirementKinds())
                .isEmpty();
        String written = throughTheDomain(dso);
        assertThat(written).isEqualTo(UNDECLARED).doesNotContain("requirement_kinds");
    }

    @Test
    @DisplayName("an empty list in the domain is written as no key at all, never as requirement_kinds: []")
    void anEmptyListIsNotWritten() {
        MissionTypeDso dso = read(DECLARED);
        MissionTypeDso none = new MissionTypeDso(
                dso.id(),
                dso.schemaVersion(),
                dso.title(),
                dso.description(),
                dso.content(),
                dso.requiresSubstantiveSpec(),
                List.of(),
                dso.pathConventions(),
                dso.expectedOutputArtifacts(),
                dso.steps(),
                dso.onDemandSteps(),
                dso.workPackageLifecycle());

        assertThat(strategy.write(MissionTypeBinding.INSTANCE, none)).doesNotContain("requirement_kinds");
    }

    @Test
    @DisplayName("the key is written right after requires_substantive_spec and before path_conventions,"
            + " each kind as prefix, term, coverage")
    void theKeyIsWrittenInSchemaOrder() {
        Map<String, Object> written = map(Yaml.load(throughTheDomain(read(DECLARED))));

        assertThat(written.keySet())
                .containsExactly(
                        "schema_version",
                        "id",
                        "title",
                        "description",
                        "requires_substantive_spec",
                        "requirement_kinds",
                        "path_conventions",
                        "steps");
        assertThat(written.get("requirement_kinds"))
                .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.list(Object.class))
                .allSatisfy(kind -> assertThat(map(kind).keySet()).containsExactly("prefix", "term", "coverage"));
    }

    // ---- the repeated prefix ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("a repeated prefix is one uniqueItems violation at the repeat's prefix; distinct prefixes are none")
    void aRepeatedPrefixIsReportedAtTheRepeat() {
        assertThat(MissionTypeYaml.INSTANCE.rules(map(Yaml.load(REPEATED)), TYPE))
                .singleElement()
                .satisfies(violation -> {
                    assertThat(violation.file()).isEqualTo(TYPE);
                    assertThat(violation.pointer()).containsExactly("requirement_kinds", "2", "prefix");
                    assertThat(violation.keyword()).isEqualTo("uniqueItems");
                    assertThat(violation.value()).contains("FR");
                });
        assertThat(MissionTypeYaml.INSTANCE.rules(map(Yaml.load(DECLARED)), TYPE))
                .as("the control: prefixes that do not repeat break no rule")
                .isEmpty();
        assertThat(MissionTypeYaml.INSTANCE.rules(map(Yaml.load(UNDECLARED)), TYPE))
                .as("no declaration breaks no rule")
                .isEmpty();
    }

    @Test
    @DisplayName("each repeated prefix is reported once, at its first repeat")
    void eachRepeatedPrefixIsReportedOnce() {
        String thrice = REPEATED.replace("steps:\n", """
                - prefix: NFR
                  term: term:spec-kitty-core/constraint
                  coverage: untracked
                - prefix: FR
                  term: term:spec-kitty-core/constraint
                  coverage: untracked
                steps:
                """);

        assertThat(MissionTypeYaml.INSTANCE.rules(map(Yaml.load(thrice)), TYPE))
                .extracting(PackContents.SchemaViolation::pointer, PackContents.SchemaViolation::value)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(
                                List.of("requirement_kinds", "2", "prefix"), Optional.of("FR")),
                        org.assertj.core.groups.Tuple.tuple(
                                List.of("requirement_kinds", "3", "prefix"), Optional.of("NFR")));
    }

    @Test
    @DisplayName("validate mode refuses the repeated prefix at its pointer, and the same pack without it is clean")
    void validateModeRefusesTheRepeatedPrefix(@TempDir Path host) throws IOException {
        assertThat(validate(pack(host.resolve("control"), DECLARED))).isEmpty();

        List<Reason> findings = validate(pack(host.resolve("repeated"), REPEATED));

        assertThat(findings).singleElement().satisfies(finding -> {
            assertThat(finding.code()).isEqualTo(PackCodes.ARTIFACT_SCHEMA_ERROR);
            assertThat(finding.location().file()).isEqualTo(TYPE);
            assertThat(finding.location().pointer()).isEqualTo(REPEAT_POINTER);
        });
    }

    @Test
    @DisplayName("the store's load and registration refuse the repeated prefix at its pointer; the control loads")
    void theLoadRefusesTheRepeatedPrefix(@TempDir Path host) throws IOException {
        WholePackStore store = new WholePackStore(new YamlSerializationStrategy());
        Path control = pack(host.resolve("control"), DECLARED);
        assertThat(store.load(control).pack().violations()).isEmpty();
        assertThat(StagedReads.contents(store, control).pack().violations()).isEmpty();

        Path pack = pack(host.resolve("repeated"), REPEATED);

        assertThat(store.load(pack).pack().violations()).singleElement().satisfies(violation -> {
            assertThat(violation.file()).isEqualTo(TYPE);
            assertThat(violation.pointer()).isEqualTo(REPEAT_POINTER);
            assertThat(violation.kind().value()).isEqualTo("artifact_schema_error");
            assertThat(violation.reason()).isEqualTo(REPEAT_SAYS);
        });
        assertThatThrownBy(() -> StagedReads.contents(store, pack))
                .isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
                    assertThat(refusal.code()).isEqualTo(RefusalCode.VALIDATION_FAILED);
                    assertThat(refusal.violations()).singleElement().satisfies(violation -> {
                        assertThat(violation.pointer()).isEqualTo(TYPE + "#" + REPEAT_POINTER);
                        assertThat(violation.detail()).endsWith(REPEAT_SAYS);
                    });
                });
    }

    // ---- helpers ---------------------------------------------------------------------------------------------------

    private MissionTypeDso read(String text) {
        FileRead<MissionTypeDso> read = strategy.read(MissionTypeBinding.INSTANCE, text, TYPE);
        assertThat(read).as("the file reads").isInstanceOf(FileRead.Read.class);
        return ((FileRead.Read<MissionTypeDso>) read).value();
    }

    private String throughTheDomain(MissionTypeDso dso) {
        MissionTypeBinding binding = MissionTypeBinding.INSTANCE;
        return strategy.write(binding, binding.toDso(binding.toEntity(PACK, dso)));
    }

    @SuppressWarnings("unchecked") // a YAML mapping read back from text
    private static Map<String, Object> map(Object value) {
        assertThat(value).isInstanceOf(Map.class);
        return (Map<String, Object>) value;
    }

    private static List<Reason> validate(Path pack) {
        return new PackCheck(new FileSystemPackInspector())
                .validate(new PackRoot("qa", Optional.of(PackLevel.ORG), pack.toString()))
                .findings();
    }

    /**
     * A pack {@code qa} holding the mission type {@code rx} with both steps linked from it, at {@code root}. It holds no
     * glossary: the bare terms resolve nowhere, which is accepted, not refused, with no holder (ADR-0092 decision 5).
     */
    private static Path pack(Path root, String type) throws IOException {
        write(root.resolve("pack.yaml"), """
                schema_version: "2.0"
                pack_id: 01ARWG13C000000000000000FG
                pack_version: 1.0.0
                name: qa
                pack_level: org
                """);
        write(root.resolve("drg/fragment.yaml"), "nodes: []\nedges: []\n");
        write(root.resolve("mission_type.graph.yaml"), """
                schema_version: '1.0'
                generated_at: STATIC
                generated_by: planted
                nodes: []
                edges:
                - source: mission_type:rx
                  target: action:rx/a
                  relation: requires
                - source: mission_type:rx
                  target: action:rx/b
                  relation: requires
                """);
        write(root.resolve(TYPE), type);
        return root;
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }
}
