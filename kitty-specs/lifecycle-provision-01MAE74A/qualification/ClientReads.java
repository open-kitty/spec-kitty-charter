/*
 * WP05 part 2: read the three qualification definitions through the generated client (charter-client, okhttp-gson).
 *
 * Usage: java -cp <charter-client jar and its runtime classpath> ClientReads.java <base url> <token file> <activation>
 * (Java 21 or later).
 *
 * For each mission type it reads the activation read (getEffectiveMissionType) and the pack read (getPackMissionType),
 * prints the resolved definition as the client models it, and asks the activation read again with the ETag it was
 * answered, to show the 304.
 */

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import org.openkitty.charter.client.ApiClient;
import org.openkitty.charter.client.ApiException;
import org.openkitty.charter.client.ApiResponse;
import org.openkitty.charter.client.api.EffectiveMissionTypesApi;
import org.openkitty.charter.client.api.MissionTypesApi;
import org.openkitty.charter.client.model.Artifact;
import org.openkitty.charter.client.model.MissionGuard;
import org.openkitty.charter.client.model.MissionGuardEntry;
import org.openkitty.charter.client.model.MissionLifecycleTransition;
import org.openkitty.charter.client.model.MissionStepSummary;
import org.openkitty.charter.client.model.MissionStepTransition;
import org.openkitty.charter.client.model.MissionType;
import org.openkitty.charter.client.model.MissionWorkPackageLifecycle;

public class ClientReads {

    private static final List<String> TYPES = List.of("software-delivery", "architectural-research", "retirement");

    public static void main(String[] args) throws Exception {
        ApiClient client = new ApiClient().setBasePath(args[0]);
        client.setBearerToken(Files.readString(Path.of(args[1])).strip());
        EffectiveMissionTypesApi effective = new EffectiveMissionTypesApi(client);
        MissionTypesApi packs = new MissionTypesApi(client);
        String activation = args[2];
        for (String id : TYPES) {
            ApiResponse<Artifact> read = effective.getEffectiveMissionTypeWithHttpInfo(activation, id, null);
            Artifact artifact = read.getData();
            System.out.println("== " + id + " (activation " + activation + ", HTTP " + read.getStatusCode()
                    + ", winner pack " + artifact.getPackId() + ")");
            print(artifact.getMissionType());
            List<String> tags = read.getHeaders().get("etag"); // the client lower-cases header names
            if (tags == null || tags.isEmpty()) {
                throw new IllegalStateException("the read of " + id + " carries no ETag");
            }
            String etag = tags.getFirst();
            try {
                ApiResponse<Artifact> again = effective.getEffectiveMissionTypeWithHttpInfo(activation, id, etag);
                System.out.println("   If-None-Match " + etag + ": HTTP " + again.getStatusCode());
            } catch (ApiException notModified) {
                System.out.println("   If-None-Match " + etag + ": HTTP " + notModified.getCode());
            }
            MissionType packRead = packs.getPackMissionType("xdefs", id).getMissionType();
            System.out.println("   pack read: guard entries per edge "
                    + guardCounts(packRead.getWorkPackageLifecycle()) + " (activation read "
                    + guardCounts(artifact.getMissionType().getWorkPackageLifecycle()) + ")");
        }
    }

    private static void print(MissionType type) {
        MissionWorkPackageLifecycle lifecycle = type.getWorkPackageLifecycle();
        if (lifecycle == null) { // optional: a type that references no lifecycle
            System.out.println("   no work-package lifecycle");
        } else {
        System.out.println("   lifecycle " + lifecycle.getRef() + " held by " + lifecycle.getPack() + ", initial "
                + lifecycle.getInitial() + ", " + lifecycle.getStates().size() + " states, "
                + lifecycle.getTransitions().size() + " edges");
        for (MissionLifecycleTransition edge : lifecycle.getTransitions()) {
            System.out.println("     " + edge.getFrom() + " -[" + edge.getEvent() + "]-> " + edge.getTo()
                    + entries(edge.getGuards()));
        }
        }
        System.out.println("   guards named: " + type.getGuards().stream()
                .map(ClientReads::guard)
                .collect(Collectors.joining(", ")));
        for (MissionStepSummary step : type.getSteps()) {
            // An on-demand step carries no transitions (ADR-0089 decision 11): the member is absent.
            // A step that is not on demand always carries at least one.
            System.out.println("   step " + step.getId() + ": " + (Boolean.TRUE.equals(step.getOnDemand())
                            ? "on demand, no transitions"
                            : "transitions " + step.getTransitions().stream()
                                    .map(ClientReads::stepTransition)
                                    .collect(Collectors.joining(", ")))
                    + (step.getWorkPackageMoves() == null || step.getWorkPackageMoves().isEmpty()
                            ? ""
                            : "; moves " + step.getWorkPackageMoves().stream()
                                    .map(move -> move.getFrom() + "->" + move.getTo())
                                    .collect(Collectors.joining(", ")))
                    + (step.getCompletesWhen() == null
                            ? ""
                            : "; completes when work packages in " + step.getCompletesWhen().getWorkPackagesIn()));
        }
    }

    private static String entries(List<MissionGuardEntry> guards) {
        if (guards == null || guards.isEmpty()) {
            return "";
        }
        return "  guards " + guards.stream()
                .map(entry -> entry.getPack() + "::" + entry.getGuard() + " (from " + entry.getSource().getKind()
                        + " " + entry.getSource().getPack() + "/" + entry.getSource().getId()
                        + (Boolean.FALSE.equals(entry.getBlocking()) ? ", not blocking" : "")
                        + (entry.getConfig() == null ? "" : ", config " + entry.getConfig()) + ")")
                .collect(Collectors.joining("; "));
    }

    private static String guard(MissionGuard guard) {
        return guard.getPack() + "::" + guard.getId() + " = " + guard.getImplementedBy();
    }

    private static String stepTransition(MissionStepTransition transition) {
        return "-[" + transition.getEvent() + "]-> " + transition.getTo()
                + (Boolean.TRUE.equals(transition.getImplicit()) ? " (implicit)" : "")
                + (transition.getGuards() == null || transition.getGuards().isEmpty()
                        ? ""
                        : " guarded by " + transition.getGuards().stream()
                                .map(MissionGuardEntry::getGuard)
                                .collect(Collectors.joining("+")));
    }

    private static String guardCounts(MissionWorkPackageLifecycle lifecycle) {
        if (lifecycle == null) {
            return "no lifecycle";
        }
        return lifecycle.getTransitions().stream()
                .map(edge -> String.valueOf(edge.getGuards() == null ? 0 : edge.getGuards().size()))
                .collect(Collectors.joining("/"));
    }
}
