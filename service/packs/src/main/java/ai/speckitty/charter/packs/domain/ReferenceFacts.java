package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.kernel.domain.Urn;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * What the closure rule judges of a pack, as the one read built it (#355): every asset, guard, lifecycle and mission type
 * the read could build, with the file it is stored in, before the load leaves any out; the paths of the asset payloads;
 * the ids of the mission types' own templates; and the port that compiles a guard's {@code config_schema}.
 *
 * <p>A lifecycle and a mission type are the missions slice's values, which the packs domain does not name
 * ({@code SLICES_DO_NOT_CROSS}): the storage edge gives the rule what it judges of them, as {@link LifecycleView} and
 * {@link MissionTypeView}.
 *
 * @param candidates each candidate with its pack-relative file, in the order the load meets them
 * @param payloads the pack-relative paths of the asset payloads, under {@code assets/}
 * @param namableTemplates the ids of the templates a mission type's output may name ({@code <type>/<path>})
 * @param schemas the port that compiles a {@code config_schema} and checks a {@code config}
 */
public record ReferenceFacts(
        List<Placed> candidates, Set<String> payloads, Set<String> namableTemplates, ConfigSchemas schemas) {

    /** No candidate: the facts of a read the load refused, or of facts a test writes by hand; they judge no closure. */
    public static final ReferenceFacts NONE = new ReferenceFacts(List.of(), Set.of(), Set.of(), new ConfigSchemas() {
        @Override
        public List<String> schemaProblems(ConfigValue schema) {
            return List.of();
        }

        @Override
        public List<String> valueProblems(ConfigValue schema, Optional<ConfigValue> value) {
            return List.of();
        }

        @Override
        public Optional<ConfigValue> builtinConfigSchema(BuiltinGuard builtin) {
            return Optional.empty();
        }
    });

    /**
     * Checks the fields and copies the collections.
     *
     * @param candidates the candidates
     * @param payloads the payload paths
     * @param namableTemplates the namable template ids
     * @param schemas the port
     */
    public ReferenceFacts {
        candidates = List.copyOf(candidates);
        payloads = Set.copyOf(payloads);
        namableTemplates = Set.copyOf(namableTemplates);
        Objects.requireNonNull(schemas, "schemas");
    }

    /**
     * A candidate and the pack-relative file it is stored in.
     *
     * @param file the file
     * @param subject the candidate
     */
    public record Placed(String file, Subject subject) {
        /**
         * Checks the fields.
         *
         * @param file the file
         * @param subject the candidate
         */
        public Placed {
            Objects.requireNonNull(file, "file");
            Objects.requireNonNull(subject, "subject");
        }
    }

    /** What the closure judges of one artifact. */
    public sealed interface Subject {

        /**
         * The artifact's URN.
         *
         * @return the URN
         */
        Urn urn();
    }

    /**
     * An asset: its {@code executable} entry must name a payload the pack holds.
     *
     * @param asset the asset
     */
    public record AssetSubject(Asset asset) implements Subject {
        /**
         * Checks the field.
         *
         * @param asset the asset
         */
        public AssetSubject {
            Objects.requireNonNull(asset, "asset");
        }

        @Override
        public Urn urn() {
            return asset.urn();
        }
    }

    /**
     * A guard: its {@code config_schema} must compile, and its asset must close and run.
     *
     * @param guard the guard
     */
    public record GuardSubject(Guard guard) implements Subject {
        /**
         * Checks the field.
         *
         * @param guard the guard
         */
        public GuardSubject {
            Objects.requireNonNull(guard, "guard");
        }

        @Override
        public Urn urn() {
            return guard.urn();
        }
    }

    /**
     * A lifecycle, as the closure judges it: each transition's guard entries, and the states and edges a mission type
     * that references it may name (ADR-0089 decision 7).
     *
     * @param urn the lifecycle's URN
     * @param id the lifecycle's id
     * @param transitions the transitions, in authored order
     * @param states the state ids, in authored order
     * @param edges every edge from one state to another, {@code "*"} and {@code from} lists expanded, whatever its event
     * @param events the events its transitions are taken on, with the default applied ({@code next} for one that names
     *     none), which a built-in guard's config may name (ADR-0054, Amendment 2026-12-26)
     */
    public record LifecycleView(
            Urn urn,
            String id,
            List<TransitionView> transitions,
            List<String> states,
            Set<Edge> edges,
            Set<String> events)
            implements Subject {
        /**
         * Checks the fields and copies the collections.
         *
         * @param urn the URN
         * @param id the id
         * @param transitions the transitions
         * @param states the states
         * @param edges the expanded edges
         * @param events the events
         */
        public LifecycleView {
            Objects.requireNonNull(urn, "urn");
            Objects.requireNonNull(id, "id");
            transitions = List.copyOf(transitions);
            states = List.copyOf(states);
            edges = Set.copyOf(edges);
            events = Set.copyOf(events);
        }

        /**
         * A lifecycle viewed for its guard entries only, with no states or edges a mission type could name.
         *
         * @param urn the URN
         * @param id the id
         * @param transitions the transitions
         */
        public LifecycleView(Urn urn, String id, List<TransitionView> transitions) {
            this(urn, id, transitions, List.of(), Set.of(), Set.of());
        }
    }

    /**
     * The lifecycle edges from one state to another (ADR-0089 decisions 4 and 6).
     *
     * @param from the state the edges leave
     * @param to the state they enter
     */
    public record Edge(String from, String to) {
        /**
         * Checks the fields.
         *
         * @param from the source state
         * @param to the target state
         */
        public Edge {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
        }

        /**
         * The edge as the load words it.
         *
         * @return {@code <from> -> <to>}
         */
        public String described() {
            return from + " -> " + to;
        }
    }

    /**
     * A mission type's {@code work_package_lifecycle}, as the closure judges it against the lifecycle it names
     * (ADR-0089 decisions 1 to 7, 10).
     *
     * @param crossPack whether the reference names a lifecycle of another pack, judged at composition
     * @param lifecycleId the lifecycle's id
     * @param spelling the reference as written
     * @param moves each step's declared moves, in authored order
     * @param completion each step's {@code completes_when} states, in authored order
     * @param addGuards the type's {@code add_guards} entries, in authored order
     */
    public record BindingView(
            boolean crossPack,
            String lifecycleId,
            String spelling,
            List<StepEdge> moves,
            List<StepState> completion,
            List<AddedGuardsView> addGuards) {
        /**
         * Checks the fields and copies the lists.
         *
         * @param crossPack whether the reference is pack-qualified
         * @param lifecycleId the lifecycle's id
         * @param spelling the reference as written
         * @param moves the moves
         * @param completion the completion states
         * @param addGuards the added guards
         */
        public BindingView {
            Objects.requireNonNull(lifecycleId, "lifecycleId");
            Objects.requireNonNull(spelling, "spelling");
            moves = List.copyOf(moves);
            completion = List.copyOf(completion);
            addGuards = List.copyOf(addGuards);
        }
    }

    /**
     * A move a step declares.
     *
     * @param step the step's id
     * @param edge the edges it performs
     */
    public record StepEdge(String step, Edge edge) {
        /**
         * Checks the fields.
         *
         * @param step the step
         * @param edge the edge
         */
        public StepEdge {
            Objects.requireNonNull(step, "step");
            Objects.requireNonNull(edge, "edge");
        }
    }

    /**
     * A state a step's {@code completes_when} names.
     *
     * @param step the step's id
     * @param state the state
     */
    public record StepState(String step, String state) {
        /**
         * Checks the fields.
         *
         * @param step the step
         * @param state the state
         */
        public StepState {
            Objects.requireNonNull(step, "step");
            Objects.requireNonNull(state, "state");
        }
    }

    /**
     * An added-guards entry: guards added to the lifecycle edges from one state to another (ADR-0089 decision 6).
     *
     * @param edge the edges
     * @param guards the guard entries, in authored order
     */
    public record AddedGuardsView(Edge edge, List<GuardEntryView> guards) {
        /**
         * Checks the fields and copies the list.
         *
         * @param edge the edges
         * @param guards the entries
         */
        public AddedGuardsView {
            Objects.requireNonNull(edge, "edge");
            guards = List.copyOf(guards);
        }
    }

    /**
     * A guard entry a step's Mission-level transition names (ADR-0050 decisions 8 and 12).
     *
     * @param where the transition as the load words it, {@code step '<id>' transition to '<to>'} (with its event when
     *     stated)
     * @param entry the entry
     * @param subject the subject whose transitions the entry guards and the events they are taken on, the default
     *     applied, when they are known where the entry is read (ADR-0054, Amendment 2026-12-26)
     */
    public record StepGuard(String where, GuardEntryView entry, Optional<SubjectEvents> subject) {
        /**
         * Checks the fields.
         *
         * @param where the transition, worded
         * @param entry the entry
         * @param subject the subject's events, possibly empty
         */
        public StepGuard {
            Objects.requireNonNull(where, "where");
            Objects.requireNonNull(entry, "entry");
            Objects.requireNonNull(subject, "subject");
        }
    }

    /**
     * The events a guarded subject's transitions are taken on, with the default applied, and the subject worded for a
     * refusal.
     *
     * @param subject the subject, for example {@code lifecycle 'work-package'}
     * @param events the events
     */
    public record SubjectEvents(String subject, Set<String> events) {
        /**
         * Checks the fields and copies the set.
         *
         * @param subject the subject, worded
         * @param events the events
         */
        public SubjectEvents {
            Objects.requireNonNull(subject, "subject");
            events = Set.copyOf(events);
        }

        /**
         * A lifecycle's events.
         *
         * @param lifecycle the lifecycle
         * @return its events, worded as {@code lifecycle '<id>'}
         */
        public static SubjectEvents of(LifecycleView lifecycle) {
            return new SubjectEvents("lifecycle '" + lifecycle.id() + "'", lifecycle.events());
        }
    }

    /**
     * A lifecycle transition, as the closure judges it.
     *
     * @param described the transition as the load words it, {@code <from> -> <to>}
     * @param guards its guard entries, in authored order
     * @param runs the assets its {@code run} actions name, in authored order (ADR-0096 decision 2)
     */
    public record TransitionView(String described, List<GuardEntryView> guards, List<RunView> runs) {
        /**
         * Checks the fields and copies the lists.
         *
         * @param described the transition, worded
         * @param guards the guard entries
         * @param runs the run assets
         */
        public TransitionView {
            Objects.requireNonNull(described, "described");
            guards = List.copyOf(guards);
            runs = List.copyOf(runs);
        }

        /**
         * A transition with guards and no {@code run} action.
         *
         * @param described the transition, worded
         * @param guards the guard entries
         */
        public TransitionView(String described, List<GuardEntryView> guards) {
            this(described, guards, List.of());
        }
    }

    /**
     * The asset a {@code run} action of a lifecycle transition names (ADR-0096 decision 2).
     *
     * @param crossPack whether it names an asset of another pack, {@code <pack>::asset:<id>}
     * @param assetId the asset's id
     * @param spelling the reference as written
     */
    public record RunView(boolean crossPack, String assetId, String spelling) {
        /**
         * Checks the fields.
         *
         * @param crossPack whether it is pack-qualified
         * @param assetId the asset id
         * @param spelling the spelling
         */
        public RunView {
            Objects.requireNonNull(assetId, "assetId");
            Objects.requireNonNull(spelling, "spelling");
        }
    }

    /**
     * A guard entry of a transition.
     *
     * @param crossPack whether the entry names a guard of another pack
     * @param guardId the guard's id
     * @param spelling the reference as written
     * @param config the entry's {@code config}, if any
     */
    public record GuardEntryView(boolean crossPack, String guardId, String spelling, Optional<ConfigValue> config) {
        /**
         * Checks the fields.
         *
         * @param crossPack whether the entry is pack-qualified
         * @param guardId the guard's id
         * @param spelling the reference as written
         * @param config the config
         */
        public GuardEntryView {
            Objects.requireNonNull(guardId, "guardId");
            Objects.requireNonNull(spelling, "spelling");
            Objects.requireNonNull(config, "config");
        }
    }

    /**
     * A mission type, as the closure judges it: the output templates it names, its work-package lifecycle binding and
     * the guard entries of its steps' Mission-level transitions.
     *
     * @param urn the type's URN
     * @param id the type's id
     * @param templates the output templates it names, in the order the missions domain lists them
     * @param binding its {@code work_package_lifecycle}, when it has one
     * @param stepGuards the guard entries its steps' transitions name, in authored order
     */
    public record MissionTypeView(
            Urn urn,
            String id,
            List<OutputTemplate> templates,
            Optional<BindingView> binding,
            List<StepGuard> stepGuards)
            implements Subject {
        /**
         * Checks the fields and copies the lists.
         *
         * @param urn the URN
         * @param id the id
         * @param templates the output templates
         * @param binding the work-package lifecycle binding, possibly empty
         * @param stepGuards the step transitions' guard entries
         */
        public MissionTypeView {
            Objects.requireNonNull(urn, "urn");
            Objects.requireNonNull(id, "id");
            templates = List.copyOf(templates);
            Objects.requireNonNull(binding, "binding");
            stepGuards = List.copyOf(stepGuards);
        }

        /**
         * A mission type viewed for its output templates only.
         *
         * @param urn the URN
         * @param id the id
         * @param templates the output templates
         */
        public MissionTypeView(Urn urn, String id, List<OutputTemplate> templates) {
            this(urn, id, templates, Optional.empty(), List.of());
        }
    }

    /**
     * An output template a mission type names.
     *
     * @param step the id of the step that names it; empty when the type's own output names it
     * @param templatePath the path as written
     * @param templateId the id of the template the path names, {@code <type>/<path after templates/>}
     */
    public record OutputTemplate(Optional<String> step, String templatePath, String templateId) {
        /**
         * Checks the fields.
         *
         * @param step the naming step, if any
         * @param templatePath the path as written
         * @param templateId the template id
         */
        public OutputTemplate {
            Objects.requireNonNull(step, "step");
            Objects.requireNonNull(templatePath, "templatePath");
            Objects.requireNonNull(templateId, "templateId");
        }
    }
}
