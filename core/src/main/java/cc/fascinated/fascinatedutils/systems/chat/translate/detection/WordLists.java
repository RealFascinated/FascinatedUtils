package cc.fascinated.fascinatedutils.systems.chat.translate.detection;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Reads the detector's text resources.
 */
class WordLists {
	/**
	 * Loads a resource as lines, skipping blank ones.
	 *
	 * @param resourcePath the path of the resource, relative to this package
	 * @return the trimmed lines in order
	 * @throws IllegalStateException when the resource is missing
	 */
	List<String> load(String resourcePath) {
		try (InputStream stream = WordLists.class.getResourceAsStream(resourcePath)) {
			if (stream == null) {
				throw new IllegalStateException("Missing translation detector resource " + resourcePath);
			}
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
				return reader.lines().map(String::trim).filter((line) -> !line.isEmpty()).toList();
			}
		} catch (IOException exception) {
			throw new UncheckedIOException("Failed to read translation detector resource " + resourcePath, exception);
		}
	}
}
