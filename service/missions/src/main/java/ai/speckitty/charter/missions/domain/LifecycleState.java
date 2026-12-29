package ai.speckitty.charter.missions.domain;

import java.util.Objects;
import java.util.Optional;

/**
 * One state of a {@link Lifecycle}.
 *
 * @param id the state's id
 * @param title the state's title
 * @param description the state's description, when stated
 * @param terminal whether the state ends the machine, as authored, when stated
 * @param outcome the terminal outcome the state declares, an author-defined identifier, when stated: what ending in it
 *     means, known without its name (ADR-0089 decision 12, as answered by the Architect's ruling of 22 December 2026).
 *     It establishes no fulfilment, and no universal vocabulary applies
 * @param incorporation what the state declares about incorporating the work package's contribution, when stated
 *     (ADR-0099). It says nothing about whether the work ended or whether anything was incorporated; absent, the
 *     lifecycle declares nothing, which is no permission to incorporate
 */
public record LifecycleState(
        String id,
        String title,
        Optional<String> description,
        Optional<Boolean> terminal,
        Optional<String> outcome,
        Optional<Incorporation> incorporation) {

    /**
     * Checks the parts.
     *
     * @param id the id
     * @param title the title
     * @param description the description, possibly empty
     * @param terminal the terminal flag, possibly empty
     * @param outcome the outcome, possibly empty
     * @param incorporation the declaration about incorporation, possibly empty
     * @throws IllegalArgumentException when a state that is not terminal declares an outcome
     */
    public LifecycleState {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(terminal, "terminal");
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(incorporation, "incorporation");
        if (outcome.isPresent() && !terminal.orElse(false)) {
            throw new IllegalArgumentException("only a terminal state declares an outcome");
        }
    }

    /**
     * A state that declares no outcome and nothing about incorporation.
     *
     * @param id the id
     * @param title the title
     * @param description the description, possibly empty
     * @param terminal the terminal flag, possibly empty
     */
    public LifecycleState(String id, String title, Optional<String> description, Optional<Boolean> terminal) {
        this(id, title, description, terminal, Optional.empty(), Optional.empty());
    }

    /**
     * Whether no transition leaves the state.
     *
     * @return {@code true} when the state is declared {@code terminal: true}
     */
    public boolean isTerminal() {
        return terminal.orElse(false);
    }
}
