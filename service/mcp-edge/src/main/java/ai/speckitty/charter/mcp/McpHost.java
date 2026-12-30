package ai.speckitty.charter.mcp;

import java.util.Set;
import java.util.function.Function;

/**
 * What the endpoint takes from the service that hosts it, so that it names no other adapter.
 *
 * @param basePath the API base path, for example {@code /api/v1}
 * @param version the version the server states to its clients
 * @param readScopes the scopes a {@code GET} of a path requires, from the table the guard uses (ADR-0087)
 */
public record McpHost(String basePath, String version, Function<String, Set<String>> readScopes) {

    /** Takes a base path with or without a slash at its end, as the other users of the setting do. */
    public McpHost {
        while (basePath.endsWith("/")) {
            basePath = basePath.substring(0, basePath.length() - 1);
        }
    }
}
