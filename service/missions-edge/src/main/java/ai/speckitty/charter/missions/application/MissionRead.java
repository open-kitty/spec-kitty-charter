package ai.speckitty.charter.missions.application;

import java.util.Objects;
import java.util.Optional;

/**
 * Which mission-type read under an activation asks for the winner, and its step or skeleton: the representation whose
 * tag the activations port answers (#821).
 *
 * @param kind the read
 * @param member the step or the skeleton; empty for the type's own read
 */
public record MissionRead(Kind kind, Optional<String> member) {

    /** The mission-type reads under an activation. */
    public enum Kind {
        /** {@code getEffectiveMissionType}. */
        TYPE,
        /** {@code getEffectiveMissionStep}. */
        STEP,
        /** {@code getEffectiveMissionSkeleton}. */
        SKELETON
    }

    /** The type's own read. */
    public static final MissionRead TYPE = new MissionRead(Kind.TYPE, Optional.empty());

    /**
     * Checks the parts: a member exactly for a step or a skeleton.
     *
     * @param kind the read
     * @param member the step or skeleton
     */
    public MissionRead {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(member, "member");
        if (member.isPresent() == (kind == Kind.TYPE)) {
            throw new IllegalArgumentException(kind + " takes a member exactly when it reads a step or skeleton");
        }
    }

    /**
     * The read of one step.
     *
     * @param stepId the step
     * @return the read
     */
    public static MissionRead step(String stepId) {
        return new MissionRead(Kind.STEP, Optional.of(stepId));
    }

    /**
     * The read of one skeleton.
     *
     * @param name the skeleton's name
     * @return the read
     */
    public static MissionRead skeleton(String name) {
        return new MissionRead(Kind.SKELETON, Optional.of(name));
    }
}
