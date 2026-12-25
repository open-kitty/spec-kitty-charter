/*
 * WP03: q-auth's resolved definition and the activation's authority source through the generated client
 * (charter-client, okhttp-gson): each edge's authority and each step's role, typed.
 */

import java.nio.file.Files;
import java.nio.file.Path;
import org.openkitty.charter.client.ApiClient;
import org.openkitty.charter.client.api.ActivationApi;
import org.openkitty.charter.client.api.EffectiveMissionTypesApi;
import org.openkitty.charter.client.model.Activation;
import org.openkitty.charter.client.model.Artifact;
import org.openkitty.charter.client.model.MissionLifecycleTransition;
import org.openkitty.charter.client.model.MissionStep;
import org.openkitty.charter.client.model.MissionStepSummary;

public class ClientReads {

    public static void main(String[] args) throws Exception {
        ApiClient client = new ApiClient().setBasePath(args[0]);
        client.setBearerToken(Files.readString(Path.of(args[1])).strip());
        Artifact read = new EffectiveMissionTypesApi(client).getEffectiveMissionType(args[2], "auth", null);
        System.out.println("== auth (activation " + args[2] + ")");
        for (MissionLifecycleTransition edge : read.getMissionType().getWorkPackageLifecycle().getTransitions()) {
            System.out.println("   " + edge.getFrom() + " -[" + edge.getEvent() + "]-> " + edge.getTo() + ": authority "
                    + (edge.getAuthority() == null ? "(none)" : edge.getAuthority()));
        }
        EffectiveMissionTypesApi effective = new EffectiveMissionTypesApi(client);
        for (MissionStepSummary summary : read.getMissionType().getSteps()) {
            MissionStep step = effective.getEffectiveMissionStep(args[2], "auth", summary.getId(), null);
            System.out.println("   step " + step.getId() + ": role " + step.getRole());
        }
        Activation activation = new ActivationApi(client).getActivation(args[2], null);
        System.out.println("== activation " + activation.getActivationId() + ": authoritySource "
                + activation.getConfig().getAuthoritySource().getUri() + ", revision " + activation.getRevision());
    }
}
