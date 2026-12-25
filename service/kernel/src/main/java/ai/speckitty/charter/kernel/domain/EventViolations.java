package ai.speckitty.charter.kernel.domain;

import java.util.List;
import java.util.Set;

/**
 * The two event violations the composition judges (ADR-0051 decisions 6, 7 and 9), which it carries in a
 * {@code pack_unreadable}: a composing read is refused by the packs as they are, but a write that proposes them, a
 * registration or an activation write that names other packs, is refused {@code validation_failed}: what the request
 * asked for does not compose, and no pack is unreadable.
 */
public final class EventViolations {

    /** An {@code emit} that names no single entry of an event registry in force. */
    public static final String UNRESOLVED = "event_unresolved";

    /** Two event registries of one compose that claim overlapping namespaces. */
    public static final String NAMESPACE_OVERLAP = "event_namespace_overlap";

    private static final Set<String> CODES = Set.of(UNRESOLVED, NAMESPACE_OVERLAP);

    private EventViolations() {}

    /**
     * Whether violations are those of event faults alone. A refusal of several faults heads each one's violations with
     * a header of the fault's code at an empty pointer, so one header per event violation is allowed, and no more: a
     * fault of another kind brings a header or a violation of its own.
     *
     * @param violations a {@code pack_unreadable}'s violations
     * @return true when every fault behind them is an event fault
     */
    public static boolean only(List<RefusalViolation> violations) {
        long events = violations.stream()
                .filter(violation -> CODES.contains(violation.code()))
                .count();
        long headers = violations.stream().filter(EventViolations::header).count();
        return events > 0 && events + headers == violations.size() && (headers == 0 || headers == events);
    }

    /**
     * A refusal as a write that proposed the packs answers it: a {@code pack_unreadable} of event faults alone is
     * {@code validation_failed} with the same detail, packs and violations; any other refusal is itself.
     *
     * @param refused the refusal of the compose
     * @return the refusal the write answers
     */
    public static CharterRefusal asProposed(CharterRefusal refused) {
        if (refused.code() != RefusalCode.PACK_UNREADABLE || !only(refused.violations())) {
            return refused;
        }
        return CharterRefusal.withPacksAndViolations(
                RefusalCode.VALIDATION_FAILED,
                String.valueOf(refused.getMessage()),
                refused.packs(),
                refused.violations().stream()
                        .map(violation -> header(violation)
                                ? new RefusalViolation("", RefusalCode.VALIDATION_FAILED.token(), violation.detail())
                                : violation)
                        .toList());
    }

    private static boolean header(RefusalViolation violation) {
        return violation.pointer().isEmpty() && violation.code().equals(RefusalCode.PACK_UNREADABLE.token());
    }
}
