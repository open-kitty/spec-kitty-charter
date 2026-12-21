package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Whether a stored pack is the content the service recorded for its {@code pack_version} (ADR-0093 decision 1): derived
 * on read from the version history (IC-16) and the stored revision, and never stored. The registered revision is the
 * revision of the oldest history entry for the stored version ({@link PackVersionHistory#registeredFor}): what the
 * service recorded at the version's registration, or before its first write to a pack placed as files. It says what the
 * service recorded, not whether the pack is an upstream release.
 *
 * @param state the state
 * @param registered the registered revision; empty exactly when the state is {@link State#UNRECORDED}
 */
public record RegistrationState(State state, Optional<PackRevision> registered) {

    /** The three states a stored pack can be in. */
    public enum State {
        /** The history holds no entry for the stored {@code pack_version}: the service has no record of it. */
        UNRECORDED,
        /** The stored revision equals the registered revision. */
        REGISTERED,
        /** The stored revision differs from the registered revision. */
        MODIFIED;

        /**
         * The state's wire token.
         *
         * @return {@code unrecorded}, {@code registered} or {@code modified}
         */
        public String token() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Checks the invariant.
     *
     * @param state the state
     * @param registered the registered revision
     * @throws IllegalArgumentException when the registered revision is absent for a recorded state, or present for an
     *     unrecorded one
     */
    public RegistrationState {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(registered, "registered");
        if ((state == State.UNRECORDED) != registered.isEmpty()) {
            throw new IllegalArgumentException("a registered revision is absent exactly when the state is unrecorded");
        }
    }

    /**
     * The state of a stored pack.
     *
     * @param current the stored pack's revision
     * @param entry the history entry for the stored {@code pack_version} ({@link PackVersionHistory#registeredFor})
     * @return unrecorded without an entry; registered when the entry's revision equals the stored one; modified otherwise
     * @throws IllegalArgumentException when the entry's revision is no revision token
     */
    public static RegistrationState of(PackRevision current, Optional<PackVersionHistory.Entry> entry) {
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(entry, "entry");
        if (entry.isEmpty()) {
            return unrecorded();
        }
        PackRevision registered = PackRevision.ofToken(entry.get().revision());
        return new RegistrationState(
                registered.equals(current) ? State.REGISTERED : State.MODIFIED, Optional.of(registered));
    }

    /**
     * The state of a stored pack, as the pack read and a registration's replace judge it: {@link #of}, with an entry
     * whose revision is no revision token read as a history that cannot be read.
     *
     * @param pack the identifier the pack is configured under, which keys its history
     * @param packVersion the stored {@code pack_version}
     * @param current the stored pack's revision
     * @param entry the history entry for the stored {@code pack_version} ({@link PackVersionHistory#registeredFor})
     * @return the state
     * @throws CharterRefusal {@code PACK_UNREADABLE} when the entry's revision is no revision token
     */
    public static RegistrationState judged(
            PackIdentifier pack, String packVersion, PackRevision current, Optional<PackVersionHistory.Entry> entry) {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(packVersion, "packVersion");
        try {
            return of(current, entry);
        } catch (IllegalArgumentException notARevision) {
            throw new CharterRefusal(
                    RefusalCode.PACK_UNREADABLE,
                    "The version history of the pack " + pack.value() + " holds an entry for pack_version "
                            + packVersion + " whose revision is not sha256: and 64 hex digits.",
                    notARevision);
        }
    }

    /**
     * The state a registration that stores content leaves: a created or replaced pack is the content it recorded.
     *
     * @param revision the revision the registration stored
     * @return registered, at that revision
     */
    public static RegistrationState registeredNow(PackRevision revision) {
        return new RegistrationState(State.REGISTERED, Optional.of(Objects.requireNonNull(revision, "revision")));
    }

    /**
     * The state of a pack whose version the service holds no record of.
     *
     * @return unrecorded, with no registered revision
     */
    public static RegistrationState unrecorded() {
        return new RegistrationState(State.UNRECORDED, Optional.empty());
    }
}
