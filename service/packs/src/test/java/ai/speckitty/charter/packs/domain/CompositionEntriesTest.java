package ai.speckitty.charter.packs.domain;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackOverride;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.PackUlid;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.Failure;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.Refusal;
import ai.speckitty.charter.packs.domain.rules.PackRulesets;
import ai.speckitty.charter.packs.fixtures.CompositionFacts;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Composition by dependency and explicit entries (ADR-0095; design sections 3, 6 and 8): one test per row of design
 * section 3's refusal table, each beside its passing twin, the settlement and change contests, and the
 * order-independence property (NFR-003). The packs declare no {@code pack_level} label, since nothing reads one
 * (NFR-006); {@code org} and {@code project} are pack names only.
 */
class CompositionEntriesTest {

    /** A compose under construction. */
    static final class Packs {

        private final List<PackUnderResolution> packs = new ArrayList<>();
        private final Map<String, List<String>> presetIds = new HashMap<>();
        private final Map<PackUlid, MutabilityPolicySource> policies = new HashMap<>();

        /** A pack that builds on nothing and holds artifacts. */
        Packs pack(String name, String... held) {
            return pack(name, List.of(), List.of(), held);
        }

        /** A pack that builds on {@code dependsOn}, declares {@code overrides} and holds artifacts. */
        Packs pack(String name, List<String> dependsOn, List<PackOverride> overrides, String... held) {
            return add(name, dependsOn, overrides, List.of(), Arrays.asList(held));
        }

        /** A pack whose graphs carry an {@code overrides} edge to each of {@code changed}. */
        Packs changer(String name, List<String> dependsOn, List<PackOverride> overrides, String... changed) {
            return add(name, dependsOn, overrides, Arrays.asList(changed), List.of());
        }

        Packs presets(String name, String... ids) {
            presetIds.put(name, List.of(ids));
            return this;
        }

        Packs policy(String name, String urn, MutabilityLevel level) {
            policies.put(
                    FixtureUlids.ulid(name),
                    MutabilityPolicySource.builder()
                            .entry(Urn.parse(urn).orElseThrow(), level)
                            .build());
            return this;
        }

        private Packs add(
                String name,
                List<String> dependsOn,
                List<PackOverride> overrides,
                List<String> changed,
                List<String> held) {
            packs.add(new PackUnderResolution(
                    new ConfiguredPack(new PackIdentifier(name)),
                    new PackDescriptor(
                            id(name),
                            "1.0.0",
                            Optional.empty(),
                            name,
                            Optional.empty(),
                            Optional.empty(),
                            PackPaths.none(),
                            dependsOn.stream()
                                    .map(dependency -> new PackDependency(id(dependency), ">=1.0"))
                                    .toList(),
                            overrides),
                    changed,
                    held));
            return this;
        }

        Packs reversed() {
            Packs reversed = new Packs();
            reversed.packs.addAll(packs.reversed());
            reversed.presetIds.putAll(presetIds);
            reversed.policies.putAll(policies);
            return reversed;
        }

        List<Refusal> faults() {
            return PackCompositionResolver.faults(packs);
        }

        /** The compose's faults rooted at every pack, reading each pack's declared policy (DC-5). */
        List<Refusal> faultsUnderPolicy() {
            return PackCompositionResolver.composeRooted(
                            packs,
                            packs.stream().map(pack -> pack.configured().id()).toList(),
                            pack -> policies.getOrDefault(pack.descriptorId(), MutabilityPolicySource.empty()))
                    .faults();
        }

        /** The faults pack-doctor reports for the set ({@link PackRulesets#closureFaults}), each pack with its policy. */
        List<ClosureFault> closureFaults() {
            return PackRulesets.closureFaults(
                    packs,
                    pack -> CompositionFacts.of(
                            List.of(),
                            pack.referableArtifacts(),
                            List.of(),
                            List.of(),
                            policies.getOrDefault(pack.descriptorId(), MutabilityPolicySource.empty()),
                            List.of(),
                            List.of()));
        }

        List<Refusal> presetFaults() {
            return PackCompositionResolver.presetContests(
                    PackCompositionResolver.mergeOrder(packs),
                    pack -> presetIds.getOrDefault(pack.configured().id().value(), List.of()));
        }

        /** The integrity faults of the merge of the resolved closure (C21, DC-5). */
        List<ClosureFault> integrityFaults() {
            List<PackUnderResolution> closure = PackCompositionResolver.resolve(packs);
            Map<String, PackCompositionFacts> facts = new HashMap<>();
            closure.forEach(pack -> facts.put(
                    pack.configured().id().value(),
                    CompositionFacts.of(
                            List.of(),
                            pack.referableArtifacts(),
                            List.of(),
                            List.of(),
                            MutabilityPolicySource.empty(),
                            List.of(),
                            List.of())));
            PerPackPolicy policy = new PerPackPolicy(policies);
            MergedClosure merged = switch (LayerMerge.attempt(closure, facts, policy)) {
                case LayerMerge.Merged answered -> answered.closure();
                case LayerMerge.Refused refused -> throw refused.refusal();
            };
            return PackRulesets.edgeIndexFaults(
                    MergedRelations.of(closure, pack -> List.of(), policy, merged, List.of(), List.of()));
        }
    }

