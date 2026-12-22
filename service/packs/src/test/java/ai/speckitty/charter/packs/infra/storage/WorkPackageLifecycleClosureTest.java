package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.domain.PackCodes;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A mission type's work-package lifecycle binding closes over the pack (ADR-0089 decision 7): the lifecycle it names is
 * one of the pack that closes; each move and {@code add_guards} entry addresses two of its states between which it
 * declares an edge, {@code "*"} and lists expanded; each {@code completes_when} state is one of its states; and every
 * guard entry it writes, on an added guard or a step's transition, names a guard of the pack that closes, its {@code
 * config} fitting the guard's {@code config_schema}. A type that does not close is refused at load and left out, as a
 * lifecycle is. A reference to another pack's lifecycle or guard is not judged here, but at composition.
 */
@DisplayName("A mission type's work-package lifecycle binding closes over the pack (ADR-0089 decision 7)")
class WorkPackageLifecycleClosureTest {

    private static final String FIXTURE = "guard-lifecycle";
    private static final PackIdentifier PACK_ID = new PackIdentifier(FIXTURE);
    private static final String TYPE = "missions/rx/rx.mission-type.yaml";

    /** A type bound to the fixture's work-package lifecycle, with moves, completion, added guards and a guarded step. */
    private static final String BOUND = """
            schema_version: '1.0'
            id: rx
            title: Rx
            description: A mission type.
            work_package_lifecycle:
              lifecycle: work-package
              add_guards:
              - transition:
                  from: in_progress
                  to: blocked
                guard:
                - ref: traceability-ready
                  config:
                    carrier: block-notes.yaml
            steps:
            - id: implement
              title: Implement
              work_package_moves:
              - transition:
                  from: planned
                  to: in_progress
              - transition:
                  from: in_progress
                  to: for_review
            - id: review
              title: Review
              transitions:
              - to: implement
                event: rework
                guard:
                - ref: subtasks-ready
              - to: end
              work_package_moves:
              - transition:
                  from: for_review
                  to: done
              - transition:
                  from: for_review
                  to: canceled
              completes_when:
                work_packages_in:
                - done
                - canceled
            """;

    private final YamlSerializationStrategy strategy = new YamlSerializationStrategy();

    @TempDir
    Path host;

    @Test
    @DisplayName("the bound type closes and loads; a move to canceled closes through the lifecycle's * edge")
    void theBoundTypeLoads() throws IOException {
        Pack loaded = load(pack(BOUND));

        assertThat(loaded.violations()).isEmpty();
        assertThat(ids(loaded)).containsExactly("rx");
    }

    @Test
    @DisplayName("a work_package_lifecycle that names no lifecycle of the pack is refused")
    void anUnheldLifecycleIsRefused() throws IOException {
        assertRefused(
                text -> text.replace("lifecycle: work-package", "lifecycle: publishing"),
                "lifecycle 'publishing', its work_package_lifecycle, which the pack does not hold");
    }

    @Test
    @DisplayName("a type whose lifecycle does not close is refused with it (the cascade)")
    void aTypeWhoseLifecycleDoesNotCloseIsRefused() throws IOException {
        Path pack = pack(BOUND);
        edit(
                pack,
                "lifecycles/work-package.lifecycle.yaml",
                text -> text.replace("  - ref: subtasks-ready\n    blocking: true\n", "  - ref: nowhere\n"));

        Pack loaded = load(pack);

        assertThat(ids(loaded)).isEmpty();
        assertThat(loaded.violations())
                .extracting(violation -> violation.file())
                .contains(TYPE, "lifecycles/work-package.lifecycle.yaml");
    }

    @Test
    @DisplayName("a move between states the lifecycle does not declare is refused")
    void aMoveFromAnUnknownStateIsRefused() throws IOException {
        assertRefused(
                text -> text.replace(
                        "      from: planned\n      to: in_progress", "      from: drafted\n      to: in_progress"),
                "lifecycle 'work-package': step 'implement' declares the move drafted ->"
                        + " in_progress, but 'drafted' is not a state of it");
    }

    @Test
    @DisplayName("a move between two states with no edge between them is refused")
    void aMoveWithNoEdgeIsRefused() throws IOException {
        assertRefused(
                text -> text.replace("      from: for_review\n      to: done", "      from: planned\n      to: done"),
                "lifecycle 'work-package': step 'review' declares the move planned -> done,"
                        + " but it declares no edge from 'planned' to 'done'");
    }

