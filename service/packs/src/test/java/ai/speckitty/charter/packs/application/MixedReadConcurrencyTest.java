package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/** The mixed-read cases whose order the test sets itself, so they hold on a runner of any speed ({@link MixedReadCases}). */
@Tag("stress")
class MixedReadConcurrencyTest extends MixedReadCases {

    private static final int RUNS = 100;

    /**
     * The bound bites, and says which write waited (#593): one round whose first swap is held past a short bound fails,
     * naming each write that waited behind it and the round, and no write is reported as anonymous.
     */
    @Test
    @Timeout(120)
    void aWriteHeldBehindASlowSwapIsNamedWithItsRound(@TempDir Path host) throws Exception {
        Rig rig = rig(host);
        rig.prime();
        AtomicBoolean held = new AtomicBoolean();
        midSwap = () -> {
            if (held.compareAndSet(false, true)) {
                pause(600);
            }
        };

        rig.sixteenPutsAndAReplace(0, Duration.ofMillis(300));

        assertThat(failures)
                .isNotEmpty()
                .allSatisfy(failure -> assertThat(failure)
                        .matches("write (P\\d+|R) waited \\d+\\.\\d s in round 0 \\(bound 0\\.3 s\\)"));
    }

    @Test
    @DisplayName("a wait within the bound passes; one past it is worded with the write, the seconds and the round")
    void theBoundIsWordedWithTheWriteAndTheRound() {
        assertThat(waitBreach("P3", 7, Duration.ofMillis(3_999), WAIT_BOUND)).isEmpty();
        assertThat(waitBreach("P7", 63, Duration.ofMillis(4_210), WAIT_BOUND))
                .contains("write P7 waited 4.2 s in round 63 (bound 4.0 s)");
    }

    @Test
    @Timeout(30)
    void aSnapshotStartedInsideASwapRetriesIntoAVersionOnceTheSwapEnds(@TempDir Path host) throws Exception {
        Rig rig = rig(host);
        rig.prime();

        for (int run = 0; run < RUNS; run++) {
            rig.snapshotInsideASwap(run);
        }

        assertThat(failures).as("a retry that did not end in a version").isEmpty();
        assertThat(overlapped.get())
                .as("every run started its read inside a swap")
                .isEqualTo(RUNS);
    }

    @Test
    @Timeout(30)
    void abaInsideOneReadIsStale(@TempDir Path host) throws Exception {
        Rig rig = rig(host);
        rig.prime();

        for (int run = 0; run < 20; run++) {
            rig.abaInsideOneRead(run);
        }

        assertThat(failures)
                .as("a read moved A-B-A that was answered, or failed otherwise")
                .isEmpty();
    }
}
