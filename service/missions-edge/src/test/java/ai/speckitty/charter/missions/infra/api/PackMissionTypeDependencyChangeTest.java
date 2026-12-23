package ai.speckitty.charter.missions.infra.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.missions.application.EnhancementInForce;
import ai.speckitty.charter.missions.application.GuardDefinition;
import ai.speckitty.charter.missions.application.MissionTypeHolding;
import ai.speckitty.charter.missions.application.MissionTypeReadService;
import ai.speckitty.charter.missions.application.PackMissionTypes;
import ai.speckitty.charter.missions.application.PackRead;
import ai.speckitty.charter.missions.application.ResolvedDefinition;
import ai.speckitty.charter.missions.domain.MissionStep;
import ai.speckitty.charter.missions.domain.MissionType;
import ai.speckitty.charter.missions.domain.MissionTypeIdentifier;
import ai.speckitty.charter.web.DeferredETag;
import ai.speckitty.charter.web.RefusalHandler;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/**
 * The pack-scoped mission-type read after a change in a pack it depends on alone (#821 clarification): the answer
 * carries the definition resolved from that pack (ADR-0089 decision 11), whose change does not move the holding pack's
 * revision, the read's {@code ETag}. The contract makes that tag a concurrency token, not a cache validator: the read
 * takes no {@code If-None-Match} and never answers {@code 304}, so a client holding the earlier tag still gets the
 * current definition.
 */
class PackMissionTypeDependencyChangeTest {

    private static final String PATH = "/api/v1/packs/main/artifacts/mission_type/flow";
    private static final String FINGERPRINT = "sha256:" + "b".repeat(64);
    private static final String REVISION = "sha256:" + "d".repeat(64);
    private static final String ETAG = "\"" + REVISION + "\"";

    /** The title of the guard that the depends-on pack {@code base} holds: the only thing that changes. */
    private final AtomicReference<String> guardTitle = new AtomicReference<>("Review is referenced");

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new MissionTypeController(
                    new MissionTypeReadService(new PackMissionTypes() {
                        @Override
                        public MissionTypeHolding holding(
                                PackIdentifier pack,
                                String type,
                                List<EnhancementInForce> enhancements,
                                List<PackIdentifier> closure) {
                            throw new AssertionError("a pack-scoped read asks for the revised holding");
                        }

                        @Override
                        public PackRead<MissionTypeHolding> revised(PackIdentifier pack, String type) {
                            // the holding pack's revision does not move: only base, a pack it depends on, changed
                            return new PackRead<>(held(pack), FINGERPRINT, REVISION);
                        }
                    }),
                    new MissionLinks("/api/v1")))
            .setControllerAdvice(new RefusalHandler(), new DeferredETag())
            .build();

    @Test
    void aDependencyOnlyChangeKeepsTheTagAndAConditionalReadStillGetsTheCurrentDefinition() throws Exception {
        mvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", ETAG))
                .andExpect(jsonPath("$.missionType.guards[0].title").value("Review is referenced"));

        guardTitle.set("Review is referenced and approved");

        mvc.perform(get(PATH))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", ETAG))
                .andExpect(jsonPath("$.missionType.guards[0].title").value("Review is referenced and approved"));
        mvc.perform(get(PATH).header("If-None-Match", ETAG))
                .andExpect(status().isOk())
                .andExpect(header().string("ETag", ETAG))
                .andExpect(jsonPath("$.missionType.guards[0].title").value("Review is referenced and approved"));
        mvc.perform(get(PATH).header("If-None-Match", "*")).andExpect(status().isOk());
    }

    private MissionTypeHolding held(PackIdentifier pack) {
        MissionType type = MissionType.builder()
                .id(new MissionTypeIdentifier("flow"))
                .packId(pack)
                .schemaVersion("1.0")
                .title("Flow")
                .description("A flow")
                .step(new MissionStep(
                        "work",
                        "Work",
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        List.of(),
                        List.of(),
                        List.of()))
                .build();
        GuardDefinition guard = new GuardDefinition(
                "review-ref",
                guardTitle.get(),
                Optional.empty(),
                "guard/1",
                "builtin:review-ref",
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
        ResolvedDefinition definition = new ResolvedDefinition(
                "main",
                Optional.empty(),
                Map.of("work", List.of(new ResolvedDefinition.ResolvedStepTransition("end", "next", List.of(), true))),
                List.of(new ResolvedDefinition.ResolvedGuard("base", guard)));
        return new MissionTypeHolding(type, List.of(), Map.of(), FINGERPRINT, Set.of(), definition);
    }
}
