package ai.speckitty.charter.missions.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * What a lifecycle state declares about incorporating the contribution of a work package that stands in it (ADR-0099):
 * a closed list, versioned with the contract. Charter declares and checks it; the executor incorporates, or does not.
 * The lifecycle schema's {@code incorporation} {@code enum} and the served {@code MissionLifecycleState}'s are this
 * list, pinned equal by a parity test.
 */
public enum Incorporation {
    /** The contribution is not to be incorporated. */
    EXCLUDED("excluded");

    private final String id;

    Incorporation(String id) {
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
     * The declaration a token names.
     *
     * @param id the authored token
     * @return the declaration, or empty when the list holds no such token
     */
    public static Optional<Incorporation> fromId(String id) {
        return Arrays.stream(values()).filter(value -> value.id.equals(id)).findFirst();
    }
}
