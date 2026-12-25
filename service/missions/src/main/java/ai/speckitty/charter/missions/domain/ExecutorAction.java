package ai.speckitty.charter.missions.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * The executor actions a lifecycle transition may name (ADR-0096 decisions 3 and 4): a closed list, versioned with the
 * contract, as the {@code builtin:} guards are. The executor performs each with its own code; Charter only checks the
 * name. The lifecycle schema's {@code executor_action} {@code enum} and the served {@code MissionLifecycleAction}'s
 * {@code executorAction} {@code enum} are this list, pinned equal by a parity test.
 */
public enum ExecutorAction {
    /**
     * Land the work package's work. It means what its author declares where it is written, on whichever transition a
     * lifecycle puts it; the states it sits between carry no meaning of their own (Operator, 25 December 2026). The
     * executor performs it and records its outcome truthfully: a failed landing is not recorded as a completed
     * transition.
     */
    LAND("land");

    private final String id;

    ExecutorAction(String id) {
        this.id = id;
    }

    /**
     * The id as authored and served.
     *
     * @return the id
     */
    public String id() {
        return id;
    }

    /**
     * The action an id names.
     *
     * @param id the authored id
     * @return the action, or empty when the list holds no such id
     */
    public static Optional<ExecutorAction> fromId(String id) {
        return Arrays.stream(values()).filter(action -> action.id.equals(id)).findFirst();
    }
}
