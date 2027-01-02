package cc.fascinated.fascinatedutils.systems.chat.translate;

import cc.fascinated.fascinatedutils.Constants;
import com.google.gson.JsonObject;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins which translator outcomes the debug counters record.
 */
class ChatTranslatorStatisticsTest {
	private static final String SPANISH_RESPONSE = "{\"detectedLanguage\":[{\"confidence\":90.0,\"language\":\"es\"}],\"translatedText\":[\"hey\"]}";

	@Test
	void countsSentCachedSkippedAndFailedMessages() {
		ChatTranslator translator = new ChatTranslator((requestBody) -> Constants.GSON.fromJson(requestBody, JsonObject.class).getAsJsonArray("q").get(0).getAsString().equals("hola")
				? CompletableFuture.completedFuture(new ChatTranslator.ServerReply(200, SPANISH_RESPONSE))
				: CompletableFuture.completedFuture(new ChatTranslator.ServerReply(500, "")));

		translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join();
		translator.translate("hola", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join();
		translator.translate("   ", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join();
		translator.translate("adios", TranslationLanguage.ENGLISH, TranslationPriority.LIVE).join();

		TranslationStatistics statistics = translator.getStatistics();
		Assertions.assertEquals(2, statistics.getSentCount());
		Assertions.assertEquals(1, statistics.getCachedHitCount());
		Assertions.assertEquals(1, statistics.getSkippedCount());
		Assertions.assertEquals(1, statistics.getFailedCount());
	}
}
