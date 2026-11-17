package cc.fascinated.fascinatedutils.systems.turboparticles;

import cc.fascinated.fascinatedutils.client.Client;

import lombok.Getter;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Runs the particle engine tick on a background thread so it overlaps the rest of the client tick. The main thread
 * must call {@link #await()} before touching particle state (rendering, level changes, clearing).
 */
public class AsyncParticleTicker {
    private final ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "FascinatedUtils-ParticleTick");
        thread.setDaemon(true);
        return thread;
    });
    private Future<?> pending;

    /**
     * Duration of the most recent particle engine tick, on or off the worker thread.
     */
    @Getter
    private volatile long lastTickNanos;

    /**
     * Runs the tick body and records how long it took.
     *
     * @param tickTask the particle engine tick
     */
    public void timed(Runnable tickTask) {
        long start = System.nanoTime();
        try {
            tickTask.run();
        } finally {
            lastTickNanos = System.nanoTime() - start;
        }
    }

    /**
     * Waits for any in-flight tick, then starts the given tick on the worker thread.
     *
     * @param tickTask the particle engine tick
     */
    public void submit(Runnable tickTask) {
        await();
        pending = executor.submit(() -> {
            try {
                timed(tickTask);
            } catch (Throwable throwable) {
                // A race with the main thread must not crash the game; the dropped tick is recovered next tick.
                Client.LOG.warn("Async particle tick failed", throwable);
            }
        });
    }

    /**
     * Blocks until the in-flight tick, if any, has finished. Main thread only.
     */
    public void await() {
        Future<?> inFlight = pending;
        if (inFlight == null) {
            return;
        }
        pending = null;
        try {
            inFlight.get();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } catch (Exception ignored) {
            // The task body already logs its own failures.
        }
    }
}
