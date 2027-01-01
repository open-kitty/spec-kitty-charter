package ai.speckitty.charter.packs.infra.storage;

import static ai.speckitty.charter.packs.infra.storage.YamlFields.mappings;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.optional;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.required;
import static ai.speckitty.charter.packs.infra.storage.YamlFields.strings;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.packs.domain.PackContents.SchemaViolation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The YAML form of the mission type, in the sanitized shape only (ADR-0044). The schema has already refused unknown and
 * retired keys before {@link #read(Map)} runs, so this format reads no retired spelling and has no fallback for one.
 * It writes keys in schema order: {@code schema_version, id, title, description, content, requires_substantive_spec,
 * requirement_kinds, path_conventions, work_package_lifecycle, expected_output_artifacts, steps, on_demand_steps}, each
 * requirement kind as {@code prefix, term, coverage}, and each step's progression after its substeps as {@code
 * transitions, work_package_moves, completes_when}; it leaves out every empty optional list (S16), so an absent {@code
 * requirement_kinds} stays absent.
 *
 * <p>The rules the schema cannot state are reported with a pointer, so validate mode and the load refuse the same file
 * the same way: a requirement-kind prefix repeated within the type (ADR-0092, {@code uniqueItems} at the repeat's
 * prefix); and, as {@code const} violations with a reason, a transition to no step of the type and not {@code end}
 * (ADR-0050 decision 8), a {@code
 * work_package_moves} or {@code completes_when} in a type with no {@code work_package_lifecycle} (ADR-0089 decision
 * 7), a move a step declares twice (decision 7), and a guard an added-guards entry or a transition names twice.
 */
enum MissionTypeYaml implements YamlFormat<MissionTypeDso> {
    /** The format. */
    INSTANCE;

    /** The keys of {@code path_conventions}, in schema order. */
    private static final List<String> CONVENTIONS =
            List.of("workspace", "tests", "deliverables", "documentation", "data");

    private static final String REQUIREMENT_KINDS = "requirement_kinds";
    private static final String WORK_PACKAGE_LIFECYCLE = "work_package_lifecycle";
    private static final String TRANSITIONS = "transitions";
    private static final String MOVES = "work_package_moves";
    private static final String COMPLETES_WHEN = "completes_when";
    private static final String STEPS = "steps";
    private static final String ON_DEMAND_STEPS = "on_demand_steps";
    private static final String END = "end";

    @Override
    public ArtifactKind kind() {
        return ArtifactKind.MISSION_TYPE;
    }

    @Override
    public Class<MissionTypeDso> dsoType() {
        return MissionTypeDso.class;
    }

    @Override
    public MissionTypeDso read(Map<?, ?> root) {
        Map<String, String> conventions = new LinkedHashMap<>();
        if (root.get("path_conventions") instanceof Map<?, ?> written) {
            for (String key : CONVENTIONS) {
                optional(written, key).ifPresent(value -> conventions.put(key, value));
            }
        }
        return new MissionTypeDso(
                required(root, "id"),
                required(root, "schema_version"),
                required(root, "title"),
                required(root, "description"),
                optional(root, "content"),
                Boolean.TRUE.equals(root.get("requires_substantive_spec")),
                kinds(root),
                conventions,
                artifacts(root, "expected_output_artifacts"),
                steps(root, STEPS),
                steps(root, ON_DEMAND_STEPS),
                workPackageLifecycle(root));
    }

    private static Optional<MissionTypeDso.WorkPackageLifecycle> workPackageLifecycle(Map<?, ?> root) {
        if (!(root.get(WORK_PACKAGE_LIFECYCLE) instanceof Map<?, ?> written)) {
            return Optional.empty();
        }
        return Optional.of(new MissionTypeDso.WorkPackageLifecycle(
                required(written, "lifecycle"), addedGuards(written, "add_guards")));
    }

