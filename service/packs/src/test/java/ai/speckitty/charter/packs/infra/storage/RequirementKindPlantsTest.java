package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.validation.Reason;
import ai.speckitty.charter.kernel.validation.Severity;
import ai.speckitty.charter.packs.application.ActivationImpact;
import ai.speckitty.charter.packs.application.ClosureImpactCheck;
import ai.speckitty.charter.packs.application.ConsistentRead;
import ai.speckitty.charter.packs.application.InboundReferences;
import ai.speckitty.charter.packs.application.OfferingReadService;
import ai.speckitty.charter.packs.application.PackMutabilityPolicy;
import ai.speckitty.charter.packs.application.PackRegistrationService;
import ai.speckitty.charter.packs.application.PackRegistrationService.Outcome;
import ai.speckitty.charter.packs.application.PackRegistrationService.Preconditions;
import ai.speckitty.charter.packs.application.PackRegistrationService.RegistrationOutcome;
import ai.speckitty.charter.packs.application.PackWriteGeneration;
import ai.speckitty.charter.packs.application.StagedPack;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.PackCodes;
import ai.speckitty.charter.packs.domain.PackCompositionResolver;
import ai.speckitty.charter.packs.domain.PackRoot;
import ai.speckitty.charter.packs.examples.PlantedPacks;
import ai.speckitty.charter.packvalidation.PackCheck;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * The requirement-kind plants (ADR-0092; FR-003 to FR-006, NFR-004, SC-002), each a pack with exactly one fault beside a
 * control that differs only in it:
 *
 * <ul>
 *   <li>{@code planted/requirement-kinds-duplicate-prefix}: the kinds FR, SC, FR, refused at the repeat's prefix as a
 *       {@code uniqueItems} violation (FR-004);
 *   <li>{@code planted/requirement-kinds-prefix-lower-case}: the prefix {@code fr}, refused by its pattern (FR-005);
 *   <li>{@code planted/requirement-kinds-empty-list}: {@code requirement_kinds: []}, refused by its {@code minItems}
 *       (FR-003);
 *   <li>{@code planted/requirement-kinds-term-unresolved}: a bare term the pack's own context {@code core} does not hold.
 *       It is accepted, not refused, and has no holder (ADR-0092 decision 5; ADR-0053 decision 7): the term mints no
 *       edge, so nothing reports it;
 *   <li>{@code planted/requirement-kinds-term-unqualified-across-packs}: two packs, which a plant's one tree cannot hold,
 *       so the plant names {@link #aBareTermOnlyAnotherPackHoldsIsRefusedUnqualified} (FR-006).
 * </ul>
 *
 * <p>The three schema refusals carry the member's place on every surface: validate mode's finding, the load's violation
 * and the registration's {@code VALIDATION_FAILED} violation ({@code file#pointer}). A reference refusal carries no file
 * and no member pointer: its detail names the pack and the reference, and its violations are empty (NFR-004).
 */
@DisplayName("the requirement-kind plants: four refused at the member at fault, one accepted with no holder (ADR-0092)")
class RequirementKindPlantsTest {

    private static final String TYPE = "missions/rx/rx.mission-type.yaml";
    private static final String GLOSSARY = "glossaries/core.glossary.yaml";
    private static final String UNRESOLVED = "requirement-kinds-term-unresolved";
    private static final String BASE_ID = "01ARWG13C0000000000000BASE";
    private static final String DERIVED_ID = "01ARWG13C000000000000DERVD";

    // ---- the schema refusals ----------------------------------------------------------------------------------------

    @ParameterizedTest(name = "{0}")
    @CsvSource(
            quoteCharacter = '"',
            value = {
                "requirement-kinds-duplicate-prefix, /requirement_kinds/2/prefix, breaks schema keyword 'uniqueItems'",
                "requirement-kinds-prefix-lower-case, /requirement_kinds/0/prefix, 'prefix' does not match its pattern",
                "requirement-kinds-empty-list, /requirement_kinds, 'requirement_kinds' needs at least 1 item(s)"
            })
    @DisplayName("validate mode: one blocking artifact_schema_error at the member's place in the mission type file")
    void validateModeRefusesTheMember(String plant, String pointer, String says, @TempDir Path host) {
        List<Reason> findings = validate(planted(host, plant));

        assertThat(findings).singleElement().satisfies(finding -> {
            assertThat(finding.code()).isEqualTo(PackCodes.ARTIFACT_SCHEMA_ERROR);
            assertThat(finding.severity()).isEqualTo(Severity.VIOLATION);
            assertThat(finding.location().file()).isEqualTo(TYPE);
            assertThat(finding.location().pointer()).isEqualTo(pointer);
            assertThat(finding.detail()).endsWith(says);
        });
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(
            quoteCharacter = '"',
            value = {
                "requirement-kinds-duplicate-prefix, /requirement_kinds/2/prefix, breaks schema keyword 'uniqueItems'",
                "requirement-kinds-prefix-lower-case, /requirement_kinds/0/prefix, 'prefix' does not match its pattern",
                "requirement-kinds-empty-list, /requirement_kinds, 'requirement_kinds' needs at least 1 item(s)"
            })
    @DisplayName("the store's load refuses the member; the registration's staged load refuses VALIDATION_FAILED there")
    void theLoadAndRegistrationRefuseTheMember(String plant, String pointer, String says, @TempDir Path host) {
        Path pack = planted(host, plant);
        WholePackStore store = new WholePackStore(new YamlSerializationStrategy());

        assertThat(store.load(pack).pack().violations()).singleElement().satisfies(violation -> {
            assertThat(violation.file()).isEqualTo(TYPE);
            assertThat(violation.pointer()).isEqualTo(pointer);
            assertThat(violation.kind().value()).isEqualTo(PackCodes.ARTIFACT_SCHEMA_ERROR.value());
            assertThat(violation.reason()).endsWith(says);
        });
        assertThatThrownBy(() -> StagedReads.contents(store, pack))
                .isInstanceOfSatisfying(CharterRefusal.class, refusal -> {
                    assertThat(refusal.code()).isEqualTo(RefusalCode.VALIDATION_FAILED);
                    assertThat(refusal.violations()).singleElement().satisfies(violation -> {
                        assertThat(violation.pointer()).isEqualTo(TYPE + "#" + pointer);
                        assertThat(violation.code()).isEqualTo(PackCodes.ARTIFACT_SCHEMA_ERROR.value());
                        assertThat(violation.detail()).endsWith(says);
                    });
                });
    }

    /** Each schema plant's fault, as its mission type writes it, and the repair its control makes. */
    static Stream<Arguments> repairs() {
        String repeat = "- prefix: FR\n  term: term:core/functional-requirement\n  coverage: untracked\n";
        return Stream.of(
                Arguments.of("requirement-kinds-duplicate-prefix", repeat, repeat.replace("prefix: FR", "prefix: XR")),
                Arguments.of("requirement-kinds-prefix-lower-case", "- prefix: fr\n", "- prefix: FR\n"),
                Arguments.of("requirement-kinds-empty-list", "requirement_kinds: []\n", ""));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("repairs")
    @DisplayName("control: the same pack with the fault repaired validates, loads and registers")
    void theRepairedPackIsFine(String plant, String fault, String repair, @TempDir Path host) {
        Path pack = planted(host, plant);
        String text = read(pack.resolve(TYPE));
        assertThat(text).as("the plant holds its fault once").containsOnlyOnce(fault);
        write(pack.resolve(TYPE), text.replace(fault, repair));

        assertClean(pack);
        assertThat(register(new Registry(host.resolve("store")), pack, "qa").outcome())
                .isEqualTo(Outcome.CREATED);
    }

    // ---- the unresolved bare term -----------------------------------------------------------------------------------

    @Test
    @DisplayName("a bare term the pack's own context does not hold is accepted, not refused, and has no holder")
    void aBareTermThatResolvesNowhereIsAcceptedWithNoHolder(@TempDir Path host) {
        Path pack = planted(host, UNRESOLVED);
        assertClean(pack);
        Registry registry = new Registry(host.resolve("store"));

        RegistrationOutcome outcome = register(registry, pack, "qa");

        assertThat(outcome.outcome()).as("the pack registers").isEqualTo(Outcome.CREATED);
        assertThat(outcome.diagnostics()).as("nothing reports the term").isEmpty();
        OfferingReadService.ComposedClosure closure = registry.composed();
        assertThat(closure.facts().get("qa").references())
                .as("the term stands among the compose's references")
                .contains("term:core/no-such-term");
        assertThat(registry.holder(closure, "qa", "term:core/no-such-term"))
                .as("context core is held, no-such-term is not")
                .isEmpty();
    }

    @Test
    @DisplayName("control: with the term added to the glossary the pack registers, and the term is held")
    void withTheTermHeldThePackRegistersAndTheTermResolves(@TempDir Path host) {
        Path pack = planted(host, UNRESOLVED);
        write(
                pack.resolve(GLOSSARY),
                read(pack.resolve(GLOSSARY))
                        + "- id: no-such-term\n  name: no such term\n  definition: A term the control holds.\n"
                        + "  status: active\n");
        assertClean(pack);
        Registry registry = new Registry(host.resolve("store"));

        assertThat(register(registry, pack, "qa").outcome()).isEqualTo(Outcome.CREATED);
        assertThat(registry.holder(registry.composed(), "qa", "term:core/no-such-term"))
                .contains("qa");
    }

    // ---- the unqualified cross-pack term ----------------------------------------------------------------------------

    @Test
    @DisplayName("a bare term only another pack holds is refused unqualified, naming the term; qualified, it registers")
    void aBareTermOnlyAnotherPackHoldsIsRefusedUnqualified(@TempDir Path host) {
        Registry registry = new Registry(host.resolve("store"));
        Path base = pack(host.resolve("base"), BASE_ID, "base", "org", "", Map.of(GLOSSARY, glossary("lane")));
        assertThat(register(registry, base, "base").outcome()).isEqualTo(Outcome.CREATED);

        CharterRefusal refused = catchThrowableOfType(
                CharterRefusal.class,
                () -> register(registry, derived(host.resolve("bare"), "term:core/lane"), "derived"));

        assertThat(refused).as("the bare cross-pack term is refused").isNotNull();
        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_REFERENCE_UNQUALIFIED);
        assertThat(refused.getMessage())
                .contains("writes the bare reference `term:core/lane`")
                .contains("a cross-pack reference is written pack-qualified");
        assertThat(refused.violations())
                .as("a reference refusal carries no violation, so no file and no member pointer")
                .isEmpty();
        assertThat(register(registry, derived(host.resolve("qualified"), "base::term:core/lane"), "derived")
                        .outcome())
                .as("the control: the same term, pack-qualified")
                .isEqualTo(Outcome.CREATED);
        assertThat(registry.holder(registry.composed(), "derived", "base::term:core/lane"))
                .contains("base");
    }

    // ---- helpers ----------------------------------------------------------------------------------------------------

    /** The derived pack: no glossary of its own, and a mission type whose one kind cites the term. */
    private static Path derived(Path directory, String term) {
        String dependsOn = "depends_on:\n  - pack_id: " + BASE_ID + "\n    range: '>=1.0'\n";
        Path planted = PlantedPacks.plant(UNRESOLVED).resolve("files");
        return pack(
                directory,
                DERIVED_ID,
                "derived",
                "project",
                dependsOn,
                Map.of(
                        TYPE,
                        read(planted.resolve(TYPE)).replace("term:core/no-such-term", "'" + term + "'"),
                        "mission_type.graph.yaml",
                        read(planted.resolve("mission_type.graph.yaml")),
                        "drg/fragment.yaml",
                        read(planted.resolve("drg/fragment.yaml"))));
    }

    private static String glossary(String term) {
        return "schema_version: '1.0'\nid: core\nname: Core\ndescription: The base pack's glossary context.\nterms:\n"
                + "- id: " + term + "\n  name: " + term + "\n  definition: A term the base pack holds.\n"
                + "  status: active\n";
    }

    private static Path pack(
            Path directory, String packId, String name, String level, String extra, Map<String, String> files) {
        write(
                directory.resolve("pack.yaml"),
                "schema_version: \"2.0\"\npack_id: %s\npack_version: 1.0.0\nname: %s\npack_level: %s\n%s"
                        .formatted(packId, name, level, extra));
        files.forEach((file, text) -> write(directory.resolve(file), text));
        return directory;
    }

    private static RegistrationOutcome register(Registry registry, Path pack, String packId) {
        return registry.service.register(packId, new StagedPack(pack), Preconditions.none());
    }

    /** The registration over a pack domain of its own, wired as the deployment wires it, with no stored activation. */
    private static final class Registry {

        private final StorageRootLocations locations;
        private final DomainRepositoryService repository;
        private final PackRegistrationService service;
        private final ConsistentRead read;

        Registry(Path packs) {
            createDirectories(packs);
            YamlSerializationStrategy strategy = new YamlSerializationStrategy();
            this.locations = new StorageRootLocations(packs);
            this.repository = new DomainRepositoryService(locations, strategy);
            this.read = new ConsistentRead(new FileSystemPackSources(locations), PackWriteGeneration.shared());
            PackCommitStore commits = new PackCommitStore(locations, strategy);
            this.service = new PackRegistrationService(
                    new FileSystemPackInspector(),
                    new WholePackStore(strategy),
                    commits,
                    new CommitStorePackWriteStore(locations, strategy, commits),
                    new StagedPackViewFactory(locations, strategy),
                    new PackMutabilityPolicy(offerings(), repository, repository, read),
                    new InboundReferences(repository, repository, repository),
                    new ClosureImpactCheck(new StagedPackViewFactory(locations, strategy), ActivationImpact.NONE));
        }

        private OfferingReadService offerings() {
            return new OfferingReadService(repository, repository, repository, read);
        }

        OfferingReadService.ComposedClosure composed() {
            return offerings()
                    .composedWithFacts(repository.configured().stream()
                            .map(ConfiguredPack::id)
                            .toList());
        }

        Optional<String> holder(OfferingReadService.ComposedClosure closure, String referring, String reference) {
            return PackCompositionResolver.holderOf(
                            closure.packs(), new PackIdentifier(referring), PackQualifiedReference.parse(reference))
                    .map(pack -> pack.configured().id().value());
        }
    }

    private static void assertClean(Path pack) {
        WholePackStore store = new WholePackStore(new YamlSerializationStrategy());

        assertThat(validate(pack)).isEmpty();
        assertThat(store.load(pack).pack().violations()).isEmpty();
        assertThat(StagedReads.contents(store, pack).pack().violations()).isEmpty();
    }

    private static List<Reason> validate(Path pack) {
        return new PackCheck(new FileSystemPackInspector())
                .validate(new PackRoot("qa", Optional.of(PackLevel.ORG), pack.toString()))
                .findings();
    }

    /** A copy of the planted pack under {@code host}, so a test may change it. */
    private static Path planted(Path host, String plant) {
        return PlantedPacks.copyOf(plant, host);
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void write(Path file, String text) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void createDirectories(Path directory) {
        try {
            Files.createDirectories(directory);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
