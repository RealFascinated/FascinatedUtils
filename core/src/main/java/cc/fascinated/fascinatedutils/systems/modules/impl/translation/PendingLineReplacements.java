package cc.fascinated.fascinatedutils.systems.modules.impl.translation;

import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

/**
 * Holds chat line replacements until the next client tick. A translation can finish before the chat call that showed the
 * original line has stored it, and a cached translation finishes immediately, so a replacement must never run inline.
 */
public class PendingLineReplacements {
    private final Queue<Runnable> pending = new ConcurrentLinkedQueue<>();

    /**
     * Queues a replacement to run on the next {@link #drain()} once the future has completed. Safe to call from any thread.
     *
     * @param future      the translation that is being waited for
     * @param replacement the work that swaps the chat line, given the completed value
     * @param <T>         the type of the completed value
     */
    public <T> void schedule(CompletableFuture<T> future, Consumer<T> replacement) {
        future.thenAccept((value) -> pending.add(() -> replacement.accept(value)));
    }

    /**
     * Runs every replacement queued so far. Called on the client thread once per tick, after the chat call that queued
     * them has returned.
     */
    public void drain() {
        for (Runnable replacement = pending.poll(); replacement != null; replacement = pending.poll()) {
            replacement.run();
        }
    }
}
