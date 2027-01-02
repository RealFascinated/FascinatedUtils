package cc.fascinated.fascinatedutils.systems.chat.translate;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins which translation server responses are shown as translations, which messages are sent, which results are reused, and how
 * messages that arrive together are batched into one request.
 */
class ChatTranslatorTest {
	private static final String SPANISH_RESPONSE = batchReply(List.of("hey"), 90.0, "es");

	@Test
	void returnsTranslatedTextForConfidentForeignMessage() {
		Assertions.assertEquals(Optional.of("hey"), translate("hola", TranslationLanguage.ENGLISH, SPANISH_RESPONSE, new AtomicInteger()));
	}

	@Test
	void hidesMessageAlreadyInTargetLanguage() {
		String response = batchReply(List.of("hey"), 90.0, "en");
		Assertions.assertEquals(Optional.empty(), translate("xyzzy plugh", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
	}

	@Test
	void hidesLowConfidenceDetection() {
		String response = batchReply(List.of("hey"), 49.9, "es");
		Assertions.assertEquals(Optional.empty(), translate("hola", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
	}

	@Test
	void keepsDetectionAtMinimumConfidence() {
		String response = batchReply(List.of("hey"), 50.0, "es");
		Assertions.assertEquals(Optional.of("hey"), translate("hola", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
	}

	@Test
	void hidesTranslationIdenticalToInputIgnoringCase() {
		String response = batchReply(List.of("HOLA"), 90.0, "es");
		Assertions.assertEquals(Optional.empty(), translate("hola", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
	}

	@Test
	void hidesTranslationThatOnlyDiffersInPunctuation() {
		// The server wraps an English server description's quotes in other punctuation, which is not a translation.
		String response = batchReply(List.of("\"hola\""), 90.0, "es");
		Assertions.assertEquals(Optional.empty(), translate("\u00ab hola \u00bb", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
	}

	@Test
	void hidesHtmlReplyWhosePlainTextOnlyDiffersInPunctuation() {
		String reply = "<span id=\"0\">\"hola\"</span><span id=\"1\">!</span>";
		Assertions.assertEquals(Optional.empty(), translateRuns(List.of("\u00ab hola \u00bb", "!"), reply));
	}

	@Test
	void hidesMalformedResponseWithoutCaching() {
		AtomicInteger sendCount = new AtomicInteger();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, "not json"));
		});
		Assertions.assertEquals(Optional.empty(), translator.translate("xyzzy plugh", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(Optional.empty(), translator.translate("xyzzy plugh", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(2, sendCount.get());
	}

	@Test
	void hidesResponseMissingFields() {
		String response = "{\"translatedText\":[\"hey\"]}";
		Assertions.assertEquals(Optional.empty(), translate("hola", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
	}

	@Test
	void hidesBlankAndOversizedMessagesWithoutSending() {
		AtomicInteger sendCount = new AtomicInteger();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, SPANISH_RESPONSE));
		});
		Assertions.assertEquals(Optional.empty(), translator.translate("   ", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(Optional.empty(), translator.translate("a".repeat(5001), TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(0, sendCount.get());
	}

	@Test
	void doesNotSendMessageAlreadyInTargetLanguage() {
		AtomicInteger sendCount = new AtomicInteger();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, SPANISH_RESPONSE));
		});
		Assertions.assertEquals(Optional.empty(), translator.translate("hello everyone how are you", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(0, sendCount.get());
	}

	@Test
	void translationCarriesTheDetectedLanguageCode() {
		ChatTranslator translator = new ChatTranslator((requestBody) -> CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, SPANISH_RESPONSE)));
		Assertions.assertEquals(new TranslationResult.Translated("hey", "es"), translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join());
	}

	@Test
	void repeatedMessageIsNotSentAgain() {
		AtomicInteger sendCount = new AtomicInteger();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, SPANISH_RESPONSE));
		});
		Assertions.assertEquals(Optional.of("hey"), translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(Optional.of("hey"), translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(1, sendCount.get());
	}

	@Test
	void repeatedEmptySuccessfulResultIsNotSentAgain() {
		String response = batchReply(List.of("hey"), 90.0, "en");
		AtomicInteger sendCount = new AtomicInteger();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, response));
		});
		Assertions.assertEquals(Optional.empty(), translator.translate("xyzzy plugh", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(Optional.empty(), translator.translate("xyzzy plugh", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(1, sendCount.get());
	}

	@Test
	void failedRequestIsRetriedOnRepeat() {
		AtomicInteger sendCount = new AtomicInteger();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(400, ""));
		});
		Assertions.assertEquals(Optional.empty(), translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(Optional.empty(), translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(2, sendCount.get());
	}

	@Test
	void identicalPendingRequestsShareOnePost() {
		List<CompletableFuture<ChatTranslator.ServerReply>> replies = new CopyOnWriteArrayList<>();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			CompletableFuture<ChatTranslator.ServerReply> reply = new CompletableFuture<>();
			replies.add(reply);
			return reply;
		});
		CompletableFuture<TranslationResult> firstCall = translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		CompletableFuture<TranslationResult> secondCall = translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		awaitTrue(() -> replies.size() == 1);
		awaitTrue(() -> translator.getStatistics().getSentCount() + translator.getStatistics().getCachedHitCount() == 2);
		Assertions.assertEquals(1, replies.size());
		Assertions.assertFalse(firstCall.isDone());

		replies.get(0).complete(new ChatTranslator.ServerReply(200, SPANISH_RESPONSE));
		Assertions.assertEquals(Optional.of("hey"), firstCall.join().translatedText());
		Assertions.assertEquals(Optional.of("hey"), secondCall.join().translatedText());
		Assertions.assertEquals(1, translator.getStatistics().getSentCount());
		Assertions.assertEquals(1, translator.getStatistics().getCachedHitCount());
	}

	@Test
	void failedPendingRequestIsPostedAgainOnNextCall() {
		List<CompletableFuture<ChatTranslator.ServerReply>> replies = new CopyOnWriteArrayList<>();
		AtomicLong clockNanos = new AtomicLong();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			CompletableFuture<ChatTranslator.ServerReply> reply = new CompletableFuture<>();
			replies.add(reply);
			return reply;
		}, new TranslationRequestQueue(clockNanos::get, (delay, task) -> {
		}), TranslationRequestQueue::scheduleAfter);
		CompletableFuture<TranslationResult> firstCall = translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		awaitTrue(() -> replies.size() == 1);
		replies.get(0).completeExceptionally(new IOException("translation server unreachable"));
		Assertions.assertEquals(Optional.empty(), firstCall.join().translatedText());

		// Past the cooldown that the failure started, so the retry is sent straight away.
		clockNanos.addAndGet(TranslationRequestQueue.COOLDOWN.toNanos());
		CompletableFuture<TranslationResult> retryCall = translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		awaitTrue(() -> replies.size() == 2);
		replies.get(1).complete(new ChatTranslator.ServerReply(200, SPANISH_RESPONSE));
		Assertions.assertEquals(Optional.of("hey"), retryCall.join().translatedText());
		Assertions.assertEquals(2, translator.getStatistics().getSentCount());
		Assertions.assertEquals(0, translator.getStatistics().getCachedHitCount());
	}

	@Test
	void htmlRunsAreSentAsHtmlAndReturnTheSpansForAConfidentForeignMessage() {
		String reply = "<span id=\"0\">hey </span><span id=\"1\">friend</span>";
		AtomicInteger sendCount = new AtomicInteger();
		List<String> sentFormats = new CopyOnWriteArrayList<>();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			sentFormats.add(requestField(requestBody, "format"));
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, spanishReplyWith(reply)));
		});
		Assertions.assertEquals(Optional.of(reply), translator.translateHtmlRuns(List.of("hola ", "amigo"), TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(List.of("html"), sentFormats);
	}

	@Test
	void hidesHtmlReplyWhosePlainTextOnlyDiffersInCaseAndSpacing() {
		String reply = "<span id=\"0\">HOLA </span><span id=\"1\">amigo</span>";
		Assertions.assertEquals(Optional.empty(), translateRuns(List.of("hola ", "amigo"), reply));
	}

	@Test
	void hidesHtmlReplyThatLostASpanWithoutCaching() {
		AtomicInteger sendCount = new AtomicInteger();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, spanishReplyWith("<span id=\"0\">hey friend</span>")));
		});
		Assertions.assertEquals(Optional.empty(), translator.translateHtmlRuns(List.of("hola ", "amigo"), TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(Optional.empty(), translator.translateHtmlRuns(List.of("hola ", "amigo"), TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText());
		Assertions.assertEquals(2, sendCount.get());
	}

	@Test
	void plainAndHtmlRequestsDoNotShareACachedResult() {
		AtomicInteger sendCount = new AtomicInteger();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, spanishReplyWith("<span id=\"0\">hey friend</span>")));
		});
		translator.translate("hola amigo", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join();
		translator.translateHtmlRuns(List.of("hola amigo"), TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join();
		Assertions.assertEquals(2, sendCount.get());
	}

	@Test
	void messagesInOneWindowArePostedAsOneArrayRequest() {
		ManualScheduler scheduler = new ManualScheduler();
		List<String> requestBodies = new CopyOnWriteArrayList<>();
		ChatTranslator translator = batchingTranslator(requestBodies, scheduler);
		CompletableFuture<TranslationResult> hola = translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		CompletableFuture<TranslationResult> adios = translator.translate("adios", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		CompletableFuture<TranslationResult> amigos = translator.translate("hola amigos", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		awaitTrue(() -> translator.openBatchItemCount() == 3);
		Assertions.assertEquals(0, requestBodies.size(), "nothing is sent before the window ends");

		scheduler.runScheduled();
		Assertions.assertEquals(1, requestBodies.size());
		// Detection runs asynchronously, so the messages may join the batch in any order.
		Assertions.assertEquals(List.of("adios", "hola", "hola amigos"), sentTexts(requestBodies.getFirst()).stream().sorted().toList());
		Assertions.assertEquals(Optional.of("translated hola"), hola.join().translatedText());
		Assertions.assertEquals(Optional.of("translated adios"), adios.join().translatedText());
		Assertions.assertEquals(Optional.of("translated hola amigos"), amigos.join().translatedText());
		Assertions.assertEquals(1, translator.getStatistics().getSentCount());
	}

	@Test
	void differentTargetsArePostedSeparately() {
		ManualScheduler scheduler = new ManualScheduler();
		List<String> requestBodies = new CopyOnWriteArrayList<>();
		ChatTranslator translator = batchingTranslator(requestBodies, scheduler);
		CompletableFuture<TranslationResult> english = translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		CompletableFuture<TranslationResult> french = translator.translate("hola", TranslationLanguage.FRENCH, TranslationPriority.LIVE);
		awaitTrue(() -> translator.openBatchItemCount() == 2);

		scheduler.runScheduled();
		Assertions.assertEquals(2, requestBodies.size());
		Assertions.assertEquals(List.of("en", "fr"), requestBodies.stream().map((requestBody) -> requestField(requestBody, "target")).sorted().toList());
		Assertions.assertTrue(english.join().translatedText().isPresent());
		Assertions.assertTrue(french.join().translatedText().isPresent());
	}

	@Test
	void batchSplitsAfterTwentyMessages() {
		ManualScheduler scheduler = new ManualScheduler();
		List<String> requestBodies = new CopyOnWriteArrayList<>();
		ChatTranslator translator = batchingTranslator(requestBodies, scheduler);
		for (int index = 0; index < TranslationBatcher.MAXIMUM_ITEMS + 1; index++) {
			translator.translate("hola amigo " + index, TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		}
		// The twenty-first message overflows the first batch, which is sent at once; the last message waits for its window.
		awaitTrue(() -> requestBodies.size() == 1);
		awaitTrue(() -> translator.openBatchItemCount() == 1);

		scheduler.runScheduled();
		Assertions.assertEquals(List.of(TranslationBatcher.MAXIMUM_ITEMS, 1), requestBodies.stream().map((requestBody) -> sentTexts(requestBody).size()).toList());
	}

	@Test
	void batchSplitsBeforeFiveThousandCharacters() {
		ManualScheduler scheduler = new ManualScheduler();
		List<String> requestBodies = new CopyOnWriteArrayList<>();
		ChatTranslator translator = batchingTranslator(requestBodies, scheduler);
		String longMessage = "hola ".repeat(400);
		for (int index = 0; index < 3; index++) {
			translator.translate(longMessage + index, TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		}
		// Two of these messages fit under the character cap, so the third overflows the batch and waits in the next one.
		awaitTrue(() -> requestBodies.size() == 1);
		awaitTrue(() -> translator.openBatchItemCount() == 1);

		scheduler.runScheduled();
		Assertions.assertEquals(List.of(2, 1), requestBodies.stream().map((requestBody) -> sentTexts(requestBody).size()).toList());
	}

	@Test
	void oneBadMessageInABatchFailsOnlyItsOwnResult() {
		ManualScheduler scheduler = new ManualScheduler();
		List<String> requestBodies = new CopyOnWriteArrayList<>();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			requestBodies.add(requestBody);
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, htmlReplyLosingSpanForAdios(requestBody)));
		}, new TranslationRequestQueue(System::nanoTime, (delay, task) -> {
		}), scheduler);
		CompletableFuture<TranslationResult> good = translator.translateHtmlRuns(List.of("hola ", "amigo"), TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		CompletableFuture<TranslationResult> bad = translator.translateHtmlRuns(List.of("adios ", "amigo"), TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		awaitTrue(() -> translator.openBatchItemCount() == 2);

		scheduler.runScheduled();
		Assertions.assertEquals(1, requestBodies.size());
		Assertions.assertEquals(Optional.of("<span id=\"0\">hey </span><span id=\"1\">friend</span>"), good.join().translatedText());
		Assertions.assertInstanceOf(TranslationResult.Failed.class, bad.join());
		Assertions.assertEquals(1, translator.getStatistics().getFailedCount());
	}

	@Test
	void badStatusFailsEveryMessageInTheBatch() {
		ManualScheduler scheduler = new ManualScheduler();
		List<String> requestBodies = new CopyOnWriteArrayList<>();
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			requestBodies.add(requestBody);
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(500, ""));
		}, new TranslationRequestQueue(System::nanoTime, (delay, task) -> {
		}), scheduler);
		CompletableFuture<TranslationResult> hola = translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		CompletableFuture<TranslationResult> adios = translator.translate("adios", TranslationLanguage.ENGLISH, TranslationPriority.LIVE);
		awaitTrue(() -> translator.openBatchItemCount() == 2);

		scheduler.runScheduled();
		Assertions.assertEquals(1, requestBodies.size());
		Assertions.assertInstanceOf(TranslationResult.Failed.class, hola.join());
		Assertions.assertInstanceOf(TranslationResult.Failed.class, adios.join());
		Assertions.assertEquals(2, translator.getStatistics().getFailedCount());
	}

	/**
	 * Builds a successful reply that detects every message as the given language, with one translation per message.
	 *
	 * @param translatedTexts the translated text of each message, in the order the messages were sent
	 * @param confidence      the detection confidence the reply carries for every message
	 * @param language        the ISO code the reply detects for every message
	 * @return the response body
	 */
	private static String batchReply(List<String> translatedTexts, double confidence, String language) {
		JsonArray detectedLanguages = new JsonArray();
		JsonArray texts = new JsonArray();
		for (String translatedText : translatedTexts) {
			JsonObject detectedLanguage = new JsonObject();
			detectedLanguage.addProperty("confidence", confidence);
			detectedLanguage.addProperty("language", language);
			detectedLanguages.add(detectedLanguage);
			texts.add(translatedText);
		}
		JsonObject response = new JsonObject();
		response.add("detectedLanguage", detectedLanguages);
		response.add("translatedText", texts);
		return response.toString();
	}

	/**
	 * Builds a successful single-message reply in which the server detected Spanish with high confidence.
	 *
	 * @param translatedText the translated text the reply carries
	 * @return the response body
	 */
	private static String spanishReplyWith(String translatedText) {
		return batchReply(List.of(translatedText), 90.0, "es");
	}

	/**
	 * Reads one top-level string field of a JSON request body.
	 *
	 * @param requestBody the JSON request body the translator sent
	 * @param fieldName   the name of the field to read
	 * @return the field's string value
	 */
	private static String requestField(String requestBody, String fieldName) {
		return JsonParser.parseString(requestBody).getAsJsonObject().get(fieldName).getAsString();
	}

	/**
	 * Reads the messages a request body sent in its {@code q} array.
	 *
	 * @param requestBody the JSON request body the translator sent
	 * @return the sent messages in order
	 */
	private static List<String> sentTexts(String requestBody) {
		List<String> sentTexts = new ArrayList<>();
		JsonParser.parseString(requestBody).getAsJsonObject().getAsJsonArray("q").forEach((sentText) -> sentTexts.add(sentText.getAsString()));
		return sentTexts;
	}

	/**
	 * Builds a translator whose server translates every sent message to {@code translated <message>}, and which records each
	 * request body it receives.
	 *
	 * @param requestBodies the list each received request body is added to
	 * @param scheduler     the scheduler the test controls, which decides when each batch window ends
	 * @return the translator under test
	 */
	private static ChatTranslator batchingTranslator(List<String> requestBodies, ManualScheduler scheduler) {
		return new ChatTranslator((requestBody) -> {
			requestBodies.add(requestBody);
			return CompletableFuture.completedFuture(echoingReply(requestBody));
		}, new TranslationRequestQueue(System::nanoTime, (delay, task) -> {
		}), scheduler);
	}

	/**
	 * Answers a batch by translating each sent message to {@code translated <message>}, detected as Spanish.
	 *
	 * @param requestBody the JSON request body the translator sent
	 * @return the server's reply
	 */
	private static ChatTranslator.ServerReply echoingReply(String requestBody) {
		List<String> translatedTexts = sentTexts(requestBody).stream().map((sentText) -> "translated " + sentText).toList();
		return new ChatTranslator.ServerReply(200, batchReply(translatedTexts, 90.0, "es"));
	}

	/**
	 * Answers a batch of HTML messages: every message translates to a well-formed reply, except a message containing
	 * {@code adios}, whose reply lost one of its spans.
	 *
	 * @param requestBody the JSON request body the translator sent
	 * @return the response body
	 */
	private static String htmlReplyLosingSpanForAdios(String requestBody) {
		List<String> translatedTexts = sentTexts(requestBody).stream()
				.map((sentText) -> sentText.contains("adios") ? "<span id=\"0\">bye friend</span>" : "<span id=\"0\">hey </span><span id=\"1\">friend</span>")
				.toList();
		return batchReply(translatedTexts, 90.0, "es");
	}

	/**
	 * Translates runs of text through a translator whose server always replies with the given HTML.
	 *
	 * @param runs  the runs of text to translate
	 * @param reply the translated HTML the fake server replies with
	 * @return the translation the translator resolves to
	 */
	private static Optional<String> translateRuns(List<String> runs, String reply) {
		ChatTranslator translator = new ChatTranslator((requestBody) -> CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, spanishReplyWith(reply))));
		return translator.translateHtmlRuns(runs, TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join().translatedText();
	}

	/**
	 * Waits until a condition that the translator reaches on another thread becomes true, failing after a timeout.
	 *
	 * @param condition the state to wait for
	 */
	private static void awaitTrue(BooleanSupplier condition) {
		long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
		while (!condition.getAsBoolean()) {
			if (System.nanoTime() > deadlineNanos) {
				throw new AssertionError("Condition was not reached within 5 seconds");
			}
			Thread.onSpinWait();
		}
	}

	/**
	 * Translates a message through a translator whose server always replies with the given body.
	 *
	 * @param text         the message to translate
	 * @param target       the language to translate into
	 * @param responseBody the body the fake server replies with
	 * @param sendCount    counts how many requests reach the fake server
	 * @return the translation the translator resolves to
	 */
	private static Optional<String> translate(String text, TranslationLanguage target, String responseBody, AtomicInteger sendCount) {
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, responseBody));
		});
		return translator.translate(text, target, TranslationPriority.LIVE).join().translatedText();
	}

	/**
	 * Holds the batch sends a translator schedules, so a test decides when each batch window ends.
	 */
	private static final class ManualScheduler implements BiConsumer<Duration, Runnable> {
		private final List<Runnable> scheduledSends = new CopyOnWriteArrayList<>();

		/**
		 * Records a send to run later instead of after the delay.
		 *
		 * @param delay the delay the translator asked for, which this scheduler ignores
		 * @param task  the send to run when the test calls {@link #runScheduled()}
		 */
		@Override
		public void accept(Duration delay, Runnable task) {
			scheduledSends.add(task);
		}

		/**
		 * Runs every send scheduled so far, once each, as their windows ending would.
		 */
		void runScheduled() {
			List<Runnable> dueSends = List.copyOf(scheduledSends);
			scheduledSends.clear();
			dueSends.forEach(Runnable::run);
		}
	}
}
