package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.application.PackRegistrations;
import ai.speckitty.charter.packs.application.PackRevision;
import ai.speckitty.charter.packs.application.PackRevisions;
import ai.speckitty.charter.packs.application.PackVersionHistory;
import ai.speckitty.charter.packs.application.RegistrationState;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * The {@link PackRegistrations} adapter over the version history file ({@link VersionHistoryStore}) and the pack
 * revision (ADR-0093 decision 1). It reads the history first and computes the pack's revision only when the history
 * holds an entry for the version (NFR-002). A set of locations with no writable root keeps no history, so every pack is
 * {@code unrecorded}. A history that cannot be read refuses the read with {@code pack_unreadable}, as the store does: it
 * is never read as empty (decision DC6).
 */
@Service
public final class HistoryRegistrations implements PackRegistrations {

    private final Locations locations;
    private final PackRevisions revisions;

    /**
     * An adapter over the configured locations and the pack revisions.
     *
     * @param locations the configured locations, whose writable root holds the history
     * @param revisions the revisions of the stored packs
     */
    @Autowired
    public HistoryRegistrations(Locations locations, PackRevisions revisions) {
        this.locations = Objects.requireNonNull(locations, "locations");
        this.revisions = Objects.requireNonNull(revisions, "revisions");
    }

    @Override
    public RegistrationState registration(PackIdentifier pack, String packVersion) {
        Objects.requireNonNull(pack, "pack");
        return stateOf(pack, packVersion, () -> revisions.currentRevision(pack));
    }

    @Override
    public RegistrationState registration(PackIdentifier pack, String packVersion, PackRevision revision) {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(revision, "revision");
        return stateOf(pack, packVersion, () -> revision);
    }

    private RegistrationState stateOf(PackIdentifier pack, String packVersion, Supplier<PackRevision> current) {
        Objects.requireNonNull(packVersion, "packVersion");
        Optional<Path> root = locations.writeRoot();
        if (root.isEmpty()) {
            return RegistrationState.unrecorded();
        }
        Optional<PackVersionHistory.Entry> entry =
                PackVersionHistory.registeredFor(new VersionHistoryStore(root.get()).read(pack.value()), packVersion);
        if (entry.isEmpty()) {
            return RegistrationState.unrecorded();
        }
        PackRevision revision = current.get();
        try {
            return RegistrationState.of(revision, entry);
        } catch (IllegalArgumentException notARevision) {
            throw new CharterRefusal(
                    RefusalCode.PACK_UNREADABLE,
                    "The version history of the pack " + pack.value() + " holds an entry for pack_version "
                            + packVersion + " whose revision is not sha256: and 64 hex digits.",
                    notARevision);
        }
    }
}