    static String id(String name) {
        return FixtureUlids.of(name);
    }

    static PackOverride replaces(String artifact, String pack) {
        return new PackOverride.Replacement(artifact, id(pack), "1.0.0");
    }

    static PackOverride settles(String artifact, String member) {
        return settles(artifact, member, "1.0.0");
    }

    static PackOverride settles(String artifact, String member, String version) {
        return new PackOverride.Settlement(artifact, id(member), version);
    }

    static PackOverride replacesPreset(String preset, String pack) {
        return new PackOverride.PresetReplacement(preset, id(pack), "1.0.0");
    }

    private static List<String> named(Refusal refusal) {
        return refusal.packs().stream().map(RefusalPack::name).toList();
    }

    // ---- the refusal table (design section 3) --------------------------------------------------------------------

    @Test
    void aCycleBesideAContestIsRefusedAsTheCycleAndNoPerIdRuleRuns() {
        Packs cyclic = new Packs()
                .pack("a", List.of("b"), List.of(), "directive:U")
                .pack("b", List.of("a"), List.of(), "directive:U")
                .pack("c", "directive:U");

        assertThat(cyclic.faults()).extracting(Refusal::failure).containsExactly(Failure.CYCLE);

        Packs acyclic = new Packs()
                .pack("a", "directive:U")
                .pack("b", List.of("a"), List.of(replaces("directive:U", "a")), "directive:U")
                .pack("c", List.of("b"), List.of(replaces("directive:U", "b")), "directive:U");
        assertThat(acyclic.faults()).as("the twin without the cycle composes").isEmpty();
    }

    @Test
    void unorderedHoldersWithNoCountingSettlementAreRefusedNamingTheContestantsAndTheEntriesThatDidNotCount() {
        Packs contest = new Packs()
                .pack("org", "directive:U")
                .pack("project", "directive:U")
                .pack("half", List.of("org"), List.of(settles("directive:U", "org")));

        assertThat(contest.faults()).singleElement().satisfies(refusal -> {
            assertThat(refusal.failure()).isEqualTo(Failure.SIBLING_CONFLICT);
            assertThat(refusal.toCharterRefusal().code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT);
            assertThat(named(refusal)).as("the contestants, the second first").containsExactly("project", "org");
            assertThat(refusal.detail())
                    .contains("both hold the artifact `directive:U`, and none builds on the others")
                    .contains("declare depends_on between them, or settle the contest from a pack that builds on all")
                    .contains("by pack `half` (" + id("half") + ") does not count, because it does not build on every"
                            + " contestant")
                    .doesNotContain(" at org", " at project");
        });

        Packs settled = new Packs()
                .pack("org", "directive:U")
                .pack("project", "directive:U")
                .pack("dist", List.of("org", "project"), List.of(settles("directive:U", "org")));
        assertThat(settled.faults()).as("a common dependent settles it").isEmpty();
    }

    @Test
    void aBareRedefinitionIsRefusedNamingTheRedefiningHolderThenTheReplacedOne() {
        Packs bare = new Packs().pack("org", "directive:U").pack("project", List.of("org"), List.of(), "directive:U");

        assertThat(bare.faults()).singleElement().satisfies(refusal -> {
            assertThat(refusal.failure()).isEqualTo(Failure.SIBLING_CONFLICT);
            assertThat(named(refusal)).containsExactly("project", "org");
            assertThat(refusal.detail())
                    .contains("redefines the artifact `directive:U`", "without a replacement entry")
                    .contains("{artifact: directive:U, replaces: " + id("org") + ", version: 1.0.0}");
        });

        Packs explicit = new Packs()
                .pack("org", "directive:U")
                .pack("project", List.of("org"), List.of(replaces("directive:U", "org")), "directive:U");
        assertThat(explicit.faults()).isEmpty();
    }

    @Test
    void everyHolderNamesTheCopiesItDirectlyReplacesAndMayNameOneFurtherDown() {
        Packs chain = new Packs()
                .pack("a", "directive:U")
                .pack("b", List.of("a"), List.of(), "directive:U")
                .pack(
                        "c",
                        List.of("b"),
                        List.of(replaces("directive:U", "b"), replaces("directive:U", "a")),
                        "directive:U");

        assertThat(chain.faults())
                .as("b below the winner c still names the copy it replaces; c's extra entry for a changes nothing")
                .singleElement()
                .satisfies(refusal -> assertThat(named(refusal)).containsExactly("b", "a"));
    }

