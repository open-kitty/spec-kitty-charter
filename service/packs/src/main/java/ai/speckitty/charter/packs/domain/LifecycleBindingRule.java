package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.packs.domain.ReferenceFacts.AddedGuardsView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.BindingView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.Edge;
import ai.speckitty.charter.packs.domain.ReferenceFacts.LifecycleView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.StepEdge;
import ai.speckitty.charter.packs.domain.ReferenceFacts.StepState;
import java.util.Optional;

/**
 * Whether a mission type's work-package lifecycle binding fits the lifecycle it names (ADR-0089 decision 7): each move
 * a step declares, and each {@code add_guards} entry, addresses two states of the lifecycle between which it declares
 * an edge, {@code "*"} and {@code from} lists expanded; each {@code completes_when} state is a state of it. The same
 * rule judges a lifecycle in the mission type's own pack, in the pack's closure ({@link ai.speckitty.charter.packs.domain.rules.ReferenceClosure}), and one in
 * another pack, at composition, so one fault is worded the same wherever it is judged.
 *
 * <p>It judges structure only. Whether a move is legal at a given moment, and whether a guard holds, are operational
 * coordination's (ADR-0050 decision 2).
 */
public final class LifecycleBindingRule {

    private LifecycleBindingRule() {}

    /**
     * The first way the binding does not fit the lifecycle, in the order moves, completion, added guards.
     *
     * @param binding the mission type's binding
     * @param lifecycle the lifecycle it names
     * @return the reason, beginning {@code lifecycle '<spelling>'}; empty when the binding fits
     */
    public static Optional<String> fault(BindingView binding, LifecycleView lifecycle) {
        String named = "lifecycle '" + binding.spelling() + "'";
        for (StepEdge move : binding.moves()) {
            Optional<String> fault = edgeFault(move.edge(), lifecycle)
                    .map(why -> named + ": step '" + move.step() + "' declares the move "
                            + move.edge().described() + ", " + why);
            if (fault.isPresent()) {
                return fault;
            }
        }
        for (StepState state : binding.completion()) {
            if (!lifecycle.states().contains(state.state())) {
                return Optional.of(named + ": step '" + state.step() + "' completes_when names '" + state.state()
                        + "', which is not a state of it");
            }
        }
        for (AddedGuardsView added : binding.addGuards()) {
            Optional<String> fault = edgeFault(added.edge(), lifecycle)
                    .map(why -> named + ": add_guards addresses " + added.edge().described() + ", " + why);
            if (fault.isPresent()) {
                return fault;
            }
        }
        return Optional.empty();
    }

    /**
     * Why an address does not fit a lifecycle: a state it does not declare, or no edge between the two.
     *
     * @param edge the address
     * @param lifecycle the lifecycle
     * @return the reason, a clause; empty when the lifecycle declares an edge from {@code from} to {@code to}
     */
    public static Optional<String> edgeFault(Edge edge, LifecycleView lifecycle) {
        for (String state : java.util.List.of(edge.from(), edge.to())) {
            if (!lifecycle.states().contains(state)) {
                return Optional.of("but '" + state + "' is not a state of it");
            }
        }
        return lifecycle.edges().contains(edge)
                ? Optional.empty()
                : Optional.of("but it declares no edge from '" + edge.from() + "' to '" + edge.to() + "'");
    }
}
