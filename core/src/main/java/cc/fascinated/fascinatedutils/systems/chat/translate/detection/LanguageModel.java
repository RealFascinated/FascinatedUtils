package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

import java.text.Normalizer;
import java.util.List;
import java.util.regex.Pattern;

/**
 * How likely each word is in one language: its frequency when the word list has it, and its spelling when it does not.
 */
class LanguageModel {
	/**
	 * The share of probability given to spelling rather than the word list.
	 */
	private static final double SPELLING_WEIGHT = 0.05;
	private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");

	private final WordTable words;
	private final CharacterModel spelling = new CharacterModel();

	/**
	 * Builds the model from a word list.
	 *
	 * @param rankedWords the language's words, most frequent first
	 * @param foldAccents whether people of this language often type without accents, so the plain spelling counts too
	 */
	LanguageModel(List<String> rankedWords, boolean foldAccents) {
		this.words = new WordTable(rankedWords.size() * (foldAccents ? 2 : 1));
		// Word frequency follows Zipf's law, so the rank alone gives a good estimate and no counts need shipping.
		double harmonicSum = Math.log(rankedWords.size() / 2.7 + 1);
		for (int rank = 0; rank < rankedWords.size(); rank++) {
			String word = rankedWords.get(rank);
			words.add(word, (float) -Math.log((rank + 2.7) * harmonicSum));
			spelling.add(word);
		}
		if (foldAccents) {
			for (int rank = 0; rank < rankedWords.size(); rank++) {
				String folded = withoutAccents(rankedWords.get(rank));
				if (!folded.equals(rankedWords.get(rank))) {
					words.add(folded, (float) -Math.log((rank + 2.7) * harmonicSum * 2));
				}
			}
		}
	}

	/**
	 * Returns the log-probability the word list gives a word.
	 *
	 * @param word the lowercase word
	 * @return the log-probability, or {@link Float#NaN} when the list does not have the word
	 */
	float listedLogProbability(String word) {
		return words.find(word);
	}

	/**
	 * Returns how likely a word is in this language, listed or not.
	 *
	 * @param word the lowercase word
	 * @return the natural log of the word's probability
	 */
	double logProbability(String word) {
		float listed = words.find(word);
		double spelled = SPELLING_WEIGHT * Math.exp(spelling.logProbability(word));
		if (Float.isNaN(listed)) {
			return Math.log(spelled + 1e-30);
		}
		return Math.log((1 - SPELLING_WEIGHT) * Math.exp(listed) + spelled);
	}

	private static String withoutAccents(String word) {
		String decomposed = Normalizer.normalize(word, Normalizer.Form.NFD);
		return COMBINING_MARKS.matcher(decomposed).replaceAll("").replace('ł', 'l').replace('ı', 'i').replace('ø', 'o').replace("ß", "ss");
	}
}
