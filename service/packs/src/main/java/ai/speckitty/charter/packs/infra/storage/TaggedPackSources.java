package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.Fingerprint;
import ai.speckitty.charter.packs.domain.PackSources;
import java.util.Collection;
import java.util.Objects;

/**
 * The inputs the service answers from, the pack files alone, as the source fingerprint names them.
 *
 * <p>The digest feeds, in order, the domain tag {@value #DOMAIN} and the packs' own digest, each as one length-prefixed
 * field ({@link Fingerprint}).
 */
public final class TaggedPackSources implements PackSources {

    /** Starts every digest, so this scheme's digests never equal a bare pack digest, and a later scheme differs. */
    static final String DOMAIN = "charter-sources/v1";

    private final PackSources packs;

    /**
     * Sources over {@code packs}.
     *
     * @param packs the pack files port, for example the pack repository
     */
    public TaggedPackSources(PackSources packs) {
        this.packs = Objects.requireNonNull(packs, "packs");
    }

    @Override
    public String fingerprint() {
        return Fingerprint.sha256().add(DOMAIN).add(packs.fingerprint()).value();
    }

    /**
     * {@inheritDoc}
     *
     * <p>This digest carries no domain tag: it is the packs' own.
     */
    @Override
    public String fingerprintOf(Collection<String> packNames) {
        return packs.fingerprintOf(packNames);
    }
}
