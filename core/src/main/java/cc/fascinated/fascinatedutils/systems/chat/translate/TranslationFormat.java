package cc.fascinated.fascinatedutils.systems.chat.translate;

import lombok.Getter;

/**
 * The markup a translation request's text is sent in. Plain text is sent as it is, while HTML keeps each run of text that
 * shares a style in its own span, so the server keeps the runs apart and the reply can be rebuilt run by run.
 */
@Getter
public enum TranslationFormat {
    /**
     * Plain text with no markup.
     */
    TEXT("text"),
    /**
     * Runs of text, each wrapped in a numbered span.
     */
    HTML("html");

    /**
     * The value of the format field the translation server expects.
     */
    private final String code;

    /**
     * Creates a format.
     *
     * @param code the value of the format field the translation server expects
     */
    TranslationFormat(String code) {
        this.code = code;
    }
}
