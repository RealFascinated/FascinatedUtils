package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Gathers requests that arrive close together into batches, so each batch can go to the translation server as one request.
 * Requests with the same key share an open batch, which is sent once {@link #WINDOW} has passed since its first request arrived.
 * A request that would take the open batch past {@link #MAXIMUM_ITEMS} or {@link #MAXIMUM_CHARACTERS} first sends that batch,
 * and then opens the next one.
 *
 * @param <K> the key that decides which requests may share a batch
 * @param <T> the request held in a batch
 */
public class TranslationBatcher<K, T> {
    /**
     * How long a batch stays open for more requests after its first request arrives.
     */
    public static final Duration WINDOW = Duration.ofMillis(50);
    /**
     * The most requests one batch holds.
     */
    public static final int MAXIMUM_ITEMS = 20;
    /**
     * The most characters one batch holds, counting each request's text as it is sent. A single request longer than this is
     * still sent, alone in its own batch.
     */
    public static final int MAXIMUM_CHARACTERS = 5000;

    private final BiConsumer<Duration, Runnable> scheduler;
    private final BiConsumer<K, List<T>> sender;
    private final Map<K, OpenBatch<T>> openBatches = new HashMap<>();

    /**
     * Creates a batcher that holds no requests yet.
     *
     * @param scheduler runs a task after a delay, used to send a batch once its window is over
     * @param sender    sends the requests of one batch, which share a key; it is called outside the batcher's lock
     */
    public TranslationBatcher(BiConsumer<Duration, Runnable> scheduler, BiConsumer<K, List<T>> sender) {
        this.scheduler = scheduler;
        this.sender = sender;
    }

    /**
     * Adds a request to the open batch for its key. The first request for a key opens a batch and schedules its send, and a
     * request that would overflow the open batch sends that batch first.
     *
     * @param key        the key that decides which batch the request joins
     * @param characters the characters the request adds to the batch
     * @param item       the request to batch
     */
    public void add(K key, int characters, T item) {
        List<T> overflowingItems = null;
        synchronized (this) {
            OpenBatch<T> batch = openBatches.get(key);
            if (batch != null && !batch.fits(characters)) {
                openBatches.remove(key);
                overflowingItems = batch.items;
                batch = null;
            }
            if (batch == null) {
                OpenBatch<T> newBatch = new OpenBatch<>();
                openBatches.put(key, newBatch);
                scheduler.accept(WINDOW, () -> flush(key, newBatch));
                batch = newBatch;
            }
            batch.add(item, characters);
        }
        if (overflowingItems != null) {
            sender.accept(key, overflowingItems);
        }
    }

    /**
     * The number of requests waiting in open batches, which tests use to wait until their requests have joined a batch.
     *
     * @return the number of requests waiting to be sent
     */
    int openItemCount() {
        synchronized (this) {
            return openBatches.values().stream().mapToInt((openBatch) -> openBatch.items.size()).sum();
        }
    }

    /**
     * Sends the batch for a key once its window is over, unless the batch was already sent because it overflowed.
     *
     * @param key   the key the batch was opened for
     * @param batch the batch the window was scheduled for
     */
    private void flush(K key, OpenBatch<T> batch) {
        synchronized (this) {
            if (!openBatches.remove(key, batch)) {
                return;
            }
        }
        sender.accept(key, batch.items);
    }

    /**
     * The requests collected for one key so far, and the characters they add up to.
     *
     * @param <I> the request held in the batch
     */
    private static final class OpenBatch<I> {
        private final List<I> items = new ArrayList<>();
        private int characters;

        /**
         * Checks whether a request can join this batch without passing either cap.
         *
         * @param addedCharacters the characters the request adds
         * @return true when the request fits
         */
        boolean fits(int addedCharacters) {
            return items.size() < MAXIMUM_ITEMS && characters + addedCharacters <= MAXIMUM_CHARACTERS;
        }

        /**
         * Adds a request to this batch.
         *
         * @param item            the request to add
         * @param addedCharacters the characters the request adds
         */
        void add(I item, int addedCharacters) {
            items.add(item);
            characters += addedCharacters;
        }
    }
}
