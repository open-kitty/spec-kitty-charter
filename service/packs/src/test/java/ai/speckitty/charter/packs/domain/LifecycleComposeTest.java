package ai.speckitty.charter.packs.domain;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ConfigValue;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RelationType;
import ai.speckitty.charter.kernel.domain.Relationship;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.LifecycleFacts.EnhancementFacts;
import ai.speckitty.charter.packs.domain.LifecycleFacts.OwnedEntries;
import ai.speckitty.charter.packs.domain.LifecycleFacts.TypeFacts;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.ReferenceFacts.AddedGuardsView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.BindingView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.Edge;
import ai.speckitty.charter.packs.domain.ReferenceFacts.GuardEntryView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.LifecycleView;
import ai.speckitty.charter.packs.domain.ReferenceFacts.StepEdge;
import ai.speckitty.charter.packs.domain.ReferenceFacts.StepGuard;
import ai.speckitty.charter.packs.domain.ReferenceFacts.StepState;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Work-package lifecycle references across packs, judged in a composed closure (ADR-0089 decisions 6, 7 and 10): a
 * mission type of pack {@code topic} that depends on {@code foundation} names foundation's lifecycle and guards; each
 * fault has a twin that differs only in the faulty part.
 */
@DisplayName("Lifecycle and guard references across packs resolve through depends_on and fit (ADR-0089 decision 10)")
class LifecycleComposeTest {

    private static final String TYPE_FILE = "missions/rx/rx.mission-type.yaml";

    /** Foundation's work-package lifecycle: planned -> in_progress -> for_review -> done, and * -> canceled. */
    private static final LifecycleView WORK_PACKAGE = new LifecycleView(
            Urn.parse("lifecycle:work-package").orElseThrow(),
            "work-package",
            List.of(),
            List.of("planned", "in_progress", "for_review", "done", "canceled"),
            Set.of(
                    new Edge("planned", "in_progress"),
                    new Edge("in_progress", "for_review"),
                    new Edge("for_review", "done"),
                    new Edge("planned", "canceled"),
                    new Edge("in_progress", "canceled"),
                    new Edge("for_review", "canceled")),
            Set.of("claim", "next", "approve", "cancel"));

    private static final ConfigValue CARRIER_SCHEMA = ConfigValue.of(Map.of(
            "type",
            "object",
            "required",
            List.of("carrier"),
            "properties",
            Map.of("carrier", Map.of("type", "string"))));

    private static PackUnderResolution pack(String name, List<String> dependsOn) {
        PackDescriptor descriptor = new PackDescriptor(
                FixtureUlids.of(name),
                "1.0.0",
                Optional.empty(),
                name,
                Optional.empty(),
                Optional.empty(),
                PackPaths.none(),
                dependsOn.stream()
                        .map(other -> new PackDependency(FixtureUlids.of(other), ">=0"))
                        .toList());
        return new PackUnderResolution(new ConfiguredPack(new PackIdentifier(name)), descriptor, List.of(), List.of());
    }

    private static final PackUnderResolution FOUNDATION = pack("foundation", List.of());
    private static final PackUnderResolution TOPIC = pack("topic", List.of("foundation"));
    private static final PackUnderResolution STRANGER = pack("stranger", List.of());

    private static PackCompositionFacts facts(LifecycleFacts lifecycles, List<Relationship> edges) {
        PackCompositionFacts none = PackCompositionFacts.NONE;
        return new PackCompositionFacts(
                none.changed(),
                none.held(),
                none.declared(),
                none.references(),
                none.policy(),
                none.presets(),
                edges,
                none.prompts(),
                none.terms(),
                none.delegations(),
                none.facets(),
                none.conditions(),
                none.enforcement(),
                lifecycles);
    }

    /** Foundation holds the lifecycle and two guards, one with a config_schema. */
    private static PackCompositionFacts foundationFacts() {
        return facts(
                new LifecycleFacts(
                        Map.of("work-package", WORK_PACKAGE),
                        Map.of(
                                "review-approved",
                                new GuardFacts(Optional.empty(), Optional.empty()),
                                "traceability-ready",
                                new GuardFacts(Optional.of(CARRIER_SCHEMA), Optional.empty()),
                                "review-independent",
                                new GuardFacts(
                                        Optional.of(CARRIER_SCHEMA), Optional.of(BuiltinGuard.REVIEW_INDEPENDENT))),
                        List.of(),
                        List.of(),
                        Map.of(),
                        new EmbeddedSchemasStub(),
                        Set.of("review-approved", "traceability-ready", "review-independent"),
                        new LifecycleFacts.AssetFacts(Set.of("notify", "notes"), Set.of("notify"), List.of())),
                List.of());
    }

