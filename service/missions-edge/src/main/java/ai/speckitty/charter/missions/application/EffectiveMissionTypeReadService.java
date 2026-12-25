package ai.speckitty.charter.missions.application;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * The mission-type reads under an activation (#99, FR-007): the mission type the activation's merged closure holds,
 * one step and one skeleton of it. Each read composes two reads (D12): the activation's winner of the type
 * ({@link ActivationMissionTypes}: the type, the pack that holds it and the source fingerprint) and what that pack stores beside the type ({@link PackMissionTypes}: its skeletons and step
 * files). The two must be read at one source fingerprint, else the answer would mix two states of the packs and is
 * refused {@link RefusalCode#STALE_INPUT}. The view is then built as the pack-scoped read builds it
 * ({@link MissionTypeReadService}), from one {@link MissionTypeHolding}.
 *
 * <p>A step the winning type does not declare is read from the step's place (research R8, A7, DIV-243): the pack that
 * holds the merged winner of {@code action:<type>/<step>}, which keeps a step that only a version the winner replaced
 * declares, as the action context and the effective prompt read it. That pack's version of the type, its skeletons and
 * step files are read as the winner's are, at the same fingerprint.
 *
 * <p>Refusals come in order: the activations port judges the activation ({@code activation_not_found}) and then the
 * mission type ({@code mission_type_not_found}); then a step no version of the closure holds is
 * {@link RefusalCode#ACTION_NOT_FOUND}, judged by the activations port as the action context judges it, and a name that
 * does not decode to a skeleton of the holding pack's type is {@link RefusalCode#SKELETON_NOT_FOUND}.
 */
@Service
public final class EffectiveMissionTypeReadService {

    private static final String STALE = "The packs changed while the mission type was read; read it again.";

    private final ActivationMissionTypes activations;
    private final PackMissionTypes packs;

    /**
     * A read service over the activations port and the packs ports.
     *
     * @param activations the port that reads the winner of a mission type under an activation
     * @param packs the port that reads what a pack holds of a mission type
     */
    @Autowired
    public EffectiveMissionTypeReadService(ActivationMissionTypes activations, PackMissionTypes packs) {
        this.activations = Objects.requireNonNull(activations, "activations");
        this.packs = Objects.requireNonNull(packs, "packs");
    }

    /**
     * The mission type in force under an activation, with its steps and skeletons, and the pack that holds it.
     *
     * @param activationId the activation's id
     * @param missionTypeId the mission type's id
     * @return the view, the pack that holds the winner and the verified fingerprint
     * @throws CharterRefusal as {@link ActivationMissionTypes#missionType} or {@link PackMissionTypes#holding}
     *     refuses, or with {@link RefusalCode#STALE_INPUT} when the two were read at different fingerprints or the
     *     holding pack is configured no longer or no longer holds the type at the second read
     */
    public Held<MissionTypeView> missionType(String activationId, String missionTypeId) {
        EffectiveMissionType winner = activations.missionType(activationId, missionTypeId, MissionRead.TYPE);
        return new Held<>(
                MissionTypeReadService.missionTypeOf(holding(activationId, winner)), winner.holder(), winner.etag());
    }

    /**
     * One step of the mission type in force under an activation: the winning type's when it declares the step, else the
     * step of the version at the step's place (research R8, A7), so the step read answers the step the action context and
     * the effective prompt answer.
     *
     * @param activationId the activation's id
     * @param missionTypeId the mission type's id
     * @param stepId the step's id
     * @return the step's view, the verified fingerprint and, for a step the winning type does not declare, the pack of its
     *     place
     * @throws CharterRefusal as {@link ActivationMissionTypes#missionType} or {@link PackMissionTypes#holding}
     *     refuses, or with {@link RefusalCode#STALE_INPUT} when the reads were made at different fingerprints or the
     *     holding pack, or the pack of the step's place, is configured no longer or no longer holds the type at the
     *     second read; for a step the winning type does not declare, as {@link ActivationMissionTypes#stepPlace} refuses,
     *     {@link RefusalCode#ACTION_NOT_FOUND} when no version of the closure holds the step
     */
    public StepRead step(String activationId, String missionTypeId, String stepId) {
        EffectiveMissionType winner = activations.missionType(activationId, missionTypeId, MissionRead.step(stepId));
        if (winner.type().step(stepId).isPresent()) {
            return new StepRead(
                    MissionTypeReadService.stepOf(
                            holding(activationId, winner), scopeOf(activationId), missionTypeId, stepId),
                    Optional.empty(),
                    winner.etag());
        }
        EffectiveStepPlace place = activations.stepPlace(activationId, missionTypeId, stepId);
        if (!place.fingerprint().equals(winner.fingerprint())) {
            throw new CharterRefusal(RefusalCode.STALE_INPUT, STALE);
        }
        MissionTypeHolding placed = holding(activationId, place.pack(), missionTypeId, winner);
        return new StepRead(
                MissionTypeReadService.stepOf(placed, scopeOf(activationId), missionTypeId, stepId),
                Optional.of(place.pack()),
                winner.etag());
    }

    /**
     * One skeleton of the mission type in force under an activation, from the pack that holds the winner.
     *
     * @param activationId the activation's id
     * @param missionTypeId the mission type's id
     * @param name the skeleton's name (D9)
     * @return the skeleton's view and the verified fingerprint
     * @throws CharterRefusal as {@link ActivationMissionTypes#missionType} or {@link PackMissionTypes#holding}
     *     refuses, or with {@link RefusalCode#STALE_INPUT} when the two were read at different fingerprints or the
     *     holding pack is configured no longer or no longer holds the type at the second read, then with
     *     {@link RefusalCode#SKELETON_NOT_FOUND} when the name does not decode to a skeleton of the holding pack's type
     */
    public Held<SkeletonView> skeleton(String activationId, String missionTypeId, String name) {
        EffectiveMissionType winner = activations.missionType(activationId, missionTypeId, MissionRead.skeleton(name));
        return new Held<>(
                MissionTypeReadService.skeletonOf(
                        holding(activationId, winner), scopeOf(activationId), missionTypeId, name),
                winner.holder(),
                winner.etag());
    }

    /**
     * The winner of the type with what the pack that holds it stores beside it, at one fingerprint: the holding pack's
     * skeletons and step files.
     */
    private MissionTypeHolding holding(String activationId, EffectiveMissionType winner) {
        MissionTypeHolding stored =
                storedBeside(activationId, winner.holder(), winner.type().localId(), winner, winner.enhancements());
        return new MissionTypeHolding(
                winner.type(),
                stored.skeletons(),
                stored.stepFiles(),
                winner.fingerprint(),
                MissionTypeHolding.heldCandidates(winner.type(), winner.held()),
                stored.definition().linkingOnly(winner.assetWinners()));
    }

    /**
     * The version of the type a pack of the closure holds, the pack of a step's place, with what it stores beside it, at
     * the winner's fingerprint. The enhancements in force add their guards to the winner's lifecycle, which this version
     * need not share, and the step read serves no lifecycle: they are not applied here.
     */
    private MissionTypeHolding holding(
            String activationId, PackIdentifier pack, String missionTypeId, EffectiveMissionType winner) {
        MissionTypeHolding stored = storedBeside(activationId, pack, missionTypeId, winner, List.of());
        return new MissionTypeHolding(
                stored.type(),
                stored.skeletons(),
                stored.stepFiles(),
                winner.fingerprint(),
                MissionTypeHolding.heldCandidates(stored.type(), winner.held()),
                stored.definition());
    }

    /**
     * What a pack the activation's read named stores of the type, at the fingerprint of that read, else
     * {@link RefusalCode#STALE_INPUT}. The activation's read found the type, or the step, in that pack a moment ago, so a
     * pack that is configured no longer ({@code pack_not_found}) or no longer holds the type
     * ({@code mission_type_not_found}) means the packs changed between the two reads: {@code stale_input}, never a refusal
     * of a pack or type the request did not name. {@code pack_unreadable} is {@code stale_input} only when the packs
     * fingerprint now differs from the first read's (a pack file vanished between the two reads). With the fingerprint
     * unchanged it passes: the second read reads files the first does not (the step files), and one that stays unreadable
     * is no change to read again.
     */
    private MissionTypeHolding storedBeside(
            String activationId,
            PackIdentifier pack,
            String missionTypeId,
            EffectiveMissionType winner,
            List<EnhancementInForce> enhancements) {
        String fingerprint = winner.fingerprint();
        MissionTypeHolding stored;
        try {
            stored = packs.holding(pack, missionTypeId, enhancements, winner.closure());
        } catch (CharterRefusal refusal) {
            if (refusal.code() == RefusalCode.PACK_NOT_FOUND || refusal.code() == RefusalCode.MISSION_TYPE_NOT_FOUND) {
                throw new CharterRefusal(RefusalCode.STALE_INPUT, STALE, refusal);
            }
            if (refusal.code() == RefusalCode.PACK_UNREADABLE
                    && packsChangedSince(activationId, missionTypeId, fingerprint)) {
                throw new CharterRefusal(RefusalCode.STALE_INPUT, STALE, refusal);
            }
            throw refusal;
        }
        if (!stored.fingerprint().equals(fingerprint)) {
            throw new CharterRefusal(RefusalCode.STALE_INPUT, STALE);
        }
        return stored;
    }

    /** Whether the activation's read now answers at another fingerprint; a read that refuses is not a known change. */
    private boolean packsChangedSince(String activationId, String missionTypeId, String fingerprint) {
        try {
            return !activations
                    .missionType(activationId, missionTypeId)
                    .fingerprint()
                    .equals(fingerprint);
        } catch (CharterRefusal refusal) {
            return false;
        }
    }

    private static String scopeOf(String activationId) {
        return "activation " + activationId;
    }

    /**
     * A step's read, with the pack of the step's place when the winning type does not declare the step: the pack whose
     * version of the type the step is read from, so that the step's links name it.
     *
     * @param read the step's view and the verified fingerprint
     * @param place the configured identifier of the pack of the step's place; empty for a step of the winning type
     * @param etag the tag of the representation (#821), unquoted
     */
    public record StepRead(Fingerprinted<StepView> read, Optional<PackIdentifier> place, String etag) {

        /**
         * Checks the fields.
         *
         * @param read the read
         * @param place the pack of the step's place, if the step is read from it
         * @param etag the tag
         */
        public StepRead {
            Objects.requireNonNull(read, "read");
            Objects.requireNonNull(place, "place");
            Objects.requireNonNull(etag, "etag");
        }
    }

    /**
     * A read's answer with the pack that holds what it answers.
     *
     * @param read the view and the verified fingerprint
     * @param holder the configured identifier of the pack that holds the winner
     * @param etag the tag of the representation (#821), unquoted
     * @param <T> the type of the view
     */
    public record Held<T>(Fingerprinted<T> read, PackIdentifier holder, String etag) {

        /**
         * Checks the fields.
         *
         * @param read the read
         * @param holder the holding pack
         * @param etag the tag
         */
        public Held {
            Objects.requireNonNull(read, "read");
            Objects.requireNonNull(holder, "holder");
            Objects.requireNonNull(etag, "etag");
        }
    }
}
