package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

import cc.fascinated.fascinatedutils.systems.chat.translate.TranslationLanguage;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.IntPredicate;

/**
 * Scores every sentence of a labelled set against every target language, so that
 * {@code calibrate_thresholds.py} can choose the thresholds.
 * <p>
 * Each argument is a set prefix: {@code <prefix>.tsv} holds {@code language<TAB>source<TAB>text} rows
 * and {@code <out>/<name>.scores} receives one line per row and target language. The network is read
 * from the file named by the {@code classifier} system property, so the scores come from the weights
 * being calibrated rather than from whatever classifier is on the classpath.
 */
public class Study {
	/**
	 * Scores each set named on the command line.
	 *
	 * @param setPrefixes the set prefixes to score
	 * @throws IOException when a set or the classifier cannot be read, or a score file cannot be written
	 */
	public static void main(String[] setPrefixes) throws IOException {
		String outputDirectory = System.getProperty("out");
		SkipClassifier classifier = new SkipClassifier(Files.readAllLines(Path.of(System.getProperty("classifier"))));
		MessageTokenizer tokenizer = new MessageTokenizer();
		FeatureExtractor extractor = new FeatureExtractor(tokenizer);
		for (String setPrefix : setPrefixes) {
			Path scorePath = Path.of(outputDirectory, Path.of(setPrefix).getFileName() + ".scores");
			List<String> rows = Files.readAllLines(Path.of(setPrefix + ".tsv"));
			try (PrintWriter output = new PrintWriter(scorePath.toFile())) {
				for (int rowIndex = 0; rowIndex < rows.size(); rowIndex++) {
					String[] columns = rows.get(rowIndex).split("\t", 3);
					List<String> words = tokenizer.words(columns[2]);
					for (ModelLanguage language : ModelLanguage.values()) {
						TranslationLanguage target = language.getTranslationLanguage();
						if (target == null) {
							continue;
						}
						// The production skip decision is not recomputed here; calibration never reads this column.
						boolean skip = false;
						double score = -99;
						float[] features = new float[FeatureExtractor.FEATURE_COUNT];
						if (!words.isEmpty() && words.stream().flatMapToInt(String::codePoints)
								.anyMatch((codePoint) -> Character.UnicodeScript.of(codePoint) == language.getScript())) {
							features = extractor.features(words, language);
							score = classifier.score(features);
						}
						output.print(rowIndex + " " + columns[0] + " " + columns[1] + " " + language.getCode() + " " + (skip ? 1 : 0)
								+ " " + score + " " + words.size());
						for (float feature : features) {
							output.print(" " + feature);
						}
						boolean forced = words.isEmpty() || target == TranslationLanguage.ENGLISH && tokenizer.isOnlyInterjections(words);
						output.println(" " + (forced ? 1 : 0) + " " + (scriptMatches(words, language) ? 1 : 0));
					}
				}
			}
		}
	}

	/**
	 * Checks that the words are written in the script of the language and that enough letters match it.
	 *
	 * @param words the tokenised message
	 * @param language the language being scored
	 * @return {@code true} when the message is plausibly written in that language's script
	 */
	static boolean scriptMatches(List<String> words, ModelLanguage language) {
		long letterCount = countCodePoints(words, Character::isLetter);
		long matchingLetterCount = countCodePoints(words,
				(codePoint) -> Character.isLetter(codePoint) && Character.UnicodeScript.of(codePoint) == language.getScript());
		if (language.getScript() == Character.UnicodeScript.LATIN) {
			return letterCount == matchingLetterCount && letterCount > 0;
		}
		String joined = String.join(" ", words);
		if (language == ModelLanguage.RUSSIAN && joined.chars().anyMatch((codePoint) -> "іїєґ".indexOf(codePoint) >= 0)) {
			return false;
		}
		if (language == ModelLanguage.UKRAINIAN && joined.chars().anyMatch((codePoint) -> "ыэъё".indexOf(codePoint) >= 0)) {
			return false;
		}
		return letterCount > 0 && matchingLetterCount >= 0.6 * letterCount;
	}

	/**
	 * Checks whether more than half of the characters of the words are written in the script. The rows of the
	 * feature dump use this to pick the target languages whose script the message is written in.
	 *
	 * @param words the tokenised message
	 * @param script the script to look for
	 * @return {@code true} when the script covers more than half of the characters
	 */
	static boolean isMostlyScript(List<String> words, Character.UnicodeScript script) {
		long scriptCount = countCodePoints(words, (codePoint) -> Character.UnicodeScript.of(codePoint) == script);
		int characterCount = words.stream().mapToInt(String::length).sum();
		return scriptCount * 2 > characterCount;
	}

	/**
	 * Counts the code points of the words that pass a test.
	 *
	 * @param words the tokenised message
	 * @param test the test each code point must pass
	 * @return the number of code points that pass
	 */
	private static long countCodePoints(List<String> words, IntPredicate test) {
		return words.stream().flatMapToInt(String::codePoints).filter(test).count();
	}
}
