package ai.speckitty.charter.kernel.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The authored {@code pack.yaml} of a Charter Pack, as facts: what the file states, with nothing defaulted. The
 * schema is closed, so a key it does not declare never reaches this record (ADR-0036 decision 3). The shape is
 * version {@value #SCHEMA_VERSION} (ADR-0095): the record holds no other.
 *
 * @param packId the pack's {@code pack_id}
 * @param packVersion the pack's {@code pack_version}
 * @param parentPack the pack's {@code parent_pack}; empty for a root pack
 * @param name the pack's {@code name}
 * @param label the pack's {@code pack_level}, a free-text display label as written; empty when the file declares none.
 *     It decides nothing (DC-20)
 * @param requiresCore the raw {@code requires_core} text; empty when the file has none
 * @param paths the declared {@code pack_drg} and {@code mutability_policy} paths, grouped
 * @param dependencies the packs this pack declares it depends on; empty when it declares none
 * @param overrides the explicit replacements, preset replacements and settlements this pack declares, in file order;
 *     empty when it declares none
 * @param schemaVersion the pack's {@code schema_version}, always {@value #SCHEMA_VERSION}
 * @param fallbackProfile the profile-id of the pack's declared fallback agent profile ({@code fallback_profile},
 *     ADR-0068); empty when the pack declares none
 */
