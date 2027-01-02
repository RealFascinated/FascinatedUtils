package cc.fascinated.fascinatedutils.systems.chat.translate;

import cc.fascinated.fascinatedutils.systems.chat.translate.detection.MessageTokenizer;
import cc.fascinated.fascinatedutils.systems.chat.translate.detection.WordModelMatcher;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Decides, without calling the translation server, whether a chat message is already written in the target language. Only
 * confident cases are skipped: a message that is not recognised is sent, because the server ignores translations that match
 * the target anyway and the cost of an extra request is small.
 */
public class LocalLanguageDetector {
	/**
	 * Letters that only Russian uses among Cyrillic, which rules Ukrainian out.
	 */
	private static final String RUSSIAN_ONLY_LETTERS = "ыэъё";
	/**
	 * Letters that only Ukrainian uses among Cyrillic, which rules Russian out.
	 */
	private static final String UKRAINIAN_ONLY_LETTERS = "іїєґ";
	/**
	 * The share of a message's words or letters that must match a language before the message counts as that language.
	 */
	private static final double MINIMUM_MATCH_SHARE = 0.6;
	/**
	 * Guards the lazily loaded {@link #models} so the first check loads them exactly once.
	 */
	private final Object modelsLock = new Object();
	/**
	 * The word lists and spelling models, loaded on the first check. Guarded by {@link #modelsLock}.
	 */
	private Models models;

	/**
	 * Checks whether a message is already in the target language, so it does not need translating. The first call loads the
	 * detection models, which takes a noticeable amount of time, so callers on a latency-sensitive thread should use
	 * {@link #isAlreadyInAsync(String, TranslationLanguage)} instead.
	 *
	 * @param text   the chat message to check
	 * @param target the language the message would be translated into
	 * @return {@code true} when the message has no words that carry language, or is confidently in the target language
	 */
	public boolean isAlreadyIn(String text, TranslationLanguage target) {
		Models loadedModels = loadModels();
		MessageTokenizer tokenizer = loadedModels.tokenizer();
		WordModelMatcher wordModelMatcher = loadedModels.wordModelMatcher();
		List<String> words = tokenizer.words(text);
		if (words.isEmpty() || target == TranslationLanguage.ENGLISH && tokenizer.isOnlyInterjections(words)) {
			return true;
		}
		return switch (target) {
			case ARABIC, CHINESE, JAPANESE, KOREAN -> isScriptMatch(words, target);
			case RUSSIAN -> isMostly(words, Character.UnicodeScript.CYRILLIC)
					&& !containsAnyLetter(words, UKRAINIAN_ONLY_LETTERS)
					&& wordModelMatcher.matches(words, target);
			case UKRAINIAN -> isMostly(words, Character.UnicodeScript.CYRILLIC)
					&& !containsAnyLetter(words, RUSSIAN_ONLY_LETTERS)
					&& wordModelMatcher.matches(words, target);
			default -> isMostly(words, Character.UnicodeScript.LATIN) && wordModelMatcher.matches(words, target);
		};
	}

	/**
	 * Checks whether a message is already in the target language on a background thread, so the first check, which loads the
	 * models, never blocks the caller.
	 *
	 * @param text   the chat message to check
	 * @param target the language the message would be translated into
	 * @return a future completing with the same result as {@link #isAlreadyIn(String, TranslationLanguage)}
	 */
	public CompletableFuture<Boolean> isAlreadyInAsync(String text, TranslationLanguage target) {
		return CompletableFuture.supplyAsync(() -> isAlreadyIn(text, target));
	}

	/**
	 * Returns the detection models, loading them on first use. Loading reads the word lists and classifier resources, so it
	 * happens once and every later check shares the result.
	 *
	 * @return the loaded models
	 */
	private Models loadModels() {
		synchronized (modelsLock) {
			if (models == null) {
				MessageTokenizer tokenizer = new MessageTokenizer();
				models = new Models(tokenizer, new WordModelMatcher(tokenizer));
			}
			return models;
		}
	}

	/**
	 * The detection models that are expensive to build and are shared by every check.
	 *
	 * @param tokenizer        the tokenizer that splits messages into words
	 * @param wordModelMatcher the matcher that tells languages sharing a script apart
	 */
	private record Models(MessageTokenizer tokenizer, WordModelMatcher wordModelMatcher) {
	}

