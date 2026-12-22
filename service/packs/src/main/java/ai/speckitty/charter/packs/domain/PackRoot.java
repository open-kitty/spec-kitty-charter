package ai.speckitty.charter.packs.domain;

import java.util.Objects;

/**
 * One pack root, as the {@link PackReading} port is asked to read it.
 *
 * @param name the name the pack is configured under, or its directory name for a bare path
 * @param locator where the pack lives; opaque to the domain, the adapter resolves it
 */
public record PackRoot(String name, String locator) {
    /**
     * Checks that every field is present.
     *
     * @param name the pack's configured name
     * @param locator the opaque location of the pack
     */
    public PackRoot {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(locator, "locator");
    }
}
