package ai.speckitty.charter.packs.domain.rules;

import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.Asset;
import ai.speckitty.charter.packs.domain.ConfigSchemas;
import ai.speckitty.charter.packs.domain.Guard;
import ai.speckitty.charter.packs.domain.GuardFacts;
import ai.speckitty.charter.packs.domain.GuardImplementation;
import ai.speckitty.charter.packs.domain.LifecycleBindingRule;
import ai.speckitty.charter.packs.domain.ReferenceFacts;
import ai.speckitty.charter.packs.domain.ReferenceFacts.AddedGuardsView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.AssetSubject;
import ai.speckitty.charter.packs.domain.ReferenceFacts.BindingView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.GuardEntryView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.GuardSubject;
import ai.speckitty.charter.packs.domain.ReferenceFacts.LifecycleView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.MissionTypeView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.OutputTemplate;
import ai.speckitty.charter.packs.domain.ReferenceFacts.RunView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.StepGuard;
import ai.speckitty.charter.packs.domain.ReferenceFacts.Subject;
import ai.speckitty.charter.packs.domain.ReferenceFacts.TransitionView;
import ai.speckitty.charter.packs.domain.Template;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The pack's closure (#355; ADR-0054 decisions 3 to 5, ADR-0044 decision 7 as amended for #277): the one rule that
 * decides whether a guard, a lifecycle, an executable asset or a mission type closes over what it names. The load leaves
 * out what does not close, the whole-pack write refuses it, the PACK ruleset states it ({@link ReferenceRules}), and a
 * per-file write refuses it with {@code registration_conflict}; each calls this class.
 *
 * <ul>
 *   <li>An asset's {@code executable} entry names a payload file the pack holds under {@code assets/}, its own or
 *       another's (ADR-0054 decision 5 as amended on 2026-11-03).
 *   <li>A guard's {@code config_schema} compiles offline; its {@code implemented_by} asset is an asset of the pack that
 *       closes and declares an {@code executable} block. A built-in needs nothing more than the schema's closed list.
 *   <li>A lifecycle's guard entries name guards of the pack that close, and each entry's {@code config} fits its guard's
 *       {@code config_schema}, or, for a built-in whose config schema the packs contract owns, that one; a {@code config}
 *       for a guard that has none is refused, since nothing can check it.
 *   <li>A mission type's output templates are its own templates, filed under {@code missions/<type>/templates/}.
 *   <li>A mission type's {@code work_package_lifecycle} names a lifecycle of the pack that closes, and fits it
 *       ({@link LifecycleBindingRule}, ADR-0089 decision 7); its {@code add_guards} entries and its steps' transition
 *       guard entries name guards of the pack that close, each {@code config} fitting its guard's {@code
 *       config_schema}. A reference to another pack's lifecycle or guard is judged at composition, through the
 *       referring pack's {@code depends_on} closure (ADR-0089 decision 10), not here.
 *   <li>A guard's {@code implemented_by} asset of another pack ({@code <pack>::asset:<id>}), like a lifecycle
 *       {@code run} of one, is judged at composition, through the writer's pack's {@code depends_on} closure: the
 *       asset is pinned by that pack (ADR-0054 decision 11). A lifecycle's guard entry of another pack
 *       ({@code <pack>::guard:<id>}) is judged at composition, through the lifecycle's own pack's {@code depends_on}
 *       closure (ADR-0089 decision 10).
 * </ul>
 *
 * <p>The checks cascade, as the load applies them: an asset that does not close backs no guard, a guard that does not
 * close is named by no lifecycle, and a lifecycle that does not close is named by no mission type. Among candidates of one id, the first one that closes is the one named.
 */
public final class ReferenceClosure {

    private final Set<String> payloads;
    private final Set<String> namableTemplates;
    private final ConfigSchemas schemas;
    private final Map<String, Asset> assets = new LinkedHashMap<>();
    private final Map<String, Guard> guards = new LinkedHashMap<>();
    private final Map<String, LifecycleView> lifecycles = new LinkedHashMap<>();
    private final Set<String> heldLifecycles = new java.util.HashSet<>();
    private final Set<String> heldGuards = new java.util.HashSet<>();

    /** How a mission type's reason ends when a lifecycle or guard it names is held but does not close: a cascade. */
    private static final String DOES_NOT_CLOSE = ", which does not close";

