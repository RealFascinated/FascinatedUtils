package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

/**
 * A compact word to log-probability map. Only a 32-bit hash of each word is kept, which makes a few hundred thousand words
 * cost a few megabytes at the price of a negligible false match rate.
 */
class WordTable {
	private final int[] hashes;
	private final float[] logProbabilities;

	/**
	 * Creates an empty table.
	 *
	 * @param wordCount the most words that will be added
	 */
	WordTable(int wordCount) {
		int capacity = wordCount * 3 / 2 + 1;
		this.hashes = new int[capacity];
		this.logProbabilities = new float[capacity];
	}

	/**
	 * Adds a word, keeping the earlier value when the word is already present.
	 *
	 * @param word           the word to add
	 * @param logProbability the natural log of the word's probability
	 */
	void add(String word, float logProbability) {
		int hash = hashOf(word);
		int slot = slotOf(hash);
		if (hashes[slot] == 0) {
			hashes[slot] = hash;
			logProbabilities[slot] = logProbability;
		}
	}

	/**
	 * Looks a word up.
	 *
	 * @param word the lowercase word
	 * @return its log-probability, or {@link Float#NaN} when the word is not listed
	 */
	float find(String word) {
		int slot = slotOf(hashOf(word));
		return hashes[slot] == 0 ? Float.NaN : logProbabilities[slot];
	}

	private int slotOf(int hash) {
		int slot = Integer.remainderUnsigned(hash, hashes.length);
		while (hashes[slot] != 0 && hashes[slot] != hash) {
			slot = (slot + 1) % hashes.length;
		}
		return slot;
	}

	private static int hashOf(String word) {
		long hash = 0xcbf29ce484222325L;
		for (int i = 0; i < word.length(); i++) {
			hash = (hash ^ word.charAt(i)) * 0x100000001b3L;
		}
		// Zero marks an empty slot.
		int folded = (int) (hash ^ (hash >>> 32));
		return folded == 0 ? 1 : folded;
	}
}
