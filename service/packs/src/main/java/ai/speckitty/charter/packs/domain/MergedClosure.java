package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.PackUlid;
import ai.speckitty.charter.kernel.domain.Urn;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * What the layer merge answers for one composed closure (FR-009 to FR-012): which version of each held artifact is in
 * force, every version an explicit replacement replaced, and every copy a replacement or a settlement displaced, for
 * the integrity rules to judge (C21, DC-5). It is a value of {@link LayerMerge#attempt}, so the records travel with the
 * winners and no second channel can disagree (research R3).
 *
 * @param winners each held URN with the version in force, in the order the closure first holds the URNs
 * @param layerOverrides one record per replaced copy not in force, naming the copy in force (ADR-0095), in the order the
 *     closure first holds the artifacts and, per artifact, in closure order
 * @param displacements every replacement of one copy by a copy that builds on it, and every contestant copy a settlement
 *     displaced, in the order the merge met them
 * @param presets each preset id once, with the copy whose selection applies and the must-have items of every copy
 *     (ruling B, DC-2, rule C31)
 * @param floor the must-have items of every governing preset copy of the closure that the merged closure holds, with the
 *     requiring packs; the items it holds no version of are in its {@link RequiredFloor#unheld()} report (A10)
 */
public record MergedClosure(
        Map<Urn, Winner> winners,
        List<LayerOverride> layerOverrides,
        List<Displacement> displacements,
        Map<String, MergedPreset> presets,
        RequiredFloor floor) {

    /** A closure that holds nothing: no winner, no override, no preset. */
    public static final MergedClosure EMPTY =
            new MergedClosure(Map.of(), List.of(), List.of(), Map.of(), new RequiredFloor(Map.of()));

    /**
     * One copy of an artifact that another pack's copy, or a settlement, takes the place of, as integrity judges it
     * (C21 for a replacement, DC-5 for a settled contest): the copy is displaced only when it is {@code open} along
     * the closure without the packs named in {@code judgedWithout}.
     *
     * @param urn the artifact
     * @param by the configured identifier of the pack whose copy takes its place: the replacing holder, or the settled
     *     member
     * @param displaced the configured identifier of the pack whose copy is displaced
     * @param judgedWithout the descriptor {@code pack_id}s left out of the closure when the integrity is judged: the
     *     replacing holder, or the member and the settlers
     * @param settled whether a settlement displaced the copy (DC-5), rather than a replacement (C21)
     */
    public record Displacement(
            Urn urn, PackIdentifier by, PackIdentifier displaced, List<PackUlid> judgedWithout, boolean settled) {

        /**
         * Checks and copies the fields.
         *
         * @param urn the artifact
         * @param by the pack whose copy takes its place
         * @param displaced the pack whose copy is displaced
         * @param judgedWithout the packs left out of the judgement
         * @param settled whether a settlement displaced it
         */
        public Displacement {
            Objects.requireNonNull(urn, "urn");
            Objects.requireNonNull(by, "by");
            Objects.requireNonNull(displaced, "displaced");
            judgedWithout = List.copyOf(Objects.requireNonNull(judgedWithout, "judgedWithout"));
        }
    }

    /**
     * A preset id as the merge answers it (ADR-0053 d6, A1): the copy in force, and the requirement that only ever
     * tightens, computed beside the winner.
     *
     * @param preset the copy of the holder that builds on every other holder, the one whose selection applies
     * @param descriptorPackId the {@code pack_id} of the pack that holds the copy in force
     * @param mustHave the must-have items of every copy of the id, each once, in closure order; items no pack holds
     *     included (the floor reports those)
     */
    public record MergedPreset(Preset preset, PackUlid descriptorPackId, List<Urn> mustHave) {

        /**
         * Checks and copies the fields.
         *
         * @param preset the copy in force
         * @param descriptorPackId the holding pack
         * @param mustHave the union of the must-have items
         */
        public MergedPreset {
            Objects.requireNonNull(preset, "preset");
            Objects.requireNonNull(descriptorPackId, "descriptorPackId");
            mustHave = List.copyOf(Objects.requireNonNull(mustHave, "mustHave"));
        }
    }

    /**
     * The version of an artifact in force.
     *
     * @param urn the artifact
     * @param packId the registered id of the pack that holds the version in force
     * @param descriptorPackId the {@code pack_id} that pack's descriptor declares
     * @param level the level that pack is configured at
     * @param policy the artifact's mutability level along the closure, and the pack that set it
     *     ({@link PerPackPolicy#levelIn})
     */
    public record Winner(
            Urn urn, PackIdentifier packId, PackUlid descriptorPackId, PackLevel level, PerPackPolicy.Level policy) {

        /**
         * Checks the fields.
         *
         * @param urn the artifact
         * @param packId the holding pack's configured identifier
         * @param descriptorPackId the holding pack's descriptor {@code pack_id}
         * @param level the holding pack's level
         * @param policy the artifact's level along the closure
         */
        public Winner {
            Objects.requireNonNull(urn, "urn");
            Objects.requireNonNull(packId, "packId");
            Objects.requireNonNull(descriptorPackId, "descriptorPackId");
            Objects.requireNonNull(level, "level");
            Objects.requireNonNull(policy, "policy");
        }
    }

    /**
     * Checks and copies the fields.
     *
     * @param winners each held URN with its winner
     * @param layerOverrides every replaced version
     * @param displacements every displaced copy, for integrity
     * @param presets each preset id with its merged requirement
     * @param floor the floor over every governing preset copy
     */
    public MergedClosure {
        winners = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(winners, "winners")));
        layerOverrides = List.copyOf(Objects.requireNonNull(layerOverrides, "layerOverrides"));
        displacements = List.copyOf(Objects.requireNonNull(displacements, "displacements"));
        presets = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(presets, "presets")));
        Objects.requireNonNull(floor, "floor");
    }

    /**
     * A merge whose integrity judges nothing: its winners and records, with no displaced copy, for a caller that reads
     * only what is in force.
     *
     * @param winners each held URN with its winner
     * @param layerOverrides every replaced version
     * @param presets each preset id with its merged requirement
     * @param floor the floor over every governing preset copy
     */
    public MergedClosure(
            Map<Urn, Winner> winners,
            List<LayerOverride> layerOverrides,
            Map<String, MergedPreset> presets,
            RequiredFloor floor) {
        this(winners, layerOverrides, List.of(), presets, floor);
    }

    /**
     * The version of an artifact in force.
     *
     * @param urn the artifact
     * @return its winner; empty when no pack of the closure holds it
     */
    public Optional<Winner> winnerOf(Urn urn) {
        return Optional.ofNullable(winners.get(Objects.requireNonNull(urn, "urn")));
    }
}
