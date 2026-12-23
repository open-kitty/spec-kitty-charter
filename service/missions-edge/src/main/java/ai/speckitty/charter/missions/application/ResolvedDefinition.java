package ai.speckitty.charter.missions.application;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.missions.domain.AddedGuards;
import ai.speckitty.charter.missions.domain.GuardEntry;
import ai.speckitty.charter.missions.domain.GuardReference;
import ai.speckitty.charter.missions.domain.Lifecycle;
import ai.speckitty.charter.missions.domain.LifecycleTransition;
import ai.speckitty.charter.missions.domain.MissionStep;
import ai.speckitty.charter.missions.domain.MissionType;
import ai.speckitty.charter.missions.domain.StepTransition;
import ai.speckitty.charter.missions.domain.WorkPackageLifecycle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The complete definition a governed executor interprets, as a mission-type read serves it (ADR-0089 decision 11):
 * the resolved work-package lifecycle with every guard that applies to each of its edges, each step's effective
 * Mission-level transitions, and the definitions of the guards named. Charter supplies it and evaluates nothing
 * (ADR-0050 decision 2).
 *
 * @param pack the name of the pack that holds the mission type
 * @param lifecycle the work-package lifecycle, resolved; empty when the type has none
 * @param stepTransitions each step of {@code steps}'s effective transitions, by step id, in step order
 * @param guards every guard the definition names, in the order of first mention
 */
