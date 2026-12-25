package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.EventRegistry;
import ai.speckitty.charter.packs.domain.EventType;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.domain.PackCatalogRepository;
import ai.speckitty.charter.packs.domain.PackDescriptorRepository;
import ai.speckitty.charter.packs.domain.PackGraph;
import ai.speckitty.charter.packs.domain.PackRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The lifecycles and guards a mission type's definition may name, by the pack that holds each (ADR-0089 decisions 10
 * and 11): every registered pack a starting pack reaches through its dependencies, the starting packs included. A
 * reference written in a pack resolves in that pack, or, qualified with another pack's name, in that pack when it is in
 * the writer's dependency closure, as the compose judged it when the packs were registered
 * ({@code PackGraph#dependsOnClosure}). The scope is read inside the read's verified load, so its artifacts are of the
 * state the read's fingerprint names.
 *
 * @param members the packs of the scope, by the name their descriptors declare
 */
public record DefinitionScope(Map<String, Member> members) {

    /** A scope that holds no pack. */
    public static final DefinitionScope EMPTY = new DefinitionScope(Map.of());

    /**
     * A scope, its map copied.
     *
     * @param members the packs, by name
     */
    public DefinitionScope {
        members = Map.copyOf(members);
    }

    /**
     * One pack of the scope.
     *
     * @param name the name its descriptor declares
     * @param reaches the names of the registered packs of its dependency closure, its own included
     * @param lifecycles the lifecycles it holds
     * @param guards the guards it holds
     * @param registries the event registries it holds (ADR-0051)
     */
    public record Member(
            String name,
            Set<String> reaches,
            List<CharterArtifact> lifecycles,
            List<CharterArtifact> guards,
            List<CharterArtifact> registries) {

        /**
         * A member, its collections copied.
         *
         * @param name the name
         * @param reaches the reached names
         * @param lifecycles the lifecycles
         * @param guards the guards
         * @param registries the registries
         */
        public Member {
            Objects.requireNonNull(name, "name");
            reaches = Set.copyOf(reaches);
            lifecycles = List.copyOf(lifecycles);
            guards = List.copyOf(guards);
            registries = List.copyOf(registries);
        }

        /**
         * A member that holds no event registry.
         *
         * @param name the name
         * @param reaches the reached names
         * @param lifecycles the lifecycles
         * @param guards the guards
         */
        public Member(
                String name, Set<String> reaches, List<CharterArtifact> lifecycles, List<CharterArtifact> guards) {
            this(name, reaches, lifecycles, guards, List.of());
        }
    }

    /**
     * An artifact of the scope with the name of the pack that holds it.
     *
     * @param pack the holding pack's name
     * @param artifact the artifact
     */
    public record Found(String pack, CharterArtifact artifact) {

        /**
         * Checks the parts.
         *
         * @param pack the pack
         * @param artifact the artifact
         */
        public Found {
            Objects.requireNonNull(pack, "pack");
            Objects.requireNonNull(artifact, "artifact");
        }
    }

    /**
     * The lifecycle or guard a reference written in one pack names.
     *
     * @param writer the name of the pack whose artifact writes the reference
     * @param pack the pack the reference names, empty for one written bare (the writer's own)
     * @param kind {@link ArtifactKind#LIFECYCLE} or {@link ArtifactKind#GUARD}
     * @param id the artifact's id
     * @return the artifact and its pack; empty when the writer is not in the scope, the named pack is outside the
     *     writer's dependency closure, or that pack holds no such artifact
     */
    public Optional<Found> find(String writer, Optional<String> pack, ArtifactKind kind, String id) {
        Member writing = members.get(writer);
        String target = pack.orElse(writer);
        if (writing == null || !writing.reaches().contains(target)) {
            return Optional.empty();
        }
        Member holder = members.get(target);
        if (holder == null) {
            return Optional.empty();
        }
        List<CharterArtifact> held = kind == ArtifactKind.LIFECYCLE ? holder.lifecycles() : holder.guards();
        return held.stream()
                .filter(artifact -> artifact.localId().equals(id))
                .findFirst()
                .map(artifact -> new Found(holder.name(), artifact));
    }

    /**
     * The registry entry an {@code emit} written in one pack names (ADR-0051 decision 9; Operator, 25 December 2026):
     * among the registries of the writer's dependency closure, its own included, the one entry whose namespace and type
     * are the reference's, or, for a joined identifier, whose joined identifier it is.
     *
     * @param writer the name of the pack whose lifecycle writes the emit
     * @param namespace the namespace, for the tuple form
     * @param type the type, or the joined identifier
     * @return the entry; empty when none or more than one matches, or the writer is not in the scope
     */
    public Optional<EventType> event(String writer, Optional<String> namespace, String type) {
        Member writing = members.get(writer);
        if (writing == null) {
            return Optional.empty();
        }
        List<EventType> matches = writing.reaches().stream()
                .map(members::get)
                .filter(Objects::nonNull)
                .flatMap(member -> member.registries().stream())
                .filter(EventRegistry.class::isInstance)
                .map(EventRegistry.class::cast)
                .flatMap(registry -> registry.entries().stream())
                .filter(entry -> namespace
                        .map(ns -> ns.equals(entry.namespace()) && type.equals(entry.type()))
                        .orElseGet(() -> type.equals(entry.identifier())))
                .toList();
        return matches.size() == 1 ? Optional.of(matches.getFirst()) : Optional.empty();
    }

    /**
     * Reads the scope of the starting packs. Call it inside a verified read.
     *
     * <p>A {@code depends_on} target resolves among the candidate packs: those of the closure the read is made under
     * when it names one (an activation's composed closure, in which composition admits one pack per {@code pack_id} and
     * per name), else the registered packs, each target to the first configured pack that declares its
     * {@code pack_id}, as a registration's compose resolves it ({@code ClosureRoots}). A candidate whose descriptor
     * cannot be read is no candidate: it cannot answer a reference, and a reference into it does not resolve. It never
     * refuses a read that does not need it, except a pre-2.0 pack in the closure the read serves, which refuses it
     * (ADR-0095).
     *
     * @param starts the configured packs the scope starts at
     * @param closure the configured packs of the closure the read is made under; empty for the registered packs
     * @param loaded packs the read has already loaded, by configured identifier, which are not loaded again
     * @param catalog the registered packs
     * @param descriptors their descriptors
     * @param packs their contents
     * @return the scope
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as the ports refuse a starting pack they cannot read
     */
    static DefinitionScope read(
            List<PackIdentifier> starts,
            List<PackIdentifier> closure,
            Map<PackIdentifier, Pack> loaded,
            PackCatalogRepository catalog,
            PackDescriptorRepository descriptors,
            PackRepository packs) {
        Map<String, PackIdentifier> byUlid = new LinkedHashMap<>();
        Map<PackIdentifier, PackDescriptor> descriptorOf = new LinkedHashMap<>();
        for (PackIdentifier start : starts) {
            Optional.ofNullable(loaded.get(start))
                    .map(Pack::descriptor)
                    .or(() -> descriptors.find(start))
                    .ifPresent(descriptor -> {
                        byUlid.putIfAbsent(descriptor.packId(), start);
                        descriptorOf.put(start, descriptor);
                    });
        }
        List<PackIdentifier> candidates = closure.isEmpty()
                ? catalog.configured().stream().map(ConfiguredPack::id).toList()
                : closure;
        List<CharterRefusal> preSchemaTwo = new ArrayList<>();
        for (PackIdentifier candidate : candidates) {
            if (!descriptorOf.containsKey(candidate)) {
                readable(descriptors, candidate, preSchemaTwo).ifPresent(descriptor -> {
                    byUlid.putIfAbsent(descriptor.packId(), candidate);
                    descriptorOf.put(candidate, descriptor);
                });
            }
        }
        Function<String, Optional<PackDescriptor>> lookup =
                ulid -> Optional.ofNullable(byUlid.get(ulid)).map(descriptorOf::get);
        Set<String> reached = new LinkedHashSet<>();
        for (PackIdentifier start : starts) {
            Optional.ofNullable(descriptorOf.get(start))
                    .ifPresent(descriptor -> reached.addAll(PackGraph.dependsOnClosure(descriptor.packId(), lookup)));
        }
        refuseHeldPreSchemaTwo(preSchemaTwo, reached, !closure.isEmpty());
        Map<String, Member> members = new LinkedHashMap<>();
        for (String ulid : reached) {
            PackIdentifier configured = byUlid.get(ulid);
            PackDescriptor descriptor = configured == null ? null : descriptorOf.get(configured);
            if (configured == null || descriptor == null) {
                continue; // a dependency no candidate declares: a reference into it does not resolve
            }
            Set<String> reaches = new LinkedHashSet<>();
            for (String reachedUlid : PackGraph.dependsOnClosure(ulid, lookup)) {
                lookup.apply(reachedUlid).ifPresent(reachedPack -> reaches.add(reachedPack.name()));
            }
            Pack pack = Optional.ofNullable(loaded.get(configured)).orElseGet(() -> packs.load(configured));
            members.putIfAbsent(
                    descriptor.name(),
                    new Member(
                            descriptor.name(),
                            reaches,
                            pack.artifacts(ArtifactKind.LIFECYCLE),
                            pack.artifacts(ArtifactKind.GUARD),
                            pack.artifacts(ArtifactKind.EVENT_REGISTRY)));
        }
        return new DefinitionScope(members);
    }

    /**
     * A candidate's descriptor; empty when it has none or it cannot be read, so it answers no reference. A pre-2.0
     * descriptor is recorded, not skipped: whether it refuses the read depends on the closure ({@link #read}).
     */
    private static Optional<PackDescriptor> readable(
            PackDescriptorRepository descriptors, PackIdentifier pack, List<CharterRefusal> preSchemaTwo) {
        try {
            return descriptors.find(pack);
        } catch (CharterRefusal unreadable) {
            if (SchemaTwoUpgrade.isPreSchemaTwo(unreadable)) {
                preSchemaTwo.add(unreadable);
            }
            return Optional.empty();
        }
    }

    /**
     * Refuses the read when the closure it serves holds a pre-2.0 pack (ADR-0095: no read serves such a closure), with
     * the pack's own refusal, which names the remedy. Under an activation every candidate is a pack of its closure. On a
     * pack-scoped read a pre-2.0 pack refuses when the starting packs' {@code depends_on} reaches its raw
     * {@code pack_id}, and when that id is not known, since it cannot then be shown to lie outside the closure.
     */
    private static void refuseHeldPreSchemaTwo(
            List<CharterRefusal> preSchemaTwo, Set<String> reached, boolean underActivation) {
        for (CharterRefusal refused : preSchemaTwo) {
            boolean held = underActivation
                    || refused.packs().isEmpty()
                    || refused.packs().stream()
                            .anyMatch(pack ->
                                    reached.contains(pack.descriptorPackId().value()));
            if (held) {
                throw refused;
            }
        }
    }
}
