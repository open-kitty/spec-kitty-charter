package ai.speckitty.charter.deployable;

import ai.speckitty.charter.mcp.McpHost;
import ai.speckitty.charter.packs.infra.api.AccessScope;
import ai.speckitty.charter.packs.infra.api.ContractVersion;
import ai.speckitty.charter.packs.infra.api.OperationScopes;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Gives the MCP endpoint the guard's own scope table and the version of the service (ADR-0105). */
@Configuration(proxyBeanMethods = false)
public class McpWiring {

    /** For Spring, which instantiates the configuration class. */
    public McpWiring() {}

    @Bean
    McpHost mcpHost(@Value("${charter.api.base-path:/api/v1}") String basePath) {
        OperationScopes scopes = new OperationScopes(basePath);
        return new McpHost(
                basePath,
                ContractVersion.value(),
                path -> scopes.required("GET", path, "").stream()
                        .map(AccessScope::wire)
                        .collect(Collectors.toUnmodifiableSet()));
    }
}
