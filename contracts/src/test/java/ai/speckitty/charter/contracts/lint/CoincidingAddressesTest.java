package ai.speckitty.charter.contracts.lint;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.snakeyaml.engine.v2.api.Load;
import org.snakeyaml.engine.v2.api.LoadSettings;

/**
 * Two operations of one method whose paths can be the same concrete address declare the same 2xx answers (#796,
 * ADR-0100). The path {@code /artifacts/{kind}/{id}} with the kind {@code skill} is the address of
 * {@code /artifacts/skill/{id}}: the service answers it with the literal operation, so a generated client that calls
 * the templated one decodes the answer by the wrong schema unless the two agree.
 */
class CoincidingAddressesTest {

    @Test
    void operationsWhoseAddressesCoincideDeclareTheSameSuccessAnswers() {
        assertThat(faults(Path.of(System.getProperty("charter.contractDir")))).isEmpty();
    }

    @Test
    void aTemplatedReadThatAnswersAnotherSchemaThanTheLiteralReadOfTheSameAddressIsNamed(@TempDir Path contract)
            throws IOException {
        write(contract, "openapi.yaml", """
                paths:
                  /items/{kind}/{id}: {$ref: paths/generic.yaml}
                  /items/skill/{id}: {$ref: paths/skill.yaml}
                  /items/asset/{id}: {$ref: paths/asset.yaml}
                  /items/skill/{id}/meta: {$ref: paths/asset.yaml}
                """);
        write(contract, "paths/generic.yaml", operation("Item"));
        write(contract, "paths/skill.yaml", operation("Skill"));
        write(contract, "paths/asset.yaml", operation("Item"));

        assertThat(faults(contract))
                .containsExactly("get /items/{kind}/{id} and /items/skill/{id} can be one address and declare "
                        + "{200={application/json=schemas/Item.yaml}} and {200={application/json=schemas/Skill.yaml}}");
    }

    private static String operation(String schema) {
        return """
                get:
                  responses:
                    '200': {content: {application/json: {schema: {$ref: ../schemas/%s.yaml}}}}
                    '404': {$ref: ../responses/NotFound.yaml}
                """.formatted(schema);
    }

    private static List<String> faults(Path contract) {
        Map<String, Map<String, Object>> success = new LinkedHashMap<>();
        map(load(contract.resolve("openapi.yaml")).get("paths")).forEach((path, item) -> {
            Path file = contract.resolve(String.valueOf(map(item).get("$ref")));
            for (String method : List.of("get", "put", "post", "delete", "patch")) {
                if (load(file).get(method) instanceof Map<?, ?> operation) {
                    success.put(method + " " + path, successAnswers(contract, file, map(operation)));
                }
            }
        });
        List<String> operations = new ArrayList<>(success.keySet());
        List<String> faults = new ArrayList<>();
        for (int i = 0; i < operations.size(); i++) {
            for (int j = i + 1; j < operations.size(); j++) {
                String one = operations.get(i);
                String other = operations.get(j);
                if (coincide(one, other) && !success.get(one).equals(success.get(other))) {
                    faults.add(one + " and " + other.substring(other.indexOf('/')) + " can be one address and declare "
                            + success.get(one) + " and " + success.get(other));
                }
            }
        }
        return faults;
    }

    /** Whether some address matches both: the same method and, segment by segment, the same literal or a variable. */
    private static boolean coincide(String one, String other) {
        String[] left = one.split("/", -1);
        String[] right = other.split("/", -1);
        if (left.length != right.length) {
            return false;
        }
        for (int i = 0; i < left.length; i++) {
            if (!left[i].equals(right[i]) && !left[i].startsWith("{") && !right[i].startsWith("{")) {
                return false;
            }
        }
        return true;
    }

    /** The schema of each media type of each 2xx answer, a {@code $ref} as its path below the contract. */
    private static Map<String, Object> successAnswers(Path contract, Path file, Map<String, Object> operation) {
        Map<String, Object> answers = new LinkedHashMap<>();
        map(operation.get("responses")).forEach((status, declared) -> {
            if (!status.startsWith("2")) {
                return;
            }
            Path holder = file;
            Map<String, Object> response = map(declared);
            if (response.get("$ref") instanceof String ref) {
                holder = file.resolveSibling(ref).normalize();
                response = load(holder);
            }
            Map<String, Object> schemas = new LinkedHashMap<>();
            Path base = holder;
            if (response.get("content") instanceof Map<?, ?> content) {
                map(content).forEach((type, media) -> {
                    Object schema = map(media).get("schema");
                    schemas.put(
                            type,
                            schema instanceof Map<?, ?> named && named.get("$ref") instanceof String ref
                                    ? contract.relativize(
                                                    base.resolveSibling(ref).normalize())
                                            .toString()
                                    : String.valueOf(schema));
                });
            }
            answers.put(status, schemas);
        });
        return answers;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) {
        return (Map<String, Object>) value;
    }

    private static Map<String, Object> load(Path file) {
        try {
            return map(new Load(LoadSettings.builder().build())
                    .loadFromString(Files.readString(file, StandardCharsets.UTF_8)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(Path contract, String name, String text) throws IOException {
        Path file = contract.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
