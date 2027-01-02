package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reduces a chat message to the words that can say which language it is in. Names, numbers, commands, links, item names and
 * international gaming slang are dropped, because they look the same in every language.
 */
public class MessageTokenizer {
	/**
	 * The most words read from one message. The language is settled long before this.
	 */
	private static final int MAXIMUM_WORDS = 48;
	private static final int MAXIMUM_WORD_LENGTH = 24;
	private static final Pattern LINK_OR_BRACKETED = Pattern.compile("(?i)https?://\\S+|www\\.\\S+|(?:[a-z0-9-]+\\.)+[a-z]{2,}\\b|\\[[^\\]]*]|<[^>\\s]*>");
	/**
	 * Commands, tokens with digits or underscores such as player names and amounts, and text emoticons.
	 */
	private static final Pattern IGNORED_TOKEN = Pattern.compile("\\.?/.*|@.*|[:;=]-?[a-zA-Z]");
	/**
	 * A whitespace-separated token that starts with a dot and a Latin name, such as a player's name written as {@code .Notch}.
	 */
	private static final Pattern LEADING_DOT_NAME = Pattern.compile("\\.\\p{IsLatin}.*");
	private static final Pattern NAME_OR_AMOUNT = Pattern.compile(".*\\p{IsLatin}.*[\\p{Nd}_].*|.*[\\p{Nd}_].*\\p{IsLatin}.*");
	/**
	 * Splits a token at punctuation, so a name or amount glued to a word, such as {@code Ping:17ms}, does not take the word with it.
	 */
	private static final Pattern PIECE_SEPARATOR = Pattern.compile("[^\\p{L}\\p{M}\\p{N}_]+");
	private static final Pattern NON_LATIN = Pattern.compile("[\\p{L}&&[^\\p{IsLatin}]]");
	private static final Pattern NAME_CAPITALS = Pattern.compile("\\p{Ll}\\p{Lu}\\p{Ll}");
	private static final String EAST_ASIAN = "[\\p{IsHan}\\p{IsKatakana}\\p{IsHiragana}\\p{IsHangul}]";
	private static final Pattern WORD_SEPARATOR = Pattern.compile("[^\\p{L}\\p{M}]+"
			+ "|(?<=\\p{IsLatin})(?=" + EAST_ASIAN + ")|(?<=" + EAST_ASIAN + ")(?=\\p{IsLatin})");
	private static final Pattern LAUGHTER = Pattern.compile("[ah]*(ha|he|ah)\\1*[ah]*|(ja){2,}j?|(xa){2,}|(k){3,}|(rs){2,}|x+d+|l+o+l+|lma+o+");
	private static final Pattern STRETCHED = Pattern.compile("(\\p{L})\\1{2,}");

	private final Set<String> neutralWords;
	private final Set<String> interjections;
	private final Set<String> loans;

	/**
	 * Creates a tokenizer.
	 */
	public MessageTokenizer() {
		WordLists wordLists = new WordLists();
		this.neutralWords = new HashSet<>(wordLists.load("neutral.txt"));
		this.loans = new HashSet<>(wordLists.load("loans.txt"));
		this.interjections = new HashSet<>(wordLists.load("interjections.txt"));
	}

	/**
	 * Splits a message into lowercase words that carry language.
	 *
	 * @param text the raw chat message
	 * @return the words in order, possibly with stretched letters such as {@code heyyyy}
	 */
	public List<String> words(String text) {
		List<String> words = new ArrayList<>();
		for (String token : LINK_OR_BRACKETED.matcher(text).replaceAll(" ").split("\\s+")) {
			if (IGNORED_TOKEN.matcher(token).matches() || LEADING_DOT_NAME.matcher(token).matches()) {
				continue;
			}
			String lowercase = keptPieces(token).replace('İ', 'i').toLowerCase(Locale.ROOT);
			for (String word : WORD_SEPARATOR.split(lowercase)) {
				if (word.isEmpty() || words.size() >= MAXIMUM_WORDS) {
					continue;
				}
				if (word.length() > MAXIMUM_WORD_LENGTH) {
					// A sentence written without spaces may be a single token. Keep its script evidence.
					words.add(word.substring(0, MAXIMUM_WORD_LENGTH));
					continue;
				}
				String shortened = shorten(word, "$1");
				if (!neutralWords.contains(word) && !neutralWords.contains(shortened) && !LAUGHTER.matcher(word).matches()) {
					words.add(interjections.contains(shortened) ? shortened : word);
				}
			}
		}
		// A game term borrowed from English says little about the language of the surrounding words.
		if (words.stream().anyMatch(word -> !loans.contains(word))) {
			words.removeIf(loans::contains);
		}
		return words;
	}

	/**
	 * Splits a whitespace-separated token at punctuation and joins the pieces that are not names or amounts with spaces, so the
	 * words around a name or amount survive.
	 *
	 * @param token the token to split
	 * @return the kept pieces joined with single spaces, empty when every piece is a name or amount
	 */
	private String keptPieces(String token) {
		List<String> keptPieces = new ArrayList<>();
		for (String piece : PIECE_SEPARATOR.split(token)) {
			if (!looksLikeNameOrAmount(piece)) {
				keptPieces.add(piece);
			}
		}
		return String.join(" ", keptPieces);
	}

	private boolean looksLikeNameOrAmount(String token) {
		// Embedded numbers or English item names are common in messages written without spaces.
		return !NON_LATIN.matcher(token).find() && (NAME_OR_AMOUNT.matcher(token).matches() || NAME_CAPITALS.matcher(token).find());
	}

	/**
	 * Whether a message is nothing but greetings and interjections, which an English reader never needs translated even
	 * though the language models find them too short to judge. Inside a longer sentence they are ordinary evidence.
	 *
	 * @param words the words of the message
	 * @return true when every word is a greeting or interjection
	 */
	public boolean isOnlyInterjections(List<String> words) {
		return words.stream().allMatch(interjections::contains);
	}

	/**
	 * Shortens letters repeated three or more times.
	 *
	 * @param word        the word to shorten
	 * @param replacement {@code "$1"} to keep one of the repeated letter, or {@code "$1$1"} to keep two
	 * @return the shortened word
	 */
	String shorten(String word, String replacement) {
		return STRETCHED.matcher(word).replaceAll(replacement);
	}
}
