package ai.speckitty.charter.missions.infra.packs;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.missions.application.EnhancementInForce;
import ai.speckitty.charter.missions.application.MissionTypeHolding;
import ai.speckitty.charter.missions.application.ResolvedDefinition;
import ai.speckitty.charter.missions.application.ResolvedDefinition.ResolvedGuardEntry;
import ai.speckitty.charter.missions.application.ResolvedDefinition.ResolvedStepTransition;
import ai.speckitty.charter.missions.application.ResolvedDefinition.ResolvedTransition;
import ai.speckitty.charter.missions.domain.AddedGuards;
import ai.speckitty.charter.missions.domain.GuardEntry;
import ai.speckitty.charter.missions.domain.GuardReference;
import ai.speckitty.charter.missions.domain.StateEdge;
import ai.speckitty.charter.packs.application.ConsistentRead;
import ai.speckitty.charter.packs.application.MissionTypeHoldingRead;
import ai.speckitty.charter.packs.application.PackRevision;
import ai.speckitty.charter.packs.examples.ExamplePacks;
import ai.speckitty.charter.packs.infra.storage.DomainRepositoryService;
import ai.speckitty.charter.packs.infra.storage.FileSystemPackSources;
import ai.speckitty.charter.packs.infra.storage.PackLocation;
import ai.speckitty.charter.packs.infra.storage.YamlSerializationStrategy;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The resolved definition a mission-type read serves (ADR-0089 decision 11), read by the adapter over the production
 * store from the baseline example pack, whose {@code software-dev} references its work-package lifecycle, adds guards to
 * two of its edges, and declares step transitions. The expectations follow the pack's files.
 */
@DisplayName("The mission-type read serves the resolved definition of the example software-dev (ADR-0089 d11)")
class PacksMissionTypesDefinitionTest {

    private static final PackIdentifier BUILT_IN = new PackIdentifier("baseline");
    private static final String TYPE = "software-dev";

    private final PacksMissionTypes adapter = new PacksMissionTypes(reads());

    private static MissionTypeHoldingRead reads() {
        List<PackLocation> locations = List.of(
                new PackLocation("baseline", ExamplePacks.packsDirectory().resolve("baseline")));
        DomainRepositoryService store = new DomainRepositoryService(() -> locations, new YamlSerializationStrategy());
        return new MissionTypeHoldingRead(
                store,
                store,
                new ConsistentRead(new FileSystemPackSources(() -> locations)),
                store,
                pack -> PackRevision.compute(List.of(pack.value())),
                store);
    }

    @Test
    @DisplayName("the lifecycle is resolved in its pack, its outcomes kept, its edges expanded with every guard entry")
    void theLifecycleIsResolvedWithEveryGuardEntryOfEachEdge() {
        ResolvedDefinition definition = adapter.revised(BUILT_IN, TYPE).value().definition();

        assertThat(definition.pack()).isEqualTo("baseline");
        ResolvedDefinition.ResolvedLifecycle lifecycle = definition.lifecycle().orElseThrow();
        assertThat(lifecycle.ref()).isEqualTo("work-package");
        assertThat(lifecycle.pack()).isEqualTo("baseline");
        assertThat(lifecycle.lifecycle().states())
                .filteredOn(state -> state.outcome().isPresent())
                .extracting(state -> state.id() + "=" + state.outcome().orElseThrow())
                .containsExactly("done=complete", "canceled=abandoned");

        assertThat(edge(lifecycle, "for_review", "done").guards())
                .as("the lifecycle's own entry, then the type's add_guards")
                .extracting(entry -> entry.guard() + "/" + entry.source().kind() + "/" + entry.blocking())
                .containsExactly(
                        "subtasks-ready/LIFECYCLE/true",
                        "review-independent/LIFECYCLE/true",
                        "spec-kitty-pre-review/MISSION_TYPE/true");
        assertThat(edge(lifecycle, "for_review", "done").guards().get(1).config())
                .as("the review-independence entry's separation rule is served as authored (#897)")
                .contains(ConfigValue.of(Map.of(
                        "separation", List.of(List.of("role"), List.of("profile", "tool")),
                        "reviewer_events", List.of("approve"),
                        "implementer_events", List.of("claim", "next"))));
        ResolvedGuardEntry blockReasons =
                edge(lifecycle, "in_progress", "blocked").guards().getFirst();
        assertThat(blockReasons.guard()).isEqualTo("traceability-ready");
        assertThat(blockReasons.blocking()).isFalse();
        assertThat(blockReasons.config()).contains(ConfigValue.of(Map.of("carrier", "block-reasons.yaml")));
        assertThat(lifecycle.transitions())
                .filteredOn(transition -> transition.to().equals("canceled"))
                .as("'*' is every non-terminal state other than the target")
                .extracting(ResolvedTransition::from)
                .containsExactlyInAnyOrder("planned", "in_progress", "for_review", "blocked");
        assertThat(edge(lifecycle, "planned", "in_progress").event()).isEqualTo("claim");
        assertThat(edge(lifecycle, "in_progress", "for_review").event())
                .as("an edge with no event is taken on next")
                .isEqualTo("next");

        assertThat(definition.guards())
                .as("every guard named, in the order of first mention, with its pack")
                .extracting(guard -> guard.pack() + "::" + guard.guard().id())
                .containsExactly(
                        "baseline::spec-kitty-pre-review",
                        "baseline::subtasks-ready",
                        "baseline::traceability-ready",
                        "baseline::review-independent");
    }

