package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.application.PackWriteGeneration;
import ai.speckitty.charter.packs.application.RegistryWriteLock;
import ai.speckitty.charter.packs.application.StagedPack;
import ai.speckitty.charter.packs.domain.Guide;
import ai.speckitty.charter.packs.domain.Toolguide;
import ai.speckitty.charter.packs.domain.ToolguideIdentifier;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The storage checks of every write path, over the production {@link StorageRootLocations}, whatever level the pack
 * declares (ADR-0038 as amended 2026-10-31, ADR-0081 D8). A pack whose real directory is outside the configuration root
 * is the operator's: the whole pack domain linked out of it, or one pack entry linked out. The create answers
 * {@code 422 validation_failed}, the replace and a granular write {@code 500 pack_unreadable}, the removal
 * {@code 409 registration_conflict}; each path keeps its own code, and nothing outside the configuration root is written
 * or deleted. The same writes into a pack domain inside the configuration root are done.
 */
class LinkedPackDomainWritesTest {

    private static final PackIdentifier PACK = new PackIdentifier("pack-a");
    private static final String FRESH = "fresh-pack";
    private static final String SHARD =
            "schema_version: '1.0'\ngenerated_at: '2026-01-01T00:00:00Z'\ngenerated_by: charter-registration\nnodes: []\nedges: []\n";
    private static final String READ_ONLY_DETAIL =
            "is linked from outside the configuration root; it is read-only through the service";

    @TempDir
    Path host;

    private final YamlSerializationStrategy strategy = new YamlSerializationStrategy();

    // ---- the pack domain linked out of the configuration root -----------------------------------------------------

