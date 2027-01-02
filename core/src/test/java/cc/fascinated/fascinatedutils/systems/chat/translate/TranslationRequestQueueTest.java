package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins how requests to the translation server are paced: the burst, the refill, live requests going first, the cooldown after
 * a rate limit or failure, and the bound on the queue.
 */
class TranslationRequestQueueTest {
	@Test
	void sendsTheBurstAtOnceThenOneRequestPerRefillInterval() {
		Fixture fixture = new Fixture();
		for (int request = 0; request < TranslationRequestQueue.BURST; request++) {
			fixture.submit(TranslationPriority.LIVE, "burst-" + request);
		}
		Assertions.assertEquals(TranslationRequestQueue.BURST, fixture.sentNames.size());

		fixture.submit(TranslationPriority.LIVE, "waiting");
		Assertions.assertEquals(TranslationRequestQueue.BURST, fixture.sentNames.size(), "the request past the burst waits");

		fixture.advance(TranslationRequestQueue.REFILL_INTERVAL.minusNanos(1));
		fixture.runScheduledDrains();
		Assertions.assertEquals(TranslationRequestQueue.BURST, fixture.sentNames.size(), "the refill interval is not yet over");

		fixture.advance(Duration.ofNanos(1));
		fixture.runScheduledDrains();
		Assertions.assertEquals("waiting", fixture.sentNames.getLast());
	}

	@Test
	void liveRequestsAreSentBeforeBackfillRequests() {
		Fixture fixture = new Fixture();
		for (int request = 0; request < TranslationRequestQueue.BURST; request++) {
			fixture.submit(TranslationPriority.LIVE, "burst-" + request);
		}
		fixture.submit(TranslationPriority.BACKFILL, "backfill");
		fixture.submit(TranslationPriority.LIVE, "live");

		fixture.advance(TranslationRequestQueue.REFILL_INTERVAL);
		fixture.runScheduledDrains();
		Assertions.assertEquals("live", fixture.sentNames.getLast(), "live chat is sent before older backfill");

		fixture.advance(TranslationRequestQueue.REFILL_INTERVAL);
		fixture.runScheduledDrains();
		Assertions.assertEquals("backfill", fixture.sentNames.getLast());
	}

	@Test
	void rateLimitStartsACooldownBeforeTheNextRequestIsSent() {
		Fixture fixture = new Fixture();
		fixture.submit(TranslationPriority.LIVE, "limited");
		fixture.replies.getFirst().complete(new ChatTranslator.ServerReply(429, ""));
		fixture.submit(TranslationPriority.LIVE, "after");
		Assertions.assertEquals(1, fixture.sentNames.size(), "nothing is sent during the cooldown");

		fixture.advance(TranslationRequestQueue.COOLDOWN.minusNanos(1));
		fixture.runScheduledDrains();
		Assertions.assertEquals(1, fixture.sentNames.size(), "the cooldown is not yet over");

		fixture.advance(Duration.ofNanos(1));
		fixture.runScheduledDrains();
		Assertions.assertEquals("after", fixture.sentNames.getLast());
	}

	@Test
	void failedRequestStartsACooldownButAClientErrorDoesNot() {
		Fixture fixture = new Fixture();
		fixture.submit(TranslationPriority.LIVE, "broken");
		fixture.replies.getFirst().completeExceptionally(new IllegalStateException("connection reset"));
		fixture.submit(TranslationPriority.LIVE, "delayed");
		Assertions.assertEquals(1, fixture.sentNames.size());

		Fixture clientErrorFixture = new Fixture();
		clientErrorFixture.submit(TranslationPriority.LIVE, "rejected");
		clientErrorFixture.replies.getFirst().complete(new ChatTranslator.ServerReply(400, ""));
		clientErrorFixture.submit(TranslationPriority.LIVE, "next");
		Assertions.assertEquals(2, clientErrorFixture.sentNames.size(), "a bad request does not pause the others");
	}

	@Test
	void failsNewRequestsOnceTheQueueIsFull() {
		Fixture fixture = new Fixture();
		for (int request = 0; request < TranslationRequestQueue.BURST; request++) {
			fixture.submit(TranslationPriority.LIVE, "burst-" + request);
		}
		for (int request = 0; request < TranslationRequestQueue.MAXIMUM_QUEUED; request++) {
			fixture.submit(TranslationPriority.BACKFILL, "queued-" + request);
		}

		CompletableFuture<ChatTranslator.ServerReply> refused = fixture.submit(TranslationPriority.LIVE, "refused");
		Assertions.assertTrue(refused.isCompletedExceptionally(), "a request past the bound fails at once");
		Assertions.assertEquals(TranslationRequestQueue.BURST, fixture.sentNames.size());
	}

	/**
	 * Holds a queue with a test clock and the requests it sends, so a test can move time and run the drains it scheduled.
	 */
	private static final class Fixture {
		private final AtomicLong clockNanos = new AtomicLong();
		private final List<Runnable> scheduledDrains = new ArrayList<>();
		private final List<String> sentNames = new ArrayList<>();
		private final List<CompletableFuture<ChatTranslator.ServerReply>> replies = new ArrayList<>();
		private final TranslationRequestQueue queue = new TranslationRequestQueue(clockNanos::get, (delay, task) -> scheduledDrains.add(task));

		/**
		 * Submits a request whose send is recorded, and whose reply the test completes.
		 *
		 * @param priority the priority of the request
		 * @param name     the name the sent request is recorded under
		 * @return the future of the request's reply
		 */
		CompletableFuture<ChatTranslator.ServerReply> submit(TranslationPriority priority, String name) {
			return queue.submit(priority, () -> {
				sentNames.add(name);
				CompletableFuture<ChatTranslator.ServerReply> reply = new CompletableFuture<>();
				replies.add(reply);
				return reply;
			});
		}

		/**
		 * Moves the test clock forward.
		 *
		 * @param duration how far to move the clock
		 */
		void advance(Duration duration) {
			clockNanos.addAndGet(duration.toNanos());
		}

		/**
		 * Runs the drains scheduled so far, once each, as the scheduler would after their delay.
		 */
		void runScheduledDrains() {
			List<Runnable> dueDrains = List.copyOf(scheduledDrains);
			scheduledDrains.clear();
			dueDrains.forEach(Runnable::run);
		}
	}
}
