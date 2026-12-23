package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.domain.PackCatalogRepository;
import ai.speckitty.charter.packs.domain.PackDescriptorRepository;
import ai.speckitty.charter.packs.domain.PackRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The lifecycles and guards a mission type's definition may name (ADR-0089 decisions 10 and 11): a reference to another
 * pack resolves through the writer's {@code depends_on} closure, under an activation among the packs of its composed
 * closure, else among the registered packs as registration resolves it; an unreadable pack the read does not need
 * refuses nothing.
 */
@DisplayName("The definition scope resolves a pack's references through its depends_on closure")
class DefinitionScopeTest {

    private static final String TYPE_ULID = "01M6ZRYK00000000000000T1PE";
    private static final String LIB_ULID = "01M6ZRYK00000000000000A1B0";
    private static final String OTHER_ULID = "01M6ZRYK00000000000000T0HR";

    private static final PackIdentifier TYPE = new PackIdentifier("type");
    private static final PackIdentifier LIB_ONE = new PackIdentifier("lib-one");
    private static final PackIdentifier LIB_TWO = new PackIdentifier("lib-two");
    private static final PackIdentifier OTHER = new PackIdentifier("other");
    private static final PackIdentifier BROKEN = new PackIdentifier("broken");

    private final Map<PackIdentifier, Pack> stored = new LinkedHashMap<>();

    /** The configured packs whose pack.yaml predates descriptor 2.0, each with the raw pack_id it declares. */
    private final Map<PackIdentifier, String> preSchemaTwo = new LinkedHashMap<>();

    /** An artifact of a kind and id, all the scope reads of it. */
    private record Stub(ArtifactKind kind, PackIdentifier packId, String localId) implements CharterArtifact {
        @Override
        public Optional<String> schemaVersion() {
            return Optional.of("1.0");
        }

        @Override
        public String label() {
            return localId;
        }

        @Override
        public Optional<String> description() {
            return Optional.empty();
        }
    }

    private static PackDescriptor descriptor(String ulid, String name, String... dependsOn) {
        return new PackDescriptor(
                ulid,
                "1.0.0",
                Optional.empty(),
                name,
                Optional.empty(),
                Optional.empty(),
                PackPaths.none(),
                List.of(dependsOn).stream()
                        .map(id -> new PackDependency(id, ">=1.0"))
                        .toList());
    }

    private void pack(PackIdentifier id, PackDescriptor descriptor, String... guards) {
        Pack.Builder builder = Pack.builder().id(id).descriptor(descriptor);
        for (String guard : guards) {
            builder.artifact(new Stub(ArtifactKind.GUARD, id, guard));
        }
        stored.put(id, builder.build());
    }

    private PackCatalogRepository catalog() {
        return () -> java.util.stream.Stream.concat(stored.keySet().stream(), preSchemaTwo.keySet().stream())
                .map(id -> new ConfiguredPack(id))
                .toList();
    }

    private PackDescriptorRepository descriptors() {
        return new PackDescriptorRepository() {
            @Override
            public PackDescriptor get(PackIdentifier pack) {
                return find(pack).orElseThrow();
            }

            @Override
            public Optional<PackDescriptor> find(PackIdentifier pack) {
                if (pack.equals(BROKEN)) {
                    throw new CharterRefusal(RefusalCode.PACK_UNREADABLE, "pack broken: its pack.yaml cannot be read");
                }
                if (preSchemaTwo.containsKey(pack)) {
                    throw SchemaTwoUpgrade.refusal(
                            pack.value(),
                            Optional.of("1.0"),
                            Optional.of(preSchemaTwo.get(pack)),
                            Optional.of(pack.value()),
                            false);
                }
                return Optional.ofNullable(stored.get(pack)).map(Pack::descriptor);
            }

            @Override
            public void save(PackIdentifier pack, PackDescriptor descriptor) {
                throw new UnsupportedOperationException();
            }
        };
    }

    private PackRepository packs() {
        return new PackRepository() {
            @Override
            public Pack load(PackIdentifier pack) {
                return Optional.ofNullable(stored.get(pack)).orElseThrow();
            }

            @Override
            public Loaded loadDeclared(
                    PackIdentifier pack, ai.speckitty.charter.packs.domain.PackNodeRepository.Unreadable unreadable) {
                throw new UnsupportedOperationException();
            }
        };
    }

    private DefinitionScope read(List<PackIdentifier> closure) {
        return DefinitionScope.read(List.of(TYPE), closure, Map.of(), catalog(), descriptors(), packs());
    }

