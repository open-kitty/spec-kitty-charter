package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import java.util.Objects;

/**
 * ADR-0065 D3: a built-in pack is read-only; only org and project packs are written. This is the one place the rule is
 * stated, with its one answer, {@code 409 registration_conflict}. The {@link MutabilityCheck} the service wires judges
 * it for every write into a stored pack (the per-artifact and relationship writes and both {@code DELETE}s), since every
 * such write consults that check; the whole-pack registration judges it at its identity step and the uninstall before
 * its revision, where they answered it before the check existed, so their answers keep their order.
 */
public final class ReadOnlyLevel {

    /** What the refused write would have done, as the refusal's detail names it. */
    public enum Write {
        /** A whole-pack registration. */
        REGISTERED("registered"),
        /** The removal of a whole pack. */
        REMOVED("removed"),
        /** A write into a stored pack: an artifact or a relationship registered, replaced or removed. */
        CHANGED("changed");

        private final String verb;

        Write(String verb) {
            this.verb = verb;
        }
    }

    private ReadOnlyLevel() {}

    /**
     * Refuses a write into a pack at the built-in level.
     *
     * @param level the level the pack is served at, or, for a registration, the level the staged pack declares
     * @param write what the write would do
     * @throws CharterRefusal {@link RefusalCode#REGISTRATION_CONFLICT} (409) when the level is built-in
     */
    public static void require(PackLevel level, Write write) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(write, "write");
        if (level == PackLevel.BUILT_IN) {
            throw new CharterRefusal(
                    RefusalCode.REGISTRATION_CONFLICT,
                    "A built-in pack is read-only; only org and project packs are " + write.verb + ".");
        }
    }
}
