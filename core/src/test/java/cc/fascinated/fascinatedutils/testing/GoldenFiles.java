package cc.fascinated.fascinatedutils.testing;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Assertions;

/**
 * Loads the golden files that tests compare their written output against.
 */
public class GoldenFiles {

    /**
     * Reads a golden file from the test resources as text.
     *
     * @param directory the resource directory the file lives in, ending with a slash
     * @param name the file name inside the directory
     * @return the golden file content
     * @throws IOException if the resource cannot be read
     */
    public static String read(String directory, String name) throws IOException {
        try (InputStream stream = GoldenFiles.class.getClassLoader().getResourceAsStream(directory + name)) {
            Assertions.assertNotNull(stream, "missing golden " + name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
