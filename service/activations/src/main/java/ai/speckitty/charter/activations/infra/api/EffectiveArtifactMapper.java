package ai.speckitty.charter.activations.infra.api;

import ai.speckitty.charter.activations.application.EffectiveArtifactAnswer;
import ai.speckitty.charter.activations.domain.EffectiveSet.EffectiveArtifact;
import ai.speckitty.charter.activations.domain.EnvironmentLens;
import ai.speckitty.charter.api.model.EffectiveArtifactRead;
import ai.speckitty.charter.api.model.EffectiveArtifactSuggestion;
import ai.speckitty.charter.api.model.Link;
import ai.speckitty.charter.web.ArtifactNodes;
import ai.speckitty.charter.web.EffectiveItemLinks;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * The wire form of {@code getEffectiveArtifactMeta} (#796, ADR-0100): how one artifact stands, with the facts the
 * effective list gives it, and never its content. {@code self} is the request that was made, {@code artifact} the
 * pack-scoped read of the pack that holds the version in force, {@code effective-artifact} the artifact's own effective
 * read when its kind has one, {@code references} what the version in force refers to, and {@code up} the activation.
 */
@Component
public class EffectiveArtifactMapper {

    private final ActivationMapper activations;

    /**
     * A mapper over the activation's links.
     *
     * @param activations the mapper whose links the answer shares
     */
    public EffectiveArtifactMapper(ActivationMapper activations) {
        this.activations = activations;
    }

    /**
     * How one artifact stands, its {@code self} link repeating the read's {@code env} (I-1).
     *
     * @param answer what the service read
     * @param lens the read's lens
     * @return its wire form
     */
    public EffectiveArtifactRead toRead(EffectiveArtifactAnswer answer, EnvironmentLens lens) {
        EffectiveArtifact winner = answer.winner();
        String activationId = answer.stored().id().value();
        String kind = winner.kind().token();
        EffectiveArtifactRead wire = new EffectiveArtifactRead(
                activationId,
                answer.stored().revision().token(),
                answer.governanceFingerprint(),
                EffectiveArtifactRead.KindEnum.fromValue(kind),
                winner.artifactId(),
                winner.packId(),
                EffectiveArtifactRead.StateEnum.fromValue(winner.state().token()),
                winner.required(),
                EffectiveArtifactRead.PolicyEnum.fromValue(winner.policy().token()),
                EffectiveArtifactRead.ReasonEnum.fromValue(winner.reason().token()),
                links(activationId, winner, lens));
        EffectiveReadMapper.references(winner.satisfiedBy()).ifPresent(wire::setSatisfiedBy);
        EffectiveReadMapper.references(winner.conditionallyOverriddenBy())
                .ifPresent(wire::setConditionallyOverriddenBy);
        winner.suggestion().ifPresent(suggestion -> {
            EffectiveArtifactSuggestion carrier = new EffectiveArtifactSuggestion();
            suggestion.when().ifPresent(carrier::setWhen);
            suggestion.reason().ifPresent(carrier::setReason);
            wire.setSuggestion(carrier);
        });
        winner.enforcement().ifPresent(wire::setEnforcement);
        wire.setNode(
                ArtifactNodes.wire(answer.node().provenance(), answer.node().tags()));
        answer.applicability().map(EnvironmentDtos::applicability).ifPresent(wire::setApplicability);
        return wire;
    }

    private Map<String, Link> links(String activationId, EffectiveArtifact winner, EnvironmentLens lens) {
        String kind = winner.kind().token();
        String item = activations.effectiveArtifact(activationId, kind, winner.artifactId());
        Map<String, Link> reads = EffectiveItemLinks.of(winner.kind(), item);
        UriComponentsBuilder self = UriComponentsBuilder.fromPath(
                Objects.requireNonNull(reads.remove("meta"), "meta").getHref());
        lens.writeTo(self::queryParam);
        Map<String, Link> links = new LinkedHashMap<>();
        links.put("self", new Link(self.build(true).toUriString()));
        links.putAll(reads);
        links.put("artifact", new Link(activations.packArtifact(winner.packId(), kind, winner.artifactId())));
        links.put("references", new Link(item + "/references"));
        links.put("up", new Link(activations.self(activationId)));
        return links;
    }
}
