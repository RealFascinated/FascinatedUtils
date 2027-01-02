package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;

/**
 * Paces every request sent to the translation server, so chat, the tab list, the server list and the disconnect screen share
 * one limit. The server allows 200 requests per minute per IP, so this keeps to {@link #REQUESTS_PER_MINUTE}: up to
 * {@link #BURST} requests go out back to back, then one more is earned every {@link #REFILL_INTERVAL}. Live requests are sent
 * before backfill requests. A request that has to wait is queued, up to {@link #MAXIMUM_QUEUED}; past that a new request fails
 * at once. A 429, a server error or a failed request starts a {@link #COOLDOWN}, during which nothing is sent.
 */
@Slf4j
public class TranslationRequestQueue {
    /**
     * The number of requests that may be sent back to back.
     */
    public static final int BURST = 20;
    /**
     * The number of requests sent per minute at most, which leaves headroom under the server's limit of 200.
     */
    public static final int REQUESTS_PER_MINUTE = 150;
    /**
     * The time it takes to earn back one request once the burst is used.
     */
    public static final Duration REFILL_INTERVAL = Duration.ofMinutes(1).dividedBy(REQUESTS_PER_MINUTE);
    /**
     * How long nothing is sent after the server rate limits, fails or breaks, so the server gets time to recover.
     */
    public static final Duration COOLDOWN = Duration.ofSeconds(30);
    /**
     * The number of requests that may wait for their turn before a new request fails at once.
     */
    public static final int MAXIMUM_QUEUED = 200;

    private static final int TOO_MANY_REQUESTS_STATUS = 429;
    private static final int FIRST_SERVER_ERROR_STATUS = 500;

    private final LongSupplier nanoClock;
    private final BiConsumer<Duration, Runnable> scheduler;
    private final Deque<QueuedRequest> liveRequests = new ArrayDeque<>();
    private final Deque<QueuedRequest> backfillRequests = new ArrayDeque<>();
    private int availableRequests = BURST;
    private long lastRefillNanos;
    private long cooldownUntilNanos;
    /**
     * Whether a drain is already scheduled, so a waiting queue has at most one pending drain.
     */
    private boolean drainScheduled;
    /**
     * Whether the full-queue warning was logged for the current episode, so a queue that stays full logs it once. The episode
     * ends when the queue has room again.
     */
    private boolean queueFullWarned;

    /**
     * Creates an empty queue.
     *
     * @param nanoClock the monotonic clock in nanoseconds, replaced in tests
     * @param scheduler runs a task after a delay, used to send the queued requests once their wait is over
     */
    public TranslationRequestQueue(LongSupplier nanoClock, BiConsumer<Duration, Runnable> scheduler) {
        this.nanoClock = nanoClock;
        this.scheduler = scheduler;
        this.lastRefillNanos = nanoClock.getAsLong();
        this.cooldownUntilNanos = lastRefillNanos;
    }

    /**
     * Runs a task after a delay on the JDK's shared timer thread. This is the scheduler the translator uses in the game.
     *
     * @param delay the time to wait before the task runs
     * @param task  the task to run
     */
    public static void scheduleAfter(Duration delay, Runnable task) {
        CompletableFuture.delayedExecutor(delay.toNanos(), TimeUnit.NANOSECONDS).execute(task);
    }

    /**
     * Queues a request and sends it as soon as the limits allow.
     *
     * @param priority the queue the request waits in, where live requests go before backfill requests
     * @param send     starts the request, run only when the request is sent
     * @return a future completing with the server's reply, or failing when the request is refused because the queue is full
     */
    public CompletableFuture<ChatTranslator.ServerReply> submit(TranslationPriority priority, Supplier<CompletableFuture<ChatTranslator.ServerReply>> send) {
        CompletableFuture<ChatTranslator.ServerReply> reply = new CompletableFuture<>();
        synchronized (this) {
            if (liveRequests.size() + backfillRequests.size() >= MAXIMUM_QUEUED) {
                if (!queueFullWarned) {
                    queueFullWarned = true;
                    log.warn("Chat translation request queue is full, refusing new requests until it drains");
                }
                return CompletableFuture.failedFuture(new IllegalStateException("The translation request queue is full"));
            }
            queueFor(priority).addLast(new QueuedRequest(send, reply));
        }
        pump();
        return reply;
    }

