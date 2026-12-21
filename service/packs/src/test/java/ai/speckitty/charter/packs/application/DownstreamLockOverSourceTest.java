package ai.speckitty.charter.packs.application;

import static ai.speckitty.charter.packs.application.PackRegistrationServiceTest.refusal;
import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.application.PackRegistrationService.Preconditions;
import ai.speckitty.charter.packs.application.PackRegistrationServiceTest.Packs;
import ai.speckitty.charter.packs.application.PackRegistrationServiceTest.Rig;
import ai.speckitty.charter.packs.domain.Directive;
import ai.speckitty.charter.packs.domain.DirectiveIdentifier;
import ai.speckitty.charter.packs.domain.Enforcement;
import ai.speckitty.charter.packs.infra.storage.CommitStorePackWriteStore;
import ai.speckitty.charter.packs.infra.storage.FileSystemPackSources;
import ai.speckitty.charter.packs.infra.storage.StagedPackViewFactory;
import ai.speckitty.charter.packs.infra.storage.YamlSerializationStrategy;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * A downstream lock over another pack's artifact does not freeze the source pack's copy (DC12 of Mission
 * built-in-pack-registers-ordinarily-01MACS5A, accepted by the Architect; ADR-0094). A pack may lock the artifacts of
 * the packs it builds on, as an enterprise pack enforces a foundation practice (A15, C22); that lock judges the packs
 * built on the locking pack. A write into the source pack is judged only by the policies of the packs the source builds
 * on (B8), so the lock never judges it, whatever level the source declares: the write is done, the source's copy
 * changes under the lock, and the impact check asks about every activation whose closure the source joins, the
 * downstream ones included, so the notices name them. The lock still refuses an override by the locking pack's
 * dependents.
 */
class DownstreamLockOverSourceTest {

    private static final String SOURCE_ID = PackRegistrationServiceTest.ulid('S');
    private static final String ENTERPRISE_ID = PackRegistrationServiceTest.ulid('T');
    private static final String TEAM_ID = PackRegistrationServiceTest.ulid('V');

    /** The source pack: it declares {@code pack_level: built-in}, as a foundation pack does, and locks nothing. */
    private static Packs source() {
        return Packs.of(SOURCE_ID, "source", "1.0.0", "built-in").directive("PRACTICE", "The practice");
    }

    /** The enterprise pack: built on the source, it locks the source's {@code PRACTICE}. */
    private static Packs enterprise() {
        return Packs.of(
                        ENTERPRISE_ID,
                        "enterprise",
                        "1.0.0",
                        "org",
                        "mutability_policy: policy.yaml\n" + dependsOn(SOURCE_ID))
                .file("policy.yaml", "schema_version: 1\nartifacts:\n  directive:PRACTICE: locked\n")
                .directive("ENTERPRISE_OWN", "Own");
    }

    /** The team pack: built on the enterprise pack. */
    private static Packs team() {
        return Packs.of(TEAM_ID, "team", "1.0.0", "project", dependsOn(ENTERPRISE_ID))
                .directive("TEAM_OWN", "Own");
    }

    private static String dependsOn(String packId) {
        return "depends_on:\n  - pack_id: " + packId + "\n    range: '>=1.0'\n";
    }

    private static Directive practice(String pack, String intent) {
        return Directive.builder()
                .id(new DirectiveIdentifier("PRACTICE"))
                .packId(new PackIdentifier(pack))
                .schemaVersion("1.0")
                .title("The practice")
                .intent(intent)
                .enforcement(Enforcement.REQUIRED)
                .build();
    }

    /** The deployment's directive write over the rig's packs, judged by the deployment's gate and the impact check. */
    private static DirectiveRegistrationService directives(Rig rig) {
        ConsistentRead read = new ConsistentRead(new FileSystemPackSources(rig.locations), rig.generation);
        PackMutabilityPolicy gate = new PackMutabilityPolicy(
                new OfferingReadService(rig.repository, rig.repository, rig.repository, read),
                rig.repository,
                rig.repository,
                read);
        CommitStorePackWriteStore store = new CommitStorePackWriteStore(
                rig.locations, new YamlSerializationStrategy(), rig.commits, rig.lock, rig.generation, rig.impact);
        return new DirectiveRegistrationService(rig.repository, store, gate);
    }

