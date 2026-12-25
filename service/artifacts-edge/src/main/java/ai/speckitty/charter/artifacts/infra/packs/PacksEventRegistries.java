package ai.speckitty.charter.artifacts.infra.packs;

import ai.speckitty.charter.artifacts.application.EventRegistryReads;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.application.ConsistentRead;
import ai.speckitty.charter.packs.application.ForeignArtifactRead;
import ai.speckitty.charter.packs.domain.EventRegistry;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** The event registry read over the packs slice (ADR-0051 decision 4), as {@link PacksRoutingCatalogs} reads a catalog. */
@Component
public final class PacksEventRegistries implements EventRegistryReads {

    private final ForeignArtifactRead packs;

    /**
     * The read over the packs slice.
     *
     * @param packs the packs slice's read of an artifact of a kind it binds for another slice
     */
    @Autowired
    public PacksEventRegistries(ForeignArtifactRead packs) {
        this.packs = Objects.requireNonNull(packs, "packs");
    }

    @Override
    public Read registry(PackIdentifier pack, String registryId) {
        ConsistentRead.Verified<ForeignArtifactRead.Foreign> verified =
                packs.read(pack, ArtifactKind.EVENT_REGISTRY, registryId, 0);
        EventRegistry registry = EventRegistry.class.cast(verified.value().artifact());
        return new Read(
                new View(
                        registry.localId(),
                        registry.packId(),
                        registry.title(),
                        registry.description(),
                        registry.entries().stream()
                                .map(entry -> new Entry(entry.namespace(), entry.type(), entry.name()))
                                .toList()),
                verified.value().revision().token(),
                verified.fingerprint());
    }
}
