package ai.speckitty.charter.packs.infra.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.packs.application.PackRevision;
import ai.speckitty.charter.packs.application.PackRevisions;
import ai.speckitty.charter.packs.application.PackVersionHistory.Entry;
import ai.speckitty.charter.packs.application.RegistrationState;
import ai.speckitty.charter.packs.application.RegistrationState.State;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The registration state read over the version history file: the history is read first, the revision only when it holds
 * the version (NFR-002); no writable root keeps no history; an unreadable history refuses.
 */
class HistoryRegistrationsTest {

    private static final PackIdentifier PACK = new PackIdentifier("acme");
    private static final Instant T0 = Instant.parse("2026-12-21T10:00:00Z");

    @TempDir
    Path root;

    private final AtomicInteger revisionsRead = new AtomicInteger();

    private static PackRevision revision(String content) {
        return PackRevision.compute(List.of(content));
    }

    /** The revisions of a store whose pack {@code acme} has the given revision, counting the reads. */
    private PackRevisions storedAt(PackRevision current) {
        return pack -> {
            revisionsRead.incrementAndGet();
            return current;
        };
    }

    private Locations writableAt(Path writable) {
        return new Locations() {
            @Override
            public List<PackLocation> all() {
                return List.of();
            }

            @Override
            public Optional<Path> writeRoot() {
                return Optional.of(writable);
            }
        };
    }

    private void recorded(Entry... entries) {
        VersionHistoryStore store = new VersionHistoryStore(root);
        store.publish(PACK.value(), store.stage(PACK.value(), List.of(entries)));
    }

    @Test
    void aPackStoredAtTheRecordedRevisionIsRegistered() {
        recorded(new Entry("1.0.0", revision("v1").token(), T0));

        RegistrationState state =
                new HistoryRegistrations(writableAt(root), storedAt(revision("v1"))).registration(PACK, "1.0.0");

        assertThat(state).isEqualTo(RegistrationState.registeredNow(revision("v1")));
    }

    @Test
    void aPackWrittenSinceItsRegistrationIsModifiedAndNamesTheRegisteredRevision() {
        recorded(new Entry("1.0.0", revision("v1").token(), T0));

        RegistrationState state =
                new HistoryRegistrations(writableAt(root), storedAt(revision("edited"))).registration(PACK, "1.0.0");

        assertThat(state).isEqualTo(new RegistrationState(State.MODIFIED, Optional.of(revision("v1"))));
    }

    @Test
    void aVersionTheHistoryDoesNotHoldIsUnrecordedAndThePackIsNotRead() {
        recorded(new Entry("1.0.0", revision("v1").token(), T0));

        RegistrationState state =
                new HistoryRegistrations(writableAt(root), storedAt(revision("v2"))).registration(PACK, "2.0.0");

        assertThat(state).isEqualTo(RegistrationState.unrecorded());
        assertThat(revisionsRead)
                .as("no revision is computed for an unrecorded version")
                .hasValue(0);
    }

    @Test
    void aPackNeverRegisteredHasNoHistoryAndIsUnrecorded() {
        RegistrationState state =
                new HistoryRegistrations(writableAt(root), storedAt(revision("placed"))).registration(PACK, "1.0.0");

        assertThat(state).isEqualTo(RegistrationState.unrecorded());
        assertThat(revisionsRead).hasValue(0);
    }

    @Test
    void locationsWithNoWritableRootKeepNoHistorySoEveryPackIsUnrecorded() {
        Locations fixed = List::of;

        RegistrationState state = new HistoryRegistrations(fixed, storedAt(revision("v1"))).registration(PACK, "1.0.0");

        assertThat(state).isEqualTo(RegistrationState.unrecorded());
        assertThat(revisionsRead).hasValue(0);
    }

    @Test
    void aKnownRevisionIsJudgedWithoutReadingThePack() {
        recorded(new Entry("1.0.0", revision("v1").token(), T0));
        HistoryRegistrations registrations = new HistoryRegistrations(writableAt(root), storedAt(revision("other")));

        assertThat(registrations.registration(PACK, "1.0.0", revision("v1")))
                .isEqualTo(RegistrationState.registeredNow(revision("v1")));
        assertThat(revisionsRead).hasValue(0);
    }

    @Test
    void anUnreadableHistoryRefusesTheReadAsUnreadable() throws IOException {
        Path file = new VersionHistoryStore(root).fileOf(PACK.value());
        Files.createDirectories(file.getParent());
        Files.writeString(file, "not json");
        HistoryRegistrations registrations = new HistoryRegistrations(writableAt(root), storedAt(revision("v1")));

        assertThatThrownBy(() -> registrations.registration(PACK, "1.0.0"))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE));
    }

    @Test
    void aHistoryEntryWhoseRevisionIsNoDigestRefusesTheReadAsUnreadable() {
        recorded(new Entry("1.0.0", "hand-edited", T0));
        HistoryRegistrations registrations = new HistoryRegistrations(writableAt(root), storedAt(revision("v1")));

        assertThatThrownBy(() -> registrations.registration(PACK, "1.0.0"))
                .isInstanceOfSatisfying(
                        CharterRefusal.class,
                        refused -> assertThat(refused.code()).isEqualTo(RefusalCode.PACK_UNREADABLE));
    }
}
