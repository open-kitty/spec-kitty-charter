package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.LifecycleFacts.EnhancementFacts;
import ai.speckitty.charter.packs.domain.LifecycleFacts.OwnedEntries;
import ai.speckitty.charter.packs.domain.LifecycleFacts.TypeFacts;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.ReferenceFacts.AddedGuardsView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.BindingView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.GuardEntryView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.LifecycleView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.StepGuard;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Work-package lifecycle references across packs, judged in a composed closure (ADR-0089 decisions 6, 7 and 10): what
 * the per-pack closure ({@link ai.speckitty.charter.packs.domain.rules.ReferenceClosure}) leaves to the composition.
 *
 * <ul>
 *   <li>A pack-qualified {@code <pack>::lifecycle:<id>} or {@code <pack>::guard:<id>} names a pack of the writer's own
 *       {@code depends_on} closure ({@code pack_reference_pack_missing} otherwise) that holds the lifecycle or guard
 *       ({@code pack_reference_artifact_missing} otherwise). A lifecycle's own guard references resolve in its own
 *       pack's closure.
 *   <li>A mission type's binding fits a lifecycle of another pack by the same rule, and in the same words, as one of
 *       its own pack ({@link LifecycleBindingRule}); a guard entry's {@code config} fits the named guard's
 *       {@code config_schema}.
 *   <li>A step enhancement's {@code add_lifecycle_guards} is judged with its target: refused when the target step's
 *       mission type has no {@code work_package_lifecycle}, and each entry must address an edge of that lifecycle. Its
 *       guards resolve in the enhancing pack's closure.
 * </ul>
 *
 * <p>A fault of fit is {@code pack_unreadable} with one {@code artifact_schema_error} violation at the writing file,
 * the code the per-pack closure records for the same fault. Whether a reference brings the lifecycle or guard into
 * force is not decided here (ADR-0089 decision 10).
 */
public final class LifecycleCompose {

    /** The phase's rule name. */
    public static final String RULE = "lifecycle_bindings";

    /**
     * The rule of a {@code run} or guard that names another pack's asset which declares no executable block: a fault of
     * what a pack wrote, which a write that proposes the packs refuses {@code validation_failed}
     * ({@link ClosureFault#isAuthoredByThePack()}).
     */
    static final String ASSET_RULE = "lifecycle_assets";

    private LifecycleCompose() {}

    /**
     * One member's lifecycle references within a closure, every fault kept.
     *
     * @param closure the composed closure, the member among it
     * @param member the pack whose artifacts write the references
     * @param factsOf each member's composition facts
     * @return the faults, mission types first, then the owned guard entries (each lifecycle's, then those of a mission
     *     type left out by {@link LifecycleFacts#withoutReferencesInto}), then step enhancements; empty when every
     *     reference resolves and fits
     */
    public static List<ClosureFault> faultsOf(
            List<PackUnderResolution> closure,
            PackUnderResolution member,
            Function<PackUnderResolution, PackCompositionFacts> factsOf) {
        Objects.requireNonNull(closure, "closure");
        Objects.requireNonNull(member, "member");
        Objects.requireNonNull(factsOf, "factsOf");
        PackCompositionFacts ownFacts = factsOf.apply(member);
        LifecycleFacts own = ownFacts.lifecycles();
        boolean writesNone = own.types().stream()
                .allMatch(type -> type.binding().isEmpty() && type.stepGuards().isEmpty());
        if (writesNone
                && own.lifecycleGuards().isEmpty()
                && own.enhancements().isEmpty()
                && own.assets().uses().isEmpty()) {
            return List.of();
        }
        Judge judge = new Judge(closure, factsOf);
        List<ClosureFault> faults = new ArrayList<>();
        for (TypeFacts type : own.types()) {
            judge.type(member, type).ifPresent(faults::add);
        }
        for (OwnedEntries lifecycle : own.lifecycleGuards()) {
            for (StepGuard guard : lifecycle.entries()) {
                judge.crossPackGuard(member, lifecycle.file(), guard.where(), guard.entry())
                        .ifPresent(faults::add);
            }
        }
        for (LifecycleFacts.OwnedAssetUses owned : own.assets().uses()) {
            for (LifecycleFacts.AssetUse use : owned.uses()) {
                judge.crossPackAsset(member, owned.file(), use).ifPresent(faults::add);
            }
        }
        for (EnhancementCompose.StepEnhancement enhancement : EnhancementCompose.stepEnhancementsOf(ownFacts.edges())) {
            EnhancementFacts added =
                    own.enhancements().get(enhancement.enhancement().id());
            if (added != null && !added.added().isEmpty()) {
                judge.enhancement(member, enhancement, added).ifPresent(faults::add);
            }
        }
        return List.copyOf(faults);
    }