    @Test
    @DisplayName("each step of steps has its effective transitions, authored or implicit; an on-demand step none")
    void eachStepHasItsEffectiveTransitions() {
        MissionTypeHolding holding = adapter.revised(BUILT_IN, TYPE).value();
        Map<String, List<ResolvedStepTransition>> steps = holding.definition().stepTransitions();

        assertThat(steps.keySet())
                .containsExactlyElementsOf(
                        holding.type().steps().stream().map(step -> step.id()).toList());
        assertThat(steps.get("analyze"))
                .extracting(t -> t.to() + "/" + t.event() + "/" + t.implicit())
                .containsExactly("implement/next/false", "plan/replan/false");
        assertThat(steps.get("specify"))
                .extracting(t -> t.to() + "/" + t.event() + "/" + t.implicit())
                .containsExactly("plan/next/true");
        ResolvedStepTransition accepted = steps.get("accept").getFirst();
        assertThat(accepted.to()).isEqualTo("end");
        assertThat(accepted.event()).isEqualTo("accepted");
        assertThat(accepted.guards())
                .extracting(entry -> entry.guard() + "/" + entry.source().kind() + "/" + entry.blocking())
                .containsExactly("subtasks-ready/MISSION_TYPE/true", "traceability-ready/MISSION_TYPE/false");
        assertThat(steps).doesNotContainKey("retrospect");
    }

    @Test
    @DisplayName("under an activation, the guards an enhancement in force adds follow the type's on their edge")
    void anEnhancementInForceAddsItsGuardsToTheirEdge() {
        EnhancementInForce enhancement = enhancement("subtasks-ready");

        ResolvedDefinition definition =
                adapter.holding(BUILT_IN, TYPE, List.of(enhancement), List.of()).definition();

        assertThat(edge(definition.lifecycle().orElseThrow(), "for_review", "done")
                        .guards())
                .extracting(entry -> entry.guard() + "/" + entry.source().kind() + "/"
                        + entry.source().id())
                .containsExactly(
                        "subtasks-ready/LIFECYCLE/work-package",
                        "review-independent/LIFECYCLE/work-package",
                        "spec-kitty-pre-review/MISSION_TYPE/software-dev",
                        "subtasks-ready/STEP_ENHANCEMENT/review-gate");
        assertThat(adapter.revised(BUILT_IN, TYPE).value().definition())
                .as("the pack read adds no enhancement")
                .isNotEqualTo(definition);
    }

    @Test
    @DisplayName("a reference that no longer resolves is pack_unreadable, and no partial definition is served")
    void aReferenceThatDoesNotResolveIsPackUnreadable() {
        CharterRefusal refused = catchThrowableOfType(
                CharterRefusal.class,
                () -> adapter.holding(BUILT_IN, TYPE, List.of(enhancement("no-such-guard")), List.of()));

        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(refused.getMessage()).contains("no-such-guard").contains("does not resolve");
    }

    private static EnhancementInForce enhancement(String guard) {
        return new EnhancementInForce(
                BUILT_IN,
                new ResolvedDefinition.EnhancementGuards(
                        "review-gate",
                        "baseline",
                        List.of(new AddedGuards(
                                new StateEdge("for_review", "done"),
                                List.of(new GuardEntry(
                                        GuardReference.parse(guard), Optional.empty(), Optional.empty()))))));
    }

    private static ResolvedTransition edge(ResolvedDefinition.ResolvedLifecycle lifecycle, String from, String to) {
        return lifecycle.transitions().stream()
                .filter(transition ->
                        transition.from().equals(from) && transition.to().equals(to))
                .findFirst()
                .orElseThrow();
    }
}
