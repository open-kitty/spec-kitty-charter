package ai.speckitty.charter.packs.infra.storage;

import java.nio.file.Path;
import java.util.Objects;

/**
 * The one directory the service keeps its files under, with a dedicated subdirectory per domain, so the same layout
 * serves a single user's machine and a shared, hosted store:
 *
 * <pre>
 * &lt;root&gt;/
 *   packs/&lt;pack&gt;/            every pack, placed or registered, served by its directory
 *   activations/&lt;id&gt;/        the activation documents, keyed by their opaque activationId (ADR-0020)
 * </pre>
 *
 * <p>Nothing here creates a directory: a root or a domain directory that does not exist yet holds nothing. The writer
 * lock creates the root itself at startup ({@link ConfigRootLock}, #729); the domain directories are created by the
 * first write. A pack is provisioned by copying it into {@code packs/}, or registered when registration is switched
 * on (ADR-0065); a pack is a pack, whatever display label its {@code pack_level} writes (ADR-0095).
 *
 * @param root the configuration root, absolute and normalized
 */
public record ConfigRoot(Path root) {

    /** The directory of the pack domain. */
    public static final String PACKS = "packs";

    /** The directory of the activation domain. */
    public static final String ACTIVATIONS = "activations";

    /**
     * Normalizes the root, so a relative one is fixed once, against the working directory at startup.
     *
     * @param root the configuration root
     */
    public ConfigRoot {
        root = Objects.requireNonNull(root, "root").toAbsolutePath().normalize();
    }

    /**
     * The pack domain's directory: one subdirectory per pack.
     *
     * @return {@code <root>/packs}
     */
    public Path packs() {
        return root.resolve(PACKS);
    }

    /**
     * The activation domain's directory, which holds the activation documents written through the activation API.
     *
     * @return {@code <root>/activations}
     */
    public Path activations() {
        return root.resolve(ACTIVATIONS);
    }
}
