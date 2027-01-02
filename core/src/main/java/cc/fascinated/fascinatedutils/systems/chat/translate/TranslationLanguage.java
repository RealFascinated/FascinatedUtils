package cc.fascinated.fascinatedutils.systems.chat.translate;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;

/**
 * The languages chat messages can be translated into. Each constant carries the ISO 639-1 code the translation server expects.
 */
@Getter
public enum TranslationLanguage {
    ENGLISH("en"),
    SPANISH("es"),
    FRENCH("fr"),
    GERMAN("de"),
    PORTUGUESE("pt"),
    ITALIAN("it"),
    DUTCH("nl"),
    POLISH("pl"),
    RUSSIAN("ru"),
    UKRAINIAN("uk"),
    TURKISH("tr"),
    ARABIC("ar"),
    CHINESE("zh-Hans"),
    JAPANESE("ja"),
    KOREAN("ko");

    /**
     * The ISO 639-1 code sent to the translation server as the target language.
     */
    private final String code;

    TranslationLanguage(String code) {
        this.code = code;
    }

    /**
     * Names a language code in this language, using the JDK's locale display names, so a detected language reads in the language
     * the user translates into.
     *
     * @param languageCode the ISO language code the translation server detected, or null when it gave none
     * @return the name of the language in this language, or empty when the code names no language
     */
    public Optional<String> nameOf(@Nullable String languageCode) {
        if (languageCode == null) {
            return Optional.empty();
        }
        String name = Locale.forLanguageTag(languageCode).getDisplayLanguage(Locale.forLanguageTag(code));
        return name.isEmpty() ? Optional.empty() : Optional.of(name);
    }
}
