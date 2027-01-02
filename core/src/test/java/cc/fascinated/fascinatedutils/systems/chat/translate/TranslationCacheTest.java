package cc.fascinated.fascinatedutils.systems.chat.translate;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Pins how the translation cache bounds its memory, evicts results, and keeps its estimate in step with what it holds.
 */
class TranslationCacheTest {
	private static final long CAPACITY_BYTES = 5L * 1024 * 1024;
	private static final int LARGE_TEXT_LENGTH = 600_000;

	@Test
	void evictsLeastRecentlyUsedResultWhenOverCapacity() {
		TranslationCache cache = new TranslationCache();
		for (int index = 0; index < 4; index++) {
			cache.store(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, largeText(index), Optional.empty());
		}
		Assertions.assertTrue(cache.find(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, largeText(0)).isPresent());

		cache.store(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, largeText(4), Optional.empty());

		Assertions.assertTrue(cache.find(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, largeText(0)).isPresent());
		Assertions.assertTrue(cache.find(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, largeText(1)).isEmpty());
		Assertions.assertTrue(cache.find(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, largeText(4)).isPresent());
		Assertions.assertEquals(4, cache.size());
		Assertions.assertTrue(cache.estimatedBytes() <= CAPACITY_BYTES);
	}

	@Test
	void estimatesTwoBytesPerCharacterPlusEntryOverhead() {
		TranslationCache cache = new TranslationCache();
		cache.store(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, "hola", Optional.of(new TranslationResult.Translated("hey", "es")));

		Assertions.assertEquals((4 + 3 + 2) * 2 + 64, cache.estimatedBytes());
	}

	@Test
	void replacingResultUpdatesEstimateInsteadOfAddingToIt() {
		TranslationCache cache = new TranslationCache();
		cache.store(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, "hola", Optional.of(new TranslationResult.Translated("hey", "es")));
		cache.store(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, "hola", Optional.of(new TranslationResult.Translated("hello world", "es")));

		Assertions.assertEquals(1, cache.size());
		Assertions.assertEquals((4 + 11 + 2) * 2 + 64, cache.estimatedBytes());
	}

	@Test
	void staysWithinCapacityWhenStoredFromManyThreads() {
		TranslationCache cache = new TranslationCache();
		IntStream.range(0, 2_000).parallel().forEach((index) ->
				cache.store(TranslationLanguage.ENGLISH, TranslationFormat.TEXT, largeText(index), Optional.of(new TranslationResult.Translated("translated " + index, "es"))));

		Assertions.assertTrue(cache.estimatedBytes() <= CAPACITY_BYTES);
		Assertions.assertTrue(cache.size() > 0);
	}

	/**
	 * Builds a message that is large enough that only a few fit in the cache at once.
	 *
	 * @param index the number that makes the message distinct from the others
	 * @return the message text
	 */
	private static String largeText(int index) {
		return index + ":" + "x".repeat(LARGE_TEXT_LENGTH);
	}
}
