package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.packs.application.PackRegistrationService.ReadUpload;
import ai.speckitty.charter.packs.domain.PackReading;
import java.util.Objects;

/**
 * A pack tree made the tree the service would hold of it (ADR-0093): read once and judged
 * ({@link PackRegistrationService#readUpload}), the files the read lists as not held removed (FR-005), and the manifest
 * derived from the read stamped over it (#110). The revision of what is left is the one a registration of the tree
 * stores. A registration applies it to its upload, and the heal of the version history to a copy of a stored pack
 * ({@code infra.storage.CanonicalRevision}), so uploading a pack's files gives the revision the history recorded for
 * them.
 */
public final class PackCanonicalForm {

    private final PackReading reading;
    private final WholePackWriteStore.Loader loader;

    /**
     * The canonical form over the registration's reader and loader.
     *
     * @param reading the one reader
     * @param loader assembles the read, removes the files not held and stamps the manifest
     */
    public PackCanonicalForm(PackReading reading, WholePackWriteStore.Loader loader) {
        this.reading = Objects.requireNonNull(reading, "reading");
        this.loader = Objects.requireNonNull(loader, "loader");
    }

    /**
     * Makes a tree canonical in place.
     *
     * @param packId the name the pack is read as
     * @param staged the tree, changed in place
     * @return the read, what the tree holds and its diagnostics
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal {@code VALIDATION_FAILED} with a violation per fault,
     *     {@code name_mismatch}, or {@code PACK_UNREADABLE} when the tree cannot be changed
     */
    public ReadUpload apply(String packId, StagedPack staged) {
        ReadUpload read = PackRegistrationService.readUpload(reading, loader, packId, staged);
        // The files the read lists as not held leave the staged tree before its revision and the commit (FR-005).
        loader.removeNotHeld(staged, read.read().notHeld());
        // #110: the manifest the service will hold is derived from the tree and stamped before the revision.
        loader.stampManifest(staged, read.read());
        return read;
    }
}
