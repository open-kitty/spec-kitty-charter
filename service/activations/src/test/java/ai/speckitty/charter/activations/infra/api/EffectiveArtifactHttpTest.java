package ai.speckitty.charter.activations.infra.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import ai.speckitty.charter.activations.application.FakeAvailablePacks;
import ai.speckitty.charter.activations.domain.ArtifactNodeFacts;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.ClosureSnapshots;
import ai.speckitty.charter.activations.domain.EffectiveArtifactRead;
import ai.speckitty.charter.activations.domain.EffectiveSet.Policy;
import ai.speckitty.charter.activations.domain.EffectiveSet.Reason;
import ai.speckitty.charter.activations.domain.EffectiveSet.State;
import ai.speckitty.charter.activations.domain.GovernanceFacts;
import ai.speckitty.charter.activations.domain.MergedSnapshot;
import ai.speckitty.charter.activations.domain.MergedSnapshot.ArtifactState;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.activations.infra.storage.InMemoryActivationRepository;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * {@code getEffectiveArtifactMeta} as the controller serves it over HTTP (WP06): the winner with its pack and state,
 * its links, the verified fingerprint and the strong tag; the {@code 304}; the refusals in their order; a kind that is
 * no slug as a {@code 400} without a code.
 *
 * <p>An {@code agent_profile} is answered like any other kind: the governance the session holds for a profile is served
 * by the profile's own effective read and never rendered here.
 */
class EffectiveArtifactHttpTest {

    private static final String BASE = "/api/v1/activations/a-1";
    private static final ArtifactRef D = new ArtifactRef(ArtifactKind.DIRECTIVE, "D");
    private static final ArtifactRef P = new ArtifactRef(ArtifactKind.AGENT_PROFILE, "P");
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final InMemoryActivationRepository repository = new InMemoryActivationRepository();
    private FakeAvailablePacks packs;
    private MockMvc mvc;

    @BeforeEach
    void setUp() throws Exception {
        packs = new FakeAvailablePacks(ClosureSnapshots.snapshot()
                .pack("fixture", "1.0.0")
                .held(ArtifactKind.DIRECTIVE, "D")
                .held(ArtifactKind.AGENT_PROFILE, "P")
                .fingerprint("sha256:source")
                .closureFingerprint("sha256:closure")
                .build());
        Map<ArtifactRef, MergedSnapshot.Winner> winners = new LinkedHashMap<>();
        winners.put(D, new MergedSnapshot.Winner("fixture", Policy.OPEN, Optional.empty()));
        winners.put(P, new MergedSnapshot.Winner("fixture", Policy.OPEN, Optional.empty()));
        packs.merged(new MergedSnapshot(winners, List.of(), List.of(), Map.of()));
        Map<ArtifactRef, ArtifactState> states = new LinkedHashMap<>();
        for (ArtifactRef ref : List.of(D, P)) {
            states.put(
                    ref,
                    new ArtifactState(
                            ref, State.ACTIVE, Reason.SELECTED, false, List.of(), List.of(), Optional.empty()));
        }
        packs.resolves(
                query -> new InForceAnswer(states, List.of(), List.of(), List.of(), List.of(), List.of(), Map.of()));
        packs.winners(ask -> Optional.of(new EffectiveArtifactRead(
                entity(ask.kind(), ask.id()),
                "fixture",
                ask.kind() == ArtifactKind.AGENT_PROFILE
                        ? Optional.of(new GovernanceFacts(P, List.of(), List.of()))
                        : Optional.empty(),
                ArtifactNodeFacts.NONE)));
        mvc = StandaloneActivationMvc.over(repository, packs);
        MockHttpServletResponse created = send(put(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"schemaVersion\": 2, \"packs\": [{\"packId\": \"fixture\"}],"
                        + " \"selected\": {\"directive\": [\"D\"], \"agent_profile\": [\"P\"]}}"));
        assertThat(created.getStatus()).as(created.getContentAsString()).isEqualTo(201);
    }

    private static CharterArtifact entity(ArtifactKind kind, String id) {
        return new CharterArtifact() {
            @Override
            public ArtifactKind kind() {
                return kind;
            }

            @Override
            public PackIdentifier packId() {
                return new PackIdentifier("fixture");
            }

            @Override
            public String localId() {
                return id;
            }

            @Override
            public Optional<String> schemaVersion() {
                return Optional.empty();
            }

            @Override
            public String label() {
                return id;
            }

            @Override
            public Optional<String> description() {
                return Optional.empty();
            }
        };
    }

