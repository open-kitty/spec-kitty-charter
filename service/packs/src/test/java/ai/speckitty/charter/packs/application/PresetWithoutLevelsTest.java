package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.Fingerprint;
import ai.speckitty.charter.kernel.domain.NodeKind;
import ai.speckitty.charter.kernel.domain.PackDependency;
import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.PackOverride;
import ai.speckitty.charter.kernel.domain.PackPaths;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.MutabilityPolicySource;
import ai.speckitty.charter.packs.domain.PackCatalogRepository;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackDescriptorRepository;
import ai.speckitty.charter.packs.domain.PackSources;
import ai.speckitty.charter.packs.domain.Preset;
import ai.speckitty.charter.packs.domain.PresetItem;
import ai.speckitty.charter.packs.fixtures.CompositionFacts;
import ai.speckitty.charter.packs.fixtures.FixtureUlids;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Presets and the floor without levels (ADR-0095; design section 6, DC-2, DC-7, DC-25), over the closure query: the
 * copy whose selection applies is the dependency winner's, and only with a preset replacement entry; the floor is the
 * union of the must-have items of every governing copy in the closure; the closure tag reads no level. Each closure is
 * configured with levels that contradict its dependencies, so an outcome a level decided would show.
 */
class PresetWithoutLevelsTest {

    private static final Urn FROM_BASE = new Urn(NodeKind.DIRECTIVE, "FROM-BASE");
    private static final Urn FROM_TEAM = new Urn(NodeKind.DIRECTIVE, "FROM-TEAM");
    private static final Urn NEVER_APPLIED = new Urn(NodeKind.DIRECTIVE, "NEVER-APPLIED");

    private static final Preset BASE_TEAM = new Preset(
            "team", "the base copy", Map.of(ArtifactKind.DIRECTIVE, List.of(PresetItem.mustHave("FROM-BASE"))));
    private static final Preset DEPENDENT_TEAM = new Preset(
            "team", "the dependent's copy", Map.of(ArtifactKind.DIRECTIVE, List.of(PresetItem.mustHave("FROM-TEAM"))));

    private final List<ConfiguredPack> configured = new ArrayList<>();
    private final Map<String, PackDescriptor> descriptors = new HashMap<>();
    private final Map<String, PackCompositionFacts> facts = new HashMap<>();

    /** Adds a pack; the first pack added holds every directive the presets name, so each is held once. */
    private void pack(String id, PackLevel level, PackDescriptor descriptor, Preset... presets) {
        List<String> held = configured.isEmpty()
                ? List.of("directive:FROM-BASE", "directive:FROM-TEAM", "directive:NEVER-APPLIED")
                : List.of();
        configured.add(new ConfiguredPack(new PackIdentifier(id), level));
        descriptors.put(id, descriptor);
        facts.put(
                id,
                CompositionFacts.of(
                        List.of(), held, List.of(), List.of(), MutabilityPolicySource.empty(), List.of(presets)));
    }

    private static PackDescriptor descriptor(String packId, List<String> dependsOn, PackOverride... overrides) {
        return new PackDescriptor(
                FixtureUlids.of(packId),
                "1.0.0",
                Optional.empty(),
                packId,
                Optional.empty(),
                Optional.empty(),
                PackPaths.none(),
                dependsOn.stream()
                        .map(dependency -> new PackDependency(FixtureUlids.of(dependency), ">=1.0"))
                        .toList(),
                List.of(overrides));
    }

    private static PackOverride replacesTeamOf(String packId) {
        return new PackOverride.PresetReplacement("team", FixtureUlids.of(packId), "1.0.0");
    }

    private ClosureQueries queries() {
        PackSources sources = new PackSources() {
            @Override
            public String fingerprint() {
                return "whole";
            }

            @Override
            public String fingerprintOf(Collection<String> packNames) {
                return "scoped:" + packNames;
            }
        };
        PackDescriptorRepository repository = new PackDescriptorRepository() {
            @Override
            public PackDescriptor get(PackIdentifier pack) {
                return find(pack).orElseThrow();
            }

            @Override
            public Optional<PackDescriptor> find(PackIdentifier pack) {
                return Optional.ofNullable(descriptors.get(pack.value()));
            }

            @Override
            public void save(PackIdentifier pack, PackDescriptor descriptor) {
                throw new UnsupportedOperationException("the closure never writes");
            }
        };
        ConsistentRead read = new ConsistentRead(sources);
        PackCatalogRepository catalog = () -> List.copyOf(configured);
        OfferingReadService offering =
                new OfferingReadService(catalog, repository, pack -> facts.get(pack.value()), read);
        return new ClosureQueries(offering, catalog, read);
    }

    private ClosureView snapshot(String... roots) {
        return queries()
                .snapshot(List.of(roots).stream().map(PackIdentifier::new).toList());
    }

    /** base holds team at the project label; dependent builds on it at the built-in label, so no level orders them. */
    private void dependentOverBase(PackOverride... dependentEntries) {
        pack("base", PackLevel.PROJECT, descriptor("base", List.of()), BASE_TEAM);
        pack(
                "dependent",
                PackLevel.BUILT_IN,
                descriptor("dependent", List.of("base"), dependentEntries),
                DEPENDENT_TEAM);
    }

    @Test
    void aDependentsCopyWithAPresetReplacementEntryAppliesWhateverTheLevels() {
        dependentOverBase(replacesTeamOf("base"));

        ClosureView view = snapshot("dependent");

        assertThat(view.presets().get("team"))
                .as("the copy of the holder that builds on the other applies (DC-7)")
                .isEqualTo(new ClosureView.HeldPreset(DEPENDENT_TEAM, FixtureUlids.ulid("dependent")));
        assertThat(view.heldPresets()).as("each preset id once").hasSize(1);
        assertTheQueryAndTheMergePickOneCopy(view);
    }

