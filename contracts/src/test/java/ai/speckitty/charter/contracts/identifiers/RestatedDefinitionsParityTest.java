package ai.speckitty.charter.contracts.identifiers;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;

/**
 * Each packs schema is self-contained, so the definitions a lifecycle reference and its guards need are restated in
 * every schema that names them (ADR-0089): the guard entry, the state id and the YAML-word refusal of the lifecycle
 * schema, and the transition address and added-guards entry of the mission-type schema. A restatement that drifts from
 * its source would let one file accept what another refuses, so each copy must equal its source exactly.
 */
class RestatedDefinitionsParityTest {

    private static final Path SCHEMAS = Path.of(System.getProperty("charter.repositoryRoot"))
            .resolve("contracts")
            .resolve("packs")
            .resolve("schemas");

    @ParameterizedTest(name = "{1} in {2} equals {1} in {0}")
    @CsvSource({
        "lifecycle, GuardEntry, mission-type",
        "lifecycle, StateId, mission-type",
        "lifecycle, YamlWord, mission-type",
        "lifecycle, GuardEntry, step-enhancement",
        "lifecycle, StateId, step-enhancement",
        "lifecycle, YamlWord, step-enhancement",
        "mission-type, StateEdge, step-enhancement",
        "mission-type, AddedGuards, step-enhancement"
    })
    void aRestatedDefinitionEqualsItsSource(String source, String definition, String copy) throws IOException {
        Object original = definitions(source).get(definition);

        assertThat(original).as("%s defines %s", source, definition).isNotNull();
        assertThat(definitions(copy).get(definition)).isEqualTo(original);
    }

    /**
     * An on-demand step has the step's fields except {@code transitions} (ADR-0050 decision 11): its own definition, so
     * the schema refuses the key, and every other property stays the same as the step's.
     */
    @Test
    @SuppressWarnings("unchecked") // JSON objects read as YAML
    void anOnDemandStepIsAStepWithoutTransitions() throws IOException {
        Map<String, Object> definitions = definitions("mission-type");
        Map<String, Object> step = new LinkedHashMap<>(
                (Map<String, Object>) ((Map<String, Object>) definitions.get("Step")).get("properties"));
        Map<String, Object> onDemand =
                (Map<String, Object>) ((Map<String, Object>) definitions.get("OnDemandStep")).get("properties");

        assertThat(step.remove("transitions"))
                .as("a step of the sequence declares transitions")
                .isNotNull();
        assertThat(onDemand).isEqualTo(step);
    }

    @SuppressWarnings("unchecked") // a JSON object read as YAML
    private static Map<String, Object> definitions(String schema) throws IOException {
        String text = Files.readString(SCHEMAS.resolve(schema + ".schema.json"), StandardCharsets.UTF_8);
        Map<String, Object> root =
                (Map<String, Object>) new Load(LoadSettings.builder().build()).loadFromString(text);
        return (Map<String, Object>) root.getOrDefault("$defs", Map.of());
    }
}