    private MockHttpServletResponse send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request).andReturn().getResponse();
    }

    private static JsonNode body(MockHttpServletResponse response) throws Exception {
        return JSON.readTree(response.getContentAsString());
    }

    @Test
    void theWinnerIsAnsweredWithItsFactsItsLinksTheFingerprintAndAStrongTag() throws Exception {
        MockHttpServletResponse response = send(get(BASE + "/artifacts/directive/D/meta"));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getHeaders("Charter-Source-Fingerprint")).containsExactly("sha256:source");
        assertThat(response.getHeader("ETag")).matches("\"sha256:[0-9a-f]{64}\"");
        JsonNode body = body(response);
        assertThat(body.get("activationId").asString()).isEqualTo("a-1");
        assertThat(body.get("governanceFingerprint").asString()).isEqualTo("sha256:closure");
        assertThat(body.get("kind").asString()).isEqualTo("directive");
        assertThat(body.get("artifactId").asString()).isEqualTo("D");
        assertThat(body.get("packId").asString()).isEqualTo("fixture");
        assertThat(body.has("level"))
                .as("the read names the pack, not a level (DC-23)")
                .isFalse();
        assertThat(body.get("state").asString()).isEqualTo("active");
        assertThat(body.get("policy").asString()).isEqualTo("open");
        assertThat(body.get("reason").asString()).isEqualTo("selected");
        assertThat(body.get("required").asBoolean()).isFalse();
        assertThat(body.get("_links").get("self").get("href").asString())
                .isEqualTo(BASE + "/artifacts/directive/D/meta");
        assertThat(body.get("_links").get("artifact").get("href").asString())
                .isEqualTo("/api/v1/packs/fixture/artifacts/directive/D");
        assertThat(body.get("_links").get("up").get("href").asString()).isEqualTo(BASE);
        assertThat(body.propertyNames()).doesNotContain("satisfiedBy", "suggestion", "directive");
    }

    @Test
    void aMatchingIfNoneMatchIs304AndAnotherTagIs200() throws Exception {
        String etag = send(get(BASE + "/artifacts/directive/D/meta")).getHeader("ETag");

        MockHttpServletResponse notModified =
                send(get(BASE + "/artifacts/directive/D/meta").header("If-None-Match", etag));
        assertThat(notModified.getStatus()).isEqualTo(304);
        assertThat(notModified.getHeader("ETag")).isEqualTo(etag);
        assertThat(notModified.getContentAsString()).isEmpty();
        assertThat(notModified.getHeader("Charter-Source-Fingerprint")).isNull();

        assertThat(send(get(BASE + "/artifacts/agent_profile/P/meta").header("If-None-Match", etag))
                        .getStatus())
                .isEqualTo(200);
    }

    @Test
    void aKindThatIsNoSlugIsA400WithoutACode() throws Exception {
        MockHttpServletResponse response = send(get(BASE + "/artifacts/Directive/D/meta"));

        assertThat(response.getStatus()).isEqualTo(400);
        assertThat(body(response).propertyNames()).doesNotContain("code");
    }

    @Test
    void theRefusalsAreJudgedInOrderAndAnswered404WithTheirCode() throws Exception {
        assertRefused(get("/api/v1/activations/nope/artifacts/procedure/D/meta"), "activation_not_found");
        assertRefused(get(BASE + "/artifacts/template/D/meta"), "kind_not_found");
        assertRefused(get(BASE + "/artifacts/directive/GHOST/meta"), "artifact_not_found");
        assertRefused(get(BASE + "/artifacts/directive/GHOST/meta").header("If-None-Match", "*"), "artifact_not_found");
    }

    private void assertRefused(MockHttpServletRequestBuilder request, String code) throws Exception {
        MockHttpServletResponse response = send(request);

        assertThat(response.getStatus()).as(code).isEqualTo(404);
        assertThat(body(response).get("code").asString()).isEqualTo(code);
    }

    @Test
    void aStaleReadIsAnsweredWithItsOwnCodeAndNothingPartial() throws Exception {
        packs.winners(ask -> {
            throw new CharterRefusal(RefusalCode.STALE_INPUT, "The packs changed.");
        });

        MockHttpServletResponse response = send(get(BASE + "/artifacts/directive/D/meta"));

        assertThat(response.getStatus()).isEqualTo(500);
        assertThat(body(response).get("code").asString()).isEqualTo("stale_input");
        assertThat(response.getHeader("Charter-Source-Fingerprint")).isNull();
    }

    @Test
    void anAgentProfileIsAnsweredAsAWinnerOnlyAndTheGovernanceTheSessionHoldsIsNeverRendered() throws Exception {
        MockHttpServletResponse response = send(get(BASE + "/artifacts/agent_profile/P/meta"));

        assertThat(response.getStatus()).isEqualTo(200);
        JsonNode body = body(response);
        assertThat(body.get("kind").asString()).isEqualTo("agent_profile");
        assertThat(body.get("_links").get("artifact").get("href").asString())
                .isEqualTo("/api/v1/packs/fixture/artifacts/agent_profile/P");
        assertThat(body.propertyNames())
                .as("the standing carries neither the profile nor its governance")
                .doesNotContain("agentProfile", "governance", "directive");
        assertThat(packs.effectiveAsks()).hasSize(1);
    }
}
