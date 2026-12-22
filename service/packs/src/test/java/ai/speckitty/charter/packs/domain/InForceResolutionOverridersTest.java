package ai.speckitty.charter.packs.domain;

import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.InForceResolution.Edges;
import ai.speckitty.charter.packs.domain.InForceStates.ArtifactState;
import ai.speckitty.charter.packs.domain.InForceStates.Bucket;
import ai.speckitty.charter.packs.domain.InForceStates.OverrideNotApplied;
import ai.speckitty.charter.packs.domain.InForceStates.Reason;
import ai.speckitty.charter.packs.domain.InForceStates.State;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Every overrider in force is named (spec FR-013, SC-006; rules E5, E9, E14), in one of two orders.
 *
 * <ul>
 *   <li>The listings, {@code satisfiedBy}, {@code overriddenBy} and the overriders of an override not applied, list every
 *       artifact in force that overrides the artifact, directly or through a chain, by the full URN in code point order
 *       (DC-11). No mark reads them, so the packs that hold the overriders do not order them.
 *   <li>The overriders with conditions of an artifact ({@code conditionallyOverriddenBy}, L22) are in the ruled order
 *       (DC-14, amending the operator ruling of 2026-11-12 on #439): an overrider whose pack another's builds on comes
 *       first, then the URN. The marking takes the first applicable or undetermined one, so this order decides which
 *       overrider a mark names.
 * </ul>
 *
 * <p>Each fixture gives the overriders ids whose order by URN differs from the dependency order of their packs, so a
 * listing sorted by dependency, or a ruled order sorted by URN alone, fails here. A pack is a pack: no level orders
 * anything, and every winner carries the same level, which decides nothing.
 */
class InForceResolutionOverridersTest {

    /** The level every winner still carries; it decides nothing (ADR-0095), so one value serves every pack. */
    private static final PackLevel ANY_LEVEL = PackLevel.ORG;

    private static Urn u(String urn) {
        return Urn.parse(urn).orElseThrow();
    }

    private static List<Urn> list(String... urns) {
        return Arrays.stream(urns).map(InForceResolutionOverridersTest::u).toList();
    }

    /** A merged closure whose winners sit in named packs, the packs' dependencies, and the overrides edges. */
    private static final class Closure {

        private final Map<Urn, MergedClosure.Winner> winners = new LinkedHashMap<>();
        private final Map<PackIdentifier, Set<PackIdentifier>> dependencies = new LinkedHashMap<>();
        private final Map<Urn, Set<Urn>> overrides = new LinkedHashMap<>();
        private final Map<Urn, Set<Urn>> conditional = new LinkedHashMap<>();
        private final Map<Urn, List<String>> required = new LinkedHashMap<>();

        Closure in(String pack, String... urns) {
            return held(pack, PerPackPolicy.Level.OPEN, urns);
        }

        Closure lockedIn(String pack, String... urns) {
            return held(
                    pack, new PerPackPolicy.Level(MutabilityLevel.LOCKED, Optional.of(FixtureUlids.ulid(pack))), urns);
        }

        private Closure held(String pack, PerPackPolicy.Level policy, String... urns) {
            dependencies.putIfAbsent(new PackIdentifier(pack), new LinkedHashSet<>());
            for (String text : urns) {
                Urn urn = u(text);
                winners.put(
                        urn,
                        new MergedClosure.Winner(
                                urn, new PackIdentifier(pack), FixtureUlids.ulid(pack), ANY_LEVEL, policy));
            }
            return this;
        }

        /** The dependent builds on each dependency, directly or through others, as the merge records it. */
        Closure buildsOn(String dependent, String... dependencies) {
            Arrays.stream(dependencies)
                    .forEach(dependency -> this.dependencies
                            .computeIfAbsent(new PackIdentifier(dependent), k -> new LinkedHashSet<>())
                            .add(new PackIdentifier(dependency)));
            return this;
        }

        Closure overrides(String from, String to) {
            overrides.computeIfAbsent(u(from), k -> new LinkedHashSet<>()).add(u(to));
            return this;
        }

        /** An overrider that writes applicability conditions: a conditional specialisation (L22). */
        Closure overridesWithConditions(String from, String to) {
            conditional.computeIfAbsent(u(from), k -> new LinkedHashSet<>()).add(u(to));
            return this;
        }

        Closure requires(String... urns) {
            Arrays.stream(urns).forEach(urn -> required.put(u(urn), List.of("base")));
            return this;
        }

        InForceStates select(String... urns) {
            Set<Urn> selected = new LinkedHashSet<>(list(urns));
            MergedClosure merged = new MergedClosure(
                    winners, List.of(), List.of(), Map.of(), new RequiredFloor(required, Map.of()), dependencies);
            return InForceResolution.resolve(
                    merged, new Edges(overrides, conditional, Map.of(), Map.of()), InForceRequest.selecting(selected));
        }
    }

    /**
     * T in {@code base}, overridden by C in {@code base}, B in {@code mid}, which builds on {@code base}, and A in
     * {@code top}, which builds on both: in dependency order C, B, A; by URN A, B, C.
     */
    private static Closure aChain() {
        return new Closure()
                .in("base", "directive:C", "directive:T")
                .in("mid", "directive:B")
                .in("top", "directive:A")
                .buildsOn("mid", "base")
                .buildsOn("top", "mid", "base")
                .overrides("directive:A", "directive:T")
                .overrides("directive:B", "directive:T")
                .overrides("directive:C", "directive:T")
                .requires("directive:T");
    }

    private static ArtifactState stateOf(InForceStates states, String urn) {
        return states.stateOf(u(urn)).orElseThrow();
    }

    @Test
    void aSelectedArtifactHiddenByOverridersAlongAChainListsEveryOneByUrnNotByTheirPacks() {
        InForceStates states = aChain().select("directive:A", "directive:B", "directive:C", "directive:T");

        ArtifactState target = stateOf(states, "directive:T");
        assertThat(target.overriddenBy()).containsExactlyElementsOf(list("directive:A", "directive:B", "directive:C"));
        assertThat(target.satisfiedBy()).containsExactlyElementsOf(list("directive:A", "directive:B", "directive:C"));
    }

    @Test
    void aRequiredArtifactTheDocumentDoesNotSelectIsSatisfiedByEveryOverriderInTheSameOrder() {
        InForceStates states = aChain().select("directive:A", "directive:B", "directive:C");

        ArtifactState target = stateOf(states, "directive:T");
        assertThat(target.reason()).isEqualTo(Reason.NOT_SELECTED);
        assertThat(target.satisfiedBy()).containsExactlyElementsOf(list("directive:A", "directive:B", "directive:C"));
        assertThat(target.overriddenBy())
                .as("overriddenBy is for the reason overridden alone")
                .isEmpty();
    }

    @Test
    void theUrnsAreComparedByCodePointNotByUtf16Unit() {
        // U+FFFF and U+1F600: as UTF-16 units the surrogate pair of U+1F600 (0xD83D) sorts first; as code points it
        // sorts last.
        String bmp = "directive:X￿";
        String astral = "directive:X😀";
        InForceStates states = new Closure()
                .in("base", "directive:T", astral, bmp)
                .overrides(astral, "directive:T")
                .overrides(bmp, "directive:T")
                .select(astral, bmp, "directive:T");

        assertThat(stateOf(states, "directive:T").overriddenBy()).containsExactlyElementsOf(list(bmp, astral));
    }

    @Test
    void onlyTheOverridersInForceAreNamedAndOneIsAListOfOne() {
        InForceStates states = aChain().select("directive:B", "directive:T");

        ArtifactState target = stateOf(states, "directive:T");
        assertThat(target.overriddenBy()).containsExactly(u("directive:B"));
        assertThat(target.satisfiedBy()).containsExactly(u("directive:B"));
    }

    @Test
    void anArtifactNoOverriderHidesNamesNoneAndTheTopOfAChainIsTheOneInForce() {
        InForceStates states = new Closure()
                .in("base", "directive:F", "directive:E", "directive:T", "directive:U")
                .overrides("directive:F", "directive:E")
                .overrides("directive:E", "directive:T")
                .select("directive:F", "directive:E", "directive:T", "directive:U");

        assertThat(stateOf(states, "directive:T").overriddenBy()).containsExactly(u("directive:F"));
        assertThat(stateOf(states, "directive:E").overriddenBy()).containsExactly(u("directive:F"));
        assertThat(stateOf(states, "directive:U").overriddenBy()).isEmpty();
        assertThat(stateOf(states, "directive:F").satisfiedBy()).isEmpty();
    }

    @Test
    void theStateTheReasonAndTheBucketDoNotDependOnHowManyOverridersAreNamed() {
        InForceStates three = aChain().select("directive:A", "directive:B", "directive:C", "directive:T");
        InForceStates one = aChain().select("directive:B", "directive:T");

        for (InForceStates states : List.of(three, one)) {
            ArtifactState target = stateOf(states, "directive:T");
            assertThat(target.state()).isEqualTo(State.INACTIVE);
            assertThat(target.reason()).isEqualTo(Reason.OVERRIDDEN);
            assertThat(target.required()).isTrue();
            assertThat(target.bucket()).contains(Bucket.OVERRIDDEN);
            assertThat(states.requiredNotInForce()).isEmpty();
        }
        for (String overrider : List.of("directive:A", "directive:B", "directive:C")) {
            assertThat(stateOf(three, overrider).state()).isEqualTo(State.ACTIVE);
            assertThat(stateOf(three, overrider).reason()).isEqualTo(Reason.SELECTED);
        }
    }

    @Test
    void anOverrideOfALockedArtifactNotAppliedListsEveryOverriderInForceOnceByUrn() {
        InForceStates states = new Closure()
                .lockedIn("base", "directive:L")
                .in("base", "directive:C")
                .in("mid", "directive:B")
                .in("top", "directive:A")
                .buildsOn("mid", "base")
                .buildsOn("top", "mid", "base")
                .overrides("directive:A", "directive:L")
                .overrides("directive:B", "directive:L")
                .overrides("directive:C", "directive:L")
                .select("directive:A", "directive:B", "directive:C");

        assertThat(states.overrideNotApplied())
                .containsExactly(
                        new OverrideNotApplied(u("directive:L"), list("directive:A", "directive:B", "directive:C")));
        assertThat(stateOf(states, "directive:L").state()).isEqualTo(State.ACTIVE);
        assertThat(stateOf(states, "directive:L").overriddenBy()).isEmpty();
    }

    @Test
    void aMarkNamesTheOverriderOfThePackBuiltOnFirstWhateverTheUrns() {
        // DC-14, related packs: Z in base comes before A in top, which builds on base, though A sorts first by URN.
        // Among related packs the marks keep the order the levels gave.
        InForceStates states = new Closure()
                .in("base", "directive:T", "directive:Z")
                .in("top", "directive:A")
                .buildsOn("top", "base")
                .overridesWithConditions("directive:A", "directive:T")
                .overridesWithConditions("directive:Z", "directive:T")
                .select("directive:A", "directive:Z", "directive:T");

        ArtifactState target = stateOf(states, "directive:T");
        assertThat(target.reason()).isEqualTo(Reason.CONDITIONALLY_OVERRIDDEN);
        assertThat(target.overriddenBy()).containsExactlyElementsOf(list("directive:Z", "directive:A"));
    }

    @Test
    void theOverridersOfUnrelatedPacksAreInUrnOrderWhicheverPackComesFirstInTheClosure() {
        // DC-14, unrelated packs: neither alpha nor omega builds on the other, so the URN decides, not the closure
        // order (omega is listed first here) and not the pack ids.
        InForceStates states = new Closure()
                .in("omega", "directive:A")
                .in("alpha", "directive:T", "directive:Z")
                .overridesWithConditions("directive:Z", "directive:T")
                .overridesWithConditions("directive:A", "directive:T")
                .select("directive:Z", "directive:A", "directive:T");

        assertThat(stateOf(states, "directive:T").overriddenBy())
                .containsExactlyElementsOf(list("directive:A", "directive:Z"));
    }

    @Test
    void aRelatedPairKeepsItsOrderAroundAnUnrelatedOverriderThatSortsBetweenThem() {
        // top builds on base, and side is unrelated to both. By URN alone: A (top), M (side), Z (base). A must wait for
        // Z, so the first that can be placed by URN is M, then Z, then A: the order stays total, and a related pair is
        // never inverted.
        InForceStates states = new Closure()
                .in("base", "directive:T", "directive:Z")
                .in("top", "directive:A")
                .in("side", "directive:M")
                .buildsOn("top", "base")
                .overridesWithConditions("directive:A", "directive:T")
                .overridesWithConditions("directive:M", "directive:T")
                .overridesWithConditions("directive:Z", "directive:T")
                .select("directive:A", "directive:M", "directive:Z", "directive:T");

        assertThat(stateOf(states, "directive:T").overriddenBy())
                .containsExactlyElementsOf(list("directive:M", "directive:Z", "directive:A"));
    }

    @Test
    void manyUnrelatedOverridersAreInUrnOrderWhateverOrderTheResolutionMeetsThemIn() {
        // The resolution meets the overriders in hash order, not in the order written here, so only the tie-break by
        // URN gives one order: eight unrelated packs, one overrider each, with ids whose hash order is not their order.
        Closure closure = new Closure().in("base", "directive:T");
        List<String> ids = List.of("zulu", "alpha", "mike", "bravo", "yankee", "charlie", "xray", "delta");
        for (String id : ids) {
            closure.in("pack-" + id, "directive:" + id).overridesWithConditions("directive:" + id, "directive:T");
        }
        List<String> selected =
                new ArrayList<>(ids.stream().map(id -> "directive:" + id).toList());
        selected.add("directive:T");

        InForceStates states = closure.select(selected.toArray(String[]::new));

        assertThat(stateOf(states, "directive:T").overriddenBy())
                .containsExactlyElementsOf(list(
                        "directive:alpha",
                        "directive:bravo",
                        "directive:charlie",
                        "directive:delta",
                        "directive:mike",
                        "directive:xray",
                        "directive:yankee",
                        "directive:zulu"));
    }
}
