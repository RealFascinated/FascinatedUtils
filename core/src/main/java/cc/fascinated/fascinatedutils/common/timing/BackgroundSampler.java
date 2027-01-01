package cc.fascinated.fascinatedutils.common.timing;

import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * Reads a slow value on a background executor so the render thread never waits for it. A new reading is only requested
 * from {@link #latest()}, so nothing is sampled while nobody asks.
 */
public class BackgroundSampler<T> {

    private final Supplier<T> source;
    private final Executor executor;
    private final long intervalNanos;
    private final AtomicBoolean sampling = new AtomicBoolean();
    private volatile T latestValue;
    private boolean requested;
    private long requestedAtNanos;

    /**
     * Creates a sampler that has no value yet.
     *
     * @param source   reads the value; runs on the executor
     * @param executor runs the reads
     * @param interval the shortest time between two reads
     */
    public BackgroundSampler(Supplier<T> source, Executor executor, Duration interval) {
        this.source = source;
        this.executor = executor;
        this.intervalNanos = interval.toNanos();
    }

    /**
     * Returns the last value read without blocking, and requests a new reading when the last request is older than the
     * interval. Call from one thread only.
     *
     * @return the last value read, or {@code null} until the first reading finishes
     */
    public @Nullable T latest() {
        long now = System.nanoTime();
        if ((!requested || now - requestedAtNanos >= intervalNanos) && sampling.compareAndSet(false, true)) {
            requested = true;
            requestedAtNanos = now;
            executor.execute(() -> {
                try {
                    latestValue = source.get();
                } finally {
                    sampling.set(false);
                }
            });
        }
        return latestValue;
    }
}
