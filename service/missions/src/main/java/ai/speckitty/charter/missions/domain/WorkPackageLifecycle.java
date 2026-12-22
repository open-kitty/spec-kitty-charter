package ai.speckitty.charter.missions.domain;

import java.util.List;
import java.util.Objects;

/**
 * A mission type's {@code work_package_lifecycle} (ADR-0089 decisions 1 and 6): the one lifecycle its Work Packages
 * move along, and the guards the mission type adds to that lifecycle's edges. A mission type without one has no
 * work-package lifecycle; Charter defines no default (decision 2).
 *
 * @param lifecycle the lifecycle referenced
 * @param addGuards the guards the mission type adds, in authored order; empty when none
 */
public record WorkPackageLifecycle(LifecycleReference lifecycle, List<AddedGuards> addGuards) {

    /**
     * Checks the parts and copies the added guards.
     *
     * @param lifecycle the lifecycle reference
     * @param addGuards the added guards
     */
    public WorkPackageLifecycle {
        Objects.requireNonNull(lifecycle, "lifecycle");
        addGuards = List.copyOf(addGuards);
    }
}
