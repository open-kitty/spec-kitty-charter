package ai.speckitty.charter.packs.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * The closed list of built-in guards (ADR-0054 decision 6, open question 1 as ruled 2026-11-02): the checks a client's
 * own code implements, named {@code builtin:<id>} in a guard's {@code implemented_by}. Each is one or more of core's
 * lane predicates ({@code status/wp_state.py}) or its one registered gate. The list is versioned with the contract, and
 * {@code guard.schema.json} spells the same ids; a client refuses an id it does not know.
 */
public enum BuiltinGuard {
    /** The transition's context is complete: an actor, a workspace context, and a reason where the edge needs one. */
    TRANSITION_CONTEXT_COMPLETE,
    /** The work package's dependencies are ready. */
    DEPENDENCY_READY,
    /** The subtasks are complete and implementation evidence is present. */
    IMPLEMENTATION_READY,
    /** A review approved the work: reviewer approval, the review result and its consistency. */
    REVIEW_APPROVED,
    /**
     * The reviewers of the subject's recorded history are separated from its implementers, under the separation rule
     * the entry's config states (ADR-0054, Amendment 2026-12-26). Its config schema is the packs contract's.
     */
    REVIEW_INDEPENDENT("builtin-review-independent.config.schema.json"),
    /** A review reference is present, as a move back from review needs. */
    REVIEW_REF,
    /** Core's pre-review gate: the configured tests pass on the changed files. */
    SPEC_KITTY_PRE_REVIEW;

    private final @Nullable String configSchemaFile;

    BuiltinGuard() {
        this(null);
    }

    BuiltinGuard(@Nullable String configSchemaFile) {
        this.configSchemaFile = configSchemaFile;
    }

    /**
     * The file under the packs contract's {@code interfaces/} that holds the built-in's config schema, when the
     * contract, not the pack, owns it. A guard implemented by such a built-in declares no {@code config_schema}, and
     * every entry's config is checked against this one.
     *
     * @return the file name, for example {@code builtin-review-independent.config.schema.json}; empty when the
     *     built-in has no contract config schema
     */
    public Optional<String> configSchemaFile() {
        return Optional.ofNullable(configSchemaFile);
    }

    /**
     * The keys of the built-in's contract config that name transition events, which Charter checks against the events
     * the guarded subject takes (ADR-0054, Amendment 2026-12-26).
     *
     * @return the keys, in the contract's order; empty when the built-in's config names no event
     */
    public List<String> configEventKeys() {
        return this == REVIEW_INDEPENDENT
                ? List.of("reviewer_events", "implementer_events", "since_events")
                : List.of();
    }

    /**
     * The id after {@code builtin:}.
     *
     * @return the kebab-case id, for example {@code review-ref}
     */
    public String id() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * Looks a built-in up by its id.
     *
     * @param id an id, for example {@code dependency-ready}
     * @return the built-in; empty when the id is not on the list
     */
    public static Optional<BuiltinGuard> fromId(String id) {
        return Arrays.stream(values()).filter(b -> b.id().equals(id)).findFirst();
    }
}
