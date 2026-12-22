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
import ai.speckitty.charter.packs.domain.Guard;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The complete definition a governed executor interprets, as a mission-type read serves it (ADR-0089 decision 11):
 * the resolved work-package lifecycle with every guard that applies to each of its edges, each step's effective
 * Mission-level transitions, and the definitions of the guards named. Charter supplies it and evaluates nothing
 * (ADR-0050 decision 2).
 *
 * @param lifecycle the work-package lifecycle, resolved; empty when the type has none
 * @param stepTransitions each step of {@code steps}'s effective transitions, by step id, in step order
 * @param guards every guard the definition names, in the order of first mention
 */
public record ResolvedDefinition(
        Optional<ResolvedLifecycle> lifecycle,
        Map<String, List<ResolvedStepTransition>> stepTransitions,
        List<ResolvedGuard> guards) {

    /**
     * Checks the parts and copies the collections, keeping their order.
     *
     * @param lifecycle the lifecycle
     * @param stepTransitions the step transitions
     * @param guards the guards
     */
    public ResolvedDefinition {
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
        MISSION_TYPE("missionType"),
        /** A step enhancement's {@code add_lifecycle_guards}, in force under an activation. */
        STEP_ENHANCEMENT("stepEnhancement");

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
    public record ResolvedGuard(String pack, Guard guard) {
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
     * @throws Unresolved when a guard reference does not resolve, or the type names a lifecycle and none is given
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
        Optional<ResolvedLifecycle> resolved = type.workPackageLifecycle().map(reference -> {
            Map.Entry<String, Lifecycle> held = lifecycle.orElseThrow(() -> new Unresolved("the lifecycle "
                    + reference.lifecycle().spelling() + " of mission type " + type.localId() + " does not resolve"));
            String lifecyclePack = held.getKey();
            Lifecycle machine = held.getValue();
            List<ResolvedTransition> transitions = new ArrayList<>();
            for (LifecycleTransition transition : machine.transitions()) {
                for (String from : machine.sources(transition)) {
                    List<ResolvedGuardEntry> entries = new ArrayList<>();
                    transition
                            .guards()
                            .forEach(entry -> entries.add(entry(
                                    entry,
                                    lifecyclePack,
                                    new Source(SourceKind.LIFECYCLE, lifecyclePack, machine.localId()),
                                    guards,
                                    named)));
                    for (AddedGuards added : reference.addGuards()) {
                        if (added.transition().from().equals(from)
                                && added.transition().to().equals(transition.to())) {
                            added.guards()
                                    .forEach(entry -> entries.add(entry(
                                            entry,
                                            typePack,
                                            new Source(SourceKind.MISSION_TYPE, typePack, type.localId()),
                                            guards,
                                            named)));
                        }
                    }
                    for (EnhancementGuards enhancement : enhancements) {
                        for (AddedGuards added : enhancement.added()) {
                            if (added.transition().from().equals(from)
                                    && added.transition().to().equals(transition.to())) {
                                added.guards()
                                        .forEach(entry -> entries.add(entry(
                                                entry,
                                                enhancement.pack(),
                                                new Source(
                                                        SourceKind.STEP_ENHANCEMENT,
                                                        enhancement.pack(),
                                                        enhancement.id()),
                                                guards,
                                                named)));
                            }
                        }
                    }
                    transitions.add(new ResolvedTransition(
                            from, transition.to(), transition.event().orElse(StepTransition.NEXT), entries));
                }
            }
            return new ResolvedLifecycle(reference.lifecycle().spelling(), lifecyclePack, machine, transitions);
        });
        Map<String, List<ResolvedStepTransition>> steps = new LinkedHashMap<>();
        List<MissionStep> sequence = type.steps();
        for (int i = 0; i < sequence.size(); i++) {
            MissionStep step = sequence.get(i);
            List<ResolvedStepTransition> effective = new ArrayList<>();
            if (step.progression().transitions().isEmpty()) {
                String next = i + 1 < sequence.size() ? sequence.get(i + 1).id() : StepTransition.END;
                effective.add(new ResolvedStepTransition(next, StepTransition.NEXT, List.of(), true));
            } else {
                for (StepTransition transition : step.progression().transitions()) {
                    List<ResolvedGuardEntry> entries = transition.guards().stream()
                            .map(entry -> entry(
                                    entry,
                                    typePack,
                                    new Source(SourceKind.MISSION_TYPE, typePack, type.localId()),
                                    guards,
                                    named))
                            .toList();
                    effective.add(
                            new ResolvedStepTransition(transition.to(), transition.effectiveEvent(), entries, false));
                }
            }
            steps.put(step.id(), effective);
        }
        return new ResolvedDefinition(resolved, steps, List.copyOf(named.values()));
    }

    private static ResolvedGuardEntry entry(
            GuardEntry entry, String writer, Source source, GuardLookup guards, Map<String, ResolvedGuard> named) {
        ResolvedGuard guard = guards.find(writer, entry.ref())
                .orElseThrow(() -> new Unresolved(
                        "the guard " + entry.ref().spelling() + " written in pack " + writer + " does not resolve"));
        named.putIfAbsent(guard.pack() + "::" + guard.guard().localId(), guard);
        return new ResolvedGuardEntry(guard.guard().localId(), guard.pack(), entry.config(), entry.blocks(), source);
    }
}
