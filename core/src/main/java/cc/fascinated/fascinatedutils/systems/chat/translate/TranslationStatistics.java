package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Counts what the chat translator did during this session, for the F3 debug screen. Counters are updated from the chat
 * thread and HTTP client threads, so each one is atomic.
 */
public class TranslationStatistics {
    private final AtomicLong sentCount = new AtomicLong();
    private final AtomicLong skippedCount = new AtomicLong();
    private final AtomicLong cachedHitCount = new AtomicLong();
    private final AtomicLong failedCount = new AtomicLong();

    /**
     * Counts a message that was posted to the translation server.
     */
    public void recordSent() {
        sentCount.incrementAndGet();
    }

    /**
     * Counts a message that was left untranslated without a request, such as one already in the target language.
     */
    public void recordSkipped() {
        skippedCount.incrementAndGet();
    }

    /**
     * Counts a message whose result was answered from the cache instead of a request.
     */
    public void recordCachedHit() {
        cachedHitCount.incrementAndGet();
    }

    /**
     * Counts a request that failed or returned a reply that could not be used.
     */
    public void recordFailed() {
        failedCount.incrementAndGet();
    }

    /**
     * The messages posted to the translation server.
     *
     * @return the sent count
     */
    public long getSentCount() {
        return sentCount.get();
    }

    /**
     * The messages left untranslated without a request.
     *
     * @return the skipped count
     */
    public long getSkippedCount() {
        return skippedCount.get();
    }

    /**
     * The messages answered from the cache.
     *
     * @return the cached hit count
     */
    public long getCachedHitCount() {
        return cachedHitCount.get();
    }

    /**
     * The requests that failed or returned an unusable reply.
     *
     * @return the failed count
     */
    public long getFailedCount() {
        return failedCount.get();
    }
}
