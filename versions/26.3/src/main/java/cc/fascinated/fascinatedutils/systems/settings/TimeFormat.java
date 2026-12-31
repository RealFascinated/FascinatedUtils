package cc.fascinated.fascinatedutils.systems.settings;

import cc.fascinated.fascinatedutils.platform.environment.Translator;
import lombok.Getter;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * The global clock notation used wherever Alumite shows a time of day.
 */
@Getter
public enum TimeFormat {
    TWENTY_FOUR_HOUR("alumite.setting.time_format.twenty_four_hour", "HH:mm", "HH:mm:ss"),
    TWELVE_HOUR("alumite.setting.time_format.twelve_hour", "h:mm a", "h:mm:ss a");

    private final String translationKey;
    /**
     * The time-of-day pattern without seconds, e.g. {@code HH:mm}.
     */
    private final String pattern;
    /**
     * The time-of-day pattern including seconds, e.g. {@code HH:mm:ss}.
     */
    private final String patternWithSeconds;
    private final DateTimeFormatter formatter;

    TimeFormat(String translationKey, String pattern, String patternWithSeconds) {
        this.translationKey = translationKey;
        this.pattern = pattern;
        this.patternWithSeconds = patternWithSeconds;
        this.formatter = DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH);
    }

    /**
     * Resolves the localized label for this format.
     *
     * @return the translated display name
     */
    public String displayName(Translator translator) {
        return translator.translate(translationKey);
    }

    /**
     * Formats a time of day in this notation.
     *
     * @param time the time to format
     * @return the formatted time, e.g. {@code 14:05} or {@code 2:05 PM}
     */
    public String format(LocalTime time) {
        return formatter.format(time);
    }
}
