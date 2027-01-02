package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Turns a message's words into the numbers the classifier weighs: how well the target language explains the words compared
 * with every other language written in the same script.
 */
class FeatureExtractor {
	/**
	 * The number of values {@link #features} returns.
	 */
	static final int FEATURE_COUNT = 21;
	/**
	 * Where {@link #features} puts the share of words that are listed in the target language.
	 */
	static final int TARGET_LISTED_SHARE_INDEX = 3;
	/**
	 * Listed words at least this probable are among a language's few hundred most common.
	 */
	private static final double COMMON_WORD_LOG_PROBABILITY = -8;
	// Just below the probability of the least frequent listed word, including accent-folded variants.
	private static final double UNLISTED_LOG_PROBABILITY = -14;

	private final Map<ModelLanguage, LanguageModel> models = new EnumMap<>(ModelLanguage.class);
	private final MessageTokenizer tokenizer;

	/**
	 * Loads every language model.
	 *
	 * @param tokenizer the tokenizer that produced the words, used to undo stretched letters
	 */
	FeatureExtractor(MessageTokenizer tokenizer) {
		this.tokenizer = tokenizer;
		WordLists wordLists = new WordLists();
		for (ModelLanguage language : ModelLanguage.values()) {
			boolean foldAccents = language.getScript() == Character.UnicodeScript.LATIN && language.getTranslationLanguage() != null;
			models.put(language, new LanguageModel(wordLists.load("words/" + language.getCode() + ".txt"), foldAccents));
		}
	}

	/**
	 * Measures how much a message looks like the target language.
	 *
	 * @param words  the content words of the message, not empty
	 * @param target the language the message would be translated into
	 * @return {@link #FEATURE_COUNT} values
	 */
	float[] features(List<String> words, ModelLanguage target) {
		List<ModelLanguage> candidates = new ArrayList<>();
		for (ModelLanguage language : ModelLanguage.values()) {
			if (language.getScript() == target.getScript()) {
				candidates.add(language);
			}
		}
		double[] totals = new double[candidates.size()];
		int[] listedCounts = new int[candidates.size()];
		int targetIndex = candidates.indexOf(target);
		int wordCount = words.size();
		int letterCount = 0;
		int commonInTarget = 0;
		int onlyElsewhere = 0;
		double worstMargin = Double.MAX_VALUE;
		double lostMargin = 0;
		double bestListedMargin = Double.NEGATIVE_INFINITY;
		double worstListedMargin = Double.POSITIVE_INFINITY;
		double strongestTarget = UNLISTED_LOG_PROBABILITY;
		double strongestOther = UNLISTED_LOG_PROBABILITY;
		int englishCount = 0;
		for (String word : words) {
			String spelling = knownSpelling(word, candidates);
			letterCount += spelling.length();
			double targetScore = 0;
			double targetListed = UNLISTED_LOG_PROBABILITY;
			double otherListed = UNLISTED_LOG_PROBABILITY;
			double bestOther = -Double.MAX_VALUE;
			for (int index = 0; index < candidates.size(); index++) {
				LanguageModel model = models.get(candidates.get(index));
				double score = model.logProbability(spelling);
				float listed = model.listedLogProbability(spelling);
				totals[index] += score;
				if (!Float.isNaN(listed)) {
					listedCounts[index]++;
					if (candidates.get(index) == ModelLanguage.ENGLISH) {
						englishCount++;
					}
					if (index == targetIndex) {
						targetListed = listed;
					} else {
						otherListed = Math.max(otherListed, listed);
					}
				}
				if (index == targetIndex) {
					targetScore = score;
				} else {
					bestOther = Math.max(bestOther, score);
				}
			}
			if (targetListed > COMMON_WORD_LOG_PROBABILITY) {
				commonInTarget++;
			}
			if (targetListed == UNLISTED_LOG_PROBABILITY && otherListed > COMMON_WORD_LOG_PROBABILITY) {
				onlyElsewhere++;
			}
			// Keep frequency evidence separate from spelling. One distinctive word can outweigh an unfamiliar name.
			bestListedMargin = Math.max(bestListedMargin, targetListed - otherListed);
			worstListedMargin = Math.min(worstListedMargin, targetListed - otherListed);
			strongestTarget = Math.max(strongestTarget, targetListed);
			strongestOther = Math.max(strongestOther, otherListed);
			worstMargin = Math.min(worstMargin, targetScore - bestOther);
			lostMargin += Math.max(0, bestOther - targetScore);
		}
		double bestMain = -Double.MAX_VALUE;
		double bestBackground = -Double.MAX_VALUE;
		int mostListedElsewhere = 0;
		for (int index = 0; index < candidates.size(); index++) {
			if (index == targetIndex) {
				continue;
			}
			if (candidates.get(index).getTranslationLanguage() != null) {
				bestMain = Math.max(bestMain, totals[index]);
			} else {
				bestBackground = Math.max(bestBackground, totals[index]);
			}
			mostListedElsewhere = Math.max(mostListedElsewhere, listedCounts[index]);
		}
		double mainMargin = totals[targetIndex] - bestMain;
		double backgroundMargin = bestBackground == -Double.MAX_VALUE ? mainMargin : totals[targetIndex] - bestBackground;
		double targetListedShare = listedCounts[targetIndex] / (double) wordCount;
		double otherListedShare = mostListedElsewhere / (double) wordCount;
		return new float[]{
				(float) (clamp(mainMargin / wordCount, 8) / 4),
				(float) (clamp(mainMargin, 24) / 8),
				(float) (clamp(backgroundMargin / wordCount, 8) / 4),
				(float) targetListedShare,
				(float) (commonInTarget / (double) wordCount),
				(float) (onlyElsewhere / (double) wordCount),
				(float) (targetListedShare - otherListedShare),
				(float) (clamp(worstMargin, 12) / 6),
				(float) (Math.min(12, lostMargin / wordCount) / 3),
				(float) (totals[targetIndex] / (letterCount + wordCount) / 2),
				(float) (Math.log1p(wordCount) / 2),
				(float) (Math.log1p(letterCount) / 3),
				wordCount == 1 ? 1 : 0,
				target == ModelLanguage.ENGLISH ? 1 : 0,
				target == ModelLanguage.TURKISH ? 1 : 0,
				(float) bestListedMargin,
				(float) worstListedMargin,
				(float) strongestTarget,
				(float) strongestOther,
				englishCount / (float) wordCount,
				target.getScript() == Character.UnicodeScript.CYRILLIC ? 1 : 0
		};
	}

	/**
	 * Undoes stretched letters, so {@code heyyyy} is read as {@code hey}.
	 */
	private String knownSpelling(String word, List<ModelLanguage> candidates) {
		String doubled = tokenizer.shorten(word, "$1$1");
		if (doubled.equals(word)) {
			return word;
		}
		for (ModelLanguage language : candidates) {
			if (!Float.isNaN(models.get(language).listedLogProbability(doubled))) {
				return doubled;
			}
		}
		return tokenizer.shorten(word, "$1");
	}

	private static double clamp(double value, double limit) {
		return Math.max(-limit, Math.min(limit, value));
	}
}
