package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.snakeyaml.engine.v2.nodes.Tag;

/**
 * What the dump and load schemas resolve each plain scalar as, and the text a dump writes from them, pinned from the
 * resolvers as they were built before #866 made them once-built and shared. A change to a tag here changes which
 * strings the writers quote, so it changes the bytes of every pack file and graph shard the service writes.
 */
@DisplayName("The dump schema resolves and quotes every scalar as before, from any thread")
class YamlDumpSchemaResolutionTest {

    private static final Tag TIMESTAMP = new Tag(Tag.PREFIX + "timestamp");
    private static final Tag MERGE = new Tag(Tag.PREFIX + "merge");
    private static final Tag VALUE = new Tag(Tag.PREFIX + "value");

    static Stream<Arguments> plainScalars() {
        return Stream.of(
                // null: the JSON forms plus core's ~, Null and NULL
                Arguments.of("null", Tag.NULL),
                Arguments.of("~", Tag.NULL),
                Arguments.of("Null", Tag.NULL),
                Arguments.of("NULL", Tag.NULL),
                Arguments.of("", Tag.NULL),
                // booleans: JSON and YAML 1.1
                Arguments.of("true", Tag.BOOL),
                Arguments.of("False", Tag.BOOL),
                Arguments.of("yes", Tag.BOOL),
                Arguments.of("No", Tag.BOOL),
                Arguments.of("ON", Tag.BOOL),
                Arguments.of("off", Tag.BOOL),
                Arguments.of("y", Tag.BOOL),
                Arguments.of("N", Tag.BOOL),
                Arguments.of("TRUE", Tag.BOOL),
                Arguments.of("Yes", Tag.BOOL),
                Arguments.of("Y", Tag.BOOL),
                // integers: JSON and YAML 1.1
                Arguments.of("42", Tag.INT),
                Arguments.of("-7", Tag.INT),
                Arguments.of("+1", Tag.INT),
                Arguments.of("017", Tag.INT),
                Arguments.of("0b1010", Tag.INT),
                Arguments.of("0xFF", Tag.INT),
                Arguments.of("1_000", Tag.INT),
                Arguments.of("1:30", Tag.INT),
                // floats: JSON and YAML 1.1
                Arguments.of("1.5", Tag.FLOAT),
                Arguments.of("1e3", Tag.FLOAT),
                Arguments.of(".5", Tag.FLOAT),
                Arguments.of("+.5", Tag.FLOAT),
                Arguments.of("1:30.5", Tag.FLOAT),
                Arguments.of(".inf", Tag.FLOAT),
                Arguments.of("-.Inf", Tag.FLOAT),
                Arguments.of(".NaN", Tag.FLOAT),
                // timestamps, merge and value
                Arguments.of("2026-07-29", TIMESTAMP),
                Arguments.of("2026-7-9 10:20:30.5 +01:00", TIMESTAMP),
                Arguments.of("2026-07-29T10:20:30Z", TIMESTAMP),
                Arguments.of("<<", MERGE),
                Arguments.of("=", VALUE),
                // strings
                Arguments.of("abc", Tag.STR),
                Arguments.of("nil", Tag.STR),
                Arguments.of("yess", Tag.STR),
                Arguments.of("1.2.3", Tag.STR),
                Arguments.of("2026-07", Tag.STR),
                Arguments.of("1:60", Tag.STR),
                Arguments.of("<<<", Tag.STR),
                Arguments.of("==", Tag.STR));
    }

    @ParameterizedTest(name = "plain \"{0}\" resolves as {1}")
    @MethodSource("plainScalars")
    @DisplayName("the dump schema resolves each plain scalar as before")
    void aPlainScalarResolvesAsBefore(String scalar, Tag expected) {
        assertThat(Yaml.dumpSchema().getScalarResolver().resolve(scalar, Boolean.TRUE))
                .isEqualTo(expected);
    }

