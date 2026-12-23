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
 * Presets and the floor (ADR-0095; design section 6, DC-2, DC-7, DC-25), over the closure query: the copy whose
 * selection applies is the dependency winner's, and only with a preset replacement entry; the floor is the union of the
 * must-have items of every governing copy in the closure; the closure tag reads no {@code pack_level} label. The packs
 * are ordered by {@code depends_on} alone.
 */
class PresetCompositionTest {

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
    private void pack(String id, PackDescriptor descriptor, Preset... presets) {
        List<String> held = configured.isEmpty()
                ? List.of("directive:FROM-BASE", "directive:FROM-TEAM", "directive:NEVER-APPLIED")
                : List.of();
        configured.add(new ConfiguredPack(new PackIdentifier(id)));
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

    /** Gives a pack's descriptor the free-text {@code pack_level} label {@code label}, all else as it was. */
    private void relabel(String id, String label) {
        PackDescriptor was = descriptors.get(id);
        descriptors.put(
                id,
                new PackDescriptor(
                        was.packId(),
                        was.packVersion(),
                        was.parentPack(),
                        was.name(),
                        Optional.of(label),
                        was.requiresCore(),
                        was.paths(),
                        was.dependencies(),
                        was.overrides()));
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

    /** base holds team; dependent builds on base and holds its own copy of team, with the given entries. */
    private void dependentOverBase(PackOverride... dependentEntries) {
        pack("base", descriptor("base", List.of()), BASE_TEAM);
        pack("dependent", descriptor("dependent", List.of("base"), dependentEntries), DEPENDENT_TEAM);
    }

    @Test
    void aDependentsCopyWithAPresetReplacementEntryApplies() {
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
        pack("base", descriptor("base", List.of()), BASE_TEAM);
        pack("middle", descriptor("middle", List.of("base"), replacesTeamOf("base")), middle);
        pack("top", descriptor("top", List.of("middle"), replacesTeamOf("middle")), DEPENDENT_TEAM);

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
        pack("base", descriptor("base", List.of()), governing);
        pack("dependent", descriptor("dependent", List.of("base")));

        ClosureView view = snapshot("dependent");

        assertThat(view.isRequired(NEVER_APPLIED))
                .as("DC-2: every governing copy in the closure binds, applied or not")
                .isTrue();
        assertThat(view.floor().requiringPacks(NEVER_APPLIED)).containsExactly(FixtureUlids.of("base"));
    }

    @Test
    void twoHoldersOfOnePresetIdThatBuildOnNeitherOneAnotherRefuseTheClosure() {
        pack("left", descriptor("left", List.of()), BASE_TEAM);
        pack("right", descriptor("right", List.of()), DEPENDENT_TEAM);
        pack("both", descriptor("both", List.of("left", "right")));

        assertThatThrownBy(() -> snapshot("both"))
                .as("no dependency orders them, and no entry settles a preset contest (C-007)")
                .isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
                    assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT);
                    assertThat(refusal.getMessage()).contains("neither builds on the other");
                });
    }

    @Test
    void theClosureTagIsV2AndDigestsNoPackLevelLabel() {
        dependentOverBase(replacesTeamOf("base"));
        String unlabelled = snapshot("dependent").closureFingerprint();
        relabel("base", "built-in");
        relabel("dependent", "project");
        String labelled = snapshot("dependent").closureFingerprint();
        relabel("base", "project");
        relabel("dependent", "built-in");

        assertThat(List.of(labelled, snapshot("dependent").closureFingerprint()))
                .as("the same packs with the same content, labelled one way, then the other: the pack_level label is"
                        + " display text the closure tag never reads")
                .containsOnly(unlabelled);
        assertThat(unlabelled)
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