public record ResolvedDefinition(
        String pack,
        Optional<ResolvedLifecycle> lifecycle,
        Map<String, List<ResolvedStepTransition>> stepTransitions,
        List<ResolvedGuard> guards) {

    /**
     * Checks the parts and copies the collections, keeping their order.
     *
     * @param pack the type's pack
     * @param lifecycle the lifecycle
     * @param stepTransitions the step transitions
     * @param guards the guards
     */
    public ResolvedDefinition {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(lifecycle, "lifecycle");
        Map<String, List<ResolvedStepTransition>> copy = new LinkedHashMap<>();
        stepTransitions.forEach((step, list) -> copy.put(step, List.copyOf(list)));
        stepTransitions = java.util.Collections.unmodifiableMap(copy);
        guards = List.copyOf(guards);
    }

    /** Where a guard entry comes from (plan item 5; the read's {@code source}). */
    public enum SourceKind {
        /** The lifecycle's own transition guard. */
        LIFECYCLE("lifecycle"),
        /** The mission type's {@code add_guards}, or a step transition's guard. */
        MISSION_TYPE("mission_type"),
        /** A step enhancement's {@code add_lifecycle_guards}, in force under an activation. */
        STEP_ENHANCEMENT("step_enhancement");

        private final String token;

        SourceKind(String token) {
            this.token = token;
        }

        /**
         * The token the read writes.
         *
         * @return the token
         */
        public String token() {
            return token;
        }
    }

    /**
     * The artifact a guard entry comes from.
     *
     * @param kind its kind
     * @param pack the name of the pack that holds it
     * @param id its id
     */
    public record Source(SourceKind kind, String pack, String id) {
        /**
         * Checks the parts.
         *
         * @param kind the kind
         * @param pack the pack
         * @param id the id
         */
        public Source {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(pack, "pack");
            Objects.requireNonNull(id, "id");
        }
    }

    /**
     * One guard entry that applies, resolved: every entry applies, and any failing blocking entry blocks; the order
     * carries no meaning.
     *
     * @param guard the guard's id
     * @param pack the name of the pack that holds the guard
     * @param config the entry's configuration, as authored
     * @param blocking whether a failure blocks, its default applied
     * @param source where the entry comes from
     */
    public record ResolvedGuardEntry(
            String guard, String pack, Optional<ConfigValue> config, boolean blocking, Source source) {
        /**
         * Checks the parts.
         *
         * @param guard the guard
         * @param pack the pack
         * @param config the config
         * @param blocking the blocking flag
         * @param source the source
         */
        public ResolvedGuardEntry {
            Objects.requireNonNull(guard, "guard");
            Objects.requireNonNull(pack, "pack");
            Objects.requireNonNull(config, "config");
            Objects.requireNonNull(source, "source");
        }
    }

    /**
     * One lifecycle edge, expanded: a single {@code from}, its event with the default applied.
     *
     * @param from the state it leaves
     * @param to the state it enters
     * @param event the event, {@value StepTransition#NEXT} when the lifecycle states none
     * @param guards every guard entry that applies
     */
    public record ResolvedTransition(String from, String to, String event, List<ResolvedGuardEntry> guards) {
        /**
         * Checks the parts and copies the guards.
         *
         * @param from the source state
         * @param to the target state
         * @param event the event
         * @param guards the guard entries
         */
        public ResolvedTransition {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            Objects.requireNonNull(event, "event");
            guards = List.copyOf(guards);
        }
    }

    /**
     * The work-package lifecycle a mission type references, resolved.
     *
     * @param ref the reference as authored
     * @param pack the name of the pack that holds the lifecycle
     * @param lifecycle the lifecycle
     * @param transitions its edges, expanded, in authored order, each with every guard entry that applies
     */
    public record ResolvedLifecycle(
            String ref, String pack, Lifecycle lifecycle, List<ResolvedTransition> transitions) {
        /**
         * Checks the parts and copies the transitions.
         *
         * @param ref the reference
         * @param pack the pack
         * @param lifecycle the lifecycle
         * @param transitions the transitions
         */
        public ResolvedLifecycle {
            Objects.requireNonNull(ref, "ref");
            Objects.requireNonNull(pack, "pack");
            Objects.requireNonNull(lifecycle, "lifecycle");
            transitions = List.copyOf(transitions);
        }
    }

    /**
     * One effective Mission-level transition of a step: authored, or the implicit one to the next step or {@code end}
     * (ADR-0050 decision 9).
     *
     * @param to the step it enters, or {@value StepTransition#END}
     * @param event the event, {@value StepTransition#NEXT} when none is stated
     * @param guards its guard entries
     * @param implicit whether the step authors no transitions and this is the one it has by default
     */
    public record ResolvedStepTransition(String to, String event, List<ResolvedGuardEntry> guards, boolean implicit) {
        /**
         * Checks the parts and copies the guards.
         *
         * @param to the target
         * @param event the event
         * @param guards the guard entries
         * @param implicit whether implicit
         */
        public ResolvedStepTransition {
            Objects.requireNonNull(to, "to");
            Objects.requireNonNull(event, "event");
            guards = List.copyOf(guards);
        }
    }

    /**
     * A guard the definition names, with the pack that holds it.
     *
     * @param pack the pack's name
     * @param guard the guard
     */
    public record ResolvedGuard(String pack, GuardDefinition guard) {
        /**
         * Checks the parts.
         *
         * @param pack the pack
         * @param guard the guard
         */
        public ResolvedGuard {
            Objects.requireNonNull(pack, "pack");
            Objects.requireNonNull(guard, "guard");
        }
    }

    /** Resolves a guard reference written in one pack: the pack that holds it and the guard. */
    @FunctionalInterface
    public interface GuardLookup {
        /**
         * The guard a reference names, read in the pack that writes it.
         *
         * @param writer the name of the pack whose artifact writes the reference
         * @param reference the reference
         * @return the holding pack's name and the guard; empty when it does not resolve
         */
        Optional<ResolvedGuard> find(String writer, GuardReference reference);
    }

    /**
     * An enhancement's lifecycle guards in force (activation read only).
     *
     * @param id the enhancement's id
     * @param pack the enhancing pack's name
     * @param added its {@code add_lifecycle_guards}
     */
    public record EnhancementGuards(String id, String pack, List<AddedGuards> added) {
        /**
         * Checks the parts and copies the entries.
         *
         * @param id the id
         * @param pack the pack
         * @param added the entries
         */
        public EnhancementGuards {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(pack, "pack");
            added = List.copyOf(added);
        }
    }

    /** A definition whose reference no longer resolves at read time: the read refuses with the unreadable answer. */
    public static final class Unresolved extends RuntimeException {
        private static final long serialVersionUID = 1L;

        /**
         * A reference that does not resolve.
         *
         * @param message what does not resolve
         */
        public Unresolved(String message) {
            super(message);
        }
    }

    /**
     * Resolves a mission type's definition.
     *
     * @param type the mission type
     * @param typePack the name of the pack that holds it
     * @param lifecycle the lifecycle its {@code work_package_lifecycle} names, with its pack's name; empty when it
     *     names none
     * @param guards resolves guard references
     * @param enhancements the step enhancements in force that add lifecycle guards, in enhancer order; empty on the
     *     pack read
     * @return the definition
     * @throws Unresolved when a guard reference does not resolve, the type names a lifecycle and none is given or another
     *     one is, an added-guards entry addresses no edge of the lifecycle, or an enhancement adds lifecycle guards to a
     *     type that names no lifecycle
     */
    public static ResolvedDefinition of(
            MissionType type,
            String typePack,
            Optional<Map.Entry<String, Lifecycle>> lifecycle,
            GuardLookup guards,
            List<EnhancementGuards> enhancements) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(typePack, "typePack");
        Map<String, ResolvedGuard> named = new LinkedHashMap<>();
        if (type.workPackageLifecycle().isEmpty() && !enhancements.isEmpty()) {
            throw new Unresolved("an enhancement adds lifecycle guards to mission type " + type.localId()
                    + ", which names no work_package_lifecycle");
        }
        Optional<ResolvedLifecycle> resolved = type.workPackageLifecycle()
                .map(reference -> lifecycleOf(type, typePack, reference, lifecycle, guards, enhancements, named));
        return new ResolvedDefinition(
                typePack, resolved, stepTransitions(type, typePack, guards, named), List.copyOf(named.values()));
    }

    /**
     * The type's lifecycle, resolved: the one given must be the one referenced, and every added-guards entry, the type's
     * and each enhancement's, must address an edge of it; one that addresses none would drop its guards unseen.
     */
    private static ResolvedLifecycle lifecycleOf(
            MissionType type,
            String typePack,
            WorkPackageLifecycle reference,
            Optional<Map.Entry<String, Lifecycle>> lifecycle,
            GuardLookup guards,
            List<EnhancementGuards> enhancements,
            Map<String, ResolvedGuard> named) {
        String spelling = reference.lifecycle().spelling();
        Map.Entry<String, Lifecycle> held = lifecycle
                .filter(given ->
                        given.getValue().localId().equals(reference.lifecycle().id()))
                .orElseThrow(() -> new Unresolved(
                        "the lifecycle " + spelling + " of mission type " + type.localId() + " does not resolve"));
        Source fromType = new Source(SourceKind.MISSION_TYPE, typePack, type.localId());
        List<Added> additions = new ArrayList<>();
        reference.addGuards().forEach(added -> additions.add(new Added(added, typePack, fromType)));
        enhancements.forEach(enhancement -> enhancement
                .added()
                .forEach(added -> additions.add(new Added(
                        added,
                        enhancement.pack(),
                        new Source(SourceKind.STEP_ENHANCEMENT, enhancement.pack(), enhancement.id())))));
        Set<Added> placed = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        List<ResolvedTransition> transitions =
                transitions(held.getKey(), held.getValue(), additions, placed, guards, named);
        for (Added addition : additions) {
            if (!placed.contains(addition)) {
                throw new Unresolved("the guards " + addition.source().kind().token() + " "
                        + addition.source().id()
                        + " adds to " + addition.added().transition().describe() + " address no edge of the lifecycle "
                        + spelling);
            }
        }
        return new ResolvedLifecycle(spelling, held.getKey(), held.getValue(), transitions);
    }

    /** One added-guards entry with the pack that writes it and its source. */
    private record Added(AddedGuards added, String writer, Source source) {}

    /** The lifecycle's edges, expanded, each with the lifecycle's own guards and the additions on that edge. */
    private static List<ResolvedTransition> transitions(
            String lifecyclePack,
            Lifecycle machine,
            List<Added> additions,
            Set<Added> placed,
            GuardLookup guards,
            Map<String, ResolvedGuard> named) {
        Source own = new Source(SourceKind.LIFECYCLE, lifecyclePack, machine.localId());
        List<ResolvedTransition> transitions = new ArrayList<>();
        for (LifecycleTransition transition : machine.transitions()) {
            for (String from : machine.sources(transition)) {
                List<ResolvedGuardEntry> entries = new ArrayList<>();
                transition.guards().forEach(entry -> entries.add(entry(entry, lifecyclePack, own, guards, named)));
                for (Added addition : additions) {
                    if (addition.added().transition().from().equals(from)
                            && addition.added().transition().to().equals(transition.to())) {
                        placed.add(addition);
                        addition.added()
                                .guards()
                                .forEach(entry ->
                                        entries.add(entry(entry, addition.writer(), addition.source(), guards, named)));
                    }
                }
                transitions.add(new ResolvedTransition(
                        from, transition.to(), transition.event().orElse(StepTransition.NEXT), entries));
            }
        }
        return transitions;
    }

    /** Each step of {@code steps}'s effective transitions: authored, or the one implicit to the next step or end. */
    private static Map<String, List<ResolvedStepTransition>> stepTransitions(
            MissionType type, String typePack, GuardLookup guards, Map<String, ResolvedGuard> named) {
        Source fromType = new Source(SourceKind.MISSION_TYPE, typePack, type.localId());
        Map<String, List<ResolvedStepTransition>> steps = new LinkedHashMap<>();
        List<MissionStep> sequence = type.steps();
        for (int i = 0; i < sequence.size(); i++) {
            MissionStep step = sequence.get(i);
            List<ResolvedStepTransition> effective = new ArrayList<>();
            if (step.progression().transitions().isEmpty()) {
                String next = i + 1 < sequence.size() ? sequence.get(i + 1).id() : StepTransition.END;
                effective.add(new ResolvedStepTransition(next, StepTransition.NEXT, List.of(), true));
            }
            for (StepTransition transition : step.progression().transitions()) {
                List<ResolvedGuardEntry> entries = transition.guards().stream()
                        .map(entry -> entry(entry, typePack, fromType, guards, named))
                        .toList();
                effective.add(new ResolvedStepTransition(transition.to(), transition.effectiveEvent(), entries, false));
            }
            steps.put(step.id(), effective);
        }
        return steps;
    }

    private static ResolvedGuardEntry entry(
            GuardEntry entry, String writer, Source source, GuardLookup guards, Map<String, ResolvedGuard> named) {
        ResolvedGuard guard = guards.find(writer, entry.ref())
                .orElseThrow(() -> new Unresolved(
                        "the guard " + entry.ref().spelling() + " written in pack " + writer + " does not resolve"));
        named.putIfAbsent(guard.pack() + "::" + guard.guard().id(), guard);
        return new ResolvedGuardEntry(guard.guard().id(), guard.pack(), entry.config(), entry.blocks(), source);
    }
}
