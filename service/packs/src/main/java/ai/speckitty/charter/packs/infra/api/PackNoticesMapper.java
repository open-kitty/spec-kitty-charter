package ai.speckitty.charter.packs.infra.api;

import ai.speckitty.charter.api.model.ArtifactReference;
import ai.speckitty.charter.api.model.PackContentRemoved;
import ai.speckitty.charter.api.model.PackRegistrationNotices;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.ImpactCheck;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Maps the notices of a write to the contract's {@code PackRegistrationNotices}: a whole-pack registration carries them
 * in {@code PackRegistration.notices}, and the granular writes (ADR-0093) in the same shape, the per-artifact writes in
 * {@code Artifact.notices}, the relationship write in {@code RelationshipRegistered.notices}, and the two
 * {@code DELETE}s in {@code PackContentRemoved}. Notices name activatable kinds only: an entry of another kind (a
 * template, an asset, a guard, a lifecycle) is left out of the answer and logged at WARN with its URN (operator ruling;
 * widening the kinds is issue #417).
 */
final class PackNoticesMapper {

    private static final Logger LOG = LoggerFactory.getLogger(PackNoticesMapper.class);

    private PackNoticesMapper() {}

    /**
     * The notices in the contract's shape.
     *
     * @param notices what the write changed of the floor, the locks and the activations in force
     * @return the wire notices; every list is present, empty when the write changed nothing of its kind
     */
    static PackRegistrationNotices notices(ImpactCheck.Notices notices) {
        return new PackRegistrationNotices()
                .floorAdded(references(notices.floorAdded()))
                .floorRemoved(references(notices.floorRemoved()))
                .locksAdded(references(notices.locksAdded()))
                .locksRemoved(references(notices.locksRemoved()))
                .activationsAffected(notices.activationsAffected())
                .packsAwaitingUpgrade(notices.packsAwaitingUpgrade());
    }

    /**
     * The answer of an artifact or relationship {@code DELETE}: its notices, and the link to the pack's artifacts.
     *
     * @param pack the pack the removal changed, as the request named it
     * @param notices what the removal changed
     * @param links the link builder
     * @return the body
     */
    static PackContentRemoved removed(PackIdentifier pack, ImpactCheck.Notices notices, Hypermedia links) {
        return new PackContentRemoved(
                notices(notices),
                Hypermedia.wire(Map.of(Relation.ARTIFACTS, links.link("packs", pack.value(), "artifacts"))));
    }

    private static List<ArtifactReference> references(List<String> urns) {
        return urns.stream()
                .flatMap(token -> Urn.parse(token).stream())
                .flatMap(urn -> reference(urn).stream())
                .toList();
    }

    private static Optional<ArtifactReference> reference(Urn urn) {
        Optional<ArtifactReference> reference = kindOf(urn).map(kind -> new ArtifactReference(kind, urn.id()));
        if (reference.isEmpty()) {
            LOG.warn("notice for {} left out: its kind is not an activatable kind (issue #417)", urn);
        }
        return reference;
    }

    private static Optional<ArtifactReference.KindEnum> kindOf(Urn urn) {
        try {
            return Optional.of(
                    ArtifactReference.KindEnum.fromValue(urn.kind().name().toLowerCase(Locale.ROOT)));
        } catch (IllegalArgumentException unlisted) {
            return Optional.empty();
        }
    }
}
