package org.openkitty.charter.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openkitty.charter.client.api.ActivationApi;
import org.openkitty.charter.client.api.EffectiveMissionTypesApi;
import org.openkitty.charter.client.model.Artifact;
import org.openkitty.charter.client.model.EffectiveArtifact;
import org.openkitty.charter.client.model.EffectiveArtifactRead;
import org.openkitty.charter.client.model.EffectiveArtifactState;

/**
 * A client follows both links of a mission type's item and decodes both answers (#796, ADR-0100): how it
 * stands, by getEffectiveArtifactMeta, and the type itself, by getEffectiveMissionType. The retired generic read shared
 * the second address and could not decode its answer. The Python client follows every link of every kind against the
 * service in {@code scripts/ci/generated-client}.
 */
class EffectiveItemLinksTest {

    private static final String TYPE = "/api/v1/activations/a-1/artifacts/mission_type/software-dev";
    private static final String STANDING = """
            "kind": "mission_type", "artifactId": "software-dev", "packId": "core", "state": "active",
            "required": false, "policy": "open", "reason": "selected\"""";
    private static final String SCOPE = """
            "activationId": "a-1", "revision": "sha256:%1$s", "governanceFingerprint": "sha256:%1$s\"""".formatted("ab".repeat(32));

    private static final Map<String, String> ANSWERS =
            Map.of(TYPE + "/meta", """
            {%s, %s, "_links": {"self": {"href": "%s/meta"}, "effective-artifact": {"href": "%s"}}}""".formatted(SCOPE, STANDING, TYPE, TYPE), TYPE, """
            {"completeness": "complete", "kind": "mission_type", "id": "software-dev", "packId": "core",
             "_links": {"self": {"href": "%s"}, "meta": {"href": "%s/meta"}},
             "missionType": {"id": "software-dev", "schemaVersion": "1.0", "title": "Software Development",
                             "description": "Build software", "requiresSubstantiveSpec": true,
                             "expectedOutputArtifacts": [], "requirementKinds": [], "guards": [], "steps": [],
                             "skeletons": []}}""".formatted(TYPE, TYPE));

    private final List<String> asked = new CopyOnWriteArrayList<>();
    private HttpServer server;
    private ApiClient client;

    @BeforeEach
    void serve() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            asked.add(path);
            String answer = ANSWERS.get(path);
            byte[] body = String.valueOf(answer).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(answer == null ? 404 : 200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        client = new ApiClient();
        client.setBasePath("http://127.0.0.1:" + server.getAddress().getPort() + "/api/v1");
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void bothLinksOfAMissionTypeDecodeByTheOperationThatAnswersThem() throws Exception {
        EffectiveArtifact item = EffectiveArtifact.fromJson("""
                {%s, "_links": {"meta": {"href": "%s/meta"}, "effective-artifact": {"href": "%s"}}}""".formatted(STANDING, TYPE, TYPE));

        EffectiveArtifactRead standing = new ActivationApi(client)
                .getEffectiveArtifactMeta("a-1", item.getKind().getValue(), item.getArtifactId(), null, null);
        Artifact type = new EffectiveMissionTypesApi(client).getEffectiveMissionType("a-1", item.getArtifactId(), null);

        assertThat(asked)
                .containsExactly(
                        item.getLinks().get("meta").getHref(),
                        item.getLinks().get("effective-artifact").getHref());
        assertThat(standing.getState()).isEqualTo(EffectiveArtifactState.ACTIVE);
        assertThat(type.getMissionType().getTitle()).isEqualTo("Software Development");
    }
}
