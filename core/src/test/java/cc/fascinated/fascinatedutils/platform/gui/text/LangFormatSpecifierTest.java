package cc.fascinated.fascinatedutils.platform.gui.text;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Guards the English lang file against format specifiers that Minecraft does not substitute. Minecraft rewrites
 * {@code %d} to {@code %s} when it loads a language, so a value using {@code %d} renders as a format error in game.
 */
public class LangFormatSpecifierTest {

    /**
     * Matches every {@code %} in a lang value. Group 1 is the specifier after it, or is absent when it is not one of the
     * allowed forms: {@code %%}, {@code %s} or {@code %n$s}.
     */
    private static final Pattern PERCENT_SEQUENCE = Pattern.compile("%(%|s|\\d+\\$s)?");

    /**
     * Reads the English lang file from the common module, which is not on this module's test classpath.
     * Gradle runs tests from the core project directory, so the path is relative to it.
     */
    private static final Path EN_US_LANG_FILE = Path.of("../common/src/main/resources/assets/alumite/lang/en_us.json");

    /**
     * Lists every lang entry whose value uses a format specifier other than {@code %s}, {@code %n$s} or {@code %%}.
     *
     * @throws IOException when the lang file cannot be read
     */
    @Test
    public void everyLangValueUsesOnlySupportedFormatSpecifiers() throws IOException {
        JsonObject langEntries = JsonParser.parseString(Files.readString(EN_US_LANG_FILE, StandardCharsets.UTF_8)).getAsJsonObject();
        List<String> unsupportedEntries = new ArrayList<>();
        for (Map.Entry<String, JsonElement> langEntry : langEntries.entrySet()) {
            String value = langEntry.getValue().getAsString();
            Matcher percentMatcher = PERCENT_SEQUENCE.matcher(value);
            while (percentMatcher.find()) {
                if (percentMatcher.group(1) == null) {
                    unsupportedEntries.add(langEntry.getKey() + " = \"" + value + "\"");
                    break;
                }
            }
        }
        Assertions.assertEquals(List.of(), unsupportedEntries, "Lang values must use only %s, %n$s or %% format specifiers");
    }
}