    @Test
    void aReplacementThatCannotStandIsRefusedNamingTheDeclarerThenTheNamedPack() {
        Packs notBuiltOn = new Packs()
                .pack("org", "directive:U")
                .pack("project", List.of(), List.of(replaces("directive:U", "org")), "directive:U");
        Packs notHeldByTheDeclarer = new Packs()
                .pack("org", "directive:U")
                .pack("project", List.of("org"), List.of(replaces("directive:U", "org")));
        Packs notHeldByTheNamed = new Packs()
                .pack("org", "directive:V")
                .pack("project", List.of("org"), List.of(replaces("directive:U", "org")), "directive:U");

        assertThat(notBuiltOn.faults()).first().satisfies(refusal -> {
            assertThat(named(refusal)).containsExactly("project", "org");
            assertThat(refusal.detail()).contains("it does not build on that pack");
        });
        assertThat(notHeldByTheDeclarer.faults())
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail()).contains("it holds no copy of the artifact"));
        assertThat(notHeldByTheNamed.faults())
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail()).contains("that pack holds no copy of the artifact"));
    }

    @Test
    void aSettlementDeclaredByAHolderIsRefusedNamingTheDeclarerThenTheContestants() {
        Packs holderSettles = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack("both", List.of("left", "right"), List.of(settles("directive:U", "left")), "directive:U");

        assertThat(holderSettles.faults()).first().satisfies(refusal -> {
            assertThat(refusal.failure()).isEqualTo(Failure.SIBLING_CONFLICT);
            assertThat(named(refusal)).containsExactly("both");
            assertThat(refusal.detail()).contains("but it holds a copy of it");
        });

        Packs holderReplaces = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack(
                        "both",
                        List.of("left", "right"),
                        List.of(replaces("directive:U", "left"), replaces("directive:U", "right")),
                        "directive:U");
        assertThat(holderReplaces.faults())
                .as("the holder replaces both copies instead")
                .isEmpty();
    }

    @Test
    void maximalSettlersThatDisagreeAreRefusedAndOnesThatAgreePassWhateverVersionTheyWroteAgainst() {
        Packs disagree = twoSettlers("left", "right", "1.0.0");

        assertThat(disagree.faults()).singleElement().satisfies(refusal -> {
            assertThat(named(refusal)).containsExactly("dist-a", "dist-b", "right", "left");
            assertThat(refusal.detail())
                    .contains("none of which builds on the others, name different contestants")
                    .contains("until a pack that builds on all of them settles it");
        });

        assertThat(twoSettlers("left", "left", "0.9.0").faults())
                .as("same contest, same member: they agree (DC-6), and the authored-against version may differ (DC-18)")
                .isEmpty();

        Packs settledAbove = twoSettlers("left", "right", "1.0.0")
                .pack("top", List.of("dist-a", "dist-b"), List.of(settles("directive:U", "right")));
        assertThat(settledAbove.faults())
                .as("a pack that builds on every disagreeing settler settles it (a5)")
                .isEmpty();
    }

    @Test
    void oneSettlerWhoseTwoEntriesNameDifferentContestantsDisagreesWithItselfAndIsRefused() {
        Packs selfDisagreeing = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack(
                        "dist",
                        List.of("left", "right"),
                        List.of(settles("directive:U", "left"), settles("directive:U", "right")));

        assertThat(selfDisagreeing.faults())
                .as("DC-6: one maximal settler naming two members does not agree with itself, and no file order picks")
                .singleElement()
                .satisfies(refusal -> {
                    assertThat(refusal.failure()).isEqualTo(Failure.SIBLING_CONFLICT);
                    assertThat(named(refusal)).containsExactly("dist", "right", "left");
                    assertThat(refusal.detail())
                            .contains("the settlements of pack `dist` (" + id("dist") + ") name different contestants")
                            .contains("`" + id("left") + "`", "`" + id("right") + "`")
                            .contains("keep one settlement of the artifact");
                });
        assertThat(PackCompositionResolver.settle(
                        selfDisagreeing.packs,
                        "directive:U",
                        selfDisagreeing.packs.stream()
                                .filter(pack -> pack.holds("directive:U"))
                                .toList()))
                .as("ClosureView.versionsWithin reads the same answer (#717)")
                .isInstanceOf(PackCompositionResolver.Settlement.Unsettled.class);

        Packs agreeing = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack("dist", List.of("left", "right"), List.of(settles("directive:U", "right")));
        assertThat(agreeing.faults()).as("the twin: one entry, one member").isEmpty();

        Packs decidedAbove = selfDisagreeing.pack("top", List.of("dist"), List.of(settles("directive:U", "right")));
        assertThat(decidedAbove.faults())
                .as("a settler that builds on the self-disagreeing one decides over it (a5)")
                .isEmpty();

        Packs amongSeveral = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack(
                        "dist-a",
                        List.of("left", "right"),
                        List.of(settles("directive:U", "left"), settles("directive:U", "right")))
                .pack("dist-b", List.of("left", "right"), List.of(settles("directive:U", "left")));
        assertThat(amongSeveral.faults())
                .as("among several maximal settlers, the one that disagrees with itself is named as such")
                .singleElement()
                .satisfies(refusal -> {
                    assertThat(named(refusal)).containsExactly("dist-a", "dist-b", "right", "left");
                    assertThat(refusal.detail())
                            .contains("none of which builds on the others, name different contestants")
                            .contains("the settlements of pack `dist-a` (" + id("dist-a")
                                    + ") alone name different contestants (`" + id("left") + "` and `" + id("right")
                                    + "`)")
                            .doesNotContain("the settlements of pack `dist-b` (" + id("dist-b") + ") alone");
                });
    }

    @Test
    void aSettlerOfBothContestsOfOneIdNamesEachContestsMemberAndPasses() {
        Packs both = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .changer("east", List.of(), List.of(), "directive:U")
                .changer("west", List.of(), List.of(), "directive:U")
                .pack(
                        "dist",
                        List.of("left", "right", "east", "west"),
                        List.of(settles("directive:U", "left"), settles("directive:U", "west")));

        assertThat(both.faults())
                .as("DC-15: each entry counts in the contest whose contestant it names, so they do not disagree")
                .isEmpty();
    }

    @Test
    void aDependentsStepWithoutItsMissionTypeIsABareRedefinitionOfTheMissionTypeItBuildsOn() {
        Packs stepOnly = new Packs()
                .pack("org", "mission_type:M", "action:M/a")
                .pack("project", List.of("org"), List.of(), "action:M/a");

        assertThat(stepOnly.faults()).singleElement().satisfies(refusal -> {
            assertThat(refusal.failure()).isEqualTo(Failure.SIBLING_CONFLICT);
            assertThat(named(refusal)).containsExactly("project", "org");
            assertThat(refusal.detail())
                    .contains("holds the step `action:M/a` but not its mission type `mission_type:M`")
                    .contains("redefines `mission_type:M` of pack `org` (" + id("org") + "), a pack it builds on,"
                            + " without a replacement entry")
                    .contains("hold `mission_type:M` and declare an overrides entry {artifact: mission_type:M,"
                            + " replaces: " + id("org") + ", version: 1.0.0}");
        });

        Packs addsAStep =
                new Packs().pack("org", "mission_type:M").pack("project", List.of("org"), List.of(), "action:M/a");
        assertThat(addsAStep.faults())
                .as("adding a step to a mission type a pack builds on redefines it too")
                .singleElement()
                .satisfies(refusal -> assertThat(named(refusal)).containsExactly("project", "org"));

        Packs twoBuiltOn = new Packs()
                .pack("org", "mission_type:M")
                .pack("team", "mission_type:M")
                .pack("project", List.of("org", "team"), List.of(settles("mission_type:M", "org")), "action:M/a");
        assertThat(twoBuiltOn.faults())
                .as("one refusal names the step's holder, then each holder of M it directly builds on (DC-26)")
                .singleElement()
                .satisfies(refusal -> {
                    assertThat(named(refusal)).first().isEqualTo("project");
                    assertThat(named(refusal)).containsExactlyInAnyOrder("project", "org", "team");
                    assertThat(refusal.detail())
                            .contains("redefines `mission_type:M` of packs ", ", packs it builds on,")
                            .contains("{artifact: mission_type:M, replaces: " + id("org") + ", version: 1.0.0}")
                            .contains("{artifact: mission_type:M, replaces: " + id("team") + ", version: 1.0.0}")
                            .contains("to replace them");
                });

        Packs replacing = new Packs()
                .pack("org", "mission_type:M", "action:M/a")
                .pack(
                        "project",
                        List.of("org"),
                        List.of(replaces("mission_type:M", "org")),
                        "mission_type:M",
                        "action:M/a");
        assertThat(replacing.faults())
                .as("the twin: project holds and replaces M")
                .isEmpty();
        assertThat(merged(replacing).winnerOf(Urn.parse("action:M/a").orElseThrow()))
                .map(MergedClosure.Winner::packId)
                .as("the remedy keeps the dependent's step in force")
                .contains(new PackIdentifier("project"));
    }

    @Test
    void aStepHeldBelowAHolderOfItsMissionTypeStaysInForceAndAStepWithNoHeldMissionTypeIsNoRedefinition() {
        Packs heldBelow = new Packs()
                .pack("org", "mission_type:M")
                .pack("mid", List.of("org"), List.of(), "action:M/a")
                .pack("project", List.of("mid"), List.of(replaces("mission_type:M", "org")), "mission_type:M");
        assertThat(heldBelow.faults())
                .as("the winner of M builds on mid, so mid's step is a step of the M in force (A7, DIV-243)")
                .isEmpty();
        assertThat(merged(heldBelow).winnerOf(Urn.parse("action:M/a").orElseThrow()))
                .map(MergedClosure.Winner::packId)
                .contains(new PackIdentifier("mid"));

        Packs keptByTheReplacer = new Packs()
                .pack("org", "mission_type:M", "action:M/a")
                .pack("project", List.of("org"), List.of(replaces("mission_type:M", "org")), "mission_type:M");
        assertThat(keptByTheReplacer.faults()).isEmpty();
        assertThat(merged(keptByTheReplacer).winnerOf(Urn.parse("action:M/a").orElseThrow()))
                .map(MergedClosure.Winner::packId)
                .contains(new PackIdentifier("org"));

        Packs noMissionType =
                new Packs().pack("org", "action:M/a").pack("project", List.of("org"), List.of(), "action:M/a");
        assertThat(noMissionType.faults())
                .as("no pack holds M: no entry can name it, and the merge places the step by its holders")
                .isEmpty();
    }

    @Test
    void aStepHeldByAPackRelatedToNoHolderOfItsMissionTypeIsRefused() {
        Packs unrelated =
                new Packs().pack("org", "mission_type:M", "action:M/a").pack("stray", "action:M/a");

        assertThat(unrelated.faults()).singleElement().satisfies(refusal -> {
            assertThat(refusal.failure()).isEqualTo(Failure.SIBLING_CONFLICT);
            assertThat(named(refusal)).containsExactly("stray", "org");
            assertThat(refusal.detail())
                    .contains("holds the step `action:M/a` but not its mission type `mission_type:M`")
                    .contains("builds on no pack that holds it")
                    .contains("or hold `mission_type:M` too and settle the contest from a pack that builds on every"
                            + " holder of it and holds no copy");
        });

        Packs settledFromACommonDependent = new Packs()
                .pack("org", "mission_type:M", "action:M/a")
                .pack("stray", "mission_type:M", "action:M/a")
                .pack("dist", List.of("org", "stray"), List.of(settles("mission_type:M", "stray")));
        assertThat(settledFromACommonDependent.faults())
                .as("the remedy's a5 route: stray holds M too and a common dependent settles the contest")
                .isEmpty();

        Packs settledLine = new Packs()
                .pack("left", "mission_type:M", "action:M/a")
                .pack("right", "mission_type:M")
                .pack("dist", List.of("left", "right"), List.of(settles("mission_type:M", "right")));
        assertThat(settledLine.faults())
                .as("a step on a displaced contestant's line goes out of force with its mission type, as designed")
                .isEmpty();
    }

    private static Packs twoSettlers(String aNames, String bNames, String bVersion) {
        return new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack("dist-a", List.of("left", "right"), List.of(settles("directive:U", aNames)))
                .pack("dist-b", List.of("left", "right"), List.of(settles("directive:U", bNames, bVersion)));
    }

    @Test
    void twoUnorderedPresetHoldersAreRefusedAndADependentWithAnEntryIsNot() {
        Packs unordered =
                new Packs().pack("org").pack("project").presets("org", "team").presets("project", "team");

        assertThat(unordered.presetFaults()).singleElement().satisfies(refusal -> {
            assertThat(refusal.failure()).isEqualTo(Failure.SIBLING_CONFLICT);
            assertThat(named(refusal)).containsExactly("project", "org");
            assertThat(refusal.detail()).contains("both hold the preset `team`, and neither builds on the other");
        });

        Packs ordered = new Packs()
                .pack("org")
                .pack("project", List.of("org"), List.of(replacesPreset("team", "org")))
                .presets("org", "team")
                .presets("project", "team");
        assertThat(ordered.presetFaults()).isEmpty();
    }

    @Test
    void aDependentsPresetCopyWithoutAPresetReplacementEntryIsRefused() {
        Packs bare = new Packs()
                .pack("org")
                .pack("project", List.of("org"), List.of())
                .presets("org", "team")
                .presets("project", "team");

        assertThat(bare.presetFaults()).singleElement().satisfies(refusal -> {
            assertThat(named(refusal)).containsExactly("project", "org");
            assertThat(refusal.detail())
                    .contains("redefines the preset `team`", "without a preset replacement entry")
                    .contains("{preset: team, replaces: " + id("org") + ", version: 1.0.0}");
        });

        Packs unheld = new Packs()
                .pack("org")
                .pack("project", List.of("org"), List.of(replacesPreset("team", "org")))
                .presets("org", "team");
        assertThat(unheld.presetFaults())
                .as("a preset replacement by a pack that holds no copy cannot stand")
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail()).contains("it holds no copy of the preset"));
    }

    @Test
    void aReplacedCopyThatIsNotOpenAlongTheClosureWithoutItsReplacerIsRefused() {
        Packs locked = new Packs()
                .pack("org", "directive:U")
                .pack("project", List.of("org"), List.of(replaces("directive:U", "org")), "directive:U")
                .policy("org", "directive:U", MutabilityLevel.LOCKED);

        assertThat(locked.integrityFaults()).singleElement().satisfies(fault -> {
            assertThat(fault.code()).isEqualTo(RefusalCode.OVERRIDE_NOT_PERMITTED);
            assertThat(fault.packs()).extracting(RefusalPack::name).containsExactly("project", "org");
        });
        assertThat(new Packs()
                        .pack("org", "directive:U")
                        .pack("project", List.of("org"), List.of(replaces("directive:U", "org")), "directive:U")
                        .integrityFaults())
                .isEmpty();
    }

    @Test
    void aSettlementThatDisplacesAnExtendableCopyIsRefusedWithARemedyThatCanSucceed() {
        Packs extendable = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack("dist", List.of("left", "right"), List.of(settles("directive:U", "left")))
                .policy("right", "directive:U", MutabilityLevel.EXTENDABLE);

        assertThat(extendable.integrityFaults()).singleElement().satisfies(fault -> {
            assertThat(fault.code()).isEqualTo(RefusalCode.OVERRIDE_NOT_PERMITTED);
            assertThat(fault.detail())
                    .contains("so no settlement can displace it")
                    .contains("Keep only one holder in the activation's closure, or ask the author of pack `right`");
        });
        assertThat(new Packs()
                        .pack("left", "directive:U")
                        .pack("right", "directive:U")
                        .pack("dist", List.of("left", "right"), List.of(settles("directive:U", "left")))
                        .integrityFaults())
                .isEmpty();
    }

    @Test
    void aReplacementEntryNamingAStepSaysTheEntryOnItsMissionTypeCoversIt() {
        Packs stepEntry = new Packs()
                .pack("base", "mission_type:software-dev", "action:software-dev/plan")
                .pack(
                        "team",
                        List.of("base"),
                        List.of(
                                replaces("mission_type:software-dev", "base"),
                                replaces("action:software-dev/plan", "base")),
                        "mission_type:software-dev",
                        "action:software-dev/plan");

        assertThat(stepEntry.faults())
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail())
                        .contains("a step has no replacement entry of its own; the entry on its mission type"
                                + " `mission_type:software-dev` covers it")
                        .doesNotContain("holds no copy"));
    }

    @Test
    void aContestNoSettlementCouldPassIntegritySaysSoInsteadOfPointingAtASettlement() {
        Packs unsettleable = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .policy("left", "directive:U", MutabilityLevel.EXTENDABLE)
                .policy("right", "directive:U", MutabilityLevel.LOCKED);

        assertThat(unsettleable.faultsUnderPolicy())
                .as("DC-5: whichever copy a settlement keeps, the other is not open, so no settlement can pass")
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail())
                        .contains("no settlement counts for it, and none can pass integrity: the artifact is locked"
                                + " along the closure (set by pack " + id("right") + ")")
                        .contains("Keep only one holder in the activation's closure")
                        .doesNotContain("settle the contest from a pack"));

        Packs settleable = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .policy("right", "directive:U", MutabilityLevel.LOCKED);
        assertThat(settleable.faultsUnderPolicy())
                .as("a settlement for right displaces only left's open copy, so the remedy points at a settlement")
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail())
                        .contains("no settlement counts for it; declare depends_on between them")
                        .doesNotContain("none can pass integrity"));
    }

    /**
     * Pack-doctor's set check reads each pack's policy as the offering does (review F3), so for one closure no
     * settlement could pass integrity for, both give the one remedy.
     */
    @Test
    void packDoctorAndTheOfferingGiveOneRemedyForAContestNoSettlementCouldPass() {
        Packs unsettleable = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .policy("left", "directive:U", MutabilityLevel.EXTENDABLE)
                .policy("right", "directive:U", MutabilityLevel.LOCKED);

        String offering = unsettleable.faultsUnderPolicy().getFirst().detail();
        assertThat(offering).contains("none can pass integrity");
        assertThat(unsettleable.closureFaults())
                .singleElement()
                .satisfies(fault -> assertThat(fault.detail()).isEqualTo(offering));
    }

    /**
     * A pack that could settle is left out of the judgment with the member (review F2): {@code dist} builds on both
     * contestants, holds no copy and itself locks the artifact. A settlement from it is judged without it, so the
     * remedy points at a settlement, and one from it passes integrity.
     */
    @Test
    void aPackThatCouldSettleAndSetsTheLevelDoesNotMakeTheContestUnsettleable() {
        Packs unsettled = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack("dist", List.of("left", "right"), List.of())
                .policy("dist", "directive:U", MutabilityLevel.LOCKED);

        assertThat(unsettled.faultsUnderPolicy())
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail())
                        .contains("no settlement counts for it; declare depends_on between them, or settle the contest"
                                + " from a pack that builds on all of them")
                        .doesNotContain("none can pass integrity"));
        assertThat(new Packs()
                        .pack("left", "directive:U")
                        .pack("right", "directive:U")
                        .pack("dist", List.of("left", "right"), List.of(settles("directive:U", "left")))
                        .policy("dist", "directive:U", MutabilityLevel.LOCKED)
                        .integrityFaults())
                .as("the settlement from dist is judged without dist, and right's copy is open")
                .isEmpty();
    }

    /**
     * Two packs that could settle and lock the artifact, one building on the other, make the contest unsettleable
     * (DC-5, DC-6): a settlement is judged without the maximal settlers only, so whichever of {@code p1} and {@code p2}
     * settle, alone or together, the lock of {@code p1} or of {@code p2} stays in the judgement, and every settlement
     * is refused.
     */
    @Test
    void orderedPacksThatCouldSettleAndLockTheArtifactLeaveNoSettlementThatCanPass() {
        Packs unsettleable = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack("p1", List.of("left", "right"), List.of())
                .pack("p2", List.of("p1"), List.of())
                .policy("p1", "directive:U", MutabilityLevel.LOCKED)
                .policy("p2", "directive:U", MutabilityLevel.LOCKED);

        assertThat(unsettleable.faultsUnderPolicy())
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail())
                        .contains("no settlement counts for it, and none can pass integrity: the artifact is locked")
                        .doesNotContain("settle the contest from a pack"));
        for (List<String> settlers : List.of(List.of("p1"), List.of("p2"), List.of("p1", "p2"))) {
            Packs settled = new Packs()
                    .pack("left", "directive:U")
                    .pack("right", "directive:U")
                    .pack(
                            "p1",
                            List.of("left", "right"),
                            settlers.contains("p1") ? List.of(settles("directive:U", "left")) : List.of())
                    .pack(
                            "p2",
                            List.of("p1"),
                            settlers.contains("p2") ? List.of(settles("directive:U", "left")) : List.of())
                    .policy("p1", "directive:U", MutabilityLevel.LOCKED)
                    .policy("p2", "directive:U", MutabilityLevel.LOCKED);
            assertThat(settled.integrityFaults())
                    .as("a settlement from %s is refused", settlers)
                    .singleElement()
                    .satisfies(fault -> assertThat(fault.code()).isEqualTo(RefusalCode.OVERRIDE_NOT_PERMITTED));
        }
    }

    @Test
    void disagreeingSettlersNameTheEntriesThatDoNotCountToo() {
        Packs disagree = twoSettlers("left", "right", "1.0.0")
                .pack("half", List.of("left"), List.of(settles("directive:U", "left")));

        assertThat(disagree.faults())
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail())
                        .contains("none of which builds on the others, name different contestants")
                        .contains("; the settlement naming `" + id("left") + "` by pack `half` (" + id("half")
                                + ") does not count, because it does not build on every contestant"));

        Packs selfDisagreeing = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack(
                        "dist",
                        List.of("left", "right"),
                        List.of(settles("directive:U", "left"), settles("directive:U", "right")))
                .pack("half", List.of("right"), List.of(settles("directive:U", "right")));
        assertThat(selfDisagreeing.faults())
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail())
                        .contains("keep one settlement of the artifact")
                        .contains("; the settlement naming `" + id("right") + "` by pack `half` (" + id("half")
                                + ") does not count, because it does not build on every contestant"));
    }

    // ---- settlement and change contests (design sections 3 and 8) -----------------------------------------------

    @Test
    void ofTwoSettlersTheOneThatBuildsOnTheOtherDecides() {
        Packs nested = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack("inner", List.of("left", "right"), List.of(settles("directive:U", "left")))
                .pack("outer", List.of("inner"), List.of(settles("directive:U", "right")));

        assertThat(nested.faults()).isEmpty();
        List<PackUnderResolution> closure = PackCompositionResolver.resolve(nested.packs);
        PackCompositionResolver.Settlement settlement = PackCompositionResolver.settle(
                closure,
                "directive:U",
                closure.stream().filter(pack -> pack.holds("directive:U")).toList());
        assertThat(settlement).isInstanceOfSatisfying(PackCompositionResolver.Settlement.Settled.class, settled -> {
            assertThat(settled.winner().descriptor().name()).isEqualTo("right");
            assertThat(settled.settlers())
                    .extracting(pack -> pack.descriptor().name())
                    .containsExactly("outer");
        });
    }

    @Test
    void aSettlementThatDoesNotCountBesideOneThatDoesIsIgnored() {
        Packs beside = new Packs()
                .pack("left", "directive:U")
                .pack("right", "directive:U")
                .pack("dist", List.of("left", "right"), List.of(settles("directive:U", "left")))
                .pack("stray", List.of("left"), List.of(settles("directive:U", "right")));

        assertThat(beside.faults())
                .as("DC-13: the stray entry is ignored, not refused")
                .isEmpty();
    }

    @Test
    void unorderedChangersContestSeparatelyAndOrderedChangersDoNot() {
        Packs unordered = new Packs()
                .changer("left", List.of(), List.of(), "directive:U")
                .changer("right", List.of(), List.of(), "directive:U");
        Packs ordered = new Packs()
                .changer("left", List.of(), List.of(), "directive:U")
                .changer("right", List.of("left"), List.of(), "directive:U");
        Packs settled = new Packs()
                .changer("left", List.of(), List.of(), "directive:U")
                .changer("right", List.of(), List.of(), "directive:U")
                .changer("dist", List.of("left", "right"), List.of(settles("directive:U", "right")));

        assertThat(unordered.faults())
                .singleElement()
                .satisfies(refusal -> assertThat(refusal.detail()).contains("both change the artifact `directive:U`"));
        assertThat(ordered.faults()).isEmpty();
        assertThat(settled.faults()).isEmpty();
    }

    // ---- order independence (NFR-003) ----------------------------------------------------------------------------

    static Stream<Supplier<Packs>> composes() {
        return Stream.of(
                () -> new Packs()
                        .pack("org", "directive:U")
                        .pack("project", "directive:U")
                        .pack("half", List.of("org"), List.of(settles("directive:U", "org"))),
                () -> twoSettlers("left", "right", "1.0.0"),
                () -> twoSettlers("left", "left", "1.0.0"),
                () -> new Packs()
                        .pack("left", "directive:U")
                        .pack("right", "directive:U")
                        .pack(
                                "dist",
                                List.of("left", "right"),
                                List.of(settles("directive:U", "left"), settles("directive:U", "right"))),
                () -> new Packs()
                        .pack("org", "mission_type:M", "action:M/a")
                        .pack("project", List.of("org"), List.of(), "action:M/a")
                        .pack("stray", "action:M/a"),
                () -> new Packs()
                        .pack("org", "mission_type:M")
                        .pack("team", "mission_type:M")
                        .pack(
                                "project",
                                List.of("org", "team"),
                                List.of(settles("mission_type:M", "org")),
                                "action:M/a"),
                () -> new Packs()
                        .pack("left", "directive:U")
                        .pack("right", "directive:U")
                        .pack(
                                "dist-a",
                                List.of("left", "right"),
                                List.of(settles("directive:U", "left"), settles("directive:U", "right")))
                        .pack("dist-b", List.of("left", "right"), List.of(settles("directive:U", "left"))),
                () -> new Packs()
                        .pack("a", "directive:U", "mission_type:M", "action:M/s")
                        .pack("b", List.of("a"), List.of(), "directive:U", "mission_type:M")
                        .pack("c", List.of("a"), List.of(replaces("directive:U", "a")), "directive:U"),
                () -> new Packs()
                        .pack("a", List.of("b"), List.of(), "directive:U")
                        .pack("b", List.of("a"), List.of(), "directive:U")
                        .pack("c", "directive:U"),
                () -> new Packs()
                        .pack("org")
                        .pack("project", List.of("org"), List.of())
                        .pack("other")
                        .presets("org", "team")
                        .presets("project", "team")
                        .presets("other", "team"));
    }

    @ParameterizedTest
    @MethodSource("composes")
    void reversingThePacksGivesTheSameAnswers(Supplier<Packs> compose) {
        Packs forward = compose.get();
        Packs backward = forward.reversed();

        assertThat(answers(backward.faults())).isEqualTo(answers(forward.faults()));
        assertThat(answers(backward.presetFaults())).isEqualTo(answers(forward.presetFaults()));
        assertThat(PackCompositionResolver.mergeOrder(backward.packs))
                .isEqualTo(PackCompositionResolver.mergeOrder(forward.packs));
    }

    @Test
    void reversingTheRootsGivesTheSameRootedCompose() {
        Packs packs = twoSettlers("left", "right", "1.0.0")
                .pack("top", List.of("dist-a", "dist-b"), List.of(settles("directive:U", "left")));
        List<PackIdentifier> roots = List.of(new PackIdentifier("top"), new PackIdentifier("dist-a"));

        PackCompositionResolver.Rooted forward = PackCompositionResolver.composeRooted(packs.packs, roots);
        PackCompositionResolver.Rooted backward =
                PackCompositionResolver.composeRooted(packs.reversed().packs, roots.reversed());

        assertThat(backward.order()).isEqualTo(forward.order());
        assertThat(answers(backward.faults())).isEqualTo(answers(forward.faults()));
    }

    @Test
    void reversingTheClosureGivesTheSameMerge() {
        Packs packs = new Packs()
                .pack("a", "directive:U", "mission_type:M", "action:M/s")
                .pack("b", List.of("a"), List.of(replaces("directive:U", "a")), "directive:U")
                .pack(
                        "c",
                        List.of("a"),
                        List.of(replaces("directive:U", "a"), replaces("mission_type:M", "a")),
                        "directive:U",
                        "mission_type:M")
                .pack("d", List.of("b", "c"), List.of(settles("directive:U", "c")));

        assertThat(merged(packs.reversed())).isEqualTo(merged(packs));
        assertThat(merged(packs).winnerOf(Urn.parse("directive:U").orElseThrow()))
                .map(MergedClosure.Winner::packId)
                .contains(new PackIdentifier("c"));
    }

    private static MergedClosure merged(Packs packs) {
        List<PackUnderResolution> closure = PackCompositionResolver.resolve(packs.packs);
        return switch (LayerMerge.attempt(closure, Map.of(), new PerPackPolicy(Map.of()))) {
            case LayerMerge.Merged answered -> answered.closure();
            case LayerMerge.Refused refused -> throw refused.refusal();
        };
    }

    /** What a caller reads of each refusal: its failure, the packs it names and its detail. */
    private static List<List<Object>> answers(Collection<Refusal> faults) {
        return faults.stream()
                .map(refusal -> List.<Object>of(refusal.failure(), refusal.packs(), refusal.detail()))
                .toList();
    }
}
