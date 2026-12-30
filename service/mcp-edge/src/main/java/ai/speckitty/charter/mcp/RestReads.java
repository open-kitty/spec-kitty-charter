package ai.speckitty.charter.mcp;

import ai.speckitty.charter.web.ScopeRefusals;
import jakarta.servlet.Servlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Asks a REST read of this service inside the process, for the request being served. The read runs as it does over HTTP,
 * from its parameters to its refusals, and nothing goes over the network.
 *
 * <p>The guard has judged the caller's token at the endpoint, but not for the read, whose path it never saw. So the scope
 * of the read is judged here, from the same table and before the read runs.
 */
public class RestReads {

    /**
     * What a read answered.
     *
     * @param status the HTTP status
     * @param body the JSON body; a {@code Problem} for a refusal
     */
    public record Answer(int status, JsonNode body) {

        /**
         * Whether the read answered what was asked.
         *
         * @return true for a {@code 200}
         */
        public boolean ok() {
            return status == HttpServletResponse.SC_OK;
        }
    }

    private final Supplier<? extends Servlet> dispatcher;
    private final McpHost host;
    private final ObjectMapper mapper;

    /**
     * Reads through a dispatcher.
     *
     * @param dispatcher the servlet that routes the REST reads, resolved when a read is first asked
     * @param host the scopes a read requires
     * @param mapper the application's JSON mapper
     */
    public RestReads(Supplier<? extends Servlet> dispatcher, McpHost host, ObjectMapper mapper) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
        this.host = Objects.requireNonNull(host, "host");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    /**
     * Asks one read.
     *
     * @param path the path with the base path, each segment percent-encoded
     * @param query the query parameters, not encoded
     * @return the answer; a {@code 403 scope_missing} when the caller's token lacks a scope of the read
     */
    public Answer get(String path, Map<String, List<String>> query) {
        ServletRequestAttributes current = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
        List<String> missing = host.readScopes().apply(path).stream()
                .filter(scope -> !ScopeRefusals.holds(current, scope))
                .sorted()
                .toList();
        if (!missing.isEmpty()) {
            return new Answer(
                    HttpServletResponse.SC_FORBIDDEN,
                    mapper.valueToTree(ScopeRefusals.problem(String.join(" ", missing))));
        }
        ReadResponse response = new ReadResponse(Objects.requireNonNull(current.getResponse(), "response"));
        try {
            dispatcher.get().service(new ReadRequest(current.getRequest(), path, query), response);
        } catch (ServletException | IOException failed) {
            throw new IllegalStateException("The read " + path + " failed.", failed);
        }
        return new Answer(response.getStatus(), mapper.readTree(response.body()));
    }
}
