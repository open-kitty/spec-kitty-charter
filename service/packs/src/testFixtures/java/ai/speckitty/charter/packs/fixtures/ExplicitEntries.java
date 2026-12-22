package ai.speckitty.charter.packs.fixtures;

import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackOverride;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.Preset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The explicit {@code overrides} entries a hand-built closure's authors would write (ADR-0095): for a fixture whose
 * subject is not the entries, each pack that holds a copy of an id a pack it builds on holds names each copy it
 * directly replaces, as a pack author declares it, so the fixture carries the canonical shape. A test of the entries
 * themselves (a bare redefinition, an entry that cannot stand) writes them by hand instead.
 *
 * <p>A step ({@code action:<M>/<s>}) needs no entry: its mission type's entry covers it.
 */
public final class ExplicitEntries {

    private ExplicitEntries() {}

    /**
     * The descriptors with a replacement entry for every copy each pack directly replaces, and a preset replacement
     * entry for every preset copy it directly replaces, beside the entries they already declare.
     *
     * @param descriptors each pack's descriptor, by a key of the caller's
     * @param held the bare URNs each pack holds, by the same key
     * @param presets the preset ids each pack holds, by the same key
     * @return the descriptors, each with the entries it needs, by the same key, in the given order
     */
    public static Map<String, PackDescriptor> declared(
            Map<String, PackDescriptor> descriptors,
            Map<String, List<String>> held,
            Map<String, List<String>> presets) {
        Objects.requireNonNull(descriptors, "descriptors");
        Map<String, String> keyByPackId = new HashMap<>();
        descriptors.forEach((key, descriptor) -> keyByPackId.putIfAbsent(descriptor.packId(), key));
        Map<String, Set<String>> below = new HashMap<>();
        descriptors.keySet().forEach(key -> below.put(key, reach(key, descriptors, keyByPackId)));
        Map<String, PackDescriptor> declared = new LinkedHashMap<>();
        descriptors.forEach((key, descriptor) -> {
            List<PackOverride> overrides = new ArrayList<>(descriptor.overrides());
            for (String artifact : held.getOrDefault(key, List.of())) {
                if (Urn.parse(artifact)
                        .filter(urn -> urn.kind() == NodeKind.ACTION)
                        .isPresent()) {
                    continue;
                }
                for (String replaced : directlyBelow(key, artifact, below, held)) {
                    PackDescriptor other = Objects.requireNonNull(descriptors.get(replaced), "a pack of the closure");
                    PackOverride entry = new PackOverride.Replacement(artifact, other.packId(), other.packVersion());
                    if (overrides.stream().noneMatch(written -> written.equals(entry))) {
                        overrides.add(entry);
                    }
                }
            }
            for (String preset : presets.getOrDefault(key, List.of())) {
                for (String replaced : directlyBelow(key, preset, below, presets)) {
                    PackDescriptor other = Objects.requireNonNull(descriptors.get(replaced), "a pack of the closure");
                    PackOverride entry =
                            new PackOverride.PresetReplacement(preset, other.packId(), other.packVersion());
                    if (overrides.stream().noneMatch(written -> written.equals(entry))) {
                        overrides.add(entry);
                    }
                }
            }
            declared.put(key, withOverrides(descriptor, overrides));
        });
        return declared;
    }

    /**
     * {@link #declared(Map, Map, Map)} over the facts each pack was read with: the artifacts it holds
     * ({@link PackCompositionFacts#referable()}) and the ids of its presets.
     *
     * @param descriptors each pack's descriptor, by a key of the caller's
     * @param facts each pack's facts, by the same key
     * @return the descriptors, each with the entries it needs
     */
    public static Map<String, PackDescriptor> declaredFrom(
            Map<String, PackDescriptor> descriptors, Map<String, PackCompositionFacts> facts) {
        Map<String, List<String>> held = new HashMap<>();
        Map<String, List<String>> presets = new HashMap<>();
        facts.forEach((key, packFacts) -> {
            held.put(key, packFacts.referable());
            presets.put(key, packFacts.presets().stream().map(Preset::id).toList());
        });
        return declared(descriptors, held, presets);
    }

    /** The holders of an id below a pack that no other holder below it lies between. */
    private static List<String> directlyBelow(
            String key, String id, Map<String, Set<String>> below, Map<String, List<String>> holding) {
        List<String> holders = below.getOrDefault(key, Set.of()).stream()
                .filter(other -> holding.getOrDefault(other, List.of()).contains(id))
                .sorted()
                .toList();
        return holders.stream()
                .filter(lower -> holders.stream()
                        .noneMatch(
                                between -> below.getOrDefault(between, Set.of()).contains(lower)))
                .toList();
    }

    /** Every pack one pack builds on, over depends_on and parent_pack, transitively, itself excluded. */
    private static Set<String> reach(
            String start, Map<String, PackDescriptor> descriptors, Map<String, String> keyByPackId) {
        Set<String> reached = new LinkedHashSet<>();
        Deque<String> pending = new ArrayDeque<>(edges(Optional.ofNullable(descriptors.get(start)), keyByPackId));
        while (!pending.isEmpty()) {
            String next = pending.removeFirst();
            if (!next.equals(start) && reached.add(next)) {
                pending.addAll(edges(Optional.ofNullable(descriptors.get(next)), keyByPackId));
            }
        }
        return reached;
    }

    private static List<String> edges(Optional<PackDescriptor> found, Map<String, String> keyByPackId) {
        if (found.isEmpty()) {
            return List.of();
        }
        PackDescriptor descriptor = found.get();
        List<String> edges = new ArrayList<>();
        descriptor.dependencies().stream()
                .map(PackDependency::packId)
                .flatMap(packId -> Optional.ofNullable(keyByPackId.get(packId)).stream())
                .forEach(edges::add);
        descriptor
                .parentPack()
                .flatMap(packId -> Optional.ofNullable(keyByPackId.get(packId)))
                .ifPresent(edges::add);
        return edges;
    }

    private static PackDescriptor withOverrides(PackDescriptor descriptor, List<PackOverride> overrides) {
        return new PackDescriptor(
                descriptor.packId(),
                descriptor.packVersion(),
                descriptor.parentPack(),
                descriptor.name(),
                descriptor.label(),
                descriptor.requiresCore(),
                descriptor.paths(),
                descriptor.dependencies(),
                overrides,
                descriptor.schemaVersion(),
                descriptor.fallbackProfile());
    }
}
