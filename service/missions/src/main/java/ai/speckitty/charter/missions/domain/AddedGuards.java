package ai.speckitty.charter.missions.domain;

import java.util.List;
import java.util.Objects;

/**
 * Guards a mission type's {@code work_package_lifecycle.add_guards} entry, or a step enhancement's
 * {@code add_lifecycle_guards} entry, adds to the lifecycle edges from one state to another (ADR-0089 decision 6):
 * add-only, for that mission type only; entries on the same edge combine.
 *
 * @param transition the edges the guards attach to
 * @param guards the guard entries, in authored order, at least one
 */
public record AddedGuards(StateEdge transition, List<GuardEntry> guards) {

    /**
     * Checks the parts and copies the guards.
     *
     * @param transition the edges
     * @param guards the guard entries
     * @throws IllegalArgumentException when no guard entry is given
     */
    public AddedGuards {
        Objects.requireNonNull(transition, "transition");
        guards = List.copyOf(guards);
        if (guards.isEmpty()) {
            throw new IllegalArgumentException("an added-guards entry names at least one guard");
        }
    }
}
