package cc.fascinated.fascinatedutils.platform.client.chat;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Restyles game-authored chat while preserving native text styling.
 */
public interface ChatDecorator {
    /**
     * Adds the requested chat decorations.
     *
     * @param message the game-authored message
     * @param timestamp the formatted time, or an empty string to omit it
     * @param duplicateCount the count including this message, with a single message left unmarked
     * @param mention the name to highlight, or an empty string to leave mentions unchanged
     * @param mentionColor the ARGB color for highlighted mentions
     * @return the decorated message
     */
    TextLine decorate(TextLine message, String timestamp, int duplicateCount, String mention, int mentionColor);

    /**
     * Splits the text after the leading sender prefix into runs of one style each, so a translation can be sent run by run.
     *
     * @param original the game-authored message
     * @param prefixLength the number of leading characters kept untranslated
     * @return the text of each run after the prefix, in order, empty when nothing follows the prefix
     */
    List<String> bodyRuns(TextLine original, int prefixLength);

    /**
     * Builds the translated form of a chat message. The leading sender prefix keeps its original styling and text. Each translated
     * run keeps the style of the run it replaces, including its colour, formatting, links and hover. The translated text is
     * followed by a globe marker when one is shown, and hovering the marker shows the original message. Without a marker, each
     * run that has no hover of its own shows the original message on hover. Either way the hover leads with a header naming the
     * detected language, so it is the same tooltip everywhere.
     *
     * @param original the game-authored message that was translated
     * @param prefixLength the number of leading characters of the message kept untranslated
     * @param translatedRuns the translation of each run after the prefix, in the order {@link #bodyRuns} returned them
     * @param showMarker whether the globe marker is appended after the translation
     * @param sourceLanguage the name of the language the message was detected as, in the target language, or null when it is unknown
     * @return the translated message
     */
    TextLine translated(TextLine original, int prefixLength, List<String> translatedRuns, boolean showMarker, @Nullable String sourceLanguage);
}
