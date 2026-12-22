package ai.speckitty.charter.packs.application;

import static ai.speckitty.charter.packs.application.PackRegistrationServiceTest.refusalOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.application.PackRegistrationService.Outcome;
import ai.speckitty.charter.packs.application.PackRegistrationService.Preconditions;
import ai.speckitty.charter.packs.application.PackRegistrationServiceTest.Packs;
import ai.speckitty.charter.packs.application.PackRegistrationServiceTest.Rig;
import ai.speckitty.charter.packs.application.PackVersionHistory.Entry;
import ai.speckitty.charter.packs.domain.Guide;
import ai.speckitty.charter.packs.domain.Toolguide;
import ai.speckitty.charter.packs.domain.ToolguideIdentifier;
import ai.speckitty.charter.packs.infra.storage.HistoryRegistrations;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The version history of IC-16 (FR-026, B1): a pack name's registered {@code (pack_version, revision)} pairs. The judge
 * is a pure function of the history; the service tests run over the real filesystem adapters.
 */
@org.junit.jupiter.api.extension.ExtendWith(org.springframework.boot.test.system.OutputCaptureExtension.class)
class PackVersionHistoryTest {

    private static final String PACK = PackRegistrationServiceTest.ORG_PACK;
    private static final Instant T0 = Instant.parse("2026-11-07T10:00:00Z");

    private static PackRevision revision(String content) {
        return PackRevision.compute(List.of(content));
    }

    private static Entry entry(String version, String content) {
        return new Entry(version, revision(content).token(), T0);
    }

    // ---- the judge -------------------------------------------------------------------------------------------------

    @Test
    void aVersionSeenWithAnotherRevisionIsRefusedAndTheSameRevisionIsNot() {
        List<Entry> history = List.of(entry("1.0.0", "a"), entry("2.0.0", "b"));

        assertThat(refusalOf(() -> PackVersionHistory.requireNotReused("pack-x", history, "1.0.0", revision("c"))))
                .as("1.0.0 was registered with the content a, and this is c")
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
        assertThatCode(() -> PackVersionHistory.requireNotReused("pack-x", history, "1.0.0", revision("a")))
                .as("the control: the content that was registered then")
                .doesNotThrowAnyException();
        assertThatCode(() -> PackVersionHistory.requireNotReused("pack-x", history, "3.0.0", revision("c")))
                .as("the control: a version nobody registered")
                .doesNotThrowAnyException();
    }

    @Test
    void theRefusalNamesThePackAndTheVersion() {
        List<Entry> history = List.of(entry("1.0.0", "a"));

        assertThatThrownBy(() -> PackVersionHistory.requireNotReused("pack-x", history, "1.0.0", revision("c")))
                .hasMessageContaining("pack-x")
                .hasMessageContaining("1.0.0");
    }

    @Test
    void aVersionAndRevisionAlreadyRecordedAreNotRecordedAgain() {
        List<Entry> history = List.of(entry("1.0.0", "a"), entry("2.0.0", "b"));

        assertThat(PackVersionHistory.appended(
                        history, new Entry("1.0.0", revision("a").token(), T0.plusSeconds(60))))
                .as("a downgrade to the content registered before leaves the record as it was")
                .isEqualTo(history);
        assertThat(PackVersionHistory.appended(history, entry("3.0.0", "c")))
                .as("a new version goes last")
                .containsExactly(entry("1.0.0", "a"), entry("2.0.0", "b"), entry("3.0.0", "c"));
    }

    @Test
    void aStoredPairIsHealedInOnlyWhenTheHistoryKnowsNothingOfItsVersion() {
        List<Entry> history = List.of(entry("1.0.0", "a"));

        assertThat(PackVersionHistory.healed(history, entry("2.0.0", "b")))
                .as("a lost registration: the version is new to the history")
                .containsExactly(entry("1.0.0", "a"), entry("2.0.0", "b"));
        assertThat(PackVersionHistory.healed(history, entry("1.0.0", "moved")))
                .as("the version is known with another revision: a per-artifact write moved it, nothing was registered")
                .isSameAs(history);
        assertThat(PackVersionHistory.healed(history, entry("1.0.0", "a")))
                .as("the pair is held")
                .isSameAs(history);
    }

