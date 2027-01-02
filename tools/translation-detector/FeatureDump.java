package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

import java.io.PrintWriter;
import java.nio.file.*;
import java.util.*;

/** Reads rows "language<TAB>message" and writes, for every word-list target, the label and features. */
public class FeatureDump {
	/**
	 * Writes one feature row per message and word-list target whose script the message is written in.
	 *
	 * @param arguments the labelled set to read, then the file to write
	 * @throws Exception when the set cannot be read or the output cannot be written
	 */
	public static void main(String[] arguments) throws Exception {
		MessageTokenizer tokenizer = new MessageTokenizer();
		FeatureExtractor extractor = new FeatureExtractor(tokenizer);
		try (PrintWriter output = new PrintWriter(arguments[1])) {
			int rowIndex = 0;
			for (String line : Files.readAllLines(Path.of(arguments[0]))) {
				String[] columns = line.split("\t", 2);
				List<String> words = tokenizer.words(columns[1]);
				rowIndex++;
				if (words.isEmpty()) {
					continue;
				}
				boolean cyrillic = Study.isMostlyScript(words, Character.UnicodeScript.CYRILLIC);
				boolean latin = Study.isMostlyScript(words, Character.UnicodeScript.LATIN);
				for (ModelLanguage target : ModelLanguage.values()) {
					if (target.getTranslationLanguage() == null) {
						continue;
					}
					if (target.getScript() == Character.UnicodeScript.LATIN ? !latin : !cyrillic) {
						continue;
					}
					StringBuilder builder = new StringBuilder(rowIndex + " " + columns[0] + " " + target.getCode());
					for (float value : extractor.features(words, target)) {
						builder.append(' ').append(value);
					}
					output.println(builder);
				}
			}
		}
	}
}