    @Test
    @DisplayName("a qualified reference resolves in a pack of the writer's depends_on closure, and nowhere else")
    void aQualifiedReferenceResolvesInTheWritersClosureOnly() {
        pack(TYPE, descriptor(TYPE_ULID, "type", LIB_ULID));
        pack(LIB_ONE, descriptor(LIB_ULID, "lib"), "review-ready");
        pack(OTHER, descriptor(OTHER_ULID, "other"), "review-ready");

        DefinitionScope scope = read(List.of());

        assertThat(scope.find("type", Optional.of("lib"), ArtifactKind.GUARD, "review-ready"))
                .hasValueSatisfying(found -> assertThat(found.pack()).isEqualTo("lib"));
        assertThat(scope.find("type", Optional.empty(), ArtifactKind.GUARD, "review-ready"))
                .as("a bare reference names the writer's own pack, which holds no such guard")
                .isEmpty();
        assertThat(scope.find("type", Optional.of("other"), ArtifactKind.GUARD, "review-ready"))
                .as("a pack outside the writer's depends_on closure answers no reference")
                .isEmpty();
        assertThat(scope.find("lib", Optional.of("type"), ArtifactKind.GUARD, "review-ready"))
                .as("the closure is the writer's: lib does not depend on type")
                .isEmpty();
    }

    @Test
    @DisplayName(
            "under an activation a depends_on target resolves among its closure's packs; else as registration does")
    void aTargetResolvesInTheActivationsClosureElseAsRegistrationDoes() {
        pack(TYPE, descriptor(TYPE_ULID, "type", LIB_ULID));
        pack(LIB_ONE, descriptor(LIB_ULID, "lib"), "from-one");
        pack(LIB_TWO, descriptor(LIB_ULID, "lib"), "from-two");

        DefinitionScope underActivation = read(List.of(TYPE, LIB_TWO));
        DefinitionScope registered = read(List.of());

        assertThat(underActivation.find("type", Optional.of("lib"), ArtifactKind.GUARD, "from-two"))
                .as("the activation composed type with lib-two")
                .isPresent();
        assertThat(underActivation.find("type", Optional.of("lib"), ArtifactKind.GUARD, "from-one"))
                .isEmpty();
        assertThat(registered.find("type", Optional.of("lib"), ArtifactKind.GUARD, "from-one"))
                .as("among the registered packs, the first that declares the pack_id, as registration resolves it")
                .isPresent();
    }

    @Test
    @DisplayName("a registered pack the read does not need refuses nothing, even when its pack.yaml cannot be read")
    void anUnreadablePackTheReadDoesNotNeedRefusesNothing() {
        pack(TYPE, descriptor(TYPE_ULID, "type", LIB_ULID));
        pack(LIB_ONE, descriptor(LIB_ULID, "lib"), "review-ready");
        stored.put(BROKEN, stored.get(LIB_ONE)); // listed by the catalog; its descriptor read refuses

        DefinitionScope scope = read(List.of());

        assertThat(scope.find("type", Optional.of("lib"), ArtifactKind.GUARD, "review-ready"))
                .isPresent();
    }

    @Test
    @DisplayName("a pack the read already loaded is not loaded again")
    void aLoadedPackIsNotLoadedAgain() {
        pack(TYPE, descriptor(TYPE_ULID, "type"), "own");
        Pack loaded = stored.remove(TYPE);

        DefinitionScope scope =
                DefinitionScope.read(List.of(TYPE), List.of(), Map.of(TYPE, loaded), catalog(), descriptors(), packs());

        assertThat(scope.find("type", Optional.empty(), ArtifactKind.GUARD, "own"))
                .isPresent();
    }

    @Test
    @DisplayName("a pre-2.0 pack in the closure refuses the read with its remedy (ADR-0095); one outside it does not")
    void aPreSchemaTwoPackInTheClosureRefusesTheRead() {
        pack(TYPE, descriptor(TYPE_ULID, "type", LIB_ULID));
        preSchemaTwo.put(LIB_ONE, LIB_ULID);

        CharterRefusal refused =
                org.assertj.core.api.Assertions.catchThrowableOfType(CharterRefusal.class, () -> read(List.of()));

        assertThat(refused)
                .as("the dependency is pre-2.0: no read serves the closure that holds it")
                .isNotNull();
        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(SchemaTwoUpgrade.isPreSchemaTwo(refused)).isTrue();

        preSchemaTwo.clear();
        pack(LIB_ONE, descriptor(LIB_ULID, "lib"), "review-ready");
        preSchemaTwo.put(OTHER, OTHER_ULID);
        assertThat(read(List.of()).find("type", Optional.of("lib"), ArtifactKind.GUARD, "review-ready"))
                .as("a pre-2.0 pack the type's closure does not reach refuses nothing")
                .isPresent();
    }
}
