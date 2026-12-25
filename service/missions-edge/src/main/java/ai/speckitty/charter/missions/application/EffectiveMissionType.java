package ai.speckitty.charter.missions.application;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.missions.domain.MissionType;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The winner of one mission type under an activation, as the {@link ActivationMissionTypes} port answers it (D12): the
 * type, the pack that holds it and the source fingerprint of the read.
 *
 * @param holder the configured identifier of the pack that holds the winner
 * @param type the winning mission type
 * @param fingerprint the source fingerprint of the read
 * @param held the artifacts of a listed kind the merged closure holds
 * @param enhancements the step enhancements in force that add lifecycle guards, in the order of the prompt's fragments
 * @param etag the tag of the representation the read asked for (#821), unquoted
 * @param closure the configured packs of the activation's composed closure, among which the type's definition resolves
 *     its references to other packs
 * @param assetWinners each asset id of the closure with the name of the pack whose copy is in force
 */
public record EffectiveMissionType(
        PackIdentifier holder,
        MissionType type,
        String fingerprint,
        Set<HeldArtifact> held,
        List<EnhancementInForce> enhancements,
        String etag,
        List<PackIdentifier> closure,
        Map<String, String> assetWinners) {

    /**
     * Checks and copies the fields.
     *
     * @param holder the holding pack
     * @param type the winning type
     * @param fingerprint the source fingerprint
     * @param held the held artifacts
     * @param enhancements the enhancements in force that add lifecycle guards
     * @param etag the representation's tag
     * @param closure the closure's packs
     * @param assetWinners the asset winners
     */
    public EffectiveMissionType {
        Objects.requireNonNull(holder, "holder");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(fingerprint, "fingerprint");
        held = Set.copyOf(held);
        enhancements = List.copyOf(enhancements);
        Objects.requireNonNull(etag, "etag");
        closure = List.copyOf(closure);
        assetWinners = Map.copyOf(assetWinners);
    }
}
