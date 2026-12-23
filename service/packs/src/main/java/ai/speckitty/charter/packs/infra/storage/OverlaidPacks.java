package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.application.StagedPackViews;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.PackArtifactRepository;
import ai.speckitty.charter.packs.domain.PackCatalogRepository;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackDescriptorRepository;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A view of the stored packs with an overlay laid over it ({@link StagedPackViews.Overlay}): the persistence edge's
 * implementation of the three ports, as {@link StagedPacks} is for a written pack. It writes nothing.
 */
final class OverlaidPacks implements PackCatalogRepository, PackDescriptorRepository, PackArtifactRepository {

    private final StagedPackViews.View below;
    private final StagedPackViews.Overlay overlay;

    private OverlaidPacks(StagedPackViews.View below, StagedPackViews.Overlay overlay) {
        this.below = Objects.requireNonNull(below, "below");
        this.overlay = Objects.requireNonNull(overlay, "overlay");
    }

    /**
     * The overlaid view.
     *
     * @param below the view the overlay is laid over
     * @param overlay what the overlay answers
     * @return the view
     */
    static StagedPackViews.View of(StagedPackViews.View below, StagedPackViews.Overlay overlay) {
        OverlaidPacks packs = new OverlaidPacks(below, overlay);
        return new StagedPackViews.View(packs, packs, packs);
    }

    @Override
    public List<ConfiguredPack> configured() {
        return below.catalog().configured().stream()
                .filter(pack -> !overlay.leftOut().test(pack.id()))
                .toList();
    }

    @Override
    public PackDescriptor get(PackIdentifier pack) {
        PackDescriptor read = switch (overlay.find().apply(pack)) {
            case StagedPackViews.DescriptorLookup.Found found -> found.descriptor();
            case StagedPackViews.DescriptorLookup.Missing _, StagedPackViews.DescriptorLookup.AskBelow _ ->
                below.descriptors().get(pack);
        };
        return overlay.descriptor().apply(pack, read);
    }

    @Override
    public Optional<PackDescriptor> find(PackIdentifier pack) {
        Optional<PackDescriptor> read = switch (overlay.find().apply(pack)) {
            case StagedPackViews.DescriptorLookup.Found found -> Optional.of(found.descriptor());
            case StagedPackViews.DescriptorLookup.Missing _ -> Optional.empty();
            case StagedPackViews.DescriptorLookup.AskBelow _ ->
                below.descriptors().find(pack);
        };
        return read.map(descriptor -> overlay.descriptor().apply(pack, descriptor));
    }

    @Override
    public void save(PackIdentifier pack, PackDescriptor descriptor) {
        throw new UnsupportedOperationException("an overlaid view reads packs and writes none");
    }

    @Override
    public PackCompositionFacts compositionFacts(PackIdentifier pack) {
        return overlay.facts().apply(pack, below.artifacts().compositionFacts(pack));
    }
}