public record PackDescriptor(
        String packId,
        String packVersion,
        Optional<String> parentPack,
        String name,
        Optional<String> label,
        Optional<String> requiresCore,
        PackPaths paths,
        List<PackDependency> dependencies,
        List<PackOverride> overrides,
        String schemaVersion,
        Optional<String> fallbackProfile) {

    /** The descriptor shape's version, the one {@code schema_version} a descriptor declares (DC-12). */
    public static final String SCHEMA_VERSION = "2.0";

    /**
     * Builds a descriptor that declares no fallback profile.
     *
     * @param packId the pack id
     * @param packVersion the pack version
     * @param parentPack the parent pack
     * @param name the name
     * @param label the display label
     * @param requiresCore the core range
     * @param paths the pack-relative paths
     * @param dependencies the dependencies
     * @param overrides the overrides
     * @param schemaVersion the schema version
     */
    public PackDescriptor(
            String packId,
            String packVersion,
            Optional<String> parentPack,
            String name,
            Optional<String> label,
            Optional<String> requiresCore,
            PackPaths paths,
            List<PackDependency> dependencies,
            List<PackOverride> overrides,
            String schemaVersion) {
        this(
                packId,
                packVersion,
                parentPack,
                name,
                label,
                requiresCore,
                paths,
                dependencies,
                overrides,
                schemaVersion,
                Optional.empty());
    }

    /**
     * Builds a descriptor of version {@value #SCHEMA_VERSION} that declares no fallback profile.
     *
     * @param packId the pack's {@code pack_id}
     * @param packVersion the pack's {@code pack_version}
     * @param parentPack the pack's {@code parent_pack}, possibly empty
     * @param name the pack's {@code name}
     * @param label the display label, possibly empty
     * @param requiresCore the raw {@code requires_core}, possibly empty
     * @param paths the declared paths
     * @param dependencies the declared dependencies
     * @param overrides the declared explicit overrides
     */
    public PackDescriptor(
            String packId,
            String packVersion,
            Optional<String> parentPack,
            String name,
            Optional<String> label,
            Optional<String> requiresCore,
            PackPaths paths,
            List<PackDependency> dependencies,
            List<PackOverride> overrides) {
        this(
                packId,
                packVersion,
                parentPack,
                name,
                label,
                requiresCore,
                paths,
                dependencies,
                overrides,
                SCHEMA_VERSION);
    }

    /**
     * Builds a descriptor that declares neither {@code pack_drg} nor {@code mutability_policy}.
     *
     * @param packId the pack's {@code pack_id}
     * @param packVersion the pack's {@code pack_version}
     * @param parentPack the pack's {@code parent_pack}, possibly empty
     * @param name the pack's {@code name}
     * @param label the display label, possibly empty
     * @param requiresCore the raw {@code requires_core}, possibly empty
     */
    public PackDescriptor(
            String packId,
            String packVersion,
            Optional<String> parentPack,
            String name,
            Optional<String> label,
            Optional<String> requiresCore) {
        this(packId, packVersion, parentPack, name, label, requiresCore, PackPaths.none(), List.of(), List.of());
    }

    /**
     * Builds a descriptor that declares no dependencies and no override.
     *
     * @param packId the pack's {@code pack_id}
     * @param packVersion the pack's {@code pack_version}
     * @param parentPack the pack's {@code parent_pack}, possibly empty
     * @param name the pack's {@code name}
     * @param label the display label, possibly empty
     * @param requiresCore the raw {@code requires_core}, possibly empty
     * @param paths the declared paths
     */
    public PackDescriptor(
            String packId,
            String packVersion,
            Optional<String> parentPack,
            String name,
            Optional<String> label,
            Optional<String> requiresCore,
            PackPaths paths) {
        this(packId, packVersion, parentPack, name, label, requiresCore, paths, List.of(), List.of());
    }

    /**
     * Builds a descriptor that declares no override.
     *
     * @param packId the pack's {@code pack_id}
     * @param packVersion the pack's {@code pack_version}
     * @param parentPack the pack's {@code parent_pack}, possibly empty
     * @param name the pack's {@code name}
     * @param label the display label, possibly empty
     * @param requiresCore the raw {@code requires_core}, possibly empty
     * @param paths the declared paths
     * @param dependencies the declared dependencies
     */
    public PackDescriptor(
            String packId,
            String packVersion,
            Optional<String> parentPack,
            String name,
            Optional<String> label,
            Optional<String> requiresCore,
            PackPaths paths,
            List<PackDependency> dependencies) {
        this(packId, packVersion, parentPack, name, label, requiresCore, paths, dependencies, List.of());
    }

    /**
     * Checks that every field is present, that the version is {@value #SCHEMA_VERSION} and that the overrides are
     * unique (design section 3, step 2).
     *
     * @param packId the pack's {@code pack_id}
     * @param packVersion the pack's {@code pack_version}
     * @param parentPack the pack's {@code parent_pack}, possibly empty
     * @param name the pack's {@code name}
     * @param label the display label, possibly empty
     * @param requiresCore the raw {@code requires_core}, possibly empty
     * @param paths the declared paths
     * @param dependencies the declared dependencies
     * @param overrides the declared explicit overrides
     * @param schemaVersion the declared {@code schema_version}
     * @param fallbackProfile the declared fallback profile, possibly empty
     * @throws IllegalArgumentException when the version is not {@value #SCHEMA_VERSION}, or when an override repeats
     *     another ({@link #repeatedOverride})
     */
    public PackDescriptor {
        Objects.requireNonNull(packId, "packId");
        Objects.requireNonNull(packVersion, "packVersion");
        Objects.requireNonNull(parentPack, "parentPack");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(requiresCore, "requiresCore");
        Objects.requireNonNull(paths, "paths");
        Objects.requireNonNull(dependencies, "dependencies");
        Objects.requireNonNull(overrides, "overrides");
        Objects.requireNonNull(schemaVersion, "schemaVersion");
        Objects.requireNonNull(fallbackProfile, "fallbackProfile");
        if (!SCHEMA_VERSION.equals(schemaVersion)) {
            throw new IllegalArgumentException(
                    "schema_version is " + schemaVersion + "; a descriptor is version " + SCHEMA_VERSION);
        }
        dependencies = List.copyOf(dependencies);
        overrides = List.copyOf(overrides);
        Optional<String> repeated = repeatedOverride(overrides);
        if (repeated.isPresent()) {
            throw new IllegalArgumentException("overrides " + repeated.get());
        }
    }

    /**
     * The level the display label happens to spell, for the callers that still place a pack by level.
     *
     * <p><b>Temporary.</b> The label decides nothing (DC-20); this accessor keeps the placement code that the
     * retirement of the level removes compiling until then, and goes with {@link PackLevel}.
     *
     * @return the level whose token the label is; empty when there is no label or it spells no level
     */
    public Optional<PackLevel> declaredLevel() {
        return label.flatMap(PackLevel::fromToken);
    }

    /**
     * The settlements among the overrides, in file order.
     *
     * @return the settlements
     */
    public List<PackOverride.Settlement> settlements() {
        return overrides.stream()
                .filter(PackOverride.Settlement.class::isInstance)
                .map(PackOverride.Settlement.class::cast)
                .toList();
    }

    /**
     * The first entry that repeats another of one descriptor, when there is one (design section 3, step 2):
     * {@code (artifact, replaces)}, {@code (preset, replaces)} and {@code (artifact, member)} are each unique, and an
     * artifact never carries both a replacement and a settlement. Artifacts are the same when their bare URNs are, so
     * {@code directive:X} and {@code core::directive:X} name one artifact, since the {@code <pack>::} qualifier says
     * where it is read, not which artifact it is.
     *
     * @param overrides the entries, in file order
     * @return what the repeating entry repeats, worded for a reason; empty when every entry is unique
     */
    public static Optional<String> repeatedOverride(List<PackOverride> overrides) {
        Set<List<String>> seen = new HashSet<>();
        Set<String> replaced = new HashSet<>();
        Set<String> settled = new HashSet<>();
        for (PackOverride override : overrides) {
            List<String> key =
                    switch (override) {
                        case PackOverride.Replacement r -> List.of("replaces", identity(r.artifact()), r.replaces());
                        case PackOverride.PresetReplacement p -> List.of("preset", p.preset(), p.replaces());
                        case PackOverride.Settlement s -> List.of("member", identity(s.artifact()), s.member());
                    };
            if (!seen.add(key)) {
                return Optional.of(describe(override) + " more than once");
            }
            boolean both =
                    switch (override) {
                        case PackOverride.Replacement r ->
                            replaced.add(identity(r.artifact())) && settled.contains(identity(r.artifact()));
                        case PackOverride.Settlement s ->
                            settled.add(identity(s.artifact())) && replaced.contains(identity(s.artifact()));
                        case PackOverride.PresetReplacement p -> false;
                    };
            if (both) {
                return Optional.of("both replaces and settles the artifact `" + artifactOf(override) + "`");
            }
        }
        return Optional.empty();
    }

    private static String describe(PackOverride override) {
        return switch (override) {
            case PackOverride.Replacement r -> "replaces the artifact `" + r.artifact() + "` of " + r.replaces();
            case PackOverride.PresetReplacement p -> "replaces the preset `" + p.preset() + "` of " + p.replaces();
            case PackOverride.Settlement s -> "settles the artifact `" + s.artifact() + "` for " + s.member();
        };
    }

    private static String artifactOf(PackOverride override) {
        return switch (override) {
            case PackOverride.Replacement r -> r.artifact();
            case PackOverride.Settlement s -> s.artifact();
            case PackOverride.PresetReplacement p -> p.preset();
        };
    }

    private static String identity(String artifact) {
        try {
            return PackQualifiedReference.parse(artifact).urn();
        } catch (IllegalArgumentException malformed) {
            return artifact;
        }
    }
}
