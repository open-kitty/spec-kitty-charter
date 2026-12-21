package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ai.speckitty.charter.packs.application.PackVersionHistory.Entry;
import ai.speckitty.charter.packs.application.RegistrationState.State;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * The registration state (ADR-0093 decision 1): derived from the history entry the stored {@code pack_version} names and
 * the stored revision, never stored.
 */
class RegistrationStateTest {

    private static final Instant T0 = Instant.parse("2026-12-21T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-21T11:00:00Z");

    private static PackRevision revision(String content) {
        return PackRevision.compute(List.of(content));
    }

    private static Entry entry(String version, String content, Instant at) {
        return new Entry(version, revision(content).token(), at);
    }

    @Test
    void aPackWhoseVersionTheHistoryDoesNotHoldIsUnrecordedWithNoRegisteredRevision() {
        List<Entry> history = List.of(entry("1.0.0", "a", T0));

        RegistrationState state =
                RegistrationState.of(revision("b"), PackVersionHistory.registeredFor(history, "2.0.0"));

        assertThat(state.state()).isEqualTo(State.UNRECORDED);
        assertThat(state.registered()).isEmpty();
    }

    @Test
    void aPackThatIsTheContentRecordedForItsVersionIsRegistered() {
        List<Entry> history = List.of(entry("1.0.0", "a", T0), entry("2.0.0", "b", T1));

        RegistrationState state =
                RegistrationState.of(revision("b"), PackVersionHistory.registeredFor(history, "2.0.0"));

        assertThat(state).isEqualTo(new RegistrationState(State.REGISTERED, Optional.of(revision("b"))));
    }

    @Test
    void aPackWhoseContentDiffersFromTheRecordedOneIsModifiedAndNamesTheRecordedRevision() {
        List<Entry> history = List.of(entry("1.0.0", "a", T0));

        RegistrationState state =
                RegistrationState.of(revision("edited"), PackVersionHistory.registeredFor(history, "1.0.0"));

        assertThat(state).isEqualTo(new RegistrationState(State.MODIFIED, Optional.of(revision("a"))));
    }

    @Test
    void theVersionIsMatchedByPep440EqualitySoOnePointZeroNamesTheEntryOfOnePointZeroPointZero() {
        List<Entry> history = List.of(entry("1.0", "a", T0));

        assertThat(PackVersionHistory.registeredFor(history, "1.0.0")).contains(history.getFirst());
        assertThat(RegistrationState.of(revision("a"), PackVersionHistory.registeredFor(history, "1.0.0"))
                        .state())
                .isEqualTo(State.REGISTERED);
        assertThat(PackVersionHistory.registeredFor(history, "1.0.1"))
                .as("the control: another version")
                .isEmpty();
    }

    @Test
    void whenTheHistoryHoldsTwoEntriesForOneLabelTheOldestIsTheRegisteredOne() {
        // A hand-edited or legacy file can hold two revisions under one label; the first registration names it (IC-16).
        Entry oldest = entry("1.0.0", "first", T0);
        Entry later = entry("1.0", "second", T1);
        List<Entry> history = List.of(oldest, later);

        assertThat(PackVersionHistory.registeredFor(history, "1.0.0")).contains(oldest);
        assertThat(RegistrationState.of(revision("second"), PackVersionHistory.registeredFor(history, "1.0.0")))
                .isEqualTo(new RegistrationState(State.MODIFIED, Optional.of(revision("first"))));
    }

    @Test
    void aCreatedOrReplacedPackIsRegisteredAtTheRevisionItStored() {
        assertThat(RegistrationState.registeredNow(revision("stored")))
                .isEqualTo(new RegistrationState(State.REGISTERED, Optional.of(revision("stored"))));
    }

    @Test
    void theRegisteredRevisionIsAbsentExactlyWhenTheStateIsUnrecorded() {
        assertThatThrownBy(() -> new RegistrationState(State.UNRECORDED, Optional.of(revision("a"))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RegistrationState(State.MODIFIED, Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RegistrationState(State.REGISTERED, Optional.empty()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void anEntryWhoseRevisionIsNoRevisionTokenIsRefused() {
        Optional<Entry> garbled = Optional.of(new Entry("1.0.0", "not-a-digest", T0));

        assertThatThrownBy(() -> RegistrationState.of(revision("a"), garbled))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void theStatesAnswerTheirWireTokens() {
        assertThat(List.of(State.values()))
                .extracting(State::token)
                .containsExactly("unrecorded", "registered", "modified");
    }
}
