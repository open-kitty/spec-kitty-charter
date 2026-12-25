package ai.speckitty.charter.missions.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.groups.Tuple.tuple;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.missions.application.ResolvedDefinition.ActionKind;
import ai.speckitty.charter.missions.application.ResolvedDefinition.EnhancementGuards;
import ai.speckitty.charter.missions.application.ResolvedDefinition.ResolvedAction;
import ai.speckitty.charter.missions.application.ResolvedDefinition.ResolvedGuard;
import ai.speckitty.charter.missions.application.ResolvedDefinition.ResolvedGuardEntry;
import ai.speckitty.charter.missions.application.ResolvedDefinition.ResolvedStepTransition;
import ai.speckitty.charter.missions.application.ResolvedDefinition.ResolvedTransition;
import ai.speckitty.charter.missions.application.ResolvedDefinition.SourceKind;
import ai.speckitty.charter.missions.domain.AddedGuards;
import ai.speckitty.charter.missions.domain.AssetReference;
import ai.speckitty.charter.missions.domain.ExecutorAction;
import ai.speckitty.charter.missions.domain.GuardEntry;
import ai.speckitty.charter.missions.domain.GuardReference;
import ai.speckitty.charter.missions.domain.Lifecycle;
import ai.speckitty.charter.missions.domain.LifecycleAction;
import ai.speckitty.charter.missions.domain.LifecycleIdentifier;
import ai.speckitty.charter.missions.domain.LifecycleReference;
import ai.speckitty.charter.missions.domain.LifecycleState;
import ai.speckitty.charter.missions.domain.LifecycleTransition;
import ai.speckitty.charter.missions.domain.MissionStep;
import ai.speckitty.charter.missions.domain.MissionType;
import ai.speckitty.charter.missions.domain.MissionTypeIdentifier;
import ai.speckitty.charter.missions.domain.StateEdge;
import ai.speckitty.charter.missions.domain.StepProgression;
import ai.speckitty.charter.missions.domain.StepTransition;
import ai.speckitty.charter.missions.domain.TransitionSource;
import ai.speckitty.charter.missions.domain.WorkPackageLifecycle;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The definition a mission-type read serves (ADR-0089 decision 11): the lifecycle's edges expanded with every guard
 * entry that applies, each from its source; each step's effective transitions, implicit ones included; and the guards
 * named, once each.
 */
@DisplayName("The resolved definition a mission-type read serves (ADR-0089 decision 11)")
class ResolvedDefinitionTest {

    private static final PackIdentifier FOUNDATION = new PackIdentifier("foundation");

    private static GuardEntry entry(String ref) {
        return new GuardEntry(GuardReference.parse(ref), Optional.empty(), Optional.empty());
    }

    /**
     * planned -> doing (guarded by ready), doing -> done (landed, requiring release-manager), and * -> canceled
     * (requiring operator).
     */
    private static final Lifecycle WORK_PACKAGE = new Lifecycle(
            new LifecycleIdentifier("wp"),
            FOUNDATION,
            "1.0",
            "Work package",
            Optional.empty(),
            "planned",
            List.of(
                    new LifecycleState("planned", "Planned", Optional.empty(), Optional.empty()),
                    new LifecycleState("doing", "Doing", Optional.empty(), Optional.empty()),
                    new LifecycleState("done", "Done", Optional.empty(), Optional.of(true)),
                    new LifecycleState("canceled", "Canceled", Optional.empty(), Optional.of(true))),
            List.of(
                    new LifecycleTransition(
                            new TransitionSource.One("planned"),
                            "doing",
                            Optional.of("claim"),
                            List.of(entry("ready")),
                            List.of(),
                            Optional.empty()),
                    new LifecycleTransition(
                            new TransitionSource.One("doing"),
                            "done",
                            Optional.empty(),
                            List.of(),
                            List.of(new LifecycleAction.Executor(ExecutorAction.LAND, Optional.empty())),
                            Optional.of("release-manager")),
                    new LifecycleTransition(
                            new TransitionSource.EveryNonTerminal(),
                            "canceled",
                            Optional.of("cancel"),
                            List.of(),
                            List.of(
                                    new LifecycleAction.Run(AssetReference.parse("asset:notify"), Optional.empty()),
                                    new LifecycleAction.Run(
                                            AssetReference.parse("tools::asset:archive"), Optional.empty())),
                            Optional.of("operator"))));

