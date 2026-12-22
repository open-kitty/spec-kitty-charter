package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.Urn;
import java.util.Objects;

/**
 * One version of an artifact that an explicit replacement replaced whole (FR-009, ADR-0059 D3 for the grain, ADR-0095):
 * the artifact, the version in force and the replaced version. There is one record per replaced copy not in force, and
 * its winner side names the copy in force, so a chain of three holders yields two. A contestant copy a settlement
 * displaced has no record (research R3): the winner's provenance shows the settlement.
 *
 * @param urn the artifact
 * @param winner the version in force
 * @param loser the version it replaced
 */
public record LayerOverride(Urn urn, Side winner, Side loser) {

    /**
     * One version of the artifact: the pack that holds it and that pack's level.
     *
     * @param packId the configured identifier of the holding pack
     * @param level the level the pack is configured at
     */
    public record Side(PackIdentifier packId, PackLevel level) {

        /**
         * Checks the fields.
         *
         * @param packId the holding pack
         * @param level its level
         */
        public Side {
            Objects.requireNonNull(packId, "packId");
            Objects.requireNonNull(level, "level");
        }
    }

    /**
     * Checks the fields.
     *
     * @param urn the artifact
     * @param winner the version in force
     * @param loser the version it replaced
     */
    public LayerOverride {
        Objects.requireNonNull(urn, "urn");
        Objects.requireNonNull(winner, "winner");
        Objects.requireNonNull(loser, "loser");
    }
}