    /**
     * Sends every queued request the limits allow now, and schedules a drain for the rest.
     */
    private void pump() {
        List<QueuedRequest> readyRequests = new ArrayList<>();
        synchronized (this) {
            long nowNanos = nanoClock.getAsLong();
            refillRequests(nowNanos);
            while (!liveRequests.isEmpty() || !backfillRequests.isEmpty()) {
                long waitNanos = nanosUntilSend(nowNanos);
                if (waitNanos > 0) {
                    scheduleDrainLocked(waitNanos);
                    break;
                }
                QueuedRequest request = liveRequests.isEmpty() ? backfillRequests.pollFirst() : liveRequests.pollFirst();
                availableRequests--;
                readyRequests.add(request);
            }
            if (liveRequests.size() + backfillRequests.size() < MAXIMUM_QUEUED) {
                queueFullWarned = false;
            }
        }
        // Sent outside the lock, because a reply can arrive on this thread and it calls back into the queue.
        readyRequests.forEach(this::sendRequest);
    }

    /**
     * Earns back the requests that the time since the last refill has paid for, up to the burst.
     *
     * @param nowNanos the current time in nanoseconds
     */
    private void refillRequests(long nowNanos) {
        if (availableRequests >= BURST) {
            // A full bucket banks no partial interval, so the next request is earned a whole interval after now.
            lastRefillNanos = nowNanos;
            return;
        }
        long refillIntervalNanos = REFILL_INTERVAL.toNanos();
        long earnedRequests = (nowNanos - lastRefillNanos) / refillIntervalNanos;
        if (earnedRequests > 0) {
            availableRequests = (int) Math.min(BURST, availableRequests + earnedRequests);
            // Only the whole intervals are used up, so the time towards the next request is kept.
            lastRefillNanos += earnedRequests * refillIntervalNanos;
        }
    }

    /**
     * Works out how long the next request has to wait for the cooldown and for a refill.
     *
     * @param nowNanos the current time in nanoseconds
     * @return the nanoseconds to wait, or zero when the next request may be sent now
     */
    private long nanosUntilSend(long nowNanos) {
        long cooldownNanos = Math.max(0, cooldownUntilNanos - nowNanos);
        long refillNanos = availableRequests > 0 ? 0 : Math.max(0, lastRefillNanos + REFILL_INTERVAL.toNanos() - nowNanos);
        return Math.max(cooldownNanos, refillNanos);
    }

    /**
     * Schedules one drain after the given wait, unless a drain is already scheduled.
     *
     * @param waitNanos the nanoseconds until the next request may be sent
     */
    private void scheduleDrainLocked(long waitNanos) {
        if (drainScheduled) {
            return;
        }
        drainScheduled = true;
        scheduler.accept(Duration.ofNanos(waitNanos), this::runScheduledDrain);
    }

    /**
     * Runs a scheduled drain, which sends the requests that are due now.
     */
    private void runScheduledDrain() {
        synchronized (this) {
            drainScheduled = false;
        }
        pump();
    }

    /**
     * Starts one request and completes its reply, starting a cooldown when the server rate limits or fails.
     *
     * @param request the request to start
     */
    private void sendRequest(QueuedRequest request) {
        CompletableFuture<ChatTranslator.ServerReply> sentReply = request.send().get();
        sentReply.whenComplete((reply, throwable) -> {
            if (throwable != null || isOverloadedOrFailing(reply)) {
                startCooldown();
            }
            if (throwable != null) {
                request.reply().completeExceptionally(throwable);
            } else {
                request.reply().complete(reply);
            }
            pump();
        });
    }

    /**
     * Checks whether a reply means the server is overloaded or broken, so sending should pause.
     *
     * @param reply the server's reply
     * @return true for a rate limit or a server error, false for any other status
     */
    private static boolean isOverloadedOrFailing(ChatTranslator.ServerReply reply) {
        return reply.statusCode() == TOO_MANY_REQUESTS_STATUS || reply.statusCode() >= FIRST_SERVER_ERROR_STATUS;
    }

    /**
     * Stops sending for the cooldown period.
     */
    private synchronized void startCooldown() {
        cooldownUntilNanos = nanoClock.getAsLong() + COOLDOWN.toNanos();
    }

    /**
     * Picks the queue a request of the given priority waits in.
     *
     * @param priority the priority of the request
     * @return the live queue for live requests, otherwise the backfill queue
     */
    private Deque<QueuedRequest> queueFor(TranslationPriority priority) {
        return priority == TranslationPriority.LIVE ? liveRequests : backfillRequests;
    }

    /**
     * A request waiting for its turn.
     *
     * @param send  starts the request when it is its turn
     * @param reply completed with the server's reply
     */
    private record QueuedRequest(Supplier<CompletableFuture<ChatTranslator.ServerReply>> send, CompletableFuture<ChatTranslator.ServerReply> reply) {
    }
}
