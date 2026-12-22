package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.PackOverride;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.PackUlid;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.MergedClosure;
import ai.speckitty.charter.packs.domain.MutabilityPolicySource;
import ai.speckitty.charter.packs.domain.NodeAttribution;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.PerPackPolicy;
import ai.speckitty.charter.packs.domain.RequiredFloor;
import ai.speckitty.charter.packs.fixtures.ClosureViews;
import ai.speckitty.charter.packs.fixtures.CompositionFacts;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * The pinned version read ({@link ClosureView#versionsWithin}, #717) without levels: a pack that pins a role sees the
 * pinned profile as its own closure's dependency winner, so a copy of a pack that builds on the pinner never enters
 * the pinner's view, and the selection reads compare that view with the copy in force in the whole closure. Every pack
 * is configured at a level that contradicts its dependencies, so an answer a level decided would show.
 */
class ClosureViewPinnedVersionTest {

    private static final String PROFILE = "human-reviewer";

    private final List<PackUnderResolution> packs = new ArrayList<>();
    private final Map<String, PackCompositionFacts> facts = new LinkedHashMap<>();
    private final Map<PackUlid, MutabilityPolicySource> policies = new LinkedHashMap<>();

    /** Adds a pack in closure order (dependencies first) that holds the profile and replaces the copies named. */
    private ClosureViewPinnedVersionTest pack(
            String name, PackLevel level, List<String> dependsOn, String... replaces) {
        List<PackOverride> overrides = new ArrayList<>();
        for (String replaced : replaces) {
            overrides.add(new PackOverride.Replacement("agent_profile:" + PROFILE, FixtureUlids.of(replaced), "1.0.0"));
        }
        return add(name, level, dependsOn, List.of("agent_profile:" + PROFILE), overrides);
    }

    /** Adds a pack that holds no copy of the profile and settles its contest for the member named. */
    private ClosureViewPinnedVersionTest settler(String name, PackLevel level, List<String> dependsOn, String member) {
        return add(
                name,
                level,
                dependsOn,
                List.of(),
                List.of(new PackOverride.Settlement("agent_profile:" + PROFILE, FixtureUlids.of(member), "1.0.0")));
    }

    private ClosureViewPinnedVersionTest add(
            String name, PackLevel level, List<String> dependsOn, List<String> held, List<PackOverride> overrides) {
        String id = FixtureUlids.of(name);
        PackDescriptor descriptor = new PackDescriptor(
                id,
                "1.0.0",
                Optional.empty(),
                name,
                Optional.empty(),
                Optional.empty(),
                PackPaths.none(),
                dependsOn.stream()
                        .map(other -> new PackDependency(FixtureUlids.of(other), ">=0"))
                        .toList(),
                overrides);
        packs.add(new PackUnderResolution(
                new ConfiguredPack(new PackIdentifier(name), level), descriptor, List.of(), held));
        MutabilityPolicySource policy = MutabilityPolicySource.empty();
        facts.put(name, CompositionFacts.of(List.of(), held, List.of(), List.of(), policy, List.of()));
        policies.put(new PackUlid(id), policy);
        return this;
    }

    private ClosureView view() {
        return ClosureViews.of(
                List.of(),
                Map.<ArtifactKind, Set<String>>of(),
                Map.of(),
                new RequiredFloor(Map.of()),
                new PerPackPolicy(policies),
                packs.stream().map(PackUnderResolution::descriptorId).toList(),
                List.of(),
                Map.of(),
                "sha256:closure",
                EdgeIndex.of(packs, facts),
                new ClosureView.MergeInputs(packs, facts, new ClosureView.WinnerSource() {
                    @Override
                    public Optional<CharterArtifact> read(PackIdentifier pack, ArtifactKind kind, String id) {
                        // A pack's own copy, when it holds one.
                        return packs.stream()
                                .filter(held -> held.configured().id().equals(pack))
                                .filter(held -> held.referableArtifacts().contains(kind.token() + ":" + id))
                                .findFirst()
                                .map(held -> copyOf(pack, kind, id));
                    }

                    @Override
                    public Optional<ClosureView.WinningEntity> readWithNode(
                            PackIdentifier pack, ArtifactKind kind, String id) {
                        return read(pack, kind, id)
                                .map(copy -> new ClosureView.WinningEntity(copy, NodeAttribution.NONE));
                    }
                }));
    }

    private static Set<PackIdentifier> packs(String... names) {
        return Stream.of(names).map(PackIdentifier::new).collect(Collectors.toSet());
    }

    private static List<String> holdersOf(List<CharterArtifact> copies) {
        return copies.stream().map(copy -> copy.packId().value()).toList();
    }

    @Test
    void aDependentsReplacementNeverEntersThePinnersViewWhileItWinsTheClosure() {
        // suspicious pins the role and builds on base; agent-review builds on suspicious and replaces its copy.
        pack("base", PackLevel.PROJECT, List.of());
        pack("suspicious", PackLevel.PROJECT, List.of("base"), "base");
        pack("agent-review", PackLevel.BUILT_IN, List.of("suspicious"), "suspicious");
        ClosureView view = view();

        assertThat(holdersOf(view.versionsWithin(ArtifactKind.AGENT_PROFILE, PROFILE, packs("base", "suspicious"))))
                .as("#717: the pinner's own closure's dependency winner, its own copy over the one it builds on")
                .containsExactly("suspicious");
        assertThat(view.heldWinner(ArtifactKind.AGENT_PROFILE, PROFILE))
                .as("the copy in force across the closure is the dependent's, which the pin read compares against")
                .get()
                .extracting(MergedClosure.Winner::packId)
                .isEqualTo(new PackIdentifier("agent-review"));
        assertThat(holdersOf(view.versionsWithin(
                        ArtifactKind.AGENT_PROFILE, PROFILE, packs("base", "suspicious", "agent-review"))))
                .as("over the whole closure the read agrees with the merge's dependency winner")
                .containsExactly("agent-review");
    }

    @Test
    void holdersOfThePinnersClosureThatBuildOnNeitherOneAnotherAreAllAnsweredInClosureOrder() {
        pack("left", PackLevel.BUILT_IN, List.of());
        pack("right", PackLevel.PROJECT, List.of());
        pack("below-left", PackLevel.BUILT_IN, List.of("left"), "left");
        ClosureView view = view();

        assertThat(holdersOf(
                        view.versionsWithin(ArtifactKind.AGENT_PROFILE, PROFILE, packs("right", "left", "below-left"))))
                .as("no order picks between right and below-left, so both count and the pin read errs toward refusal;"
                        + " left is replaced by below-left, whatever the levels")
                .containsExactly("right", "below-left");
        assertThat(view.versionsWithin(ArtifactKind.AGENT_PROFILE, PROFILE, packs("absent")))
                .as("none of the packs holds it")
                .isEmpty();
    }

    @Test
    void aContestThePinnersOwnClosureSettlesAnswersTheSettledCopyOnly() {
        // pa and pb build on neither one another; the pinner builds on both, holds no copy and settles the contest.
        pack("pa", PackLevel.PROJECT, List.of());
        pack("pb", PackLevel.BUILT_IN, List.of());
        settler("suspicious", PackLevel.ORG, List.of("pa", "pb"), "pb");
        ClosureView view = view();

        assertThat(holdersOf(view.versionsWithin(ArtifactKind.AGENT_PROFILE, PROFILE, packs("pa", "pb", "suspicious"))))
                .as("the pinner's own settlement chose pb's copy, so pb's copy is its view: no false override")
                .containsExactly("pb");
        assertThat(view.heldWinner(ArtifactKind.AGENT_PROFILE, PROFILE))
                .as("the merge settles the contest by the same function, so the pin read and the winner agree")
                .get()
                .extracting(MergedClosure.Winner::packId)
                .isEqualTo(new PackIdentifier("pb"));
    }

    @Test
    void aSettlementForTheOtherContestantAnswersThatCopyAndAPackOutsideThePinnersClosureSettlesNothing() {
        pack("pa", PackLevel.PROJECT, List.of());
        pack("pb", PackLevel.BUILT_IN, List.of());
        settler("suspicious", PackLevel.ORG, List.of("pa", "pb"), "pa");
        settler("outside", PackLevel.ORG, List.of("pa", "pb"), "pb");
        ClosureView view = view();

        assertThat(holdersOf(view.versionsWithin(ArtifactKind.AGENT_PROFILE, PROFILE, packs("pa", "pb", "suspicious"))))
                .as("the pinner settles for pa; outside's settlement is not in the pinner's closure")
                .containsExactly("pa");
        assertThat(holdersOf(view.versionsWithin(ArtifactKind.AGENT_PROFILE, PROFILE, packs("pa", "pb"))))
                .as("no settlement among the packs: every contestant's copy, erring toward refusal")
                .containsExactly("pa", "pb");
    }

    private static CharterArtifact copyOf(PackIdentifier pack, ArtifactKind kind, String id) {
        return new CharterArtifact() {
            @Override
            public ArtifactKind kind() {
                return kind;
            }

            @Override
            public PackIdentifier packId() {
                return pack;
            }

            @Override
            public String localId() {
                return id;
            }

            @Override
            public Optional<String> schemaVersion() {
                return Optional.empty();
            }

            @Override
            public String label() {
                return id;
            }

            @Override
            public Optional<String> description() {
                return Optional.empty();
            }
        };
    }
}
