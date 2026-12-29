package ai.speckitty.charter.artifacts.infra.api;

import ai.speckitty.charter.api.EventRegistriesApi;
import ai.speckitty.charter.api.model.Artifact;
import ai.speckitty.charter.api.model.EventRegistry;
import ai.speckitty.charter.api.model.EventRegistryEntry;
import ai.speckitty.charter.api.model.Link;
import ai.speckitty.charter.artifacts.application.EventRegistryReads;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.transport.EntityTags;
import ai.speckitty.charter.kernel.transport.HeaderNames;
import ai.speckitty.charter.web.DeferredETag;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The pack-scoped event registry read (ADR-0051 decision 4), {@code getPackEventRegistry}: it answers the pack revision
 * as its {@code ETag} and the source fingerprint of its read, as the routing catalog read does.
 */
@RestController
@RequestMapping("${charter.api.base-path:/api/v1}")
public class EventRegistriesController implements EventRegistriesApi {

    private final EventRegistryReads registries;
    private final String basePath;

    /**
     * The controller over the port.
     *
     * @param registries the pack-scoped registry read
     * @param basePath the API base path the links are built under
     */
    @Autowired
    public EventRegistriesController(
            EventRegistryReads registries, @Value("${charter.api.base-path:/api/v1}") String basePath) {
        this.registries = Objects.requireNonNull(registries, "registries");
        this.basePath = basePath.endsWith("/") ? basePath.substring(0, basePath.length() - 1) : basePath;
    }

    @Override
    public ResponseEntity<Artifact> getPackEventRegistry(String packId, String artifactId) {
        EventRegistryReads.Read read = registries.registry(new PackIdentifier(packId), artifactId);
        DeferredETag.offer(EntityTags.quote(read.revision()));
        return ResponseEntity.ok()
                .header(HeaderNames.SOURCE_FINGERPRINT, read.sourceFingerprint())
                .body(artifact(read.registry()));
    }

    private Artifact artifact(EventRegistryReads.View view) {
        String pack = view.pack().value();
        Map<String, Link> links = new LinkedHashMap<>();
        links.put(
                "self",
                new Link(basePath + "/packs/" + pack + "/artifacts/" + ArtifactKind.EVENT_REGISTRY.token() + "/"
                        + view.id()));
        Artifact envelope = new Artifact(
                ArtifactKind.EVENT_REGISTRY.token(), view.id(), pack, Artifact.CompletenessEnum.COMPLETE, links);
        envelope.setEventRegistry(new EventRegistry()
                .title(view.title())
                .description(view.description().orElse(null))
                .entries(view.entries().stream()
                        .map(entry -> new EventRegistryEntry()
                                .namespace(entry.namespace())
                                .type(entry.type())
                                .name(entry.name()))
                        .toList()));
        return envelope;
    }
}
