package cc.fascinated.fascinatedutils.systems.chat.translate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins which translation server responses are shown as translations, which messages are sent, and which results are reused.
 */
class ChatTranslatorTest {
	private static final String SPANISH_RESPONSE = "{\"detectedLanguage\":{\"confidence\":90.0,\"language\":\"es\"},\"translatedText\":\"hey\"}";

	@Test
	void returnsTranslatedTextForConfidentForeignMessage() {
		Assertions.assertEquals(Optional.of("hey"), translate("hola", TranslationLanguage.ENGLISH, SPANISH_RESPONSE, new AtomicInteger()));
	}

	@Test
	void hidesMessageAlreadyInTargetLanguage() {
		String response = "{\"detectedLanguage\":{\"confidence\":90.0,\"language\":\"en\"},\"translatedText\":\"hey\"}";
		Assertions.assertEquals(Optional.empty(), translate("xyzzy plugh", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
	}

	@Test
	void hidesLowConfidenceDetection() {
		String response = "{\"detectedLanguage\":{\"confidence\":49.9,\"language\":\"es\"},\"translatedText\":\"hey\"}";
		Assertions.assertEquals(Optional.empty(), translate("hola", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
	}

	@Test
	void keepsDetectionAtMinimumConfidence() {
		String response = "{\"detectedLanguage\":{\"confidence\":50.0,\"language\":\"es\"},\"translatedText\":\"hey\"}";
		Assertions.assertEquals(Optional.of("hey"), translate("hola", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
	}

	@Test
	void hidesTranslationIdenticalToInputIgnoringCase() {
		String response = "{\"detectedLanguage\":{\"confidence\":90.0,\"language\":\"es\"},\"translatedText\":\"HOLA\"}";
		Assertions.assertEquals(Optional.empty(), translate("hola", TranslationLanguage.ENGLISH, response, new AtomicInteger()));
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
		String response = "{\"translatedText\":\"hey\"}";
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
		String response = "{\"detectedLanguage\":{\"confidence\":90.0,\"language\":\"en\"},\"translatedText\":\"hey\"}";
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
		}));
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

	/**
	 * Builds a successful reply in which the server detected Spanish with high confidence.
	 *
	 * @param translatedText the translated text the reply carries
	 * @return the response body
	 */
	private static String spanishReplyWith(String translatedText) {
		JsonObject detectedLanguage = new JsonObject();
		detectedLanguage.addProperty("confidence", 90.0);
		detectedLanguage.addProperty("language", "es");
		JsonObject response = new JsonObject();
		response.add("detectedLanguage", detectedLanguage);
		response.addProperty("translatedText", translatedText);
		return response.toString();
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
	 * @param text        the message to translate
	 * @param target      the language to translate into
	 * @param responseBody the body the fake server replies with
	 * @param sendCount   counts how many requests reach the fake server
	 * @return the translation the translator resolves to
	 */
	private static Optional<String> translate(String text, TranslationLanguage target, String responseBody, AtomicInteger sendCount) {
		ChatTranslator translator = new ChatTranslator((requestBody) -> {
			sendCount.incrementAndGet();
			return CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, responseBody));
		});
		return translator.translate(text, target, TranslationPriority.LIVE).join().translatedText();
	}
}
