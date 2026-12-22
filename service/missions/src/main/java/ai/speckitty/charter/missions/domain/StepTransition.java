package ai.speckitty.charter.missions.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A Mission-level transition a step declares (ADR-0050 decision 8): to another step of the type, or to the reserved
 * terminal {@value #END}, on an event, behind guards. When a step declares transitions it declares all its outgoing
 * ones; a step that declares none goes to the next step in the list, and the last to {@value #END} (decisions 9 and
 * 10). It carries no action (the operator, 22 December 2026: "guards but no actions").
 *
 * @param to the step id it enters, or {@value #END}
 * @param event the triggering event, a free token the client interprets, when stated; absent counts as {@value #NEXT}
 * @param guards the guards it names, in order
 */
public record StepTransition(String to, Optional<String> event, List<GuardEntry> guards) {

    /** The reserved terminal of the Mission-level progression, refused as a step id (ADR-0050 decision 11). */
    public static final String END = "end";

    /** The event an absent {@code event} counts as (ADR-0050 decision 8). */
    public static final String NEXT = "next";

    /**
     * Checks the parts and copies the guards.
     *
     * @param to the target
     * @param event the event, possibly empty
     * @param guards the guard entries
     */
    public StepTransition {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(event, "event");
        guards = List.copyOf(guards);
    }

    /**
     * The event, with the default applied.
     *
     * @return the stated event, or {@value #NEXT}
     */
    public String effectiveEvent() {
        return event.orElse(NEXT);
    }

    /**
     * Whether the transition ends the Mission-level progression.
     *
     * @return {@code true} when it goes to {@value #END}
     */
    public boolean toEnd() {
        return END.equals(to);
    }
}
