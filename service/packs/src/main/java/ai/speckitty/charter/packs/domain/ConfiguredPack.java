package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.Objects;

/**
 * One pack the service is configured with: the identifier it is configured under. Storage serves a pack by its
 * directory; its {@code pack_level}, when it writes one, is a display label that decides nothing (ADR-0095, DC-20).
 *
 * @param id the configured identifier of the pack
 */
public record ConfiguredPack(PackIdentifier id) {

    /**
     * A configured pack.
     *
     * @param id the configured identifier
     */
    public ConfiguredPack {
        Objects.requireNonNull(id, "id");
    }
}
