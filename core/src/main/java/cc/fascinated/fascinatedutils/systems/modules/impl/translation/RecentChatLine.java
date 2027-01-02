package cc.fascinated.fascinatedutils.systems.modules.impl.translation;

import cc.fascinated.fascinatedutils.platform.gui.text.TextLine;
import cc.fascinated.fascinatedutils.systems.chat.translate.HtmlRuns;
import cc.fascinated.fascinatedutils.systems.chat.translate.SpacedRuns;
import cc.fascinated.fascinatedutils.systems.modules.impl.chat.ChatModule;
import lombok.Getter;

import java.util.List;
import java.util.Optional;

/**
 * A chat line that is shown and may still need translating. It keeps the decorations it was shown with, so a translation can
 * replace it later, even when it arrived while translation was off. The first caller to claim it owns the one translation
 * request for it, so a line is never translated twice.
 */
@Getter
public class RecentChatLine {
    /**
     * The message as the game sent it, whose text is translated.
     */
    private final TextLine original;
    /**
     * The line the chat stored, which is the line a translation replaces.
     */
    private final TextLine shown;
    /**
     * The decorations the shown line had, re-applied to the translation.
     */
    private final ChatModule.Decoration decoration;
    /**
     * The number of leading characters kept untranslated, which is the sender prefix.
     */
    private final int prefixLength;
    /**
     * The text after the sender prefix, split into runs of one style each. A body with several runs is sent as HTML so each run
     * keeps its own style.
     */
    private final List<String> bodyRuns;
    /**
     * Reads the HTML reply of a body with several runs.
     */
    private final HtmlRuns htmlRuns = new HtmlRuns();
    /**
     * Sends the runs with their spaces and puts each translated run back with its own spaces and style.
     */
    private final SpacedRuns spacedRuns = new SpacedRuns();
    /**
     * Whether a translation request has been started for this line.
     */
    private boolean translationClaimed;

    /**
     * Creates a record of a shown chat line.
     *
     * @param original     the message as the game sent it
     * @param shown        the line the chat stored
     * @param decoration   the decorations the shown line had
     * @param prefixLength the number of leading characters kept untranslated
     * @param bodyRuns     the text after the sender prefix, split into runs of one style each
     */
    private RecentChatLine(TextLine original, TextLine shown, ChatModule.Decoration decoration, int prefixLength, List<String> bodyRuns) {
        this.original = original;
        this.shown = shown;
        this.decoration = decoration;
        this.prefixLength = prefixLength;
        this.bodyRuns = bodyRuns;
    }

    /**
     * Records a shown chat line with the text split into the sender prefix and the body that is translated.
     *
     * @param original     the message as the game sent it
     * @param shown        the line the chat stored
     * @param decoration   the decorations the shown line had
     * @param prefixLength the number of leading characters kept untranslated, which is the sender prefix
     * @param bodyRuns     the text after the sender prefix, split into runs of one style each
     * @return the record of the line
     */
    public static RecentChatLine of(TextLine original, TextLine shown, ChatModule.Decoration decoration, int prefixLength, List<String> bodyRuns) {
        return new RecentChatLine(original, shown, decoration, prefixLength, bodyRuns);
    }

    /**
     * Reads the translation of the body from a reply, so each run gets its own translated text. A body with one run takes the
     * reply as it is. A body with several runs needs the reply to hold a span for every run, and otherwise the line keeps its
     * original text.
     *
     * @param translatedBody the translated text the translator replied with, which is HTML for a body with several runs
     * @return the translated text of each run in order, or empty when the reply does not hold every run or repeats the body's text
     */
    public Optional<List<String>> translatedRuns(String translatedBody) {
        if (bodyRuns.isEmpty()) {
            return Optional.empty();
        }
        Optional<List<String>> translatedRuns = bodyRuns.size() == 1
                ? Optional.of(List.of(translatedBody))
                : htmlRuns.parse(translatedBody, spacedRuns.sentTexts(bodyRuns).size())
                .map((sentRuns) -> spacedRuns.restore(bodyRuns, sentRuns));
        // A reply that repeats the body's visible text changes nothing, so the line keeps its own look and no marker is added.
        return translatedRuns.filter((runs) -> !String.join("", runs).equals(String.join("", bodyRuns)));
    }

    /**
     * Marks the line as sent for translation, so no other path sends it again.
     */
    public void claimTranslation() {
        translationClaimed = true;
    }

    /**
     * Releases the claim after its reply was discarded or failed, so a later backfill sends the line again.
     */
    public void releaseTranslation() {
        translationClaimed = false;
    }
}
