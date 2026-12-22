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

    private static String dependsOn(String packId) {
        return "depends_on:\n  - pack_id: " + packId + "\n    range: \">=1.0\"\n";
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }
}