    /**
     * The query's preset winner ({@code ClosureQueries.winningPresets} over {@code ClosureView.buildsOn}) is the merge's
     * ({@code LayerMerge.mergedPresets} over {@code BuildsOn.maximal}): the same copy and holder for every id.
     */
    private static void assertTheQueryAndTheMergePickOneCopy(ClosureView view) {
        Map<String, ClosureView.HeldPreset> merged = new LinkedHashMap<>();
        view.merged()
                .closure()
                .presets()
                .forEach((id, preset) ->
                        merged.put(id, new ClosureView.HeldPreset(preset.preset(), preset.descriptorPackId())));
        assertThat(view.presets()).as("parity with the layer merge").isEqualTo(merged);
    }

    @Test
    void aChainOfThreeHoldersAppliesTheCopyOfTheOneThatBuildsOnBothAsTheMergeDoes() {
        Preset middle = new Preset("team", "the middle copy", Map.of());
        pack("base", PackLevel.PROJECT, descriptor("base", List.of()), BASE_TEAM);
        pack("middle", PackLevel.BUILT_IN, descriptor("middle", List.of("base"), replacesTeamOf("base")), middle);
        pack("top", PackLevel.ORG, descriptor("top", List.of("middle"), replacesTeamOf("middle")), DEPENDENT_TEAM);

        ClosureView view = snapshot("top");

        assertThat(view.presets().get("team"))
                .isEqualTo(new ClosureView.HeldPreset(DEPENDENT_TEAM, FixtureUlids.ulid("top")));
        assertTheQueryAndTheMergePickOneCopy(view);
        assertThat(view.isRequired(FROM_BASE))
                .as("the bottom copy's must-have binds under two replacements")
                .isTrue();
    }

    @Test
    void aDependentsCopyWithoutAPresetReplacementEntryRefusesTheClosureNamingBothPacks() {
        dependentOverBase();

        assertThatThrownBy(() -> snapshot("dependent")).isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
            assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT);
            assertThat(refusal.getMessage())
                    .contains("the preset `team`")
                    .contains("without a preset replacement entry");
        });
    }

    @Test
    void aParentsMustHaveStaysRequiredUnderTheChildsCopy() {
        dependentOverBase(replacesTeamOf("base"));

        ClosureView view = snapshot("dependent");

        assertThat(view.isRequired(FROM_BASE))
                .as("C31, R4: the replaced copy keeps its must-have items; only the selection is replaced")
                .isTrue();
        assertThat(view.floor().requiringPacks(FROM_BASE)).containsExactly(FixtureUlids.of("base"));
        assertThat(view.floor().requiringPacks(FROM_TEAM)).containsExactly(FixtureUlids.of("dependent"));
        assertThat(view.floor())
                .as("one rule: the view's floor is the merge's union floor")
                .isEqualTo(view.mergedFloor());
    }

    @Test
    void aGoverningPresetTheActivationNeverAppliesStillBinds() {
        Preset governing = new Preset(
                "audit", "governs", Map.of(ArtifactKind.DIRECTIVE, List.of(PresetItem.mustHave("NEVER-APPLIED"))));
        pack("base", PackLevel.PROJECT, descriptor("base", List.of()), governing);
        pack("dependent", PackLevel.BUILT_IN, descriptor("dependent", List.of("base")));

        ClosureView view = snapshot("dependent");

        assertThat(view.isRequired(NEVER_APPLIED))
                .as("DC-2: every governing copy in the closure binds, applied or not")
                .isTrue();
        assertThat(view.floor().requiringPacks(NEVER_APPLIED)).containsExactly(FixtureUlids.of("base"));
    }

    @Test
    void twoHoldersOfOnePresetIdThatBuildOnNeitherOneAnotherRefuseTheClosureWhateverTheirLevels() {
        pack("left", PackLevel.BUILT_IN, descriptor("left", List.of()), BASE_TEAM);
        pack("right", PackLevel.PROJECT, descriptor("right", List.of()), DEPENDENT_TEAM);
        pack("both", PackLevel.ORG, descriptor("both", List.of("left", "right")));

        assertThatThrownBy(() -> snapshot("both"))
                .as("no level orders them, and no entry settles a preset contest (C-007)")
                .isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
                    assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT);
                    assertThat(refusal.getMessage()).contains("neither builds on the other");
                });
    }

    @Test
    void theClosureTagIsV2AndDigestsNoLevel() {
        dependentOverBase(replacesTeamOf("base"));
        String asLabelled = snapshot("dependent").closureFingerprint();
        List<ConfiguredPack> relabelled = configured.stream()
                .map(pack -> new ConfiguredPack(pack.id(), PackLevel.ORG))
                .toList();
        configured.clear();
        configured.addAll(relabelled);

        assertThat(snapshot("dependent").closureFingerprint())
                .as("the same packs with the same content at other levels")
                .isEqualTo(asLabelled);
        assertThat(asLabelled)
                .as("DC-25: the tag, then each pack's configured id, then each pack's own digest, in closure order")
                .isEqualTo(Fingerprint.sha256()
                        .add("charter-closure/v2")
                        .add("base")
                        .add("dependent")
                        .add("scoped:[base]")
                        .add("scoped:[dependent]")
                        .value());
    }
}
