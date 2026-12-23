package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.domain.ImpactCheck;
import ai.speckitty.charter.packs.domain.PackArtifactRepository;
import ai.speckitty.charter.packs.domain.PackCatalogRepository;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackDescriptorRepository;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Port: the stored packs as the registration impact check composes them, with the pack being written standing in the
 * place of the stored one of its name, or beside them when it is new. A view is the three ports a compose reads through,
 * so {@code OfferingReadService} and {@code ClosureQueries} run over it unchanged and no compose rule is copied; only
 * the persistence edge implements ports, so the overlay is its.
 */
public interface StagedPackViews {

    /**
     * The packs a compose reads through.
     *
     * @param catalog the configured packs
     * @param descriptors their descriptors
     * @param artifacts what the compose reads of each
     */
    record View(PackCatalogRepository catalog, PackDescriptorRepository descriptors, PackArtifactRepository artifacts) {

        /**
         * Checks the ports.
         *
         * @param catalog the configured packs
         * @param descriptors their descriptors
         * @param artifacts what the compose reads of each
         */
        public View {
            Objects.requireNonNull(catalog, "catalog");
            Objects.requireNonNull(descriptors, "descriptors");
            Objects.requireNonNull(artifacts, "artifacts");
        }
    }

    /** What an overlay answers of a pack's descriptor before the view below is asked. */
    sealed interface DescriptorLookup {

        /**
         * The overlay read the pack's descriptor.
         *
         * @param descriptor the descriptor it read
         */
        record Found(PackDescriptor descriptor) implements DescriptorLookup {

            /**
             * Checks the descriptor.
             *
             * @param descriptor the descriptor
             */
            public Found {
                Objects.requireNonNull(descriptor, "descriptor");
            }
        }

        /** The overlay read the pack and found no descriptor. */
        record Missing() implements DescriptorLookup {}

        /** The overlay did not read the pack: the view below answers. */
        record AskBelow() implements DescriptorLookup {}
    }

    /**
     * What a view laid over another answers (design §14.4 addendum): the packs it leaves out of the catalog, how it looks
     * a pack's descriptor up before it asks the view below, and how it narrows each descriptor and each pack's facts. The
     * persistence edge lays it ({@link Session#overlaid}), since only that edge implements the ports.
     *
     * @param leftOut whether a configured pack is left out of the catalog
     * @param find what the overlay already read of a pack's descriptor, or the refusal it met (thrown); never null
     * @param descriptor each descriptor as the overlay answers it, given the configured pack it is of
     * @param facts each pack's composition facts as the overlay answers them, given the configured pack they are of
     */
    record Overlay(
            Predicate<PackIdentifier> leftOut,
            Function<PackIdentifier, DescriptorLookup> find,
            BiFunction<PackIdentifier, PackDescriptor, PackDescriptor> descriptor,
            BiFunction<PackIdentifier, PackCompositionFacts, PackCompositionFacts> facts) {

        /**
         * Checks the functions.
         *
         * @param leftOut whether a pack is left out
         * @param find the overlay's own lookups
         * @param descriptor how a descriptor is answered
         * @param facts how a pack's facts are answered
         */
        public Overlay {
            Objects.requireNonNull(leftOut, "leftOut");
            Objects.requireNonNull(find, "find");
            Objects.requireNonNull(descriptor, "descriptor");
            Objects.requireNonNull(facts, "facts");
        }
    }

    /**
     * One check's view of the packs. What a session reads of the stored packs it keeps, so that each pack's files are
     * read once however many closures hold the pack; a session lives for one check, under the registry lock, which
     * every pack write takes, so what it kept cannot go stale.
     */
    interface Session {

        /**
         * The stored packs as they are.
         *
         * @return the view
         */
        View stored();

        /**
         * The same stored packs with a pack written: in the place of the stored one of its configured name, or beside
         * them.
         *
         * @param written the pack as it will be stored
         * @return the view, which shares what this session has read
         */
        View with(ImpactCheck.Replacement written);

        /**
         * A view of this session with an overlay laid over it: read only, its catalog without the packs the overlay
         * leaves out, and each descriptor and each pack's facts as the overlay answers them.
         *
         * @param view a view of this session
         * @param overlay what the overlay answers
         * @return the overlaid view
         */
        View overlaid(View view, Overlay overlay);

        /**
         * The stored packs' aggregates, for a rule that reads an entity (ADR-0068); empty when the session cannot load
         * them.
         *
         * @return the store, when there is one
         */
        default Optional<ai.speckitty.charter.packs.domain.PackRepository> packs() {
            return Optional.empty();
        }

        /**
         * The profile enhancement merge (rulings D5 and D7), for the rule that judges an agent profile's enhancers;
         * empty when the session cannot judge them.
         *
         * @return the merge, when there is one
         */
        default Optional<ai.speckitty.charter.packs.domain.ProfileEnhancementGateway> enhancements() {
            return Optional.empty();
        }
    }

    /**
     * Opens a session over the stored packs.
     *
     * @return a session with nothing read yet
     */
    Session session();
}
