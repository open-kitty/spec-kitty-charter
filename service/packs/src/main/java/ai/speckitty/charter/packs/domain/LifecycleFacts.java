package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.ReferenceFacts.AddedGuardsView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.BindingView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.LifecycleView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.StepGuard;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * What a pack holds and writes that the composition judges across packs for work-package lifecycles (ADR-0089
 * decisions 6, 7 and 10): the lifecycles and guards it holds that close, so another pack's reference can be resolved
 * and checked against them; and the references its mission types, lifecycles and step enhancements write that only the
 * composition can judge, through the writer's {@code depends_on} closure.
 *
 * @param lifecycles the lifecycles the pack holds that close, by id
 * @param guards the guards the pack holds that close, by id, each with its {@code config_schema} when it declares one
 * @param types the mission types that bind a work-package lifecycle or guard a step transition
 * @param lifecycleGuards each lifecycle's guard entries, with the file that writes them
 * @param enhancements each step enhancement's {@code add_lifecycle_guards}, by its id, with its file
 * @param schemas the port that checks a guard entry's {@code config} against its guard's {@code config_schema}
 * @param heldGuards the ids of every guard the pack holds, those that do not close included, so a reference to one that
 *     does not close is worded as the per-pack closure words it
 */
public record LifecycleFacts(
        Map<String, LifecycleView> lifecycles,
        Map<String, Optional<ConfigValue>> guards,
        List<TypeFacts> types,
        List<OwnedEntries> lifecycleGuards,
        Map<String, EnhancementFacts> enhancements,
        ConfigSchemas schemas,
        Set<String> heldGuards) {

    /** A pack that holds and writes nothing of the kind. */
    public static final LifecycleFacts NONE =
            new LifecycleFacts(Map.of(), Map.of(), List.of(), List.of(), Map.of(), ReferenceFacts.NONE.schemas());

    /**
     * Checks the fields and copies the collections, keeping their order.
     *
     * @param lifecycles the lifecycles
     * @param guards the guards
     * @param types the mission types
     * @param lifecycleGuards the lifecycles' guard entries
     * @param enhancements the enhancements' added lifecycle guards
     * @param schemas the config-schema port
     * @param heldGuards the held guards' ids
     */
    public LifecycleFacts {
        heldGuards = Set.copyOf(heldGuards);
        lifecycles = Collections.unmodifiableMap(new LinkedHashMap<>(lifecycles));
        guards = Collections.unmodifiableMap(new LinkedHashMap<>(guards));
        types = List.copyOf(types);
        lifecycleGuards = List.copyOf(lifecycleGuards);
        enhancements = Collections.unmodifiableMap(new LinkedHashMap<>(enhancements));
        Objects.requireNonNull(schemas, "schemas");
    }

    /**
     * Facts whose held guards are exactly those that close.
     *
     * @param lifecycles the lifecycles
     * @param guards the guards that close
     * @param types the mission types
     * @param lifecycleGuards the lifecycles' guard entries
     * @param enhancements the enhancements' added lifecycle guards
     * @param schemas the config-schema port
     */
    public LifecycleFacts(
            Map<String, LifecycleView> lifecycles,
            Map<String, Optional<ConfigValue>> guards,
            List<TypeFacts> types,
            List<OwnedEntries> lifecycleGuards,
            Map<String, EnhancementFacts> enhancements,
            ConfigSchemas schemas) {
        this(lifecycles, guards, types, lifecycleGuards, enhancements, schemas, guards.keySet());
    }

    /**
     * The facts without what an artifact the write removes contributed: a mission type's, a lifecycle's or a step
     * enhancement's entries. A per-file write that adds or changes a mission type, lifecycle, guard or step
     * enhancement, which no route offers today, must rebuild these facts from the staged pack instead.
     *
     * @param artifact the removed artifact
     * @return the facts
     */
    public LifecycleFacts without(Urn artifact) {
        String id = artifact.id();
        return switch (artifact.kind()) {
            case MISSION_TYPE ->
                new LifecycleFacts(
                        lifecycles,
                        guards,
                        types.stream().filter(type -> !type.id().equals(id)).toList(),
                        lifecycleGuards,
                        enhancements,
                        schemas,
                        heldGuards);
            case LIFECYCLE -> {
                Map<String, LifecycleView> kept = new LinkedHashMap<>(lifecycles);
                kept.remove(id);
                yield new LifecycleFacts(
                        kept,
                        guards,
                        types,
                        lifecycleGuards.stream()
                                .filter(owned -> !owned.file().equals("lifecycles/" + id + ".lifecycle.yaml"))
                                .toList(),
                        enhancements,
                        schemas,
                        heldGuards);
            }
            case STEP_ENHANCEMENT -> {
                Map<String, EnhancementFacts> kept = new LinkedHashMap<>(enhancements);
                kept.remove(id);
                yield new LifecycleFacts(lifecycles, guards, types, lifecycleGuards, kept, schemas, heldGuards);
            }
            default -> this;
        };
    }

    /**
     * The facts without the lifecycle and guard references into the named packs, which the composition then does not
     * judge. A mission type whose lifecycle is one of theirs is left out, since neither its fit nor an enhancement of it
     * can be judged without that lifecycle; its other guard entries are kept and judged as owned entries, after the kept
     * types, every fault kept.
     *
     * @param packNames the names of the packs
     * @return the facts
     */
    public LifecycleFacts withoutReferencesInto(Set<String> packNames) {
        List<TypeFacts> keptTypes = new ArrayList<>();
        List<OwnedEntries> keptEntries = new ArrayList<>();
        lifecycleGuards.forEach(
                owned -> keptEntries.add(new OwnedEntries(owned.file(), stepGuards(owned.entries(), packNames))));
        for (TypeFacts type : types) {
            List<StepGuard> steps = stepGuards(type.stepGuards(), packNames);
            Optional<BindingView> binding = type.binding()
                    .map(bound -> new BindingView(
                            bound.crossPack(),
                            bound.lifecycleId(),
                            bound.spelling(),
                            bound.moves(),
                            bound.completion(),
                            addedGuards(bound.addGuards(), packNames)));
            if (binding.filter(bound -> bound.crossPack() && into(packNames, bound.spelling()))
                    .isEmpty()) {
                keptTypes.add(new TypeFacts(type.id(), type.file(), binding, steps));
                continue;
            }
            List<StepGuard> orphaned = new ArrayList<>(steps);
            binding.orElseThrow()
                    .addGuards()
                    .forEach(added -> added.guards()
                            .forEach(entry -> orphaned.add(
                                    new StepGuard("add_guards " + added.edge().described(), entry))));
            keptEntries.add(new OwnedEntries(type.file(), orphaned));
        }
        Map<String, EnhancementFacts> keptEnhancements = new LinkedHashMap<>();
        enhancements.forEach((id, own) ->
                keptEnhancements.put(id, new EnhancementFacts(own.file(), addedGuards(own.added(), packNames))));
        return new LifecycleFacts(lifecycles, guards, keptTypes, keptEntries, keptEnhancements, schemas, heldGuards);
    }

    private static List<StepGuard> stepGuards(List<StepGuard> entries, Set<String> packNames) {
        return entries.stream()
                .filter(guard -> !(guard.entry().crossPack()
                        && into(packNames, guard.entry().spelling())))
                .toList();
    }

    private static List<AddedGuardsView> addedGuards(List<AddedGuardsView> added, Set<String> packNames) {
        return added.stream()
                .map(entry -> new AddedGuardsView(
                        entry.edge(),
                        entry.guards().stream()
                                .filter(guard -> !(guard.crossPack() && into(packNames, guard.spelling())))
                                .toList()))
                .toList();
    }

    private static boolean into(Set<String> packNames, String spelling) {
        return packNames.contains(LifecycleCompose.packOf(spelling));
    }

    /**
     * A mission type's binding and step transition guards.
     *
     * @param id the type's id
     * @param file the pack-relative path of its {@code *.mission-type.yaml}
     * @param binding its {@code work_package_lifecycle}, when it has one
     * @param stepGuards its steps' transition guard entries
     */
    public record TypeFacts(String id, String file, Optional<BindingView> binding, List<StepGuard> stepGuards) {
        /**
         * Checks the fields and copies the list.
         *
         * @param id the id
         * @param file the file
         * @param binding the binding
         * @param stepGuards the step guards
         */
        public TypeFacts {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(file, "file");
            Objects.requireNonNull(binding, "binding");
            stepGuards = List.copyOf(stepGuards);
        }
    }

    /**
     * The guard entries an artifact writes, each with where it stands.
     *
     * @param file the pack-relative path of the artifact's file
     * @param entries the entries
     */
    public record OwnedEntries(String file, List<StepGuard> entries) {
        /**
         * Checks the fields and copies the list.
         *
         * @param file the file
         * @param entries the entries
         */
        public OwnedEntries {
            Objects.requireNonNull(file, "file");
            entries = List.copyOf(entries);
        }
    }

    /**
     * A step enhancement's {@code add_lifecycle_guards}.
     *
     * @param file the pack-relative path of its {@code *.step-enhancement.yaml}
     * @param added the entries, in authored order
     */
    public record EnhancementFacts(String file, List<AddedGuardsView> added) {
        /**
         * Checks the fields and copies the list.
         *
         * @param file the file
         * @param added the entries
         */
        public EnhancementFacts {
            Objects.requireNonNull(file, "file");
            added = List.copyOf(added);
        }
    }
}
