package ai.speckitty.charter.missions.application;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.missions.domain.AddedGuards;
import ai.speckitty.charter.missions.domain.EventReference;
import ai.speckitty.charter.missions.domain.GuardEntry;
import ai.speckitty.charter.missions.domain.GuardReference;
import ai.speckitty.charter.missions.domain.Lifecycle;
import ai.speckitty.charter.missions.domain.LifecycleAction;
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

    /**
     * This definition as an activation serves it: a {@code run} action or a guard whose asset id is won by another pack
     * than the one it names is not linked to the effective read of the id, which would answer a copy nobody judged
     * executable. The action is not {@linkplain ResolvedAction#linked() linked}; the guard loses its
     * {@code assetId}, as one of another pack's asset has none.
     *
     * @param assetWinners each asset id of the activation's closure with the name of the pack whose copy is in force
     * @return the definition with those actions and guards unlinked
     */
    public ResolvedDefinition linkingOnly(Map<String, String> assetWinners) {
        return new ResolvedDefinition(
                pack,
                lifecycle.map(held -> new ResolvedLifecycle(
                        held.ref(),
                        held.pack(),
                        held.lifecycle(),
                        held.transitions().stream()
                                .map(edge -> new ResolvedTransition(
                                        edge.from(),
                                        edge.to(),
                                        edge.event(),
                                        edge.guards(),
                                        edge.actions().stream()
                                                .map(action -> action.in(assetWinners))
                                                .toList(),
                                        edge.authority()))
                                .toList())),
                stepTransitions,
                guards.stream().map(guard -> guard.in(assetWinners)).toList());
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
     * @param actions the edge's {@code on_transition} actions, in authored order (ADR-0096 decisions 1 and 5)
     * @param authority the role token naming the kind of authority taking the edge requires, when declared (ADR-0097
     *     decision 2); a {@code "*"} or list {@code from} carries it onto every edge it expands to
     */
    public record ResolvedTransition(
            String from,
            String to,
            String event,
            List<ResolvedGuardEntry> guards,
            List<ResolvedAction> actions,
            Optional<String> authority) {
        /**
         * Checks the fields and copies the lists.
         *
         * @param from the state it leaves
         * @param to the state it enters
         * @param event the event
         * @param guards the guard entries
         * @param actions the actions
         * @param authority the authority kind, possibly empty
         */
        public ResolvedTransition {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            Objects.requireNonNull(event, "event");
            guards = List.copyOf(guards);
            actions = List.copyOf(actions);
            Objects.requireNonNull(authority, "authority");
        }
    }

    /** The kind of an action (ADR-0096 decision 1), by its wire token. */
    public enum ActionKind {
        /** An action the executor performs with its own code, named by an id of the contract's closed list. */
        EXECUTOR_ACTION("executor_action"),
        /** A pack code asset the client runs to {@code action/1}. */
        RUN("run"),
        /** An event the client sends (ADR-0051). */
        EMIT("emit");

        private final String token;

        ActionKind(String token) {
            this.token = token;
        }

        /**
         * The wire token.
         *
         * @return the token
         */
        public String token() {
            return token;
        }
    }

    /**
     * One action of an edge, resolved: what Charter serves for the executor to perform (ADR-0096 decision 5). Exactly
     * the operand of its kind is present.
     *
     * @param kind the kind
     * @param executorAction the executor action's id, for {@link ActionKind#EXECUTOR_ACTION}
     * @param assetPack the name of the pack that holds the asset, for {@link ActionKind#RUN}
     * @param assetId the asset's id, for {@link ActionKind#RUN}
     * @param eventNamespace the event's namespace, for {@link ActionKind#EMIT}
     * @param eventType the event's type, for {@link ActionKind#EMIT}
     * @param config the configuration as authored, when stated
     * @param source the lifecycle the action comes from
     * @param linked whether the read's scope serves the {@code run} asset of this action under its id, so that the read
     *     of that id may be linked; false under an activation when another pack's copy of the id is the one in force
     */
    public record ResolvedAction(
            ActionKind kind,
            Optional<String> executorAction,
            Optional<String> assetPack,
            Optional<String> assetId,
            Optional<String> eventNamespace,
            Optional<String> eventType,
            Optional<ConfigValue> config,
            Source source,
            boolean linked) {
        /**
         * Checks the fields.
         *
         * @param kind the kind
         * @param executorAction the executor action id
         * @param assetPack the asset's pack
         * @param assetId the asset id
         * @param eventNamespace the event namespace
         * @param eventType the event type
         * @param config the configuration
         * @param source the source
         * @param linked whether the asset may be linked
         */
        public ResolvedAction {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(executorAction, "executorAction");
            Objects.requireNonNull(assetPack, "assetPack");
            Objects.requireNonNull(assetId, "assetId");
            Objects.requireNonNull(eventNamespace, "eventNamespace");
            Objects.requireNonNull(eventType, "eventType");
            Objects.requireNonNull(config, "config");
            Objects.requireNonNull(source, "source");
        }

        private ResolvedAction in(Map<String, String> assetWinners) {
            boolean served = assetId.map(id -> assetPack.orElseThrow().equals(assetWinners.get(id)))
                    .orElse(true);
            return served
                    ? this
                    : new ResolvedAction(
                            kind, executorAction, assetPack, assetId, eventNamespace, eventType, config, source, false);
        }

        /**
         * The action a lifecycle declares, resolved in the lifecycle's pack: a {@code run} asset written bare is that
         * pack's.
         *
         * @param action the declared action
         * @param lifecyclePack the name of the lifecycle's pack
         * @param source the lifecycle
         * @param events the lookup an emit resolves through, in the lifecycle's pack
         * @return the resolved action
         * @throws Unresolved when an emit resolves to no registry entry, or to more than one
         */
        static ResolvedAction of(LifecycleAction action, String lifecyclePack, Source source, EventLookup events) {
            return switch (action) {
                case LifecycleAction.Executor executor ->
                    new ResolvedAction(
                            ActionKind.EXECUTOR_ACTION,
                            Optional.of(executor.action().id()),
                            Optional.empty(),
                            Optional.empty(),
                            Optional.empty(),
                            Optional.empty(),
                            executor.config(),
                            source,
                            true);
                case LifecycleAction.Run run ->
                    new ResolvedAction(
                            ActionKind.RUN,
                            Optional.empty(),
                            Optional.of(run.asset().pack().orElse(lifecyclePack)),
                            Optional.of(run.asset().id()),
                            Optional.empty(),
                            Optional.empty(),
                            run.config(),
                            source,
                            true);
                case LifecycleAction.Emit emit -> {
                    Map.Entry<String, String> entry = events.find(lifecyclePack, emit.event())
                            .orElseThrow(() ->
                                    new Unresolved("the emit " + emit.event().identifier() + " of lifecycle "
                                            + source.id() + " resolves to no single registry entry"));
                    yield new ResolvedAction(
                            ActionKind.EMIT,
                            Optional.empty(),
                            Optional.empty(),
                            Optional.empty(),
                            Optional.of(entry.getKey()),
                            Optional.of(entry.getValue()),
                            Optional.empty(),
                            source,
                            true);
                }
            };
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

        private ResolvedGuard in(Map<String, String> assetWinners) {
            boolean served =
                    guard.assetId().map(id -> pack.equals(assetWinners.get(id))).orElse(true);
            return served ? this : new ResolvedGuard(pack, guard.withoutAsset());
        }
    }

    /**
     * Resolves an {@code emit} written in one pack to the registry entry it names, as {@code {namespace, type}}
     * (ADR-0051 decision 9; Operator, 25 December 2026).
     */
    @FunctionalInterface
    public interface EventLookup {
        /** A lookup that resolves nothing: a definition with any emit is {@link Unresolved} under it. */
        EventLookup NONE = (writer, event) -> Optional.empty();

        /**
         * The entry an emit names, read in the pack that writes it.
         *
         * @param writer the name of the pack whose lifecycle writes the emit
         * @param event the reference as written
         * @return the entry's namespace and type; empty when it resolves to none or to more than one
         */
        Optional<Map.Entry<String, String>> find(String writer, EventReference event);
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
     * Resolves a mission type's definition, its lifecycle's emits through a lookup of the registries in force.
     *
     * @param type the mission type
     * @param typePack the name of the pack that holds it
     * @param lifecycle the lifecycle its {@code work_package_lifecycle} names, with its pack's name; empty when it
     *     names none
     * @param guards resolves guard references
     * @param events resolves emits to registry entries; with {@link EventLookup#NONE} any emit is {@link Unresolved}
     * @param enhancements the step enhancements in force that add lifecycle guards, in enhancer order; empty on the
     *     pack read
     * @return the definition
     * @throws Unresolved when a guard reference does not resolve, the type names a lifecycle and none is given or
     *     another one is, an added-guards entry addresses no edge of the lifecycle, an enhancement adds lifecycle guards
     *     to a type that names no lifecycle, or an emit resolves to no single registry entry
     */
    public static ResolvedDefinition of(
            MissionType type,
            String typePack,
            Optional<Map.Entry<String, Lifecycle>> lifecycle,
            GuardLookup guards,
            EventLookup events,
            List<EnhancementGuards> enhancements) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(typePack, "typePack");
        Map<String, ResolvedGuard> named = new LinkedHashMap<>();
        if (type.workPackageLifecycle().isEmpty() && !enhancements.isEmpty()) {
            throw new Unresolved("an enhancement adds lifecycle guards to mission type " + type.localId()
                    + ", which names no work_package_lifecycle");
        }
        Optional<ResolvedLifecycle> resolved = type.workPackageLifecycle()
                .map(reference ->
                        lifecycleOf(type, typePack, reference, lifecycle, guards, events, enhancements, named));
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
            EventLookup events,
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
                transitions(held.getKey(), held.getValue(), additions, placed, guards, events, named);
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
            EventLookup events,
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
                        from,
                        transition.to(),
                        transition.event().orElse(StepTransition.NEXT),
                        entries,
                        transition.actions().stream()
                                .map(action -> ResolvedAction.of(action, lifecyclePack, own, events))
                                .toList(),
                        transition.authority()));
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
