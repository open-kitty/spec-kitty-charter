package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import com.networknt.schema.Error;
import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaLocation;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The published guard/1 and action/1 interfaces (ADR-0054 decision 4, as amended and accepted on 2026-12-25; ADR-0096
 * decision 2): each schema compiles, takes the input a client builds from a definition, keeps the three parts apart, and
 * fixes no execution-time key. Each refused case changes one thing of an accepted input, and fails if that thing is not
 * there to change.
 */
@DisplayName("The guard/1 and action/1 interface schemas (ADR-0054 decision 4, ADR-0096 decision 2)")
class ExecutableInterfaceSchemaTest {

    private static final String BASE = "urn:org.open-kitty:schema:charter/packs/interfaces/";

    private static final Path INTERFACES =
            Path.of(System.getProperty("charter.repositoryRoot"), "contracts", "packs", "interfaces");

    private static final Map<String, String> BY_ID = Map.of(
            BASE + "guard-1.input.schema.json", text("guard-1.input.schema.json"),
            BASE + "action-1.input.schema.json", text("action-1.input.schema.json"),
            BASE + "guard-1.output.schema.json", text("guard-1.output.schema.json"));

    private static final SchemaRegistry REGISTRY = SchemaRegistry.withDefaultDialect(
            SpecificationVersion.DRAFT_2020_12, builder -> builder.schemas(BY_ID::get));

    /** A guard on a work-package lifecycle edge, with its authored config and the parameters its guidance names. */
    private static final String GUARD_INPUT = """
            {"interface": "guard/1",
             "definition": {"guard": {"pack": "analysis-research", "id": "evidence-cited"},
                            "mission_type": {"pack": "analysis-research", "id": "research-inquiry"},
                            "lifecycle": {"pack": "analysis-research", "id": "research-inquiry"},
                            "from": "investigating", "to": "challenged", "event": "submit"},
             "config": {"min_opposed": 1},
             "parameters": {"repository_root": "/repo", "inquiry_workspace": "kitty-specs/q-1",
                            "work_package_id": "WP01", "changed_files": ["a.md"]}}
            """;

    /** A guard on a Mission-level step transition that needs no config and no parameter. */
    private static final String BARE_STEP_GUARD_INPUT = """
            {"interface": "guard/1",
             "definition": {"guard": {"pack": "analysis-research", "id": "evidence-cited"},
                            "mission_type": {"pack": "analysis-research", "id": "research-inquiry"},
                            "step": "challenge-findings",
                            "from": "challenge-findings", "to": "publish-findings", "event": "all_decided"},
             "parameters": {}}
            """;

    private static String text(String name) {
        try {
            return Files.readString(INTERFACES.resolve(name), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** {@code input} with {@code from} replaced; it fails when the input does not hold {@code from}. */
    private static String with(String input, String from, String to) {
        assertThat(input).as("the case's input holds %s", from).contains(from);
        return input.replace(from, to);
    }

    private static List<String> errors(String schema, String json) {
        Schema compiled = REGISTRY.getSchema(SchemaLocation.of(BASE + schema));
        return compiled.validate(json, InputFormat.JSON).stream()
                .map(Error::toString)
                .collect(Collectors.toList());
    }

    @Test
    @DisplayName("a guard/1 input built from a definition, its config and the executor's parameters is valid")
    void aGuardInputIsValid() {
        assertThat(errors("guard-1.input.schema.json", GUARD_INPUT)).isEmpty();
        assertThat(errors("guard-1.input.schema.json", BARE_STEP_GUARD_INPUT))
                .as("no config and no parameter: a guard on a step transition that needs neither")
                .isEmpty();
    }

    @Test
    @DisplayName("execution-time input is only parameters: a fixed key beside the three parts is refused")
    void executionInputIsOnlyParameters() {
        assertThat(errors(
                        "guard-1.input.schema.json",
                        with(GUARD_INPUT, "\"config\":", "\"repository_root\": \"/repo\", \"config\":")))
                .as("repository_root is no fixed key: a guard that needs it names it in its guidance")
                .isNotEmpty();
        assertThat(errors(
                        "guard-1.input.schema.json",
                        with(
                                GUARD_INPUT,
                                "\"event\": \"submit\"}",
                                "\"event\": \"submit\", \"inquiry_workspace\": \"x\"}")))
                .as("the definition carries only what the definition declares")
                .isNotEmpty();
        assertThat(errors(
                        "guard-1.input.schema.json",
                        with(GUARD_INPUT, "\"work_package_id\": \"WP01\"", "\"work_package_id\": {\"id\": \"WP01\"}")))
                .as("a parameter is a scalar or a list of scalars")
                .isNotEmpty();
    }

    @Test
    @DisplayName("the definition names exactly one of a lifecycle edge and a step transition")
    void theDefinitionNamesOneOfLifecycleAndStep() {
        assertThat(errors(
                        "guard-1.input.schema.json",
                        with(
                                GUARD_INPUT,
                                "\"from\": \"investigating\"",
                                "\"step\": \"investigate\", \"from\": \"investigating\"")))
                .as("both a lifecycle and a step")
                .isNotEmpty();
        assertThat(errors(
                        "guard-1.input.schema.json",
                        with(BARE_STEP_GUARD_INPUT, "\"step\": \"challenge-findings\",", "")))
                .as("neither")
                .isNotEmpty();
    }

    @Test
    @DisplayName("action/1 takes the same three parts, with the run's asset in the definition")
    void anActionInputIsValid() {
        String action = with(
                with(GUARD_INPUT, "guard/1", "action/1"),
                "\"guard\": {\"pack\": \"analysis-research\", \"id\": \"evidence-cited\"}",
                "\"asset\": {\"pack\": \"q-events\", \"id\": \"archive\"}");
        assertThat(errors("action-1.input.schema.json", action)).isEmpty();
        assertThat(errors("action-1.input.schema.json", with(GUARD_INPUT, "guard/1", "action/1")))
                .as("an action/1 input that names a guard, not an asset")
                .isNotEmpty();
    }

    @Test
    @DisplayName("the guard/1 output is the verdict and findings decision 4 decided")
    void theOutputIsTheVerdictAndFindings() {
        assertThat(errors(
                        "guard-1.output.schema.json",
                        "{\"verdict\": \"fail\", \"findings\": [{\"message\": \"no source\", \"path\": \"e.md\"}]}"))
                .isEmpty();
        assertThat(errors("guard-1.output.schema.json", "{\"verdict\": \"maybe\", \"findings\": []}"))
                .isNotEmpty();
    }
}
