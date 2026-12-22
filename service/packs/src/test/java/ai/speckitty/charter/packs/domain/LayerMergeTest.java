package ai.speckitty.charter.packs.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.PackOverride;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.PackUlid;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.rules.PackRulesets;
import ai.speckitty.charter.packs.fixtures.CompositionFacts;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The layer merge as a table, one row per rule of the composition and activation rules page that the merge decides
 * (C15, C17, C18, C21, C22, C29, C31 as ADR-0095 restates them; the edge rules C19, C20 and C36 are the merged
 * {@code EdgeIndex}'s, in its own test). Each row composes a closure with the resolver, as a read does, and merges it.
 * Every pack is configured at one level, so no row can pass by a level: precedence is what the packs build on and the
 * entries they declare.
 */
class LayerMergeTest {

    /** A closure under construction: the packs, what their facts carry and the policies they declare. */
    static final class Fixture {

        private final List<PackUnderResolution> packs = new ArrayList<>();
        private final Map<String, List<Preset>> presets = new HashMap<>();
        private final Map<PackUlid, MutabilityPolicySource> policies = new HashMap<>();

        Fixture pack(String name, String... held) {
            return pack(name, List.of(), List.of(), held);
        }

        /**
         * A pack that builds on {@code dependsOn} and declares {@code overrides}.
         *
         * @param name the pack's name, configured id and the seed of its {@code pack_id}
         * @param dependsOn the names of the packs it depends on
         * @param overrides its explicit entries
         * @param held the artifacts it holds
         * @return this fixture
         */
        Fixture pack(String name, List<String> dependsOn, List<PackOverride> overrides, String... held) {
            PackDescriptor descriptor = new PackDescriptor(
                    packId(name),
                    "1.0.0",
                    Optional.empty(),
                    name,
                    Optional.empty(),
                    Optional.empty(),
                    PackPaths.none(),
                    dependsOn.stream()
                            .map(dependency -> new PackDependency(packId(dependency), ">=1.0"))
                            .toList(),
                    overrides);
            packs.add(new PackUnderResolution(
                    new ConfiguredPack(new PackIdentifier(name), PackLevel.ORG),
                    descriptor,
                    List.of(),
                    Arrays.asList(held)));
            return this;
        }

        Fixture preset(String name, Preset preset) {
            presets.computeIfAbsent(name, ignored -> new ArrayList<>()).add(preset);
            return this;
        }

        Fixture policy(String name, MutabilityPolicySource policy) {
            policies.put(FixtureUlids.ulid(name), policy);
            return this;
        }

        List<PackUnderResolution> closure() {
            return PackCompositionResolver.resolve(packs);
        }

        MergedClosure merge() {
            return mergedOrRefused(LayerMerge.attempt(closure(), facts(), new PerPackPolicy(policies)));
        }

        /** The edge-index faults of the merge ({@link PackRulesets#edgeIndexFaults}), where C21 is judged. */
        List<ClosureFault> edgeIndexFaults() {
            return PackRulesets.edgeIndexFaults(MergedRelations.of(
                    closure(), pack -> List.of(), new PerPackPolicy(policies), merge(), List.of(), List.of()));
        }

        /** The floor {@link LayerMerge#floorOf} answers, which the writes read beside {@link #merge()}'s. */
        RequiredFloor floorOf() {
            return LayerMerge.floorOf(closure(), facts());
        }

        private Map<String, PackCompositionFacts> facts() {
            Map<String, PackCompositionFacts> facts = new HashMap<>();
            for (PackUnderResolution pack : packs) {
                String name = pack.configured().id().value();
                facts.put(
                        name,
                        CompositionFacts.of(
                                List.of(),
                                pack.referableArtifacts(),
                                List.of(),
                                List.of(),
                                MutabilityPolicySource.empty(),
                                presets.getOrDefault(name, List.of()),
                                List.of()));
            }
            return facts;
        }
    }

    static String packId(String name) {
        return FixtureUlids.of(name);
    }

    static Urn urn(String text) {
        return Urn.parse(text).orElseThrow();
    }

    static MergedClosure.Winner winner(MergedClosure merged, Urn urn) {
        Optional<MergedClosure.Winner> winner = merged.winnerOf(urn);
        assertThat(winner).as("the merge names a winner of " + urn).isPresent();
        return winner.orElseThrow();
    }

    static PackIdentifier configured(String name) {
        return new PackIdentifier(name);
    }

    /** A replacement entry: the declaring pack's copy of {@code artifact} replaces {@code pack}'s. */
    static PackOverride replaces(String artifact, String pack) {
        return new PackOverride.Replacement(artifact, packId(pack), "1.0.0");
    }

    /** A settlement entry: {@code member}'s copy of {@code artifact} is in force. */
    static PackOverride settles(String artifact, String member) {
        return new PackOverride.Settlement(artifact, packId(member), "1.0.0");
    }

    /** A preset replacement entry: the declaring pack's copy of {@code preset} replaces {@code pack}'s selection. */
    static PackOverride replacesPreset(String preset, String pack) {
        return new PackOverride.PresetReplacement(preset, packId(pack), "1.0.0");
    }

    /** One record of a replaced copy not in force. */
    static LayerOverride record(String urn, String winner, String loser) {
        return new LayerOverride(
                urn(urn),
                new LayerOverride.Side(configured(winner), PackLevel.ORG),
                new LayerOverride.Side(configured(loser), PackLevel.ORG));
    }

    /** One row of the table: the rule it pins and the check. */
    record Row(String rule, String scenario, Runnable check) {
        @Override
        public String toString() {
            return rule + " " + scenario;
        }
    }

    static Stream<Row> rows() {
        return Stream.of(winnerAndSettlementRows(), mutabilityRows(), stepRows(), presetAndMustHaveRows())
                .flatMap(rows -> rows);
    }

    private static Stream<Row> winnerAndSettlementRows() {
        return Stream.of(
                new Row("C17", "the holder that builds on every other holder wins", LayerMergeTest::c17),
                new Row("C17", "an id held once is its own winner, and replaces nothing", LayerMergeTest::c17Single),
                new Row("C18", "the winner replaces the others whole, per artifact", LayerMergeTest::c18),
                new Row("C15", "a settled contest puts the named member in force", LayerMergeTest::c15),
                new Row(
                        "C15",
                        "a settled contest keeps the records of the copies each contestant replaced",
                        LayerMergeTest::c15RecordsBelowTheContest),
                new Row("C15", "an unsettled contest still refuses in the compose", LayerMergeTest::c15Open));
    }

    private static Stream<Row> mutabilityRows() {
        return Stream.of(
                new Row(
                        "C21",
                        "a locked artifact refuses its replacement and names both packs",
                        LayerMergeTest::c21Locked),
                new Row("C21", "an extendable artifact refuses its replacement too", LayerMergeTest::c21Extendable),
                new Row("C21", "an open artifact is replaced", LayerMergeTest::c21Open),
                new Row(
                        "C21",
                        "the replacing pack's own lock never blocks its replacement",
                        LayerMergeTest::c21WinnerExcluded),
                new Row(
                        "C21",
                        "a third pack that raised the level refuses the replacement",
                        LayerMergeTest::c21RaisedByAnotherPack),
                new Row(
                        "C21",
                        "in a chain each replacement is judged without its own replacer",
                        LayerMergeTest::c21EachReplacementOfAChain),
                new Row(
                        "DC-5",
                        "a settlement displaces only an open contestant copy, and says when none can",
                        LayerMergeTest::dc5SettlementDisplacesOnlyAnOpenCopy),
                new Row("C22", "the policy of the closure is each winner's policy", LayerMergeTest::c22));
    }

    private static Stream<Row> stepRows() {
        return Stream.of(
                new Row(
                        "C15",
                        "an unsettled step contest the compose lets through refuses the merge, never last loaded wins",
                        LayerMergeTest::c15UnsettledStep),
                new Row(
                        "C15",
                        "a step settles from its mission type's settlement, even to a pack that lacks the step",
                        LayerMergeTest::c15StepSettlesFromItsMissionType),
                new Row(
                        "A7",
                        "a winning mission type keeps the unique step of the copy it replaced",
                        LayerMergeTest::a7LoneStepOfAReplacedMissionTypeStays),
                new Row(
                        "A7",
                        "a settled member that lacks the step takes it from the pack it builds on",
                        LayerMergeTest::a7SettledMemberTakesTheStepFromBelow),
                new Row(
                        "C15",
                        "two steps below a mission type in force that holds neither are refused",
                        LayerMergeTest::c15StepsBelowAWinnerThatHoldsNeither));
    }

    private static Stream<Row> presetAndMustHaveRows() {
        return Stream.of(
                new Row(
                        "C29",
                        "the copy of the holder that builds on the other is the one applied",
                        LayerMergeTest::c29),
                new Row(
                        "C31",
                        "a dependent copy without its dependency's must-have items does not drop them",
                        LayerMergeTest::c31Union),
                new Row(
                        "C31",
                        "a requirement only tightens: a convenience copy adds none and drops none",
                        LayerMergeTest::c31Tighten),
                new Row(
                        "C31",
                        "a must-have item no pack holds is reported, never required (A10)",
                        LayerMergeTest::c31Unheld),
                new Row("C31", "a mission type is a must-have item like any other", LayerMergeTest::c31MissionType),
                new Row(
                        "C31",
                        "a replaced copy keeps its must-have items along a chain (ruling B, DC-2)",
                        LayerMergeTest::c31ReplacedCopyKeepsItsItems));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rows")
    void everyRuleTheMergeDecidesHasItsRow(Row row) {
        row.check().run();
    }

    private static void c17() {
        MergedClosure merged = new Fixture()
                .pack("a-top", List.of("z-mid"), List.of(replaces("directive:D", "z-mid")), "directive:D")
                .pack(
                        "z-mid",
                        List.of("m-base"),
                        List.of(replaces("directive:D", "m-base")),
                        "directive:D",
                        "directive:O")
                .pack("m-base", "directive:D", "directive:B")
                .merge();

        MergedClosure.Winner winner = winner(merged, urn("directive:D"));
        assertThat(winner.packId())
                .as("the holder that builds on every other holder, whatever the ids sort")
                .isEqualTo(configured("a-top"));
        assertThat(winner.descriptorPackId()).isEqualTo(FixtureUlids.ulid("a-top"));
        assertThat(winner(merged, urn("directive:O")).packId()).isEqualTo(configured("z-mid"));
        assertThat(winner(merged, urn("directive:B")).packId()).isEqualTo(configured("m-base"));
        assertThat(merged.layerOverrides())
                .as("one record per replaced copy not in force, each naming the copy in force, in closure order")
                .containsExactly(record("directive:D", "a-top", "m-base"), record("directive:D", "a-top", "z-mid"));
    }

    private static void c17Single() {
        MergedClosure merged = new Fixture()
                .pack("base", "directive:B")
                .pack("org", List.of("base"), List.of(), "directive:O")
                .merge();

        assertThat(merged.winners()).containsOnlyKeys(urn("directive:B"), urn("directive:O"));
        assertThat(merged.layerOverrides()).isEmpty();
        assertThat(merged.displacements()).isEmpty();
    }

    private static void c18() {
        MergedClosure merged = new Fixture()
                .pack("org", "directive:D", "directive:E")
                .pack("project", List.of("org"), List.of(replaces("directive:D", "org")), "directive:D")
                .merge();

        assertThat(winner(merged, urn("directive:D")).packId()).isEqualTo(configured("project"));
        assertThat(winner(merged, urn("directive:E")).packId())
                .as("the merge is per artifact: what the dependent does not hold stays the dependency's")
                .isEqualTo(configured("org"));
        assertThat(merged.layerOverrides()).extracting(LayerOverride::urn).containsExactly(urn("directive:D"));
    }

    private static void c15() {
        MergedClosure merged = new Fixture()
                .pack("org-a", "directive:D")
                .pack("org-b", "directive:D")
                .pack("org-c", "directive:C")
                .pack("org-dist", List.of("org-a", "org-b", "org-c"), List.of(settles("directive:D", "org-a")))
                .merge();

        assertThat(winner(merged, urn("directive:D")).packId())
                .as("the named member's version is in force, not the last one loaded")
                .isEqualTo(configured("org-a"));
        assertThat(merged.layerOverrides())
                .as("a contestant copy a settlement displaced has no record")
                .isEmpty();
        assertThat(merged.displacements())
                .as("the displaced copy is judged without the member and the settler (DC-5)")
                .containsExactly(new MergedClosure.Displacement(
                        urn("directive:D"),
                        configured("org-a"),
                        configured("org-b"),
                        List.of(FixtureUlids.ulid("org-a"), FixtureUlids.ulid("org-dist")),
                        true));
    }

    private static void c15RecordsBelowTheContest() {
        // Design section 3: A holds u; B and C build on A, hold u and replace A's copy; D settles for B.
        MergedClosure merged = new Fixture()
                .pack("a", "directive:U")
                .pack("b", List.of("a"), List.of(replaces("directive:U", "a")), "directive:U")
                .pack("c", List.of("a"), List.of(replaces("directive:U", "a")), "directive:U")
                .pack("d", List.of("b", "c"), List.of(settles("directive:U", "b")))
                .merge();

        assertThat(winner(merged, urn("directive:U")).packId()).isEqualTo(configured("b"));
        assertThat(merged.layerOverrides())
                .as("one record, for the copy a replacement replaced; C's displaced copy has none")
                .containsExactly(record("directive:U", "b", "a"));
        assertThat(merged.displacements())
                .extracting(
                        MergedClosure.Displacement::by,
                        MergedClosure.Displacement::displaced,
                        MergedClosure.Displacement::settled)
                .as("each contestant's replacement is judged, and the displaced contestant copy")
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(configured("b"), configured("c"), true),
                        org.assertj.core.groups.Tuple.tuple(configured("b"), configured("a"), false),
                        org.assertj.core.groups.Tuple.tuple(configured("c"), configured("a"), false));
    }

    private static void c15Open() {
        Fixture contested = new Fixture().pack("org-a", "directive:D").pack("org-b", "directive:D");

        assertThatThrownBy(contested::closure)
                .isInstanceOfSatisfying(
                        PackCompositionResolver.Refusal.class,
                        refusal -> assertThat(refusal.toCharterRefusal().code())
                                .isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT));
    }

    private static void c15UnsettledStep() {
        Fixture contested = new Fixture().pack("org-a", "action:M/s").pack("org-b", "action:M/s");

        assertThat(contested.closure())
                .as("the compose leaves a step out of its contests")
                .hasSize(2);
        assertThatThrownBy(contested::merge).isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
            assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT);
            assertThat(refusal.getMessage()).contains("action:M/s", "org-a", "org-b");
            assertThat(refusal.packs()).extracting(RefusalPack::name).containsExactlyInAnyOrder("org-a", "org-b");
        });
    }

    private static void c15StepSettlesFromItsMissionType() {
        for (String member : List.of("org-c", "org-a")) {
            MergedClosure merged = new Fixture()
                    .pack("org-a", "mission_type:M", "action:M/s")
                    .pack("org-b", "mission_type:M", "action:M/s")
                    .pack("org-c", "mission_type:M")
                    .pack("org-dist", List.of("org-a", "org-b", "org-c"), List.of(settles("mission_type:M", member)))
                    .merge();

            assertThat(winner(merged, urn("mission_type:M")).packId()).isEqualTo(configured(member));
            if (member.equals("org-c")) {
                assertThat(merged.winnerOf(urn("action:M/s")))
                        .as("M is settled to C, which lacks the step: the losers' steps are not in force, and no"
                                + " refusal")
                        .isEmpty();
            } else {
                assertThat(winner(merged, urn("action:M/s")).packId())
                        .as("the step is in force from the pack whose M won")
                        .isEqualTo(configured("org-a"));
            }
        }
    }

    private static void a7LoneStepOfAReplacedMissionTypeStays() {
        MergedClosure merged = new Fixture()
                .pack("org-a", "mission_type:M", "action:M/s")
                .pack("org-b", List.of("org-a"), List.of(replaces("mission_type:M", "org-a")), "mission_type:M")
                .merge();

        assertThat(winner(merged, urn("mission_type:M")).packId()).isEqualTo(configured("org-b"));
        assertThat(winner(merged, urn("action:M/s")).packId())
                .as("the winning M keeps the unique steps of the version it replaced (A7, DIV-243)")
                .isEqualTo(configured("org-a"));
    }

    private static void a7SettledMemberTakesTheStepFromBelow() {
        MergedClosure merged = new Fixture()
                .pack("base", "mission_type:M", "action:M/s")
                .pack(
                        "org-a",
                        List.of("base"),
                        List.of(replaces("mission_type:M", "base")),
                        "mission_type:M",
                        "action:M/s")
                .pack("org-c", List.of("base"), List.of(replaces("mission_type:M", "base")), "mission_type:M")
                .pack("org-dist", List.of("org-a", "org-c"), List.of(settles("mission_type:M", "org-c")))
                .merge();

        assertThat(winner(merged, urn("mission_type:M")).packId()).isEqualTo(configured("org-c"));
        assertThat(winner(merged, urn("action:M/s")).packId())
                .as("org-c holds no copy of the step, so the copy of the pack it builds on is in force")
                .isEqualTo(configured("base"));
        assertThat(merged.layerOverrides())
                .as("the step on the displaced contestant's line has no record")
                .doesNotContain(record("action:M/s", "base", "org-a"));
    }

    private static void c15StepsBelowAWinnerThatHoldsNeither() {
        Fixture fixture = new Fixture()
                .pack("left", "mission_type:M", "action:M/s")
                .pack("right", "mission_type:M", "action:M/s")
                .pack(
                        "top",
                        List.of("left", "right"),
                        List.of(replaces("mission_type:M", "left"), replaces("mission_type:M", "right")),
                        "mission_type:M");

        assertThat(fixture.closure()).hasSize(3);
        assertThatThrownBy(fixture::merge).isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
            assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT);
            assertThat(refusal.getMessage()).contains("action:M/s", "top", "holds no copy of the step");
            assertThat(refusal.packs()).extracting(RefusalPack::name).containsExactlyInAnyOrder("left", "right");
        });
    }

    private static MutabilityPolicySource level(String urn, MutabilityLevel level) {
        return MutabilityPolicySource.builder().entry(urn(urn), level).build();
    }

    /** The dependent {@code project} replaces {@code org}'s copy of {@code directive:D}, with an entry. */
    private static Fixture replacement() {
        return new Fixture()
                .pack("org", "directive:D")
                .pack("project", List.of("org"), List.of(replaces("directive:D", "org")), "directive:D");
    }

    /**
     * C21 as ruling Q-B places it: the merge answers the replacement, and the edge-index rules refuse it
     * {@code override_not_permitted}, on a read and a registration alike.
     */
    private static void refuses(Fixture fixture, String... mentions) {
        assertThat(winner(fixture.merge(), urn("directive:D")).packId())
                .as("the merge itself judges no integrity")
                .isEqualTo(configured("project"));
        assertThat(fixture.edgeIndexFaults()).singleElement().satisfies(fault -> {
            assertThat(fault.code()).isEqualTo(RefusalCode.OVERRIDE_NOT_PERMITTED);
            assertThat(fault.detail()).contains(mentions).doesNotContain(" at org");
            assertThat(fault.packs())
                    .as("the replacing pack first, then the pack it replaces")
                    .extracting(RefusalPack::name)
                    .containsExactly("project", "org");
        });
    }

    private static void c21Locked() {
        refuses(
                replacement().policy("org", level("directive:D", MutabilityLevel.LOCKED)),
                "directive:D",
                "locked",
                "project",
                "org");
    }

    private static void c21Extendable() {
        refuses(
                replacement().policy("org", level("directive:D", MutabilityLevel.EXTENDABLE)),
                "directive:D",
                "extendable");
    }

    private static void c21Open() {
        Fixture fixture = replacement().policy("org", level("directive:D", MutabilityLevel.OPEN));

        assertThat(winner(fixture.merge(), urn("directive:D")).packId()).isEqualTo(configured("project"));
        assertThat(fixture.edgeIndexFaults())
                .as("an open artifact may be replaced")
                .isEmpty();
    }

    private static void c21WinnerExcluded() {
        Fixture fixture = replacement().policy("project", level("directive:D", MutabilityLevel.LOCKED));

        assertThat(fixture.edgeIndexFaults())
                .as("a pack never blocks its own replacement")
                .isEmpty();
        MergedClosure.Winner winner = winner(fixture.merge(), urn("directive:D"));
        assertThat(winner.packId()).isEqualTo(configured("project"));
        assertThat(winner.policy().level())
                .as("the winner's own lock still shows as its level along the closure")
                .isEqualTo(MutabilityLevel.LOCKED);
    }

    private static void c21RaisedByAnotherPack() {
        refuses(
                replacement().pack("org-guard").policy("org-guard", level("directive:D", MutabilityLevel.LOCKED)),
                "directive:D",
                "locked",
                "set by pack " + FixtureUlids.of("org-guard"));
    }

    private static void c21EachReplacementOfAChain() {
        // B replaces A over the closure without B, and C replaces B over the closure without C: B's own lock blocks
        // C's replacement of B, and never its own replacement of A.
        Fixture fixture = new Fixture()
                .pack("a", "directive:D")
                .pack("b", List.of("a"), List.of(replaces("directive:D", "a")), "directive:D")
                .pack("c", List.of("b"), List.of(replaces("directive:D", "b")), "directive:D")
                .policy("b", level("directive:D", MutabilityLevel.LOCKED));

        assertThat(fixture.merge().layerOverrides())
                .containsExactly(record("directive:D", "c", "a"), record("directive:D", "c", "b"));
        assertThat(fixture.edgeIndexFaults())
                .singleElement()
                .satisfies(fault ->
                        assertThat(fault.packs()).extracting(RefusalPack::name).containsExactly("c", "b"));
    }

    private static void dc5SettlementDisplacesOnlyAnOpenCopy() {
        for (MutabilityLevel level : List.of(MutabilityLevel.EXTENDABLE, MutabilityLevel.LOCKED)) {
            Fixture fixture = new Fixture()
                    .pack("org-a", "directive:D")
                    .pack("org-b", "directive:D")
                    .pack("org-dist", List.of("org-a", "org-b"), List.of(settles("directive:D", "org-a")))
                    .policy("org-b", level("directive:D", level));

            assertThat(fixture.edgeIndexFaults()).singleElement().satisfies(fault -> {
                assertThat(fault.code()).isEqualTo(RefusalCode.OVERRIDE_NOT_PERMITTED);
                assertThat(fault.detail())
                        .contains(
                                "the copy of pack `org-b` is " + level.token() + " along the closure",
                                "so no settlement can displace it",
                                "Keep only one holder in the activation's closure, or ask the author of pack `org-b`"
                                        + " to open it")
                        .doesNotContain("settle from a common dependent");
                assertThat(fault.packs())
                        .as("the member in force, then the owner of the displaced copy")
                        .extracting(RefusalPack::name)
                        .containsExactly("org-a", "org-b");
            });
        }
        Fixture open = new Fixture()
                .pack("org-a", "directive:D")
                .pack("org-b", "directive:D")
                .pack("org-dist", List.of("org-a", "org-b"), List.of(settles("directive:D", "org-a")))
                .policy("org-a", level("directive:D", MutabilityLevel.LOCKED))
                .policy("org-dist", level("directive:D", MutabilityLevel.LOCKED));
        assertThat(open.edgeIndexFaults())
                .as("the member's and the settler's own policies are left out: org-b's copy is open without them")
                .isEmpty();
    }

    private static void c22() {
        MergedClosure merged = new Fixture()
                .pack("base", "directive:D", "directive:E")
                .pack("org", List.of("base"), List.of(replaces("directive:D", "base")), "directive:D")
                .policy("base", level("directive:E", MutabilityLevel.LOCKED))
                .merge();

        assertThat(winner(merged, urn("directive:E")).policy())
                .isEqualTo(new PerPackPolicy.Level(MutabilityLevel.LOCKED, Optional.of(FixtureUlids.ulid("base"))));
        assertThat(winner(merged, urn("directive:D")).policy()).isEqualTo(PerPackPolicy.Level.OPEN);
    }

    private static Preset preset(String id, String... mustHave) {
        return new Preset(
                id,
                "a preset",
                Map.of(
                        ArtifactKind.DIRECTIVE,
                        Arrays.stream(mustHave).map(PresetItem::mustHave).toList()));
    }

    private static Preset convenience(String id, String directive) {
        return new Preset(id, "a preset", Map.of(ArtifactKind.DIRECTIVE, List.of(PresetItem.of(directive))));
    }

    /** A dependent {@code project} whose copy of the preset {@code team} replaces {@code org}'s selection. */
    private static Fixture dependentPreset(String... orgHeld) {
        return new Fixture()
                .pack("z-org", orgHeld)
                .pack("a-project", List.of("z-org"), List.of(replacesPreset("team", "z-org")), "directive:C");
    }

    private static void c29() {
        MergedClosure merged = dependentPreset("directive:A")
                .preset("z-org", preset("team", "A"))
                .preset("a-project", preset("team", "C"))
                .merge();

        assertThat(merged.presets()).containsOnlyKeys("team");
        assertThat(merged.presets().get("team").descriptorPackId())
                .as("the dependent's copy, whatever the ids sort")
                .isEqualTo(FixtureUlids.ulid("a-project"));
        assertThat(merged.presets().get("team").preset()).isEqualTo(preset("team", "C"));
    }

    private static void c31Union() {
        MergedClosure merged = dependentPreset("directive:A", "directive:B")
                .preset("z-org", preset("team", "A", "B"))
                .preset("a-project", preset("team", "C"))
                .merge();

        assertThat(merged.presets().get("team").mustHave())
                .containsExactlyInAnyOrder(urn("directive:A"), urn("directive:B"), urn("directive:C"));
        assertThat(merged.floor().requiredBy())
                .containsOnlyKeys(urn("directive:A"), urn("directive:B"), urn("directive:C"));
        assertThat(merged.floor().requiringPacks(urn("directive:A"))).containsExactly(packId("z-org"));
        assertThat(merged.floor().requiringPacks(urn("directive:C"))).containsExactly(packId("a-project"));
    }

    private static void c31Tighten() {
        MergedClosure merged = dependentPreset("directive:A", "directive:D")
                .preset("z-org", preset("team", "A"))
                .preset("a-project", convenience("team", "D"))
                .merge();

        assertThat(merged.presets().get("team").preset()).isEqualTo(convenience("team", "D"));
        assertThat(merged.floor().requiredBy())
                .as("the applied copy requires nothing, and the dependency's requirement stays")
                .containsOnlyKeys(urn("directive:A"));
    }

    private static void c31Unheld() {
        MergedClosure merged = new Fixture()
                .pack("org", "directive:A")
                .preset("org", preset("team", "A", "GONE"))
                .merge();

        assertThat(merged.floor().requiredBy()).containsOnlyKeys(urn("directive:A"));
        assertThat(merged.floor().unheld()).containsOnlyKeys(urn("directive:GONE"));
        assertThat(merged.presets().get("team").mustHave()).containsExactly(urn("directive:A"), urn("directive:GONE"));
    }

    private static void c31MissionType() {
        MergedClosure merged = new Fixture()
                .pack("org", "mission_type:M")
                .preset(
                        "org",
                        new Preset(
                                "team",
                                "a preset",
                                Map.of(ArtifactKind.MISSION_TYPE, List.of(PresetItem.mustHave("M")))))
                .merge();

        assertThat(merged.floor().requiredBy()).containsOnlyKeys(urn("mission_type:M"));
    }

    private static void c31ReplacedCopyKeepsItsItems() {
        Fixture fixture = new Fixture()
                .pack("core", "directive:K")
                .pack("parent", List.of("core"), List.of(replacesPreset("team", "core")), "directive:A")
                .pack("child", List.of("parent"), List.of(replacesPreset("team", "parent")), "directive:B")
                .preset("core", preset("team", "K"))
                .preset("parent", preset("team", "A"))
                .preset("child", preset("team", "B"));
        MergedClosure merged = fixture.merge();

        assertThat(merged.presets().get("team").preset()).isEqualTo(preset("team", "B"));
        assertThat(merged.presets().get("team").mustHave())
                .as("every replaced copy keeps its must-have items (ruling B, DC-2)")
                .containsExactly(urn("directive:K"), urn("directive:A"), urn("directive:B"));
        assertThat(merged.floor().requiredBy())
                .containsOnlyKeys(urn("directive:K"), urn("directive:A"), urn("directive:B"));
        assertThat(fixture.floorOf().requiredBy())
                .as("floorOf feeds the writes and answers as the merge does")
                .isEqualTo(merged.floor().requiredBy());
    }

    @Test
    void anEmptyClosureMergesToNothing() {
        assertThat(new Fixture().merge()).isEqualTo(MergedClosure.EMPTY);
    }

    /** The merge, or the refusal it met, thrown, as a read meets it. */
    private static MergedClosure mergedOrRefused(LayerMerge.Attempt attempt) {
        return switch (attempt) {
            case LayerMerge.Merged merged -> merged.closure();
            case LayerMerge.Refused refused -> throw refused.refusal();
        };
    }
}