    @ParameterizedTest(name = "a pack that declares pack_level {0}")
    @ValueSource(strings = {"built-in", "org"})
    void aCreateIntoALinkedOutDomainIsRefusedAndWritesNothingOutside(String level) throws IOException {
        Path shared = linkedOutDomain(level);
        StorageRootLocations locations = new StorageRootLocations(host.resolve("config/packs"));
        PackCommitStore store = wholePackStore(locations);
        StagedPack staged = staged(level);
        Map<String, String> before = snapshot(shared);

        assertThatThrownBy(() -> store.requireWritableLocation(FRESH))
                .as("the registration's location step")
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.VALIDATION_FAILED))
                .hasMessageContaining(FRESH)
                .hasMessageContaining("read-only");
        assertThatThrownBy(() -> store.create(FRESH, staged))
                .as("the create itself, before it stages anything")
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.VALIDATION_FAILED))
                .hasMessageContaining(FRESH);

        assertThat(snapshot(shared))
                .as("nothing is written outside the configuration root")
                .isEqualTo(before);
        assertThat(entries(shared))
                .as("no entry, staging or history is left there")
                .containsExactly("pack-a");
    }

    @ParameterizedTest(name = "a pack that declares pack_level {0}")
    @ValueSource(strings = {"built-in", "org"})
    void aReplaceInALinkedOutDomainIsRefusedAndChangesNothing(String level) throws IOException {
        Path shared = linkedOutDomain(level);
        PackCommitStore store = wholePackStore(new StorageRootLocations(host.resolve("config/packs")));
        StagedPack staged = staged(level);
        Map<String, String> before = snapshot(shared);

        assertThatThrownBy(() -> store.requireWritableLocation("pack-a"))
                .as("the registration's location step, which a dry run passes too, answers as the replace does")
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.PACK_UNREADABLE))
                .hasMessage("pack pack-a " + READ_ONLY_DETAIL);
        assertThatThrownBy(() -> store.replaceWhole(PACK, staged))
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.PACK_UNREADABLE))
                .hasMessage("pack pack-a " + READ_ONLY_DETAIL);

        assertThat(snapshot(shared)).isEqualTo(before);
        assertThat(entries(shared)).containsExactly("pack-a");
    }

    @ParameterizedTest(name = "a pack that declares pack_level {0}")
    @ValueSource(strings = {"built-in", "org"})
    void aRemovalFromALinkedOutDomainIsRefusedAndDeletesNothing(String level) throws IOException {
        Path shared = linkedOutDomain(level);
        StorageRootLocations locations = new StorageRootLocations(host.resolve("config/packs"));
        CommitStorePackWriteStore writes =
                new CommitStorePackWriteStore(locations, strategy, wholePackStore(locations));
        Map<String, String> before = snapshot(shared);

        assertThatThrownBy(() -> writes.requireRemovable(PACK))
                .as("the uninstall's location step")
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.REGISTRATION_CONFLICT))
                .hasMessage("The pack pack-a is in a read-only location; only a pack the service stores is removed.");
        assertThatThrownBy(() -> writes.removeWhole(PACK))
                .as("the removal itself, before its rename")
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.REGISTRATION_CONFLICT))
                .hasMessage("The pack pack-a is in a read-only location; only a pack the service stores is removed.");

        assertThat(snapshot(shared))
                .as("nothing is deleted outside the configuration root")
                .isEqualTo(before);
        assertThat(entries(shared)).containsExactly("pack-a");
    }

    @ParameterizedTest(name = "a pack that declares pack_level {0}")
    @ValueSource(strings = {"built-in", "org"})
    void aGranularWriteIntoALinkedOutDomainIsRefusedAndChangesNothing(String level) throws IOException {
        Path shared = linkedOutDomain(level);
        PackCommitStore store = new PackCommitStore(new StorageRootLocations(host.resolve("config/packs")), strategy);
        Map<String, String> before = snapshot(shared);

        assertThatThrownBy(() -> store.commit(PACK, null, toolguide(), SHARD))
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.PACK_UNREADABLE))
                .hasMessage("pack pack-a " + READ_ONLY_DETAIL);

        assertThat(snapshot(shared)).isEqualTo(before);
        assertThat(entries(shared)).containsExactly("pack-a");
    }

    // ---- one pack entry linked out of the configuration root ------------------------------------------------------

    @ParameterizedTest(name = "a pack that declares pack_level {0}")
    @ValueSource(strings = {"built-in", "org"})
    void aPackEntryLinkedOutIsRefusedOnEveryWritePathWithItsOwnCode(String level) throws IOException {
        Path packs = Files.createDirectories(host.resolve("config/packs"));
        Path target =
                declaring(PackFixtures.copyOf("pack-a", Files.createDirectories(host.resolve("checkout"))), level);
        SymbolicLinks.create(packs.resolve("pack-a"), target);
        StorageRootLocations locations = new StorageRootLocations(packs);
        PackCommitStore store = wholePackStore(locations);
        CommitStorePackWriteStore writes = new CommitStorePackWriteStore(locations, strategy, store);
        Map<String, String> before = snapshot(target);

        assertThatThrownBy(() -> store.requireWritableLocation("pack-a"))
                .as("a registration over the link")
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.VALIDATION_FAILED))
                .hasMessage("The pack directory pack-a is not a plain directory of the pack domain; a pack is stored"
                        + " at <config-root>/packs/<packId>.");
        assertThatThrownBy(() -> store.commit(PACK, null, toolguide(), SHARD))
                .as("a granular write through the link")
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.PACK_UNREADABLE))
                .hasMessage("pack pack-a " + READ_ONLY_DETAIL);
        assertThatThrownBy(() -> writes.removeWhole(PACK))
                .as("the removal of the link")
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.REGISTRATION_CONFLICT))
                .hasMessage("The pack pack-a is a link; remove the link to remove it.");

        assertThat(Files.isSymbolicLink(packs.resolve("pack-a"))).isTrue();
        assertThat(snapshot(target)).isEqualTo(before);
    }

    @ParameterizedTest(name = "a pack that declares pack_level {0}")
    @ValueSource(strings = {"built-in", "org"})
    void aPackInAFixedLocationIsNotRemoved(String level) throws IOException {
        Path fixed = declaring(PackFixtures.copyOf("pack-a", Files.createDirectories(host.resolve("fixed"))), level);
        Locations locations = new Locations() {
            @Override
            public List<PackLocation> all() {
                return List.of(new PackLocation("pack-a", PackLevel.ORG, fixed));
            }

            @Override
            public Optional<Path> writeRoot() {
                return Optional.of(host.resolve("config/packs"));
            }
        };
        CommitStorePackWriteStore writes =
                new CommitStorePackWriteStore(locations, strategy, new PackCommitStore(locations, strategy));
        Map<String, String> before = snapshot(fixed);

        assertThatThrownBy(() -> writes.removeWhole(PACK))
                .isInstanceOfSatisfying(
                        CharterRefusal.class, r -> assertThat(r.code()).isEqualTo(RefusalCode.REGISTRATION_CONFLICT))
                .hasMessage("The pack pack-a is in a read-only location; only a pack the service stores is removed.");

        assertThat(snapshot(fixed)).isEqualTo(before);
    }

    // ---- the controls: a pack domain inside the configuration root ------------------------------------------------

    @ParameterizedTest(name = "a pack that declares pack_level {0}")
    @ValueSource(strings = {"built-in", "org"})
    void theSameWritesIntoADomainInsideTheConfigurationRootAreDone(String level) throws IOException {
        Path packs = Files.createDirectories(host.resolve("config/packs"));
        declaring(PackFixtures.copyOf("pack-a", packs), level);
        StorageRootLocations locations = new StorageRootLocations(packs);
        PackCommitStore store = wholePackStore(locations);
        CommitStorePackWriteStore writes = new CommitStorePackWriteStore(locations, strategy, store);

        store.requireWritableLocation(FRESH);
        store.requireWritableLocation(PACK.value());
        store.create(FRESH, staged(level));
        assertThat(packs.resolve(FRESH).resolve("pack.yaml")).as("created").isRegularFile();

        store.commit(PACK, null, toolguide(), SHARD);
        assertThat(packs.resolve("pack-a/ripgrep.toolguide.yaml"))
                .as("written per artifact")
                .isRegularFile();

        store.replaceWhole(PACK, staged(level));
        assertThat(packs.resolve("pack-a/ripgrep.toolguide.yaml"))
                .as("replaced whole: the staged tree holds no toolguide")
                .doesNotExist();

        writes.requireRemovable(PACK);
        writes.removeWhole(PACK);
        assertThat(packs.resolve("pack-a")).as("removed").doesNotExist();
    }

    // ---- fixtures -------------------------------------------------------------------------------------------------

    /**
     * {@code host/config/packs} linked to {@code host/shared-packs}, outside the configuration root, holding
     * {@code pack-a} at the declared level.
     *
     * @return the real directory of the linked-out domain
     */
    private Path linkedOutDomain(String level) throws IOException {
        Path config = Files.createDirectories(host.resolve("config"));
        Path shared = Files.createDirectories(host.resolve("shared-packs"));
        declaring(PackFixtures.copyOf("pack-a", shared), level);
        SymbolicLinks.create(config.resolve("packs"), shared);
        return shared.toRealPath();
    }

    /** A staged upload of {@code pack-a} at the declared level, readable whole. */
    private StagedPack staged(String level) throws IOException {
        Path stage = Files.createDirectories(host.resolve("stage"));
        Path upload = stage.resolve("pack-a");
        if (Files.exists(upload)) {
            return new StagedPack(upload);
        }
        upload = PackFixtures.copyOf("pack-a", stage);
        Files.delete(upload.resolve(PackFixtures.BROKEN_FILE));
        return new StagedPack(declaring(upload, level));
    }

    private static Path declaring(Path pack, String level) throws IOException {
        Path descriptor = pack.resolve("pack.yaml");
        String text = Files.readString(descriptor, StandardCharsets.UTF_8);
        Files.writeString(descriptor, text.replace("pack_level: org", "pack_level: " + level), StandardCharsets.UTF_8);
        return pack;
    }

    private PackCommitStore wholePackStore(Locations locations) {
        return CommitStores.over(
                locations, strategy, new RegistryWriteLock(Duration.ofSeconds(5)), new PackWriteGeneration());
    }

    private static Toolguide toolguide() {
        return Toolguide.builder()
                .id(new ToolguideIdentifier("ripgrep"))
                .packId(PACK)
                .schemaVersion("1.0")
                .tool("ripgrep")
                .title("Use ripgrep")
                .guide(Guide.of("How to use the tool."))
                .summary("How to search.")
                .build();
    }

    /** The names directly in {@code directory}, hidden ones included, sorted. */
    private static List<String> entries(Path directory) throws IOException {
        try (Stream<Path> listed = Files.list(directory)) {
            return listed.map(entry -> String.valueOf(entry.getFileName()))
                    .sorted()
                    .toList();
        }
    }

    private static Map<String, String> snapshot(Path directory) {
        Map<String, String> out = new TreeMap<>();
        try (Stream<Path> files = Files.walk(directory)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                out.put(directory.relativize(file).toString(), Files.readString(file));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out;
    }
}
