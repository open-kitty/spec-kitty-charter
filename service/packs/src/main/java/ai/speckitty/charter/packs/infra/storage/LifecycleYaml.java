package ai.speckitty.charter.packs.infra.storage;

import static ai.speckitty.charter.packs.infra.storage.YamlFields.mappings;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.optional;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.required;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.strings;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.missions.domain.ExecutorAction;
import ai.speckitty.charter.missions.domain.Incorporation;
import ai.speckitty.charter.missions.domain.TransitionSource;
import ai.speckitty.charter.packs.domain.PackContents;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The YAML form of the lifecycle (ADR-0050 decision 17), in schema key order. The schema has already refused unknown
 * keys and wrong types before {@link #read(Map)} runs. A guard entry's {@code config} is an open tree (ADR-0042 S4 as
 * amended), held as parsed and written back as held.
 */
enum LifecycleYaml implements YamlFormat<LifecycleDso> {
    /** The format. */
    INSTANCE;

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.LIFECYCLE;
    }

    @Override
    public Class<LifecycleDso> dsoType() {
        return LifecycleDso.class;
    }

    @Override
    public LifecycleDso read(Map<?, ?> root) {
        List<LifecycleDso.State> states = new ArrayList<>();
        for (Map<?, ?> s : mappings(root, "states")) {
            states.add(new LifecycleDso.State(
                    required(s, "id"),
                    required(s, "title"),
                    optional(s, "description"),
                    flag(s, "terminal"),
                    optional(s, "outcome"),
                    optional(s, "incorporation")));
        }
        List<LifecycleDso.Transition> transitions = new ArrayList<>();
        for (Map<?, ?> t : mappings(root, "transitions")) {
            List<LifecycleDso.GuardEntry> guard = guardEntries(t);
            boolean listed = t.get("from") instanceof List<?>;
            transitions.add(new LifecycleDso.Transition(
                    listed ? Optional.empty() : Optional.of(required(t, "from")),
                    listed ? strings(t, "from") : List.of(),
                    required(t, "to"),
                    optional(t, "event"),
                    guard,
                    actions(t),
                    optional(t, "authority")));
        }
        return new LifecycleDso(
                required(root, "id"),
                required(root, "schema_version"),
                required(root, "title"),
                optional(root, "description"),
                required(root, "initial"),
                states,
                transitions);
    }

    /**
     * The rules the schema does not state. Only a terminal state declares an {@code outcome} (ADR-0089 decision 12, as
     * answered by the Architect's ruling of 22 December 2026), reported at the state's {@code outcome}. A state that
     * excludes incorporation is at neither end of a transition that lands (ADR-0099 decision 4), reported at the state's
     * {@code incorporation}.
     */
    @Override
    public List<PackContents.SchemaViolation> rules(Map<?, ?> root, String file) {
        List<PackContents.SchemaViolation> violations = new ArrayList<>();
        List<Map<?, ?>> states = mappings(root, "states");
        Set<String> landingEnds = landingEnds(root);
        for (int i = 0; i < states.size(); i++) {
            Map<?, ?> state = states.get(i);
            if (state.get("outcome") != null && !Boolean.TRUE.equals(state.get("terminal"))) {
                violations.add(new PackContents.SchemaViolation(
                        file,
                        List.of("states", String.valueOf(i), "outcome"),
                        "const",
                        Optional.empty(),
                        Optional.empty(),
                        Map.of(
                                Wording.REASON,
                                "state '" + optional(state, "id").orElse(String.valueOf(i))
                                        + "' declares an outcome, but only a terminal state does (ADR-0089 decision"
                                        + " 12)")));
            }
            if (Incorporation.EXCLUDED.id().equals(state.get("incorporation"))
                    && landingEnds.contains(required(state, "id"))) {
                violations.add(new PackContents.SchemaViolation(
                        file,
                        List.of("states", String.valueOf(i), "incorporation"),
                        "const",
                        Optional.empty(),
                        Optional.empty(),
                        Map.of(
                                Wording.REASON,
                                "state '" + optional(state, "id").orElse(String.valueOf(i))
                                        + "' excludes incorporation, but a transition from or to it carries the executor"
                                        + " action land (ADR-0099 decision 4)")));
            }
        }
        return violations;
    }

    /** The states a landing transition leaves or enters, {@code "*"} standing for every non-terminal state. */
    private static Set<String> landingEnds(Map<?, ?> root) {
        List<String> open = mappings(root, "states").stream()
                .filter(state -> !flag(state, "terminal").orElse(false))
                .map(state -> required(state, "id"))
                .toList();
        Set<String> ends = new HashSet<>();
        for (Map<?, ?> transition : mappings(root, "transitions")) {
            if (mappings(transition, "on_transition").stream()
                    .noneMatch(action -> ExecutorAction.LAND.id().equals(action.get("executor_action")))) {
                continue;
            }
            ends.add(required(transition, "to"));
            Object from = transition.get("from");
            if (from instanceof List<?>) {
                ends.addAll(strings(transition, "from"));
            } else if (TransitionSource.EveryNonTerminal.SPELLING.equals(from)) {
                ends.addAll(open);
            } else {
                ends.add(required(transition, "from"));
            }
        }
        return ends;
    }

    @Override
    public String write(LifecycleDso lifecycle) {
        List<Map<String, Object>> states = new ArrayList<>();
        for (LifecycleDso.State state : lifecycle.states()) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("id", state.id());
            out.put("title", state.title());
            YamlDumpEmitter.scalarInto(out, "description", state.description());
            state.terminal().ifPresent(terminal -> out.put("terminal", terminal));
            YamlDumpEmitter.scalarInto(out, "outcome", state.outcome());
            YamlDumpEmitter.scalarInto(out, "incorporation", state.incorporation());
            states.add(out);
        }
        List<Map<String, Object>> transitions = new ArrayList<>();
        for (LifecycleDso.Transition transition : lifecycle.transitions()) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            transition.from().ifPresent(from -> out.put("from", from));
            YamlDumpEmitter.stringsInto(out, "from", transition.fromList());
            out.put("to", transition.to());
            YamlDumpEmitter.scalarInto(out, "event", transition.event());
            YamlDumpEmitter.mappingsInto(out, "guard", writeGuardEntries(transition.guard()));
            YamlDumpEmitter.scalarInto(out, "authority", transition.authority());
            YamlDumpEmitter.mappingsInto(out, "on_transition", writeActions(transition.onTransition()));
            transitions.add(out);
        }
        return new YamlDumpEmitter()
                .scalar("schema_version", lifecycle.schemaVersion())
                .scalar("id", lifecycle.id())
                .scalar("title", lifecycle.title())
                .scalar("description", lifecycle.description())
                .scalar("initial", lifecycle.initial())
                .mappings("states", states)
                .mappings("transitions", transitions)
                .dump();
    }

    /**
     * The {@code guard} entries an owner writes: a lifecycle transition, a step transition or an added-guards entry,
     * all in the one entry shape (ADR-0054 decision 2).
     *
     * @param owner the mapping that holds the {@code guard} list
     * @return the entries, in written order; empty when absent
     */
    static List<LifecycleDso.GuardEntry> guardEntries(Map<?, ?> owner) {
        List<LifecycleDso.GuardEntry> guard = new ArrayList<>();
        for (Map<?, ?> g : mappings(owner, "guard")) {
            guard.add(new LifecycleDso.GuardEntry(
                    required(g, "ref"),
                    g.get("config") instanceof Map<?, ?> config
                            ? Optional.of(ConfigValue.of(config))
                            : Optional.empty(),
                    flag(g, "blocking")));
        }
        return guard;
    }

    /**
     * The written form of guard entries, in schema key order: {@code ref, config, blocking}.
     *
     * @param entries the entries
     * @return the mappings, in order
     */
    static List<Map<String, Object>> writeGuardEntries(List<LifecycleDso.GuardEntry> entries) {
        List<Map<String, Object>> guard = new ArrayList<>();
        for (LifecycleDso.GuardEntry entry : entries) {
            Map<String, Object> g = YamlDumpEmitter.mapping();
            g.put("ref", entry.ref());
            entry.config().ifPresent(config -> g.put("config", config.toParsed()));
            entry.blocking().ifPresent(blocking -> g.put("blocking", blocking));
            guard.add(g);
        }
        return guard;
    }

    /** The {@code on_transition} actions of a transition, in written order; empty when absent (ADR-0096 decision 1). */
    private static List<LifecycleDso.Action> actions(Map<?, ?> transition) {
        List<LifecycleDso.Action> actions = new ArrayList<>();
        for (Map<?, ?> a : mappings(transition, "on_transition")) {
            Optional<ConfigValue> runConfig = Optional.empty();
            Optional<String> run = Optional.empty();
            if (a.get("run") instanceof Map<?, ?> body) {
                run = Optional.of(required(body, "asset"));
                runConfig = config(body);
            }
            Optional<String> emitNamespace = Optional.empty();
            Optional<String> emitType = Optional.empty();
            if (a.get("emit") instanceof Map<?, ?> tuple) {
                emitNamespace = Optional.of(required(tuple, "namespace"));
                emitType = Optional.of(required(tuple, "type"));
            } else if (a.get("emit") instanceof String joined) {
                emitType = Optional.of(joined);
            }
            actions.add(new LifecycleDso.Action(
                    optional(a, "executor_action"), config(a), run, runConfig, emitNamespace, emitType));
        }
        return actions;
    }

    /** The written form of the actions, in schema key order: {@code executor_action, config}, {@code run} or {@code emit}. */
    private static List<Map<String, Object>> writeActions(List<LifecycleDso.Action> actions) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (LifecycleDso.Action action : actions) {
            Map<String, Object> a = YamlDumpEmitter.mapping();
            action.executorAction().ifPresent(id -> a.put("executor_action", id));
            action.config().ifPresent(config -> a.put("config", config.toParsed()));
            action.run().ifPresent(asset -> {
                Map<String, Object> run = YamlDumpEmitter.mapping();
                run.put("asset", asset);
                action.runConfig().ifPresent(config -> run.put("config", config.toParsed()));
                a.put("run", run);
            });
            // An emit is written back in the form its author wrote (Operator, 25 December 2026).
            action.emitType().ifPresent(type -> {
                if (action.emitNamespace().isPresent()) {
                    Map<String, Object> tuple = YamlDumpEmitter.mapping();
                    tuple.put("namespace", action.emitNamespace().get());
                    tuple.put("type", type);
                    a.put("emit", tuple);
                } else {
                    a.put("emit", type);
                }
            });
            out.add(a);
        }
        return out;
    }

    private static Optional<ConfigValue> config(Map<?, ?> owner) {
        return owner.get("config") instanceof Map<?, ?> config ? Optional.of(ConfigValue.of(config)) : Optional.empty();
    }

    private static Optional<Boolean> flag(Map<?, ?> owner, String key) {
        return owner.get(key) instanceof Boolean b ? Optional.of(b) : Optional.empty();
    }
}