    @ParameterizedTest(name = "non-plain \"{0}\" resolves as a string")
    @MethodSource("plainScalars")
    @DisplayName("the dump schema resolves every non-plain scalar as a string")
    void aNonPlainScalarResolvesAsAString(String scalar, Tag ignored) {
        assertThat(Yaml.dumpSchema().getScalarResolver().resolve(scalar, Boolean.FALSE))
                .isEqualTo(Tag.STR);
    }

    static Stream<Arguments> loadedScalars() {
        return Stream.of(
                Arguments.of("~", Tag.NULL),
                Arguments.of("NULL", Tag.NULL),
                Arguments.of("null", Tag.NULL),
                Arguments.of("true", Tag.BOOL),
                Arguments.of("42", Tag.INT),
                Arguments.of("1.5", Tag.FLOAT),
                // YAML 1.1 forms the loading schema does not read as another type
                Arguments.of("yes", Tag.STR),
                Arguments.of("017", Tag.STR),
                Arguments.of("0xFF", Tag.STR),
                Arguments.of("2026-07-29", Tag.STR),
                Arguments.of("<<", Tag.STR));
    }

    @ParameterizedTest(name = "loaded \"{0}\" resolves as {1}")
    @MethodSource("loadedScalars")
    @DisplayName("the load schema resolves each plain scalar as before, untouched by the dump forms")
    void aLoadedScalarResolvesAsBefore(String scalar, Tag expected) {
        assertThat(Yaml.schema().getScalarResolver().resolve(scalar, Boolean.TRUE))
                .isEqualTo(expected);
    }

    private static final String EXPECTED_DUMP = """
            plain: abc
            sentence: a plain sentence, with a comma
            'null': '~'
            word-null: 'Null'
            'yes': 'yes'
            'no': 'NO'
            octal: '017'
            hex: '0xFF'
            underscored: '1_000'
            sexagesimal: '1:30'
            float: '1.5'
            infinity: '.inf'
            date: '2026-07-29'
            merge: '<<'
            value: '='
            version: 1.2.3
            month: 2026-07
            int: 42
            bool: true
            decimal: 0.10
            absent: null
            list:
            - 'on'
            - 'off'
            - plain
            """;

    private static String dump() {
        return new YamlDumpEmitter()
                .scalar("plain", "abc")
                .scalar("sentence", "a plain sentence, with a comma")
                .scalar("null", "~")
                .scalar("word-null", "Null")
                .scalar("yes", "yes")
                .scalar("no", "NO")
                .scalar("octal", "017")
                .scalar("hex", "0xFF")
                .scalar("underscored", "1_000")
                .scalar("sexagesimal", "1:30")
                .scalar("float", "1.5")
                .scalar("infinity", ".inf")
                .scalar("date", "2026-07-29")
                .scalar("merge", "<<")
                .scalar("value", "=")
                .scalar("version", "1.2.3")
                .scalar("month", "2026-07")
                .present("int", 42)
                .present("bool", true)
                .present("decimal", new BigDecimal("0.10"))
                .present("absent", null)
                .strings("list", List.of("on", "off", "plain"))
                .dump();
    }

    @Test
    @DisplayName("a dump quotes exactly the strings another reader would read as another type, as before")
    void aDumpWritesTheSameText() {
        assertThat(dump()).isEqualTo(EXPECTED_DUMP);
    }

    @Test
    @DisplayName("dumps on several threads at once each write the same text")
    void concurrentDumpsWriteTheSameText() throws Exception {
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Callable<List<String>>> tasks = new ArrayList<>();
            for (int t = 0; t < threads; t++) {
                tasks.add(() -> {
                    List<String> texts = new ArrayList<>();
                    for (int i = 0; i < 200; i++) {
                        texts.add(dump());
                    }
                    return texts;
                });
            }
            for (Future<List<String>> result : pool.invokeAll(tasks)) {
                assertThat(result.get()).containsOnly(EXPECTED_DUMP);
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
