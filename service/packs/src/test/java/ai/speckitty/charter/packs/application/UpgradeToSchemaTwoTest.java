package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import ai.speckitty.charter.packs.application.PackRegistrationService.Outcome;
import ai.speckitty.charter.packs.application.PackRegistrationService.Preconditions;
import ai.speckitty.charter.packs.application.PackRegistrationService.RegistrationOutcome;
import ai.speckitty.charter.packs.infra.storage.CommitStorePackWriteStore;
import ai.speckitty.charter.packs.infra.storage.DomainRepositoryService;
import ai.speckitty.charter.packs.infra.storage.FileSystemPackInspector;
import ai.speckitty.charter.packs.infra.storage.FileSystemPackSources;
import ai.speckitty.charter.packs.infra.storage.PackCommitStore;
import ai.speckitty.charter.packs.infra.storage.StagedPackViewFactory;
import ai.speckitty.charter.packs.infra.storage.StorageRootLocations;
import ai.speckitty.charter.packs.infra.storage.WholePackStore;
import ai.speckitty.charter.packs.infra.storage.YamlSerializationStrategy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The upgrade to descriptor version 2.0 (ADR-0095, DC-12, DC-24, design §14.4), over the deployed wiring of a pack
 * domain: a stored {@code pack.yaml} from before 2.0 is refused on a read with its remedy, and registering the pack's
 * 2.0 release over it works, read for its raw {@code pack_id}, {@code name} and {@code pack_version} only. Packs are
 * registered again dependencies first, and a pack still waiting for its own 2.0 release refuses no write it is only a
 * bystander of.
 */
class UpgradeToSchemaTwoTest {

    private static final String BASE = "01ARWG13C0000000000000BASE";
    private static final String TEAM = "01ARWG13C0000000000000TEAM";
    private static final String HUB = "01ARWG13C000000000000000HB";
    private static final String DOCS = "01ARWG13C0000000000000DCS1";
    private static final String EXTRA = "01ARWG13C000000000000EXTRA";
    private static final String RING = "01ARWG13C0000000000000RNG1";

    @TempDir
    Path host;

    private Path packs;
    private Path uploads;
    private PackRegistrationService service;
    private DomainRepositoryService repository;

    @BeforeEach
    void aPackDomain() throws IOException {
        packs = Files.createDirectories(host.resolve("config/packs"));
        uploads = Files.createDirectories(host.resolve("uploads"));
        wire(packs);
    }