	/**
	 * Checks the script before comparing words. Latin game terms are common in other scripts, so even a short
	 * non-Latin phrase should prevent the Latin model from deciding the language.
	 *
	 * @param words  the content words of the message
	 * @param script the script to measure
	 * @return {@code true} when enough letters are in the script
	 */
	private static boolean isMostly(List<String> words, Character.UnicodeScript script) {
		long letterCount = words.stream().flatMapToInt(String::codePoints).filter(Character::isLetter).count();
		long scriptCount = words.stream().flatMapToInt(String::codePoints)
				.filter((codePoint) -> Character.isLetter(codePoint) && Character.UnicodeScript.of(codePoint) == script)
				.count();
		return script == Character.UnicodeScript.LATIN ? letterCount == scriptCount : scriptCount >= MINIMUM_MATCH_SHARE * letterCount;
	}

	/**
	 * Checks a message by the script its letters use, for the languages that no other target shares a script with.
	 *
	 * @param words  the content words of the message
	 * @param target the non-Latin language the message would be translated into
	 * @return {@code true} when the letters are mostly the target's script
	 */
	private static boolean isScriptMatch(List<String> words, TranslationLanguage target) {
		Map<Character.UnicodeScript, Integer> scriptCounts = new EnumMap<>(Character.UnicodeScript.class);
		int letterCount = 0;
		for (String word : words) {
			for (int codePoint : word.codePoints().toArray()) {
				if (!Character.isLetter(codePoint)) {
					continue;
				}
				letterCount++;
				scriptCounts.merge(Character.UnicodeScript.of(codePoint), 1, Integer::sum);
			}
		}
		if (letterCount == 0) {
			return false;
		}
		boolean hasKana = scriptCounts.getOrDefault(Character.UnicodeScript.HIRAGANA, 0)
				+ scriptCounts.getOrDefault(Character.UnicodeScript.KATAKANA, 0) > 0;
		return switch (target) {
			case ARABIC -> share(scriptCounts, letterCount, Character.UnicodeScript.ARABIC) >= MINIMUM_MATCH_SHARE;
			case KOREAN -> share(scriptCounts, letterCount, Character.UnicodeScript.HANGUL) >= MINIMUM_MATCH_SHARE;
			// Kana only appear in Japanese, so they are required for Japanese and rule out Chinese.
			case JAPANESE -> hasKana && kanaAndKanjiShare(scriptCounts, letterCount) >= MINIMUM_MATCH_SHARE;
			case CHINESE -> !hasKana && share(scriptCounts, letterCount, Character.UnicodeScript.HAN) >= MINIMUM_MATCH_SHARE;
			default -> false;
		};
	}

	/**
	 * Returns how much of a message's letters are in one script.
	 *
	 * @param scriptCounts the letter count for each script
	 * @param letterCount  the total number of letters
	 * @param script       the script to measure
	 * @return the fraction of letters in that script, from 0 to 1
	 */
	private static double share(Map<Character.UnicodeScript, Integer> scriptCounts, int letterCount, Character.UnicodeScript script) {
		return scriptCounts.getOrDefault(script, 0) / (double) letterCount;
	}

	/**
	 * Returns how much of a message's letters are kana or kanji, which together make up Japanese text.
	 *
	 * @param scriptCounts the letter count for each script
	 * @param letterCount  the total number of letters
	 * @return the fraction of letters in hiragana, katakana or Han, from 0 to 1
	 */
	private static double kanaAndKanjiShare(Map<Character.UnicodeScript, Integer> scriptCounts, int letterCount) {
		return share(scriptCounts, letterCount, Character.UnicodeScript.HIRAGANA)
				+ share(scriptCounts, letterCount, Character.UnicodeScript.KATAKANA)
				+ share(scriptCounts, letterCount, Character.UnicodeScript.HAN);
	}

	/**
	 * Checks whether any word contains one of the given letters.
	 *
	 * @param words   the content words of the message
	 * @param letters the letters to look for
	 * @return {@code true} when at least one letter appears in at least one word
	 */
	private static boolean containsAnyLetter(List<String> words, String letters) {
		return words.stream().anyMatch((word) -> word.codePoints().anyMatch((codePoint) -> letters.indexOf(codePoint) >= 0));
	}
}
