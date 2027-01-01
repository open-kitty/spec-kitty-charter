package ai.speckitty.charter.missions.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * Where an expected artifact's path starts when it is not the mission's own directory (ADR-0106): a closed list,
 * versioned with the contract. It names a logical place; on which branch and in which checkout it is looked for is the
 * executor's. The mission-type schema's {@code base} {@code enum} and the served ones are this list, pinned equal by a
 * parity test.
 */
public enum ArtifactBase {
    /** The root of the project. */
    PROJECT("project");

    private final String id;

    ArtifactBase(String id) {
        this.id = id;
    }

    /**
     * The token as authored and served.
     *
     * @return the token
     */
    public String id() {
        return id;
    }

    /**
     * The base a token names.
     *
     * @param id the authored token
     * @return the base, or empty when the list holds no such token
     */
    public static Optional<ArtifactBase> fromId(String id) {
        return Arrays.stream(values()).filter(value -> value.id.equals(id)).findFirst();
    }
}
