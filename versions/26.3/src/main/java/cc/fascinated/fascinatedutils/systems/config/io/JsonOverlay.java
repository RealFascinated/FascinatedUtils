package cc.fascinated.fascinatedutils.systems.config.io;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Writes the values this build knows over a stored JSON document, so keys this build does not understand survive a save.
 */
public class JsonOverlay {
    public static final JsonOverlay INSTANCE = new JsonOverlay();

    /**
     * Returns a deep copy of the base object with the known object merged over it. Objects merge key by key, so keys
     * present only in the base are kept. Any other known value replaces the base value, and a known JSON null removes
     * the base key, so a cleared value is not resurrected from the stored document.
     *
     * @param base  the stored document whose unknown keys must survive
     * @param known the values this build writes
     * @return a new object holding the merged result; neither argument is modified
     */
    public JsonObject overlay(JsonObject base, JsonObject known) {
        JsonObject merged = base.deepCopy();
        for (Map.Entry<String, JsonElement> entry : known.entrySet()) {
            String key = entry.getKey();
            JsonElement knownValue = entry.getValue();
            JsonElement baseValue = merged.get(key);
            if (knownValue.isJsonNull()) {
                merged.remove(key);
            } else if (knownValue.isJsonObject() && baseValue != null && baseValue.isJsonObject()) {
                merged.add(key, overlay(baseValue.getAsJsonObject(), knownValue.getAsJsonObject()));
            } else {
                merged.add(key, knownValue.deepCopy());
            }
        }
        return merged;
    }

    /**
     * Reads the stored document at a path. A missing or unparsable file gives an empty object, so the known values are
     * written alone in that case.
     *
     * @param file the file that holds the stored document
     * @return the stored object, or an empty object when there is none
     */
    public JsonObject readStored(Path file) {
        if (!Files.isRegularFile(file)) {
            return new JsonObject();
        }
        try {
            JsonElement element = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
            return element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
        } catch (IOException | JsonParseException exception) {
            return new JsonObject();
        }
    }
}
