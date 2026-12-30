package ai.speckitty.charter.mcp;

import ai.speckitty.charter.mcp.RestReads.Answer;
import io.modelcontextprotocol.server.McpStatelessServerFeatures.SyncToolSpecification;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import io.modelcontextprotocol.spec.McpSchema.ToolAnnotations;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * The four tools of the endpoint (ADR-0105). A tool turns its arguments into a REST read and hands on what it answers,
 * without the hypermedia links, which lead to addresses an MCP client does not use. It judges no value itself: the read
 * refuses an unknown activation, kind or mission type in its own words.
 */
public final class GuidanceTools {

    private static final String LINKS = "_links";
    private static final String ACTIVATION = "activation";
    private static final String PACK = "pack";
    private static final String KIND = "kind";
    private static final String ID = "id";
    private static final String STATE = "state";
    private static final String TITLE = "title";
    private static final String ENVIRONMENT = "environment";
    private static final String INCLUDE_TEXT = "includeText";

    private static final String NAME_THE_ACTIVATION =
            "The activation whose governance to read, for example the one of your repository; see list_activations.";

    /** An argument a tool does not accept, or one it misses. The message is what the client is told. */
    private static final class BadArguments extends RuntimeException {

        private static final long serialVersionUID = 1L;

        BadArguments(String message) {
            super(message);
        }
    }

    private final RestReads reads;
    private final String basePath;
    private final ObjectMapper mapper;

    /**
     * The tools over the REST reads.
     *
     * @param reads the reads
     * @param basePath the API base path
     * @param mapper the application's JSON mapper
     */
    public GuidanceTools(RestReads reads, String basePath, ObjectMapper mapper) {
        this.reads = Objects.requireNonNull(reads, "reads");
        this.basePath = Objects.requireNonNull(basePath, "basePath");
        this.mapper = Objects.requireNonNull(mapper, "mapper");
    }

    /**
     * The tools, as the server offers them.
     *
     * @return the four tools
     */
    public List<SyncToolSpecification> all() {
        return List.of(activationsTool(), guidanceTool(), itemTool(), itemsTool());
    }

    private SyncToolSpecification activationsTool() {
        return tool(
                "list_activations",
                "List the activations this Charter service holds. An activation is the set of guidance a repository"
                        + " adopted. Use it to find the id the other tools need.",
                Map.of(),
                List.of(),
                this::listActivations);
    }

    private SyncToolSpecification guidanceTool() {
        return tool(
                "get_guidance",
                "Get the guidance that applies to your work under an activation, optionally for a mission step, an"
                        + " agent profile or stated circumstances. `artifacts` holds what applies; `notListed` holds"
                        + " what is also in force but not tied to what you stated, so look there too. Read an item's"
                        + " text with read_item. Your repository's own rules come first.",
                properties(
                        ACTIVATION,
                        string(NAME_THE_ACTIVATION),
                        "missionType",
                        string("A mission type, for example software-dev. Needed with step."),
                        "step",
                        string("A step of that mission type, for example implement or review."),
                        "agentProfile",
                        string("The agent profile you work as, for example reviewer-renata."),
                        ENVIRONMENT,
                        strings("Facts about the work, each as <facet>:<value>."),
                        INCLUDE_TEXT,
                        flag("Include the full text of every listed item. The answer can be very long;"
                                + " prefer read_item for the few you need.")),
                List.of(ACTIVATION),
                this::guidance);
    }

    private SyncToolSpecification itemTool() {
        return tool(
                "read_item",
                "Read one item, such as a directive, tactic, styleguide or agent profile, with its text. With"
                        + " `activation`, `standing` says whether it is in force there: only state `active` binds,"
                        + " anything else is reference material. With `pack`, you read what the pack offers.",
                properties(
                        ACTIVATION, string("The activation to read it under. Give this or pack."),
                        PACK, string("The pack that offers it. Give this or activation."),
                        KIND, string("The item's kind, for example directive, tactic or styleguide."),
                        ID, string("The item's id, for example DIRECTIVE_024."),
                        ENVIRONMENT,
                                strings("Facts about the work, each as <facet>:<value>, as you gave them to"
                                        + " get_guidance. For an activation only.")),
                List.of(KIND, ID),
                this::readItem);
    }