    private static GuardDefinition guard(String id) {
        return new GuardDefinition(
                id,
                id,
                Optional.empty(),
                "guard/1",
                "builtin:review-ref",
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty());
    }

    /** Guards resolve by id in the pack that holds them: foundation for bare and foundation-qualified ids. */
    private static final ResolvedDefinition.GuardLookup GUARDS = (writer, reference) ->
            Optional.of(new ResolvedGuard(reference.pack().orElse(writer), guard(reference.id())));

    private static MissionStep step(String id, StepProgression progression) {
        return new MissionStep(
                id,
                id,
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                Optional.empty(),
                List.of(),
                List.of(),
                List.of(),
                progression);
    }

    private static MissionType type() {
        return MissionType.builder()
                .id(new MissionTypeIdentifier("rx"))
                .packId(new PackIdentifier("topic"))
                .schemaVersion("1.0")
                .title("Rx")
                .description("A type.")
                .workPackageLifecycle(new WorkPackageLifecycle(
                        LifecycleReference.parse("foundation::lifecycle:wp"),
                        List.of(new AddedGuards(
                                new StateEdge("planned", "doing"), List.of(entry("foundation::guard:ready"))))))
                .step(step(
                        "implement",
                        new StepProgression(List.of(), List.of(new StateEdge("planned", "doing")), List.of())))
                .step(step(
                        "review",
                        new StepProgression(
                                List.of(
                                        new StepTransition(
                                                "implement",
                                                Optional.of("rework"),
                                                List.of(entry("foundation::guard:review"))),
                                        new StepTransition("end", Optional.empty(), List.of())),
                                List.of(),
                                List.of("done", "canceled"))))
                .build();
    }

    @Test
    @DisplayName("the lifecycle's edges are expanded, * included, each with the lifecycle's and the type's guards")
    void theLifecycleIsExpandedWithItsGuards() {
        ResolvedDefinition definition = ResolvedDefinition.of(
                type(),
                "topic",
                Optional.of(Map.entry("foundation", WORK_PACKAGE)),
                GUARDS,
                ResolvedDefinition.EventLookup.NONE,
                List.of());

        assertThat(definition.lifecycle()).hasValueSatisfying(lifecycle -> {
            assertThat(lifecycle.ref()).isEqualTo("foundation::lifecycle:wp");
            assertThat(lifecycle.pack()).isEqualTo("foundation");
            assertThat(lifecycle.transitions())
                    .extracting(ResolvedTransition::from, ResolvedTransition::to, ResolvedTransition::event)
                    .containsExactly(
                            tuple("planned", "doing", "claim"),
                            tuple("doing", "done", StepTransition.NEXT),
                            tuple("planned", "canceled", "cancel"),
                            tuple("doing", "canceled", "cancel"));
            assertThat(lifecycle.transitions().getFirst().guards())
                    .extracting(
                            ResolvedGuardEntry::guard, entry -> entry.source().kind(), ResolvedGuardEntry::blocking)
                    .containsExactly(
                            tuple("ready", SourceKind.LIFECYCLE, true), tuple("ready", SourceKind.MISSION_TYPE, true));
        });
        assertThat(definition.guards()).extracting(guard -> guard.guard().id()).containsExactly("ready", "review");
    }

