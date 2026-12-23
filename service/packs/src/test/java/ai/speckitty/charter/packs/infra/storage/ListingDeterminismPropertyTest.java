package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.application.ClosureQueries;
import ai.speckitty.charter.packs.application.ConsistentRead;
import ai.speckitty.charter.packs.application.OfferingReadService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The guarantee #823's built-in-first test protected, verified directly (design §14.8, FR-028): the configured-packs
 * listing, the fingerprint folded over it and the closure digest are deterministic, and move when, and only when, the
 * packs or their content do. A pack's {@code pack_level} label has no position: it is part of its {@code pack.yaml},
 * nothing more.
 *
 * <p>The file system lists its entries in an order this test cannot choose, so the listing's seam feeds the entries
 * in each order instead ({@link StorageRootLocations#StorageRootLocations(Path, UnaryOperator)}), and every permutation
 * of the set is tried. The listing sorts what it reads straight after the seam (its entries by path, its locations by
 * name), so the permutations cannot fail while those sorts stand: what they pin is that no step between the file
 * system and the fingerprint takes its order from the file system, should a sort be dropped or the fold move ahead of
 * it. The fingerprint's sensitivity, to content, membership and name, is what the other tests show.
 */
class ListingDeterminismPropertyTest {

    @TempDir
    Path host;

    private Path packs;

    /** Each pack of the set and the label its {@code pack.yaml} writes: absent, the three old tiers and free text. */
    private static final Map<String, Optional<String>> SET = labels();

    private static Map<String, Optional<String>> labels() {
        Map<String, Optional<String>> set = new LinkedHashMap<>();
        set.put("zz", Optional.of("built-in"));
        set.put("aa", Optional.empty());
        set.put("mm", Optional.of("org"));
        set.put("b-pack", Optional.of("project"));
        set.put("qq", Optional.of("Team tooling"));
        return set;
    }

    @BeforeEach
    void theSet() throws IOException {
        packs = Files.createDirectories(host.resolve("config/packs"));
        int serial = 0;
        for (Map.Entry<String, Optional<String>> pack : SET.entrySet()) {
            write(pack.getKey(), ulid(serial++), "1.0.0", pack.getValue(), "");
        }
    }

    @Test
    void everyEntryOrderGivesOneListingSortedByNameAndOneFingerprint() {
        List<String> byName = SET.keySet().stream().sorted().toList();
        Listing first = listing(UnaryOperator.identity());

        for (List<String> order : permutations(List.copyOf(SET.keySet()))) {
            Listing listed = listing(entries -> inOrder(entries, order));

            assertThat(listed.names()).as("listed from %s", order).isEqualTo(byName);
            assertThat(listed.fingerprint()).as("fingerprint from %s", order).isEqualTo(first.fingerprint());
            assertThat(listed.someOf()).as("fingerprintOf from %s", order).isEqualTo(first.someOf());
        }
    }

    @Test
    void aLabelHasNoPositionAndRelabellingMovesNoPack() throws IOException {
        List<String> before = listing(UnaryOperator.identity()).names();
        assertThat(before.indexOf("zz"))
                .as("a pack labelled built-in and named zz lists after aa")
                .isGreaterThan(before.indexOf("aa"));

        int serial = 0;
        for (String name : SET.keySet()) {
            write(name, ulid(serial++), "1.0.0", Optional.of(name.equals("aa") ? "built-in" : "project"), "");
        }

        assertThat(listing(UnaryOperator.identity()).names()).isEqualTo(before);
    }

    @Test
    void theFingerprintMovesWithContentMembershipAndNameAndARestoreRestoresIt() throws IOException {
        String base = listing(UnaryOperator.identity()).fingerprint();
        Path mm = packs.resolve("mm/pack.yaml");
        String mmText = Files.readString(mm);

        Files.writeString(mm, mmText.replace("pack_version: 1.0.0", "pack_version: 1.0.1"));
        assertThat(fingerprint()).as("a changed file").isNotEqualTo(base);
        Files.writeString(mm, mmText.replace("pack_level: org", "pack_level: project"));
        assertThat(fingerprint()).as("a changed label is a changed pack.yaml").isNotEqualTo(base);
        Files.writeString(mm, mmText);
        assertThat(fingerprint()).as("the content restored").isEqualTo(base);

        write("nn", ulid(9), "1.0.0", Optional.empty(), "");
        assertThat(fingerprint()).as("a pack added").isNotEqualTo(base);
        delete(packs.resolve("nn"));
        assertThat(fingerprint()).as("the pack removed again").isEqualTo(base);

        Files.move(packs.resolve("qq"), packs.resolve("qr"));
        assertThat(fingerprint()).as("a pack renamed").isNotEqualTo(base);
        Files.move(packs.resolve("qr"), packs.resolve("qq"));
        assertThat(fingerprint()).as("the name restored").isEqualTo(base);
    }

    /**
     * {@code charter-closure/v2} over a closure (DC-25): the closure {@code team} roots, which depends on {@code base},
     * gives one digest whatever order the entries are listed in and the roots are named in, and a change to a pack of
     * the closure moves it, a restore restoring it.
     */
    @Test
    void theClosureDigestIsDeterministicAndFollowsTheClosuresContent() throws IOException {
        write("base", ulid(20), "1.0.0", Optional.of("built-in"), "");
        write("team", ulid(21), "1.0.0", Optional.of("org"), dependsOn(ulid(20)));
        List<PackIdentifier> roots = List.of(new PackIdentifier("team"), new PackIdentifier("base"));
        String first = closureDigest(UnaryOperator.identity(), roots);

        List<String> names = new ArrayList<>(SET.keySet());
        names.add("base");
        names.add("team");
        for (List<String> order : rotations(names)) {
            assertThat(closureDigest(entries -> inOrder(entries, order), roots))
                    .as("listed from %s", order)
                    .isEqualTo(first);
            assertThat(closureDigest(entries -> inOrder(entries, order), roots.reversed()))
                    .as("listed from %s, roots reversed", order)
                    .isEqualTo(first);
        }

        Path base = packs.resolve("base/pack.yaml");
        String baseText = Files.readString(base);
        Files.writeString(base, baseText.replace("pack_level: built-in", "pack_level: shared"));
        assertThat(closureDigest(UnaryOperator.identity(), roots)).isNotEqualTo(first);
        Files.writeString(base, baseText);
        assertThat(closureDigest(UnaryOperator.identity(), roots)).isEqualTo(first);

        write("aa", ulid(1), "2.0.0", Optional.empty(), "");
        assertThat(closureDigest(UnaryOperator.identity(), roots))
                .as("a pack outside the closure changes nothing")
                .isEqualTo(first);
    }

    // ---- the set ----------------------------------------------------------------------------------------------

    /** What one listing answers: the names in order, the fingerprint and the fingerprint of two packs. */
    private record Listing(List<String> names, String fingerprint, String someOf) {}

    private Listing listing(UnaryOperator<List<Path>> order) {
        StorageRootLocations locations = new StorageRootLocations(packs, order);
        FileSystemPackSources sources = new FileSystemPackSources(locations);
        return new Listing(
                locations.all().stream().map(PackLocation::name).toList(),
                sources.fingerprint(),
                sources.fingerprintOf(List.of("zz", "mm")));
    }

    private String fingerprint() {
        return listing(UnaryOperator.identity()).fingerprint();
    }

    private String closureDigest(UnaryOperator<List<Path>> order, List<PackIdentifier> roots) {
        StorageRootLocations locations = new StorageRootLocations(packs, order);
        DomainRepositoryService store = new DomainRepositoryService(locations, new YamlSerializationStrategy());
        ConsistentRead read = new ConsistentRead(new FileSystemPackSources(locations));
        OfferingReadService offering = new OfferingReadService(store, store, store, read);
        return new ClosureQueries(offering, store, read).snapshot(roots).closureFingerprint();
    }

    private void write(String name, String packId, String version, Optional<String> label, String extra)
            throws IOException {
        Files.createDirectories(packs.resolve(name));
        Files.writeString(
                packs.resolve(name + "/pack.yaml"),
                "schema_version: \"2.0\"\npack_id: " + packId + "\npack_version: " + version + "\nname: " + name + "\n"
                        + label.map(text -> "pack_level: " + text + "\n").orElse("") + extra);
    }

    private static String dependsOn(String packId) {
        return "depends_on:\n  - pack_id: " + packId + "\n    range: \">=1.0\"\n";
    }

    /** A ULID that differs by its last two digits. */
    private static String ulid(int serial) {
        return "01ARWG13C0000000000000PK%02d".formatted(serial);
    }

    private static void delete(Path directory) throws IOException {
        try (var walk = Files.walk(directory)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        }
    }

    /** The entries as the file system listed them, reordered to {@code order} by name; any other entry goes last. */
    private static List<Path> inOrder(List<Path> entries, List<String> order) {
        return entries.stream()
                .sorted(Comparator.comparingInt((Path entry) -> {
                    int at = order.indexOf(String.valueOf(entry.getFileName()));
                    return at < 0 ? order.size() : at;
                }))
                .toList();
    }

    private static List<List<String>> permutations(List<String> items) {
        if (items.isEmpty()) {
            return List.of(List.of());
        }
        List<List<String>> all = new ArrayList<>();
        for (String head : items) {
            List<String> rest = new ArrayList<>(items);
            rest.remove(head);
            for (List<String> tail : permutations(rest)) {
                List<String> one = new ArrayList<>();
                one.add(head);
                one.addAll(tail);
                all.add(one);
            }
        }
        return all;
    }

    /** Every rotation of the list and of its reverse: each entry listed first and last at least once. */
    private static List<List<String>> rotations(List<String> items) {
        List<List<String>> all = new ArrayList<>();
        for (List<String> base : List.of(items, items.reversed())) {
            for (int start = 0; start < base.size(); start++) {
                List<String> one = new ArrayList<>(base.subList(start, base.size()));
                one.addAll(base.subList(0, start));
                all.add(one);
            }
        }
        return all;
    }
}