    @Test
    void theHistoryIsNotChangedByTheCall() {
        List<Entry> history = List.of(entry("1.0.0", "a"));

        PackVersionHistory.appended(history, entry("2.0.0", "b"));

        assertThat(history).containsExactly(entry("1.0.0", "a"));
    }

    // ---- the service ----------------------------------------------------------------------------------------------

    private static Packs pack(String version, String title) {
        return Packs.of(PACK, "pack-x", version, "org").directive("DIRECTIVE_001", title);
    }

    private static Path historyFile(Rig rig) {
        return rig.packs.resolve(".history").resolve("pack-x.json");
    }

    @Test
    void anOlderVersionIsRefusedEvenWithTheContentTheHistoryHoldsForIt(@TempDir Path host) {
        Rig rig = new Rig(host);
        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none());
        java.util.Map<String, String> before = rig.filesOf(rig.packs.resolve("pack-x"));

        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "Other")), Preconditions.none())))
                .as("1.0.0 is older than the stored 2.0.0, and was registered with other content")
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none())))
                .as("a replacement moves the version forward, even to content the history holds (ADR-0081 D2)")
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
        assertThat(rig.filesOf(rig.packs.resolve("pack-x")))
                .as("nothing changed")
                .isEqualTo(before);

        assertThat(rig.register("pack-x", rig.stage(pack("3.0.0", "Third")), Preconditions.none())
                        .outcome())
                .as("the control: a newer version")
                .isEqualTo(Outcome.REPLACED);
    }

    @Test
    void labelsThatArePep440EqualAreOneLabel() {
        List<Entry> history = List.of(entry("1.1", "a"));

        assertThat(refusalOf(() -> PackVersionHistory.requireNotReused("pack-x", history, "1.1.0", revision("b"))))
                .as("1.1 and 1.1.0 are one label")
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
        assertThat(refusalOf(
                        () -> PackVersionHistory.requireNotReused("pack-x", history, "1.1.0+local", revision("b"))))
                .as("a local segment does not make another label")
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
        assertThat(PackVersionHistory.appended(history, entry("1.1.0", "a")))
                .as("the pair is held already, under an equal label")
                .isSameAs(history);
        assertThat(PackVersionHistory.healed(history, entry("v1.1", "c")))
                .as("the history knows the label")
                .isSameAs(history);
        assertThatCode(() -> PackVersionHistory.requireNotReused("pack-x", history, "1.1.1", revision("b")))
                .as("the control: another version")
                .doesNotThrowAnyException();
    }

    @Test
    void theHistoryFileIsWrittenWithThePackAndAppendedToByEachReplace(@TempDir Path host) {
        Rig rig = new Rig(host);
        PackRegistrationService.RegistrationOutcome first =
                rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        assertThat(rig.commits.versionHistory("pack-x"))
                .extracting(Entry::packVersion, Entry::revision)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(
                        "1.0.0", first.revision().token()));
        assertThat(historyFile(rig)).isRegularFile();

        PackRegistrationService.RegistrationOutcome second =
                rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none());

        assertThat(rig.commits.versionHistory("pack-x"))
                .extracting(Entry::packVersion, Entry::revision)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(
                                "1.0.0", first.revision().token()),
                        org.assertj.core.groups.Tuple.tuple(
                                "2.0.0", second.revision().token()));
        assertThat(rig.commits.versionHistory("pack-x").getLast().registeredAt())
                .isAfterOrEqualTo(Instant.now().minusSeconds(60))
                .isBeforeOrEqualTo(Instant.now());
    }

    @Test
    void aResendOfTheSameContentAndARefusedRegistrationLeaveTheHistoryAsItWas(@TempDir Path host) throws IOException {
        Rig rig = new Rig(host);
        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        assertThat(historyFile(rig)).isRegularFile();
        String written = Files.readString(historyFile(rig));

        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        refusalOf(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "Other")), Preconditions.none()));

        assertThat(Files.readString(historyFile(rig))).isEqualTo(written);
    }

    @Test
    void theHistoryIsKeptWhenThePackIsDeletedAndTheNameStaysTaken(@TempDir Path host) throws IOException {
        Rig rig = new Rig(host);
        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        deleteTree(rig.packs.resolve("pack-x"));

        assertThat(historyFile(rig)).as("a delete never touches .history").isRegularFile();
        assertThat(rig.repository.configured())
                .as(".history is no pack")
                .noneMatch(configured -> configured.id().value().contains("history"));
        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "Other")), Preconditions.none())))
                .as("the deleted pack's version is still taken by its content")
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);

        assertThat(rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none())
                        .outcome())
                .as("the control: the same content creates the pack again")
                .isEqualTo(Outcome.CREATED);
    }

    @Test
    void aHistoryThatCannotBeReadRefusesTheRegistrationAndChangesNothing(@TempDir Path host) throws IOException {
        Rig rig = new Rig(host);
        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        assertThat(historyFile(rig)).isRegularFile();
        Files.writeString(historyFile(rig), "{ not json");
        java.util.Map<String, String> before = rig.filesOf(rig.packs.resolve("pack-x"));

        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none())))
                .isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(rig.filesOf(rig.packs.resolve("pack-x"))).isEqualTo(before);
    }

    @Test
    void aSameVersionUploadReadsTheHistoryFirstSoAnUnreadableHistoryRefusesItUnreadable(@TempDir Path host)
            throws IOException {
        Rig rig = new Rig(host);
        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        Files.writeString(historyFile(rig), "{ not json");
        java.util.Map<String, String> before = rig.filesOf(rig.packs.resolve("pack-x"));

        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "Other")), Preconditions.none())))
                .as("whether the upload restores the version is read from the history before the version order"
                        + " (ADR-0093, D7): pack_unreadable, not pack_version_conflict")
                .isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(rig.filesOf(rig.packs.resolve("pack-x"))).isEqualTo(before);
        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none())))
                .as("the stored content sent again is refused too: matching content does not establish the"
                        + " registration while the history cannot be read (Operator, 2026-12-22)")
                .isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(rig.filesOf(rig.packs.resolve("pack-x"))).isEqualTo(before);
        assertThat(historyFile(rig))
                .as("the unreadable history is kept as it is")
                .hasContent("{ not json");
    }

    // ---- a publish lost after the swap heals on the next registration (cycle 2, issue 2)
    // -----------------------------

    @Test
    void aVersionWhoseHistoryEntryWasLostAfterTheSwapIsStillTakenOnceTheNextRegistrationHasHealedIt(@TempDir Path host)
            throws IOException {
        Rig rig = new Rig(host);
        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        String afterFirst = Files.readString(historyFile(rig));
        rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none());
        Files.writeString(historyFile(rig), afterFirst); // the process died between the swap and the publish
        rig.register("pack-x", rig.stage(pack("3.0.0", "Third")), Preconditions.none());

        assertThat(rig.commits.versionHistory("pack-x"))
                .extracting(Entry::packVersion)
                .as("staging 3.0.0 put back the pair the stored 2.0.0 had, before its own")
                .containsExactly("1.0.0", "2.0.0", "3.0.0");
        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("2.0.0", "Other")), Preconditions.none())))
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);

        PackUninstallServiceTest.uninstall(rig, "pack-x");
        assertThat(rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none())
                        .outcome())
                .as("the control: after a removal, the content 2.0.0 had (ADR-0081 D9)")
                .isEqualTo(Outcome.CREATED);
    }

    @Test
    void aVersionStaysRestorableAfterAPerArtifactWriteMovedTheRevisionAndAnotherVersionWasRegistered(
            @TempDir Path host) {
        Rig rig = new Rig(host);
        PackIdentifier pack = new PackIdentifier("pack-x");
        PackRegistrationService.RegistrationOutcome first =
                rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        PackRevision moved =
                rig.writeStore.exclusively(pack, () -> rig.commits.commit(pack, null, toolguide(pack), null));
        assertThat(moved).as("the per-artifact PUT moved the revision of 1.0.0").isNotEqualTo(first.revision());
        rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none());

        assertThat(rig.commits.versionHistory("pack-x"))
                .extracting(Entry::packVersion, Entry::revision)
                .as("1.0.0 keeps the revision it was registered with: the moved one is no registration of it")
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(
                                "1.0.0", first.revision().token()),
                        org.assertj.core.groups.Tuple.tuple(
                                "2.0.0", rig.writeStore.currentRevision(pack).token()));
        PackUninstallServiceTest.uninstall(rig, "pack-x");
        assertThat(rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none())
                        .outcome())
                .as("after a removal, the content 1.0.0 was registered with is accepted again (ADR-0081 D9)")
                .isEqualTo(Outcome.CREATED);
        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "Other")), Preconditions.none())))
                .as("the control: other content under 1.0.0 is still refused")
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
    }

    // ---- the restore (ADR-0093) and the canonical heal
    // ---------------------------------------------------------------

    private static RegistrationState stateOf(Rig rig, String version) {
        return new HistoryRegistrations(rig.locations, rig.writeStore)
                .registration(new PackIdentifier("pack-x"), version);
    }

    private static Optional<PackRegistrationService.Replaced> replaced(
            String version, PackRevision revision, RegistrationState.State state) {
        return Optional.of(new PackRegistrationService.Replaced(version, revision, state));
    }

    @Test
    void theRegisteredContentRestoresTheStoredVersionAfterAPerArtifactWriteWithoutARemoval(@TempDir Path host) {
        Rig rig = new Rig(host);
        PackIdentifier pack = new PackIdentifier("pack-x");
        PackRegistrationService.RegistrationOutcome first =
                rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        PackRevision modified =
                rig.writeStore.exclusively(pack, () -> rig.commits.commit(pack, null, toolguide(pack), null));
        assertThat(stateOf(rig, "1.0.0").state()).isEqualTo(RegistrationState.State.MODIFIED);
        List<Entry> recorded = rig.commits.versionHistory("pack-x");

        assertThatThrownBy(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "Other")), Preconditions.none()))
                .as("other content at the stored version is still refused, and told what it may send")
                .isInstanceOfSatisfying(ai.speckitty.charter.kernel.domain.CharterRefusal.class, refusal -> {
                    assertThat(refusal.code()).isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
                    assertThat(refusal.getMessage()).endsWith("or the content it was registered with.");
                });
        PackRegistrationService.RegistrationOutcome restored =
                rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());

        assertThat(restored.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(restored.replaced())
                .as("the restore reports that it replaced a modified pack, and the revision whose changes it discarded")
                .isEqualTo(replaced("1.0.0", modified, RegistrationState.State.MODIFIED));
        assertThat(restored.revision()).isEqualTo(first.revision());
        assertThat(rig.writeStore.currentRevision(pack)).isEqualTo(first.revision());
        assertThat(stateOf(rig, "1.0.0").state()).isEqualTo(RegistrationState.State.REGISTERED);
        assertThat(rig.commits.versionHistory("pack-x"))
                .as("a restore records nothing new")
                .isEqualTo(recorded);
    }

    @Test
    void aRestoreKeepsThePreconditionsAndTheDryRun(@TempDir Path host) {
        Rig rig = new Rig(host);
        PackIdentifier pack = new PackIdentifier("pack-x");
        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        PackRevision moved =
                rig.writeStore.exclusively(pack, () -> rig.commits.commit(pack, null, toolguide(pack), null));

        assertThatThrownBy(() -> rig.register(
                        "pack-x",
                        rig.stage(pack("1.0.0", "First")),
                        Preconditions.ifMatch("\"sha256:" + "0".repeat(64) + "\"")))
                .as("a restore is a replacement: its If-Match is checked")
                .isInstanceOf(ai.speckitty.charter.kernel.transport.PreconditionException.class);
        PackRegistrationService.RegistrationOutcome judged = rig.service.register(
                "pack-x",
                rig.stage(pack("1.0.0", "First")),
                Preconditions.none(),
                () -> {},
                PackRegistrationService.Mode.DRY_RUN);

        assertThat(judged.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(judged.replaced())
                .as("a dry run reports what the restore would discard")
                .isEqualTo(replaced("1.0.0", moved, RegistrationState.State.MODIFIED));
        assertThat(rig.writeStore.currentRevision(pack))
                .as("a dry run writes nothing")
                .isEqualTo(moved);
    }

    @Test
    void anOlderVersionsRegisteredContentIsNoRestore(@TempDir Path host) {
        Rig rig = new Rig(host);
        PackIdentifier pack = new PackIdentifier("pack-x");
        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none());
        rig.writeStore.exclusively(pack, () -> rig.commits.commit(pack, null, toolguide(pack), null));

        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none())))
                .as("only the stored version is restored; 1.0.0 would be a downgrade (ADR-0081 D2)")
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
        assertThat(rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none())
                        .outcome())
                .as("the control: the stored version's registered content")
                .isEqualTo(Outcome.REPLACED);
    }

    @Test
    void aPlacedPackIsUnrecordedUntilItsFirstWriteAndUploadingItsFilesThenRestoresIt(@TempDir Path host)
            throws IOException {
        Rig rig = new Rig(host);
        PackIdentifier pack = new PackIdentifier("pack-x");
        rig.install("pack-x", pack("1.0.0", "First"));
        PackRevision placed = rig.writeStore.currentRevision(pack);
        assertThat(stateOf(rig, "1.0.0").state()).isEqualTo(RegistrationState.State.UNRECORDED);
        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none())))
                .as("an unrecorded version is not restored: the placed files hold no manifest, so the upload differs")
                .isEqualTo(RefusalCode.PACK_VERSION_CONFLICT);
        assertThat(rig.commits.versionHistory("pack-x"))
                .as("a refused registration records nothing")
                .isEmpty();

        PackRevision written =
                rig.writeStore.exclusively(pack, () -> rig.commits.commit(pack, null, toolguide(pack), null));

        RegistrationState afterWrite = stateOf(rig, "1.0.0");
        assertThat(afterWrite.state()).isEqualTo(RegistrationState.State.MODIFIED);
        assertThat(afterWrite.registered())
                .as("the baseline is canonical: the files as a registration would store them, not as placed")
                .get()
                .isNotEqualTo(placed);
        PackRegistrationService.RegistrationOutcome restored =
                rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());

        assertThat(restored.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(restored.replaced()).isEqualTo(replaced("1.0.0", written, RegistrationState.State.MODIFIED));
        assertThat(Optional.of(restored.revision()))
                .as("the healed revision is the revision a registration of the same files has")
                .isEqualTo(afterWrite.registered());
        assertThat(stateOf(rig, "1.0.0").state()).isEqualTo(RegistrationState.State.REGISTERED);
    }

    @Test
    void aReplaceOfARegisteredPackReportsRegisteredAtTheRevisionItReplaced(@TempDir Path host) {
        Rig rig = new Rig(host);
        PackRegistrationService.RegistrationOutcome first =
                rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());

        PackRegistrationService.RegistrationOutcome second =
                rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none());

        assertThat(first.replaced()).as("a create replaced nothing").isEmpty();
        assertThat(second.outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(second.replaced())
                .isEqualTo(replaced("1.0.0", first.revision(), RegistrationState.State.REGISTERED));
        assertThat(rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none())
                        .replaced())
                .as("an unchanged registration replaced nothing")
                .isEmpty();
    }

    @Test
    void aReplaceOfAPackPlacedAsFilesReportsUnrecordedAtTheRevisionItReplaced(@TempDir Path host) {
        Rig rig = new Rig(host);
        PackIdentifier pack = new PackIdentifier("pack-x");
        rig.install("pack-x", pack("1.0.0", "First"));
        PackRevision placed = rig.writeStore.currentRevision(pack);

        PackRegistrationService.RegistrationOutcome judged = rig.service.register(
                "pack-x",
                rig.stage(pack("2.0.0", "Second")),
                Preconditions.none(),
                () -> {},
                PackRegistrationService.Mode.DRY_RUN);
        PackRegistrationService.RegistrationOutcome second =
                rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none());

        assertThat(judged.replaced()).isEqualTo(replaced("1.0.0", placed, RegistrationState.State.UNRECORDED));
        assertThat(second.replaced()).isEqualTo(replaced("1.0.0", placed, RegistrationState.State.UNRECORDED));
    }

    @Test
    void aHistoryEntryWhoseRevisionIsNoDigestRefusesAReplaceUnreadableAndChangesNothing(@TempDir Path host)
            throws IOException {
        Rig rig = new Rig(host);
        PackRegistrationService.RegistrationOutcome first =
                rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        Files.writeString(
                historyFile(rig),
                Files.readString(historyFile(rig)).replace(first.revision().token(), "hand-edited"));
        java.util.Map<String, String> before = rig.filesOf(rig.packs.resolve("pack-x"));

        assertThat(refusalOf(() -> rig.register("pack-x", rig.stage(pack("2.0.0", "Second")), Preconditions.none())))
                .as("the state of the pack the replace would discard cannot be judged, as the pack read cannot")
                .isEqualTo(RefusalCode.PACK_UNREADABLE);
        assertThat(rig.filesOf(rig.packs.resolve("pack-x"))).isEqualTo(before);
    }

    private static Toolguide toolguide(PackIdentifier pack) {
        return Toolguide.builder()
                .id(new ToolguideIdentifier("fd"))
                .packId(pack)
                .schemaVersion("1.0")
                .tool("ripgrep")
                .title("Use ripgrep")
                .guide(Guide.of("How to use the tool."))
                .summary("How to search.")
                .build();
    }

    @Test
    void aPublishThatFailsAfterTheSwapIsAWarningAndTheRegistrationIsStillReplaced(
            @TempDir Path host, org.springframework.boot.test.system.CapturedOutput output) throws IOException {
        Rig rig = new Rig(host);
        rig.register("pack-x", rig.stage(pack("1.0.0", "First")), Preconditions.none());
        rig.midSwap = () -> deleteStagedHistory(rig);

        PackRegistrationService.RegistrationOutcome[] answered = new PackRegistrationService.RegistrationOutcome[1];
        StagedPack second = rig.stage(pack("2.0.0", "Second"));

        assertThatCode(() -> answered[0] = rig.register("pack-x", second, Preconditions.none()))
                .as("the pack was replaced, so the client is not told it failed")
                .doesNotThrowAnyException();
        assertThat(answered[0].outcome()).isEqualTo(Outcome.REPLACED);
        assertThat(rig.filesOf(rig.packs.resolve("pack-x")).get("pack.yaml")).contains("pack_version: 2.0.0");
        assertThat(output.getAll()).contains("WARN").contains("pack-x").contains("history");
        assertThat(rig.commits.versionHistory("pack-x"))
                .extracting(Entry::packVersion)
                .as("the lost entry is not there; the next registration puts it back")
                .containsExactly("1.0.0");
    }

    private static void deleteStagedHistory(Rig rig) {
        try (Stream<Path> files = Files.list(rig.packs.resolve(".history"))) {
            for (Path file : files.filter(path -> path.getFileName().toString().contains(".tmp-"))
                    .toList()) {
                Files.delete(file);
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private static void deleteTree(Path directory) {
        try (Stream<Path> walk = Files.walk(directory)) {
            for (Path path : walk.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(path);
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}
