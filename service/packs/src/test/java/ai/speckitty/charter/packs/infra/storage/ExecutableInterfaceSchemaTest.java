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
 * The published guard/1 and action/1 interfaces (ADR-0054 decision 4, as amended on 2026-12-25 and proposed; ADR-0096
 * decision 2): each schema compiles, takes the input a client builds from a definition, keeps the three parts apart, and
 * fixes no execution-time key.
 */
@DisplayName("The guard/1 and action/1 interface schemas (ADR-0054 decision 4, ADR-0096 decision 2)")
class ExecutableInterfaceSchemaTest {

    private static final Path INTERFACES =
            Path.of(System.getProperty("charter.repositoryRoot"), "contracts", "packs", "interfaces");

    private static final Map<String, String> BY_ID = Map.of(
            "urn:org.open-kitty:schema:charter/packs/interfaces/guard-1.input.schema.json",
            text("guard-1.input.schema.json"),
            "urn:org.open-kitty:schema:charter/packs/interfaces/action-1.input.schema.json",
            text("action-1.input.schema.json"),
            "urn:org.open-kitty:schema:charter/packs/interfaces/guard-1.output.schema.json",
            text("guard-1.output.schema.json"));

    private static final SchemaRegistry REGISTRY = SchemaRegistry.withDefaultDialect(
            SpecificationVersion.DRAFT_2020_12, builder -> builder.schemas(BY_ID::get));

    private static String text(String name) {
        try {
            return Files.readString(INTERFACES.resolve(name), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static List<String> errors(String schema, String json) {
        Schema compiled =
                REGISTRY.getSchema(SchemaLocation.of("urn:org.open-kitty:schema:charter/packs/interfaces/" + schema));
        return compiled.validate(json, InputFormat.JSON).stream()
                .map(Error::toString)
                .collect(Collectors.toList());
    }

    private static final String GUARD_INPUT = """
            {"interface": "guard/1",
             "definition": {"guard": {"pack": "analysis-research", "id": "evidence-cited"},
                            "mission_type": {"pack": "analysis-research", "id": "research-inquiry"},
                            "lifecycle": {"pack": "analysis-research", "id": "research-inquiry"},
                            "from": "investigating", "to": "challenged", "event": "submit"},
             "config": {"min_opposed": 1},
             "parameters": {"workspace": "kitty-specs/q-1", "work_package": "WP01", "changed_files": ["a.md"]}}
            """;

    @Test
    @DisplayName("a guard/1 input built from a definition, its config and the executor's parameters is valid")
    void aGuardInputIsValid() {
        assertThat(errors("guard-1.input.schema.json", GUARD_INPUT)).isEmpty();
        assertThat(errors(
                        "guard-1.input.schema.json",
                        GUARD_INPUT
                                .replace(", \"config\": {\"min_opposed\": 1}", "")
                                .replace(
                                        "\"workspace\": \"kitty-specs/q-1\", \"work_package\": \"WP01\","
                                                + " \"changed_files\": [\"a.md\"]",
                                        "")))
                .as("no config and no parameter: a guard that needs neither")
                .isEmpty();
    }

    @Test
    @DisplayName("execution-time input is only parameters: a fixed key beside the three parts is refused")
    void executionInputIsOnlyParameters() {
        assertThat(errors(
                        "guard-1.input.schema.json",
                        GUARD_INPUT.replace("\"config\":", "\"repository_root\": \"/repo\", \"config\":")))
                .as("repository_root is no fixed key: a guard that needs it names it in its guidance")
                .isNotEmpty();
        assertThat(errors(
                        "guard-1.input.schema.json",
                        GUARD_INPUT.replace("\"event\": \"submit\"}", "\"event\": \"submit\", \"workspace\": \"x\"}")))
                .as("the definition carries only what the definition declares")
                .isNotEmpty();
        assertThat(errors(
                        "guard-1.input.schema.json",
                        GUARD_INPUT.replace("\"work_package\": \"WP01\"", "\"work_package\": {\"id\": \"WP01\"}")))
                .as("a parameter is a scalar or a list of scalars")
                .isNotEmpty();
    }

    @Test
    @DisplayName("action/1 takes the same three parts, with the run's asset in the definition")
    void anActionInputIsValid() {
        String action = GUARD_INPUT
                .replace("guard/1", "action/1")
                .replace(
                        "\"guard\": {\"pack\": \"analysis-research\", \"id\": \"evidence-cited\"}",
                        "\"asset\": {\"pack\": \"q-events\", \"id\": \"archive\"}");
        assertThat(errors("action-1.input.schema.json", action)).isEmpty();
        assertThat(errors("action-1.input.schema.json", GUARD_INPUT))
                .as("a guard/1 input")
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
