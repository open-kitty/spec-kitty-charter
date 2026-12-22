package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.validation.Reason;
import ai.speckitty.charter.missions.domain.MissionStep;
import ai.speckitty.charter.missions.domain.MissionType;
import ai.speckitty.charter.missions.domain.StateEdge;
import ai.speckitty.charter.missions.domain.StepTransition;
import ai.speckitty.charter.missions.domain.WorkPackageLifecycle;
import ai.speckitty.charter.packs.domain.PackCodes;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import ai.speckitty.charter.packs.domain.PackContents.SchemaViolation;
import ai.speckitty.charter.packs.domain.PackRoot;
import ai.speckitty.charter.packs.domain.StepEnhancement;
import ai.speckitty.charter.packvalidation.PackCheck;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A mission type's {@code work_package_lifecycle}, and its steps' {@code transitions}, {@code work_package_moves} and
 * {@code completes_when} (ADR-0089 decisions 1 to 7; ADR-0050 decisions 8 to 11), through the YAML format, the binding
 * and validate mode: read, held in the domain, written back as written, and the rules the schema cannot state reported
 * at their pointers. A step enhancement's {@code add_lifecycle_guards} round-trips the same way (decision 6).
 */
@DisplayName(
        "A mission type's work-package lifecycle and step progression round-trip and refuse at a pointer (ADR-0089)")
class WorkPackageLifecycleStorageTest {

    private static final PackIdentifier PACK = new PackIdentifier("qa");
    private static final String TYPE = "missions/rx/rx.mission-type.yaml";
    private static final String ENHANCEMENT = "missions/rx/enhancements/gate.step-enhancement.yaml";

    /** The canonical shape, block style and key order as the writer writes it. */
    private static final String DECLARED = """
            schema_version: '1.0'
            id: rx
            title: Rx
            description: A mission type.
            work_package_lifecycle:
              lifecycle: foundation::lifecycle:work-package
              add_guards:
              - transition:
                  from: for_review
                  to: done
                guard:
                - ref: foundation::guard:review-approved
                  config:
                    reviewers: 2
                  blocking: false
            steps:
            - id: a
              title: A
              transitions:
              - to: b
              - to: a
                event: again
                guard:
                - ref: foundation::guard:evidence-cited
            - id: b
              title: B
              work_package_moves:
              - transition:
                  from: planned
                  to: in_progress
              - transition:
                  from: in_progress
                  to: for_review
              completes_when:
                work_packages_in:
                - done
                - canceled
            on_demand_steps:
            - id: c
              title: C
              work_package_moves:
              - transition:
                  from: in_progress
                  to: blocked
            """;

    /** A step that declares nothing about progression, in a type without the field. */
    private static final String UNDECLARED = """
            schema_version: '1.0'
            id: rx
            title: Rx
            description: A mission type.
            steps:
            - id: a
              title: A
            - id: b
              title: B
            """;

    private final YamlSerializationStrategy strategy = new YamlSerializationStrategy();

    // ---- read, domain, write ---------------------------------------------------------------------------------------

    @Test
    @DisplayName("the declaration reads into the domain and writes back byte for byte")
    void theDeclarationRoundTripsByteForByte() {
        MissionType type = MissionTypeBinding.INSTANCE.toEntity(PACK, read(DECLARED));

        WorkPackageLifecycle lifecycle = type.workPackageLifecycle().orElseThrow();
        assertThat(lifecycle.lifecycle().pack()).contains("foundation");
        assertThat(lifecycle.lifecycle().id()).isEqualTo("work-package");
        assertThat(lifecycle.addGuards()).singleElement().satisfies(added -> {
            assertThat(added.transition()).isEqualTo(new StateEdge("for_review", "done"));
            assertThat(added.guards()).singleElement().satisfies(entry -> {
                assertThat(entry.ref().spelling()).isEqualTo("foundation::guard:review-approved");
                assertThat(entry.blocks()).isFalse();
                assertThat(entry.config()).isPresent();
            });
        });
        MissionStep a = type.step("a").orElseThrow();
        assertThat(a.progression().transitions())
                .extracting(
                        StepTransition::to,
                        StepTransition::effectiveEvent,
                        t -> t.guards().size())
                .containsExactly(tuple("b", StepTransition.NEXT, 0), tuple("a", "again", 1));
        MissionStep b = type.step("b").orElseThrow();
        assertThat(b.progression().transitions())
                .as("b declares none: it goes to end")
                .isEmpty();
        assertThat(b.progression().workPackageMoves())
                .containsExactly(new StateEdge("planned", "in_progress"), new StateEdge("in_progress", "for_review"));
        assertThat(b.progression().completesWhen()).containsExactly("done", "canceled");
        assertThat(type.step("c").orElseThrow().progression().workPackageMoves())
                .as("an on-demand step may declare the moves it performs")
                .containsExactly(new StateEdge("in_progress", "blocked"));

        assertThat(throughTheDomain(read(DECLARED))).isEqualTo(DECLARED);
    }