    private static GuardEntryView guard(String spelling, Optional<ConfigValue> config) {
        boolean crossPack = spelling.contains("::");
        String id = crossPack ? spelling.substring(spelling.lastIndexOf(':') + 1) : spelling;
        return new GuardEntryView(crossPack, id, spelling, config);
    }

    private static BindingView binding(String spelling, List<StepEdge> moves, List<AddedGuardsView> added) {
        String id = spelling.substring(spelling.lastIndexOf(':') + 1);
        return new BindingView(
                spelling.contains("::"), id, spelling, moves, List.of(new StepState("review", "done")), added);
    }

    private static List<ClosureFault> judge(PackUnderResolution member, PackCompositionFacts memberFacts) {
        List<PackUnderResolution> closure = List.of(FOUNDATION, TOPIC, STRANGER);
        return LifecycleCompose.faultsOf(
                closure,
                member,
                pack -> pack.equals(member)
                        ? memberFacts
                        : pack.equals(FOUNDATION) ? foundationFacts() : PackCompositionFacts.NONE);
    }

    private static PackCompositionFacts topicWith(TypeFacts type) {
        return facts(
                new LifecycleFacts(Map.of(), Map.of(), List.of(type), List.of(), Map.of(), new EmbeddedSchemasStub()),
                List.of());
    }

    private static TypeFacts type(BindingView binding) {
        return new TypeFacts("rx", TYPE_FILE, Optional.of(binding), List.of());
    }

    private static final List<StepEdge> MOVES = List.of(new StepEdge("implement", new Edge("planned", "in_progress")));

    @Test
    @DisplayName("a type naming foundation::lifecycle:work-package, which topic depends on, resolves and fits")
    void aQualifiedLifecycleInTheClosureResolves() {
        assertThat(judge(TOPIC, topicWith(type(binding("foundation::lifecycle:work-package", MOVES, List.of())))))
                .isEmpty();
    }

