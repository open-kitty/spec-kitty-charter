package ai.speckitty.charter.packs.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/**
 * The two mixed-read cases that put readers and writers under load and judge how they fared ({@link MixedReadCases}). What
 * they measure follows the runner's speed, so they are tagged {@code timing} (operator ruling of 2026-12-29, #857): the
 * nightly timing run holds them, and no pull request does. {@link MixedReadConcurrencyTest} holds the same guarantee, one
 * complete version or {@code stale_input}, on every pull request.
 */
@Tag("timing")
class MixedReadTimingTest extends MixedReadCases {

    private static final int RUNS = 100;

    /** The most rounds of the cycling case; its writers commit twice, so it runs fewer than {@link #RUNS}. */
    private static final int CYCLE_RUNS = 40;

    /** The rounds of the cycling case that always run, whatever the runner's speed (#857): 480 reads against 80 versions. */
    private static final int MIN_CYCLE_ROUNDS = 10;

    /**
     * How long the cycling case keeps adding rounds past {@link #MIN_CYCLE_ROUNDS}, up to {@link #CYCLE_RUNS} (#857). As in
     * the fair-lock case, a round's time follows the runner's load, so the rounds are bounded by time, and a round that
     * does not end by {@link #ROUND_DEADLINE} fails the case by name.
     */
    private static final Duration CYCLE_BUDGET = Duration.ofSeconds(20);

    /**
     * The rounds of the fair-lock case that always run, whatever the runner's speed: the evidence the case rests on
     * (#593). Each round is an independent trial of 17 writes contending for the fair lock, and a write that starves does
     * so within its round, where the bound names it.
     */
    private static final int MIN_FAIR_ROUNDS = 20;

    /**
     * How long the fair-lock case keeps adding rounds past {@link #MIN_FAIR_ROUNDS}, up to {@link #RUNS} (#593). The
     * case's work is bounded by time, not by a round count, because a round is 17 whole-pack registrations whose time
     * follows the runner's load: on a CI runner beside other modules' tests, 100 rounds whose every write kept within
     * {@link #WAIT_BOUND} ran past the case's two-minute timeout, which then failed the build without naming a write.
     * A round with no breach ends within about {@link #WAIT_BOUND}, so {@code MIN_FAIR_ROUNDS} rounds and this budget
     * stay well inside the timeout, which only catches a hang.
     */
    private static final Duration FAIR_BUDGET = Duration.ofSeconds(60);

    /**
     * At least {@link #MIN_CYCLE_ROUNDS} rounds run, then more until {@link #CYCLE_BUDGET} is used or {@link #CYCLE_RUNS}
     * rounds ran (#857). The timeout only catches a hang; a round that stalls is named at its deadline.
     */
    @Test
    @Timeout(240)
    void everyReadSeesOneCompleteVersionOrStaleInputWhileEightWritersCycleThePack(@TempDir Path host) throws Exception {
        Rig rig = rig(host);
        rig.prime();
        midSwap = () -> pause(1);

        long started = System.nanoTime();
        int rounds = 0;
        while (rounds < CYCLE_RUNS
                && failures.isEmpty()
                && (rounds < MIN_CYCLE_ROUNDS || System.nanoTime() - started < CYCLE_BUDGET.toNanos())) {
            rig.runConcurrently(rounds);
            rounds++;
        }

        System.out.println("cycling case: " + rounds + " rounds in "
                + Duration.ofNanos(System.nanoTime() - started).toMillis() + " ms; " + overlapped.get()
                + " reads overlapped a swap, " + stale.get() + " of " + snapshots.get() + " ended stale");

        assertThat(failures).as("a mixed or unreadable answer").isEmpty();
        assertThat(overlapped.get())
                .as("reads were taken while the generation was odd, so the readers did overlap a swap")
                .isGreaterThan(0);
        assertThat(snapshots.get()).isEqualTo(rounds * READERS * READS_PER_READER);
        assertThat(versionsSeen.get()).as("the readers did get answers").isGreaterThan(0);
        assertThat(stale.get())
                .as("stale_input after the retries, of %d snapshots", snapshots.get())
                .isLessThanOrEqualTo(snapshots.get() / 10);
    }

    /**
     * No write starves under the fair lock (#593): each write of each round is held to {@link #WAIT_BOUND}, and a breach
     * names the write and the round. At least {@link #MIN_FAIR_ROUNDS} rounds run, then more until {@link #FAIR_BUDGET} is
     * used or {@link #RUNS} rounds ran, and the case stops at the first round with a breach. The timeout only catches a
     * hang; the bound is what judges starvation.
     */
    @Test
    @Timeout(120)
    void sixteenPutsAndOneReplaceAllCompleteUnderTheFairLock(@TempDir Path host) throws Exception {
        Rig rig = rig(host);
        rig.prime();

        long started = System.nanoTime();
        int rounds = 0;
        while (rounds < RUNS
                && failures.isEmpty()
                && (rounds < MIN_FAIR_ROUNDS || System.nanoTime() - started < FAIR_BUDGET.toNanos())) {
            rig.sixteenPutsAndAReplace(rounds, WAIT_BOUND);
            rounds++;
        }

        System.out.println("fair-lock case: " + rounds + " rounds in "
                + Duration.ofNanos(System.nanoTime() - started).toMillis() + " ms; the slowest write was "
                + slowestWrite.get() + " (bound " + WAIT_BOUND + ")");
        assertThat(failures).as("a write that starved or failed").isEmpty();
    }
}