    @Test
    @DisplayName("a type without the field has no work-package lifecycle, never a default, and writes no key")
    void absentStaysAbsent() {
        MissionTypeDso dso = read(UNDECLARED);

        assertThat(dso.workPackageLifecycle()).isEmpty();
        MissionType type = MissionTypeBinding.INSTANCE.toEntity(PACK, dso);
        assertThat(type.workPackageLifecycle()).isEmpty();
        assertThat(type.steps())
                .allSatisfy(step -> assertThat(step.progression().isEmpty()).isTrue());
        assertThat(throughTheDomain(dso))
                .isEqualTo(UNDECLARED)
                .doesNotContain("work_package_lifecycle", "transitions", "work_package_moves", "completes_when");
    }

    @Test
    @DisplayName("work_package_lifecycle is written after path_conventions and before expected_output_artifacts;"
            + " a step's progression after its substeps")
    void theKeysAreWrittenInSchemaOrder() {
        String full = DECLARED.replace("work_package_lifecycle:", """
                path_conventions:
                  workspace: kitty-specs
                work_package_lifecycle:""").replace("steps:\n- id: a", """
                expected_output_artifacts:
                - artifact_key: output.x
                  artifact_class: output
                  path_pattern: x.md
                steps:
                - id: a""");
        Map<String, Object> written = map(Yaml.load(throughTheDomain(read(full))));

        assertThat(written.keySet())
                .containsExactly(
                        "schema_version",
                        "id",
                        "title",
                        "description",
                        "path_conventions",
                        "work_package_lifecycle",
                        "expected_output_artifacts",
                        "steps",
                        "on_demand_steps");
    }

    // ---- the rules the schema cannot state -------------------------------------------------------------------------

    @Test
    @DisplayName("the canonical declaration breaks no rule")
    void theDeclarationBreaksNoRule() {
        assertThat(rules(DECLARED)).isEmpty();
        assertThat(rules(UNDECLARED)).isEmpty();
    }

    @Test
    @DisplayName("an on-demand step's transitions are refused by the schema as an unknown key (ADR-0050 decision 11)")
    void anOnDemandStepDeclaresNoTransitions(@TempDir Path host) throws IOException {
        String planted = DECLARED.replace("""
                - id: c
                  title: C
                """, """
                - id: c
                  title: C
                  transitions:
                  - to: a
                """);

        assertThat(validate(pack(host, planted))).singleElement().satisfies(finding -> {
            assertThat(finding.code()).isEqualTo(PackCodes.ARTIFACT_SCHEMA_ERROR);
            assertThat(finding.location().pointer()).isEqualTo("/on_demand_steps/0");
            assertThat(finding.detail()).contains("unknown key 'transitions'");
        });
    }

    @Test
    @DisplayName("a transition to no step and not end is refused at its to; end and an on-demand step are accepted")
    void aTransitionGoesToAStepOrEnd() {
        assertThat(rules(DECLARED.replace("  - to: b\n", "  - to: nowhere\n")))
                .singleElement()
                .satisfies(violation -> {
                    assertThat(violation.pointer()).containsExactly("steps", "0", "transitions", "0", "to");
                    assertThat(reason(violation)).contains("'nowhere', which is no step of the type and not end");
                });
        assertThat(rules(DECLARED.replace("  - to: b\n", "  - to: end\n"))).isEmpty();
        assertThat(rules(DECLARED.replace("  - to: b\n", "  - to: c\n")))
                .as("a transition into an on-demand step is not refused: no decision refuses it")
                .isEmpty();
    }