    private ReferenceClosure(
            Collection<? extends Subject> candidates,
            Set<String> payloads,
            Set<String> namableTemplates,
            ConfigSchemas schemas) {
        this.payloads = Set.copyOf(payloads);
        this.namableTemplates = Set.copyOf(namableTemplates);
        this.schemas = Objects.requireNonNull(schemas, "schemas");
        for (Subject candidate : candidates) {
            if (candidate instanceof AssetSubject(Asset asset)
                    && unresolved(asset).isEmpty()) {
                assets.putIfAbsent(asset.localId(), asset);
            }
        }
        for (Subject candidate : candidates) {
            if (candidate instanceof GuardSubject(Guard held)) {
                heldGuards.add(held.localId());
            }
        }
        for (Subject candidate : candidates) {
            if (candidate instanceof GuardSubject(Guard guard)
                    && unresolved(guard).isEmpty()) {
                guards.putIfAbsent(guard.localId(), guard);
            }
        }
        for (Subject candidate : candidates) {
            if (candidate instanceof LifecycleView lifecycle) {
                heldLifecycles.add(lifecycle.id());
                if (unresolved(lifecycle).isEmpty()) {
                    lifecycles.putIfAbsent(lifecycle.id(), lifecycle);
                }
            }
        }
    }

    /**
     * The closure over a pack's candidates.
     *
     * @param candidates every asset, guard, lifecycle and mission type the pack could hold, in its order
     * @param payloads the pack-relative paths of its asset payloads
     * @param namableTemplates the ids its mission types' output templates may name ({@link #namable})
     * @param schemas the port that compiles a {@code config_schema}
     * @return the closure
     */
    public static ReferenceClosure of(
            Collection<? extends Subject> candidates,
            Set<String> payloads,
            Set<String> namableTemplates,
            ConfigSchemas schemas) {
        return new ReferenceClosure(candidates, payloads, namableTemplates, schemas);
    }

    /**
     * The closure over the facts of a read.
     *
     * @param facts the facts
     * @return the closure
     */
    public static ReferenceClosure of(ReferenceFacts facts) {
        return of(
                facts.candidates().stream().map(ReferenceFacts.Placed::subject).toList(),
                facts.payloads(),
                facts.namableTemplates(),
                facts.schemas());
    }

