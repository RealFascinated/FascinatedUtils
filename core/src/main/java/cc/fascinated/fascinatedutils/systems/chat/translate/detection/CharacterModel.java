package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

/**
 * A character trigram model of one language, built from its word list. It gives a probability to words the list does not
 * have, so that inflections, typos and names still lean towards the language whose spelling they follow.
 */
class CharacterModel {
	private static final int TRIGRAM_BITS = 15;
	private static final int BIGRAM_BITS = 12;
	/**
	 * The assumed alphabet size, which sets the probability of a letter the language never uses.
	 */
	private static final double ALPHABET_SIZE = 60;
	private static final char BOUNDARY = ' ';

	private final float[] trigrams = new float[1 << TRIGRAM_BITS];
	private final float[] trigramContexts = new float[1 << BIGRAM_BITS];
	private final float[] bigrams = new float[1 << BIGRAM_BITS];
	private final float[] bigramContexts = new float[1 << BIGRAM_BITS];
	private final float[] unigrams = new float[1 << BIGRAM_BITS];
	private float letterCount;

	/**
	 * Counts the letter sequences of one word.
	 *
	 * @param word the lowercase word
	 */
	void add(String word) {
		char first = BOUNDARY;
		char second = BOUNDARY;
		for (int i = 0; i <= word.length(); i++) {
			char third = i == word.length() ? BOUNDARY : word.charAt(i);
			trigrams[index(first, second, third, TRIGRAM_BITS)]++;
			trigramContexts[index(first, second, (char) 0, BIGRAM_BITS)]++;
			bigrams[index(second, third, (char) 1, BIGRAM_BITS)]++;
			bigramContexts[index(second, (char) 0, (char) 2, BIGRAM_BITS)]++;
			unigrams[index(third, (char) 0, (char) 3, BIGRAM_BITS)]++;
			letterCount++;
			first = second;
			second = third;
		}
	}

	/**
	 * Estimates how likely the language is to spell a word, interpolating trigrams with shorter sequences.
	 *
	 * @param word the lowercase word
	 * @return the natural log of the word's probability
	 */
	double logProbability(String word) {
		double total = 0;
		char first = BOUNDARY;
		char second = BOUNDARY;
		for (int i = 0; i <= word.length(); i++) {
			char third = i == word.length() ? BOUNDARY : word.charAt(i);
			double probability = 0.01 / ALPHABET_SIZE
					+ 0.09 * unigrams[index(third, (char) 0, (char) 3, BIGRAM_BITS)] / letterCount
					+ 0.25 * ratio(bigrams[index(second, third, (char) 1, BIGRAM_BITS)],
					bigramContexts[index(second, (char) 0, (char) 2, BIGRAM_BITS)])
					+ 0.65 * ratio(trigrams[index(first, second, third, TRIGRAM_BITS)],
					trigramContexts[index(first, second, (char) 0, BIGRAM_BITS)]);
			total += Math.log(probability);
			first = second;
			second = third;
		}
		return total;
	}

	private static double ratio(float count, float contextCount) {
		return contextCount == 0 ? 0 : Math.min(1, count / contextCount);
	}

	private static int index(char first, char second, char third, int bits) {
		long packed = ((long) first << 32) | ((long) second << 16) | third;
		return (int) ((packed * 0x9E3779B97F4A7C15L) >>> (64 - bits));
	}
}
