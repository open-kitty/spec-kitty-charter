package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackUlid;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The layer merge: the one winner function over a composed closure, its facts and its policies (FR-009 to FR-012,
 * rules C15, C17 and C18 as ADR-0095 restates them). It is pure: it reads what it is given and answers a
 * {@link MergedClosure}; it reads no store, holds no state and judges nothing the compose has not judged.
 *
 * <p>The copy of an artifact id in force follows what the packs build on ({@code depends_on} and {@code parent_pack};
 * ruling A), never a pack's label or place:
 *
 * <ol>
 *   <li>The holder that builds on every other holder wins, and its copy replaces the others whole: nothing of a
 *       replaced copy is read. The compose has refused a holder that replaces a copy without a replacement entry (a1).
 *   <li>Holders that no one holder builds on all of contest the id. The compose has refused the contest unless a
 *       settlement settles it ({@link PackCompositionResolver#settle}), and the member it names holds the copy in
 *       force.
 *   <li>A step {@code action:<M>/<step>} is part of {@code M}: the step of the pack whose {@code M} is in force, or
 *       else of the holder of the step that pack builds on, is in force (design section 3, Steps). A step contest no
 *       entry settles can reach this function, since the compose leaves steps out of its contests: it is refused here
 *       with {@code pack_sibling_conflict}, never decided by load order.
 * </ol>
 *
 * <p>Every replacement, and every copy a settlement displaces, is answered as a {@link MergedClosure.Displacement}, so
 * the edge-index rules judge each by integrity (C21, DC-5).
 */
public final class LayerMerge {

    private LayerMerge() {}

    /**
     * What merging a closure answered: the merge, or the refusal the merge met and the displacements it had placed
     * before it, in the order it met them, so a caller judges the displacements it met first (C21) ahead of the
     * refusal, as the merge met them (#639).
     */
    public sealed interface Attempt permits Merged, Refused {}

    /**
     * The merge answered.
     *
     * @param closure the merge; its {@link MergedClosure#layerOverrides()} are every override placed
     */
    public record Merged(MergedClosure closure) implements Attempt {

        /**
         * Checks the field.
         *
         * @param closure the merge
         */
        public Merged {
            Objects.requireNonNull(closure, "closure");
        }
    }

    /**
     * The merge refused.
     *
     * @param refusal the refusal the merge met
     * @param overrides the layer overrides placed before the refusal, in the order the merge met them
     * @param displacements the replacements and settled displacements placed before the refusal, in the order the
     *     merge met them
     */
    public record Refused(
            CharterRefusal refusal, List<LayerOverride> overrides, List<MergedClosure.Displacement> displacements)
            implements Attempt {

        /**
         * Checks and copies the fields.
         *
         * @param refusal the refusal
         * @param overrides the overrides placed
         * @param displacements the displacements placed
         */
        public Refused {
            Objects.requireNonNull(refusal, "refusal");
            overrides = List.copyOf(Objects.requireNonNull(overrides, "overrides"));
            displacements = List.copyOf(Objects.requireNonNull(displacements, "displacements"));
        }
    }

    /**
     * Merges a composed closure, and answers a refusal the merge meets beside the displacements it placed first: a
     * contest no entry settles ({@code pack_sibling_conflict}).
     *
     * @param closure the composed closure, in closure order
     * @param factsByConfiguredId the facts each pack was read with, by configured identifier
     * @param policy the mutability policies of the closure's packs
     * @return the merge, or the refusal and the displacements placed before it
     */
    public static Attempt attempt(
            List<PackUnderResolution> closure,
            Map<String, PackCompositionFacts> factsByConfiguredId,
            PerPackPolicy policy) {
        Objects.requireNonNull(closure, "closure");
        Objects.requireNonNull(factsByConfiguredId, "factsByConfiguredId");
        Objects.requireNonNull(policy, "policy");
        List<PackUlid> closurePackIds =
                closure.stream().map(PackUnderResolution::descriptorId).toList();
        PackCompositionResolver.BuildsOn order = PackCompositionResolver.BuildsOn.of(closure);
        Map<Urn, MergedClosure.Winner> winners = new LinkedHashMap<>();
        List<LayerOverride> overrides = new ArrayList<>();
        List<MergedClosure.Displacement> displacements = new ArrayList<>();
        Map<Urn, List<PackUnderResolution>> holdersByUrn = holdersByUrn(closure);
        for (Map.Entry<Urn, List<PackUnderResolution>> held : holdersByUrn.entrySet()) {
            Urn urn = held.getKey();
            List<PackUnderResolution> holders = held.getValue();
            Optional<PackUnderResolution> inForce;
            try {
                inForce = inForce(urn, holders, closure, order, holdersByUrn, displacements);
            } catch (CharterRefusal refused) {
                return new Refused(refused, overrides, displacements);
            }
            if (inForce.isEmpty()) {
                // Every copy is a step held only on the lines of contestants that lost (design section 3, Steps).
                continue;
            }
            PackUnderResolution winner = inForce.get();
            winners.put(urn, winnerOf(winner, urn, policy.levelIn(closurePackIds, urn)));
            // A step's copies are judged on the line of the copy in force: the entries on its mission type stand for
            // it, and a step on a displaced contestant's line was displaced with the mission type.
            List<PackUnderResolution> judged = StepHolding.missionTypeOf(urn).isPresent()
                    ? holders.stream()
                            .filter(holder -> holder.equals(winner) || order.on(winner, holder))
                            .toList()
                    : holders;
            for (PackUnderResolution holder : judged) {
                for (PackUnderResolution replaced : order.directlyBelow(holder, judged)) {
                    displacements.add(displacement(urn, holder, replaced, List.of(holder), false));
                }
            }
            for (PackUnderResolution loser : judged) {
                if (!loser.equals(winner) && judged.stream().anyMatch(holder -> order.on(holder, loser))) {
                    overrides.add(overrideOf(urn, winner, loser));
                }
            }
        }
        Map<String, MergedClosure.MergedPreset> presets = mergedPresets(closure, factsByConfiguredId, order);
        MergedClosure merged = new MergedClosure(
                winners,
                overrides,
                displacements,
                presets,
                floorOf(closure, factsByConfiguredId, winners.keySet()),
                dependenciesOf(closure, order));
        return new Merged(merged);
    }

    /**
     * The holder whose copy of an id is in force, or none (design section 3). A settled contest adds a displacement
     * for each contestant copy it displaces (DC-5).
     */
    private static Optional<PackUnderResolution> inForce(
            Urn urn,
            List<PackUnderResolution> holders,
            List<PackUnderResolution> closure,
            PackCompositionResolver.BuildsOn order,
            Map<Urn, List<PackUnderResolution>> holdersByUrn,
            List<MergedClosure.Displacement> displacements) {
        Optional<Urn> missionType = StepHolding.missionTypeOf(urn);
        if (missionType.isEmpty()) {
            return Optional.of(winnerAmong(urn, holders, closure, order, displacements));
        }
        List<PackUnderResolution> typeHolders = holdersByUrn.getOrDefault(missionType.get(), List.of());
        if (typeHolders.isEmpty()) {
            return Optional.of(stepAmong(urn, holders, order, Optional.empty()));
        }
        // M's own entry in the closure order judges M's displacements; the step reads M's copy in force only.
        PackUnderResolution type = winnerAmong(missionType.get(), typeHolders, closure, order, new ArrayList<>());
        if (holders.contains(type)) {
            return Optional.of(type);
        }
        List<PackUnderResolution> below =
                holders.stream().filter(holder -> order.on(type, holder)).toList();
        if (below.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(stepAmong(urn, below, order, Optional.of(type)));
    }

    /**
     * The one maximal holder of an id, or the member a settlement names when two or more contest it; a contest no
     * settlement settles is refused, never decided by order.
     */
    private static PackUnderResolution winnerAmong(
            Urn urn,
            List<PackUnderResolution> holders,
            List<PackUnderResolution> closure,
            PackCompositionResolver.BuildsOn order,
            List<MergedClosure.Displacement> displacements) {
        List<PackUnderResolution> contestants = order.maximal(holders);
        if (contestants.size() == 1) {
            return contestants.getFirst();
        }
        return switch (PackCompositionResolver.settle(closure, urn.toString(), contestants)) {
            case PackCompositionResolver.Settlement.Settled settled -> {
                List<PackUnderResolution> judgedWithout = new ArrayList<>(List.of(settled.winner()));
                judgedWithout.addAll(settled.settlers());
                contestants.stream()
                        .filter(contestant -> !contestant.equals(settled.winner()))
                        .forEach(displaced ->
                                displacements.add(displacement(urn, settled.winner(), displaced, judgedWithout, true)));
                yield settled.winner();
            }
            case PackCompositionResolver.Settlement.Unsettled unsettled -> throw refused(urn, contestants, unsettled);
        };
    }

    /**
     * The one maximal holder of a step among the given holders; two or more are a step contest no entry settles, since
     * the entries name the mission type, which is refused.
     */
    private static PackUnderResolution stepAmong(
            Urn step,
            List<PackUnderResolution> holders,
            PackCompositionResolver.BuildsOn order,
            Optional<PackUnderResolution> type) {
        List<PackUnderResolution> contestants = order.maximal(holders);
        if (contestants.size() == 1) {
            return contestants.getFirst();
        }
        String clause = type.map(pack -> "the mission type in force is the copy of `"
                        + pack.descriptor().name() + "` ("
                        + pack.descriptor().packId() + "), which holds no copy of the step and builds on both; hold"
                        + " the step there to replace them, or keep it in one of them")
                .orElse("none builds on the others; declare depends_on between them, or keep the step in one of them");
        throw new CharterRefusal(
                RefusalCode.PACK_SIBLING_CONFLICT,
                "packs " + describe(contestants) + " both hold `" + step + "`, and " + clause,
                contestants.stream().map(LayerMerge::refusalPack).toList());
    }

    private static MergedClosure.Displacement displacement(
            Urn urn,
            PackUnderResolution by,
            PackUnderResolution displaced,
            List<PackUnderResolution> judgedWithout,
            boolean settled) {
        return new MergedClosure.Displacement(
                urn,
                by.configured().id(),
                displaced.configured().id(),
                judgedWithout.stream().map(PackUnderResolution::descriptorId).toList(),
                settled);
    }

    private static RefusalPack refusalPack(PackUnderResolution pack) {
        return new RefusalPack(
                pack.descriptorId(), pack.configured().id(), pack.descriptor().name());
    }

    /** One preset id's copies: the pack that holds each, in closure order. */
    private record Copy(PackUnderResolution pack, Preset preset) {}

    /** Every copy of every preset id, in closure order; the ids in the order the closure first holds them. */
    private static Map<String, List<Copy>> copiesById(
            List<PackUnderResolution> closure, Map<String, PackCompositionFacts> facts) {
        Map<String, List<Copy>> copies = new LinkedHashMap<>();
        for (PackUnderResolution pack : closure) {
            for (Preset preset : factsOf(pack, facts).presets()) {
                copies.computeIfAbsent(preset.id(), ignored -> new ArrayList<>())
                        .add(new Copy(pack, preset));
            }
        }
        return copies;
    }

    private static PackCompositionFacts factsOf(PackUnderResolution pack, Map<String, PackCompositionFacts> facts) {
        return facts.getOrDefault(pack.configured().id().value(), PackCompositionFacts.NONE);
    }

    /**
     * Each preset id with the copy whose selection applies and the union of the must-have items of every copy (ruling
     * B, DC-2, DC-7; design section 6). The copy that applies is the one of the holder that builds on every other
     * holder; the compose has refused a holder that replaces a copy without a preset replacement entry, and two
     * holders of which neither builds on the other ({@link PackCompositionResolver#presetContests}). A preset id with
     * no such holder has no copy applied, since no order may pick one. A replaced copy keeps its must-have items: the
     * requirement only tightens.
     */
    private static Map<String, MergedClosure.MergedPreset> mergedPresets(
            List<PackUnderResolution> closure,
            Map<String, PackCompositionFacts> facts,
            PackCompositionResolver.BuildsOn order) {
        return presetsOf(closure, facts, order);
    }

    /**
     * Each preset id of a composed closure with the copy whose selection applies and the union of every copy's must-have
     * items, by the one rule the merge applies (ruling B, DC-2, DC-7; design section 6): the reads that list the
     * closure's presets ask this, so the merge and the reads never pick two copies.
     *
     * @param closure the composed closure, in closure order
     * @param factsByConfiguredId the facts each pack was read with, by configured identifier
     * @return each preset id with an applied copy, in first-seen order of the ids
     */
    public static Map<String, MergedClosure.MergedPreset> mergedPresets(
            List<PackUnderResolution> closure, Map<String, PackCompositionFacts> factsByConfiguredId) {
        Objects.requireNonNull(closure, "closure");
        Objects.requireNonNull(factsByConfiguredId, "factsByConfiguredId");
        return presetsOf(closure, factsByConfiguredId, PackCompositionResolver.BuildsOn.of(closure));
    }

    private static Map<String, MergedClosure.MergedPreset> presetsOf(
            List<PackUnderResolution> closure,
            Map<String, PackCompositionFacts> facts,
            PackCompositionResolver.BuildsOn order) {
        Map<String, MergedClosure.MergedPreset> merged = new LinkedHashMap<>();
        copiesById(closure, facts).forEach((id, copies) -> {
            List<PackUnderResolution> winners =
                    order.maximal(copies.stream().map(Copy::pack).distinct().toList());
            if (winners.size() != 1) {
                return;
            }
            PackUnderResolution winner = winners.getFirst();
            Preset applied = copies.stream()
                    .filter(copy -> copy.pack().equals(winner))
                    .findFirst()
                    .orElseThrow()
                    .preset();
            merged.put(id, new MergedClosure.MergedPreset(applied, winner.descriptorId(), mustHaveOf(copies)));
        });
        return merged;
    }

    /** The must-have items of the copies given, each once, in closure order. */
    private static List<Urn> mustHaveOf(List<Copy> copies) {
        Set<Urn> items = new LinkedHashSet<>();
        copies.forEach(copy -> copy.preset()
                .required()
                .forEach((kind, ids) -> ids.forEach(id -> items.add(new Urn(NodeKind.of(kind), id)))));
        return List.copyOf(items);
    }

    /**
     * The floor over every copy of every preset the closure holds, restricted to the artifacts a pack of it holds
     * (ruling B, DC-2, A10), which {@link #attempt} answers with the winners but which is judged on no replacement: a
     * closure whose replacement integrity forbids still has this floor.
     *
     * @param closure the composed closure, in closure order
     * @param factsByConfiguredId the facts each pack was read with, by configured identifier
     * @return the union floor
     */
    public static RequiredFloor floorOf(
            List<PackUnderResolution> closure, Map<String, PackCompositionFacts> factsByConfiguredId) {
        Objects.requireNonNull(closure, "closure");
        Objects.requireNonNull(factsByConfiguredId, "factsByConfiguredId");
        return floorOf(closure, factsByConfiguredId, holdersByUrn(closure).keySet());
    }

    /** The floor over every copy of every preset, restricted to what the merged closure holds (DC-2, A10). */
    private static RequiredFloor floorOf(
            List<PackUnderResolution> closure, Map<String, PackCompositionFacts> facts, Set<Urn> held) {
        return RequiredFloor.of(
                closure.stream()
                        .map(pack -> Map.entry(
                                pack.descriptor().packId(), factsOf(pack, facts).presets()))
                        .toList(),
                held);
    }

    /**
     * Each pack of the closure with the packs it builds on, by configured identifier: the dependency order the reads
     * order overriders by (DC-14).
     */
    private static Map<PackIdentifier, Set<PackIdentifier>> dependenciesOf(
            List<PackUnderResolution> closure, PackCompositionResolver.BuildsOn order) {
        Map<PackIdentifier, Set<PackIdentifier>> dependencies = new LinkedHashMap<>();
        for (PackUnderResolution pack : closure) {
            dependencies.put(
                    pack.configured().id(),
                    closure.stream()
                            .filter(other -> order.on(pack, other))
                            .map(other -> other.configured().id())
                            .collect(Collectors.toUnmodifiableSet()));
        }
        return dependencies;
    }

    /** The winner as the reads answer it: the artifact, the pack that holds it, and its policy along the closure. */
    private static MergedClosure.Winner winnerOf(PackUnderResolution pack, Urn urn, PerPackPolicy.Level policy) {
        return new MergedClosure.Winner(urn, pack.configured().id(), pack.descriptorId(), policy);
    }

    private static LayerOverride overrideOf(Urn urn, PackUnderResolution winner, PackUnderResolution loser) {
        return new LayerOverride(urn, sideOf(winner), sideOf(loser));
    }

    /** One side of a record: the pack that holds the version. */
    private static LayerOverride.Side sideOf(PackUnderResolution pack) {
        return new LayerOverride.Side(pack.configured().id());
    }

    /** Every held URN with the packs that hold it, in closure order; the URNs in the order the closure first holds them. */
    private static Map<Urn, List<PackUnderResolution>> holdersByUrn(List<PackUnderResolution> closure) {
        Map<Urn, List<PackUnderResolution>> holders = new LinkedHashMap<>();
        for (PackUnderResolution pack : closure) {
            for (String referable : pack.referableArtifacts()) {
                Urn.parse(referable).ifPresent(urn -> {
                    List<PackUnderResolution> held = holders.computeIfAbsent(urn, ignored -> new ArrayList<>());
                    if (!held.contains(pack)) {
                        held.add(pack);
                    }
                });
            }
        }
        return holders;
    }

    private static String describe(List<PackUnderResolution> packs) {
        return packs.stream()
                .map(pack -> "`" + pack.descriptor().name() + "` ("
                        + pack.descriptor().packId() + ")")
                .collect(Collectors.joining(" and "));
    }

    /** The refusal of a contest no settlement settles, with the compose's reason and the packs it names. */
    private static CharterRefusal refused(
            Urn urn, List<PackUnderResolution> contestants, PackCompositionResolver.Settlement.Unsettled unsettled) {
        return new CharterRefusal(
                RefusalCode.PACK_SIBLING_CONFLICT,
                "packs " + describe(contestants) + " both hold `" + urn + "`, and none builds on the others; "
                        + unsettled.reason(),
                unsettled.named().stream().map(LayerMerge::refusalPack).toList());
    }
}
