package ai.speckitty.charter.missions.application;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.Objects;

/**
 * A step enhancement in force under an activation that adds lifecycle guards to the mission type's work-package
 * lifecycle (ADR-0089 decision 11), with the configured pack that holds its winning copy: its guards resolve in that
 * pack's {@code depends_on} closure.
 *
 * @param pack the configured identifier of the pack that holds the winning copy
 * @param guards its id, its pack's name and its {@code add_lifecycle_guards}
 */
public record EnhancementInForce(PackIdentifier pack, ResolvedDefinition.EnhancementGuards guards) {

    /**
     * Checks the parts.
     *
     * @param pack the pack
     * @param guards the guards
     */
    public EnhancementInForce {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(guards, "guards");
    }
}
