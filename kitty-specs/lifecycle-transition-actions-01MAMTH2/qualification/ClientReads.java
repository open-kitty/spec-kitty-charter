/*
 * WP06: the resolved definition of q-flow's mission type through the generated client (charter-client, okhttp-gson):
 * each edge's actions, typed, and the event registry read.
 */

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;
import org.openkitty.charter.client.ApiClient;
import org.openkitty.charter.client.ApiException;
import org.openkitty.charter.client.ApiResponse;
import org.openkitty.charter.client.api.EffectiveMissionTypesApi;
import org.openkitty.charter.client.api.EventRegistriesApi;
import org.openkitty.charter.client.model.Artifact;
import org.openkitty.charter.client.model.MissionLifecycleAction;
import org.openkitty.charter.client.model.MissionLifecycleTransition;

public class ClientReads {

    public static void main(String[] args) throws Exception {
        ApiClient client = new ApiClient().setBasePath(args[0]);
        client.setBearerToken(Files.readString(Path.of(args[1])).strip());
        EffectiveMissionTypesApi effective = new EffectiveMissionTypesApi(client);
        ApiResponse<Artifact> read = effective.getEffectiveMissionTypeWithHttpInfo(args[2], "flow", null);
        System.out.println("== flow (activation " + args[2] + ", HTTP " + read.getStatusCode() + ")");
        for (MissionLifecycleTransition edge :
                read.getData().getMissionType().getWorkPackageLifecycle().getTransitions()) {
            System.out.println("   " + edge.getFrom() + " -[" + edge.getEvent() + "]-> " + edge.getTo() + ": "
                    + edge.getActions().stream().map(ClientReads::action).collect(Collectors.joining("; ")));
        }
        String etag = read.getHeaders().get("etag").getFirst();
        try {
            System.out.println("   If-None-Match " + etag + ": HTTP "
                    + effective.getEffectiveMissionTypeWithHttpInfo(args[2], "flow", etag).getStatusCode());
        } catch (ApiException notModified) {
            System.out.println("   If-None-Match " + etag + ": HTTP " + notModified.getCode());
        }
        Artifact registry = new EventRegistriesApi(client).getPackEventRegistry("q-events", "delivery");
        System.out.println("== registry " + registry.getId() + ": " + registry.getEventRegistry().getEntries().stream()
                .map(entry -> entry.getNamespace() + "." + entry.getType())
                .collect(Collectors.joining(", ")));
    }

    private static String action(MissionLifecycleAction action) {
        return switch (action.getKind()) {
            case EXECUTOR_ACTION -> "executor_action " + action.getExecutorAction() + " config " + action.getConfig();
            case RUN -> "run " + action.getAsset().getPack() + "::" + action.getAsset().getId()
                    + " (link " + action.getLinks().keySet() + ")";
            case EMIT -> "emit {" + action.getEvent().getNamespace() + ", " + action.getEvent().getType() + "}";
            default -> "unknown kind " + action.getKind();
        };
    }
}