    @Test
    @DisplayName("each edge carries its transition's authority, * included, and linkingOnly keeps it (ADR-0097 d2)")
    void eachEdgeCarriesItsAuthority() {
        ResolvedDefinition definition = ResolvedDefinition.of(
                type(),
                "topic",
                Optional.of(Map.entry("foundation", WORK_PACKAGE)),
                GUARDS,
                ResolvedDefinition.EventLookup.NONE,
                List.of());

        List<ResolvedTransition> edges = definition.lifecycle().orElseThrow().transitions();
        List<ResolvedTransition> linked = definition
                .linkingOnly(Map.of("notify", "other"))
                .lifecycle()
                .orElseThrow()
                .transitions();
        for (List<ResolvedTransition> read : List.of(edges, linked)) {
            assertThat(read)
                    .extracting(ResolvedTransition::from, ResolvedTransition::to, ResolvedTransition::authority)
                    .containsExactly(
                            tuple("planned", "doing", Optional.empty()),
                            tuple("doing", "done", Optional.of("release-manager")),
                            tuple("planned", "canceled", Optional.of("operator")),
                            tuple("doing", "canceled", Optional.of("operator")));
        }
    }

    @Test
    @DisplayName(
            "each edge carries its transition's actions in order, * included, a bare run asset the lifecycle's pack's")
    void eachEdgeCarriesItsActions() {
        ResolvedDefinition definition = ResolvedDefinition.of(
                type(),
                "topic",
                Optional.of(Map.entry("foundation", WORK_PACKAGE)),
                GUARDS,
                ResolvedDefinition.EventLookup.NONE,
                List.of());

        List<ResolvedTransition> edges = definition.lifecycle().orElseThrow().transitions();
        assertThat(edges.get(0).actions()).isEmpty();
        assertThat(edges.get(1).actions())
                .extracting(
                        ResolvedAction::kind,
                        ResolvedAction::executorAction,
                        action -> action.source().kind())
                .containsExactly(tuple(ActionKind.EXECUTOR_ACTION, Optional.of("land"), SourceKind.LIFECYCLE));
        for (ResolvedTransition canceled : List.of(edges.get(2), edges.get(3))) {
            assertThat(canceled.actions())
                    .extracting(ResolvedAction::kind, ResolvedAction::assetPack, ResolvedAction::assetId)
                    .containsExactly(
                            tuple(ActionKind.RUN, Optional.of("foundation"), Optional.of("notify")),
                            tuple(ActionKind.RUN, Optional.of("tools"), Optional.of("archive")));
        }
    }

    @Test
    @DisplayName("every step of steps carries its effective transitions; one authoring none has its implicit next")
    void everyStepCarriesItsEffectiveTransitions() {
        ResolvedDefinition definition = ResolvedDefinition.of(
                type(),
                "topic",
                Optional.of(Map.entry("foundation", WORK_PACKAGE)),
                GUARDS,
                ResolvedDefinition.EventLookup.NONE,
                List.of());

        assertThat(definition.stepTransitions().get("implement"))
                .extracting(ResolvedStepTransition::to, ResolvedStepTransition::event, ResolvedStepTransition::implicit)
                .containsExactly(tuple("review", StepTransition.NEXT, true));
        assertThat(definition.stepTransitions().get("review"))
                .extracting(ResolvedStepTransition::to, ResolvedStepTransition::event, ResolvedStepTransition::implicit)
                .containsExactly(tuple("implement", "rework", false), tuple("end", StepTransition.NEXT, false));
    }

