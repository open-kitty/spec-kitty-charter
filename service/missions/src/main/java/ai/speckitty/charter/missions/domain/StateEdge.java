package ai.speckitty.charter.missions.domain;

import java.util.Objects;

/**
 * The {@code transition: {from, to}} a step's move, an added guard or an enhancement's added lifecycle guard addresses
 * (ADR-0089 decisions 4 and 6): two single states of the referenced lifecycle, never {@code "*"}. It covers every
 * lifecycle edge from {@code from} to {@code to}, whatever its event, once {@code "*"} and {@code from} lists are
 * expanded.
 *
 * @param from the state the edges leave
 * @param to the state they enter
 */
public record StateEdge(String from, String to) {

    /**
     * Checks the parts.
     *
     * @param from the source state
     * @param to the target state
     * @throws IllegalArgumentException when either is {@code "*"}
     */
    public StateEdge {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (TransitionSource.EveryNonTerminal.SPELLING.equals(from)
                || TransitionSource.EveryNonTerminal.SPELLING.equals(to)) {
            throw new IllegalArgumentException("a transition address names single states, never *");
        }
    }

    /**
     * A short name for messages.
     *
     * @return {@code <from> -> <to>}
     */
    public String describe() {
        return from + " -> " + to;
    }
}
