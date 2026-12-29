package ai.speckitty.charter.deployable.bdd;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import tools.jackson.databind.ObjectMapper;

/**
 * Steps of contracts/charter/scenarios/service.feature that concern the service's own version, and the file a scenario
 * puts outside every pack. They send and read through {@link ScenarioHttp}.
 */
public class ConfigSteps {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String SEMVER = "(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)(-[0-9A-Za-z.-]+)?";

    private final ScenarioPacks packs;
    private final ScenarioHttp http;

    public ConfigSteps(ScenarioPacks packs, ScenarioHttp http) {
        this.packs = packs;
        this.http = http;
    }

    /** Writes a file into the scenario's directory, outside every pack. */
    @Given("the file {string} outside every pack:")
    public void fileOutsideEveryPack(String name, String content) {
        packs.writeOutsideEveryPack(name, content);
    }

    /** Checks a field of the last response body against the semantic version pattern the contract declares. */
    @Then("the field {string} of the response body is a semantic version")
    public void semanticVersionField(String field) throws Exception {
        assertThat(JSON.readTree(http.body()).path(field).asString()).matches(SEMVER);
    }
}