    /** The closure's lookups, built once per member. */
    private static final class Judge {
        private final Function<PackUnderResolution, PackCompositionFacts> factsOf;
        private final Map<String, PackUnderResolution> byId = new HashMap<>();
        private final Map<String, PackUnderResolution> byName = new HashMap<>();

        Judge(List<PackUnderResolution> closure, Function<PackUnderResolution, PackCompositionFacts> factsOf) {
            this.factsOf = factsOf;
            for (PackUnderResolution pack : closure) {
                byId.putIfAbsent(pack.descriptor().packId(), pack);
                byName.putIfAbsent(pack.descriptor().name(), pack);
            }
        }

        /** The pack a qualifier names in the writer's closure, or the fault that it is missing or outside. */
        private Lookup pack(PackUnderResolution writer, String name, String writes) {
            PackUnderResolution target = byName.get(name);
            if (target == null) {
                return Lookup.fault(missing(writer, writes + ", but the compose holds no pack named `" + name + "`"));
            }
            Set<String> dependsOn = PackGraph.dependsOnClosure(
                    writer.descriptor().packId(), PackCompositionResolver.descriptorLookup(byId));
            if (!dependsOn.contains(target.descriptor().packId())) {
                return Lookup.fault(ClosureFault.of(
                        PackOrigins.of(writer.configured().id()),
                        RefusalCode.PACK_REFERENCE_PACK_MISSING,
                        writes + ", but pack `" + name + "` is outside its depends_on closure",
                        List.of(refusalPack(writer), refusalPack(target))));
            }
            return Lookup.found(target);
        }

        Optional<ClosureFault> type(PackUnderResolution member, TypeFacts type) {
            String typeLabel = "mission_type '" + type.id() + "' in pack `"
                    + member.descriptor().name() + "`";
            for (StepGuard guard : type.stepGuards()) {
                Optional<ClosureFault> fault = crossPackGuard(member, type.file(), guard.where(), guard.entry());
                if (fault.isPresent()) {
                    return fault;
                }
            }
            if (type.binding().isEmpty()) {
                return Optional.empty();
            }
            BindingView binding = type.binding().get();
            // The per-pack closure's order: the lifecycle and its fit, then the added guards.
            if (binding.crossPack()) {
                Optional<ClosureFault> fault = crossPackLifecycle(member, type, typeLabel, binding);
                if (fault.isPresent()) {
                    return fault;
                }
            }
            for (AddedGuardsView added : binding.addGuards()) {
                for (GuardEntryView entry : added.guards()) {
                    Optional<ClosureFault> fault = crossPackGuard(
                            member, type.file(), "add_guards " + added.edge().described(), entry);
                    if (fault.isPresent()) {
                        return fault;
                    }
                }
            }
            return Optional.empty();
        }

        private Optional<ClosureFault> crossPackLifecycle(
                PackUnderResolution member, TypeFacts type, String typeLabel, BindingView binding) {
            String writes = typeLabel + " writes the lifecycle `" + binding.spelling() + "`";
            Lookup holder = pack(member, packOf(binding.spelling()), writes);
            if (holder.fault().isPresent()) {
                return holder.fault();
            }
            PackUnderResolution target = holder.pack().orElseThrow();
            LifecycleView lifecycle =
                    factsOf.apply(target).lifecycles().lifecycles().get(binding.lifecycleId());
            if (lifecycle == null) {
                return Optional.of(ClosureFault.of(
                        PackOrigins.of(member.configured().id()),
                        RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING,
                        writes + ", but pack `" + target.descriptor().name() + "` does not hold `lifecycle:"
                                + binding.lifecycleId() + "`",
                        List.of(refusalPack(member), refusalPack(target))));
            }
            return LifecycleBindingRule.fault(binding, lifecycle)
                    .map(reason -> unfit(member, target, type.file(), typeLabel, reason));
        }

