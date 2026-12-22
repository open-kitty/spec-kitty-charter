package ai.speckitty.charter.routing.application;

import java.util.Objects;

/**
 * The routing catalog in force that answered a recommendation: its id, and the pack and level that hold the winner.
 *
 * @param id the catalog's id
 * @param packId the configured id of the pack that holds it
 */
public record ModelRecommendationCatalog(String id, String packId) {

    /**
     * Checks the fields.
     *
     * @param id the id
     * @param packId the pack
     */
    public ModelRecommendationCatalog {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(packId, "packId");
    }
}
