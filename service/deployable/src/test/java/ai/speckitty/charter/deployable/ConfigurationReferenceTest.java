package ai.speckitty.charter.deployable;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * The configuration reference ({@code docs/guides/configuration-reference.md}) lists every {@code charter.*} key the
 * service reads, with the type and default the code gives it (#230). The code's side is the Spring configuration
 * metadata on the classpath: what the configuration processor generates from the {@code @ConfigurationProperties}
 * records, merged with {@code META-INF/additional-spring-configuration-metadata.json} for the keys read without one.
 *
 * <p>A record's keys are covered by the record. A key read without one ({@code @Value}, {@code Environment#getProperty})
 * is covered only once it is declared in the additional metadata: a {@code ${charter.<key>}} placeholder in the main
 * sources that is declared nowhere, or that falls back to another default than the declared one, fails {@link
 * #everyPlaceholderIsDeclaredWithItsDefault()}; a {@code getProperty} call is not scanned.
 */
class ConfigurationReferenceTest {

    private static final Path ROOT = repositoryRoot();
    private static final Path PAGE = ROOT.resolve("docs/guides/configuration-reference.md");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{(charter\\.[A-Za-z0-9._-]+)(?::([^}]*))?}");
    private static final int COLUMNS = 7;
    private static final String METADATA = "META-INF/spring-configuration-metadata.json";
    private static final String TABLE_HEADING = "## Service keys";
    private static final String NO_DEFAULT = "—";
    private static final Pattern PACKAGE = Pattern.compile("\\b(?:[a-z][a-z0-9]*\\.)+(?=[A-Z])");
    private static final Pattern CELL_SEPARATOR = Pattern.compile("(?<!\\\\)\\|");

    /** A key as the code declares it. */
    private record Declared(
            String name, String type, @Nullable String defaultValue) {}

    /** A {@code ${charter.<key>:<default>}} placeholder in the main sources. */
    private record Placeholder(String key, @Nullable String defaultValue) {}

    /** A row of the page's table. */
    private record Documented(String key, String type, String defaultValue, boolean secret) {}

    @Test
    void thePageListsEveryKeyTheServiceReadsAndNoOther() {
        Map<String, Declared> declared = declared();
        Map<String, Documented> documented = documented();

        assertThat(declared).as("the metadata on the classpath").isNotEmpty();
        assertThat(declared.keySet())
                .as("keys the service reads that the page leaves out")
                .isSubsetOf(documented.keySet());
        assertThat(documented.keySet())
                .as("keys on the page that the service does not read")
                .isSubsetOf(declared.keySet());
    }

    @Test
    void everyPlaceholderIsDeclaredWithItsDefault() throws IOException {
        Map<String, Declared> declared = declared();
        Path service = ROOT.resolve("service");
        try (Stream<Path> files = Files.walk(service)) {
            List<Placeholder> placeholders = files.filter(file -> isMainSource(service.relativize(file)))
                    .flatMap(file -> PLACEHOLDER
                            .matcher(read(file))
                            .results()
                            .map(match -> new Placeholder(match.group(1), match.group(2))))
                    .distinct()
                    .toList();
            assertThat(placeholders)
                    .as("the charter placeholders in the main sources")
                    .isNotEmpty();
            assertThat(placeholders)
                    .as("placeholders whose key no metadata declares, or declares with another default")
                    .allSatisfy(placeholder -> {
                        assertThat(declared).containsKey(placeholder.key());
                        if (placeholder.defaultValue() != null) {
                            assertThat(placeholder.defaultValue())
                                    .isEqualTo(declared.get(placeholder.key()).defaultValue());
                        }
                    });
        }
    }

    @Test
    void eachRowGivesTheTypeAndDefaultOfTheCode() {
        Map<String, Documented> documented = documented();
        for (Declared key : declared().values()) {
            Documented row = documented.get(key.name());
            assertThat(row).as("the row of %s", key.name()).isNotNull();
            assertThat(row.type()).as("the type of %s", key.name()).isEqualTo(shortType(key.type()));
            assertThat(row.defaultValue())
                    .as("the default of %s", key.name())
                    .isEqualTo(key.defaultValue() == null ? NO_DEFAULT : "`" + key.defaultValue() + "`");
        }
    }

    @Test
    void aSecretHasNoDefault() {
        Map<String, Declared> declared = declared();
        List<Documented> secrets =
                documented().values().stream().filter(Documented::secret).toList();

        assertThat(secrets).as("the secrets the page flags").isNotEmpty();
        for (Documented secret : secrets) {
            assertThat(secret.defaultValue())
                    .as("the default shown for %s", secret.key())
                    .isEqualTo(NO_DEFAULT);
            assertThat(declared.get(secret.key()))
                    .as("the declaration of %s", secret.key())
                    .extracting(Declared::defaultValue)
                    .isNull();
        }
    }

    // --- the code's side ----------------------------------------------------------------------------------------

    private static Map<String, Declared> declared() {
        Map<String, Declared> keys = new LinkedHashMap<>();
        for (URL resource : metadataResources()) {
            for (JsonNode property : readJson(resource).path("properties")) {
                String name = property.path("name").asString();
                if (name.startsWith("charter.")) {
                    Declared key = new Declared(name, property.path("type").asString(), defaultOf(property));
                    Declared other = keys.putIfAbsent(name, key);
                    assertThat(other).as("a second declaration of %s", name).isIn(null, key);
                }
            }
        }
        return keys;
    }

    /** The declared default as the page writes it: a value, or a list's elements joined by commas. */
    private static @Nullable String defaultOf(JsonNode property) {
        JsonNode value = property.path("defaultValue");
        if (value.isArray()) {
            List<String> elements = new ArrayList<>();
            value.forEach(element -> elements.add(element.asString()));
            return String.join(",", elements);
        }
        return value.isValueNode() && !value.isNull() ? value.asString() : null;
    }

    private static List<URL> metadataResources() {
        try {
            return Collections.list(
                    ConfigurationReferenceTest.class.getClassLoader().getResources(METADATA));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static JsonNode readJson(URL resource) {
        try (InputStream in = resource.openStream()) {
            return new ObjectMapper().readTree(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** {@code java.util.List<java.lang.String>} reads {@code List<String>}. */
    private static String shortType(String type) {
        return PACKAGE.matcher(type).replaceAll("");
    }

    // --- the page's side -----------------------------------------------------------------------------------------

    private static Map<String, Documented> documented() {
        Map<String, Documented> rows = new LinkedHashMap<>();
        for (String line : tableLines()) {
            List<String> cells = cells(line);
            assertThat(cells).as("the cells of the row %s", line).hasSize(COLUMNS);
            String key = unquoted(cells.get(0));
            Documented previous = rows.put(
                    key, new Documented(key, unquoted(cells.get(1)), cells.get(2), "yes".equals(cells.get(4))));
            assertThat(previous).as("a second row for %s", key).isNull();
        }
        return rows;
    }

    /** The body rows of the table under {@link #TABLE_HEADING}: after its header and separator, up to its end. */
    private static List<String> tableLines() {
        List<String> lines = read(PAGE).lines().toList();
        int heading = lines.indexOf(TABLE_HEADING);
        assertThat(heading).as("the heading %s on %s", TABLE_HEADING, PAGE).isNotNegative();
        int start = heading + 1;
        while (start < lines.size() && !lines.get(start).startsWith("|")) {
            start++;
        }
        int end = start;
        while (end < lines.size() && lines.get(end).startsWith("|")) {
            end++;
        }
        assertThat(end - start)
                .as("the rows of the table under %s", TABLE_HEADING)
                .isGreaterThan(2);
        return lines.subList(start + 2, end);
    }

    /** The cells of a row, with or without its closing pipe; an escaped {@code \|} stays inside its cell. */
    private static List<String> cells(String line) {
        String inner = line.strip().substring(1);
        if (inner.endsWith("|") && !inner.endsWith("\\|")) {
            inner = inner.substring(0, inner.length() - 1);
        }
        return Arrays.stream(CELL_SEPARATOR.split(inner, -1)).map(String::strip).toList();
    }

    private static String unquoted(String cell) {
        return cell.length() > 1 && cell.startsWith("`") && cell.endsWith("`")
                ? cell.substring(1, cell.length() - 1)
                : cell;
    }

    /**
     * A Java or YAML file under a module's {@code src/main}, given relative to {@code service/}: {@code
     * <module>/src/main/...}. Build output, {@code node_modules} and tests are not read.
     */
    private static boolean isMainSource(Path relative) {
        if (relative.getNameCount() < 4
                || !"src".equals(relative.getName(1).toString())
                || !"main".equals(relative.getName(2).toString())) {
            return false;
        }
        String name = relative.getFileName().toString();
        return name.endsWith(".java") || name.endsWith(".yaml");
    }

    /** The repository root Gradle passes; the test reads the page and the sources from there. */
    private static Path repositoryRoot() {
        String root = System.getProperty("charter.test.repo-root");
        if (root == null || root.isBlank()) {
            throw new IllegalStateException(
                    "charter.test.repo-root is not set: run the test through Gradle (./gradlew :deployable:test),"
                            + " which passes the repository root");
        }
        return Path.of(root);
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