    @Test
    @DisplayName("two transitions of one step on one event are not refused: a guard-selected branch (decision 10)")
    void twoTransitionsOnOneEventAreABranch() {
        assertThat(rules(DECLARED.replace("    event: again\n", ""))).isEmpty();
    }

    @Test
    @DisplayName("moves or completes_when in a type with no work_package_lifecycle are refused (ADR-0089 decision 7)")
    void movesNeedALifecycle() {
        String noLifecycle = DECLARED.replaceAll("(?s)work_package_lifecycle:.*?steps:", "steps:");

        assertThat(rules(noLifecycle))
                .extracting(SchemaViolation::pointer)
                .containsExactly(
                        List.of("steps", "1", "work_package_moves"),
                        List.of("on_demand_steps", "0", "work_package_moves"));
        String onlyCompletion = noLifecycle
                .replaceAll(
                        "(?s)  work_package_moves:\n  - transition:\n      from: planned.*?  completes_when:",
                        "  completes_when:")
                .replaceAll(
                        "(?s)  work_package_moves:\n  - transition:\n      from: in_progress\n      to: blocked\n", "");
        assertThat(rules(onlyCompletion)).singleElement().satisfies(violation -> {
            assertThat(violation.pointer()).containsExactly("steps", "1", "completes_when");
            assertThat(reason(violation)).contains("declares completes_when, but the mission type has no");
        });
    }

    @Test
    @DisplayName("a move a step declares twice is refused at the repeat (ADR-0089 decision 7)")
    void aMoveStandsOnce() {
        String twice = DECLARED.replace("""
                  - transition:
                      from: in_progress
                      to: for_review
                """, """
                  - transition:
                      from: in_progress
                      to: for_review
                  - transition:
                      from: planned
                      to: in_progress
                """);

        assertThat(rules(twice)).singleElement().satisfies(violation -> {
            assertThat(violation.pointer()).containsExactly("steps", "1", "work_package_moves", "2");
            assertThat(reason(violation)).contains("declares the move planned -> in_progress twice");
        });
    }

    @Test
    @DisplayName("a guard an added-guards entry names twice for one edge is refused; on two edges it is not")
    void aGuardStandsOncePerSourceAndEdge() {
        String again = DECLARED.replace("""
                      blocking: false
                steps:""", """
                      blocking: false
                  - transition:
                      from: for_review
                      to: done
                    guard:
                    - ref: foundation::guard:review-approved
                steps:""");
        assertThat(rules(again)).singleElement().satisfies(violation -> {
            assertThat(violation.pointer()).containsExactly("work_package_lifecycle", "add_guards", "1", "guard");
            assertThat(reason(violation))
                    .contains("names guard 'foundation::guard:review-approved' twice for the edges for_review -> done");
        });
        assertThat(rules(again.replace(
                        "      to: done\n    guard:\n    - ref: foundation::guard:review-approved\nsteps:",
                        "      to: canceled\n    guard:\n    - ref: foundation::guard:review-approved\nsteps:")))
                .isEmpty();
    }

    @Test
    @DisplayName("validate mode refuses end as a step id by the schema, and a rule's fault at its pointer")
    void validateModeRefuses(@TempDir Path host) throws IOException {
        assertThat(validate(pack(host.resolve("control"), DECLARED))).isEmpty();

        assertThat(validate(pack(
                        host.resolve("end"),
                        DECLARED.replace("- id: b\n", "- id: end\n").replace("  - to: b\n", "  - to: end\n"))))
                .anySatisfy(finding -> {
                    assertThat(finding.code()).isEqualTo(PackCodes.ARTIFACT_SCHEMA_ERROR);
                    assertThat(finding.location().pointer()).isEqualTo("/steps/1/id");
                });
        assertThat(validate(pack(host.resolve("to"), DECLARED.replace("  - to: b\n", "  - to: nowhere\n"))))
                .singleElement()
                .satisfies(finding -> {
                    assertThat(finding.code()).isEqualTo(PackCodes.ARTIFACT_SCHEMA_ERROR);
                    assertThat(finding.location().pointer()).isEqualTo("/steps/0/transitions/0/to");
                });
    }

