package ai.speckitty.charter.missions.infra.api;

import ai.speckitty.charter.api.EffectiveMissionTypesApi;
import ai.speckitty.charter.api.model.Artifact;
import ai.speckitty.charter.api.model.Link;
import ai.speckitty.charter.api.model.MissionSkeleton;
import ai.speckitty.charter.api.model.MissionStep;
import ai.speckitty.charter.kernel.transport.EntityTags;
import ai.speckitty.charter.missions.application.EffectiveMissionTypeReadService;
import ai.speckitty.charter.missions.application.MissionTypeView;
import ai.speckitty.charter.missions.application.SkeletonView;
import ai.speckitty.charter.web.DeferredETag;
import ai.speckitty.charter.web.EffectiveItemLinks;
import java.util.EnumMap;
import java.util.Objects;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * {@code GET /activations/{activationId}/artifacts/mission_type/{missionTypeId}}, its {@code steps/{stepId}} and
 * {@code skeletons/{skeletonName}} sub-resources (#99, FR-007): the reads under an activation of {@link EffectiveMissionTypeReadService}. It is a controller of its own, of its own tag
 * ({@code EffectiveMissionTypes}), beside {@link MissionTypeController}, as {@code EffectiveAgentProfilesController} is
 * for a profile. The literal paths are more specific than the activation set's templated read of an artifact, which
 * carries no body, so Spring routes a {@code mission_type} item here.
 *
 * <p>The bodies are the pack-scoped reads' ({@link MissionBodies}), linked under the activation; the envelope's
 * {@code packId} is the pack that holds the winner, and its {@code artifact} link is that pack's read of it. A step only
 * a version the winner replaced keeps (A7) is read from its place, and its skeleton links name that pack's reads, which
 * serve its version's skeletons. A refusal
 * the service throws is answered by the shared refusal handler. Each 200 carries the source fingerprint its read
 * verified and the read's effective tag as its {@code ETag} (#821); a matching {@code If-None-Match} is a {@code 304}
 * that sends the tag alone. The tag is compared once the read has judged every refusal, so a {@code 304} names a
 * resource that exists, and is put on the {@code 200} as its body is written ({@link DeferredETag}), so the service's
 * comparison is the only one applied.
 */
@RestController
@RequestMapping("${charter.api.base-path:/api/v1}")
public class EffectiveMissionTypesController implements EffectiveMissionTypesApi {

    private final EffectiveMissionTypeReadService reads;
    private final MissionLinks links;

    /**
     * A controller over the mission-type reads under an activation.
     *
     * @param reads the mission-type reads under an activation
     * @param links the link builder
     */
    EffectiveMissionTypesController(EffectiveMissionTypeReadService reads, MissionLinks links) {
        this.reads = Objects.requireNonNull(reads, "reads");
        this.links = Objects.requireNonNull(links, "links");
    }

    @Override
    public ResponseEntity<Artifact> getEffectiveMissionType(
            String activationId, String missionTypeId, @Nullable String ifNoneMatch) {
        EffectiveMissionTypeReadService.Held<MissionTypeView> held = reads.missionType(activationId, missionTypeId);
        if (EntityTags.noneMatch(ifNoneMatch, held.etag())) {
            return notModified(held.etag());
        }
        String holder = held.holder().value();
        MissionLinks.Scope scope = links.activation(activationId);
        EnumMap<MissionRelation, Link> own = MissionBodies.envelopeLinks(scope, missionTypeId);
        own.put(
                MissionRelation.META,
                EffectiveItemLinks.meta(scope.missionType(missionTypeId).getHref()));
        own.put(MissionRelation.ARTIFACT, links.pack(holder).missionType(missionTypeId));
        DeferredETag.offer(EntityTags.quote(held.etag()));
        return MissionBodies.ok(held.read())
                .body(MissionBodies.missionType(held.read().value(), holder, scope, own));
    }

    @Override
    public ResponseEntity<MissionStep> getEffectiveMissionStep(
            String activationId, String missionTypeId, String stepId, @Nullable String ifNoneMatch) {
        EffectiveMissionTypeReadService.StepRead read = reads.step(activationId, missionTypeId, stepId);
        if (EntityTags.noneMatch(ifNoneMatch, read.etag())) {
            return notModified(read.etag());
        }
        MissionLinks.Scope scope = links.activation(activationId);
        // A step only a replaced version keeps is read from its place, whose skeletons the place's pack serves (A7).
        MissionLinks.Scope skeletons =
                read.place().map(place -> links.pack(place.value())).orElse(scope);
        MissionStep step = MissionBodies.step(read.read().value(), scope, skeletons);
        // Only a step read under an activation links its profile selection, the profile of the role it names (FR-012),
        // and its guidance (ADR-0102).
        step.putLinksItem(
                MissionRelation.PROFILE_SELECTION.wireKey(),
                links.stepProfileSelection(activationId, missionTypeId, stepId));
        step.putLinksItem(
                MissionRelation.EFFECTIVE_CONTEXT.wireKey(), links.stepContext(activationId, missionTypeId, stepId));
        DeferredETag.offer(EntityTags.quote(read.etag()));
        return MissionBodies.ok(read.read()).body(step);
    }

    @Override
    public ResponseEntity<MissionSkeleton> getEffectiveMissionSkeleton(
            String activationId, String missionTypeId, String skeletonName, @Nullable String ifNoneMatch) {
        EffectiveMissionTypeReadService.Held<SkeletonView> read =
                reads.skeleton(activationId, missionTypeId, skeletonName);
        if (EntityTags.noneMatch(ifNoneMatch, read.etag())) {
            return notModified(read.etag());
        }
        DeferredETag.offer(EntityTags.quote(read.etag()));
        return MissionBodies.ok(read.read())
                .body(MissionBodies.skeleton(read.read().value(), links.activation(activationId)));
    }

    private static <T> ResponseEntity<T> notModified(String etag) {
        return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                .eTag(EntityTags.quote(etag))
                .build();
    }
}