    @Test
    @DisplayName("an enhancement's lifecycle guards in force join the edges they address, from their own source")
    void enhancementGuardsJoinTheirEdges() {
        EnhancementGuards gate = new EnhancementGuards(
                "gate",
                "org",
                List.of(new AddedGuards(new StateEdge("doing", "canceled"), List.of(entry("static-analysis")))));

        ResolvedDefinition definition = ResolvedDefinition.of(
                type(),
                "topic",
                Optional.of(Map.entry("foundation", WORK_PACKAGE)),
                GUARDS,
                ResolvedDefinition.EventLookup.NONE,
                List.of(gate));

        ResolvedTransition doingToCanceled =
                definition.lifecycle().orElseThrow().transitions().get(3);
        assertThat(doingToCanceled.guards()).singleElement().satisfies(entry -> {
            assertThat(entry.guard()).isEqualTo("static-analysis");
            assertThat(entry.pack())
                    .as("a bare enhancement guard names the enhancing pack")
                    .isEqualTo("org");
            assertThat(entry.source().kind()).isEqualTo(SourceKind.STEP_ENHANCEMENT);
            assertThat(entry.source().id()).isEqualTo("gate");
        });
    }

    @Test
    @DisplayName("a reference that no longer resolves is refused, never served in part")
    void anUnresolvedReferenceIsRefused() {
        assertThatThrownBy(() -> ResolvedDefinition.of(
                        type(), "topic", Optional.empty(), GUARDS, ResolvedDefinition.EventLookup.NONE, List.of()))
                .isInstanceOf(ResolvedDefinition.Unresolved.class);
        assertThatThrownBy(() -> ResolvedDefinition.of(
                        type(),
                        "topic",
                        Optional.of(Map.entry("foundation", WORK_PACKAGE)),
                        (writer, reference) -> Optional.empty(),
                        ResolvedDefinition.EventLookup.NONE,
                        List.of()))
                .isInstanceOf(ResolvedDefinition.Unresolved.class);
    }

    @Test
    @DisplayName("added guards that address no edge, a lifecycle other than the one named, or an enhancement on a type"
            + " without a lifecycle are refused: no guard is dropped unseen")
    void nothingTheDefinitionWritesIsDroppedUnseen() {
        EnhancementGuards offEdge = new EnhancementGuards(
                "gate",
                "org",
                List.of(new AddedGuards(new StateEdge("done", "planned"), List.of(entry("static-analysis")))));
        assertThatThrownBy(() -> ResolvedDefinition.of(
                        type(),
                        "topic",
                        Optional.of(Map.entry("foundation", WORK_PACKAGE)),
                        GUARDS,
                        ResolvedDefinition.EventLookup.NONE,
                        List.of(offEdge)))
                .isInstanceOf(ResolvedDefinition.Unresolved.class)
                .hasMessageContaining("done -> planned");

        Lifecycle other = new Lifecycle(
                new LifecycleIdentifier("other"),
                FOUNDATION,
                "1.0",
                "Other",
                Optional.empty(),
                "planned",
                WORK_PACKAGE.states(),
                WORK_PACKAGE.transitions());
        assertThatThrownBy(() -> ResolvedDefinition.of(
                        type(),
                        "topic",
                        Optional.of(Map.entry("foundation", other)),
                        GUARDS,
                        ResolvedDefinition.EventLookup.NONE,
                        List.of()))
                .isInstanceOf(ResolvedDefinition.Unresolved.class)
                .hasMessageContaining("foundation::lifecycle:wp");

        MissionType bare = MissionType.builder()
                .id(new MissionTypeIdentifier("bare"))
                .packId(new PackIdentifier("topic"))
                .schemaVersion("1.0")
                .title("Bare")
                .description("A type without a lifecycle.")
                .step(step("work", StepProgression.NONE))
                .build();
        EnhancementGuards onEdge = new EnhancementGuards(
                "gate",
                "org",
                List.of(new AddedGuards(new StateEdge("doing", "done"), List.of(entry("static-analysis")))));
        assertThatThrownBy(() -> ResolvedDefinition.of(
                        bare, "topic", Optional.empty(), GUARDS, ResolvedDefinition.EventLookup.NONE, List.of(onEdge)))
                .isInstanceOf(ResolvedDefinition.Unresolved.class)
                .hasMessageContaining("names no work_package_lifecycle");
    }
}
