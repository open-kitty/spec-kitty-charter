package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.PackIdentifier;

/**
 * The read side of the version history (IC-16) as the pack reads ask it: the registration state of a stored pack
 * (ADR-0093 decision 1), derived on read and never stored. The reads call it inside their own verified read.
 */
public interface PackRegistrations {

    /**
     * No version history: every pack is {@code unrecorded}. It is what a set of locations with no writable root answers,
     * for a read composed without the registry.
     */
    PackRegistrations NONE = new PackRegistrations() {
        @Override
        public RegistrationState registration(PackIdentifier pack, String packVersion) {
            return RegistrationState.unrecorded();
        }

        @Override
        public RegistrationState registration(PackIdentifier pack, String packVersion, PackRevision revision) {
            return RegistrationState.unrecorded();
        }
    };

    /**
     * The registration state of a stored pack as it stands now. The pack's revision is computed only when the history
     * holds an entry for the version (NFR-002).
     *
     * @param pack the identifier the pack is configured under, which keys its history
     * @param packVersion the {@code pack_version} its {@code pack.yaml} declares
     * @return the state
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when the history cannot be
     *     read, or as {@link PackRevisions#currentRevision} refuses
     */
    RegistrationState registration(PackIdentifier pack, String packVersion);

    /**
     * The registration state of a known revision of a pack: what a registration that left the stored pack unchanged
     * answers, without reading the pack again.
     *
     * @param pack the identifier the pack is configured under, which keys its history
     * @param packVersion the {@code pack_version} of that revision
     * @param revision the revision
     * @return the state
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code PACK_UNREADABLE} when the history cannot be
     *     read
     */
    RegistrationState registration(PackIdentifier pack, String packVersion, PackRevision revision);
}