    private SyncToolSpecification itemsTool() {
        return tool(
                "list_items",
                "List the items of an activation, with whether each is in force, or the items a pack offers. A list"
                        + " comes in pages: when `hasNextPage` is true there is more, so do not conclude that"
                        + " something is missing before you read on with pageCursor. An anti_pattern is listed by title only;"
                        + " read_item cannot open it.",
                properties(
                        ACTIVATION,
                        string("The activation to list. Give this or pack."),
                        PACK,
                        string("The pack to list. Give this or activation."),
                        KIND,
                        string("Only items of this kind."),
                        STATE,
                        string("Only items in this state, for example active. For an activation only."),
                        TITLE,
                        string("Only items whose title holds all these words."),
                        "pageSize",
                        integer("Items per page, at most 200."),
                        "pageCursor",
                        string("The nextPageCursor of the page before.")),
                List.of(),
                this::listItems);
    }

    private Answer listActivations(Map<String, Object> arguments) {
        return reads.get(basePath + "/activations", Map.of());
    }

    private Answer guidance(Map<String, Object> arguments) {
        Map<String, List<String>> query = new LinkedHashMap<>();
        put(query, "missionType", text(arguments, "missionType"));
        put(query, "action", text(arguments, "step"));
        put(query, "agentProfile", text(arguments, "agentProfile"));
        query.putAll(environment(arguments));
        List<String> include = new ArrayList<>(List.of(TITLE, "not_listed"));
        Object includeText = arguments.get(INCLUDE_TEXT);
        if (includeText != null && !(includeText instanceof Boolean)) {
            throw new BadArguments("`" + INCLUDE_TEXT + "` is true or false.");
        }
        if (Boolean.TRUE.equals(includeText)) {
            include.add("body");
        }
        query.put("include", include);
        return reads.get(activation(required(arguments, ACTIVATION)) + "/context", query);
    }

    private Answer readItem(Map<String, Object> arguments) {
        String item = "/artifacts/" + segment(required(arguments, KIND)) + "/" + segment(required(arguments, ID));
        String pack = text(arguments, PACK);
        Map<String, List<String>> environment = environment(arguments);
        if (inPack(arguments)) {
            if (!environment.isEmpty()) {
                throw new BadArguments("`environment` marks what applies under an activation; a pack marks nothing.");
            }
            return reads.get(pack(Objects.requireNonNull(pack, PACK)) + item, Map.of());
        }
        Answer standing = reads.get(activation(required(arguments, ACTIVATION)) + item + "/meta", environment);
        if (!standing.ok()) {
            return standing;
        }
        // The read the standing links: the one under the activation for a kind that has one, else the pack's.
        JsonNode links = standing.body().path(LINKS);
        boolean own = links.has("effective-artifact");
        JsonNode link = links.path(own ? "effective-artifact" : "artifact");
        // The circumstances go along, so that the two halves of the answer are judged alike.
        Answer read = reads.get(link.path("href").asString(""), own ? environment : Map.of());
        boolean refused = "scope_missing".equals(read.body().path("code").asString(""));
        if (!read.ok() && !refused) {
            return read;
        }
        // Without the scope for the text, how the item stands is still an answer (ADR-0105 decision 7).
        ObjectNode both = mapper.createObjectNode();
        both.set("standing", standing.body());
        both.set(refused ? "itemRefused" : "item", read.body());
        return new Answer(standing.status(), both);
    }

    private Answer listItems(Map<String, Object> arguments) {
        boolean pack = inPack(arguments);
        Map<String, List<String>> query = new LinkedHashMap<>();
        put(query, KIND, text(arguments, KIND));
        String state = text(arguments, STATE);
        if (pack && state != null) {
            throw new BadArguments(
                    "`state` says how an item stands under an activation; a pack puts nothing in force.");
        }
        put(query, STATE, state);
        put(query, TITLE, text(arguments, TITLE));
        if (!pack) {
            query.put("include", List.of(TITLE));
        }
        put(query, "pageSize", text(arguments, "pageSize"));
        put(query, "pageCursor", text(arguments, "pageCursor"));
        String owner = pack ? pack(required(arguments, PACK)) : activation(required(arguments, ACTIVATION));
        return reads.get(owner + "/artifacts", query);
    }

