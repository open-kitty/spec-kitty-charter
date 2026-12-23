package ai.speckitty.charter.missions.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.validation.ConstraintBreachException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A mission type's work-package lifecycle reference and its steps' progression (ADR-0089 decisions 1 to 7; ADR-0050
 * decisions 8 to 11): what the domain holds, and the invariants it guards whatever the store let through.
 */
@DisplayName("A mission type's work-package lifecycle and step progression (ADR-0089, ADR-0050 decisions 8 to 11)")
class StepProgressionTest {

    private static final PackIdentifier PACK = new PackIdentifier("foundation");
    private static final WorkPackageLifecycle LIFECYCLE =
            new WorkPackageLifecycle(LifecycleReference.parse("work-package"), List.of());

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

    private static StepProgression transitions(StepTransition... transitions) {
        return new StepProgression(List.of(transitions), List.of(), List.of());
    }

    private static StepProgression moves(StateEdge... moves) {
        return new StepProgression(List.of(), List.of(moves), List.of());
    }

    private static MissionType.Builder type() {
        return MissionType.builder()
                .id(new MissionTypeIdentifier("research"))
                .packId(PACK)
                .schemaVersion("1.0")
                .title("Research")
                .description("Conduct research.");
    }

    @Test
    @DisplayName("a type without a work-package lifecycle has none, and its steps declare nothing by default")
    void absentMeansNone() {
        MissionType type = type().step(step("a", StepProgression.NONE)).build();

        assertThat(type.workPackageLifecycle()).isEmpty();
        assertThat(type.steps().getFirst().progression().isEmpty()).isTrue();
    }

    @Test
    @DisplayName("a transition goes to a step of the type, an on-demand one included, or to end; elsewhere is refused")
    void transitionsGoToAStepOrEnd() {
        StepTransition back = new StepTransition("a", Optional.of("again"), List.of());
        assertThatCode(() -> type().step(
                                step("a", transitions(back, new StepTransition("end", Optional.empty(), List.of()))))
                        .onDemandStep(step("c", StepProgression.NONE))
                        .build())
                .doesNotThrowAnyException();
        assertThatCode(() -> type().step(step("a", transitions(new StepTransition("c", Optional.empty(), List.of()))))
                        .onDemandStep(step("c", StepProgression.NONE))
                        .build())
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> type().step(
                                step("a", transitions(new StepTransition("nowhere", Optional.empty(), List.of()))))
                        .build())
                .isInstanceOf(ConstraintBreachException.class)
                .hasMessageContaining("goes to a step of the type or to end");
    }

    @Test
    @DisplayName("end is reserved: no step, on-demand or not, is named end (ADR-0050 decision 11)")
    void endIsReserved() {
        assertThatThrownBy(() -> type().step(step("end", StepProgression.NONE)).build())
                .isInstanceOf(ConstraintBreachException.class)
                .hasMessageContaining("reserved terminal");
        assertThatThrownBy(() -> type().step(step("a", StepProgression.NONE))
                        .onDemandStep(step("end", StepProgression.NONE))
                        .build())
                .isInstanceOf(ConstraintBreachException.class)
                .hasMessageContaining("reserved terminal");
    }

    @Test
    @DisplayName("an on-demand step declares no transitions, but may declare moves")
    void onDemandStepsDeclareNoTransitions() {
        assertThatThrownBy(() -> type().step(step("a", StepProgression.NONE))
                        .onDemandStep(step("c", transitions(new StepTransition("a", Optional.empty(), List.of()))))
                        .build())
                .isInstanceOf(ConstraintBreachException.class)
                .hasMessageContaining("on-demand step declares no transitions");
        assertThatCode(() -> type().workPackageLifecycle(LIFECYCLE)
                        .step(step("a", StepProgression.NONE))
                        .onDemandStep(step("c", moves(new StateEdge("in_progress", "blocked"))))
                        .build())
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("two transitions of one step on one event are a guard-selected branch, not refused")
    void twoTransitionsOnOneEventAreABranch() {
        assertThatCode(() -> type().step(step(
                                "a",
                                transitions(
                                        new StepTransition("b", Optional.empty(), List.of()),
                                        new StepTransition("end", Optional.empty(), List.of()))))
                        .step(step("b", StepProgression.NONE))
                        .build())
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("moves or a completion condition need a work-package lifecycle (ADR-0089 decision 7)")
    void movesNeedALifecycle() {
        StepProgression completion = new StepProgression(List.of(), List.of(), List.of("done"));
        for (StepProgression needs : List.of(moves(new StateEdge("planned", "in_progress")), completion)) {
            assertThatThrownBy(() -> type().step(step("a", needs)).build())
                    .isInstanceOf(ConstraintBreachException.class)
                    .hasMessageContaining("only in a mission type with a work_package_lifecycle");
            assertThatCode(() -> type().workPackageLifecycle(LIFECYCLE)
                            .step(step("a", needs))
                            .build())
                    .doesNotThrowAnyException();
        }
    }

    @Test
    @DisplayName("a step declares each move once, and each completion state once")
    void movesAndCompletionStatesStandOnce() {
        StateEdge move = new StateEdge("planned", "in_progress");
        assertThatThrownBy(() -> new StepProgression(List.of(), List.of(move, move), List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("each work-package move once");
        assertThatThrownBy(() -> new StepProgression(List.of(), List.of(), List.of("done", "done")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("completes_when state stands once");
    }

    @Test
    @DisplayName("a transition address names single states, never *; an added-guards entry names a guard")
    void edgesAreSingleStates() {
        assertThatThrownBy(() -> new StateEdge("*", "canceled")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AddedGuards(new StateEdge("a", "b"), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("a lifecycle reference reads <id> and <pack>::lifecycle:<id>, and writes back as read")
    void lifecycleReferencesParse() {
        LifecycleReference bare = LifecycleReference.parse("work-package");
        LifecycleReference qualified = LifecycleReference.parse("foundation::lifecycle:work-package");

        assertThat(bare.crossPack()).isFalse();
        assertThat(qualified.pack()).contains("foundation");
        assertThat(qualified.spelling()).isEqualTo("foundation::lifecycle:work-package");
        assertThatThrownBy(() -> LifecycleReference.parse("foundation::guard:work-package"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LifecycleReference.parse("Work_Package")).isInstanceOf(IllegalArgumentException.class);
    }
}