        Optional<ClosureFault> enhancement(
                PackUnderResolution member, EnhancementCompose.StepEnhancement enhancement, EnhancementFacts added) {
            String label = enhancement.enhancement() + " in pack `"
                    + member.descriptor().name() + "`";
            for (AddedGuardsView entry : added.added()) {
                for (GuardEntryView guard : entry.guards()) {
                    Optional<ClosureFault> fault = entry(
                            member,
                            added.file(),
                            "add_lifecycle_guards " + entry.edge().described(),
                            guard);
                    if (fault.isPresent()) {
                        return fault;
                    }
                }
            }
            Optional<PackUnderResolution> holder = enhancement.targetPack().isPresent()
                    ? Optional.ofNullable(byName.get(enhancement.targetPack().get()))
                    : Optional.of(member);
            Optional<Urn> typeUrn = StepHolding.missionTypeOf(enhancement.target());
            if (holder.isEmpty()
                    || typeUrn.isEmpty()
                    || !PackGraph.dependsOnClosure(
                                    member.descriptor().packId(), PackCompositionResolver.descriptorLookup(byId))
                            .contains(holder.get().descriptor().packId())) {
                return Optional.empty(); // the target check (C37) answers an unresolved target
            }
            Optional<TypeFacts> type = factsOf.apply(holder.get()).lifecycles().types().stream()
                    .filter(t -> t.id().equals(typeUrn.get().id()))
                    .findFirst();
            if (type.isEmpty()) {
                return Optional.empty(); // a type left out answers for itself, and C37 for a type not held
            }
            Optional<BindingView> binding = type.get().binding();
            if (binding.isEmpty()) {
                return Optional.of(unfit(
                        member,
                        holder.get(),
                        added.file(),
                        label,
                        "add_lifecycle_guards for " + enhancement.writtenTarget() + ", whose mission type "
                                + typeUrn.get() + " has no work_package_lifecycle (ADR-0089 decision 7)"));
            }
            Optional<LifecycleView> lifecycle = lifecycleOf(holder.get(), binding.get());
            if (lifecycle.isEmpty()) {
                return Optional.empty(); // the mission type's own check answers an unresolved lifecycle
            }
            for (AddedGuardsView entry : added.added()) {
                Optional<String> fault = LifecycleBindingRule.edgeFault(entry.edge(), lifecycle.get());
                if (fault.isPresent()) {
                    return Optional.of(unfit(
                            member,
                            holder.get(),
                            added.file(),
                            label,
                            "lifecycle '" + binding.get().spelling() + "': add_lifecycle_guards addresses "
                                    + entry.edge().described() + ", " + fault.get()));
                }
            }
            return Optional.empty();
        }

        /** The lifecycle a binding names, in the pack of the mission type that writes it, or in the pack it names. */
        private Optional<LifecycleView> lifecycleOf(PackUnderResolution typePack, BindingView binding) {
            PackUnderResolution holder = binding.crossPack() ? byName.get(packOf(binding.spelling())) : typePack;
            return Optional.ofNullable(holder)
                    .map(pack -> factsOf.apply(pack).lifecycles().lifecycles().get(binding.lifecycleId()));
        }

        /** A pack-qualified guard entry; a bare one was judged by the per-pack closure. */
        Optional<ClosureFault> crossPackGuard(
                PackUnderResolution writer, String file, String where, GuardEntryView entry) {
            return entry.crossPack() ? entry(writer, file, where, entry) : Optional.empty();
        }

        /** A guard entry of any spelling, resolved in the writer's closure, its config checked. */
        Optional<ClosureFault> entry(PackUnderResolution writer, String file, String where, GuardEntryView entry) {
            String writes =
                    "pack `" + writer.descriptor().name() + "` writes the guard `" + entry.spelling() + "` on " + where;
            PackUnderResolution target = writer;
            if (entry.crossPack()) {
                Lookup holder = pack(writer, packOf(entry.spelling()), writes);
                if (holder.fault().isPresent()) {
                    return holder.fault();
                }
                target = holder.pack().orElseThrow();
            }
            LifecycleFacts held = factsOf.apply(target).lifecycles();
            Map<String, Optional<ConfigValue>> guards = held.guards();
            if (!entry.crossPack() && !guards.containsKey(entry.guardId())) {
                // A bare guard names the writer's own pack: the per-pack closure's words and code.
                return Optional.of(unfit(
                        writer,
                        writer,
                        file,
                        "pack `" + writer.descriptor().name() + "`",
                        "guard '" + entry.guardId() + "' on " + where
                                + (held.heldGuards().contains(entry.guardId())
                                        ? ", which does not close"
                                        : ", which the pack does not hold")));
            }
            if (!guards.containsKey(entry.guardId())) {
                return Optional.of(ClosureFault.of(
                        PackOrigins.of(writer.configured().id()),
                        RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING,
                        writes + ", but pack `" + target.descriptor().name() + "` does not hold `guard:"
                                + entry.guardId() + "`",
                        target.equals(writer)
                                ? List.of(refusalPack(writer))
                                : List.of(refusalPack(writer), refusalPack(target))));
            }
            Optional<ConfigValue> schema = guards.get(entry.guardId());
            String named = "guard '" + entry.spelling() + "' on " + where;
            if (schema.isEmpty()) {
                return entry.config().isPresent()
                        ? Optional.of(unfit(
                                writer,
                                target,
                                file,
                                "pack `" + writer.descriptor().name() + "`",
                                named + ": guard '" + entry.guardId()
                                        + "' declares no config_schema, so its config cannot be checked"))
                        : Optional.empty();
            }
            List<String> problems =
                    factsOf.apply(writer).lifecycles().schemas().valueProblems(schema.get(), entry.config());
            return problems.isEmpty()
                    ? Optional.empty()
                    : Optional.of(unfit(
                            writer,
                            target,
                            file,
                            "pack `" + writer.descriptor().name() + "`",
                            named + ": the config of guard '" + entry.guardId() + "' does not fit its config_schema: "
                                    + String.join("; ", problems)));
        }