    @Test
    @DisplayName("a completes_when state the lifecycle does not declare is refused")
    void anUnknownCompletionStateIsRefused() throws IOException {
        assertRefused(
                text -> text.replace("    - canceled\n", "    - archived\n"),
                "lifecycle 'work-package': step 'review' completes_when names 'archived',"
                        + " which is not a state of it");
    }

    @Test
    @DisplayName("an add_guards entry on no edge of the lifecycle is refused")
    void anAddedGuardOnNoEdgeIsRefused() throws IOException {
        assertRefused(
                text -> text.replace(
                        "      from: in_progress\n      to: blocked", "      from: done\n      to: blocked"),
                "lifecycle 'work-package': add_guards addresses done -> blocked, but it declares"
                        + " no edge from 'done' to 'blocked'");
    }

    @Test
    @DisplayName("an added guard the pack does not hold, or whose config does not fit, is refused")
    void anAddedGuardThatDoesNotCloseIsRefused() throws IOException {
        assertRefused(
                text -> text.replace("    - ref: traceability-ready\n", "    - ref: absent-guard\n")
                        .replace("      config:\n        carrier: block-notes.yaml\n", ""),
                "guard 'absent-guard' on add_guards in_progress -> blocked, which the pack" + " does not hold");
        Path pack = pack(BOUND.replace("carrier: block-notes.yaml", "carrier: 3"));
        Pack loaded = load(pack);
        assertThat(ids(loaded)).isEmpty();
        assertThat(loaded.violations())
                .singleElement()
                .satisfies(
                        violation -> assertThat(violation.reason())
                                .startsWith(
                                        "guard 'traceability-ready' on add_guards in_progress ->"
                                                + " blocked: the config of guard 'traceability-ready' does not fit its config_schema:"));
    }

    @Test
    @DisplayName("a step transition's guard the pack does not hold is refused")
    void aStepTransitionGuardThatDoesNotCloseIsRefused() throws IOException {
        assertRefused(
                text -> text.replace("    - ref: subtasks-ready\n", "    - ref: absent-guard\n"),
                "guard 'absent-guard' on step 'review' transition to 'implement' on 'rework',"
                        + " which the pack does not hold");
    }

    @Test
    @DisplayName("a reference to another pack's lifecycle or guard is not judged per pack, but at composition")
    void crossPackReferencesAreJudgedAtComposition() throws IOException {
        Pack loaded = load(pack(BOUND.replace("lifecycle: work-package", "lifecycle: foundation::lifecycle:other")
                .replace("    - ref: subtasks-ready\n", "    - ref: foundation::guard:other\n")));

        assertThat(loaded.violations()).isEmpty();
        assertThat(ids(loaded)).containsExactly("rx");
    }

    // ---- helpers ---------------------------------------------------------------------------------------------------

    private void assertRefused(UnaryOperator<String> change, String reason) throws IOException {
        String planted = change.apply(BOUND);
        assertThat(planted).as("the plant changes the type").isNotEqualTo(BOUND);

        Pack loaded = load(pack(planted));

        assertThat(ids(loaded)).as("the type that does not close is left out").isEmpty();
        assertThat(loaded.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.file()).isEqualTo(TYPE);
            assertThat(violation.kind()).isEqualTo(PackCodes.ARTIFACT_SCHEMA_ERROR);
            assertThat(violation.reason()).isEqualTo(reason);
        });
    }

    private Pack load(Path pack) {
        return new DomainRepositoryService(() -> List.of(new PackLocation(FIXTURE, PackLevel.ORG, pack)), strategy)
                .load(PACK_ID);
    }

    private static List<String> ids(Pack pack) {
        return pack.artifacts(ArtifactKind.MISSION_TYPE).stream()
                .map(a -> a.localId())
                .toList();
    }

    private Path pack(String type) throws IOException {
        Path pack = PackFixtures.copyOf(FIXTURE, host.resolve(String.valueOf(System.nanoTime())));
        write(pack.resolve(TYPE), type);
        write(pack.resolve("mission_type.graph.yaml"), """
                schema_version: '1.0'
                generated_at: STATIC
                generated_by: planted
                nodes: []
                edges:
                - source: mission_type:rx
                  target: action:rx/implement
                  relation: requires
                - source: mission_type:rx
                  target: action:rx/review
                  relation: requires
                """);
        return pack;
    }

    private static void edit(Path pack, String file, UnaryOperator<String> change) throws IOException {
        Path path = pack.resolve(file);
        String before = Files.readString(path);
        String after = change.apply(before);
        assertThat(after).as("the edit of %s changes it", file).isNotEqualTo(before);
        Files.writeString(path, after);
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text, StandardCharsets.UTF_8);
    }
}
