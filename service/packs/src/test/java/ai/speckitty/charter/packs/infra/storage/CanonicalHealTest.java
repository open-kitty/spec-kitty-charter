package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.application.PackRevision;
import ai.speckitty.charter.packs.application.PackVersionHistory.Entry;
import ai.speckitty.charter.packs.domain.Guide;
import ai.speckitty.charter.packs.domain.Toolguide;
import ai.speckitty.charter.packs.domain.ToolguideIdentifier;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The heal of a per-artifact or relationship write (ADR-0093, design §2.4): before the first service write to a pack
 * whose version the history does not know, the pack's canonical revision is recorded, immediately before the swap. A
 * write refused before the swap records nothing, a swap that fails leaves the baseline recorded and the pack as it was,
 * a fixed set of locations has no history to heal, and a history that cannot be read refuses the write.
 */
class CanonicalHealTest {

    private static final PackIdentifier PACK = new PackIdentifier("pack-a");
    private static final YamlSerializationStrategy STRATEGY = new YamlSerializationStrategy();

    /** A registered shard as a registration writes it: stamped, so the reserved-shard rule takes it. */
    private static final String SHARD = """
            schema_version: '1.0'
            generated_at: '2026-01-01T00:00:00Z'
            generated_by: charter-registration
            nodes: []
            edges: []
            """;

    /** A stamped shard whose one edge names a relation no edge may carry: the write adds a fault and is refused. */
    private static final String SHARD_WITH_A_FAULT = """
            schema_version: '1.0'
            generated_at: '2026-01-01T00:00:00Z'
            generated_by: charter-registration
            nodes: []
            edges:
            - source: tactic:alpha-tactic
              target: tactic:beta-tactic
              relation: frobs
            """;

    /** {@code pack-a} placed in the pack domain as an operator would, without its deliberately unreadable tactic. */
    private static Path placed(Path host) throws IOException {
        Path live = placedWithItsFault(host);
        Files.delete(live.resolve("broken-tactic.tactic.yaml"));
        return live;
    }

    private static Path placedWithItsFault(Path host) throws IOException {
        Path packs = Files.createDirectories(host.resolve("packs"));
        Path live = packs.resolve("pack-a");
        Files.move(PackFixtures.copyOf("pack-a", host.resolve("source")), live);
        return live;
    }

    private static Toolguide toolguide(String id) {
        return Toolguide.builder()
                .id(new ToolguideIdentifier(id))
                .packId(PACK)
                .schemaVersion("1.0")
                .tool("ripgrep")
                .title("Use ripgrep")
                .guide(Guide.of("How to use the tool."))
                .summary("How to search.")
                .build();
    }

    private static CanonicalRevision canonical() {
        return new CanonicalRevision(new FileSystemPackInspector(STRATEGY), new WholePackStore(STRATEGY));
    }

    private static Map<String, String> snapshot(Path directory) {
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> walk = Files.walk(directory)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                files.put(directory.relativize(file).toString(), Files.readString(file, StandardCharsets.UTF_8));
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        return files;
    }

    private static List<String> hiddenBeside(Path live) throws IOException {
        try (Stream<Path> siblings = Files.list(live.getParent())) {
            return siblings.map(sibling -> sibling.getFileName().toString())
                    .filter(name -> name.startsWith(".pack-"))
                    .toList();
        }
    }

    @Test
    void aPlacedPacksFirstWriteRecordsItsCanonicalRevisionAndTheNextWriteLeavesItAlone(@TempDir Path host)
            throws IOException {
        Path live = placed(host);
        PackCommitStore store = new PackCommitStore(new StorageRootLocations(live.getParent()), STRATEGY);
        PackRevision raw = PackCommitStore.revisionOf(live, "pack-a");
        Optional<PackRevision> canonicalBefore = canonical().canonicalOf(live, "pack-a");
        assertThat(store.versionHistory("pack-a"))
                .as("a pack placed as files has no history")
                .isEmpty();
        assertThat(canonicalBefore)
                .as("the placed files hold no manifest, which a registration of them stamps")
                .isPresent()
                .get()
                .isNotEqualTo(raw);

        PackRevision written = store.commit(PACK, null, toolguide("ripgrep"), SHARD);

        assertThat(store.versionHistory("pack-a"))
                .extracting(Entry::packVersion, Entry::revision)
                .as("the baseline is the canonical revision of the files before the write, not the written one")
                .containsExactly(org.assertj.core.groups.Tuple.tuple(
                        "1.2.3", canonicalBefore.get().token()));
        assertThat(written.token()).isNotEqualTo(canonicalBefore.get().token());
        assertThat(hiddenBeside(live)).as("the canonical copy is cleaned up").isEmpty();

        List<Entry> afterFirst = store.versionHistory("pack-a");
        store.commit(PACK, null, toolguide("fd"), SHARD);

        assertThat(store.versionHistory("pack-a"))
                .as("the version is known now: a later write records nothing")
                .isEqualTo(afterFirst);
    }

