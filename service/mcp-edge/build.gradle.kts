// The MCP endpoint (ADR-0105): four read-only tools over the reads REST has. It names no slice: a tool asks the REST
// read itself, inside the process, so the two surfaces cannot answer differently. The deployable gives it the scope
// table and the version.
plugins {
    id("charter.spring-conventions")
    id("charter.hand-written")
}

dependencies {
    // The refusal body and the scopes a request's token holds.
    implementation(project(":web-transport"))
    implementation(catalog.lib("spring-boot-starter-webmvc"))
    implementation(catalog.lib("jackson-databind"))
    implementation(catalog.lib("mcp-spring-webmvc"))
    // Its schema validator brings a newer Jackson than Spring Boot manages; left out as in :packs, so that the service
    // keeps the versions it runs on.
    implementation(catalog.lib("mcp-json-jackson3")) {
        exclude(group = "tools.jackson.core")
        exclude(group = "tools.jackson.dataformat", module = "jackson-dataformat-yaml")
        exclude(group = "org.slf4j", module = "slf4j-api")
    }
}