        /**
         * A reference to another pack's asset, resolved in the writer's {@code depends_on} closure (ADR-0054 decision
         * 11): the pack must be in it, hold the asset, and the asset must declare an {@code executable} block.
         */
        Optional<ClosureFault> crossPackAsset(PackUnderResolution writer, String file, LifecycleFacts.AssetUse use) {
            String writes = "pack `" + writer.descriptor().name() + "` writes the asset `" + use.spelling() + "` on "
                    + use.where();
            Lookup holder = pack(writer, packOf(use.spelling()), writes);
            if (holder.fault().isPresent()) {
                return holder.fault();
            }
            PackUnderResolution target = holder.pack().orElseThrow();
            LifecycleFacts.AssetFacts held = factsOf.apply(target).lifecycles().assets();
            if (!held.held().contains(use.assetId())) {
                return Optional.of(ClosureFault.of(
                        PackOrigins.of(writer.configured().id()),
                        RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING,
                        writes + ", but pack `" + target.descriptor().name() + "` does not hold `asset:" + use.assetId()
                                + "`",
                        List.of(refusalPack(writer), refusalPack(target))));
            }
            if (!held.executable().contains(use.assetId())) {
                ClosureFault unfit = unfit(
                        writer,
                        target,
                        file,
                        "pack `" + writer.descriptor().name() + "`",
                        use.where() + " " + use.spelling() + ", which declares no executable block");
                return Optional.of(ClosureFault.of(
                        unfit.origin(), ASSET_RULE, unfit.code(), unfit.detail(), unfit.packs(), unfit.violations()));
            }
            return Optional.empty();
        }

        private static ClosureFault missing(PackUnderResolution writer, String detail) {
            return ClosureFault.of(
                    PackOrigins.of(writer.configured().id()),
                    RefusalCode.PACK_REFERENCE_PACK_MISSING,
                    detail,
                    List.of(refusalPack(writer)));
        }

        /** A fault of fit: {@code pack_unreadable}, with the per-pack closure's code and reason at the writing file. */
        private static ClosureFault unfit(
                PackUnderResolution writer, PackUnderResolution holder, String file, String label, String reason) {
            List<RefusalPack> named = holder.equals(writer)
                    ? List.of(refusalPack(writer))
                    : List.of(refusalPack(writer), refusalPack(holder));
            return ClosureFault.of(
                    PackOrigins.of(writer.configured().id()),
                    RefusalCode.PACK_UNREADABLE,
                    label + ": " + reason,
                    named,
                    List.of(new RefusalViolation(file, PackCodes.ARTIFACT_SCHEMA_ERROR.value(), reason)),
                    List.of());
        }
    }

    /**
     * The pack name of a pack-qualified spelling.
     *
     * @param spelling the spelling, {@code <pack>::<kind>:<id>}
     * @return the pack name
     */
    public static String packOf(String spelling) {
        return spelling.substring(0, spelling.indexOf("::"));
    }

    private static RefusalPack refusalPack(PackUnderResolution pack) {
        return new RefusalPack(
                pack.descriptorId(), pack.configured().id(), pack.descriptor().name());
    }

    /** A pack found, or the fault that it is not. */
    private record Lookup(Optional<PackUnderResolution> pack, Optional<ClosureFault> fault) {
        static Lookup found(PackUnderResolution pack) {
            return new Lookup(Optional.of(pack), Optional.empty());
        }

        static Lookup fault(ClosureFault fault) {
            return new Lookup(Optional.empty(), Optional.of(fault));
        }
    }
}
