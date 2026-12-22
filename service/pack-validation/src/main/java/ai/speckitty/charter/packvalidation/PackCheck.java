package ai.speckitty.charter.packvalidation;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.domain.PackReading;
import ai.speckitty.charter.packs.domain.PackReadout;
import ai.speckitty.charter.packs.domain.PackRoot;
import ai.speckitty.charter.packs.domain.PackVerdict;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Validate mode, the validation edge (#554, FR-005, S2, S6): it reads a pack once through the domain port
 * {@link PackReading} and maps every finding of the readout's rationale with the classification of every file
 * ({@link PackVerdicts}).
 *
 * <p>The readout's rationale is the storage edge's verdict of the read: the read faults, the registration's
 * composition and, when those pass, the manifest gate. So validate mode finds every fault a registration finds, in the
 * same code and words. A pack is a pack: where it is deployed decides nothing, so validate mode judges no placement
 * (ADR-0095). It names the packs domain and the kernel only (C-003): a composition root supplies the reading.
 *
 * <p>The pack is assembled under one registered id (#583, D2b): the id its caller names, or, when the caller names none,
 * the name of its directory. A name that is not a pack id is one {@code pack_id_invalid} violation at the pack, and the
 * pack is not assembled.
 */
public final class PackCheck {

    private final PackReading reading;

    /**
     * Validate mode over a reading.
     *
     * @param reading the port that reads one pack root once
     */
    public PackCheck(PackReading reading) {
        this.reading = Objects.requireNonNull(reading, "reading");
    }

    /**
     * One pack checked: the readout of its one read and the verdict validate mode gives it (#478, T010). The pack-set
     * check takes the pack's composition facts from the same readout, so a pack is never read twice.
     *
     * @param readout what the one read of the pack returned
     * @param verdict validate mode's verdict of that read
     */
    public record Checked(PackReadout readout, PackVerdict verdict) {
        /**
         * Checks the fields.
         *
         * @param readout the readout
         * @param verdict the verdict
         */
        public Checked {
            Objects.requireNonNull(readout, "readout");
            Objects.requireNonNull(verdict, "verdict");
        }
    }

    /**
     * Checks one pack: the pack is read once, every rule runs, and the readout is kept beside the verdict.
     *
     * @param root the pack to check
     * @return the readout and validate mode's verdict of it
     */
    public Checked check(PackRoot root) {
        PackReadout read = reading.read(root);
        return new Checked(read, PackVerdicts.of(read.files(), read.rationale()));
    }

    /**
     * Validates the pack in a directory, assembled under the registered id its caller names (#583, D2b), whatever the
     * directory is called.
     *
     * @param packId the registered id the pack is assembled under
     * @param directory the pack's directory
     * @return the classification of every file and every finding, in precedence order; a pack with no finding is
     *     valid
     */
    public PackVerdict validate(PackIdentifier packId, Path directory) {
        Objects.requireNonNull(packId, "packId");
        return validate(new PackRoot(packId.value(), directory.toString()));
    }

    /**
     * Validates one pack, assembled under its root's name: the pack is read once and every rule runs ({@link #check}'s
     * verdict).
     *
     * @param root the pack to validate
     * @return the classification of every file and every finding, in precedence order; a pack with no finding is
     *     valid
     */
    public PackVerdict validate(PackRoot root) {
        return check(root).verdict();
    }
}
