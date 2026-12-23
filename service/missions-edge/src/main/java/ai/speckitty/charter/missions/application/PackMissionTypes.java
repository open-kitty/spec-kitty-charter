package ai.speckitty.charter.missions.application;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.List;

/**
 * The port through which the mission-type reads ask a pack for what it holds of one mission type (#99). Its adapter,
 * the one bean of the port, asks the packs slice in one verified read; the answer is missions-owned and carries the
 * verified fingerprint as a string.
 */
public interface PackMissionTypes {

    /**
     * What a pack holds of one mission type.
     *
     * @param pack the pack's identity, as the request names it
     * @param missionTypeId the mission type's id
     * @return the type, its skeletons and its step files, at one fingerprint
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code pack_not_found} or {@code pack_unreadable}
     *     as the pack is judged first, then {@code mission_type_not_found}, or {@code stale_input} when the inputs
     *     changed while they were read
     */
    default MissionTypeHolding holding(PackIdentifier pack, String missionTypeId) {
        return holding(pack, missionTypeId, List.of(), List.of());
    }

    /**
     * What a pack holds of one mission type, its definition resolved with the lifecycle guards the step enhancements
     * in force add (ADR-0089 decision 11): the read of the type under an activation.
     *
     * @param pack the pack's identity
     * @param missionTypeId the mission type's id
     * @param enhancements the enhancements in force that add lifecycle guards, in the order of the prompt's fragments
     * @param closure the configured packs of the activation's composed closure, among which a reference to another
     *     pack resolves; empty for the registered packs
     * @return the type, its skeletons, its step files and its resolved definition, at one fingerprint
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #holding(PackIdentifier, String)} refuses, and
     *     with {@code pack_unreadable} when a reference of the definition no longer resolves
     */
    MissionTypeHolding holding(
            PackIdentifier pack,
            String missionTypeId,
            List<EnhancementInForce> enhancements,
            List<PackIdentifier> closure);

    /**
     * What a pack holds of one mission type with the pack revision it was read at, in one verified read: only the
     * pack-scoped reads ask for it.
     *
     * @param pack the pack's identity, as the request names it
     * @param missionTypeId the mission type's id
     * @return the holding, the verified fingerprint it carries and the pack revision
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #holding} refuses
     */
    PackRead<MissionTypeHolding> revised(PackIdentifier pack, String missionTypeId);
}
