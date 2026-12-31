package cc.fascinated.fascinatedutils.common.util;

import lombok.experimental.UtilityClass;

import java.util.regex.Pattern;

@UtilityClass
public class StringUtils {

    private static final Pattern LEGACY_COLOR_PATTERN = Pattern.compile("(?i)[&§][0-9A-FK-OR]");
    private static final Pattern LEGACY_HEX_PATTERN = Pattern.compile("(?i)(?:[&§]x)(?:[&§][0-9A-F]){6}");
    private static final Pattern HASH_HEX_PATTERN = Pattern.compile("(?i)[&§]#[0-9A-F]{6}");

    /**
     * Uppercases the first character of text and leaves the rest unchanged.
     *
     * @param string the text to capitalize, may be null or empty
     * @return the capitalized text, or the input unchanged when it is null or empty
     */
    public static String capitalize(String string) {
        if (string == null || string.isEmpty()) {
            return string;
        }
        int firstCodePoint = string.codePointAt(0);
        int titleCodePoint = Character.toTitleCase(firstCodePoint);
        if (firstCodePoint == titleCodePoint) {
            return string;
        }
        return new String(Character.toChars(titleCodePoint)) + string.substring(Character.charCount(firstCodePoint));
    }

    /**
     * Removes legacy and modern Minecraft color/formatting codes from text.
     */
    public static String stripColors(String string) {
        if (string == null || string.isEmpty()) {
            return "";
        }
        String withoutHex = LEGACY_HEX_PATTERN.matcher(string).replaceAll("");
        String withoutHashHex = HASH_HEX_PATTERN.matcher(withoutHex).replaceAll("");
        return LEGACY_COLOR_PATTERN.matcher(withoutHashHex).replaceAll("");
    }
}
