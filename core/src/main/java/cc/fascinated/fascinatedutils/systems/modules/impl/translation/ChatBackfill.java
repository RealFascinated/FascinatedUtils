package cc.fascinated.fascinatedutils.systems.modules.impl.translation;

import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationResult;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Translates the chat lines that were shown before translation was turned on, newest first. At most {@link #MAXIMUM_IN_FLIGHT}
 * requests are outstanding at once, so backfill does not fill the shared request queue and live chat stays ahead of it. The
 * pace under the translation server's limit is set by that queue. A line whose request failed is sent again. Lines already
 * claimed by another path are skipped, so none is sent twice.
 */
public class ChatBackfill {
    /**
     * The number of requests that may be outstanding at once.
     */
    public static final int MAXIMUM_IN_FLIGHT = 4;

    private final PendingLineReplacements pendingReplacements;
    private final AtomicInteger inFlightCount = new AtomicInteger();
    private final Deque<RecentChatLine> queue = new ArrayDeque<>();
    /**
     * Lines whose request failed. They keep the claim this backfill made on them, so they are sent from here, not from the queue.
     */
    private final Deque<RecentChatLine> retryQueue = new ArrayDeque<>();
    /**
     * Bumped by every start and stop, so a reply to an earlier run is dropped instead of applied.
     */
    private int generation;
    private Function<List<String>, CompletableFuture<TranslationResult>> translator;
    private BiConsumer<RecentChatLine, TranslationResult.Translated> applier;

    /**
     * Creates an idle backfill.
     *
     * @param pendingReplacements the queue that applies replies on the client tick, so they never run on the network thread
     */
    public ChatBackfill(PendingLineReplacements pendingReplacements) {
        this.pendingReplacements = pendingReplacements;
    }

    /**
     * Replaces the queue with the given lines. Replies to requests of the previous run are dropped.
     *
     * @param lines      the lines to translate, newest first
     * @param translator the function that starts a translation of a line's body, given the body's runs of one style each
     * @param applier    the action that shows a translated line, given its translation, run on the client tick
     */
    public void start(List<RecentChatLine> lines, Function<List<String>, CompletableFuture<TranslationResult>> translator, BiConsumer<RecentChatLine, TranslationResult.Translated> applier) {
        stop();
        this.translator = translator;
        this.applier = applier;
        queue.addAll(lines);
    }

    /**
     * Drops every queued line and ignores replies still on their way. Requests already in flight still count toward the limit
     * until they finish. Lines waiting for a retry release their claim, so a later start sends them again.
     */
    public void stop() {
        generation++;
        queue.clear();
        retryQueue.forEach(RecentChatLine::releaseTranslation);
        retryQueue.clear();
    }

    /**
     * Starts the next queued requests that the in-flight limit allows. Called once per client tick.
     */
    public void pump() {
        while (inFlightCount.get() < MAXIMUM_IN_FLIGHT) {
            RecentChatLine line;
            if (!retryQueue.isEmpty()) {
                line = retryQueue.pollFirst();
            } else if (!queue.isEmpty()) {
                line = queue.pollFirst();
                if (line.isTranslationClaimed()) {
                    continue;
                }
                line.claimTranslation();
            } else {
                return;
            }
            send(line);
        }
    }

    /**
     * Starts the translation of one line. Its reply is applied on the next client tick, or the line is queued to be sent again
     * when the request failed.
     *
     * @param line the line whose body is translated
     */
    private void send(RecentChatLine line) {
        int sendGeneration = generation;
        inFlightCount.incrementAndGet();
        // thenCompose turns a translator that throws synchronously into a failed future, so the in-flight count always drops.
        CompletableFuture<TranslationResult> translation = CompletableFuture.completedFuture(line.getBodyRuns()).thenCompose(translator);
        translation.whenComplete((result, throwable) -> inFlightCount.decrementAndGet());
        pendingReplacements.schedule(translation, (result) -> {
            if (sendGeneration != generation) {
                line.releaseTranslation();
                return;
            }
            switch (result) {
                case TranslationResult.Translated translated -> applier.accept(line, translated);
                case TranslationResult.Untranslated untranslated -> {
                }
                case TranslationResult.Failed failed -> retryQueue.addLast(line);
            }
        });
    }
}
