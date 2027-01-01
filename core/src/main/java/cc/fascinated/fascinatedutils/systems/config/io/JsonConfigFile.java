package cc.fascinated.fascinatedutils.systems.config.io;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Reads a JSON file bundled with the mod as a classpath resource.
 */
@RequiredArgsConstructor
@Slf4j
public class JsonConfigFile {
    private final String resourcePath;

    /**
     * Parses the bundled resource into its root object.
     *
     * @return the root object, or an empty object when the resource is missing, unreadable or not a JSON object
     */
    public JsonObject loadAsJsonObject() {
        try (InputStream stream = JsonConfigFile.class.getResourceAsStream(resourcePath)) {
            if (stream == null) {
                return new JsonObject();
            }
            JsonElement rootElement = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            if (!rootElement.isJsonObject()) {
                return new JsonObject();
            }
            return rootElement.getAsJsonObject();
        } catch (Exception exception) {
            log.warn("Failed to load JSON resource {}: {}", resourcePath, exception.toString());
            return new JsonObject();
        }
    }
}