    @Test
    void aReadOfAPreSchemaTwoPackIsRefusedAtSchemaVersionWithItsRemedy() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> repository.find(new PackIdentifier("base")));

        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(refused.getMessage())
                .isEqualTo("pack.yaml of base declares schema_version 1.0; this service reads 2.0 (ADR-0095). Register"
                        + " this pack's schema_version 2.0 release, at a newer pack_version, or remove the pack.");
        assertThat(refused.violations()).extracting(RefusalViolation::pointer).containsExactly("/schema_version");
        assertThat(SchemaTwoUpgrade.isPreSchemaTwo(refused)).isTrue();
    }

    /**
     * Only a descriptor that declares no {@code schema_version}, or a version below 2.0, predates 2.0 (review C4): a
     * later version is unreadable as any schema fault is, never excused as pre-2.0, and an unquoted {@code 2.0}, a
     * YAML number, is told to quote it.
     */
    @ParameterizedTest
    @ValueSource(strings = {"\"1.2\"", "\"1\""})
    void aVersionBelowTwoAsAStringPredatesTwo(String declared) throws IOException {
        stored("base", "schema_version: " + declared + "\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> repository.find(new PackIdentifier("base")));

        assertThat(SchemaTwoUpgrade.isPreSchemaTwo(refused)).isTrue();
    }

    @Test
    void aLaterVersionIsUnreadableAndNotExcusedAsPreSchemaTwo() throws IOException {
        stored("base", "schema_version: \"3.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> repository.find(new PackIdentifier("base")));

        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(refused.getMessage()).doesNotContain("Register this pack's schema_version 2.0 release");
        assertThat(SchemaTwoUpgrade.isPreSchemaTwo(refused)).isFalse();
    }

    @Test
    void anUnquotedTwoIsToldToQuoteIt() throws IOException {
        stored("base", "schema_version: 2.0\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> repository.find(new PackIdentifier("base")));

        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(refused.getMessage())
                .isEqualTo("pack.yaml of base declares schema_version as the number 2.0; the schema reads the string"
                        + " \"2.0\": quote it, as schema_version: \"2.0\" (ADR-0095).");
        assertThat(SchemaTwoUpgrade.isPreSchemaTwo(refused)).isFalse();
    }

    @Test
    void anUnquotedIntegerTwoIsNamedAsTheNumberRead() throws IOException {
        stored("base", "schema_version: 2\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> repository.find(new PackIdentifier("base")));

        assertThat(refused.getMessage())
                .startsWith("pack.yaml of base declares schema_version as the number 2; the schema reads the string"
                        + " \"2.0\": quote it");
    }

    @Test
    void anUnquotedTwoWithMoreDigitsIsNamedAsTheNumberRead() throws IOException {
        stored("base", "schema_version: 2.00\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> repository.find(new PackIdentifier("base")));

        assertThat(refused.getMessage())
                .as("the loader reads a float as the BigDecimal of its text, so its digits are kept")
                .startsWith("pack.yaml of base declares schema_version as the number 2.00; the schema reads the"
                        + " string \"2.0\": quote it");
    }

    @Test
    void theReleaseRegistersOverAnUnversionedStoredDescriptor() throws IOException {
        stored("base", "pack_id: " + BASE + "\npack_version: 1.0.0\nname: base\npack_level: built-in\n");

        RegistrationOutcome outcome = register("base", release("base", BASE, "1.1.0", ""));

        assertThat(outcome.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(outcome.replaced())
                .hasValueSatisfying(replaced -> assertThat(replaced.version()).isEqualTo("1.0.0"));
        assertThat(repository.get(new PackIdentifier("base")).schemaVersion()).isEqualTo("2.0");
    }

    @Test
    void theReleaseRegistersOverAOnePointZeroStoredDescriptor() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");

        assertThat(register("base", release("base", BASE, "1.1.0", "")).outcome())
                .isEqualTo(Outcome.REPLACED);
    }

    @Test
    void theReleaseRegistersOverAStoredDescriptorWithAnOldOverridesEntry() throws IOException {
        stored(
                "base",
                "schema_version: \"2.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n"
                        + "overrides:\n  - artifact: directive:DIRECTIVE_001\n    member: " + TEAM + "\n");

        assertThat(register("base", release("base", BASE, "1.1.0", "")).outcome())
                .isEqualTo(Outcome.REPLACED);
    }

    @Test
    void theReleaseNeedsANewerPackVersionThanTheRawOne() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.0.0", "")));

        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
    }

    @Test
    void aReplaceKeepsTheRawPackId() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", TEAM, "1.1.0", "")));

        assertThat(refused.code()).isEqualTo(RefusalCode.VALIDATION_FAILED);
        assertThat(refused.getMessage()).contains("is stored with pack_id " + BASE);
    }

    @Test
    void aStoredDescriptorWithNoRawIdentityIsReplacedOnlyAfterItsRemoval() throws IOException {
        stored("base", "schema_version: \"1.0\"\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.1.0", "")));

        assertThat(refused.code()).isEqualTo(RefusalCode.REGISTRATION_CONFLICT);
        assertThat(refused.getMessage())
                .contains("declares no pack_id that is a ULID and no pack_version that is a PEP 440 version")
                .contains("remove the pack, then register it");
    }

    @Test
    void aStoredDescriptorWithNoRawPackVersionNamesThatField() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\nname: base\n");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.1.0", "")));

        assertThat(refused.code()).isEqualTo(RefusalCode.REGISTRATION_CONFLICT);
        assertThat(refused.getMessage())
                .contains("declares no pack_version that is a PEP 440 version, so there is nothing to replace it by");
    }

    /** The uniqueness checks no longer skip a pack whose descriptor cannot be read (review H1, second half). */
    @Test
    void aPreSchemaTwoPackStillHoldsItsPackIdAndName() throws IOException {
        stored("old", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: shared\n");

        CharterRefusal samePackId = catchThrowableOfType(
                CharterRefusal.class, () -> register("fresh", release("fresh", BASE, "1.0.0", "")));
        CharterRefusal sameName = catchThrowableOfType(
                CharterRefusal.class, () -> register("other", release("shared", TEAM, "1.0.0", "")));

        assertThat(samePackId.code()).isEqualTo(RefusalCode.REGISTRATION_CONFLICT);
        assertThat(samePackId.getMessage()).isEqualTo("The pack_id " + BASE + " is held by the stored pack old.");
        assertThat(sameName.code()).isEqualTo(RefusalCode.REGISTRATION_CONFLICT);
        assertThat(sameName.getMessage()).isEqualTo("The name shared is held by the stored pack old.");
    }

    /** A two-pack chain is registered again dependencies first; the other order names the dependency to register. */
    @Test
    void aChainIsRegisteredAgainDependenciesFirst() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored(
                "team",
                "schema_version: \"1.0\"\npack_id: " + TEAM + "\npack_version: 1.0.0\nname: team\n" + dependsOn(BASE));

        CharterRefusal dependentFirst = catchThrowableOfType(
                CharterRefusal.class, () -> register("team", release("team", TEAM, "1.1.0", dependsOn(BASE))));
        assertThat(dependentFirst.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(dependentFirst.getMessage()).contains("pack.yaml of base declares schema_version 1.0");

        RegistrationOutcome base = register("base", release("base", BASE, "1.1.0", ""));
        assertThat(base.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(base.notices().packsAwaitingUpgrade())
                .as("team's own depends_on cannot be read, so base's impact on it cannot be judged")
                .containsExactly("team");
        RegistrationOutcome team = register("team", release("team", TEAM, "1.1.0", dependsOn(BASE)));
        assertThat(team.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(team.notices().packsAwaitingUpgrade()).isEmpty();
    }

    /**
     * The exception excuses only the missing dependency on a pre-2.0 pack (design §14.4 addendum): the write's own
     * break in the same closure still refuses it. Here {@code hub} takes {@code base >=1.0,<1.1} and depends on the
     * pre-2.0 {@code docs}; registering {@code base} 1.1.0 breaks hub's range, whichever order hub lists its
     * dependencies in, and is refused as it is with no {@code docs} at all.
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aWritesOwnBreakInAClosureWithAPreSchemaTwoPackStillRefuses(boolean baseFirst) throws IOException {
        stored("base", "schema_version: \"2.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        String onBase = "  - pack_id: " + BASE + "\n    range: \">=1.0,<1.1\"\n";
        String onDocs = "  - pack_id: " + DOCS + "\n    range: \">=1.0\"\n";
        stored(
                "hub",
                "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: 1.0.0\nname: hub\ndepends_on:\n"
                        + (baseFirst ? onBase + onDocs : onDocs + onBase));

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.1.0", "")));

        assertThat(refused).as("base 1.1.0 breaks hub's range").isNotNull();
        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_DEPENDENCY_OUT_OF_RANGE);
    }

    /**
     * The impact-check rule (design §14.4): a closure the write joins whose only fault is a bystander's pre-2.0
     * descriptor does not refuse the write, and the notices name that pack. Here {@code hub} builds on both
     * {@code base} and {@code docs}; registering {@code base} joins {@code hub}'s closure, which still holds the pre-2.0
     * {@code docs}. Refusing it would leave {@code base} waiting for {@code docs} and nothing waiting for nobody: the
     * deadlock the rule exists for.
     */
    @Test
    void aBystandersPreSchemaTwoDescriptorDoesNotRefuseTheWriteAndTheNoticesNameIt() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        stored(
                "hub",
                "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: 1.0.0\nname: hub\n"
                        + "depends_on:\n  - pack_id: " + BASE + "\n    range: \">=1.0\"\n  - pack_id: " + DOCS
                        + "\n    range: \">=1.0\"\n");

        RegistrationOutcome outcome = register("base", release("base", BASE, "1.1.0", ""));

        assertThat(outcome.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(outcome.notices().packsAwaitingUpgrade()).containsExactly("docs");
        CharterRefusal stillBroken = catchThrowableOfType(
                CharterRefusal.class, () -> offerings().composedWithFacts(List.of(new PackIdentifier("hub"))));
        assertThat(stillBroken.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(stillBroken.getMessage()).contains("pack.yaml of docs declares schema_version none");
    }

    /**
     * A reference into an absent pre-2.0 pack is caused by that absence alone, so it is excused too (review cycle 2):
     * {@code hub} depends on {@code docs} and {@code base}, both pre-2.0, {@code docs} on {@code base}, and writes the
     * edge {@code directive:D_ONE -> docs::directive:X_ONE}. Registering {@code base} is accepted, naming {@code docs},
     * and {@code docs} is registered next. Refusing it would leave a deadlock only removing {@code hub} escapes.
     */
    @Test
    void aReferenceIntoAnAbsentPreSchemaTwoPackIsExcused() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n" + dependsOn(BASE));
        hub(DOCS, "docs::directive:X_ONE");

        RegistrationOutcome base = register("base", release("base", BASE, "1.1.0", ""));

        assertThat(base.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(base.notices().packsAwaitingUpgrade()).containsExactly("docs");
        Path docs = release("docs", DOCS, "1.1.0", dependsOn(BASE));
        write(
                docs.resolve("directives/X_ONE.directive.yaml"),
                "schema_version: \"1.0\"\nid: X_ONE\ntitle: Docs\nintent: Intent of X_ONE\nenforcement: required\n");
        assertThat(register("docs", docs).outcome())
                .as("docs's 2.0 release holds what hub references")
                .isEqualTo(Outcome.REPLACED);
    }

    /** The control: a reference into a readable pack that does not hold the artifact still refuses the write. */
    @Test
    void aReferenceIntoAReadablePackIsJudgedAsUsual() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n" + dependsOn(BASE));
        stored("lib", "schema_version: \"2.0\"\npack_id: " + TEAM + "\npack_version: 1.0.0\nname: lib\n");
        hub(TEAM, "lib::directive:X_ONE");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.1.0", "")));

        assertThat(refused).as("lib holds no X_ONE").isNotNull();
        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING);
    }

    /**
     * Narrowing a pack's facts for an absent pre-2.0 pack keeps its lifecycle references: {@code hub}'s edge into
     * {@code docs} is excused, and its mission type's lifecycle that {@code base} does not hold still refuses the write.
     */
    @Test
    void aLifecycleReferenceIsStillJudgedWhenAReferenceIntoAnAbsentPackIsExcused() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        hub(DOCS, "docs::directive:X_ONE");
        write(packs.resolve("hub/missions/flow/flow.mission-type.yaml"), """
                schema_version: "1.0"
                id: flow
                title: Flow
                description: A flow on a lifecycle of base
                work_package_lifecycle:
                  lifecycle: base::lifecycle:review
                steps:
                  - id: work
                    title: Work
                """);
        linkFlowStep();

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.1.0", "")));

        assertThat(refused).as("base 1.1.0 holds no lifecycle review").isNotNull();
        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING);
    }

    /**
     * A lifecycle, guard or asset reference into an absent pre-2.0 pack is excused as any other reference into it is:
     * {@code hub}'s mission type takes {@code docs}'s lifecycle and a step guard of it, its step enhancement adds a
     * lifecycle guard to that type, which cannot be judged without the lifecycle, and its own lifecycle and guard name
     * an asset of {@code docs}.
     */
    @Test
    void lifecycleGuardAndAssetReferencesIntoAnAbsentPreSchemaTwoPackAreExcused() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        hub(DOCS, "docs::directive:X_ONE");
        write(packs.resolve("hub/missions/flow/flow.mission-type.yaml"), """
                schema_version: "1.0"
                id: flow
                title: Flow
                description: A flow on a lifecycle of docs
                work_package_lifecycle:
                  lifecycle: docs::lifecycle:review
                  add_guards:
                    - transition: {from: planned, to: done}
                      guard:
                        - ref: docs::guard:ready
                steps:
                  - id: work
                    title: Work
                    transitions:
                      - to: end
                        guard:
                          - ref: docs::guard:ready
                """);
        linkFlowStep();
        write(packs.resolve("hub/missions/flow/enhancements/gate.step-enhancement.yaml"), """
                schema_version: '1.0'
                id: gate
                add_lifecycle_guards:
                - transition:
                    from: planned
                    to: done
                  guard:
                  - ref: docs::guard:ready
                """);
        lifecycleAndGuardNamingDocs();
        write(packs.resolve("hub/step_enhancement.graph.yaml"), """
                schema_version: '1.0'
                generated_at: STATIC
                nodes: []
                edges:
                - {source: 'step_enhancement:gate', target: 'action:flow/work', relation: enhances}
                """);

        RegistrationOutcome base = register("base", release("base", BASE, "1.1.0", ""));

        assertThat(base.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(base.notices().packsAwaitingUpgrade()).containsExactly("docs");
    }

    /** The hub's own lifecycle and guard, naming a guard and an asset of {@code docs}. */
    private void lifecycleAndGuardNamingDocs() throws IOException {
        write(packs.resolve("hub/lifecycles/own.lifecycle.yaml"), """
                schema_version: '1.0'
                id: own
                title: Own
                initial: planned
                states:
                - {id: planned, title: Planned}
                - {id: done, title: Done, terminal: true}
                transitions:
                - from: planned
                  to: done
                  guard:
                  - ref: docs::guard:ready
                  on_transition:
                  - run: {asset: 'docs::asset:x'}
                """);
        write(packs.resolve("hub/guards/checked.guard.yaml"), """
                schema_version: '1.0'
                id: checked
                title: Checked
                interface: guard/1
                implemented_by: docs::asset:x
                """);
    }

    /**
     * The control of the excuse above: the mission type left out for its lifecycle in {@code docs} still has its step
     * guard of the readable {@code base} judged, and {@code base} holds no such guard.
     */
    @Test
    void aGuardOfAReadablePackIsStillJudgedWhenTheTypesLifecycleIsInAnAbsentPack() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        hub(DOCS, "docs::directive:X_ONE");
        write(packs.resolve("hub/missions/flow/flow.mission-type.yaml"), """
                schema_version: "1.0"
                id: flow
                title: Flow
                description: A flow on a lifecycle of docs
                work_package_lifecycle:
                  lifecycle: docs::lifecycle:review
                steps:
                  - id: work
                    title: Work
                    transitions:
                      - to: end
                        guard:
                          - ref: base::guard:absent-one
                """);
        linkFlowStep();

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.1.0", "")));

        assertThat(refused).as("base 1.1.0 holds no guard absent-one").isNotNull();
        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING);
        assertThat(refused.getMessage()).contains("base::guard:absent-one");
    }

    /**
     * A readable pack's name is its own: when a hand-placed pre-2.0 pack declares the same name as a readable one
     * (registration keeps names unique, so only a placed file can), a reference qualified with that name is the
     * readable pack's and is judged as usual, not excused as pointing into the absent pack.
     */
    @Test
    void aReferenceQualifiedWithANameAReadablePackHoldsIsJudgedEvenWhenAPreSchemaTwoPackDeclaresItToo()
            throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        stored("lib", "schema_version: \"2.0\"\npack_id: " + TEAM + "\npack_version: 1.0.0\nname: docs\n");
        hub(TEAM, "docs::directive:X_ONE");

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.1.0", "")));

        assertThat(refused).as("lib, named docs, holds no X_ONE").isNotNull();
        assertThat(refused.code()).isEqualTo(RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING);
    }

    /**
     * An {@code overrides} entry naming an absent pre-2.0 pack is caused by that absence alone (design §14.4): with
     * the edge to the pack left out, the entry would name a pack its declarer does not build on. {@code hub} depends on
     * {@code base} and the pre-2.0 {@code docs}, holds {@code directive:X_ONE} and replaces docs's copy; registering
     * {@code base} is accepted, naming {@code docs}.
     */
    @Test
    void anOverridesEntryNamingAnAbsentPreSchemaTwoPackIsExcused() throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        stored(
                "hub",
                "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: 1.0.0\nname: hub\n" + "depends_on:\n"
                        + "  - pack_id: " + DOCS + "\n    range: \">=1.0\"\n  - pack_id: " + BASE
                        + "\n    range: \">=1.0\"\n" + "overrides:\n  - artifact: directive:X_ONE\n    replaces: "
                        + DOCS
                        + "\n    version: 1.0.0\n");
        write(
                packs.resolve("hub/directives/X_ONE.directive.yaml"),
                "schema_version: \"1.0\"\nid: X_ONE\ntitle: Hub\nintent: Intent of X_ONE\nenforcement: required\n");

        RegistrationOutcome base = register("base", release("base", BASE, "1.1.0", ""));

        assertThat(base.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(base.notices().packsAwaitingUpgrade()).containsExactly("docs");
    }

    /**
     * The exception is keyed on dependency (review C1): a pack that does not build on a pre-2.0 pack keeps every entry
     * and reference naming it, so its fault is not excused. {@code hub} depends on {@code base} alone and either
     * replaces {@code docs}'s copy of {@code directive:X_ONE} or writes an edge to {@code docs::directive:Y_ONE}; both
     * name a pack hub does not build on. Registering {@code base}, which joins hub's closure, is refused with the code
     * the compose gives with no {@code docs} stored at all, so a stored pre-2.0 {@code docs} changes nothing.
     */
    @ParameterizedTest(name = "{0}, docs stored: {1}")
    @CsvSource({"entry, true", "entry, false", "edge, true", "edge, false"})
    void aStoredPackNamingAPreSchemaTwoPackItDoesNotBuildOnStillRefuses(String naming, boolean docsStored)
            throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        if (docsStored) {
            stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        }
        namingDocs(packs.resolve("hub"), "1.0.0", naming);

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.1.0", "")));

        assertThat(refused)
                .as("docs's absence does not cause hub's fault, so it is not excused")
                .isNotNull();
        assertThat(refused.code()).isEqualTo(codeNaming(naming));
    }

    /**
     * The written pack keeps everything it declares (review C1): it builds on no pre-2.0 pack, so no fault of its own
     * is caused by one. Registering {@code hub}, which depends on the 2.0 {@code base} alone and names the pre-2.0
     * {@code docs} in an {@code overrides} entry or an edge, is refused as it is with no {@code docs} stored.
     */
    @ParameterizedTest(name = "{0}, docs stored: {1}")
    @CsvSource({"entry, true", "entry, false", "edge, true", "edge, false"})
    void aWrittenPackNamingAPreSchemaTwoPackItDoesNotBuildOnIsRefused(String naming, boolean docsStored)
            throws IOException {
        stored("base", "schema_version: \"2.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        if (docsStored) {
            stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        }
        Path hub = uploads.resolve("hub-" + naming);
        namingDocs(hub, "1.0.0", naming);

        CharterRefusal refused = catchThrowableOfType(CharterRefusal.class, () -> register("hub", hub));

        assertThat(refused).as("hub names a pack it does not build on").isNotNull();
        assertThat(refused.code()).isEqualTo(codeNaming(naming));
    }

    /**
     * A pre-2.0 pack's own {@code depends_on} is never read, so what lies beyond it is unknowable (review F1): a pack
     * that reaches a pre-2.0 pack may build on every pre-2.0 pack. {@code hub} depends on {@code base} and the pre-2.0
     * {@code docs}, which depends on the pre-2.0 {@code extra}; hub names {@code extra} in an entry or an edge.
     * Registering {@code base} is accepted, naming both pre-2.0 packs.
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource({"entry", "edge"})
    void aPackReachingAPreSchemaTwoPackThroughAnotherIsExcused(String naming) throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n" + dependsOn(EXTRA));
        stored("extra", "pack_id: " + EXTRA + "\npack_version: 1.0.0\nname: extra\n");
        naming(packs.resolve("hub"), naming, EXTRA, "extra", dependsOn(BASE, DOCS));

        RegistrationOutcome base = register("base", release("base", BASE, "1.1.0", ""));

        assertThat(base.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(base.notices().packsAwaitingUpgrade()).containsExactly("docs", "extra");
    }

    /**
     * A pre-2.0 pack reached through a readable 2.0 pack is built on too: {@code hub} depends on {@code base} and the
     * 2.0 {@code lib}, which depends on the pre-2.0 {@code docs}; hub names {@code docs} in an entry or an edge.
     * Registering {@code base} is accepted, naming {@code docs}.
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource({"entry", "edge"})
    void aPackReachingAPreSchemaTwoPackThroughAReadablePackIsExcused(String naming) throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        stored(
                "lib",
                "schema_version: \"2.0\"\npack_id: " + TEAM + "\npack_version: 1.0.0\nname: lib\n" + dependsOn(DOCS));
        naming(packs.resolve("hub"), naming, DOCS, "docs", dependsOn(BASE, TEAM));

        RegistrationOutcome base = register("base", release("base", BASE, "1.1.0", ""));

        assertThat(base.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(base.notices().packsAwaitingUpgrade()).containsExactly("docs");
    }

    /**
     * The excusing overlay is the impact check's only (design §14.4 addendum): once a write it excused is stored, a read
     * of the declarer's closure, which still holds the pre-2.0 pack, refuses {@code pack_unreadable} with the remedy
     * rather than serving the closure without it, and so does the offering, which composes every closure.
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource({"entry", "edge"})
    void aReadOfAClosureWhoseFaultAWriteExcusedStillRefusesAsUnreadable(String naming) throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        naming(packs.resolve("hub"), naming, DOCS, "docs", dependsOn(BASE, DOCS));

        assertThat(register("base", release("base", BASE, "1.1.0", "")).outcome())
                .isEqualTo(Outcome.REPLACED);

        CharterRefusal closure = catchThrowableOfType(
                CharterRefusal.class, () -> offerings().composedWithFacts(List.of(new PackIdentifier("hub"))));
        assertThat(closure.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(closure.getMessage()).contains("pack.yaml of docs declares schema_version none");
        CharterRefusal offering =
                catchThrowableOfType(CharterRefusal.class, () -> offerings().offering());
        assertThat(offering.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
    }

    /**
     * A closure that does not reach a pre-2.0 pack is served as usual while one is stored (design §14.4, 1: only the
     * closures that hold it are affected), and a write into it is judged with nothing excused.
     */
    @Test
    void aClosureThatReachesNoPreSchemaTwoPackIsServedBesideOne() throws IOException {
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        stored("lib", "schema_version: \"2.0\"\npack_id: " + TEAM + "\npack_version: 1.0.0\nname: lib\n");
        write(
                packs.resolve("lib/directives/X_ONE.directive.yaml"),
                "schema_version: \"1.0\"\nid: X_ONE\ntitle: Lib\nintent: Intent of X_ONE\nenforcement: required\n");
        stored(
                "hub",
                "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: 1.0.0\nname: hub\n" + dependsOn(TEAM));

        assertThat(offerings()
                        .composedWithFacts(List.of(new PackIdentifier("hub")))
                        .packs())
                .extracting(pack -> pack.configured().id().value())
                .containsExactlyInAnyOrder("lib", "hub");
        assertThat(register("lib", release("lib", TEAM, "1.1.0", "")).outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(offerings()
                        .composedWithFacts(List.of(new PackIdentifier("hub")))
                        .packs())
                .extracting(pack -> pack.configured().id().value())
                .containsExactlyInAnyOrder("lib", "hub");
    }

    /**
     * Only a fault a pre-2.0 pack's absence may cause is excused (design §14.4 addendum): in a closure that also reaches
     * the pre-2.0 {@code docs}, a fault among readable packs still refuses the write. {@code lib} 1.1.0 adds
     * {@code directive:X_ONE}, which {@code hub} (depending on lib and docs) holds with no replacement entry ({@code
     * bare}), or which {@code peer}, unordered with lib, holds too ({@code contest}); or hub also builds on
     * {@code peer}, which forms a {@code depends_on} cycle with {@code ring} ({@code cycle}).
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource({"bare", "contest", "cycle"})
    void aFaultAmongReadablePacksInAClosureReachingAPreSchemaTwoPackStillRefuses(String fault) throws IOException {
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        stored("lib", "schema_version: \"2.0\"\npack_id: " + TEAM + "\npack_version: 1.0.0\nname: lib\n");
        String xOne =
                "schema_version: \"1.0\"\nid: X_ONE\ntitle: Own\nintent: Intent of X_ONE\nenforcement: required\n";
        if (fault.equals("cycle")) {
            stored(
                    "peer",
                    "schema_version: \"2.0\"\npack_id: " + EXTRA + "\npack_version: 1.0.0\nname: peer\n"
                            + dependsOn(RING));
            stored(
                    "ring",
                    "schema_version: \"2.0\"\npack_id: " + RING + "\npack_version: 1.0.0\nname: ring\n"
                            + dependsOn(EXTRA));
            stored(
                    "hub",
                    "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: 1.0.0\nname: hub\n"
                            + dependsOn(TEAM, EXTRA, DOCS));
        } else if (fault.equals("contest")) {
            stored("peer", "schema_version: \"2.0\"\npack_id: " + EXTRA + "\npack_version: 1.0.0\nname: peer\n");
            write(packs.resolve("peer/directives/X_ONE.directive.yaml"), xOne);
            stored(
                    "hub",
                    "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: 1.0.0\nname: hub\n"
                            + dependsOn(TEAM, EXTRA, DOCS));
        } else {
            stored(
                    "hub",
                    "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: 1.0.0\nname: hub\n"
                            + dependsOn(TEAM, DOCS));
            write(packs.resolve("hub/directives/X_ONE.directive.yaml"), xOne);
        }
        Path lib = release("lib", TEAM, "1.1.0", "");
        write(lib.resolve("directives/X_ONE.directive.yaml"), xOne);

        CharterRefusal refused = catchThrowableOfType(CharterRefusal.class, () -> register("lib", lib));

        assertThat(refused)
                .as("the fault is among readable packs, not caused by docs")
                .isNotNull();
        switch (fault) {
            case "bare" -> {
                assertThat(refused.code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT);
                assertThat(refused.getMessage()).contains("redefines the artifact `directive:X_ONE`");
            }
            case "contest" -> {
                assertThat(refused.code()).isEqualTo(RefusalCode.PACK_SIBLING_CONFLICT);
                assertThat(refused.getMessage()).contains("both hold");
            }
            default -> assertThat(refused.code()).isEqualTo(RefusalCode.PACK_DEPENDENCY_CYCLE);
        }
    }

    /**
     * Upgrading a pre-2.0 pack revalidates the closures built on it (design §14.4 addendum): what a dependent's write
     * left excused about {@code docs} is judged once docs's 2.0 release is registered, since docs is then the written
     * pack and nothing about it is left out. {@code hub} names {@code docs::directive:Y_ONE} in an edge, or replaces
     * docs's {@code X_ONE} in an entry; docs's 2.0 release holds neither, so its registration is refused, and hub's
     * closure is read as unreadable meanwhile.
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource({"entry", "edge"})
    void theUpgradedPacksRegistrationJudgesWhatItsDependentsDeclaredAboutIt(String naming) throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        naming(packs.resolve("hub"), naming, DOCS, "docs", dependsOn(BASE, DOCS));
        assertThat(register("base", release("base", BASE, "1.1.0", "")).outcome())
                .as("hub's entry or edge into docs is excused while docs predates 2.0")
                .isEqualTo(Outcome.REPLACED);

        CharterRefusal refused =
                catchThrowableOfType(CharterRefusal.class, () -> register("docs", release("docs", DOCS, "1.1.0", "")));

        assertThat(refused).as("docs 1.1.0 holds nothing hub names").isNotNull();
        assertThat(refused.code())
                .isEqualTo(
                        naming.equals("entry")
                                ? RefusalCode.PACK_SIBLING_CONFLICT
                                : RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING);
        assertThat(refused.getMessage())
                .contains(naming.equals("entry") ? "that pack holds no copy of the artifact" : "directive:Y_ONE");
        CharterRefusal read = catchThrowableOfType(
                CharterRefusal.class, () -> offerings().composedWithFacts(List.of(new PackIdentifier("hub"))));
        assertThat(read.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
    }

    /**
     * A dependent that reaches the upgraded pack only through another pre-2.0 pack is judged when the last pack between
     * them is upgraded, and is read as unreadable until then: {@code hub} depends on {@code base} and the pre-2.0
     * {@code extra}, which depends on the pre-2.0 {@code docs}, and names {@code docs} in an entry or an edge. Docs's
     * 2.0 release, which holds nothing hub names, is accepted, since no closure hub roots is seen to hold docs while
     * extra's {@code depends_on} cannot be read; extra's 2.0 release, which depends on docs, joins hub's closure, now
     * readable whole, and is refused for what hub names.
     */
    @ParameterizedTest(name = "{0}")
    @CsvSource({"entry", "edge"})
    void aDependentReachingTheUpgradedPackThroughAnotherIsJudgedWhenTheLastIsUpgraded(String naming)
            throws IOException {
        stored("base", "schema_version: \"1.0\"\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        stored("docs", "pack_id: " + DOCS + "\npack_version: 1.0.0\nname: docs\n");
        stored("extra", "pack_id: " + EXTRA + "\npack_version: 1.0.0\nname: extra\n" + dependsOn(DOCS));
        naming(packs.resolve("hub"), naming, DOCS, "docs", dependsOn(BASE, EXTRA));
        assertThat(register("base", release("base", BASE, "1.1.0", "")).outcome())
                .isEqualTo(Outcome.REPLACED);

        RegistrationOutcome docs = register("docs", release("docs", DOCS, "1.1.0", ""));

        assertThat(docs.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(docs.notices().packsAwaitingUpgrade()).containsExactly("extra");
        CharterRefusal read = catchThrowableOfType(
                CharterRefusal.class, () -> offerings().composedWithFacts(List.of(new PackIdentifier("hub"))));
        assertThat(read.code()).isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(read.getMessage()).contains("pack.yaml of extra declares schema_version none");
        CharterRefusal extra = catchThrowableOfType(
                CharterRefusal.class, () -> register("extra", release("extra", EXTRA, "1.1.0", dependsOn(DOCS))));
        assertThat(extra)
                .as("hub's closure is readable whole once extra is registered")
                .isNotNull();
        assertThat(extra.code())
                .isEqualTo(
                        naming.equals("entry")
                                ? RefusalCode.PACK_SIBLING_CONFLICT
                                : RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING);
    }

    /**
     * {@code hub} (2.0) at {@code directory} with the given {@code depends_on}: holds {@code directive:X_ONE} and
     * {@code directive:D_ONE}, and names the pack {@code target} (named {@code targetName}) either in an entry replacing
     * its {@code X_ONE} ({@code entry}) or in an edge {@code D_ONE -> <targetName>::directive:Y_ONE} ({@code edge}).
     */
    private static void naming(Path directory, String naming, String target, String targetName, String dependsOn)
            throws IOException {
        String entry = naming.equals("entry")
                ? "overrides:\n  - artifact: directive:X_ONE\n    replaces: " + target + "\n    version: 1.0.0\n"
                : "";
        write(
                directory.resolve("pack.yaml"),
                "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: 1.0.0\nname: hub\n" + dependsOn + entry);
        write(
                directory.resolve("directives/X_ONE.directive.yaml"),
                "schema_version: \"1.0\"\nid: X_ONE\ntitle: Hub\nintent: Intent of X_ONE\nenforcement: required\n");
        write(
                directory.resolve("directives/D_ONE.directive.yaml"),
                "schema_version: \"1.0\"\nid: D_ONE\ntitle: Own\nintent: Intent of D_ONE\nenforcement: required\n");
        if (naming.equals("edge")) {
            write(
                    directory.resolve("refs.graph.yaml"),
                    "schema_version: '1.0'\ngenerated_at: STATIC\nnodes: []\nedges:\n- source: directive:D_ONE\n"
                            + "  target: " + targetName + "::directive:Y_ONE\n  relation: requires\n");
        }
    }

    /** The code the compose refuses a pack with that names {@code docs} without building on it, by how it names it. */
    private static RefusalCode codeNaming(String naming) {
        return naming.equals("entry") ? RefusalCode.PACK_SIBLING_CONFLICT : RefusalCode.PACK_REFERENCE_PACK_MISSING;
    }

    /**
     * {@code hub} (2.0) at {@code directory}: depends on {@code base} alone, holds {@code directive:X_ONE} and
     * {@code directive:D_ONE}, and names {@code docs} either in an entry replacing its {@code X_ONE} ({@code entry}) or
     * in an edge {@code D_ONE -> docs::directive:Y_ONE} ({@code edge}).
     */
    private static void namingDocs(Path directory, String version, String naming) throws IOException {
        String entry = naming.equals("entry")
                ? "overrides:\n  - artifact: directive:X_ONE\n    replaces: " + DOCS + "\n    version: 1.0.0\n"
                : "";
        write(
                directory.resolve("pack.yaml"),
                "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: " + version + "\nname: hub\n"
                        + dependsOn(BASE) + entry);
        write(
                directory.resolve("directives/X_ONE.directive.yaml"),
                "schema_version: \"1.0\"\nid: X_ONE\ntitle: Hub\nintent: Intent of X_ONE\nenforcement: required\n");
        write(
                directory.resolve("directives/D_ONE.directive.yaml"),
                "schema_version: \"1.0\"\nid: D_ONE\ntitle: Own\nintent: Intent of D_ONE\nenforcement: required\n");
        if (naming.equals("edge")) {
            write(directory.resolve("refs.graph.yaml"), """
                    schema_version: '1.0'
                    generated_at: STATIC
                    nodes: []
                    edges:
                    - source: directive:D_ONE
                      target: docs::directive:Y_ONE
                      relation: requires
                    """);
        }
    }

    /** {@code hub} (2.0): depends on {@code base} and on {@code target}, and writes one edge to {@code reference}. */
    private void hub(String target, String reference) throws IOException {
        stored(
                "hub",
                "schema_version: \"2.0\"\npack_id: " + HUB + "\npack_version: 1.0.0\nname: hub\ndepends_on:\n"
                        + "  - pack_id: " + target + "\n    range: \">=1.0\"\n  - pack_id: " + BASE
                        + "\n    range: \">=1.0\"\n");
        write(
                packs.resolve("hub/directives/D_ONE.directive.yaml"),
                "schema_version: \"1.0\"\nid: D_ONE\ntitle: Own\nintent: Intent of D_ONE\nenforcement: required\n");
        write(
                packs.resolve("hub/refs.graph.yaml"),
                "schema_version: '1.0'\ngenerated_at: STATIC\nnodes: []\nedges:\n- source: directive:D_ONE\n  target: "
                        + reference + "\n  relation: requires\n");
    }

    /** Links {@code hub}'s mission type {@code flow} to its step {@code work}. */
    private void linkFlowStep() throws IOException {
        write(packs.resolve("hub/mission_type.graph.yaml"), """
                schema_version: '1.0'
                generated_at: STATIC
                nodes:
                - {urn: 'action:flow/work', kind: action, label: work}
                edges:
                - {source: 'mission_type:flow', target: 'action:flow/work', relation: requires}
                """);
    }

    /**
     * A pack in a read-only location (ADR-0081) cannot be registered over: its read names the re-provisioning remedy,
     * and a registration is refused by the location check first, as before (#844), never by its identity.
     */
    @Test
    void aPackInAReadOnlyLocationIsReProvisionedAndTheLocationCheckRefusesFirst(@TempDir Path elsewhere)
            throws IOException {
        Path shared = Files.createDirectories(elsewhere.resolve("shared-packs"));
        write(shared.resolve("base/pack.yaml"), "schema_version: \"1.0\"\nname: base\n");
        Files.delete(packs);
        Files.createSymbolicLink(packs, shared);
        wire(packs);

        CharterRefusal read =
                catchThrowableOfType(CharterRefusal.class, () -> repository.find(new PackIdentifier("base")));
        CharterRefusal written =
                catchThrowableOfType(CharterRefusal.class, () -> register("base", release("base", BASE, "1.1.0", "")));

        assertThat(read.getMessage())
                .endsWith("The pack lies in a read-only location: re-provision the location with the pack's"
                        + " schema_version 2.0 release, outside the service.");
        assertThat(written.getMessage())
                .as("the location check, not the identity check (no raw pack_id), refuses first")
                .contains("read-only through the service")
                .doesNotContain("remove the pack");
    }

    /** An unquoted 2.0 in a read-only location cannot be quoted in place: its remedy is to re-provision the location. */
    @Test
    void anUnquotedTwoInAReadOnlyLocationIsReProvisioned(@TempDir Path elsewhere) throws IOException {
        Path shared = Files.createDirectories(elsewhere.resolve("shared-packs"));
        write(
                shared.resolve("base/pack.yaml"),
                "schema_version: 2.0\npack_id: " + BASE + "\npack_version: 1.0.0\nname: base\n");
        Files.delete(packs);
        Files.createSymbolicLink(packs, shared);
        wire(packs);

        CharterRefusal read =
                catchThrowableOfType(CharterRefusal.class, () -> repository.find(new PackIdentifier("base")));

        assertThat(read.getMessage())
                .isEqualTo("pack.yaml of base declares schema_version as the number 2.0; the schema reads the string"
                        + " \"2.0\": the pack lies in a read-only location: re-provision the location with the pack's"
                        + " descriptor declaring schema_version: \"2.0\", outside the service (ADR-0095).");
        assertThat(SchemaTwoUpgrade.isPreSchemaTwo(read)).isFalse();
    }

    // ---- the rig ------------------------------------------------------------------------------------------------

    private void wire(Path domain) {
        YamlSerializationStrategy strategy = new YamlSerializationStrategy();
        StorageRootLocations locations = new StorageRootLocations(domain);
        repository = new DomainRepositoryService(locations, strategy);
        ConsistentRead read = new ConsistentRead(new FileSystemPackSources(locations), PackWriteGeneration.shared());
        PackCommitStore commits = new PackCommitStore(locations, strategy);
        service = new PackRegistrationService(
                new FileSystemPackInspector(),
                new WholePackStore(strategy),
                commits,
                new CommitStorePackWriteStore(locations, strategy, commits),
                new StagedPackViewFactory(locations, strategy),
                new PackMutabilityPolicy(
                        new OfferingReadService(repository, repository, repository, read),
                        repository,
                        repository,
                        read),
                new InboundReferences(repository, repository, repository),
                new ClosureImpactCheck(new StagedPackViewFactory(locations, strategy), ActivationImpact.NONE));
    }

    private OfferingReadService offerings() {
        ConsistentRead read = new ConsistentRead(() -> "fixed");
        return new OfferingReadService(repository, repository, repository, read);
    }

    private void stored(String name, String packYaml) throws IOException {
        write(packs.resolve(name + "/pack.yaml"), packYaml);
    }

    private Path release(String name, String packId, String version, String extra) throws IOException {
        Path directory = uploads.resolve(name + "-" + version + "-" + packId);
        write(
                directory.resolve("pack.yaml"),
                "schema_version: \"2.0\"\npack_id: " + packId + "\npack_version: " + version + "\nname: " + name + "\n"
                        + extra);
        return directory;
    }

    private RegistrationOutcome register(String packId, Path release) {
        return service.register(packId, new StagedPack(release), Preconditions.none());
    }

    private static String dependsOn(String... packIds) {
        StringBuilder written = new StringBuilder("depends_on:\n");
        for (String packId : packIds) {
            written.append("  - pack_id: ").append(packId).append("\n    range: \">=1.0\"\n");
        }
        return written.toString();
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