    @Test
    @DisplayName("a lifecycle of a pack outside the depends_on closure is pack_reference_pack_missing")
    void aLifecycleOutsideTheClosureIsRefused() {
        assertThat(judge(TOPIC, topicWith(type(binding("stranger::lifecycle:work-package", MOVES, List.of())))))
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.reason().code().value())
                            .isEqualTo(RefusalCode.PACK_REFERENCE_PACK_MISSING.token());
                    assertThat(fault.reason().detail()).contains("is outside its depends_on closure");
                });
        assertThat(judge(TOPIC, topicWith(type(binding("nobody::lifecycle:work-package", MOVES, List.of())))))
                .singleElement()
                .satisfies(fault -> assertThat(fault.reason().detail()).contains("holds no pack named `nobody`"));
    }

    @Test
    @DisplayName("a lifecycle the named pack does not hold is pack_reference_artifact_missing")
    void anUnheldLifecycleIsRefused() {
        assertThat(judge(TOPIC, topicWith(type(binding("foundation::lifecycle:publishing", MOVES, List.of())))))
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.reason().code().value())
                            .isEqualTo(RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING.token());
                    assertThat(fault.reason().detail()).contains("does not hold `lifecycle:publishing`");
                });
    }

    @Test
    @DisplayName("a move that does not fit another pack's lifecycle is refused in the per-pack closure's words")
    void aMoveThatDoesNotFitIsRefused() {
        List<StepEdge> unfit = List.of(new StepEdge("implement", new Edge("planned", "done")));

        assertThat(judge(TOPIC, topicWith(type(binding("foundation::lifecycle:work-package", unfit, List.of())))))
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.reason().code().value()).isEqualTo(RefusalCode.PACK_UNREADABLE.token());
                    assertThat(fault.violations()).singleElement().satisfies(violation -> {
                        assertThat(violation.pointer()).isEqualTo(TYPE_FILE);
                        assertThat(violation.code()).isEqualTo("artifact_schema_error");
                        assertThat(violation.detail())
                                .isEqualTo("lifecycle 'foundation::lifecycle:work-package': step 'implement' declares"
                                        + " the move planned -> done, but it declares no edge from 'planned' to"
                                        + " 'done'");
                    });
                });
    }

    @Test
    @DisplayName("an added guard of another pack resolves, and its config is checked against that guard's schema")
    void anAddedCrossPackGuardResolvesAndIsChecked() {
        AddedGuardsView fits = new AddedGuardsView(
                new Edge("for_review", "done"),
                List.of(guard(
                        "foundation::guard:traceability-ready",
                        Optional.of(ConfigValue.of(Map.of("carrier", "c.yaml"))))));
        assertThat(judge(TOPIC, topicWith(type(binding("foundation::lifecycle:work-package", MOVES, List.of(fits))))))
                .isEmpty();

        AddedGuardsView unfit = new AddedGuardsView(
                new Edge("for_review", "done"),
                List.of(guard("foundation::guard:traceability-ready", Optional.of(ConfigValue.of(Map.of())))));
        assertThat(judge(TOPIC, topicWith(type(binding("foundation::lifecycle:work-package", MOVES, List.of(unfit))))))
                .singleElement()
                .satisfies(fault -> assertThat(fault.violations().getFirst().detail())
                        .contains("the config of guard 'traceability-ready' does not fit its config_schema"));

        AddedGuardsView unheld = new AddedGuardsView(
                new Edge("for_review", "done"), List.of(guard("foundation::guard:absent", Optional.empty())));
        assertThat(judge(TOPIC, topicWith(type(binding("foundation::lifecycle:work-package", MOVES, List.of(unheld))))))
                .singleElement()
                .satisfies(fault -> assertThat(fault.reason().detail()).contains("does not hold `guard:absent`"));
    }

    @Test
    @DisplayName(
            "a review-independence entry on another pack's lifecycle is refused in the load's words: the contract's"
                    + " schema, and an event that lifecycle never takes, whether the entry, a bare add_guards entry or a step"
                    + " enhancement's add_lifecycle_guards writes it (#897)")
    void aCrossPackIndependenceEntryIsJudgedAsTheLoadJudgesIt() {
        Map<String, Object> rule = Map.of(
                "carrier", "fits the stub's schema",
                "reviewer_events", List.of("approve"),
                "implementer_events", List.of("claim", "next"));
        AddedGuardsView fits = new AddedGuardsView(
                new Edge("for_review", "done"),
                List.of(guard("foundation::guard:review-independent", Optional.of(ConfigValue.of(rule)))));
        assertThat(judge(TOPIC, topicWith(type(binding("foundation::lifecycle:work-package", MOVES, List.of(fits))))))
                .isEmpty();

        AddedGuardsView unfit = new AddedGuardsView(
                new Edge("for_review", "done"),
                List.of(guard("foundation::guard:review-independent", Optional.of(ConfigValue.of(Map.of())))));
        assertThat(judge(TOPIC, topicWith(type(binding("foundation::lifecycle:work-package", MOVES, List.of(unfit))))))
                .singleElement()
                .satisfies(fault -> assertThat(fault.violations().getFirst().detail())
                        .contains("the config of guard 'review-independent' does not fit the packs contract's config"
                                + " schema for builtin:review-independent"));

        Map<String, Object> misspelled = new java.util.HashMap<>(rule);
        misspelled.put("implementer_events", List.of("claim", "start"));
        AddedGuardsView unknown = new AddedGuardsView(
                new Edge("for_review", "done"),
                List.of(guard("foundation::guard:review-independent", Optional.of(ConfigValue.of(misspelled)))));
        assertThat(judge(
                        TOPIC, topicWith(type(binding("foundation::lifecycle:work-package", MOVES, List.of(unknown))))))
                .singleElement()
                .satisfies(fault -> assertThat(fault.violations().getFirst().detail())
                        .contains("names the event 'start' in implementer_events, which lifecycle 'work-package' never"
                                + " takes"));

        // A bare entry of the topic's own guard on foundation's lifecycle: the per-pack closure fit its config but
        // could not see the other pack's events.
        AddedGuardsView bare = new AddedGuardsView(
                new Edge("for_review", "done"),
                List.of(guard("review-independent", Optional.of(ConfigValue.of(misspelled)))));
        PackCompositionFacts topicHoldingTheGuard = facts(
                new LifecycleFacts(
                        Map.of(),
                        Map.of(
                                "review-independent",
                                new GuardFacts(
                                        Optional.of(CARRIER_SCHEMA), Optional.of(BuiltinGuard.REVIEW_INDEPENDENT))),
                        List.of(type(binding("foundation::lifecycle:work-package", MOVES, List.of(bare)))),
                        List.of(),
                        Map.of(),
                        new EmbeddedSchemasStub()),
                List.of());
        assertThat(judge(TOPIC, topicHoldingTheGuard))
                .singleElement()
                .satisfies(fault -> assertThat(fault.violations().getFirst().detail())
                        .contains("names the event 'start' in implementer_events, which lifecycle 'work-package' never"
                                + " takes"));

        // A step enhancement's add_lifecycle_guards, judged once the lifecycle it lands on is known.
        AddedGuardsView enhancing = new AddedGuardsView(
                new Edge("for_review", "done"),
                List.of(guard("foundation::guard:review-independent", Optional.of(ConfigValue.of(misspelled)))));
        assertThat(judge(TOPIC, topicEnhancing(enhancing, Map.of())))
                .singleElement()
                .satisfies(fault -> assertThat(fault.violations().getFirst().detail())
                        .contains("names the event 'start' in implementer_events, which lifecycle 'work-package' never"
                                + " takes"));
    }

    @Test
    @DisplayName("a step transition's guard of another pack resolves through depends_on")
    void aStepTransitionCrossPackGuardResolves() {
        TypeFacts guarded = new TypeFacts(
                "rx",
                TYPE_FILE,
                Optional.empty(),
                List.of(new StepGuard(
                        "step 'review' transition to 'end'",
                        guard("foundation::guard:review-approved", Optional.empty()),
                        Optional.empty())));
        assertThat(judge(TOPIC, topicWith(guarded))).isEmpty();
        TypeFacts outside = new TypeFacts(
                "rx",
                TYPE_FILE,
                Optional.empty(),
                List.of(new StepGuard(
                        "step 'review' transition to 'end'",
                        guard("stranger::guard:review-approved", Optional.empty()),
                        Optional.empty())));
        assertThat(judge(TOPIC, topicWith(outside))).hasSize(1);
    }

    @Test
    @DisplayName("a lifecycle's guard of another pack resolves in the lifecycle's own pack's closure")
    void aLifecycleGuardResolvesInItsOwnPacksClosure() {
        OwnedEntries entries = new OwnedEntries(
                "lifecycles/publishing.lifecycle.yaml",
                List.of(new StepGuard(
                        "lifecycle 'publishing' transition draft -> published",
                        guard("foundation::guard:review-approved", Optional.empty()),
                        Optional.empty())));
        PackCompositionFacts topic = facts(
                new LifecycleFacts(
                        Map.of(), Map.of(), List.of(), List.of(entries), Map.of(), new EmbeddedSchemasStub()),
                List.of());
        assertThat(judge(TOPIC, topic)).isEmpty();
        assertThat(judge(STRANGER, topic))
                .as("the same lifecycle in a pack that does not depend on foundation")
                .singleElement()
                .satisfies(fault -> assertThat(fault.reason().detail()).contains("outside its depends_on closure"));
    }

    @Test
    @DisplayName("add_lifecycle_guards on a target whose mission type has no work_package_lifecycle is refused")
    void anEnhancementNeedsItsTargetsLifecycle() {
        Relationship enhances = Relationship.of(
                Urn.parse("step_enhancement:gate").orElseThrow(),
                Optional.empty(),
                new Urn(NodeKind.ACTION, "rx/review"),
                Optional.empty(),
                RelationType.ENHANCES,
                Optional.empty(),
                Optional.empty());
        AddedGuardsView added = new AddedGuardsView(
                new Edge("in_progress", "for_review"),
                List.of(guard("foundation::guard:review-approved", Optional.empty())));
        PackCompositionFacts withoutLifecycle = facts(
                new LifecycleFacts(
                        Map.of(),
                        Map.of(),
                        List.of(new TypeFacts("rx", TYPE_FILE, Optional.empty(), List.of())),
                        List.of(),
                        Map.of(
                                "gate",
                                new EnhancementFacts(
                                        "missions/rx/enhancements/gate.step-enhancement.yaml", List.of(added))),
                        new EmbeddedSchemasStub()),
                List.of(enhances));

        assertThat(judge(TOPIC, withoutLifecycle))
                .singleElement()
                .satisfies(fault -> assertThat(fault.violations().getFirst().detail())
                        .contains("has no work_package_lifecycle (ADR-0089 decision 7)"));

        PackCompositionFacts withLifecycle = facts(
                new LifecycleFacts(
                        Map.of(),
                        Map.of(),
                        List.of(type(binding("foundation::lifecycle:work-package", MOVES, List.of()))),
                        List.of(),
                        Map.of(
                                "gate",
                                new EnhancementFacts(
                                        "missions/rx/enhancements/gate.step-enhancement.yaml", List.of(added))),
                        new EmbeddedSchemasStub()),
                List.of(enhances));
        assertThat(judge(TOPIC, withLifecycle)).isEmpty();
    }

    private static Relationship enhancesReview() {
        return Relationship.of(
                Urn.parse("step_enhancement:gate").orElseThrow(),
                Optional.empty(),
                new Urn(NodeKind.ACTION, "rx/review"),
                Optional.empty(),
                RelationType.ENHANCES,
                Optional.empty(),
                Optional.empty());
    }

    private static PackCompositionFacts topicEnhancing(AddedGuardsView added, Map<String, GuardFacts> guards) {
        return facts(
                new LifecycleFacts(
                        Map.of(),
                        guards,
                        List.of(type(binding("foundation::lifecycle:work-package", MOVES, List.of()))),
                        List.of(),
                        Map.of(
                                "gate",
                                new EnhancementFacts(
                                        "missions/rx/enhancements/gate.step-enhancement.yaml", List.of(added))),
                        new EmbeddedSchemasStub()),
                List.of(enhancesReview()));
    }

    @Test
    @DisplayName("add_lifecycle_guards on no edge of the target's lifecycle is refused; on an edge it is not")
    void anEnhancementOnNoEdgeIsRefused() {
        AddedGuardsView noEdge = new AddedGuardsView(
                new Edge("done", "planned"), List.of(guard("foundation::guard:review-approved", Optional.empty())));

        assertThat(judge(TOPIC, topicEnhancing(noEdge, Map.of())))
                .singleElement()
                .satisfies(fault -> assertThat(fault.violations().getFirst().detail())
                        .isEqualTo("lifecycle 'foundation::lifecycle:work-package': add_lifecycle_guards addresses done"
                                + " -> planned, but it declares no edge from 'done' to 'planned'"));
    }

    @Test
    @DisplayName("a bare enhancement guard names the enhancing pack: held there it resolves, else the per-pack words")
    void aBareEnhancementGuardNamesTheEnhancingPack() {
        AddedGuardsView bare = new AddedGuardsView(
                new Edge("in_progress", "for_review"), List.of(guard("static-analysis", Optional.empty())));

        assertThat(judge(
                        TOPIC,
                        topicEnhancing(
                                bare, Map.of("static-analysis", new GuardFacts(Optional.empty(), Optional.empty())))))
                .isEmpty();
        assertThat(judge(TOPIC, topicEnhancing(bare, Map.of()))).singleElement().satisfies(fault -> {
            assertThat(fault.reason().code().value()).isEqualTo(RefusalCode.PACK_UNREADABLE.token());
            assertThat(fault.violations().getFirst().detail())
                    .isEqualTo("guard 'static-analysis' on add_lifecycle_guards in_progress -> for_review,"
                            + " which the pack does not hold");
        });
    }

    @Test
    @DisplayName("an added guard of a pack outside depends_on is pack_reference_pack_missing")
    void anAddedGuardOutsideTheClosureIsRefused() {
        AddedGuardsView outside = new AddedGuardsView(
                new Edge("for_review", "done"), List.of(guard("stranger::guard:review-approved", Optional.empty())));

        assertThat(judge(
                        TOPIC, topicWith(type(binding("foundation::lifecycle:work-package", MOVES, List.of(outside))))))
                .singleElement()
                .satisfies(fault -> assertThat(fault.reason().code().value())
                        .isEqualTo(RefusalCode.PACK_REFERENCE_PACK_MISSING.token()));
    }

    @Test
    @DisplayName("a self-qualified lifecycle resolves in the writer's own pack")
    void aSelfQualifiedLifecycleResolvesInTheOwnPack() {
        PackCompositionFacts own = facts(
                new LifecycleFacts(
                        Map.of("work-package", WORK_PACKAGE),
                        Map.of(),
                        List.of(type(binding("topic::lifecycle:work-package", MOVES, List.of()))),
                        List.of(),
                        Map.of(),
                        new EmbeddedSchemasStub()),
                List.of());

        assertThat(judge(TOPIC, own)).isEmpty();
    }

    /** A pack whose one file writes {@code spelling}, an asset of another pack, as {@code where}. */
    private static PackCompositionFacts usingAsset(String file, String where, String spelling) {
        String id = spelling.substring(spelling.lastIndexOf(':') + 1);
        return facts(
                new LifecycleFacts(
                        Map.of(),
                        Map.of(),
                        List.of(),
                        List.of(),
                        Map.of(),
                        new EmbeddedSchemasStub(),
                        Set.of(),
                        new LifecycleFacts.AssetFacts(
                                Set.of(),
                                Set.of(),
                                List.of(new LifecycleFacts.OwnedAssetUses(
                                        file, List.of(new LifecycleFacts.AssetUse(where, spelling, id)))))),
                List.of());
    }

    private static final String RUN = "lifecycle 'publishing' transition draft -> published run";
    private static final String RUN_FILE = "lifecycles/publishing.lifecycle.yaml";

    @Test
    @DisplayName("a run of another pack's executable asset resolves through depends_on (ADR-0054 decision 11)")
    void aCrossPackRunResolves() {
        assertThat(judge(TOPIC, usingAsset(RUN_FILE, RUN, "foundation::asset:notify")))
                .isEmpty();
        assertThat(judge(
                        TOPIC,
                        usingAsset(
                                "guards/lint.guard.yaml", "guard 'lint' implemented_by", "foundation::asset:notify")))
                .as("a guard's implemented_by of another pack, by the same mechanism")
                .isEmpty();
    }

    @Test
    @DisplayName("a cross-pack asset outside depends_on, missing, or not executable is refused with its code")
    void aCrossPackAssetThatDoesNotResolveIsRefused() {
        assertThat(judge(STRANGER, usingAsset(RUN_FILE, RUN, "foundation::asset:notify")))
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.reason().code().value())
                            .isEqualTo(RefusalCode.PACK_REFERENCE_PACK_MISSING.token());
                    assertThat(fault.reason().detail()).contains("outside its depends_on closure");
                });
        assertThat(judge(TOPIC, usingAsset(RUN_FILE, RUN, "foundation::asset:missing")))
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.reason().code().value())
                            .isEqualTo(RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING.token());
                    assertThat(fault.reason().detail()).contains("does not hold `asset:missing`");
                });
        assertThat(judge(TOPIC, usingAsset(RUN_FILE, RUN, "foundation::asset:notes")))
                .singleElement()
                .satisfies(fault -> {
                    assertThat(fault.reason().code().value()).isEqualTo(RefusalCode.PACK_UNREADABLE.token());
                    assertThat(fault.violations()).singleElement().satisfies(violation -> {
                        assertThat(violation.code()).isEqualTo(PackCodes.ARTIFACT_SCHEMA_ERROR.value());
                        assertThat(violation.pointer()).isEqualTo(RUN_FILE);
                        assertThat(violation.detail()).endsWith("declares no executable block");
                    });
                });
    }

    /** A config-schema port that knows one rule: a {@code carrier} string is required where the schema requires it. */
    private static final class EmbeddedSchemasStub implements ConfigSchemas {
        @Override
        public List<String> schemaProblems(ConfigValue schema) {
            return List.of();
        }

        @Override
        public List<String> valueProblems(ConfigValue schema, Optional<ConfigValue> value) {
            boolean required = schema.toParsed() instanceof Map<?, ?> map && map.containsKey("required");
            boolean present = value.map(v -> v.toParsed() instanceof Map<?, ?> m && m.containsKey("carrier"))
                    .orElse(false);
            return required && !present ? List.of("/carrier: required") : List.of();
        }

        @Override
        public Optional<ConfigValue> builtinConfigSchema(BuiltinGuard builtin) {
            return Optional.empty();
        }
    }
}