    /** Whether the arguments name a pack; refuses both a pack and an activation, and neither. */
    private static boolean inPack(Map<String, Object> arguments) {
        boolean pack = text(arguments, PACK) != null;
        boolean activation = text(arguments, ACTIVATION) != null;
        if (pack == activation) {
            throw new BadArguments("Give either `activation` or `pack`"
                    + (pack ? ", not both." : ". There is no default; list_activations names the activations."));
        }
        return pack;
    }

    private String activation(String id) {
        return basePath + "/activations/" + segment(id);
    }

    private String pack(String id) {
        return basePath + "/packs/" + segment(id);
    }

    private static String segment(String value) {
        if (value.equals(".") || value.equals("..") || value.indexOf('/') >= 0) {
            throw new BadArguments("`" + value + "` is no id or kind.");
        }
        return UriUtils.encode(value, StandardCharsets.UTF_8);
    }

    /** The facts the arguments state, as the query of a read; empty without any. */
    private static Map<String, List<String>> environment(Map<String, Object> arguments) {
        Object given = arguments.get(ENVIRONMENT);
        if (given == null) {
            return Map.of();
        }
        if (!(given instanceof Collection<?> facts) || !facts.stream().allMatch(String.class::isInstance)) {
            throw new BadArguments("`" + ENVIRONMENT + "` is a list of texts, each as <facet>:<value>.");
        }
        return facts.isEmpty()
                ? Map.of()
                : Map.of("env", facts.stream().map(String.class::cast).toList());
    }

    private static void put(Map<String, List<String>> query, String name, @Nullable String value) {
        if (value != null) {
            query.put(name, List.of(value));
        }
    }

    private static @Nullable String text(Map<String, Object> arguments, String name) {
        Object value = arguments.get(name);
        return value == null || value.toString().isBlank() ? null : value.toString();
    }

    private static String required(Map<String, Object> arguments, String name) {
        String value = text(arguments, name);
        if (value == null) {
            throw new BadArguments("`" + name + "` is required."
                    + (ACTIVATION.equals(name) ? " There is no default; list_activations names the activations." : ""));
        }
        return value;
    }

    private SyncToolSpecification tool(
            String name,
            String description,
            Map<String, Object> properties,
            List<String> required,
            Function<Map<String, Object>, Answer> read) {
        Map<String, Object> schema =
                Map.of("type", "object", "properties", properties, "required", required, "additionalProperties", false);
        Tool tool = Tool.builder(name, schema)
                .description(description)
                .annotations(new ToolAnnotations(null, true, false, true, false, null))
                .build();
        return new SyncToolSpecification(tool, (context, request) -> {
            Map<String, Object> arguments = request.arguments() == null ? Map.of() : request.arguments();
            try {
                for (String given : arguments.keySet()) {
                    if (!properties.containsKey(given)) {
                        throw new BadArguments("`" + given + "` is no argument of " + name + "; it takes "
                                + String.join(", ", properties.keySet()) + ".");
                    }
                }
                Answer answer = read.apply(arguments);
                return result(withoutLinks(answer.body()).toString(), !answer.ok());
            } catch (BadArguments refused) {
                return result(String.valueOf(refused.getMessage()), true);
            }
        });
    }

    private static CallToolResult result(String text, boolean error) {
        return CallToolResult.builder().addTextContent(text).isError(error).build();
    }

    private static JsonNode withoutLinks(JsonNode node) {
        if (node instanceof ObjectNode object) {
            object.remove(LINKS);
        }
        node.forEach(GuidanceTools::withoutLinks);
        return node;
    }

    private static Map<String, Object> properties(Object... namesAndSchemas) {
        Map<String, Object> properties = new LinkedHashMap<>();
        for (int i = 0; i < namesAndSchemas.length; i += 2) {
            properties.put((String) namesAndSchemas[i], namesAndSchemas[i + 1]);
        }
        return properties;
    }

    private static Map<String, Object> string(String description) {
        return Map.of("type", "string", "description", description);
    }

    private static Map<String, Object> strings(String description) {
        return Map.of("type", "array", "items", Map.of("type", "string"), "description", description);
    }

    private static Map<String, Object> integer(String description) {
        return Map.of("type", "integer", "minimum", 1, "maximum", 200, "description", description);
    }

    private static Map<String, Object> flag(String description) {
        return Map.of("type", "boolean", "description", description);
    }
}