    @Test
    void aWriteTheRevalidationRefusesRecordsNothing(@TempDir Path host) throws IOException {
        Path live = placed(host);
        PackCommitStore store = new PackCommitStore(new StorageRootLocations(live.getParent()), STRATEGY);
        Map<String, String> before = snapshot(live);

        assertThatThrownBy(() -> store.commit(PACK, null, toolguide("fd"), SHARD_WITH_A_FAULT))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.VALIDATION_FAILED));

        assertThat(snapshot(live)).as("nothing is written").isEqualTo(before);
        assertThat(store.versionHistory("pack-a"))
                .as("the heal runs after the write is judged")
                .isEmpty();
        assertThat(live.getParent().resolve(".history")).doesNotExist();
    }

    @Test
    void aSwapThatFailsAfterTheHealLeavesTheBaselineRecordedAndThePackAsItWas(@TempDir Path host) throws IOException {
        Path live = placed(host);
        StorageRootLocations locations = new StorageRootLocations(live.getParent());
        PackCommitStore store = CommitStores.swappingWith(locations, STRATEGY, (staging, target) -> {
            throw new IOException("injected: the swap fails");
        });
        PackRevision canonicalBefore = canonical().canonicalOf(live, "pack-a").orElseThrow();
        Map<String, String> before = snapshot(live);

        assertThatThrownBy(() -> store.commit(PACK, null, toolguide("ripgrep"), SHARD))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_UNREADABLE));

        assertThat(snapshot(live)).as("the pack is as it was").isEqualTo(before);
        assertThat(store.versionHistory("pack-a"))
                .extracting(Entry::revision)
                .as("the baseline is the pack's canonical revision, which it still has")
                .containsExactly(canonicalBefore.token());
    }

    @Test
    void aFixedSetOfLocationsHasNoHistoryAndTheWriteLands(@TempDir Path host) throws IOException {
        Path live = placed(host);
        Locations fixed = () -> List.of(new PackLocation("pack-a", PackLevel.ORG, live));
        PackCommitStore store = new PackCommitStore(fixed, STRATEGY);

        PackRevision written = store.commit(PACK, null, toolguide("ripgrep"), SHARD);

        assertThat(written).isEqualTo(PackCommitStore.revisionOf(live, "pack-a"));
        try (Stream<Path> walk = Files.walk(host)) {
            assertThat(walk.map(path -> path.getFileName().toString()))
                    .as("no history is written anywhere")
                    .doesNotContain(".history");
        }
    }

    @Test
    void aHistoryThatCannotBeReadRefusesTheWriteAndChangesNothing(@TempDir Path host) throws IOException {
        Path live = placed(host);
        PackCommitStore store = new PackCommitStore(new StorageRootLocations(live.getParent()), STRATEGY);
        Path history = Files.createDirectories(live.getParent().resolve(".history"));
        Files.writeString(history.resolve("pack-a.json"), "{ not json");
        Map<String, String> before = snapshot(live);

        assertThatThrownBy(() -> store.commit(PACK, null, toolguide("ripgrep"), SHARD))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refusal -> assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_UNREADABLE));

        assertThat(snapshot(live)).as("the pack is unchanged").isEqualTo(before);
        assertThat(history.resolve("pack-a.json")).hasContent("{ not json");
        assertThat(hiddenBeside(live)).as("no staging residue").isEmpty();
    }

    @Test
    void aPerArtifactRemovalHealsToo(@TempDir Path host) throws IOException {
        Path live = placed(host);
        PackCommitStore store = new PackCommitStore(new StorageRootLocations(live.getParent()), STRATEGY);
        PackRevision canonicalBefore = canonical().canonicalOf(live, "pack-a").orElseThrow();

        store.remove(PACK, List.of("beta-tactic.tactic.yaml"), null, Map.of());

        assertThat(store.versionHistory("pack-a")).extracting(Entry::revision).containsExactly(canonicalBefore.token());
    }

    @Test
    void aPackARegistrationWouldRefuseHasNoCanonicalFormAndFallsBackToItsRawRevision(@TempDir Path host)
            throws IOException {
        Path live = placedWithItsFault(host);

        assertThat(canonical().canonicalOf(live, "pack-a"))
                .as("its tactic does not read, so a registration of these files is refused")
                .isEmpty();
        assertThat(canonical().of(live, "pack-a")).isEqualTo(PackCommitStore.revisionOf(live, "pack-a"));
        assertThat(hiddenBeside(live)).as("the canonical copy is cleaned up").isEmpty();
    }
}
