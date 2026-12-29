package ai.speckitty.charter.web;

import ai.speckitty.charter.api.model.Link;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The links from an item to its reads under an activation (ADR-0100), in one place for every inbound adapter that links
 * one: {@code meta}, its standing ({@code getEffectiveArtifactMeta}), and {@code effective-artifact}, its own effective
 * read. A link is there only when its target is (ADR-0019 D3): an asset has no standing, so no {@code meta}, and a kind
 * whose content is its pack read alone has no {@code effective-artifact}. Whether the service reads the kind at all is
 * the caller's to judge.
 */
public final class EffectiveItemLinks {

    /** The last segment of the standing's path, below the item's. */
    private static final String META = "/meta";

    /** The kinds with an effective read of their own, each at {@code .../artifacts/<kind>/{id}}. */
    private static final Set<ArtifactKind> OWN_READ = EnumSet.of(
            ArtifactKind.AGENT_PROFILE,
            ArtifactKind.MISSION_TYPE,
            ArtifactKind.ASSET,
            ArtifactKind.SKILL,
            ArtifactKind.GLOSSARY,
            ArtifactKind.ROUTING_CATALOG);

    private EffectiveItemLinks() {}

    /**
     * The links to an item's reads under an activation.
     *
     * @param kind the item's kind, one the service reads
     * @param itemPath the item's path under the activation, {@code .../artifacts/<kind>/<id>}, encoded
     * @return {@code meta} and {@code effective-artifact}, each when the kind has it, in that order; the caller may add
     *     to it
     */
    public static Map<String, Link> of(ArtifactKind kind, String itemPath) {
        Map<String, Link> links = new LinkedHashMap<>();
        if (kind.activatable()) {
            links.put("meta", meta(itemPath));
        }
        if (OWN_READ.contains(kind)) {
            links.put("effective-artifact", new Link(itemPath));
        }
        return links;
    }

    /**
     * The link to an item's standing.
     *
     * @param itemPath the item's path under the activation, encoded
     * @return the link
     */
    public static Link meta(String itemPath) {
        return new Link(itemPath + META);
    }
}