    /**
     * The added-guards entries an owner writes under a key: a {@code work_package_lifecycle}'s {@code add_guards} or a
     * step enhancement's {@code add_lifecycle_guards} (ADR-0089 decision 6).
     *
     * @param owner the mapping
     * @param key the list's key
     * @return the entries, in written order; empty when absent
     */
    static List<MissionTypeDso.AddedGuards> addedGuards(Map<?, ?> owner, String key) {
        List<MissionTypeDso.AddedGuards> added = new ArrayList<>();
        for (Map<?, ?> entry : mappings(owner, key)) {
            Map<?, ?> transition = edgeOf(entry);
            added.add(new MissionTypeDso.AddedGuards(
                    required(transition, "from"), required(transition, "to"), LifecycleYaml.guardEntries(entry)));
        }
        return added;
    }

    /**
     * The written form of added-guards entries: {@code transition: {from, to}, guard}.
     *
     * @param added the entries
     * @return the mappings, in order
     */
    static List<Map<String, Object>> writeAddedGuards(List<MissionTypeDso.AddedGuards> added) {
        List<Map<String, Object>> written = new ArrayList<>();
        for (MissionTypeDso.AddedGuards entry : added) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("transition", edge(entry.from(), entry.to()));
            YamlDumpEmitter.mappingsInto(out, "guard", LifecycleYaml.writeGuardEntries(entry.guard()));
            written.add(out);
        }
        return written;
    }

    /** The {@code transition: {from, to}} the schema requires on an entry, read after the schema has checked it. */
    private static Map<?, ?> edgeOf(Map<?, ?> entry) {
        if (entry.get("transition") instanceof Map<?, ?> transition) {
            return transition;
        }
        throw new IllegalArgumentException("an entry names no transition: {from, to}");
    }

    private static Map<String, Object> edge(String from, String to) {
        Map<String, Object> out = YamlDumpEmitter.mapping();
        out.put("from", from);
        out.put("to", to);
        return out;
    }

    private static MissionTypeDso.Progression progression(Map<?, ?> step) {
        List<MissionTypeDso.Transition> transitions = new ArrayList<>();
        for (Map<?, ?> t : mappings(step, TRANSITIONS)) {
            transitions.add(new MissionTypeDso.Transition(
                    required(t, "to"), optional(t, "event"), LifecycleYaml.guardEntries(t)));
        }
        List<List<String>> moves = new ArrayList<>();
        for (Map<?, ?> m : mappings(step, MOVES)) {
            Map<?, ?> transition = edgeOf(m);
            moves.add(List.of(required(transition, "from"), required(transition, "to")));
        }
        List<String> completesWhen =
                step.get(COMPLETES_WHEN) instanceof Map<?, ?> when ? strings(when, "work_packages_in") : List.of();
        return new MissionTypeDso.Progression(transitions, moves, completesWhen);
    }

    private static List<MissionTypeDso.Kind> kinds(Map<?, ?> root) {
        List<MissionTypeDso.Kind> kinds = new ArrayList<>();
        for (Map<?, ?> k : mappings(root, REQUIREMENT_KINDS)) {
            kinds.add(new MissionTypeDso.Kind(required(k, "prefix"), required(k, "term"), required(k, "coverage")));
        }
        return kinds;
    }

    /**
     * The rules the schema cannot state: each requirement-kind prefix that stands again, reported once at its first
     * repeat (ADR-0092), and the progression rules of the class comment, each at its pointer.
     */
    @Override
    public List<SchemaViolation> rules(Map<?, ?> root, String file) {
        List<SchemaViolation> violations = new ArrayList<>(prefixRules(root, file));
        violations.addAll(progressionRules(root, file));
        return violations;
    }

    private static List<SchemaViolation> progressionRules(Map<?, ?> root, String file) {
        List<SchemaViolation> violations = new ArrayList<>();
        Set<String> stepIds = new HashSet<>();
        for (String list : List.of(STEPS, ON_DEMAND_STEPS)) {
            mappings(root, list).forEach(step -> optional(step, "id").ifPresent(stepIds::add));
        }
        boolean hasLifecycle = root.get(WORK_PACKAGE_LIFECYCLE) instanceof Map<?, ?>;
        if (root.get(WORK_PACKAGE_LIFECYCLE) instanceof Map<?, ?> lifecycle) {
            violations.addAll(
                    addedGuardRules(lifecycle, "add_guards", List.of(WORK_PACKAGE_LIFECYCLE, "add_guards"), file));
        }
        for (String list : List.of(STEPS, ON_DEMAND_STEPS)) {
            List<Map<?, ?>> steps = mappings(root, list);
            for (int i = 0; i < steps.size(); i++) {
                Map<?, ?> step = steps.get(i);
                String at = String.valueOf(i);
                String stepId = optional(step, "id").orElse(at);
                violations.addAll(transitionRules(step, List.of(list, at), stepId, stepIds, file));
                violations.addAll(moveRules(step, List.of(list, at), stepId, hasLifecycle, file));
            }
        }
        return violations;
    }

    /** A step's transitions: each goes to a step of the type or to end, and names each guard once. */
    private static List<SchemaViolation> transitionRules(
            Map<?, ?> step, List<String> at, String stepId, Set<String> stepIds, String file) {
        List<SchemaViolation> violations = new ArrayList<>();
        List<Map<?, ?>> transitions = mappings(step, TRANSITIONS);
        for (int t = 0; t < transitions.size(); t++) {
            Map<?, ?> transition = transitions.get(t);
            String to = optional(transition, "to").orElse("");
            if (!END.equals(to) && !stepIds.contains(to)) {
                violations.add(rule(
                        file,
                        pointer(at, TRANSITIONS, String.valueOf(t), "to"),
                        "step '" + stepId + "' has a transition to '" + to
                                + "', which is no step of the type and not end (ADR-0050 decision 8)"));
            }
            List<String> guardAt = pointer(at, TRANSITIONS, String.valueOf(t), "guard");
            repeatedGuard(transition)
                    .ifPresent(ref -> violations.add(rule(
                            file,
                            guardAt,
                            "step '" + stepId + "' has a transition to '" + to + "' that names guard '" + ref
                                    + "' twice")));
        }
        return violations;
    }

    /** A step's moves and completion: they need a lifecycle, and a move stands once (ADR-0089 decision 7). */
    private static List<SchemaViolation> moveRules(
            Map<?, ?> step, List<String> at, String stepId, boolean hasLifecycle, String file) {
        List<SchemaViolation> violations = new ArrayList<>();
        List<Map<?, ?>> moves = mappings(step, MOVES);
        if (!hasLifecycle && (!moves.isEmpty() || step.get(COMPLETES_WHEN) != null)) {
            String key = moves.isEmpty() ? COMPLETES_WHEN : MOVES;
            violations.add(rule(
                    file,
                    pointer(at, key),
                    "step '" + stepId + "' declares " + key
                            + ", but the mission type has no work_package_lifecycle (ADR-0089 decision 7)"));
        }
        Set<List<String>> seen = new HashSet<>();
        for (int m = 0; m < moves.size(); m++) {
            if (moves.get(m).get("transition") instanceof Map<?, ?> edge) {
                List<String> pair = List.of(
                        optional(edge, "from").orElse(""), optional(edge, "to").orElse(""));
                if (!seen.add(pair)) {
                    violations.add(rule(
                            file,
                            pointer(at, MOVES, String.valueOf(m)),
                            "step '" + stepId + "' declares the move " + pair.get(0) + " -> " + pair.get(1)
                                    + " twice (ADR-0089 decision 7)"));
                }
            }
        }
        return violations;
    }

    private static List<String> pointer(List<String> at, String... more) {
        List<String> pointer = new ArrayList<>(at);
        pointer.addAll(List.of(more));
        return pointer;
    }

    /**
     * The added-guards rule the schema cannot state: one entry names a guard once (a guard stands once per source and
     * edge, as on a lifecycle transition).
     *
     * @param owner the mapping that holds the list
     * @param key the list's key
     * @param at the pointer to the list
     * @param file the file
     * @return the violations, each at its entry's {@code guard}
     */
    static List<SchemaViolation> addedGuardRules(Map<?, ?> owner, String key, List<String> at, String file) {
        List<SchemaViolation> violations = new ArrayList<>();
        List<Map<?, ?>> entries = mappings(owner, key);
        Map<List<String>, Set<String>> perEdge = new java.util.HashMap<>();
        for (int i = 0; i < entries.size(); i++) {
            Map<?, ?> entry = entries.get(i);
            if (!(entry.get("transition") instanceof Map<?, ?> edge)) {
                continue;
            }
            List<String> pair = List.of(
                    optional(edge, "from").orElse(""), optional(edge, "to").orElse(""));
            Set<String> refs = perEdge.computeIfAbsent(pair, p -> new HashSet<>());
            for (Map<?, ?> guard : mappings(entry, "guard")) {
                String ref = optional(guard, "ref").orElse("");
                if (!refs.add(ref)) {
                    List<String> pointer = new ArrayList<>(at);
                    pointer.add(String.valueOf(i));
                    pointer.add("guard");
                    violations.add(rule(
                            file,
                            pointer,
                            key + " names guard '" + ref + "' twice for the edges " + pair.get(0) + " -> " + pair.get(1)
                                    + "; a guard stands once per source and edge"));
                }
            }
        }
        return violations;
    }

    private static Optional<String> repeatedGuard(Map<?, ?> owner) {
        Set<String> refs = new HashSet<>();
        return mappings(owner, "guard").stream()
                .map(guard -> optional(guard, "ref").orElse(""))
                .filter(ref -> !refs.add(ref))
                .findFirst();
    }

    private static SchemaViolation rule(String file, List<String> pointer, String reason) {
        return new SchemaViolation(
                file, pointer, "const", Optional.empty(), Optional.empty(), Map.of(Wording.REASON, reason));
    }

    private static List<SchemaViolation> prefixRules(Map<?, ?> root, String file) {
        List<Map<?, ?>> kinds = mappings(root, REQUIREMENT_KINDS);
        Set<String> seen = new HashSet<>();
        Set<String> reported = new HashSet<>();
        List<SchemaViolation> violations = new ArrayList<>();
        for (int i = 0; i < kinds.size(); i++) {
            String prefix = required(kinds.get(i), "prefix");
            if (!seen.add(prefix) && reported.add(prefix)) {
                violations.add(new SchemaViolation(
                        file,
                        List.of(REQUIREMENT_KINDS, String.valueOf(i), "prefix"),
                        "uniqueItems",
                        Optional.empty(),
                        Optional.of(prefix),
                        Map.of()));
            }
        }
        return violations;
    }

    private static List<MissionTypeDso.Step> steps(Map<?, ?> root, String key) {
        List<MissionTypeDso.Step> steps = new ArrayList<>();
        for (Map<?, ?> s : mappings(root, key)) {
            steps.add(new MissionTypeDso.Step(
                    required(s, "id"),
                    required(s, "title"),
                    optional(s, "description"),
                    optional(s, "role"),
                    optional(s, "model_tier"),
                    optional(s, "prompt_path"),
                    optional(s, "guidelines_path"),
                    artifacts(s, "expected_input_artifacts"),
                    artifacts(s, "expected_output_artifacts"),
                    substeps(s),
                    Optional.empty(),
                    Optional.empty(),
                    progression(s)));
        }
        return steps;
    }

    private static List<MissionTypeDso.Substep> substeps(Map<?, ?> step) {
        List<MissionTypeDso.Substep> substeps = new ArrayList<>();
        for (Map<?, ?> s : mappings(step, "substeps")) {
            List<MissionTypeDso.Input> inputs = new ArrayList<>();
            for (Map<?, ?> i : mappings(s, "inputs")) {
                inputs.add(new MissionTypeDso.Input(
                        required(i, "flag"), required(i, "source"), Boolean.TRUE.equals(i.get("optional"))));
            }
            Optional<MissionTypeDso.Delegation> delegation = s.get("delegates_to") instanceof Map<?, ?> d
                    ? Optional.of(new MissionTypeDso.Delegation(required(d, "kind"), strings(d, "candidates")))
                    : Optional.empty();
            substeps.add(new MissionTypeDso.Substep(
                    required(s, "id"),
                    required(s, "description"),
                    optional(s, "command"),
                    inputs,
                    delegation,
                    optional(s, "guidance")));
        }
        return substeps;
    }

    private static List<MissionTypeDso.Artifact> artifacts(Map<?, ?> owner, String key) {
        List<MissionTypeDso.Artifact> artifacts = new ArrayList<>();
        for (Map<?, ?> a : mappings(owner, key)) {
            artifacts.add(new MissionTypeDso.Artifact(
                    required(a, "artifact_key"),
                    optional(a, "artifact_class"),
                    required(a, "path_pattern"),
                    optional(a, "base"),
                    Boolean.TRUE.equals(a.get("blocking")),
                    optional(a, "template_path")));
        }
        return artifacts;
    }

    @Override
    public String write(MissionTypeDso type) {
        YamlDumpEmitter out = new YamlDumpEmitter()
                .scalar("schema_version", type.schemaVersion())
                .scalar("id", type.id())
                .scalar("title", type.title())
                .scalar("description", type.description())
                .scalar("content", type.content());
        if (type.requiresSubstantiveSpec()) {
            out.present("requires_substantive_spec", true);
        }
        out.mappings(REQUIREMENT_KINDS, writeKinds(type.requirementKinds()));
        if (!type.pathConventions().isEmpty()) {
            out.present("path_conventions", new LinkedHashMap<String, Object>(type.pathConventions()));
        }
        type.workPackageLifecycle().ifPresent(lifecycle -> {
            Map<String, Object> written = YamlDumpEmitter.mapping();
            written.put("lifecycle", lifecycle.lifecycle());
            YamlDumpEmitter.mappingsInto(written, "add_guards", writeAddedGuards(lifecycle.addGuards()));
            out.present(WORK_PACKAGE_LIFECYCLE, written);
        });
        return out.mappings("expected_output_artifacts", writeArtifacts(type.expectedOutputArtifacts()))
                .mappings(STEPS, writeSteps(type.steps()))
                .mappings(ON_DEMAND_STEPS, writeSteps(type.onDemandSteps()))
                .dump();
    }

    private static List<Map<String, Object>> writeKinds(List<MissionTypeDso.Kind> kinds) {
        List<Map<String, Object>> written = new ArrayList<>();
        for (MissionTypeDso.Kind kind : kinds) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("prefix", kind.prefix());
            out.put("term", kind.term());
            out.put("coverage", kind.coverage());
            written.add(out);
        }
        return written;
    }

    private static List<Map<String, Object>> writeSteps(List<MissionTypeDso.Step> steps) {
        List<Map<String, Object>> written = new ArrayList<>();
        for (MissionTypeDso.Step step : steps) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("id", step.id());
            out.put("title", step.title());
            YamlDumpEmitter.scalarInto(out, "description", step.description());
            YamlDumpEmitter.scalarInto(out, "role", step.role());
            YamlDumpEmitter.scalarInto(out, "model_tier", step.modelTier());
            YamlDumpEmitter.scalarInto(out, "prompt_path", step.promptPath());
            YamlDumpEmitter.scalarInto(out, "guidelines_path", step.guidelinesPath());
            YamlDumpEmitter.mappingsInto(
                    out, "expected_input_artifacts", writeArtifacts(step.expectedInputArtifacts()));
            YamlDumpEmitter.mappingsInto(
                    out, "expected_output_artifacts", writeArtifacts(step.expectedOutputArtifacts()));
            YamlDumpEmitter.mappingsInto(out, "substeps", writeSubsteps(step.substeps()));
            writeProgression(out, step.progression());
            written.add(out);
        }
        return written;
    }

    private static void writeProgression(Map<String, Object> out, MissionTypeDso.Progression progression) {
        List<Map<String, Object>> transitions = new ArrayList<>();
        for (MissionTypeDso.Transition transition : progression.transitions()) {
            Map<String, Object> t = YamlDumpEmitter.mapping();
            t.put("to", transition.to());
            YamlDumpEmitter.scalarInto(t, "event", transition.event());
            YamlDumpEmitter.mappingsInto(t, "guard", LifecycleYaml.writeGuardEntries(transition.guard()));
            transitions.add(t);
        }
        YamlDumpEmitter.mappingsInto(out, TRANSITIONS, transitions);
        List<Map<String, Object>> moves = new ArrayList<>();
        for (List<String> move : progression.moves()) {
            Map<String, Object> m = YamlDumpEmitter.mapping();
            m.put("transition", edge(move.get(0), move.get(1)));
            moves.add(m);
        }
        YamlDumpEmitter.mappingsInto(out, MOVES, moves);
        if (!progression.completesWhen().isEmpty()) {
            Map<String, Object> when = YamlDumpEmitter.mapping();
            YamlDumpEmitter.stringsInto(when, "work_packages_in", progression.completesWhen());
            out.put(COMPLETES_WHEN, when);
        }
    }

    private static List<Map<String, Object>> writeSubsteps(List<MissionTypeDso.Substep> substeps) {
        List<Map<String, Object>> written = new ArrayList<>();
        for (MissionTypeDso.Substep substep : substeps) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("id", substep.id());
            out.put("description", substep.description());
            YamlDumpEmitter.scalarInto(out, "command", substep.command());
            List<Map<String, Object>> inputs = new ArrayList<>();
            for (MissionTypeDso.Input input : substep.inputs()) {
                Map<String, Object> entry = YamlDumpEmitter.mapping();
                entry.put("flag", input.flag());
                entry.put("source", input.source());
                if (input.optional()) {
                    entry.put("optional", true);
                }
                inputs.add(entry);
            }
            YamlDumpEmitter.mappingsInto(out, "inputs", inputs);
            substep.delegatesTo().ifPresent(delegation -> {
                Map<String, Object> delegatesTo = YamlDumpEmitter.mapping();
                delegatesTo.put("kind", delegation.kind());
                YamlDumpEmitter.stringsInto(delegatesTo, "candidates", delegation.candidates());
                out.put("delegates_to", delegatesTo);
            });
            YamlDumpEmitter.scalarInto(out, "guidance", substep.guidance());
            written.add(out);
        }
        return written;
    }

    private static List<Map<String, Object>> writeArtifacts(List<MissionTypeDso.Artifact> artifacts) {
        List<Map<String, Object>> written = new ArrayList<>();
        for (MissionTypeDso.Artifact artifact : artifacts) {
            Map<String, Object> out = YamlDumpEmitter.mapping();
            out.put("artifact_key", artifact.artifactKey());
            YamlDumpEmitter.scalarInto(out, "artifact_class", artifact.artifactClass());
            out.put("path_pattern", artifact.pathPattern());
            YamlDumpEmitter.scalarInto(out, "base", artifact.base());
            if (artifact.blocking()) {
                out.put("blocking", true);
            }
            YamlDumpEmitter.scalarInto(out, "template_path", artifact.templatePath());
            written.add(out);
        }
        return written;
    }
}
