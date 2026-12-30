package ai.speckitty.charter.mcp.config;

import ai.speckitty.charter.mcp.GuidanceTools;
import ai.speckitty.charter.mcp.McpHost;
import ai.speckitty.charter.mcp.RestReads;
import io.modelcontextprotocol.json.jackson3.JacksonMcpJsonMapper;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpStatelessSyncServer;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcStatelessServerTransport;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;
import tools.jackson.databind.json.JsonMapper;

/** Offers the {@link GuidanceTools} at {@value #PATH}, without sessions (ADR-0105). */
@Configuration(proxyBeanMethods = false)
public class McpConfiguration {

    /** Where the endpoint answers, outside the API base path, because it is no operation of the contract. */
    public static final String PATH = "/mcp";

    /** A tool call is a few names; the transport itself would read 16 MiB. */
    private static final int MAX_REQUEST = 64 * 1024;

    private static final String INSTRUCTIONS =
            "Charter holds the guidance a repository adopted: directives, tactics, styleguides, procedures and agent"
                    + " profiles. At the start of a task, call get_guidance with the activation of the repository you work in,"
                    + " then read_item for what you need. The repository's own rules come first.";

    /** For Spring, which instantiates the configuration class. */
    public McpConfiguration() {}

    @Bean
    WebMvcStatelessServerTransport mcpTransport(JsonMapper mapper) {
        return WebMvcStatelessServerTransport.builder()
                .jsonMapper(new JacksonMcpJsonMapper(mapper))
                .messageEndpoint(PATH)
                .maxRequestSize(MAX_REQUEST)
                .build();
    }

    @Bean(destroyMethod = "close")
    McpStatelessSyncServer mcpServer(
            WebMvcStatelessServerTransport transport,
            McpHost host,
            ObjectProvider<DispatcherServlet> dispatcher,
            JsonMapper mapper) {
        GuidanceTools tools =
                new GuidanceTools(new RestReads(dispatcher::getObject, host, mapper), host.basePath(), mapper);
        return McpServer.sync(transport)
                .jsonMapper(new JacksonMcpJsonMapper(mapper))
                .serverInfo("spec-kitty-charter", host.version())
                .instructions(INSTRUCTIONS)
                .capabilities(ServerCapabilities.builder().tools(false).build())
                // The tools judge their arguments, so that a missing activation is answered with where to find one.
                .validateToolInputs(false)
                // On the request's own thread, which is where the read finds the request it runs for.
                .immediateExecution(true)
                .tools(tools.all())
                .build();
    }

    @Bean
    RouterFunction<ServerResponse> mcpRoutes(WebMvcStatelessServerTransport transport, McpStatelessSyncServer server) {
        // The server is named so that it exists, and handles messages, before the route does.
        return transport.getRouterFunction();
    }
}