    // ---- the step enhancement --------------------------------------------------------------------------------------

    @Test
    @DisplayName("an enhancement's add_lifecycle_guards round-trips as written, with or without prompt fragments")
    void anEnhancementAddsLifecycleGuards() {
        String enhancement = """
                schema_version: '1.0'
                id: gate
                add_lifecycle_guards:
                - transition:
                    from: in_progress
                    to: for_review
                  guard:
                  - ref: org::guard:static-analysis
                """;
        StepEnhancementDso dso = readEnhancement(enhancement);

        assertThat(dso.promptFragments()).isEmpty();
        assertThat(dso.addLifecycleGuards()).singleElement().satisfies(added -> {
            assertThat(added.from()).isEqualTo("in_progress");
            assertThat(added.guard())
                    .extracting(LifecycleDso.GuardEntry::ref)
                    .containsExactly("org::guard:static-analysis");
        });
        StepEnhancement entity = StepEnhancementBinding.INSTANCE.toEntity(PACK, dso);
        assertThat(entity.addLifecycleGuards())
                .singleElement()
                .satisfies(added -> assertThat(added.to()).isEqualTo("for_review"));
        assertThat(strategy.write(StepEnhancementBinding.INSTANCE, StepEnhancementBinding.INSTANCE.toDso(entity)))
                .isEqualTo(enhancement);
    }

    // ---- helpers ---------------------------------------------------------------------------------------------------

    private List<SchemaViolation> rules(String text) {
        return MissionTypeYaml.INSTANCE.rules(map(Yaml.load(text)), TYPE);
    }

    private static String reason(SchemaViolation violation) {
        return violation.args().get(Wording.REASON);
    }

    private MissionTypeDso read(String text) {
        FileRead<MissionTypeDso> read = strategy.read(MissionTypeBinding.INSTANCE, text, TYPE);
        assertThat(read).as("the file reads").isInstanceOf(FileRead.Read.class);
        return ((FileRead.Read<MissionTypeDso>) read).value();
    }

    private StepEnhancementDso readEnhancement(String text) {
        FileRead<StepEnhancementDso> read = strategy.read(StepEnhancementBinding.INSTANCE, text, ENHANCEMENT);
        assertThat(read).as("the file reads").isInstanceOf(FileRead.Read.class);
        return ((FileRead.Read<StepEnhancementDso>) read).value();
    }

    private String throughTheDomain(MissionTypeDso dso) {
        MissionTypeBinding binding = MissionTypeBinding.INSTANCE;
        return strategy.write(binding, binding.toDso(binding.toEntity(PACK, dso)));
    }

    @SuppressWarnings("unchecked") // a YAML mapping read back from text
    private static Map<String, Object> map(Object value) {
        assertThat(value).isInstanceOf(Map.class);
        return (Map<String, Object>) value;
    }

    private static List<Reason> validate(Path pack) {
        return new PackCheck(new FileSystemPackInspector())
                .validate(new PackRoot("qa", Optional.of(PackLevel.ORG), pack.toString()))
                .findings();
    }

    /**
     * A pack {@code qa} holding the mission type {@code rx} with its steps linked from it. The lifecycle it names is in
     * another pack and the guards are not held: those references are judged by the closure and the compose (WP02,
     * WP03), not by these per-file rules, and validate mode of one pack does not resolve them.
     */
    private static Path pack(Path root, String type) throws IOException {
        write(root.resolve("pack.yaml"), """
                schema_version: "2.0"
                pack_id: 01ARWG13C000000000000000FG
                pack_version: 1.0.0
                name: qa
                pack_level: org
                """);
        write(root.resolve("drg/fragment.yaml"), "nodes: []\nedges: []\n");
        StringBuilder edges = new StringBuilder();
        for (String step : List.of("a", "b", "c", "end")) {
            if (type.contains("- id: " + step + "\n")) {
                edges.append("- source: mission_type:rx\n  target: action:rx/")
                        .append(step)
                        .append("\n  relation: requires\n");
            }
        }
        write(root.resolve("mission_type.graph.yaml"), """
                schema_version: '1.0'
                generated_at: STATIC
                generated_by: planted
                nodes: []
                edges:
                """ + edges);
        write(root.resolve(TYPE), type);
        return root;
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }
}