    /**
     * The ids a mission type's output template can name: those of the mission types' own templates. A template of the
     * same path under the pack's top-level {@code templates/} is filed where the path does not lead.
     *
     * @param templates the pack's templates
     * @return their ids, {@code <type>/<path>}
     */
    public static Set<String> namable(Collection<Template> templates) {
        return templates.stream()
                .filter(template -> template.missionType().isPresent())
                .map(template -> template.id().value())
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Why a candidate does not close, in the words the load records at its file.
     *
     * @param subject the candidate
     * @return the reason, a sentence naming what does not resolve; empty when it closes
     */
    public Optional<String> firstUnresolved(Subject subject) {
        return switch (subject) {
            case AssetSubject(Asset asset) -> unresolved(asset);
            case GuardSubject(Guard guard) -> unresolved(guard);
            case LifecycleView lifecycle -> unresolved(lifecycle);
            case MissionTypeView type -> unresolved(type);
        };
    }

    /**
     * Every candidate that does not close, in the order given.
     *
     * @param candidates the candidates
     * @return the findings; empty when every one closes
     */
    public List<Finding> findings(Collection<? extends Subject> candidates) {
        return candidates.stream()
                .flatMap(candidate -> firstUnresolved(candidate).map(reason -> new Finding(candidate, reason)).stream())
                .toList();
    }

    /**
     * A candidate that does not close.
     *
     * @param subject the candidate
     * @param reason why, in the load's words
     */
    public record Finding(Subject subject, String reason) {
        /**
         * Checks the fields.
         *
         * @param subject the candidate
         * @param reason the reason
         */
        public Finding {
            Objects.requireNonNull(subject, "subject");
            Objects.requireNonNull(reason, "reason");
        }

        /**
         * Whether the candidate does not close only because what it names does not: a mission type whose lifecycle or
         * guard is held but does not close. A write refuses with the cause first.
         *
         * @return {@code true} for such a cascade
         */
        public boolean cascades() {
            return subject instanceof MissionTypeView && reason.endsWith(DOES_NOT_CLOSE);
        }

        /**
         * The URN of the candidate that does not close.
         *
         * @return the URN
         */
        public Urn urn() {
            return subject.urn();
        }

        /**
         * The reason as a write refuses the pack with it: a mission type's is prefixed with the type, as
         * {@code mission_type '<id>' names <reason>}; any other's is the reason itself.
         *
         * @return the refusal's message
         */
        public String refusal() {
            return subject instanceof MissionTypeView type
                    ? "mission_type '" + type.id() + "' names " + reason
                    : reason;
        }
    }

    /** An executable asset's entry names a payload the pack holds (ADR-0054 decision 5 as amended 2026-11-03). */
    private Optional<String> unresolved(Asset asset) {
        return asset.executable()
                .filter(executable -> !payloads.contains(executable.entry()))
                .map(executable -> "asset '" + asset.localId() + "' declares executable entry '" + executable.entry()
                        + "', which is not a payload file the pack holds under assets/");
    }

    private Optional<String> unresolved(Guard guard) {
        String named = "guard '" + guard.localId() + "'";
        if (guard.configSchema().isPresent()) {
            List<String> problems = schemas.schemaProblems(guard.configSchema().get());
            if (!problems.isEmpty()) {
                return Optional.of(
                        named + ": its config_schema is not a valid JSON Schema: " + String.join("; ", problems));
            }
        }
        if (!(guard.implementation() instanceof GuardImplementation.AssetBacked asset)) {
            return Optional.empty();
        }
        String implemented = named + " is implemented_by " + asset.spelling();
        if (asset.pack().isPresent()) {
            return Optional
                    .empty(); // judged at composition, through the guard's pack's depends_on (ADR-0054 decision 11)
        }
        Asset held = assets.get(asset.assetId());
        if (held == null) {
            return Optional.of(implemented + ", which the pack does not hold");
        }
        if (held.executable().isEmpty()) {
            return Optional.of(implemented + ", which declares no executable block");
        }
        return Optional.empty();
    }

    private Optional<String> unresolved(LifecycleView lifecycle) {
        for (TransitionView transition : lifecycle.transitions()) {
            String where = "lifecycle '" + lifecycle.id() + "' transition " + transition.described();
            for (GuardEntryView entry : transition.guards()) {
                if (entry.crossPack()) {
                    continue; // judged at composition, in the lifecycle's own pack's closure (ADR-0089 decision 10)
                }
                Optional<String> problem = entryProblem(where, entry, ReferenceFacts.SubjectEvents.of(lifecycle));
                if (problem.isPresent()) {
                    return problem;
                }
            }
            for (RunView run : transition.runs()) {
                if (run.crossPack()) {
                    continue; // judged at composition, through the lifecycle's pack's depends_on (ADR-0054 decision 11)
                }
                Optional<String> problem = runProblem(where, run);
                if (problem.isPresent()) {
                    return problem;
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Why a same-pack {@code run} action does not close: the pack holds no such asset, or it declares no
     * {@code executable} block (ADR-0096 decision 2, ADR-0054 decision 5).
     */
    private Optional<String> runProblem(String where, RunView run) {
        String runs = where + " runs " + run.spelling();
        Asset held = assets.get(run.assetId());
        if (held == null) {
            return Optional.of(runs + ", which the pack does not hold");
        }
        if (held.executable().isEmpty()) {
            return Optional.of(runs + ", which declares no executable block");
        }
        return Optional.empty();
    }

    /**
     * Why a same-pack guard entry of a lifecycle transition does not close: its guard is not one of the pack that closes,
     * or its {@code config} does not fit.
     */
    private Optional<String> entryProblem(String where, GuardEntryView entry, ReferenceFacts.SubjectEvents subject) {
        Guard guard = guards.get(entry.guardId());
        if (guard == null) {
            return Optional.of(where + " names guard '" + entry.guardId() + "', which the pack does not hold");
        }
        return configProblem(guard, entry, Optional.of(subject)).map(config -> where + ": " + config);
    }

    /**
     * Why a guard entry a mission type writes does not close, worded to follow {@code mission_type '<id>' names}:
     * {@code guard '<id>' on <place>, which the pack does not hold}, or {@code guard '<id>' on <place>: <problem>}. A
     * pack-qualified entry is judged at composition, not here.
     */
    private Optional<String> typeEntryProblem(
            String place, GuardEntryView entry, Optional<ReferenceFacts.SubjectEvents> subject) {
        if (entry.crossPack()) {
            return Optional.empty();
        }
        String named = "guard '" + entry.guardId() + "' on " + place;
        Guard guard = guards.get(entry.guardId());
        if (guard == null) {
            return Optional.of(
                    named + (heldGuards.contains(entry.guardId()) ? DOES_NOT_CLOSE : ", which the pack does not hold"));
        }
        return configProblem(guard, entry, subject).map(config -> named + ": " + config);
    }

    /**
     * Why a mission type's work-package lifecycle binding or a step transition's guard does not close: the guard entries
     * of its steps' transitions, the lifecycle it names and how the binding fits it ({@link LifecycleBindingRule}), then
     * its {@code add_guards} entries. Pack-qualified references are judged at composition.
     */
    private Optional<String> unresolvedProgression(MissionTypeView type) {
        for (StepGuard guard : type.stepGuards()) {
            Optional<String> problem = typeEntryProblem(guard.where(), guard.entry(), guard.subject());
            if (problem.isPresent()) {
                return problem;
            }
        }
        if (type.binding().isEmpty()) {
            return Optional.empty();
        }
        BindingView binding = type.binding().get();
        if (!binding.crossPack()) {
            LifecycleView lifecycle = lifecycles.get(binding.lifecycleId());
            if (lifecycle == null) {
                return Optional.of("lifecycle '" + binding.lifecycleId() + "', its work_package_lifecycle"
                        + (heldLifecycles.contains(binding.lifecycleId())
                                ? DOES_NOT_CLOSE
                                : ", which the pack does not hold"));
            }
            Optional<String> fault = LifecycleBindingRule.fault(binding, lifecycle);
            if (fault.isPresent()) {
                return fault;
            }
        }
        // A lifecycle of another pack is judged at composition, its events with it.
        Optional<ReferenceFacts.SubjectEvents> bound = binding.crossPack()
                ? Optional.empty()
                : Optional.ofNullable(lifecycles.get(binding.lifecycleId())).map(ReferenceFacts.SubjectEvents::of);
        for (AddedGuardsView added : binding.addGuards()) {
            String place = "add_guards " + added.edge().described();
            for (GuardEntryView entry : added.guards()) {
                Optional<String> problem = typeEntryProblem(place, entry, bound);
                if (problem.isPresent()) {
                    return problem;
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Why an entry's {@code config} does not fit its guard: it does not fit the schema the guard's {@link GuardFacts}
     * name, or it names an event the guarded subject never takes (ADR-0054, Amendment 2026-12-26). The events are
     * judged only where the subject is known here; a lifecycle of another pack is judged at composition.
     */
    private Optional<String> configProblem(
            Guard guard, GuardEntryView entry, Optional<ReferenceFacts.SubjectEvents> subject) {
        String named = "guard '" + guard.localId() + "'";
        GuardFacts facts = GuardFacts.of(guard, schemas);
        if (facts.configSchema().isEmpty()) {
            return entry.config().isPresent()
                    ? Optional.of(named + " declares no config_schema, so its config cannot be checked")
                    : Optional.empty();
        }
        List<String> problems = schemas.valueProblems(facts.configSchema().get(), entry.config());
        if (!problems.isEmpty()) {
            return Optional.of("the config of " + named + " does not fit " + facts.schemaWording() + ": "
                    + String.join("; ", problems));
        }
        return subject.flatMap(events -> facts.unknownEvent(entry.config(), events.events(), events.subject()))
                .map(problem -> "the config of " + named + ": " + problem);
    }

    /**
     * The first output template of a mission type that is not one of the type's own templates, worded as the load words a
     * named file's refusal: {@code <path> (named by step '<id>'): is not a template of the type}, or
     * {@code (named by the type)}.
     */
    private Optional<String> unresolved(MissionTypeView type) {
        for (OutputTemplate template : type.templates()) {
            if (!namableTemplates.contains(template.templateId())) {
                String namedBy = template.step().map(id -> "step '" + id + "'").orElse("the type");
                return Optional.of(
                        template.templatePath() + " (named by " + namedBy + "): is not a template of the type");
            }
        }
        return unresolvedProgression(type);
    }
}
