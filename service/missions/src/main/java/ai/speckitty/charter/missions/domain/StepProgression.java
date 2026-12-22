package ai.speckitty.charter.missions.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What a step declares about progression: its Mission-level {@code transitions} (ADR-0050 decision 8), the Work
 * Package moves it performs ({@code work_package_moves}, ADR-0089 decision 4) and the Work Package states that
 * complete it ({@code completes_when.work_packages_in}, ADR-0089 decision 5). Each is empty when not declared.
 *
 * <p>A declared move says which activity performs it; it does not make the move legal, and it does not restrict
 * when the move may be performed (ADR-0089 open question 2, as ruled).
 *
 * @param transitions the Mission-level transitions, in authored order
 * @param workPackageMoves the moves, in authored order, each once
 * @param completesWhen the states every Work Package must be in for the step to be left, in authored order; empty
 *     when the step states no such condition
 */
public record StepProgression(
        List<StepTransition> transitions, List<StateEdge> workPackageMoves, List<String> completesWhen) {

    /** A step that declares nothing about progression. */
    public static final StepProgression NONE = new StepProgression(List.of(), List.of(), List.of());

    /**
     * Checks the parts and copies the lists.
     *
     * @param transitions the transitions
     * @param workPackageMoves the moves
     * @param completesWhen the completion states
     * @throws IllegalArgumentException when a move stands twice, or a completion state stands twice
     */
    public StepProgression {
        transitions = List.copyOf(transitions);
        workPackageMoves = List.copyOf(workPackageMoves);
        completesWhen = List.copyOf(completesWhen);
        if (new HashSet<>(workPackageMoves).size() != workPackageMoves.size()) {
            throw new IllegalArgumentException("a step declares each work-package move once");
        }
        if (Set.copyOf(completesWhen).size() != completesWhen.size()) {
            throw new IllegalArgumentException("a completes_when state stands once");
        }
    }

    /**
     * Whether the step declares anything that needs a work-package lifecycle.
     *
     * @return {@code true} when it declares moves or a completion condition
     */
    public boolean needsLifecycle() {
        return !workPackageMoves.isEmpty() || !completesWhen.isEmpty();
    }

    /**
     * Whether the step declares nothing about progression.
     *
     * @return {@code true} when every part is empty
     */
    public boolean isEmpty() {
        return transitions.isEmpty() && workPackageMoves.isEmpty() && completesWhen.isEmpty();
    }
}
