package cc.fascinated.fascinatedutils.systems.chat.translate;

import lombok.Getter;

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
}
