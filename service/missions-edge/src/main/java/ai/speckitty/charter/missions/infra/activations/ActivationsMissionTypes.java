package ai.speckitty.charter.missions.infra.activations;

import ai.speckitty.charter.activations.application.EffectiveLifecycleEnhancement;
import ai.speckitty.charter.activations.application.EffectiveMissionTypeWinner;
import ai.speckitty.charter.activations.application.EffectiveReadService;
import ai.speckitty.charter.activations.domain.ActivationId;
import ai.speckitty.charter.activations.domain.EffectiveTag;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.missions.application.ActivationMissionTypes;
import ai.speckitty.charter.missions.application.EffectiveMissionType;
import ai.speckitty.charter.missions.application.EffectiveStepPlace;
import ai.speckitty.charter.missions.application.EnhancementInForce;
import ai.speckitty.charter.missions.application.HeldArtifact;
import ai.speckitty.charter.missions.application.MissionRead;
import ai.speckitty.charter.missions.application.MissionTypeNarrowing;
import ai.speckitty.charter.missions.application.ResolvedDefinition;
import ai.speckitty.charter.missions.domain.AddedGuards;
import ai.speckitty.charter.missions.domain.GuardEntry;
import ai.speckitty.charter.missions.domain.GuardReference;
import ai.speckitty.charter.missions.domain.StateEdge;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * The one bean of {@link ActivationMissionTypes}: it asks the activations slice's application ring
 * ({@link EffectiveReadService#missionTypeWinner}, {@link EffectiveReadService#stepPlace}) and turns its answers into
 * the missions slice's own. A winning type is narrowed to the missions domain's
 * {@link ai.speckitty.charter.missions.domain.MissionType}. It decides nothing: the refusals and their order are the activations slice's, unchanged.
 */
@Component
public final class ActivationsMissionTypes implements ActivationMissionTypes {

    private final EffectiveReadService effective;

    /**
     * An adapter over the activations slice's effective reads.
     *
     * @param effective the reads of what an activation puts in force
     */
    @Autowired
    public ActivationsMissionTypes(EffectiveReadService effective) {
        this.effective = Objects.requireNonNull(effective, "effective");
    }

    @Override
    public EffectiveMissionType missionType(String activationId, String missionTypeId, MissionRead read) {
        EffectiveMissionTypeWinner winner =
                effective.missionTypeWinner(new ActivationId(activationId), queryOf(missionTypeId, read));
        return new EffectiveMissionType(
                new PackIdentifier(winner.packId()),
                MissionTypeNarrowing.narrowed(
                        winner.missionType(),
                        "The read of the mission type " + missionTypeId + " under activation " + activationId),
                winner.sourceFingerprint(),
                winner.held().stream()
                        .map(ref -> new HeldArtifact(ref.kind(), ref.id()))
                        .collect(Collectors.toUnmodifiableSet()),
                winner.enhancements().stream()
                        .map(ActivationsMissionTypes::enhancementOf)
                        .toList(),
                winner.etag(),
                winner.closure().stream().map(PackIdentifier::new).toList(),
                winner.assetWinners());
    }

    private static EffectiveTag.MissionQuery queryOf(String missionTypeId, MissionRead read) {
        EffectiveTag.Read tagged = switch (read.kind()) {
            case TYPE -> EffectiveTag.Read.MISSION_TYPE;
            case STEP -> EffectiveTag.Read.MISSION_STEP;
            case SKELETON -> EffectiveTag.Read.MISSION_SKELETON;
        };
        return new EffectiveTag.MissionQuery(tagged, missionTypeId, read.member());
    }

    /** An enhancement in force as the missions domain writes its added guards; the store checked their spelling. */
    private static EnhancementInForce enhancementOf(EffectiveLifecycleEnhancement enhancement) {
        return new EnhancementInForce(
                new PackIdentifier(enhancement.packId()),
                new ResolvedDefinition.EnhancementGuards(
                        enhancement.enhancement(),
                        enhancement.packName(),
                        enhancement.added().stream()
                                .map(edge -> new AddedGuards(
                                        new StateEdge(edge.from(), edge.to()),
                                        edge.guards().stream()
                                                .map(entry -> new GuardEntry(
                                                        GuardReference.parse(entry.ref()),
                                                        entry.config(),
                                                        entry.blocking()))
                                                .toList()))
                                .toList()));
    }

    @Override
    public EffectiveStepPlace stepPlace(String activationId, String missionTypeId, String stepId) {
        EffectiveReadService.StepPlace place =
                effective.stepPlace(new ActivationId(activationId), missionTypeId, stepId);
        return new EffectiveStepPlace(new PackIdentifier(place.packId()), place.sourceFingerprint());
    }
}