    @Test
    void aWriteIntoTheSourceIsDoneUnderADownstreamLockAndItsNoticesNameTheDownstreamActivation(@TempDir Path host) {
        Rig rig = new Rig(host);
        rig.register("source", rig.stage(source()), Preconditions.none());
        rig.register("enterprise", rig.stage(enterprise()), Preconditions.none());
        rig.register("team", rig.stage(team()), Preconditions.none());
        rig.activations.add(List.of("team"));
        rig.affected.add("a-1");
        rig.asked.clear();
        DirectiveRegistrationService directives = directives(rig);

        DirectiveRegistrationService.Registered written = directives.registerDirective(
                new PackIdentifier("source"), practice("source", "Changed in the source"), true, null);

        assertThat(written.created()).as("the source's own copy is replaced").isFalse();
        assertThat(rig.filesOf(rig.packs.resolve("source")).get("directives/PRACTICE.directive.yaml"))
                .as("the enterprise lock does not judge a write into the pack it builds on")
                .contains("Changed in the source");
        assertThat(rig.asked)
                .as("the impact check asked the activations slice once")
                .hasSize(1);
        ActivationImpact.ClosureChange downstream =
                rig.asked.getFirst().of(List.of("team")).orElseThrow();
        assertThat(downstream.after().holds(ArtifactKind.DIRECTIVE, "PRACTICE"))
                .as("the downstream activation's closure, rooted at the team pack, is judged with the source's write")
                .isTrue();
        assertThat(written.notices().activationsAffected())
                .as("the notices carry the activations the slice named, the downstream one included")
                .containsExactly("a-1");
    }

    /** The deployment's artifact removal over the rig's packs, judged by the deployment's gate and the impact check. */
    private static ArtifactRemovalService removals(Rig rig) {
        ConsistentRead read = new ConsistentRead(new FileSystemPackSources(rig.locations), rig.generation);
        PackMutabilityPolicy gate = new PackMutabilityPolicy(
                new OfferingReadService(rig.repository, rig.repository, rig.repository, read),
                rig.repository,
                rig.repository,
                read);
        CommitStorePackWriteStore store = new CommitStorePackWriteStore(
                rig.locations, new YamlSerializationStrategy(), rig.commits, rig.lock, rig.generation, rig.impact);
        return new ArtifactRemovalService(
                rig.repository,
                store,
                gate,
                new InboundReferences(rig.repository, rig.repository, rig.repository),
                new StagedPackViewFactory(rig.locations, new YamlSerializationStrategy()),
                rig.impact);
    }

    @Test
    void aDeletionOfTheLockedArtifactFromTheSourceIsDoneUnderADownstreamLockAndItsNoticesNameTheDownstreamActivation(
            @TempDir Path host) {
        Rig rig = new Rig(host);
        rig.register("source", rig.stage(source()), Preconditions.none());
        rig.register("enterprise", rig.stage(enterprise()), Preconditions.none());
        rig.register("team", rig.stage(team()), Preconditions.none());
        rig.activations.add(List.of("team"));
        rig.affected.add("a-1");
        rig.asked.clear();

        PackWriteStore.Committed removed =
                removals(rig).remove(new PackIdentifier("source"), "directive", "PRACTICE", "*");

        assertThat(rig.filesOf(rig.packs.resolve("source")))
                .as("the enterprise lock does not judge a deletion from the pack it builds on (B8)")
                .doesNotContainKey("directives/PRACTICE.directive.yaml");
        assertThat(rig.asked)
                .as("the impact check asked the activations slice once")
                .hasSize(1);
        ActivationImpact.ClosureChange downstream =
                rig.asked.getFirst().of(List.of("team")).orElseThrow();
        assertThat(downstream.after().holds(ArtifactKind.DIRECTIVE, "PRACTICE"))
                .as(
                        "the downstream activation's closure, rooted at the team pack, is judged without the locked artifact")
                .isFalse();
        assertThat(removed.notices().activationsAffected())
                .as("the notices carry the activations the slice named, the downstream one included")
                .containsExactly("a-1");
    }

    @Test
    void theLockStillRefusesAnOverrideByTheLockingPacksDependents(@TempDir Path host) {
        Rig rig = new Rig(host);
        rig.register("source", rig.stage(source()), Preconditions.none());
        rig.register("enterprise", rig.stage(enterprise()), Preconditions.none());
        rig.register("team", rig.stage(team()), Preconditions.none());
        DirectiveRegistrationService directives = directives(rig);
        directives.registerDirective(
                new PackIdentifier("source"), practice("source", "Changed in the source"), true, null);
        Map<String, String> before = rig.filesOf(rig.packs.resolve("team"));

        CharterRefusal refused = refusal(() -> directives.registerDirective(
                new PackIdentifier("team"), practice("team", "The team's own practice"), true, null));

        assertThat(refused.code()).isEqualTo(RefusalCode.GOVERNANCE_POLICY_VIOLATION);
        assertThat(refused.getMessage())
                .as("the refusal names the pack that set the lock")
                .contains(ENTERPRISE_ID);
        assertThat(rig.filesOf(rig.packs.resolve("team"))).as("nothing changed").isEqualTo(before);
    }
}
