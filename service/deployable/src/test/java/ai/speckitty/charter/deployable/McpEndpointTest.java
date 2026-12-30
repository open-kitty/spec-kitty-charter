package ai.speckitty.charter.deployable;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.packs.examples.ExamplePacks;
import ai.speckitty.charter.packs.infra.storage.ConfigRoot;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** The MCP endpoint over the real server, the guard included (ADR-0105): a tool answers what the REST read answers. */
@SpringBootTest(classes = CharterServiceApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class McpEndpointTest {

    private static final ObjectMapper JSON = new ObjectMapper();
    private static final String FULL = "0123456789abcdef0123456789abcdef0123";
    private static final String READER = "reader-6789abcdef0123456789abcdef0123";
    private static final String ACTIVATION_READER = "activation-abcdef0123456789abcdef0123";
    private static final String PUBLISHER = "publisher-9abcdef0123456789abcdef0123";

    @TempDir
    private static Path root;

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void aServiceWithOnePackAndScopedTokens(DynamicPropertyRegistry registry) throws IOException {
        ExamplePacks.copyOf(ExamplePacks.BASELINE, Files.createDirectories(root.resolve(ConfigRoot.PACKS)));
        registry.add("charter.config-root", () -> root.toString());
        registry.add("charter.token", () -> FULL);
        registry.add(
                "charter.scoped-tokens",
                () -> entry("reader", READER, "offering:read activation:read") + ";"
                        + entry("activation-reader", ACTIVATION_READER, "activation:read") + ";"
                        + entry("publisher", PUBLISHER, "offering:publish"));
    }

    private static String entry(String name, String token, String scopes) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return name + " sha256:" + HexFormat.of().formatHex(digest) + " " + scopes;
        } catch (java.security.NoSuchAlgorithmException missing) {
            throw new AssertionError(missing);
        }
    }

    @BeforeEach
    void anActivation() throws Exception {
        HttpResponse<String> created = send(FULL, "PUT", "/api/v1/activations/a-1", """
                {"schemaVersion": 2, "packs": [{"packId": "baseline"}],
                 "selected": {"tactic": ["stopping-conditions"], "mission_type": ["software-dev"]}}""", Map.of());
        assertThat(created.statusCode()).as(created.body()).isIn(200, 201);
    }

    @Test
    void aClientIsToldTheFourToolsAndThatTheyOnlyRead() throws Exception {
        JsonNode initialized = rpc(READER, "initialize", """
                {"protocolVersion": "2025-06-18", "capabilities": {}, "clientInfo": {"name": "t", "version": "0"}}""");
        assertThat(initialized.at("/result/instructions").asString("")).contains("get_guidance");

        JsonNode tools = rpc(READER, "tools/list", "{}").at("/result/tools");
        assertThat(tools.findValuesAsString("name"))
                .containsExactlyInAnyOrder("list_activations", "get_guidance", "read_item", "list_items");
        assertThat(tools)
                .allSatisfy(
                        tool -> assertThat(tool.at("/annotations/readOnlyHint").asBoolean(false))
                                .isTrue());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        list_activations | {}                                                  | /activations
        get_guidance     | {"activation": "a-1", "step": null, "environment": null, "includeText": null} | /activations/a-1/context?include=title&include=not_listed
        get_guidance     | {"activation": "a-1", "missionType": "software-dev", "step": "implement", "includeText": true} | /activations/a-1/context?missionType=software-dev&action=implement&include=title&include=not_listed&include=body
        list_items       | {"activation": "a-1", "kind": "tactic", "pageSize": 2} | /activations/a-1/artifacts?kind=tactic&include=title&pageSize=2
        list_items       | {"activation": "a-1", "title": "conditions STOPPING"} | /activations/a-1/artifacts?title=stopping%20conditions&include=title
        list_items       | {"pack": "baseline", "kind": "tactic"}              | /packs/baseline/artifacts?kind=tactic
        list_items       | {"pack": "baseline", "title": "stopping"}           | /packs/baseline/artifacts?title=stopping
        read_item        | {"pack": "baseline", "kind": "tactic", "id": "stopping-conditions"} | /packs/baseline/artifacts/tactic/stopping-conditions
        """)
    void aToolAnswersWhatTheRestReadAnswers(String tool, String arguments, String read) throws Exception {
        HttpResponse<String> rest = send(READER, "GET", "/api/v1" + read, null, Map.of());
        assertThat(rest.statusCode()).as(rest.body()).isEqualTo(200);

        assertThat(answer(READER, tool, arguments, false)).isEqualTo(withoutLinks(JSON.readTree(rest.body())));
    }

    @Test
    void anItemIsReadWithHowItStandsWhetherOrNotItIsInForce() throws Exception {
        JsonNode inForce = answer(
                READER,
                "read_item",
                "{\"activation\":\"a-1\",\"kind\":\"tactic\",\"id\":\"stopping-conditions\"}",
                false);
        assertThat(inForce.at("/standing/state").asString("")).isEqualTo("active");
        assertThat(inForce.at("/item/id").asString("")).isEqualTo("stopping-conditions");

        JsonNode reference = answer(
                READER,
                "read_item",
                "{\"activation\":\"a-1\",\"kind\":\"tactic\",\"id\":\"eisenhower-prioritisation\"}",
                false);
        assertThat(reference.at("/standing/state").asString("")).isEqualTo("inactive");
        assertThat(reference.at("/item/id").asString("")).isEqualTo("eisenhower-prioritisation");

        // A kind with an effective read of its own is read there whatever its state, so without a scope for packs.
        for (String item : List.of(
                "\"kind\":\"mission_type\",\"id\":\"software-dev\"",
                "\"kind\":\"agent_profile\",\"id\":\"python-pedro\"")) {
            JsonNode own = answer(ACTIVATION_READER, "read_item", "{\"activation\":\"a-1\"," + item + "}", false);
            assertThat(own.path("item").isEmpty()).as(item).isFalse();
        }
    }

    @Test
    void anItemAndItsStandingAreReadForTheSameCircumstances() throws Exception {
        HttpResponse<String> created = send(FULL, "PUT", "/api/v1/activations/a-2", """
                {"schemaVersion": 2, "packs": [{"packId": "baseline"}],
                 "selected": {"agent_profile": ["python-pedro"]}}""", Map.of());
        assertThat(created.statusCode()).as(created.body()).isIn(200, 201);
        String item = "{\"activation\":\"a-2\",\"kind\":\"agent_profile\",\"id\":\"python-pedro\",\"environment\":";

        JsonNode python = answer(READER, "read_item", item + "[\"language:python\"]}", false);
        JsonNode java = answer(READER, "read_item", item + "[\"language:java\"]}", false);

        assertThat(python.at("/item/applicability").isMissingNode()).isFalse();
        assertThat(python.at("/item/applicability")).isEqualTo(python.at("/standing/applicability"));
        assertThat(java.at("/item/applicability"))
                .isEqualTo(java.at("/standing/applicability"))
                .isNotEqualTo(python.at("/item/applicability"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"get_guidance", "list_items"})
    void aMissingActivationIsAnErrorThatSaysWhereToFindOne(String tool) throws Exception {
        assertThat(errorText(READER, tool, "{}")).contains("activation").contains("list_activations");
    }

    @Test
    void aRefusalOfTheReadIsAToolErrorWithItsCode() throws Exception {
        assertThat(answer(READER, "get_guidance", "{\"activation\":\"unknown\"}", true)
                        .path("code")
                        .asString(""))
                .isEqualTo("activation_not_found");
        assertThat(errorText(READER, "get_guidance", "{\"activation\":\"a-1\",\"profile\":\"x\"}"))
                .contains("`profile` is no argument");
        assertThat(errorText(READER, "get_guidance", "{\"activation\":\"a-1\",\"environment\":\"language:java\"}"))
                .contains("`environment` is a list");
    }

    @Test
    void eachToolNeedsTheScopeOfItsRead() throws Exception {
        answer(ACTIVATION_READER, "get_guidance", "{\"activation\":\"a-1\"}", false);
        JsonNode standing = answer(
                ACTIVATION_READER,
                "read_item",
                "{\"activation\":\"a-1\",\"kind\":\"tactic\",\"id\":\"stopping-conditions\"}",
                false);
        assertThat(standing.at("/standing/state").asString("")).isEqualTo("active");
        assertThat(standing.at("/itemRefused/detail").asString("")).contains("offering:read");
        JsonNode refused = answer(ACTIVATION_READER, "list_items", "{\"pack\":\"baseline\"}", true);
        assertThat(refused.path("code").asString("")).isEqualTo("scope_missing");
        assertThat(refused.path("detail").asString("")).contains("offering:read");
        assertThat(answer(PUBLISHER, "get_guidance", "{\"activation\":\"a-1\"}", true)
                        .path("code")
                        .asString(""))
                .isEqualTo("scope_missing");
    }

    @Test
    void theGuardStaysInFrontOfTheEndpoint() throws Exception {
        String ping = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}";
        assertThat(send("no-token-of-this-service-0123456789abc", "POST", "/mcp", ping, Map.of())
                        .statusCode())
                .isEqualTo(401);
        assertThat(List.of("Origin", "Sec-Fetch-Site"))
                .allSatisfy(header -> assertThat(send(READER, "POST", "/mcp", ping, Map.of(header, "cross-site"))
                                .statusCode())
                        .as(header)
                        .isEqualTo(403));
        // Only the endpoint itself is open to a scoped token, not its neighbours.
        assertThat(List.of("/mcp/", "/mcp/x", "/%6dcp", "/mcp;x=1"))
                .allSatisfy(path -> assertThat(
                                send(READER, "POST", path, ping, Map.of()).statusCode())
                        .isEqualTo(403));
    }

    @Test
    void aNodeClientIsNoBrowserAtTheEndpointAndStaysOneElsewhere() throws Exception {
        Map<String, String> node = Map.of("Sec-Fetch-Mode", "cors");
        assertThat(send(READER, "POST", "/mcp", "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"ping\"}", node)
                        .statusCode())
                .isEqualTo(200);
        assertThat(send(READER, "GET", "/api/v1/info", null, node).statusCode()).isEqualTo(403);
    }

    private JsonNode answer(String token, String tool, String arguments, boolean error) throws Exception {
        JsonNode result = call(token, tool, arguments);
        assertThat(result.path("isError").asBoolean(false))
                .as(result.toString())
                .isEqualTo(error);
        return JSON.readTree(result.at("/content/0/text").asString(""));
    }

    private String errorText(String token, String tool, String arguments) throws Exception {
        JsonNode result = call(token, tool, arguments);
        assertThat(result.path("isError").asBoolean(false))
                .as(result.toString())
                .isTrue();
        return result.at("/content/0/text").asString("");
    }

    private JsonNode call(String token, String tool, String arguments) throws Exception {
        JsonNode answered = rpc(token, "tools/call", "{\"name\":\"" + tool + "\",\"arguments\":" + arguments + "}");
        assertThat(answered.has("result")).as(answered.toString()).isTrue();
        return answered.path("result");
    }

    private JsonNode rpc(String token, String method, String params) throws Exception {
        HttpResponse<String> response = send(
                token,
                "POST",
                "/mcp",
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"" + method + "\",\"params\":" + params + "}",
                Map.of());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return JSON.readTree(response.body());
    }

    private HttpResponse<String> send(
            String token,
            String method,
            String path,
            @org.jspecify.annotations.Nullable String body,
            Map<String, String> headers)
            throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json, text/event-stream")
                .header("Content-Type", "application/json")
                .method(
                        method,
                        body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        headers.forEach(request::header);
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    private static JsonNode withoutLinks(JsonNode node) {
        if (node instanceof ObjectNode object) {
            object.remove("_links");
        }
        node.forEach(McpEndpointTest::withoutLinks);
        return node;
    }
}
