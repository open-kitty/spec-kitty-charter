package ai.speckitty.charter.missions.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * One transition of a {@link Lifecycle}: from a source, to a state, on an event (the {@code event} key), behind guards (ADR-0050 decision 17,
 * ADR-0054 decision 2), with what taking it entails (its {@code on_transition} actions, ADR-0096 decision 1), and the kind
 * of authority taking it requires (ADR-0097 decision 2).
 *
 * @param from where the transition leaves from
 * @param to the state it enters
 * @param event the triggering event, a free token the client interprets, when stated
 * @param guards the guards it names, in order
 * @param actions its {@code on_transition} actions, in the order written; empty when it declares none
 * @param authority the role token naming the kind of authority taking it requires, when declared: a kind, never a
 *     holder, resolved by the executor against the activation's authority source
 */
public record LifecycleTransition(
        TransitionSource from,
        String to,
        Optional<String> event,
        List<GuardEntry> guards,
        List<LifecycleAction> actions,
        Optional<String> authority) {

    /**
     * Checks the parts and copies the guards and actions.
     *
     * @param from the source
     * @param to the target state
     * @param event the event, possibly empty
     * @param guards the guard entries
     * @param actions the actions
     * @param authority the authority kind, possibly empty
     */
    public LifecycleTransition {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(event, "event");
        guards = List.copyOf(guards);
        actions = List.copyOf(actions);
        Objects.requireNonNull(authority, "authority");
    }

    /**
     * A short name for messages.
     *
     * @return {@code <from> -> <to>}, with a list joined by commas
     */
    public String describe() {
        String source = switch (from) {
            case TransitionSource.One one -> one.state();
            case TransitionSource.Many many -> String.join(",", many.states());
            case TransitionSource.EveryNonTerminal any -> TransitionSource.EveryNonTerminal.SPELLING;
        };
        return source + " -> " + to;
    }
}
