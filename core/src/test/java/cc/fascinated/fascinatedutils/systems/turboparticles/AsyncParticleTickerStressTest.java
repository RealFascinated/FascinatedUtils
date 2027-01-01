package cc.fascinated.fascinatedutils.systems.turboparticles;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

class AsyncParticleTickerStressTest {
    private static final int TICKS = 5_000;

    /**
     * After {@link AsyncParticleTicker#await()} returns, the writes of the finished tick must be visible on the caller
     * thread. The tick writes a plain field, so the check depends on the happens-before edge from the future.
     */
    @Test
    void awaitMakesEveryFinishedTickVisible() {
        AsyncParticleTicker ticker = new AsyncParticleTicker();
        long[] completedTicks = new long[1];
        for (int tick = 1; tick <= TICKS; tick++) {
            long expectedTick = tick;
            ticker.submit(() -> {
                for (int spin = 0; spin < expectedTick % 7; spin++) {
                    Thread.onSpinWait();
                }
                completedTicks[0] = expectedTick;
            });
            ticker.await();
            assertEquals(expectedTick, completedTicks[0], "tick " + tick + " not visible after await");
        }
    }

    /**
     * Calling await with nothing in flight must return at once, including on the first call before any submit.
     */
    @Test
    void awaitWithoutPendingTickReturnsImmediately() {
        AsyncParticleTicker ticker = new AsyncParticleTicker();
        assertTimeoutPreemptively(Duration.ofSeconds(1), () -> {
            ticker.await();
            ticker.await();
        });
    }

    /**
     * A tick that throws must not crash the caller on await, and the next tick still runs.
     */
    @Test
    void failedTickDoesNotBreakAwaitOrLaterTicks() {
        AsyncParticleTicker ticker = new AsyncParticleTicker();
        AtomicInteger completed = new AtomicInteger();
        ticker.submit(() -> {
            throw new IllegalStateException("simulated particle race");
        });
        assertDoesNotThrow(ticker::await);
        ticker.submit(completed::incrementAndGet);
        ticker.await();
        assertEquals(1, completed.get());
    }
}
