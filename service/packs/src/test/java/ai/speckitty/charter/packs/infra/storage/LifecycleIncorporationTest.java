package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.missions.domain.Incorporation;
import ai.speckitty.charter.missions.domain.Lifecycle;
import ai.speckitty.charter.missions.domain.LifecycleState;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * A state's {@code incorporation} (ADR-0099): the authored declaration that the contribution of a work package standing
 * there is not to be incorporated. It is independent of {@code terminal} and {@code outcome}, and it round-trips as
 * written.
 */
@DisplayName("A lifecycle state may declare that its contribution is not to be incorporated (ADR-0099)")
class LifecycleIncorporationTest {

    private static final PackIdentifier PACK = new PackIdentifier("qa");
    private static final String FILE = "lifecycles/work.lifecycle.yaml";

    /** Two landing destinations, a landing-free ending that declares nothing, and a pause that excludes. */
    private static final String DECLARED = """
            schema_version: '1.0'
            id: work
            title: Work
            initial: doing
            states:
            - id: doing
              title: Doing
            - id: on_hold
              title: On hold
              incorporation: excluded
            - id: shipped
              title: Shipped
              terminal: true
            - id: shipped_dark
              title: Shipped, switched off
              terminal: true
            - id: superseded
              title: Superseded
              terminal: true
              outcome: replaced
              incorporation: excluded
            - id: noted
              title: Noted
              terminal: true
            transitions:
            - from: doing
              to: on_hold
              event: hold
            - from: on_hold
              to: doing
              event: resume
            - from: doing
              to: shipped
              event: ship
              on_transition:
              - executor_action: land
            - from: doing
              to: shipped_dark
              event: ship-dark
              on_transition:
              - executor_action: land
            - from: doing
              to: superseded
              event: supersede
            - from: doing
              to: noted
              event: note
            """;

    private final YamlSerializationStrategy strategy = new YamlSerializationStrategy();

    @Test
    @DisplayName("any state may declare it, whether or not the state ends the work, and it writes back as written")
    void theDeclarationRoundTrips() {
        FileRead<LifecycleDso> read = strategy.read(LifecycleBinding.INSTANCE, DECLARED, FILE);
        assertThat(read).isInstanceOf(FileRead.Read.class);
        Lifecycle lifecycle = LifecycleBinding.INSTANCE.toEntity(PACK, ((FileRead.Read<LifecycleDso>) read).value());

        assertThat(lifecycle.states())
                .extracting(LifecycleState::id, LifecycleState::isTerminal, LifecycleState::incorporation)
                .containsExactly(
                        Tuple.tuple("doing", false, Optional.empty()),
                        Tuple.tuple("on_hold", false, Optional.of(Incorporation.EXCLUDED)),
                        Tuple.tuple("shipped", true, Optional.empty()),
                        Tuple.tuple("shipped_dark", true, Optional.empty()),
                        Tuple.tuple("superseded", true, Optional.of(Incorporation.EXCLUDED)),
                        Tuple.tuple("noted", true, Optional.empty()));
        assertThat(strategy.write(LifecycleBinding.INSTANCE, LifecycleBinding.INSTANCE.toDso(lifecycle)))
                .isEqualTo(DECLARED);
        assertThat(LifecycleYaml.INSTANCE.rules(map(Yaml.load(DECLARED)), FILE)).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("landings")
    @DisplayName("a transition that lands neither enters nor leaves a state that excludes incorporation")
    void aLandingAtAnExcludedStateIsRefused(String label, String from, String to, String state, String index) {
        String planted = DECLARED.replace(
                        "  title: Shipped, switched off\n  terminal: true\n",
                        "  title: Shipped, switched off\n  terminal: true\n"
                                + (to.equals("shipped_dark") ? "  incorporation: excluded\n" : ""))
                + "- from: " + from + "\n  to: " + to
                + "\n  event: late\n  on_transition:\n  - executor_action: land\n";

        assertThat(LifecycleYaml.INSTANCE.rules(map(Yaml.load(planted)), FILE))
                .as(label)
                .singleElement()
                .satisfies(violation -> {
                    assertThat(violation.pointer()).containsExactly("states", index, "incorporation");
                    assertThat(violation.args().get(Wording.REASON))
                            .isEqualTo("state '" + state + "' excludes incorporation, but a transition from or to it"
                                    + " carries the executor action land (ADR-0099 decision 4)");
                });
    }

    static Stream<Arguments> landings() {
        return Stream.of(
                Arguments.of("into it", "doing", "shipped_dark", "shipped_dark", "3"),
                Arguments.of("out of it", "on_hold", "shipped", "on_hold", "1"),
                Arguments.of("out of it, in a list", "[doing, on_hold]", "shipped", "on_hold", "1"),
                Arguments.of("out of it, by '*'", "'*'", "shipped", "on_hold", "1"));
    }

    @Test
    @DisplayName("a word outside the closed list is refused by the schema")
    void anUnknownWordIsRefused() {
        FileRead<LifecycleDso> read = strategy.read(
                LifecycleBinding.INSTANCE,
                DECLARED.replaceFirst("incorporation: excluded", "incorporation: allowed"),
                FILE);

        assertThat(read).isNotInstanceOf(FileRead.Read.class);
    }

    @SuppressWarnings("unchecked") // a YAML mapping read back from text
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }
}
