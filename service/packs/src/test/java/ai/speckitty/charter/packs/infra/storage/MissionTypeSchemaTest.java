package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.missions.domain.ArtifactBase;
import ai.speckitty.charter.packs.domain.PackContents.SchemaViolation;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * The sanitized {@code mission-type} schema (ADR-0044 decision 3): a mission type in the sanitized shape validates, and
 * each retired, variant or unknown name is refused. Every refused case is a twin of the accepted fixture with exactly
 * one text replaced, so a refusal can only come from that one change.
 */
@DisplayName("Sanitized mission-type schema (#194)")
class MissionTypeSchemaTest {

    private static final String KIND = "mission-type";

    /** The accepted fixture's requirement-kinds block, in the table's escaped form. */
    private static final String KINDS = "requirement_kinds:\\n"
            + "- prefix: DR\\n  term: term:spec-kitty-core/data-collection-requirement\\n  coverage: gated\\n"
            + "- prefix: AR\\n  term: term:spec-kitty-core/analysis-requirement\\n  coverage: gated\\n"
            + "- prefix: QR\\n  term: term:spec-kitty-core/quality-requirement\\n  coverage: gated\\n";

    private static String accepted() throws IOException {
        try (InputStream in = MissionTypeSchemaTest.class.getResourceAsStream(
                "/schema-fixtures/mission-type/accepted.mission-type.yaml")) {
            assertThat(in).isNotNull();
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<String> facts(String yaml) {
        List<SchemaViolation> violations =
                PackSchemas.bundled().validate(KIND, "research.mission-type.yaml", Yaml.load(yaml));
        return violations.stream()
                .map(v -> v.keyword() + " /" + String.join("/", v.pointer()) + " "
                        + v.property().orElse("-"))
                .sorted()
                .toList();
    }

    @Test
    @DisplayName("the packs schema's and the charter contract's artifact bases are the domain's (ADR-0106)")
    void theArtifactBasesAreTheDomains() throws IOException {
        List<String> domain =
                Arrays.stream(ArtifactBase.values()).map(ArtifactBase::id).toList();
        for (String entry : List.of("ExpectedInputArtifact", "ExpectedOutputArtifact")) {
            assertThat(bundled("mission-type").at("/$defs/" + entry + "/properties/base/enum"))
                    .as(entry)
                    .extracting(JsonNode::asString)
                    .containsExactlyElementsOf(domain);
        }
        for (String file : List.of("MissionExpectedInput.yaml", "MissionExpectedArtifact.yaml")) {
            Path served = Path.of(System.getProperty("charter.contractSchemas"), file);
            Map<?, ?> properties = (Map<?, ?>) ((Map<?, ?>) Yaml.load(Files.readString(served))).get("properties");
            assertThat(((List<?>) ((Map<?, ?>) properties.get("base")).get("enum"))
                            .stream().map(String::valueOf).toList())
                    .as("the served enum of %s", served)
                    .containsExactlyElementsOf(domain);
        }
    }

    @Test
    @DisplayName("a mission type in the sanitized shape, carrying every field, validates")
    void theSanitizedMissionTypeValidates() throws IOException {
        assertThat(facts(accepted())).isEmpty();
    }

    @Test
    @DisplayName("the smallest mission type validates: one sequenced step, no optional field")
    void theSmallestMissionTypeValidates() {
        String yaml = """
                schema_version: "1.0"
                id: plan
                title: Plan
                description: Plan a change.
                steps:
                - id: specify
                  title: Specify
                """;

        assertThat(facts(yaml)).isEmpty();
    }

    @Test
    @DisplayName("a mission type with no step is refused")
    void aMissionTypeWithNoStepIsRefused() {
        String yaml = """
                schema_version: "1.0"
                id: plan
                title: Plan
                description: Plan a change.
                steps: []
                """;

        assertThat(facts(yaml)).containsExactly("minItems /steps -");
    }

    @Test
    @DisplayName("the step description bound counts code points: 160 astral characters pass, 161 do not")
    void theDescriptionBoundCountsCodePoints() throws IOException {
        String rocket = new String(Character.toChars(0x1F680));
        String accepted = accepted();
        String anchor = "description: Define the research question.";

        assertThat(facts(accepted.replace(anchor, "description: " + rocket.repeat(160))))
                .isEmpty();
        assertThat(facts(accepted.replace(anchor, "description: " + rocket.repeat(161))))
                .containsExactly("maxLength /steps/0/description -");
    }

    @Test
    @DisplayName("a mission type without requirement_kinds validates: absent means the type has none")
    void aMissionTypeWithoutRequirementKindsValidates() throws IOException {
        String block = KINDS.replace("\\n", "\n");
        String accepted = accepted();
        assertThat(accepted).containsOnlyOnce(block);

        assertThat(facts(accepted.replace(block, ""))).isEmpty();
    }

    @Test
    @DisplayName("a requirement kind whose term another pack holds validates")
    void aPackQualifiedKindTermValidates() throws IOException {
        String accepted = accepted();
        String anchor = "term: term:spec-kitty-core/data-collection-requirement";
        assertThat(accepted).containsOnlyOnce(anchor);

        assertThat(facts(accepted.replace(anchor, "term: foundation::term:spec-kitty-core/success-criterion")))
                .isEmpty();
    }

    @ParameterizedTest(name = "[{0}] validates")
    @CsvSource(
            delimiter = '|',
            quoteCharacter = '~',
            value = {
                "eight-letter kind prefix | 'prefix: DR' >> 'prefix: ABCDEFGH'",
                "reported kind coverage   | 'data-collection-requirement\\n  coverage: gated\\n'"
                        + " >> 'data-collection-requirement\\n  coverage: reported\\n'",
                "untracked kind coverage  | 'data-collection-requirement\\n  coverage: gated\\n'"
                        + " >> 'data-collection-requirement\\n  coverage: untracked\\n'",
            })
    void eachAcceptedKindVariantValidates(String name, String change) throws IOException {
        int arrow = change.indexOf(" >> ");
        String from = unquote(change.substring(0, arrow));
        String to = unquote(change.substring(arrow + " >> ".length()));
        String original = accepted();
        assertThat(original)
                .as("the variant's anchor is in the accepted fixture once")
                .containsOnlyOnce(from);

        assertThat(facts(original.replace(from, to))).isEmpty();
    }

    @Test
    @DisplayName("the requirement-kind term pattern is the glossary see_also pattern")
    void theRequirementKindTermPatternIsTheGlossarySeeAlsoPattern() {
        JsonNode kindTerm = bundled("mission-type").at("/$defs/RequirementKind/properties/term/pattern");
        JsonNode seeAlso = bundled("glossary").at("/$defs/Term/properties/see_also/items/pattern");

        assertThat(kindTerm.isString()).as("the requirement-kind term pattern").isTrue();
        assertThat(seeAlso.isString()).as("the glossary see_also pattern").isTrue();
        assertThat(kindTerm.asString()).isEqualTo(seeAlso.asString());
    }

    private static JsonNode bundled(String kind) {
        try (InputStream in =
                MissionTypeSchemaTest.class.getResourceAsStream("/packs/schemas/" + kind + ".schema.json")) {
            assertThat(in).isNotNull();
            return JsonMapper.builder().build().readTree(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @ParameterizedTest(name = "[{0}] is refused with: {2}")
    @CsvSource(
            delimiter = '|',
            quoteCharacter = '~',
            value = {
                "title is display_name    | 'title: Research\\n' >> 'display_name: Research\\n'"
                        + " | additionalProperties / display_name; required / title",
                "integer schema version   | 'schema_version: \"1.0\"' >> 'schema_version: 1'"
                        + " | const /schema_version -; type /schema_version -",
                "requires spec false      | 'requires_substantive_spec: true' >> 'requires_substantive_spec: false'"
                        + " | const /requires_substantive_spec -",
                "unknown path convention  | '  data: data/' >> '  sources: sources/'"
                        + " | additionalProperties /path_conventions sources",
                "agent profile on a step  | '  role: researcher' >> '  agent_profile: researcher-robbie'"
                        + " | additionalProperties /steps/0 agent_profile",
                "depends_on on a step     | '- id: methodology\\n' >> '- id: methodology\\n  depends_on: [scoping]\\n'"
                        + " | additionalProperties /steps/1 depends_on",
                "sequence index on a step | '- id: methodology\\n' >> '- id: methodology\\n  sequence_index: 2\\n'"
                        + " | additionalProperties /steps/1 sequence_index",
                "uppercase role           | 'role: researcher' >> 'role: Researcher'" + " | pattern /steps/0/role -",
                "reserved generic role    | 'role: researcher' >> 'role: generic'" + " | not /steps/0/role -",
                "unknown model tier       | 'role: researcher' >> 'role: researcher\\n  model_tier: cheap'"
                        + " | enum /steps/0/model_tier -",
                "role too long            | 'role: researcher' >> 'role: "
                        + "rrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrrr'"
                        + " | maxLength /steps/0/role -",
                "prompt in another place  | 'steps/scoping.prompt.md' >> 'scoping/prompt.md'"
                        + " | pattern /steps/0/prompt_path -",
                "blocking false           | 'blocking: true\\n    template_path' >> 'blocking: false\\n    template_path'"
                        + " | const /steps/0/expected_output_artifacts/0/blocking -",
                "key is the retired id    | '  - artifact_key: output.spec.research' >> '  - id: output.spec.research'"
                        + " | additionalProperties /steps/0/expected_output_artifacts/0 id;"
                        + " required /steps/0/expected_output_artifacts/0 artifact_key",
                "undotted artifact key    | 'artifact_key: output.spec.research' >> 'artifact_key: spec'"
                        + " | pattern /steps/0/expected_output_artifacts/0/artifact_key -",
                "unknown artifact class   | 'artifact_class: output' >> 'artifact_class: policy'"
                        + " | enum /steps/0/expected_output_artifacts/0/artifact_class -",
                "input with a class       | '    path_pattern: charter.md' >> '    artifact_class: input\\n    path_pattern: charter.md'"
                        + " | additionalProperties /steps/0/expected_input_artifacts/0 artifact_class",
                "input with a template    | '    path_pattern: charter.md' >> '    template_path: templates/c.md\\n    path_pattern: charter.md'"
                        + " | additionalProperties /steps/0/expected_input_artifacts/0 template_path",
                "retired expected list    | '  expected_input_artifacts:' >> '  expected_artifacts:'"
                        + " | additionalProperties /steps/0 expected_artifacts",
                "path pattern leaves      | 'path_pattern: spec.md' >> 'path_pattern: ../spec.md'"
                        + " | not /steps/0/expected_output_artifacts/0/path_pattern -",
                "absolute path pattern    | 'path_pattern: spec.md' >> 'path_pattern: /spec.md'"
                        + " | pattern /steps/0/expected_output_artifacts/0/path_pattern -",
                "unknown artifact base    | 'path_pattern: spec.md' >> 'path_pattern: spec.md\\n    base: mission'"
                        + " | enum /steps/0/expected_output_artifacts/0/base -",
                "unknown input base       | 'path_pattern: charter.md' >> 'path_pattern: charter.md\\n    base: mission'"
                        + " | enum /steps/0/expected_input_artifacts/0/base -",
                "template outside         | 'templates/research-spec-template.md' >> 'templates/../x.md'"
                        + " | not /steps/0/expected_output_artifacts/0/template_path -",
                "empty on-demand list     | 'on_demand_steps:\\n- id: retrospect\\n  title: Retrospective\\n  role: facilitator\\n'"
                        + " >> 'on_demand_steps: []\\n' | minItems /on_demand_steps -",
                "empty path conventions   | '  workspace: research/\\n  data: data/\\n' >> '  {}\\n'"
                        + " | minProperties /path_conventions -",
                "guidelines in another place | 'steps/scoping.guidelines.md' >> 'scoping/guidelines.md'"
                        + " | pattern /steps/0/guidelines_path -",
                "step id with a slash     | '- id: methodology' >> '- id: methodology/x'" + " | pattern /steps/1/id -",
                "type id with a digit     | 'id: research\\n' >> 'id: 9research\\n'" + " | pattern /id -",
                "step description too long | 'description: Define the research question.'"
                        + " >> 'description: "
                        + "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
                        + "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
                        + "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"
                        + "' | maxLength /steps/0/description -",
                "lower-case kind prefix   | 'prefix: DR' >> 'prefix: fr'" + " | pattern /requirement_kinds/0/prefix -",
                "over-long kind prefix    | 'prefix: DR' >> 'prefix: ABCDEFGHI'"
                        + " | pattern /requirement_kinds/0/prefix -",
                "empty requirement kinds  | '" + KINDS + "' >> 'requirement_kinds: []\\n'"
                        + " | minItems /requirement_kinds -",
                "unknown kind member      | '- prefix: DR\\n' >> '- prefix: DR\\n  note: x\\n'"
                        + " | additionalProperties /requirement_kinds/0 note",
                "empty kind prefix        | 'prefix: DR' >> 'prefix: \"\"'"
                        + " | pattern /requirement_kinds/0/prefix -",
                "kind without prefix      | '- prefix: DR\\n  term: ' >> '- term: '"
                        + " | required /requirement_kinds/0 prefix",
                "kind without term        | '- prefix: DR\\n  term: term:spec-kitty-core/data-collection-requirement\\n'"
                        + " >> '- prefix: DR\\n' | required /requirement_kinds/0 term",
                "kind without coverage    | 'data-collection-requirement\\n  coverage: gated\\n'"
                        + " >> 'data-collection-requirement\\n' | required /requirement_kinds/0 coverage",
                "unknown kind coverage    | 'data-collection-requirement\\n  coverage: gated\\n'"
                        + " >> 'data-collection-requirement\\n  coverage: blocking\\n'"
                        + " | enum /requirement_kinds/0/coverage -",
                "kind term not a term ref | 'term: term:spec-kitty-core/data-collection-requirement'"
                        + " >> 'term: functional-requirement' | pattern /requirement_kinds/0/term -",
            })
    void eachTwinIsRefusedForItsOneChange(String name, String change, String expected) throws IOException {
        int arrow = change.indexOf(" >> ");
        String from = unquote(change.substring(0, arrow));
        String to = unquote(change.substring(arrow + " >> ".length()));
        String original = accepted();
        assertThat(original)
                .as("the twin's anchor is in the accepted fixture once")
                .containsOnlyOnce(from);

        assertThat(facts(original.replace(from, to))).containsExactlyElementsOf(List.of(expected.split("; ")));
    }

    private static String unquote(String text) {
        String trimmed = text.strip();
        return trimmed.substring(1, trimmed.length() - 1).replace("\\n", "\n");
    }
}
