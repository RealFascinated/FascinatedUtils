package cc.fascinated.fascinatedutils.systems.chat.translate;

import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * The outcome of asking the translation server about one message. A failed request is its own outcome, so a caller can ask
 * again instead of remembering it as if the server had found nothing to show.
 */
public sealed interface TranslationResult permits TranslationResult.Translated, TranslationResult.Untranslated, TranslationResult.Failed {
    /**
     * Returns the translated text when the server answered with one.
     *
     * @return the translated text, or empty when the message should be shown as it was sent
     */
    default Optional<String> translatedText() {
        if (this instanceof Translated translated) {
            return Optional.of(translated.text());
        }
        return Optional.empty();
    }

    /**
     * The server translated the message.
     *
     * @param text       the translated message
     * @param sourceCode the ISO code of the language the server detected in the message, or null when the reply gave none
     */
    record Translated(String text, @Nullable String sourceCode) implements TranslationResult {
    }

    /**
     * The message should be shown as it was sent, because it is already in the target language, is blank or too long, or the
     * server found nothing to show. This outcome is final and may be remembered.
     */
    record Untranslated() implements TranslationResult {
    }

    /**
     * The request could not be answered, because of a network error, a rate limit, a server error or a malformed reply. This
     * outcome is never remembered, so the message is asked about again.
     */
    record Failed() implements TranslationResult {
    }
}
