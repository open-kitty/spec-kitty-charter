package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.missions.domain.Lifecycle;
import ai.speckitty.charter.missions.domain.LifecycleState;
import ai.speckitty.charter.packs.domain.PackContents.FileRead;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * A terminal state's {@code outcome} (ADR-0089 decision 12, as answered by the Architect's ruling of 22 December
 * 2026): optional, author-defined, no universal vocabulary; only a terminal state declares one; it round-trips as
 * written.
 */
@DisplayName("A terminal state may declare an author-defined outcome (ADR-0089 decision 12)")
class LifecycleOutcomeTest {

    private static final PackIdentifier PACK = new PackIdentifier("qa");
    private static final String FILE = "lifecycles/inquiry.lifecycle.yaml";

    private static final String DECLARED = """
            schema_version: '1.0'
            id: inquiry
            title: Line of inquiry
            initial: investigating
            states:
            - id: investigating
              title: Investigating
            - id: accepted
              title: Accepted
              terminal: true
              outcome: finding-held
            - id: rejected
              title: Rejected
              terminal: true
              outcome: finding-refuted
            - id: dropped
              title: Dropped
              terminal: true
            transitions:
            - from: investigating
              to: accepted
              event: sufficient
            - from: investigating
              to: rejected
              event: refuted
            - from: investigating
              to: dropped
              event: drop
            """;

    private final YamlSerializationStrategy strategy = new YamlSerializationStrategy();

    @Test
    @DisplayName(
            "outcomes read into the domain, a terminal state without one stays without, and all write back as written")
    void outcomesRoundTrip() {
        Lifecycle lifecycle = LifecycleBinding.INSTANCE.toEntity(PACK, read(DECLARED));

        assertThat(lifecycle.states())
                .extracting(LifecycleState::id, LifecycleState::outcome)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("investigating", Optional.empty()),
                        org.assertj.core.groups.Tuple.tuple("accepted", Optional.of("finding-held")),
                        org.assertj.core.groups.Tuple.tuple("rejected", Optional.of("finding-refuted")),
                        org.assertj.core.groups.Tuple.tuple("dropped", Optional.empty()));
        assertThat(strategy.write(LifecycleBinding.INSTANCE, LifecycleBinding.INSTANCE.toDso(lifecycle)))
                .isEqualTo(DECLARED);
    }

    @Test
    @DisplayName("an outcome on a state that is not terminal is refused at its pointer; the control breaks no rule")
    void onlyATerminalStateDeclaresAnOutcome() {
        String planted = DECLARED.replace("""
                - id: investigating
                  title: Investigating
                """, """
                - id: investigating
                  title: Investigating
                  outcome: ongoing
                """);

        assertThat(LifecycleYaml.INSTANCE.rules(map(Yaml.load(planted)), FILE))
                .singleElement()
                .satisfies(violation -> {
                    assertThat(violation.pointer()).containsExactly("states", "0", "outcome");
                    assertThat(violation.args().get(Wording.REASON))
                            .isEqualTo("state 'investigating' declares an outcome, but only a terminal state does"
                                    + " (ADR-0089 decision 12)");
                });
        assertThat(LifecycleYaml.INSTANCE.rules(map(Yaml.load(DECLARED)), FILE)).isEmpty();
        assertThatThrownBy(() -> new LifecycleState(
                        "s", "S", Optional.empty(), Optional.empty(), Optional.of("x"), Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("an outcome spelled as a YAML 1.1 word or outside the token grammar is refused by the schema")
    void theOutcomeSpellingIsChecked() {
        for (String bad : new String[] {"'yes'", "Finding", "a b"}) {
            FileRead<LifecycleDso> read = strategy.read(
                    LifecycleBinding.INSTANCE, DECLARED.replace("outcome: finding-held", "outcome: " + bad), FILE);
            assertThat(read).as(bad).isNotInstanceOf(FileRead.Read.class);
        }
    }

    private LifecycleDso read(String text) {
        FileRead<LifecycleDso> read = strategy.read(LifecycleBinding.INSTANCE, text, FILE);
        assertThat(read).as("the file reads").isInstanceOf(FileRead.Read.class);
        return ((FileRead.Read<LifecycleDso>) read).value();
    }

    @SuppressWarnings("unchecked") // a YAML mapping read back from text
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }
}
