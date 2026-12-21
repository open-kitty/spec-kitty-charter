package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.packs.application.PackCanonicalForm;
import ai.speckitty.charter.packs.application.PackRevision;
import ai.speckitty.charter.packs.application.StagedPack;
import ai.speckitty.charter.packs.application.WholePackWriteStore;
import ai.speckitty.charter.packs.domain.PackReading;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * The revision a registration of a stored pack's files would have (ADR-0093): the revision the version history records
 * when it heals in the pair of a stored pack whose version it does not know. The live files can differ from what a
 * registration of them stores, because the registration drops the files its read does not hold and stamps the manifest
 * before it digests, and the revision covers the manifest. So the live tree is copied beside the pack and taken through
 * the registration's own steps ({@link PackCanonicalForm}), and the copy is digested. Uploading the
 * same files then gives the recorded revision, and restores the version.
 *
 * <p>A pack that cannot be read has no canonical form: its registration would be refused. The raw revision of the live
 * files is recorded instead ({@link #of}), so the label stays taken (IC-16); only its restorability is lost.
 */
final class CanonicalRevision {

    private final PackCanonicalForm form;

    /**
     * The canonical revision as a registration derives it.
     *
     * @param reading the registration's reader
     * @param loader the registration's loader, which removes the files not held and stamps the manifest
     */
    CanonicalRevision(PackReading reading, WholePackWriteStore.Loader loader) {
        this.form = new PackCanonicalForm(reading, loader);
    }

    /**
     * The revision to record for a stored pack: its canonical revision, or, when it has none, the raw revision of its
     * files.
     *
     * @param live the pack's live directory
     * @param packId the name the pack is stored under, which the registration reads it as
     * @return the revision
     * @throws IOException when not even the raw revision can be computed
     */
    PackRevision of(Path live, String packId) throws IOException {
        Optional<PackRevision> canonical = canonicalOf(live, packId);
        return canonical.isPresent() ? canonical.get() : PackCommitStore.revisionOf(live, packId);
    }

    /**
     * The revision a registration of the live files would store, or empty when the registration would refuse them or
     * they cannot be copied. The copy sits beside the live directory, hidden as a commit's staging copy is, so a crash
     * leaves residue the staging sweep removes; it is deleted either way.
     *
     * @param live the pack's live directory
     * @param packId the name the pack is stored under
     * @return the canonical revision, or empty
     */
    Optional<PackRevision> canonicalOf(Path live, String packId) {
        @Nullable Path copy = null;
        try {
            Path parent = Objects.requireNonNull(live.toAbsolutePath().getParent(), "parent");
            copy = Files.createTempDirectory(parent, ".pack-commit-");
            PackCommitStore.copyTree(live, copy);
            form.apply(packId, new StagedPack(copy));
            return Optional.of(PackCommitStore.revisionOf(copy, packId));
        } catch (IOException | RuntimeException noCanonicalForm) {
            return Optional.empty();
        } finally {
            PackCommitStore.deleteTree(copy);
        }
    }
}
